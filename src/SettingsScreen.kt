package id.nggr.gratisin

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.nggr.gratisin.App.pick
import id.nggr.gratisin.App.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Composable
internal fun Scroll(state: ScrollState = rememberScrollState(), content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().verticalScroll(state).padding(horizontal = 16.dp).padding(bottom = 20.dp + barSpace()), content = content)

/** All settings in one column. A row opens its own page, so nothing lies on top of anything else. */
@Composable
internal fun SettingsScreen(scroll: ScrollState) {
    when (App.topic) {
        "theme" -> Opened(t("Tema dan warna", "Theme and color")) { Theme() }
        "text" -> Opened(t("Huruf dan ukuran", "Text and size")) { Letters() }
        "language" -> Opened(t("Bahasa", "Language")) { Language() }
        "list" -> Opened(t("Daftar promo", "Offer list")) { Listing() }
        "notice" -> Opened(t("Notifikasi", "Notifications")) { Notices() }
        "sources" -> Opened(t("Sumber data", "Data sources")) { Sources() }
        "update" -> Opened(t("Pembaruan", "Updates")) { Updates() }
        else -> Parts(scroll)
    }
}

@Composable
private fun Opened(title: String, content: @Composable () -> Unit) = Scroll { TopBar(title); content() }

@Composable
private fun Parts(scroll: ScrollState) {
    val context = LocalContext.current
    fun part(key: String): () -> Unit = { App.topic = key }
    Scroll(scroll) {
        Txt(t("Pengaturan", "Settings"), Modifier.padding(top = 14.dp, bottom = 2.dp), 1.4f, bold = true)
        Group(t("Tampilan", "Appearance")) {
            Part(I.LOOK, t("Tema", "Theme"), modes().first { it.first == App.mode }.second, onClick = part("theme"))
            Part(I.FONT, t("Huruf", "Text"), "${App.textSize}%", onClick = part("text"))
            Part(I.GLOBE, t("Bahasa", "Language"), if (App.english) "English" else "Indonesia", last = true, onClick = part("language"))
        }
        Group(t("Promo", "Offers")) {
            Part(I.LIST, t("Daftar promo", "Offer list"), "${App.pageSize}" + t(" per halaman", " per page"), onClick = part("list"))
            val on = remember(MainActivity.resumes) { Catalog.enabled(context) || App.auto && Catalog.allowed(context) }
            Part(I.BELL, t("Notifikasi", "Notifications"), if (on) t("Nyala", "On") else t("Mati", "Off"), onClick = part("notice"))
            Part(I.CLOUD, t("Sumber data", "Data sources"), last = true, onClick = part("sources"))
        }
        Group(t("Aplikasi", "App")) {
            Part(I.DOWN, t("Pembaruan", "Updates"), App.ready?.let { t("Ada versi ", "Version ") + it.version }.orEmpty(), App.ready != null, onClick = part("update"))
            Part(I.SHARE, t("Bagikan", "Share")) { share(context) }
            Part(I.INFO, t("Tentang", "About"), last = true) { App.open(Page.ABOUT) }
        }
        Group(t("Bantuan", "Help")) {
            Part(I.BOOK, t("Panduan", "Guide")) { App.startTour() }
            Part(I.CHAT, t("Lapor & saran", "Feedback")) { App.open(Page.REPORT) }
            Part(I.SHIELD, t("Privasi", "Privacy"), last = true) { App.open(Page.PRIVACY) }
        }
        FlowRow(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.Center, Arrangement.Center) {
            Foot(t("Versi ", "Version ") + App.version) { App.news = true }
            Foot(t("Lisensi", "License")) { App.open(Page.LICENSES) }
        }
    }
}

@Composable
private fun Foot(text: String, onClick: () -> Unit) = Box(Modifier.heightIn(min = 44.dp).clip(PILL).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp), Alignment.Center) {
    Txt(text, size = .86f, color = look.accent)
}

