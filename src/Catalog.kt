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
import java.io.File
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
            // Without notifications nobody sees the result: the list is refreshed when the app opens.
            if (enabled(this)) try { load(this, true) } catch (e: Exception) { Log.w("Gratisin", "Refresh failed: $e") }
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

        // The lists are files of their own. Preferences are read before the first frame, so those stay small.
        private const val SERVER = "server.json"
        /** What was shown last, only while that is not the gathered list itself. */
        private const val MIXED = "mixed.json"
        private val FILES = Any()

        private fun read(c: Context, name: String): JSONObject? = synchronized(FILES) {
            try { JSONObject(File(c.filesDir, name).readText()) } catch (e: Exception) { null }
        }
        /** The old file stays when writing fails. */
        private fun write(c: Context, name: String, text: String): Boolean = synchronized(FILES) {
            val part = File(c.filesDir, "$name.part")
            try { part.writeText(text); part.renameTo(File(c.filesDir, name)) } catch (e: IOException) { part.delete(); false }
        }
        /** Up to 4.2 the lists were kept in the preferences. */
        private fun move(c: Context) = synchronized(FILES) {
            val p = prefs(c)
            if (p.contains("central") || p.contains("shown") || p.contains("source0")) {
                p.getString("central", null)?.let { write(c, SERVER, it) }
                p.getString("shown", null)?.let { write(c, MIXED, it) }
                p.edit().remove("central").remove("shown").remove("source0").apply()
            }
        }

        /** Adds the page each GamerPower link opens. Known answers are kept, so later refreshes only check new offers. last is the gathered list, which knows most of them. */
        private fun resolve(p: SharedPreferences, items: JSONArray, last: JSONObject?): JSONArray {
            val known = p.json("links")
            for (group in last?.optJSONArray("items")?.objects().orEmpty()) for (o in group.optJSONArray("offers")?.objects().orEmpty()) {
                val url = o.str("open_giveaway_url") ?: continue
                if (!known.has(url)) o.str("link")?.let { known.put(url, it) }
            }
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

        /** The list gathered on GitHub. Only downloaded when it changed. */
        private fun central(c: Context, p: SharedPreferences): JSONObject {
            val now = System.currentTimeMillis()
            val last = read(c, SERVER)
            val fresh = Remote.changed(Config.FEED, if (last == null) null else p.getString("etag", null))
            val feed = if (fresh == null) last!! else JSONObject(fresh.first)
            val made = feed.getLong("generated")
            if (feed.getInt("v") != 1 || feed.getJSONArray("items").length() == 0) throw IOException("Feed is empty")
            feed.getJSONObject("status").put("Server", JSONObject().put("ok", true).put("tried", now).put("synced", made).put("changed", made))
            // The tag may only describe the file that is really there.
            if (fresh != null && write(c, SERVER, feed.toString())) p.edit().putString("etag", fresh.second).apply()
            return feed
        }

        /** Straight from GamerPower, for when the gathered list is unavailable or late. late is that list, or null. */
        private fun direct(c: Context, p: SharedPreferences, late: JSONObject?): JSONObject {
            val last = read(c, SERVER)
            val pool = Executors.newFixedThreadPool(2)
            val rate = pool.submit(Callable { exchange(p) })
            val offers = pool.submit(Callable {
                resolve(p, Core.gamerpower(Remote.get("https://www.gamerpower.com/api/giveaways")) ?: throw IOException("Unreadable list"), last)
            })
            pool.shutdown()
            val failed = JSONArray()
            val list = try {
                offers.get(48, TimeUnit.SECONDS).also { mark(p, "GamerPower", it.toString()) }
            } catch (e: Exception) {
                failed.put("GamerPower")
                mark(p, "GamerPower", null)
                JSONArray()
            }
            val fx = try { rate.get(2500, TimeUnit.MILLISECONDS) } catch (e: Exception) { p.json("fx") }
            pool.shutdownNow()
            mark(p, "Server", null)
            val status = p.json("status")
            if (late != null) status.put("Server", late.getJSONObject("status").getJSONObject("Server"))
            // Nothing fresh at all: the last gathered list is more complete than the last direct one.
            if (failed.length() > 0) (last ?: read(c, MIXED))?.let { return it.put("status", status).put("failed", failed) }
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
            move(c)
            val p = prefs(c)
            var feed = try { central(c, p) } catch (e: Exception) { Log.w("Gratisin", "Feed unavailable: $e"); null }
            val gathered = feed != null && System.currentTimeMillis() - feed.getLong("generated") < LATE
            if (feed == null || !gathered) feed = direct(c, p, feed)
            val before = p.getStringSet("products", null)
            val current = feed.getJSONArray("items").objects().mapTo(HashSet()) { it.getString("key") }
            val fresh = if (before == null) 0 else current.count { it !in before }
            if (current.isNotEmpty()) {
                // An incomplete list must not make the missing offers look new next time.
                if (before != null && (feed.getJSONArray("failed").length() > 0 || !gathered)) current += before
                p.edit().putStringSet("products", current).apply()
                if (gathered) synchronized(FILES) { File(c.filesDir, MIXED).delete() } else write(c, MIXED, feed.toString())
            }
            if (notify && fresh > 0) post(c, 42, "$fresh " + if (p.getBoolean("en", false)) "new offers to explore" else "promo gratis baru")
            return feed
        }

        /** What load() returned last, for showing before the first refresh. */
        fun saved(c: Context): JSONObject? { move(c); return read(c, MIXED) ?: read(c, SERVER) }

        private fun manager(c: Context) = c.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        fun allowed(c: Context): Boolean {
            if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) return false
            if (Build.VERSION.SDK_INT >= 24 && !manager(c).areNotificationsEnabled()) return false
            return Build.VERSION.SDK_INT < 26 || manager(c).getNotificationChannel("offers")?.importance != 0
        }
        fun enabled(c: Context) = prefs(c).getBoolean("on", false) && allowed(c)
        fun toggle(c: Context, on: Boolean) = prefs(c).edit().putBoolean("on", on && allowed(c)).apply()

        /** Looks for app updates about every six hours, and for new offers when notifications are on. */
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
                // Channels of their own, so Android can silence offers without silencing app updates.
                val en = prefs(c).getBoolean("en", false)
                val (channel, name) = if (id == Updater.UPDATE) "updates" to (if (en) "App updates" else "Pembaruan aplikasi") else "offers" to (if (en) "New offers" else "Promo baru")
                manager(c).createNotificationChannel(NotificationChannel(channel, name, NotificationManager.IMPORTANCE_DEFAULT))
                Notification.Builder(c, channel)
            }
            val open = Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(Updater.OPEN, id == Updater.UPDATE)
            return try {
                manager(c).notify(id, b.setSmallIcon(R.drawable.notice).setContentTitle("Gratisin").setContentText(text).setAutoCancel(true)
                    .setContentIntent(PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build())
                true
            } catch (e: SecurityException) { false }
        }
    }
}
