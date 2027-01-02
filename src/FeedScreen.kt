package id.nggr.gratisin

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import id.nggr.gratisin.App.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/** Remembers where a part of the screen is, for the quick guide. */
internal fun Modifier.spot(name: String) = onGloballyPositioned { App.spots[name] = it.boundsInRoot() }

private var logos: JSONObject? = null
/** Store logos come from assets/icons.js, the rest are outline icons. */
@Composable
private fun Mark(category: String, color: Color) {
    val context: Context = LocalContext.current
    val all = remember { logos ?: JSONObject(context.assets.open("icons.js").bufferedReader().use { it.readText() }.substringAfter("LOGOS=")).also { logos = it } }
    val logo: JSONArray? = all.optJSONArray(category)
    if (logo != null) Icon(logo.getString(1), color, 15.dp, logo.getDouble(0).toFloat(), true)
    else Icon(when (category) { "Bonus" -> I.GIFT; "DRM-Free" -> I.UNLOCK; "Nintendo" -> I.CONSOLE; else -> I.ALL }, color, 15.dp)
}

@Composable
internal fun FeedScreen(list: LazyListState) {
    // busy is a key because offers also end while the list itself stays the same.
    val live = remember(App.groups, App.busy) { App.live() }
    val cards = remember(live, App.query, App.store, App.sort, App.order) { App.cards(live) }
    val pages = maxOf(1, (cards.size + App.pageSize - 1) / App.pageSize)
    val at = App.current.coerceIn(0, pages - 1)
    val scope = rememberCoroutineScope()
    val turn = { step: Int -> App.current = at + step; scope.launch { list.scrollToItem(0) }; Unit }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), list) {
        item { Header() }
        item { Search() }
        item { Stores(live) }
        item {
            Row(Modifier.spot("bar").fillMaxWidth().height(42.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Sort()
                if (pages > 1) Pager(at, pages, turn)
            }
            Line()
        }
        val status = when {
            App.busy && live.isEmpty() -> t("Memuat promo. Pertama kali bisa agak lama…", "Loading offers. The first time can take a while…")
            App.busy -> ""
            App.failed.isNotEmpty() -> t("Tidak bisa memperbarui ", "Could not refresh ") + App.failed.joinToString() + t(". Data terakhir yang ditampilkan.", ". Showing the last saved data.")
            cards.isEmpty() -> t("Tidak ada promo di sini.", "No offers here.")
            else -> ""
        }
        if (status.isNotEmpty()) item { Txt(status, Modifier.padding(vertical = 14.dp), .9f, look.muted); Line() }
        items(cards.drop(at * App.pageSize).take(App.pageSize), { it.first.id }) { Item(it) }
        if (pages > 1) item { Row(Modifier.fillMaxWidth(), Arrangement.Center) { Pager(at, pages, turn) } }
        val next = if (App.store == "Epic Games Store" && App.query.isBlank()) App.soon.filter { it.end > System.currentTimeMillis() } else emptyList()
        if (next.isNotEmpty()) item {
            Txt(t("Segera gratis di Epic Games", "Free soon on Epic Games"), Modifier.padding(top = 20.dp, bottom = 6.dp), bold = true)
            for (s in next) Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), Arrangement.spacedBy(11.dp), Alignment.CenterVertically) {
                Art(s.image, I.GAME, 160, Modifier.size(54.dp))
                Column(Modifier.weight(1f)) {
                    Txt(s.title, bold = true, lines = 1)
                    Txt(t("Mulai ", "From ") + App.clock(s.start) + t(" sampai ", " to ") + App.clock(s.end), size = .8f, color = look.muted)
                }
            }
        }
        item { Box(Modifier.height(20.dp)) }
    }
}

@Composable
private fun Header() {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Txt("Gratisin", size = 1.4f, bold = true)
            Txt(if (App.busy) t("Memperbarui…", "Refreshing…") else if (App.updated > 0) t("Diperbarui ", "Updated ") + App.clock(App.updated) else t("Belum diperbarui", "Not updated yet"),
                size = .78f, color = look.muted)
        }
        IconButton(I.REFRESH, t("Muat ulang", "Refresh"), Modifier.spot("refresh"), !App.busy) { App.load() }
    }
    val ready = App.ready
    if (ready != null && App.auto) Txt(t("Versi ${ready.version} sudah tersedia. Ketuk untuk memperbarui.", "Version ${ready.version} is available. Tap to update."),
        Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp)).border(1.dp, look.accent, RoundedCornerShape(8.dp))
            .clickable(role = Role.Button) { App.showUpdate() }.padding(10.dp), .9f, look.accent)
}