@Composable
private fun Group(title: String, rows: @Composable () -> Unit) {
    Txt(title, Modifier.padding(start = 4.dp, top = 14.dp, bottom = 6.dp), .86f, look.muted, bold = true)
    Column(Modifier.fillMaxWidth().glass(CARD)) { rows() }
}

/** One row of the settings list. value says what is chosen now. fresh makes it stand out. */
@Composable
private fun Part(icon: String, name: String, value: String = "", fresh: Boolean = false, last: Boolean = false, onClick: () -> Unit) {
    Row(Modifier.clickable(role = Role.Button, onClick = onClick).fillMaxWidth().heightIn(min = 50.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Icon(icon, look.accent)
        // The value moves below the name when large text leaves no room beside it.
        FlowRow(Modifier.weight(1f), Arrangement.SpaceBetween, Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
            Txt(name, Modifier.padding(end = 10.dp))
            if (value.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                if (fresh) Box(Modifier.size(8.dp).clip(CircleShape).background(look.bad))
                Txt(value, size = .86f, color = look.muted)
            }
        }
        Icon(I.NEXT, look.muted, 16.dp)
    }
    if (!last) Box(Modifier.padding(start = 46.dp)) { Line() }
}

@Composable
private fun Label(text: String) = Txt(text, Modifier.padding(top = 12.dp, bottom = 6.dp))

private fun modes() = listOf("system" to t("Sistem", "System"), "light" to t("Terang", "Light"), "dim" to t("Redup", "Dim"), "oled" to "OLED")

@Composable
private fun Theme() {
    Label(t("Tema", "Theme"))
    Choice(modes(), App.mode, Modifier.fillMaxWidth(), true) { App.changeMode(it) }
    Label(t("Warna aksen", "Accent color"))
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.spacedBy(6.dp)) {
        for ((name, colors) in ACCENTS) Box(Modifier.size(34.dp).clip(CircleShape).border(2.dp, if (name == App.accent) look.ink else Color.Transparent, CircleShape)
            .clickable { App.changeAccent(name) }.semantics { contentDescription = name; selected = name == App.accent }, Alignment.Center) {
            Box(Modifier.size(22.dp).clip(CircleShape).background(Color(if (look.light) colors.second else colors.first)))
        }
    }
    Size(t("Transparansi kaca", "Glass transparency"), App.clear) { Slider(it, App.clear, CLEAR, { v -> App.changeClear(v) }) }
    Sample()
    if (App.clear != 50) Txt(t("Kembalikan ke 50%", "Reset to 50%"), Modifier.clickable(role = Role.Button) { App.changeClear(50) }.padding(vertical = 12.dp), color = look.accent)
    Box(Modifier.size(14.dp))
}

/** A pane of glass over colored dots, which show how much comes through. */
@Composable
private fun Sample() {
    val dots = rememberBackdrop()
    Box(Modifier.padding(vertical = 8.dp).fillMaxWidth().clip(CARD), Alignment.Center) {
        Row(Modifier.fillMaxWidth().behindGlass(dots).background(look.bg).padding(vertical = 14.dp), Arrangement.SpaceEvenly) {
            for (colors in ACCENTS.values.take(6)) Box(Modifier.size(44.dp, 64.dp).clip(CircleShape).background(Color(if (look.light) colors.second else colors.first)))
        }
        Box(Modifier.padding(horizontal = 22.dp).fillMaxWidth().floating(dots, 24.dp, 10.dp, .70f, .25f).padding(14.dp), Alignment.Center) { Txt(t("Contoh kaca", "Glass sample")) }
    }
}

