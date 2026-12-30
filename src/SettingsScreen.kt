package id.nggr.gratisin

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import id.nggr.gratisin.App.pick
import id.nggr.gratisin.App.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Composable
internal fun Scroll(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 20.dp), content = content)

/** One square on the settings page. fresh puts a dot on it. */
private class Tile(val icon: String, val name: String, val fresh: Boolean = false, val open: () -> Unit)

/** Squares in groups. A square opens its options in a popup, or goes straight to its page. */
@Composable
internal fun SettingsScreen() {
    val context = LocalContext.current
    fun popup(key: String): () -> Unit = { App.topic = key }
    Scroll {
        Txt(t("Pengaturan", "Settings"), Modifier.padding(top = 14.dp, bottom = 12.dp), 1.4f, bold = true)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Group(t("Tampilan", "Appearance"),
                Tile(I.LOOK, t("Tema", "Theme"), open = popup("theme")),
                Tile(I.FONT, t("Huruf", "Text"), open = popup("text")),
                Tile(I.GLOBE, t("Bahasa", "Language"), open = popup("language")))
            Group(t("Promo", "Offers"),
                Tile(I.LIST, t("Daftar promo", "Offer list"), open = popup("list")),
                Tile(I.BELL, t("Notifikasi", "Notifications"), open = popup("notice")),
                Tile(I.CLOUD, t("Sumber data", "Data sources"), open = popup("sources")))
            Group(t("Aplikasi", "App"),
                Tile(I.DOWN, t("Pembaruan", "Updates"), App.ready != null, popup("update")),
                Tile(I.SHARE, t("Bagikan", "Share")) { share(context) },
                Tile(I.INFO, t("Tentang", "About")) { App.open(Page.ABOUT) })
            Group(t("Bantuan", "Help"),
                Tile(I.BOOK, t("Panduan", "Guide")) { App.startTour() },
                Tile(I.CHAT, t("Lapor & saran", "Feedback")) { App.open(Page.REPORT) },
                Tile(I.SHIELD, t("Privasi", "Privacy")) { App.open(Page.PRIVACY) })
        }
    }
    when (App.topic) {
        "theme" -> Options(t("Tema dan warna", "Theme and color")) { Theme() }
        "text" -> Options(t("Huruf", "Text")) { Letters() }
        "language" -> Options(t("Bahasa", "Language")) { Language() }
        "list" -> Options(t("Daftar promo", "Offer list")) { Listing() }
        "notice" -> Options(t("Notifikasi", "Notifications")) { Notices() }
        "sources" -> Options(t("Sumber data", "Data sources")) { Sources() }
        "update" -> Options(t("Pembaruan aplikasi", "App updates")) { Updates() }
    }
}

@Composable
private fun Group(title: String, vararg tiles: Tile) = Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(look.card).padding(horizontal = 8.dp).padding(top = 12.dp, bottom = 6.dp)) {
    Txt(title, Modifier.padding(start = 8.dp, bottom = 4.dp), .86f, look.muted, bold = true)
    Row(Modifier.fillMaxWidth()) { for (x in tiles) Square(x, Modifier.weight(1f)) }
}

@Composable
private fun Square(tile: Tile, modifier: Modifier) {
    val news = t("Ada versi baru", "New version available")
    Column(modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = tile.open).semantics { if (tile.fresh) stateDescription = news }.padding(horizontal = 2.dp, vertical = 8.dp),
        Arrangement.spacedBy(7.dp), Alignment.CenterHorizontally) {
        Box {
            Box(Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)).background(look.accent.copy(alpha = .15f)), Alignment.Center) { Icon(tile.icon, look.accent, 26.dp) }
            if (tile.fresh) Box(Modifier.align(Alignment.TopEnd).offset(4.dp, (-4).dp).size(14.dp).clip(CircleShape).background(look.card).padding(2.dp).clip(CircleShape).background(look.bad))
        }
        Txt(tile.name, size = .86f, lines = 2, align = TextAlign.Center)
    }
}

@Composable
private fun Options(title: String, content: @Composable () -> Unit) = Dialog({ App.topic = null }) {
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * .82f).dp).clip(shape).background(look.bg).border(1.dp, look.line, shape)) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(title, Modifier.weight(1f), 1.05f, bold = true)
            IconButton(I.CLOSE, t("Tutup", "Close")) { App.topic = null }
        }
        Line()
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) { content() }
    }
}

@Composable
private fun Label(text: String) = Txt(text, Modifier.padding(top = 12.dp, bottom = 6.dp))

