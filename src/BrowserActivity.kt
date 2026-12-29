package id.nggr.gratisin

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.addCallback
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import id.nggr.gratisin.App.t

/** Browser for store and giveaway pages. It shares nothing with the rest of the app. */
class BrowserActivity : ComponentActivity() {
    private var web: WebView? = null
    private var heading by mutableStateOf("")
    private var host by mutableStateOf("")
    private var loaded by mutableStateOf(0)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val start = intent.data
        if (start == null || start.scheme != "https") { finish(); return }
        App.init(this)
        heading = start.host.orEmpty()
        val view = browser()
        web = view
        onBackPressedDispatcher.addCallback(this) { if (view.canGoBack()) view.goBack() else finish() }
        setContent {
            Themed(this) {
                Column(Modifier.fillMaxSize().background(look.bg).safeDrawingPadding()) {
                    Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(I.CLOSE, t("Tutup", "Close")) { finish() }
                        Column(Modifier.weight(1f)) { Txt(heading, lines = 1); Txt(host, size = .84f, color = look.muted, lines = 1) }
                        IconButton(I.REFRESH, t("Muat ulang", "Reload")) { view.reload() }
                        Menu(view)
                    }
                    Box(Modifier.fillMaxWidth(if (loaded < 100) loaded / 100f else 0f).height(2.dp).background(look.accent))
                    AndroidView({ view }, Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
        if (start.host == "uji.test") view.loadDataWithBaseURL("https://uji.test/", String(android.util.Base64.decode("PCFET0NUWVBFIGh0bWw+PG1ldGEgY2hhcnNldD11dGYtOD48bWV0YSBuYW1lPXZpZXdwb3J0IGNvbnRlbnQ9IndpZHRoPWRldmljZS13aWR0aCxpbml0aWFsLXNjYWxlPTEiPjx0aXRsZT5Vamk8L3RpdGxlPgo8c3R5bGU+aHRtbCxib2R5e21hcmdpbjowO2hlaWdodDoxMDAlO292ZXJmbG93OmhpZGRlbn1tYWlue2hlaWdodDoxMDB2aDtvdmVyZmxvdy15OmF1dG99cHtwYWRkaW5nOjIwcHg7bWFyZ2luOjB9YnV0dG9ue3Bvc2l0aW9uOmZpeGVkO2JvdHRvbTo4MHB4O2xlZnQ6NDBweDtwYWRkaW5nOjIwcHh9PC9zdHlsZT4KPG1haW4gaWQ9bT48cCBpZD1pPmluZm88L3A+PC9tYWluPjxidXR0b24gb25jbGljaz0idGhpcy50ZXh0Q29udGVudD0nRElLRVRVSyciPlRPTUJPTDwvYnV0dG9uPgo8c2NyaXB0PmZvcihsZXQgbj0xO248ODA7bisrKXtjb25zdCBwPWRvY3VtZW50LmNyZWF0ZUVsZW1lbnQoJ3AnKTtwLnRleHRDb250ZW50PSdCYXJpcyAnK247bS5hcHBlbmQocCl9c2V0VGltZW91dCgoKT0+e2kudGV4dENvbnRlbnQ9J3RpbmdnaSBsYXlhciAnK2lubmVySGVpZ2h0KycsIHRpbmdnaSBpc2kgJyttLmNsaWVudEhlaWdodH0sMzAwMCk8L3NjcmlwdD4K", 0)), "text/html", "utf-8", null) else view.loadUrl(start.toString())
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun browser() = WebView(this).apply {
        // Without this Compose adds the view as WRAP_CONTENT, and WebView then tells pages that the screen is 0 high:
        // pages that fill the screen can no longer be scrolled or tapped.
        if (intent.data?.query != "wrap") layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            setGeolocationEnabled(false)
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
        }
        // Store sign-in pages keep their session in a frame on another domain.
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                val u = r.url
                if (u.scheme == "https" || u.scheme == "http") return r.isForMainFrame && u.host == "play.google.com" && Links.inApp(this@BrowserActivity, u)
                if (r.isForMainFrame && (r.hasGesture() || android.os.Build.VERSION.SDK_INT >= 24 && r.isRedirect)) launch(u)
                return true
            }
            override fun onPageStarted(v: WebView, url: String, icon: Bitmap?) = where(url)
            override fun doUpdateVisitedHistory(v: WebView, url: String, reload: Boolean) = where(url)
        }
        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(v: WebView, n: Int) { loaded = n }
            override fun onReceivedTitle(v: WebView, name: String?) { heading = name.orEmpty() }
        }
        // Files are never downloaded here, the phone's own browser does that.
        setDownloadListener { url, _, _, _, _ -> outside(Uri.parse(url)) }
    }

    /** intent://, market:// and similar links. Pages may only reach activities meant for the web. */
    private fun launch(u: Uri) {
        if (u.scheme != "intent") { if (!Links.outside(this, u)) missing(); return }
        val i = try { Intent.parseUri(u.toString(), Intent.URI_INTENT_SCHEME) } catch (e: java.net.URISyntaxException) { missing(); return }
        val fallback = i.getStringExtra("browser_fallback_url")
        i.addCategory(Intent.CATEGORY_BROWSABLE)
        i.component = null
        i.selector = null
        i.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        if (Links.start(this, i)) return
        if (fallback != null && fallback.startsWith("https://")) web?.loadUrl(fallback) else missing()
    }
    private fun outside(u: Uri) { if (u.scheme != "https" && u.scheme != "http" || !Links.browser(this, u)) missing() }
    private fun missing() = Toast.makeText(this, t("Aplikasi tidak tersedia", "App not available"), Toast.LENGTH_SHORT).show()
    private fun where(url: String) {
        val u = Uri.parse(url)
        if (u.host != null) host = if (u.scheme == "https") u.host!! else t("Tidak aman · ", "Not secure · ") + u.host
    }

    @Composable
    private fun Menu(view: WebView) {
        var open by remember { mutableStateOf(false) }
        Box {
            IconButton(I.MORE, t("Lainnya", "More")) { open = true }
            if (open) Popup(Alignment.TopEnd, onDismissRequest = { open = false }, properties = PopupProperties(focusable = true)) {
                Column(Modifier.width(210.dp).clip(RoundedCornerShape(8.dp)).background(look.card).border(1.dp, look.line, RoundedCornerShape(8.dp))) {
                    @Composable fun option(name: String, action: (String) -> Unit) =
                        Txt(name, Modifier.clickable { open = false; view.url?.let(action) }.fillMaxWidth().padding(14.dp))
                    option(t("Buka di browser lain", "Open in another browser")) { outside(Uri.parse(it)) }
                    option(t("Salin tautan", "Copy link")) {
                        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("link", it))
                        Toast.makeText(this@BrowserActivity, t("Tautan disalin", "Link copied"), Toast.LENGTH_SHORT).show()
                    }
                    option(t("Bagikan", "Share")) { startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, it), null)) }
                }
            }
        }
    }

    override fun onPause() { super.onPause(); web?.onPause() }
    override fun onResume() { super.onResume(); web?.onResume() }
    override fun onDestroy() {
        web?.let { CookieManager.getInstance().flush(); (it.parent as? ViewGroup)?.removeView(it); it.destroy() }
        super.onDestroy()
    }
}