@Composable
private fun Letters() {
    val assets = LocalContext.current.assets
    // Applied when the finger lifts: the slider itself changes size too.
    var display by remember(App.display) { mutableStateOf(App.display) }
    Size(t("Ukuran huruf", "Text size"), App.textSize) { Slider(it, App.textSize, TEXT_SIZES, { v -> App.changeText(v) }) }
    Size(t("Ukuran tampilan", "Display size"), display) { Slider(it, display, DISPLAY_SIZES, { v -> display = v }, { v -> App.changeDisplay(v) }) }
    Box(Modifier.padding(vertical = 8.dp).fillMaxWidth().glass(CARD)) {
        Sized(display) {
            Row(Modifier.padding(14.dp), Arrangement.spacedBy(11.dp), Alignment.CenterVertically) {
                Art("", I.GAME, 160, Modifier.size(54.dp))
                Column(Modifier.weight(1f)) {
                    Txt(t("Contoh promo", "Sample offer"), bold = true)
                    Txt(t("Langsung ke Steam", "Opens Steam"), size = .8f, color = look.muted)
                    Txt("Rp0", size = .84f, color = look.accent, bold = true)
                }
            }
        }
    }
    if (App.textSize != 100 || App.display != 100) Txt(t("Kembalikan ke 100%", "Reset to 100%"),
        Modifier.clickable(role = Role.Button) { App.changeText(100); App.changeDisplay(100) }.padding(vertical = 12.dp), color = look.accent)
    Label(t("Jenis huruf", "Font"))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((key, font) in FONTS) {
            val active = key == App.font
            Txt(font.first, Modifier.glass(color = if (active) look.accent else look.glass)
                .clickable { App.changeFont(key) }.semantics { selected = active }.padding(horizontal = 13.dp, vertical = 9.dp), color = if (active) look.on else look.ink, font = family(assets, key))
        }
    }
    Box(Modifier.size(14.dp))
}

@Composable
private fun Size(name: String, percent: Int, slider: @Composable (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.SpaceBetween) { Txt(name, Modifier.weight(1f)); Txt("$percent%", color = look.muted) }
    slider(name)
}

@Composable
private fun Language() {
    Box(Modifier.size(14.dp))
    Choice(listOf(false to "Indonesia", true to "English"), App.english, Modifier.fillMaxWidth(), true) { App.setLanguage(it) }
    Box(Modifier.size(14.dp))
}

@Composable
private fun Listing() {
    Entry(t("Promo per halaman", "Offers per page"), end = { Choice(listOf(15, 30, 50).map { it to "$it" }, App.pageSize) { App.changeSize(it) } })
    Entry(t("Urutan kategori", "Category order"), t("Tahan lalu geser kategorinya di halaman Gratis", "Hold and drag categories on the Free page"), end = {
        if (App.order.isNotEmpty()) Txt(t("Kembalikan", "Reset"), Modifier.clickable { App.changeOrder(emptyList()) }.padding(8.dp), color = look.accent)
    })
}