@Composable
private fun Search() = BasicTextField(App.query, { App.query = it; App.current = 0 }, Modifier.fillMaxWidth(), textStyle = style(), singleLine = true, cursorBrush = SolidColor(look.accent)) { field ->
    Row(Modifier.fillMaxWidth().height(44.dp).border(1.dp, look.line, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Icon(I.SEARCH, look.muted)
        Box(Modifier.weight(1f)) {
            if (App.query.isEmpty()) Txt(t("Cari game atau aplikasi", "Search games or apps"), color = look.muted, lines = 1)
            field()
        }
    }
}

/** Categories. Hold one, then drag it to change the order. */
@Composable
private fun Stores(live: List<List<Offer>>) {
    val count = HashMap<String, Int>()
    for (g in live) for (c in g.flatMapTo(HashSet()) { it.tags }) count[c] = (count[c] ?: 0) + 1
    var order by remember(App.order) { mutableStateOf(App.sequence) }
    var drag by remember { mutableStateOf<String?>(null) }
    var finger by remember { mutableStateOf(Offset.Zero) }
    val places = remember { HashMap<String, Rect>() }
    val haptic = LocalHapticFeedback.current
    Box(Modifier.spot("stores").padding(vertical = 10.dp).pointerInput(App.order) {
        val drop = { if (drag != null) { drag = null; App.changeOrder(order) } }
        detectDragGesturesAfterLongPress(onDragStart = { p ->
            finger = p
            drag = places.entries.firstOrNull { p in it.value }?.key
            if (drag != null) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }, onDragEnd = drop, onDragCancel = drop) { change, _ ->
            change.consume()
            finger = change.position
            val moved = drag
            val over = places.entries.firstOrNull { finger in it.value }?.key
            if (moved != null && over != null && over != moved) order = order.toMutableList().apply { val to = indexOf(over); remove(moved); add(to, moved) }
        }
    }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("", t("Semua", "All"), live.size)
            for (c in order) key(c) {
                Chip(c, App.CATEGORIES.getValue(c), count[c] ?: 0, Modifier.onGloballyPositioned { places[c] = it.boundsInParent() }.alpha(if (c == drag) .3f else 1f))
            }
        }
        drag?.let { c ->
            Box(Modifier.offset { IntOffset(finger.x.roundToInt() - 40.dp.roundToPx(), finger.y.roundToInt() - 44.dp.roundToPx()) }.clip(RoundedCornerShape(6.dp)).background(look.card)) {
                Chip(c, App.CATEGORIES.getValue(c), count[c] ?: 0)
            }
        }
    }
}
@Composable
private fun Chip(category: String, name: String, count: Int, modifier: Modifier = Modifier) {
    val active = category == App.store
    val ink = if (active) look.on else if (count > 0) look.ink else look.muted
    val shape = RoundedCornerShape(6.dp)
    Row(modifier.clip(shape).background(if (active) look.accent else Color.Transparent).border(1.dp, if (active) look.accent else look.line, shape)
        .clickable { App.store = category; App.current = 0 }.semantics { selected = active }.padding(horizontal = 9.dp, vertical = 8.dp),
        Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
        Mark(category, ink)
        Txt("$name ($count)", size = .84f, color = ink, lines = 1)
    }
}

@Composable
private fun Sort() {
    var open by remember { mutableStateOf(false) }
    val options = listOf("" to if (App.order.isNotEmpty()) t("Sesuai urutan kategori", "By category order") else t("Langsung ke toko dulu", "Direct offers first"),
        "value" to t("Harga tertinggi", "Highest price"), "end" to t("Segera berakhir", "Ending soon"), "az" to "A–Z", "za" to "Z–A")
    Box {
        Row(Modifier.clickable(role = Role.DropdownList) { open = true }.padding(vertical = 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            Txt(options.first { it.first == App.sort }.second, size = .88f, lines = 1)
            Icon("M6 9l6 6 6-6", look.muted, 15.dp)
        }
        if (open) Popup(onDismissRequest = { open = false }, properties = PopupProperties(focusable = true)) {
            Sized { Column(Modifier.clip(RoundedCornerShape(8.dp)).background(look.card).border(1.dp, look.line, RoundedCornerShape(8.dp)).width(230.dp)) {
                for ((v, name) in options) Txt(name, Modifier.clickable { App.sort = v; App.current = 0; open = false }.fillMaxWidth().padding(13.dp),
                    color = if (v == App.sort) look.accent else look.ink, bold = v == App.sort)
            } }
        }
    }
}

@Composable
private fun Pager(at: Int, pages: Int, turn: (Int) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    IconButton(I.BACK, t("Sebelumnya", "Previous"), enabled = at > 0) { turn(-1) }
    Txt("${at + 1} / $pages", size = .84f, color = look.muted)
    IconButton(I.NEXT, t("Berikutnya", "Next"), enabled = at + 1 < pages) { turn(1) }
}

@Composable
private fun Price(o: Offer, size: Float) = Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
    if (o.dollars > 0 && App.rate > 0) Txt("≈" + App.rupiah(o.dollars * App.rate), size = size * .93f, color = look.muted, strike = true)
    Txt("Rp0", size = size, color = look.accent, bold = true)
}
private fun picture(o: Offer) = if (o.mobile) I.PHONE else I.GAME