@Composable
private fun Theme() {
    Label(t("Tema", "Theme"))
    Choice(listOf("system" to t("Sistem", "System"), "light" to t("Terang", "Light"), "dim" to t("Redup", "Dim"), "oled" to "OLED"), App.mode, Modifier.fillMaxWidth(), true) { App.changeMode(it) }
    Label(t("Warna aksen", "Accent color"))
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        for ((name, colors) in ACCENTS) Box(Modifier.size(34.dp).clip(CircleShape).border(2.dp, if (name == App.accent) look.ink else Color.Transparent, CircleShape)
            .clickable { App.changeAccent(name) }.semantics { contentDescription = name; selected = name == App.accent }, Alignment.Center) {
            Box(Modifier.size(22.dp).clip(CircleShape).background(Color(if (look.light) colors.second else colors.first)))
        }
    }
    Box(Modifier.size(14.dp))
}

@Composable
private fun Letters() {
    val assets = LocalContext.current.assets
    Label(t("Jenis huruf", "Font"))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((key, font) in FONTS) {
            val active = key == App.font
            Txt(font.first, Modifier.clip(RoundedCornerShape(7.dp)).background(if (active) look.accent else Color.Transparent).border(1.dp, if (active) look.accent else look.line, RoundedCornerShape(7.dp))
                .clickable { App.changeFont(key) }.semantics { selected = active }.padding(horizontal = 11.dp, vertical = 9.dp), color = if (active) look.on else look.ink, font = family(assets, key))
        }
    }
    Label(t("Ukuran huruf", "Text size"))
    Choice(listOf("small" to t("Kecil", "Small"), "normal" to "Normal", "large" to t("Besar", "Large"), "largest" to t("Ekstra", "Extra")), App.textSize, Modifier.fillMaxWidth(), true) { App.changeText(it) }
    Box(Modifier.size(14.dp))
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
    var on by remember(MainActivity.resumes) { mutableStateOf(Catalog.enabled(context)) }
    var blocked by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Boolean?>(null) }
    var testing by remember { mutableStateOf(false) }
    fun apply() {
        if (testing) result = Catalog.test(context) else { Catalog.toggle(context, true); on = Catalog.enabled(context); blocked = !on }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { apply() }
    fun request(test: Boolean) {
        testing = test
        if (Build.VERSION.SDK_INT < 33 || Catalog.allowed(context)) apply() else ask.launch("android.permission.POST_NOTIFICATIONS")
    }
    Entry(t("Promo baru", "New offers"), if (blocked) t("Izinkan dulu notifikasi Gratisin di pengaturan Android", "Allow Gratisin notifications in Android settings first") else t("Dicek sekitar 6 jam sekali", "Checked about every 6 hours"),
        { if (on) { Catalog.toggle(context, false); on = false } else request(false) }, end = { Toggle(on) })
    Entry(t("Coba notifikasi", "Try a notification"), when (result) {
        null -> t("Pastikan notifikasinya muncul di ponselmu", "Make sure notifications show up on your phone")
        true -> t("Sudah dikirim. Coba lihat panel notifikasi", "Sent. Check the notification panel")
        else -> t("Masih diblokir. Izinkan dulu di pengaturan Android", "Still blocked. Allow it in Android settings first")
    }, { request(true) })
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
    Entry(t("Cek otomatis", "Check automatically"), t("Kamu dikabari begitu ada versi baru", "You are told when a new version is out"), { App.changeAuto(!App.auto) }, end = { Toggle(App.auto) })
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
    Entry(t("Yang baru", "What’s new"), t("Perubahan di tiap versi", "Changes in each version"), { App.open(Page.NEWS) })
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
        Entry(name, if (h.has("synced")) t("Sinkron ", "Synced ") + App.clock(h.getLong("synced")) + (if (note.isEmpty()) "" else " · $note") else t("Belum pernah sinkron", "Never synced"),
            { Links.open(context, url) }, { Icon(icon, look.accent) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(color))
                Txt(state, size = .8f, color = look.muted)
            }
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

@Composable
internal fun NewsScreen() = Scroll {
    TopBar(t("Yang baru", "What’s new"))
    for ((version, lines) in texts("RELEASES").pairs()) {
        Heading(t("Versi ", "Version ") + version)
        for (i in 0 until lines.length()) Row(Modifier.padding(vertical = 3.dp), Arrangement.spacedBy(8.dp)) { Txt("•", color = look.muted); Txt(pick(lines.get(i))) }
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
    for ((title, rows) in texts("ABOUT").pairs()) {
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
    BasicTextField(value, onChange, Modifier.fillMaxWidth().heightIn(min = if (single) 44.dp else 130.dp).border(1.dp, look.line, RoundedCornerShape(8.dp)).padding(11.dp).semantics { contentDescription = label },
        textStyle = style(), singleLine = single, cursorBrush = SolidColor(look.accent))
}
