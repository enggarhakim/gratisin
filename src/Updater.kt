package id.nggr.gratisin

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.SystemClock
import android.util.Log
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest

/** Where an update inside the app currently is. */
internal enum class Step { IDLE, ALLOW, DOWNLOAD, CONFIRM, CANCELED, FAILED }

/** Finds new releases on GitHub and hands the APK to Android's installer, which asks the person to confirm. */
internal object Updater {
    /** Number of the notification about a new version, and the extra that says it was tapped. */
    const val UPDATE = 44
    const val OPEN = "update"

    /** url is empty while the APK of a published release is still being built. digest is "sha256:" and 64 hex digits. */
    class Release(val version: String, val url: String, val digest: String, val newer: Boolean)

    fun installed(c: Context): String = c.packageManager.getPackageInfo(c.packageName, 0).versionName.orEmpty()
    @Suppress("DEPRECATION")
    fun build(c: Context): Int = c.packageManager.getPackageInfo(c.packageName, 0).versionCode

    /** True when version a is later than b. "3.2.0" and "3.2" are equal. */
    fun later(a: String, b: String): Boolean {
        val x = a.split('.').map { it.toIntOrNull() ?: 0 }
        val y = b.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
            if (d != 0) return d > 0
        }
        return false
    }

    fun check(c: Context): Release {
        val release = try { JSONObject(Remote.get(Config.RELEASE)) } catch (e: Exception) {
            Log.w("Gratisin", "Release API unavailable: $e")
            JSONObject(Remote.get(Config.UPDATE + "?t=" + System.currentTimeMillis() / 300000))
        }
        val tag = release.getString("tag_name")
        val version = tag.removePrefix("v").replace(Regex("^(\\d+\\.\\d+)\\.0$"), "$1")
        val file = release.getJSONArray("assets").objects()
            .firstOrNull { val url = it.getString("browser_download_url"); url.startsWith(Config.REPO + "/releases/download/$tag/") && url.endsWith(".apk") }
        return Release(version, file?.getString("browser_download_url").orEmpty(), file?.str("digest").orEmpty(), later(version, installed(c)))
    }

    /** Called by the background job. Each version is announced once. */
    fun announce(c: Context) {
        val p = Catalog.prefs(c)
        if (!p.getBoolean("autoUpdate", true)) return
        try {
            val r = check(c)
            if (!r.newer || r.url.isEmpty() || r.version == p.getString("announced", "")) return
            val text = if (p.getBoolean("en", false)) "Version ${r.version} is available. Tap to update."
                else "Versi ${r.version} sudah tersedia. Ketuk untuk memperbarui."
            if (Catalog.allowed(c) && Catalog.post(c, UPDATE, text)) p.edit().putString("announced", r.version).apply()
        } catch (e: Exception) { Log.w("Gratisin", "Update check failed: $e") }
    }

    /** Android 8 and later ask the person once whether Gratisin may install apps. */
    fun permitted(c: Context) = Build.VERSION.SDK_INT < 26 || c.packageManager.canRequestPackageInstalls()

    /** Downloads and hands over the APK. Blocks. Mobile connections drop often, so an interrupted download starts again. */
    fun install(c: Context, r: Release) {
        waiting = null
        for (left in 2 downTo 0) {
            if (attempt(c, r, left == 0)) return
            SystemClock.sleep(2000)
        }
    }

    /** False when the download failed and may be tried again. */
    private fun attempt(c: Context, r: Release, last: Boolean): Boolean {
        val installer = c.packageManager.packageInstaller
        var reason = "checksum"
        var id = -1
        try {
            if (!Regex("sha256:[0-9a-f]{64}").matches(r.digest)) throw SecurityException("Missing or invalid APK checksum")
            reason = "other"
            id = installer.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(c.packageName) })
            installer.openSession(id).use { session ->
                reason = "network"
                val sha = MessageDigest.getInstance("SHA-256")
                Remote.stream(r.url) { input, size ->
                    session.openWrite("gratisin.apk", 0, -1).use { out ->
                        val buffer = ByteArray(32768)
                        var done = 0L
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            sha.update(buffer, 0, n)
                            done += n
                            App.report(Step.DOWNLOAD, if (size > 0) (done * 100 / size).toInt() else 0)
                        }
                        session.fsync(out)
                    }
                }
                if (r.digest != "sha256:" + sha.digest().joinToString("") { "%02x".format(it) }) { reason = "checksum"; throw IOException("Damaged download") }
                reason = "other"
                App.report(Step.CONFIRM)
                session.commit(PendingIntent.getBroadcast(c, 44, Intent(c, UpdateResult::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)).intentSender)
            }
        } catch (e: Exception) {
            Log.w("Gratisin", "Update failed: $e")
            if (id >= 0) try { installer.abandonSession(id) } catch (ignored: Exception) {}
            if (!last && e is IOException && reason != "other") return false
            App.report(Step.FAILED, reason = reason)
        }
        return true
    }

    /** Android's confirmation screen, kept while Gratisin is in the background because Android would not show it then. */
    private var waiting: Intent? = null
    @Synchronized
    fun confirm(c: Context, screen: Intent?) {
        if (screen != null) waiting = screen
        val next = waiting ?: return
        if (!MainActivity.front) return
        waiting = null
        c.startActivity(next.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** Result from Android's installer. Not exported, so only our own PendingIntent reaches it. */
class UpdateResult : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            @Suppress("DEPRECATION")
            Updater.confirm(c, i.getParcelableExtra(Intent.EXTRA_INTENT))
        } else if (status == PackageInstaller.STATUS_FAILURE_ABORTED) App.report(Step.CANCELED)
        else if (status != PackageInstaller.STATUS_SUCCESS) {
            Log.w("Gratisin", "Installer: " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
            App.report(Step.FAILED, reason = when (status) {
                PackageInstaller.STATUS_FAILURE_STORAGE -> "storage"
                PackageInstaller.STATUS_FAILURE_CONFLICT, PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "signature"
                PackageInstaller.STATUS_FAILURE_BLOCKED -> "blocked"
                else -> "other"
            })
        }
    }
}