@Composable
private fun Notices() {
    val context = LocalContext.current
    val allowed = remember(MainActivity.resumes) { Catalog.allowed(context) }
    var offers by remember(MainActivity.resumes) { mutableStateOf(Catalog.enabled(context)) }
    var blocked by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<Boolean?>(null) }
    var wanted by remember { mutableStateOf("") }
    fun apply() {
        val ok = Catalog.allowed(context)
        when (wanted) {
            "test" -> result = Catalog.test(context)
            "offers" -> { Catalog.toggle(context, true); offers = Catalog.enabled(context) }
            "version" -> App.changeAuto(true)
        }
        blocked = if (ok) null else wanted
        MainActivity.resumes++
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { apply() }
    fun request(what: String) {
        wanted = what
        if (Build.VERSION.SDK_INT < 33 || Catalog.allowed(context)) apply() else ask.launch("android.permission.POST_NOTIFICATIONS")
    }
    fun note(what: String, text: String) = if (blocked == what && !allowed) t("Izinkan dulu notifikasi Gratisin di pengaturan Android", "Allow Gratisin notifications in Android settings first") else text
    Entry(t("Promo baru", "New offers"), note("offers", t("Dicek sekitar 6 jam sekali", "Checked about every 6 hours")),
        { if (offers) { Catalog.toggle(context, false); offers = false } else request("offers") }, end = { Toggle(offers) })
    val version = App.auto && allowed
    Entry(t("Versi baru Gratisin", "New Gratisin version"), note("version", t("Dicek sekitar 6 jam sekali, walaupun aplikasinya ditutup", "Checked about every 6 hours, even while the app is closed")),
        { if (version) App.changeAuto(false) else request("version") }, end = { Toggle(version) })
    Entry(t("Coba notifikasi", "Try a notification"), when (result) {
        null -> t("Pastikan notifikasinya muncul di ponselmu", "Make sure notifications show up on your phone")
        true -> t("Sudah dikirim. Coba lihat panel notifikasi", "Sent. Check the notification panel")
        else -> t("Masih diblokir. Izinkan dulu di pengaturan Android", "Still blocked. Allow it in Android settings first")
    }, { request("test") })
    val free = remember(MainActivity.resumes) { (context.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(context.packageName) }
    Entry(t("Penghemat baterai", "Battery optimization"), if (free) t("Sudah dimatikan untuk Gratisin", "Already off for Gratisin")
        else t("Cari Gratisin di daftar, lalu matikan supaya notifikasi tidak telat", "Find Gratisin in the list and turn it off so notifications arrive on time"),
        { Links.start(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) })
}

@Composable
private fun Updates() {
    val context = LocalContext.current
    val ready = App.ready
    val installed = t("Versi ", "Version ") + App.version + " (build " + App.build + ") · "
    Entry(t("Cek pembaruan", "Check for updates"), installed + when {
        App.checking -> t("Mengecek…", "Checking…")
        App.offline -> t("Belum bisa mengecek. Coba lagi nanti", "Could not check. Try again later")
        ready != null -> t("Versi ${ready.version} sudah tersedia", "Version ${ready.version} is available")
        App.release?.newer == true -> t("Versi ${App.release?.version} sedang disiapkan. Coba lagi beberapa menit lagi", "Version ${App.release?.version} is being prepared. Try again in a few minutes")
        App.checkedAt > 0 -> t("Sudah versi terbaru · dicek ", "Up to date · checked ") + App.clock(App.checkedAt)
        else -> t("Belum pernah dicek", "Not checked yet")
    }, { App.checkUpdate() }, end = { Icon(I.REFRESH, look.muted) })
    if (ready != null) {
        Entry(t("Perbarui dalam aplikasi", "Update in the app"), when (App.step) {
            Step.IDLE -> t("Diunduh dan dipasang dari sini. Pengaturanmu tetap ada", "Downloads and installs from here. Your settings stay")
            Step.ALLOW -> t("Izinkan Gratisin memasang aplikasi, lalu kembali ke sini. Pembaruannya lanjut sendiri", "Allow Gratisin to install apps, then come back here. The update continues by itself")
            Step.DOWNLOAD -> t("Mengunduh… ", "Downloading… ") + App.percent + "%"
            Step.CONFIRM -> t("Selesai diunduh. Setujui pemasangannya", "Downloaded. Confirm the installation")
            Step.CANCELED -> t("Pemasangan dibatalkan. Ketuk untuk mencoba lagi", "Installation canceled. Tap to try again")
            Step.FAILED -> when (App.reason) {
                "network" -> t("Unduhan terputus. Cek internetmu, lalu coba lagi", "The download was interrupted. Check your connection and try again")
                "checksum" -> t("Berkas unduhan tidak cocok dengan rilisnya, jadi tidak dipasang. Coba lagi nanti", "The download does not match the release, so it was not installed. Try again later")
                "storage" -> t("Penyimpanan ponsel penuh. Kosongkan sedikit, lalu coba lagi", "Your phone is out of storage. Free some space, then try again")
                "signature" -> t("Gratisin yang terpasang bukan dari halaman rilis GitHub. Copot dulu, lalu pasang APK dari GitHub", "The installed Gratisin did not come from the GitHub releases. Uninstall it, then install the APK from GitHub")
                "blocked" -> t("Pemasangan diblokir ponsel. Pakai Unduh dari GitHub di bawah", "Your phone blocked the installation. Use Download from GitHub below")
                else -> t("Gagal memasang. Coba lagi, atau pakai Unduh dari GitHub di bawah", "Could not install. Try again, or use Download from GitHub below")
            }
        }, { App.update() }, end = { Icon(I.DOWN, look.accent) })
        Entry(t("Unduh dari GitHub", "Download from GitHub"), t("Dibuka di browser ponsel. Setelah selesai, buka berkasnya untuk memasang", "Opens in your phone’s browser. When it is done, open the file to install"),
            { Links.browser(context, Uri.parse(ready.url)) }, end = { Icon(I.OUT, look.accent) })
    }
}

@Composable
private fun Sources() {
    val context = LocalContext.current
    fun many(prefix: String): String = App.count(prefix).let { if (it > 0) "$it" + t(" promo", " offers") else "" }
    @Composable fun source(icon: String, name: String, url: String, key: String, note: String) {
        // Only sources that the gathered data really uses are listed, so switching one on needs no app update.
        val h = App.health.optJSONObject(key) ?: if (key == "Server") JSONObject() else return
        val ok = h.optBoolean("ok")
        val old = ok && System.currentTimeMillis() - h.optLong("changed") > 7 * 86_400_000L
        val (color, state) = when {
            App.busy -> look.muted to t("Mengecek…", "Checking…")
            !h.has("tried") -> look.muted to t("Belum dicek", "Not checked")
            !ok -> look.bad to t("Tidak tersambung", "Not connected")
            old -> look.bad to t("Lama tidak berubah", "No recent changes")
            else -> look.good to t("Tersambung", "Connected")
        }
        Entry(name, "$state · " + if (h.has("synced")) t("sinkron ", "synced ") + App.clock(h.getLong("synced")) + (if (note.isEmpty()) "" else " · $note") else t("belum pernah sinkron", "never synced"),
            { Links.open(context, url) }, { Icon(icon, look.accent) }) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        }
    }
    source(I.CLOUD, t("Server data Gratisin", "Gratisin data server"), Config.REPO + "/tree/data", "Server", "")
    source(I.GAME, "GamerPower", "https://www.gamerpower.com/", "GamerPower", many("gp-"))
    source(I.TAG, "Epic Games", "https://store.epicgames.com/free-games", "Epic", many("epic-").ifEmpty { if (App.soon.isEmpty()) "" else "${App.soon.size}" + t(" segera hadir", " coming soon") })
    source(I.PLAY, "AppSales", "https://www.app-sales.net/nowfree/", "AppSales", many("play-"))
    source(I.PHONE, "CheapCharts", "https://www.cheapcharts.com/us/itunes/apps/currently-free", "CheapCharts", many("ios-"))
    source(I.GAME, "LootScraper", "https://github.com/eikowagenknecht/lootscraper", "LootScraper", many("loot-"))
    source(I.MONEY, t("Kurs dolar", "Dollar rate"), "https://www.exchangerate-api.com", "ExchangeRate", if (App.rate > 0) App.rupiah(App.rate) else "")
    Entry(t("Cek semua sumber sekarang", "Check all sources now"), t("Daftar promo ikut diperbarui", "This also refreshes the offers"), { App.load() })
}