@Composable
private fun Item(card: Card) {
    val o = card.first
    Row(Modifier.clickable { App.detail(card) }.fillMaxWidth().padding(vertical = 9.dp), Arrangement.spacedBy(11.dp), Alignment.CenterVertically) {
        Art(o.thumbnail, picture(o), 160, Modifier.size(54.dp))
        Column(Modifier.weight(1f)) {
            Txt(o.name, bold = true, lines = 1)
            Txt((if (o.type == "DLC" || o.type == "Early Access") o.type + " · " else "") + App.route(o), size = .8f, color = look.muted, lines = 1)
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Price(o, .84f)
                if (o.ends.isNotEmpty()) Txt(t("s.d. ", "until ") + App.day(o.ends, false), size = .78f, color = look.muted, align = TextAlign.End)
            }
        }
    }
    Line()
}

@Composable
internal fun TopBar(title: String) = Row(Modifier.offset(x = (-12).dp).padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    IconButton(I.BACK, t("Kembali", "Back")) { App.back() }
    Txt(title, size = 1.25f, bold = true)
}

@Composable
internal fun DetailScreen(card: Card) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 20.dp)) {
    val o = card.first
    TopBar("")
    if (o.mobile) Art(o.image, picture(o), 220, Modifier.size(72.dp)) else Art(o.image, picture(o), 800, Modifier.fillMaxWidth().aspectRatio(2.15f))
    Txt(o.name, Modifier.padding(top = 12.dp, bottom = 12.dp), 1.4f, bold = true)
    for (offer in card.offers) key(offer.id) { OfferSection(offer) }
}

@Composable
private fun OfferSection(o: Offer) {
    val context = LocalContext.current
    Line()
    Column(Modifier.padding(vertical = 14.dp)) {
        Price(o, 1f)
        Txt(listOf(if (o.type == "Mobile") "" else o.type, o.publisher, if (o.ends.isEmpty()) t("tanpa tanggal akhir", "no end date") else t("sampai ", "until ") + App.day(o.ends, true))
            .filter { it.isNotEmpty() }.joinToString(" · "), size = .8f, color = look.muted)
        MainButton(if (o.mobile || o.store != null) t("Buka di ", "Open in ") + App.place(o) else t("Buka halaman klaim", "Open claim page"), I.OUT) { Links.open(context, o.link) }
        Txt(App.route(o) + if (o.mobile) t(". Pastikan harganya masih gratis sebelum memasang.", ". Check that it is still free before installing.") else "", size = .8f, color = look.muted)

        // null while loading, when it failed, or when the app is in English.
        val words by produceState<Pair<String?, String?>?>(null, o, App.english) {
            value = null
            if (!App.english) value = withContext(Dispatchers.IO) { translated(context, o, o.description) to translated(context, o, o.instructions) }
        }
        var original by remember(o) { mutableStateOf(false) }
        val done = words?.takeIf { !original }
        if (words?.first != null || words?.second != null)
            Txt(if (original) "Lihat terjemahan" else "Diterjemahkan otomatis. Lihat teks asli", Modifier.clickable { original = !original }.padding(top = 14.dp, bottom = 4.dp), .8f, look.accent)
        Body(t("Deskripsi", "Description"), done?.first ?: o.description)
        Body(t("Cara klaim", "How to claim"), done?.second ?: o.instructions)
    }
}
private fun translated(c: Context, o: Offer, text: String): String? = if (text.isEmpty()) null else try {
    Remote.translate(c, text, if (o.mobile) "Autodetect" else "en").trim().takeIf { it.isNotEmpty() && it != text }
} catch (e: Exception) { null }

@Composable
private fun Body(title: String, text: String) {
    if (text.isEmpty()) return
    Txt(title, Modifier.padding(top = 16.dp, bottom = 4.dp), .88f, bold = true)
    SelectionContainer { Txt(text) }
}
