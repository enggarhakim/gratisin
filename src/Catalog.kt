package id.nggr.gratisin

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.concurrent.thread

/** Gathers the offer list. As a job it also keeps the list fresh in the background and notifies about new offers. */
class Catalog : JobService() {
    @Volatile private var active: JobParameters? = null
    override fun onStartJob(params: JobParameters): Boolean {
        active = params
        thread {
            try { load(this, enabled(this)) } catch (e: Exception) { Log.w("Gratisin", "Refresh failed: $e") }
            Updater.announce(this)
            Handler(Looper.getMainLooper()).post { if (active === params) { active = null; jobFinished(params, false) } }
        }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean { active = null; return false }

    companion object {
        private const val DAY = 86_400_000L
        /** GitHub may skip scheduled runs. After this long GamerPower is read directly as well. */
        private const val LATE = DAY / 4

        fun prefs(c: Context): SharedPreferences = c.getSharedPreferences("promo", Context.MODE_PRIVATE)
        private fun SharedPreferences.json(key: String) = JSONObject(getString(key, null) ?: "{}")
        private fun SharedPreferences.save(key: String, value: Any) = edit().putString(key, value.toString()).apply()

        /** Adds the page each GamerPower link opens. Known answers are kept, so later refreshes only check new offers. */
        private fun resolve(p: SharedPreferences, items: JSONArray): JSONArray {
            val known = p.json("links")
            val kept = JSONObject()
            val pool = Executors.newFixedThreadPool(8)
            val pending = HashMap<String, Future<String>>()
            for (item in items.objects()) {
                val url = item.getString("open_giveaway_url")
                if (known.has(url)) kept.put(url, known.getString(url))
                else if (url !in pending) pending[url] = pool.submit(Callable { Remote.landing(url) })
            }
            pool.shutdown()
            val deadline = SystemClock.elapsedRealtime() + 25000
            for ((url, page) in pending) try {
                kept.put(url, page.get(maxOf(1, deadline - SystemClock.elapsedRealtime()), TimeUnit.MILLISECONDS))
            } catch (e: ExecutionException) { } catch (e: TimeoutException) { }
            pool.shutdownNow()
            p.save("links", kept)
            for (item in items.objects()) kept.str(item.getString("open_giveaway_url"))?.let { item.put("link", it) }
            return items
        }

        /** Remembers how the last contact with a source went. content is null when it failed. */
        private fun mark(p: SharedPreferences, source: String, content: String?) = synchronized(STATUS) {
            val all = p.json("status")
            val s = all.optJSONObject(source) ?: JSONObject()
            val now = System.currentTimeMillis()
            s.put("ok", content != null).put("tried", now)
            if (content != null) {
                if (!s.has("changed") || s.optInt("hash") != content.hashCode()) s.put("changed", now)
                s.put("synced", now).put("hash", content.hashCode())
            }
            p.save("status", all.put(source, s))
        }
        // Not the lock of load(): that one is held while it waits for the workers that call mark().
        private val STATUS = Any()

        private fun exchange(p: SharedPreferences): JSONObject {
            val now = System.currentTimeMillis()
            if (now < p.getLong("retryRate", 0)) return p.json("fx")
            return try {
                val raw = JSONObject(Remote.get("https://open.er-api.com/v6/latest/USD"))
                val value = raw.getJSONObject("rates").getDouble("IDR")
                if (value <= 0 || raw.getString("base_code") != "USD") throw IOException("Unexpected rate")
                val fx = JSONObject().put("idr", value).put("asOf", raw.getLong("time_last_update_unix"))
                p.edit().putString("fx", fx.toString()).putLong("retryRate", now + DAY).apply()
                mark(p, "ExchangeRate", fx.toString())
                fx
            } catch (e: Exception) {
                p.edit().putLong("retryRate", now + DAY / 24).apply()
                mark(p, "ExchangeRate", null)
                p.json("fx")
            }
        }

        /** The list gathered on GitHub. */
        private fun central(p: SharedPreferences): JSONObject {
            val now = System.currentTimeMillis()
            val feed = JSONObject(Remote.get(Config.FEED + "?t=" + now / 300000))
            val made = feed.getLong("generated")
            if (feed.getInt("v") != 1 || feed.getJSONArray("items").length() == 0) throw IOException("Feed is empty")
            feed.getJSONObject("status").put("Server", JSONObject().put("ok", true).put("tried", now).put("synced", made).put("changed", made))
            p.save("central", feed)
            return feed
        }

        /** Straight from GamerPower, for when the gathered list is unavailable or late. late is that list, or null. */
        private fun direct(p: SharedPreferences, late: JSONObject?): JSONObject {
            val pool = Executors.newFixedThreadPool(2)
            val rate = pool.submit(Callable { exchange(p) })
            val offers = pool.submit(Callable {
                resolve(p, Core.gamerpower(Remote.get("https://www.gamerpower.com/api/giveaways")) ?: throw IOException("Unreadable list"))
            })
            pool.shutdown()
            val failed = JSONArray()
            val list = try {
                offers.get(48, TimeUnit.SECONDS).also { p.save("source0", it); mark(p, "GamerPower", it.toString()) }
            } catch (e: Exception) {
                failed.put("GamerPower")
                mark(p, "GamerPower", null)
                JSONArray(p.getString("source0", "[]"))
            }
            val fx = try { rate.get(2500, TimeUnit.MILLISECONDS) } catch (e: Exception) { p.json("fx") }
            pool.shutdownNow()
            mark(p, "Server", null)
            val status = p.json("status")
            if (late != null) status.put("Server", late.getJSONObject("status").getJSONObject("Server"))
            // Nothing fresh at all: the last gathered list is more complete than the last direct one.
            val last = p.getString("central", null)?.let { JSONObject(it) }
            if (failed.length() > 0 && last != null) return last.put("status", status).put("failed", failed)
            // The other sources are only on the gathered list, so keep their last offers for two days.
            val times = JSONObject()
            val rest = JSONArray()
            var upcoming = JSONArray()
            if (last != null && System.currentTimeMillis() - last.getLong("generated") < 2 * DAY) {
                for (group in last.getJSONArray("items").objects()) for (o in group.getJSONArray("offers").objects())
                    if (!o.getString("id").startsWith("gp-")) rest.put(o)
                for (source in listOf("Epic", "AppSales", "CheapCharts")) {
                    val s = last.getJSONObject("status").optJSONObject(source) ?: continue
                    status.put(source, s)
                    if (s.has("synced")) times.put(source, s.getLong("synced"))
                }
                last.optJSONArray("upcoming")?.let { upcoming = it }
            }
            status.optJSONObject("GamerPower")?.let { if (it.has("synced")) times.put("GamerPower", it.getLong("synced")) }
            return JSONObject().put("items", Core.merge(listOf(list, rest))).put("upcoming", upcoming)
                .put("times", times).put("status", status).put("fx", fx).put("failed", failed)
        }

        @Synchronized fun load(c: Context, notify: Boolean): JSONObject {
            val p = prefs(c)
            var feed = try { central(p) } catch (e: Exception) { Log.w("Gratisin", "Feed unavailable: $e"); null }
            val gathered = feed != null && System.currentTimeMillis() - feed.getLong("generated") < LATE
            if (feed == null || !gathered) feed = direct(p, feed)
            val before = p.getStringSet("products", null)
            val current = feed.getJSONArray("items").objects().mapTo(HashSet()) { it.getString("key") }
            val fresh = if (before == null) 0 else current.count { it !in before }
            if (current.isNotEmpty()) {
                // An incomplete list must not make the missing offers look new next time.
                if (before != null && (feed.getJSONArray("failed").length() > 0 || !gathered)) current += before
                p.edit().putStringSet("products", current).putString("shown", feed.toString()).apply()
            }
            if (notify && fresh > 0) post(c, 42, "$fresh " + if (p.getBoolean("en", false)) "new offers to explore" else "promo gratis baru")
            return feed
        }

        /** What load() returned last, for showing before the first refresh. */
        fun saved(c: Context): JSONObject? = try { prefs(c).getString("shown", null)?.let { JSONObject(it) } } catch (e: Exception) { null }

        private fun manager(c: Context) = c.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        fun allowed(c: Context): Boolean {
            if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) return false
            if (Build.VERSION.SDK_INT >= 24 && !manager(c).areNotificationsEnabled()) return false
            return Build.VERSION.SDK_INT < 26 || manager(c).getNotificationChannel("offers")?.importance != 0
        }
        fun enabled(c: Context) = prefs(c).getBoolean("on", false) && allowed(c)
        fun toggle(c: Context, on: Boolean) = prefs(c).edit().putBoolean("on", on && allowed(c)).apply()

        /** Refreshes and looks for app updates about every six hours, also without notifications. */
        fun schedule(c: Context) {
            val jobs = c.getSystemService(JOB_SCHEDULER_SERVICE) as JobScheduler
            if (jobs.allPendingJobs.any { it.id == 42 }) return
            jobs.schedule(JobInfo.Builder(42, ComponentName(c, Catalog::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(LATE).setPersisted(true).build())
        }

        /** Shows a sample notification and says whether Android accepted it. */
        fun test(c: Context) = allowed(c) &&
            post(c, 43, if (prefs(c).getBoolean("en", false)) "Notifications work on this phone." else "Notifikasi berfungsi di ponsel ini.")

        fun post(c: Context, id: Int, text: String): Boolean {
            @Suppress("DEPRECATION")
            val b = if (Build.VERSION.SDK_INT < 26) Notification.Builder(c) else {
                val name = if (prefs(c).getBoolean("en", false)) "New offers" else "Promo baru"
                manager(c).createNotificationChannel(NotificationChannel("offers", name, NotificationManager.IMPORTANCE_DEFAULT))
                Notification.Builder(c, "offers")
            }
            return try {
                manager(c).notify(id, b.setSmallIcon(R.drawable.notice).setContentTitle("Gratisin").setContentText(text).setAutoCancel(true)
                    .setContentIntent(PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)).build())
                true
            } catch (e: SecurityException) { false }
        }
    }
}