private fun share(context: Context) {
    val text = t("Gratisin mengumpulkan game dan aplikasi yang sedang gratis. Unduh di ", "Gratisin collects games and apps that are free right now. Get it at ") + Config.REPO + "/releases/latest"
    Links.start(context, Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
}

/* ---------- longer texts, from assets/text.js ---------- */
private var file: String? = null
@Composable
internal fun texts(name: String): JSONArray {
    val context = LocalContext.current
    return remember(name) {
        val all = file ?: context.assets.open("text.js").bufferedReader().use { it.readText() }.also { file = it }
        JSONArray(all.substringAfter("const $name="))
    }
}
private fun JSONArray.pairs(): List<Pair<Any, JSONArray>> = List(length()) { getJSONArray(it).let { p -> p.get(0) to p.getJSONArray(1) } }
@Composable
private fun Heading(text: String) = Txt(text, Modifier.padding(top = 18.dp, bottom = 4.dp), 1.02f, bold = true)

/** Opens from the version number in the settings, and by itself after an update. */
@Composable
internal fun News(behind: Backdrop) {
    BackHandler { App.news = false }
    val close = t("Tutup", "Close")
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .28f)).pointerInput(Unit) { detectTapGestures { App.news = false } }.safeDrawingPadding().padding(20.dp), Alignment.Center) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().fillMaxHeight(.84f).pointerInput(Unit) { detectTapGestures { } }.floating(behind, 28.dp, 24.dp, .84f, .50f)) {
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Txt(t("Yang baru", "What’s new"), Modifier.weight(1f), 1.05f, bold = true)
                IconButton(I.CLOSE, close) { App.news = false }
            }
            Line()
            val versions = texts("RELEASES").pairs()
            LazyColumn(Modifier.padding(horizontal = 16.dp)) {
                items(versions) { (version, lines) ->
                    Heading(t("Versi ", "Version ") + version)
                    for (i in 0 until lines.length()) Row(Modifier.padding(vertical = 3.dp), Arrangement.spacedBy(8.dp)) { Txt("•", color = look.muted); Txt(pick(lines.get(i))) }
                }
                item { Box(Modifier.size(16.dp)) }
            }
        }
    }
}

