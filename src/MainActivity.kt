package id.nggr.gratisin

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import id.nggr.gratisin.App.pick
import id.nggr.gratisin.App.t
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.json.JSONTokener

class MainActivity : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.decorView.setBackgroundColor(Catalog.prefs(this).getInt("bg", 0xff17191c.toInt()))
        App.init(this)
        Catalog.schedule(this)
        if (App.started || !App.needsImport) App.start() else importSettings()
        if (state == null) opened(intent)
        setContent { Themed(this) { if (App.started) Root() } }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); opened(intent) }
    /** Recent apps hands over the old intent again, which is not a tap on the notification. */
    private fun opened(i: Intent) {
        if (App.started && i.getBooleanExtra(Updater.OPEN, false) && i.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) App.openedFromNotice()
    }
    override fun onResume() {
        super.onResume()
        front = true
        resumes++
        Updater.confirm(this, null)
        App.refreshOld()
    }

    override fun onPause() { super.onPause(); front = false }

    /** Copies the settings that versions up to 3.7 kept in a web page. */
    @SuppressLint("SetJavaScriptEnabled")
    private fun importSettings() {
        val web = WebView(this)
        val finish = { result: String? ->
            if (!App.started) {
                try { App.import(JSONObject(JSONTokener(result ?: "\"{}\"").nextValue() as String)) } catch (e: Exception) { Log.w("Gratisin", "Settings not imported: $e") }
                App.start()
                web.destroy()
            }
        }
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(v: WebView, url: String?) = v.evaluateJavascript("JSON.stringify(Object.fromEntries(Object.entries(localStorage).filter(e=>e[0].startsWith('g3.'))))", finish)
        }
        web.loadDataWithBaseURL("https://freegames.invalid/", "<p>", "text/html", "utf-8", null)
        window.decorView.postDelayed({ finish(null) }, 5000)
    }

    companion object {
        /** True while this screen is in front. */
        @Volatile var front = false
        /** Goes up each time the app comes back, so permissions are read again. */
        var resumes by mutableStateOf(0)
    }
}

@Composable
private fun Root() {
    val list = rememberLazyListState()
    val settings = rememberScrollState()
    val page = rememberBackdrop()
    val whole = rememberBackdrop()
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { MainActivity.resumes++ }
    LaunchedEffect(App.tour, App.news) { if (App.asksForNotices()) ask.launch("android.permission.POST_NOTIFICATIONS") }
    // The list also stays current while the app is left open.
    LaunchedEffect(Unit) { while (true) { delay(60_000); App.refreshOld() } }
    Box(Modifier.fillMaxSize().then(if (App.news) Modifier.behindGlass(whole).clearAndSetSemantics { } else Modifier), Alignment.TopCenter) {
        Box(Modifier.fillMaxSize().behindGlass(page).glow().safeDrawingPadding(), Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 690.dp).fillMaxSize()) {
                when (App.page) {
                    Page.FEED -> FeedScreen(list)
                    Page.DETAILS -> App.shown?.let { DetailScreen(it) }
                    Page.SETTINGS -> SettingsScreen(settings)
                    Page.PRIVACY -> PrivacyScreen()
                    Page.ABOUT -> AboutScreen()
                    Page.LICENSES -> LicensesScreen()
                    Page.REPORT -> ReportScreen()
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().onSizeChanged { barHeight = it.height }.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)) {
            Row(Modifier.widthIn(max = 420.dp).fillMaxWidth().floating(page, 32.dp, 10.dp, .70f, .25f).padding(5.dp)) {
                val feed = App.page == Page.FEED || App.page == Page.DETAILS
                Tab(I.GIFT, t("Gratis", "Free"), feed, Modifier.weight(1f)) { App.page = Page.FEED }
                Tab(I.SETTINGS, t("Pengaturan", "Settings"), !feed, Modifier.weight(1f).spot("prefs")) { App.topic = null; App.page = Page.SETTINGS }
            }
        }
    }
    BackHandler(App.page != Page.FEED) { App.back() }
    if (App.news) News(whole)
    if (App.tour >= 0) Tour()
}

@Composable
private fun Tab(icon: String, name: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) =
    Column(modifier.clip(RoundedCornerShape(27.dp)).background(if (active) look.accent.copy(alpha = .16f) else Color.Transparent).clickable(role = Role.Tab, onClick = onClick).semantics { selected = active }.padding(vertical = 7.dp), Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally) {
        Icon(icon, if (active) look.accent else look.ink)
        Txt(name, size = .8f, color = if (active) look.accent else look.ink)
    }

/** The quick guide: one part of the screen at a time stays bright. */
@Composable
private fun Tour() {
    val steps = texts("TOUR")
    val step = steps.getJSONArray(App.tour.coerceAtMost(steps.length() - 1))
    val last = App.tour >= steps.length() - 1
    val spot = (step.opt(0) as? String)?.let { App.spots[it.trimStart('#', '.')] }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var screen by remember { mutableStateOf(IntSize.Zero) }
    val accent = look.accent
    BackHandler { App.nextStep(true) }
    Box(Modifier.fillMaxSize().onSizeChanged { screen = it }.pointerInput(Unit) { detectTapGestures { } }) {
        Canvas(Modifier.fillMaxSize()) {
            val hole = spot?.inflate(5.dp.toPx())?.let { RoundRect(it, CornerRadius(8.dp.toPx())) }
            drawPath(Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(androidx.compose.ui.geometry.Rect(0f, 0f, this@Canvas.size.width, this@Canvas.size.height))
                hole?.let { addRoundRect(it) }
            }, Color(0xb8000000))
            hole?.let { drawPath(Path().apply { addRoundRect(it) }, accent, style = Stroke(2.dp.toPx())) }
        }
        Column(Modifier.offset {
            val gap = 14.dp.roundToPx()
            val y = when {
                spot == null -> (screen.height - size.height) * 2 / 5
                spot.bottom + gap * 3 + size.height < screen.height -> spot.bottom.toInt() + gap
                else -> maxOf(gap * 3, spot.top.toInt() - size.height - gap)
            }
            IntOffset(0, y)
        }.onSizeChanged { size = it }.align(Alignment.TopCenter).padding(horizontal = 16.dp).widthIn(max = 420.dp).clip(RoundedCornerShape(10.dp)).background(look.card).padding(16.dp, 14.dp, 16.dp, 6.dp)) {
            Txt(pick(step.get(1)), bold = true)
            Txt(pick(step.get(2)), Modifier.padding(top = 4.dp, bottom = 8.dp), color = look.muted)
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                if (last) Box(Modifier) else Txt(t("Lewati", "Skip"), Modifier.clickable { App.nextStep(true) }.padding(vertical = 12.dp), color = look.muted)
                Txt(if (last) t("Selesai", "Done") else t("Lanjut", "Next"), Modifier.clickable { App.nextStep(last) }.padding(vertical = 12.dp), color = look.accent, bold = true)
            }
        }
    }
}
