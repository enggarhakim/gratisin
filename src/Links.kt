package id.nggr.gratisin

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

/** Opens a link in the store's own app when it is installed, otherwise in the built-in browser. */
internal object Links {
    fun open(c: Context, url: String) {
        val uri = Uri.parse(url)
        if (uri.scheme != "https" || uri.host == null) return
        if (!inApp(c, uri)) c.startActivity(Intent(c, BrowserActivity::class.java).setData(uri))
    }

    fun inApp(c: Context, uri: Uri): Boolean {
        val app = when (uri.host) {
            "play.google.com" -> "com.android.vending"
            "store.steampowered.com" -> "com.valvesoftware.android.steam.community"
            else -> null
        }
        if (app != null && start(c, view(uri).setPackage(app))) return true
        if (Build.VERSION.SDK_INT >= 30) return start(c, view(uri).addFlags(Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER))
        val pm = c.packageManager
        fun apps(u: Uri) = pm.queryIntentActivities(view(u), PackageManager.MATCH_ALL).map { it.activityInfo.packageName }
        val browsers = apps(Uri.parse("https://example.com/")).toSet()
        return apps(uri).any { it !in browsers && start(c, view(uri).setPackage(it)) }
    }

    /** Any browser the person has installed. */
    fun outside(c: Context, uri: Uri) = start(c, view(uri))

    /** Only a browser: store or GitHub apps also claim web links, but do not download files. */
    fun browser(c: Context, uri: Uri) =
        start(c, view(uri).apply { selector = view(Uri.fromParts("https", "", null)) }) || outside(c, uri)

    fun start(c: Context, i: Intent) = try { c.startActivity(i); true }
        catch (e: ActivityNotFoundException) { false } catch (e: SecurityException) { false }

    private fun view(uri: Uri) = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