@Composable
internal fun PrivacyScreen() = Scroll {
    TopBar(t("Kebijakan privasi", "Privacy policy"))
    Txt(t("Berlaku sejak 29 Desember 2026", "Effective 29 December 2026"), size = .8f, color = look.muted)
    for ((title, text) in texts("PRIVACY").pairs()) { Heading(pick(title)); Txt(pick(text)) }
}

@Composable
internal fun AboutScreen() = Scroll {
    val context = LocalContext.current
    TopBar(t("Tentang Gratisin", "About Gratisin"))
    Txt(t("Gratisin mengumpulkan promo game dan aplikasi gratis untuk Android. Aplikasi ini dibuat oleh Enggar Hakim dan kodenya terbuka untuk siapa saja.",
        "Gratisin collects free game and app offers for Android. It is open source and made by Enggar Hakim."))
    Heading(t("Proyek", "Project"))
    Entry("GitHub", t("Versi ", "Version ") + App.version, { Links.open(context, Config.REPO) }, end = { Icon(I.OUT, look.muted) })
    Credits("ABOUT")
}

/** The licence of Gratisin itself, then those of the fonts, icons, and libraries in it. */
@Composable
internal fun LicensesScreen() = Scroll {
    TopBar(t("Lisensi", "License"))
    Txt(t("Kode Gratisin memakai lisensi MIT. Kamu boleh memakai, mengubah, dan membagikannya asalkan pemberitahuan hak ciptanya tetap disertakan.",
        "Gratisin’s code uses the MIT license. You may use, change, and share it as long as the copyright notice stays included."))
    Credits("LICENSES")
}

@Composable
private fun Credits(name: String) {
    val context = LocalContext.current
    for ((title, rows) in texts(name).pairs()) {
        Heading(pick(title))
        for (i in 0 until rows.length()) {
            val row = rows.getJSONArray(i)
            val target = row.getString(1)
            var license by remember(target) { mutableStateOf("") }
            // Addresses starting with a slash are licence files in the app.
            if (target.startsWith("/")) {
                Entry(row.getString(0), pick(row.get(2)), { license = if (license.isEmpty()) context.assets.open(target.drop(1)).bufferedReader().use { it.readText() } else "" })
                if (license.isNotEmpty()) Txt(license, size = .76f)
            } else Entry(row.getString(0), pick(row.get(2)), { Links.open(context, target) }, end = { Icon(I.OUT, look.muted) })
        }
    }
}

