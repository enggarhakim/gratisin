package id.nggr.gratisin

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Finds new releases on GitHub. The APK itself is downloaded by the phone's browser and installed by Android:
 * an app that installs APKs needs REQUEST_INSTALL_PACKAGES, which Play Protect treats as a warning sign.
 */
internal object Updater {
    /** url is empty while the APK of a published release is still being built. */
    class Release(val version: String, val url: String, val newer: Boolean)

    fun installed(c: Context): String = c.packageManager.getPackageInfo(c.packageName, 0).versionName.orEmpty()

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
        val url = release.getJSONArray("assets").objects().map { it.getString("browser_download_url") }
            .firstOrNull { it.startsWith(Config.REPO + "/releases/download/$tag/") && it.endsWith(".apk") }
        return Release(version, url.orEmpty(), later(version, installed(c)))
    }

    /** Called by the background job. Each version is announced once. */
    fun announce(c: Context) {
        val p = Catalog.prefs(c)
        if (!p.getBoolean("autoUpdate", true)) return
        try {
            val r = check(c)
            if (!r.newer || r.url.isEmpty() || r.version == p.getString("announced", "")) return
            val text = if (p.getBoolean("en", false)) "Version ${r.version} is available. Open Gratisin to download it."
                else "Versi ${r.version} sudah tersedia. Buka Gratisin untuk mengunduhnya."
            if (Catalog.allowed(c) && Catalog.post(c, 44, text)) p.edit().putString("announced", r.version).apply()
        } catch (e: Exception) { Log.w("Gratisin", "Update check failed: $e") }
    }
}