@Composable
internal fun ReportScreen() = Scroll {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var kind by App.draft.kind
    var title by App.draft.title
    var text by App.draft.text
    var email by App.draft.email
    var sending by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val kinds = listOf("bug" to t("Masalah", "Problem"), "idea" to t("Saran", "Suggestion"), "request" to t("Permintaan", "Request"))
    fun send() {
        val subject = title.trim()
        val body = text.trim()
        val reply = email.trim()
        if (subject.length < 5 || body.length < 10) { note = t("Judulnya minimal 5 huruf dan detailnya minimal 10 huruf, ya.", "The title needs at least 5 characters and the details at least 10."); return }
        if (reply.isNotEmpty() && !Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+").matches(reply)) { note = t("Alamat emailnya sepertinya belum benar.", "That email address does not look right."); return }
        sending = true
        note = t("Mengirim…", "Sending…")
        val device = "Android " + Build.VERSION.RELEASE + " · " + Build.MANUFACTURER + " " + Build.MODEL
        scope.launch {
            val sent = withContext(Dispatchers.IO) {
                try {
                    Remote.report(JSONObject().put("type", kind).put("title", subject).put("text", body).put("email", reply).put("version", App.version).put("device", device))
                    true
                } catch (e: Exception) { false }
            }
            if (sent) {
                title = ""; text = ""; email = ""
                note = t("Sudah terkirim. Terima kasih, ya!", "Sent. Thank you!")
            } else {
                val mail = Uri.parse("mailto:" + Config.MAIL + "?subject=" + Uri.encode("[Gratisin] " + kinds.first { it.first == kind }.second + ": " + subject) +
                    "&body=" + Uri.encode(body.take(3000) + "\n\n---\nGratisin " + App.version + " · " + device))
                note = if (Links.start(context, Intent(Intent.ACTION_SENDTO, mail))) t("Belum bisa terkirim otomatis. Lanjutkan lewat aplikasi email, isinya sudah disiapkan.", "Could not send it automatically. Continue in your email app, the message is ready.")
                    else t("Belum bisa terkirim. Cek internetmu, lalu coba lagi.", "Could not send it. Check your connection and try again.")
            }
            sending = false
        }
    }
    TopBar(t("Lapor masalah atau beri saran", "Report a problem or suggestion"))
    Choice(kinds, kind, Modifier.fillMaxWidth(), true) { kind = it }
    Field(t("Judul", "Title"), title) { title = it.take(100) }
    Field(t("Ceritakan detailnya", "Tell us the details"), text, false) { text = it.take(4000) }
    Field(t("Email kamu (boleh dikosongkan)", "Your email (optional)"), email) { email = it.take(120) }
    MainButton(t("Kirim", "Send"), enabled = !sending) { send() }
    Txt(note.ifEmpty { t("Laporan dikirim ke email pengembang bersama versi aplikasi dan model ponsel. Isi emailmu kalau ingin dibalas.",
        "Reports go to the developer’s email with the app version and phone model. Add your email if you want a reply.") }, size = .8f, color = look.muted)
}
@Composable
private fun Field(label: String, value: String, single: Boolean = true, onChange: (String) -> Unit) {
    Txt(label, Modifier.padding(top = 12.dp, bottom = 4.dp), .86f, look.muted)
    BasicTextField(value, onChange, Modifier.fillMaxWidth().heightIn(min = if (single) 44.dp else 130.dp).glass(CARD).padding(horizontal = 14.dp, vertical = 11.dp).semantics { contentDescription = label },
        textStyle = style(), singleLine = single, cursorBrush = SolidColor(look.accent))
}
