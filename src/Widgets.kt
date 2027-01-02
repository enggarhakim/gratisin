package id.nggr.gratisin

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import id.nggr.gratisin.App.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

/** Outline icons, drawn on a 24 by 24 grid. */
internal object I {
    const val BACK = "M15 5l-7 7 7 7"
    const val NEXT = "M9 5l7 7-7 7"
    const val OUT = "M8 16 17 7M9 7h8v8"
    const val CLOSE = "M6 6l12 12M18 6 6 18"
    const val REFRESH = "M20 10a8 8 0 1 0-1 7M20 4v6h-6"
    const val SEARCH = "M17 10a7 7 0 1 1-14 0a7 7 0 0 1 14 0M15 15l6 6"
    const val GAME = "M7 8h10a4 4 0 0 1 4 4l.5 4a2.4 2.4 0 0 1-4.5 1l-1-2H8l-1 2a2.4 2.4 0 0 1-4.5-1L3 12a4 4 0 0 1 4-4zM8 10.5v3M6.5 12h3M16 12h.01"
    const val PHONE = "M7 3h10v18H7zM11 18h2"
    const val PLAY = "M6 4l13 8-13 8z"
    const val TAG = "M4 4h8l8 8-8 8-8-8zM8 8h.01"
    const val CLOUD = "M7 18h10a4 4 0 0 0 .5-8A6 6 0 0 0 6 9.5a4.3 4.3 0 0 0 1 8.5z"
    const val MONEY = "M3 7h18v11H3zM12 10v5M7 12.5h.01M17 12.5h.01"
    const val ALL = "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z"
    const val GIFT = "M4 12h16v8H4zM3 8h18v4H3zM12 8v12M12 8C4 8 6 1 12 8c6-7 8 0 0 0"
    const val UNLOCK = "M5 11h14v10H5zM8 11V7a4 4 0 0 1 7.7-1.5M12 15v2"
    const val CONSOLE = "M7 6h10v12H7zM7 6H5a3 3 0 0 0-3 3v6a3 3 0 0 0 3 3h2M17 6h2a3 3 0 0 1 3 3v6a3 3 0 0 1-3 3h-2M4.5 10h.01M19.5 14h.01"
    const val LOOK = "M12 3a9 9 0 1 0 0 18zM12 3a9 9 0 0 1 0 18"
    const val LIST = "M9 6h11M9 12h11M9 18h11M4 6h.01M4 12h.01M4 18h.01"
    const val BELL = "M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 21h4"
    const val DOWN = "M12 4v11M7 10.5l5 5 5-5M5 20h14"
    const val MORE = "M5 12h.01M12 12h.01M19 12h.01"
    const val MINUS = "M6 12h12"
    const val PLUS = "M6 12h12M12 6v12"
    const val FONT = "M3 19 8.5 5 14 19M5 14h7M21 12v7M21 15.5a2.8 3.5 0 1 1-5.6 0a2.8 3.5 0 0 1 5.6 0"
    const val GLOBE = "M21 12a9 9 0 1 1-18 0a9 9 0 0 1 18 0M3 12h18M12 3c4 4 4 14 0 18M12 3c-4 4-4 14 0 18"
    const val SHARE = "M20.6 5.5a2.6 2.6 0 1 1-5.2 0a2.6 2.6 0 0 1 5.2 0M8.6 12a2.6 2.6 0 1 1-5.2 0a2.6 2.6 0 0 1 5.2 0M20.6 18.5a2.6 2.6 0 1 1-5.2 0a2.6 2.6 0 0 1 5.2 0M8.3 10.8 15.7 6.7M8.3 13.2l7.4 4.1"
    const val INFO = "M21 12a9 9 0 1 1-18 0a9 9 0 0 1 18 0M12 11v5M12 8h.01"
    const val BOOK = "M12 6c-2-1.5-5-2-9-2v14c4 0 7 .5 9 2 2-1.5 5-2 9-2V4c-4 0-7 .5-9 2zM12 6v14"
    const val CHAT = "M4 4h16v12h-9l-5 4v-4H4zM12 7.5v3M12 13h.01"
    const val SHIELD = "M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6zM8.8 12l2.3 2.3 4.2-4.4"
    const val SETTINGS = "M4 7h9M19 7h1M4 17h1M11 17h9M18.6 7a2.6 2.6 0 1 1-5.2 0a2.6 2.6 0 0 1 5.2 0M10.6 17a2.6 2.6 0 1 1-5.2 0a2.6 2.6 0 0 1 5.2 0"
}

private val shapes = HashMap<String, Path>()
@Composable
internal fun Icon(path: String, color: Color = look.ink, size: Dp = 20.dp, box: Float = 24f, solid: Boolean = false) {
    val shape = shapes.getOrPut(path) { PathParser().parsePathString(Core.arcs(path)).toPath() }
    Canvas(Modifier.size(size)) {
        scale(this.size.width / box, Offset.Zero) {
            drawPath(shape, color, style = if (solid) Fill else Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** size is relative to the normal text size. */
@Composable
internal fun Txt(text: String, modifier: Modifier = Modifier, size: Float = 1f, color: Color = look.ink, bold: Boolean = false, lines: Int = Int.MAX_VALUE,
    strike: Boolean = false, align: TextAlign = TextAlign.Unspecified, font: FontFamily = look.font) =
    BasicText(text, modifier, style(size, color).merge(TextStyle(fontWeight = if (bold) FontWeight(600) else null, textAlign = align, fontFamily = font,
        textDecoration = if (strike) TextDecoration.LineThrough else null)), maxLines = lines, overflow = TextOverflow.Ellipsis)
@Composable
internal fun style(size: Float = 1f, color: Color = look.ink) = TextStyle(color = color, fontSize = (14.4f * size * App.textSize / 100f).sp, fontFamily = look.font, lineHeight = 1.4.em)

@Composable
internal fun IconButton(path: String, name: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Box(modifier.size(44.dp).clip(CircleShape).clickable(enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = name }, Alignment.Center) {
        Icon(path, if (enabled) look.ink else look.ink.copy(alpha = .3f))
    }

@Composable
internal fun Line() = Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))

@Composable
internal fun MainButton(text: String, icon: String? = null, enabled: Boolean = true, onClick: () -> Unit) =
    Row(Modifier.padding(top = 12.dp, bottom = 6.dp).fillMaxWidth().heightIn(min = 48.dp)
        .glass(CARD, look.accent.copy(alpha = if (enabled) 1f else .5f)).clickable(enabled, role = Role.Button, onClick = onClick).padding(10.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        Txt(text, color = look.on, bold = true)
        if (icon != null) Icon(icon, look.on)
    }

/** Title, optional note, and whatever belongs at the end. */
@Composable
internal fun Entry(title: String, note: String = "", onClick: (() -> Unit)? = null, start: @Composable () -> Unit = {}, end: @Composable () -> Unit = { Icon(I.NEXT, look.muted) }) {
    Row((if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        start()
        Column(Modifier.weight(1f)) {
            Txt(title)
            if (note.isNotEmpty()) Txt(note, size = .8f, color = look.muted)
        }
        end()
    }
    Line()
}

/** A row of choices of which one is active. Wide ones continue on a second row when large text does not fit. */
@Composable
internal fun <T> Choice(options: List<Pair<T, String>>, value: T, modifier: Modifier = Modifier, wide: Boolean = false, onPick: (T) -> Unit) =
    FlowRow(modifier.glass()) {
        for ((v, name) in options) Pill(name, v == value, if (wide) Modifier.weight(1f) else Modifier) { onPick(v) }
    }
@Composable
private fun Pill(name: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) =
    Box(modifier.clip(PILL).background(if (active) look.accent else Color.Transparent).clickable(onClick = onClick).semantics { selected = active }
        .heightIn(min = 38.dp).padding(horizontal = 9.dp), Alignment.Center) {
        Txt(name, size = .86f, color = if (active) look.on else look.ink, lines = 1)
    }

/** Picks a percentage in steps of five, by dragging, tapping, or with the buttons at both ends. onPick runs while dragging, onDone when the finger lifts. */
@Composable
internal fun Slider(name: String, value: Int, range: IntRange, onPick: (Int) -> Unit, onDone: (Int) -> Unit = {}) {
    val now by rememberUpdatedState(value)
    val pick by rememberUpdatedState(onPick)
    val done by rememberUpdatedState(onDone)
    fun set(v: Int) { val next = v.coerceIn(range); if (next != now) pick(next); done(next) }
    val accent = look.accent
    val rest = look.line
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(I.MINUS, name + t(", kecilkan", ", smaller"), enabled = value > range.first) { set(value - STEP) }
        Canvas(Modifier.weight(1f).height(44.dp).semantics {
            contentDescription = name
            stateDescription = "$value%"
            progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.first.toFloat()..range.last.toFloat(), (range.last - range.first) / STEP - 1)
            setProgress { set((it / STEP).roundToInt() * STEP); true }
        }.pointerInput(range) {
            fun at(x: Float): Int {
                val edge = KNOB.toPx()
                val part = ((x - edge) / (size.width - 2 * edge)).coerceIn(0f, 1f)
                return range.first + ((range.last - range.first) * part / STEP).roundToInt() * STEP
            }
            awaitEachGesture {
                val down = awaitFirstDown()
                // A vertical move scrolls the page instead.
                val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                var last = now
                if (drag != null) {
                    last = at(drag.position.x); pick(last)
                    horizontalDrag(drag.id) { it.consume(); val next = at(it.position.x); if (next != last) { last = next; pick(next) } }
                    done(last)
                } else if (currentEvent.changes.all { !it.pressed && !it.isConsumed }) { last = at(down.position.x); pick(last); done(last) }
            }
        }) {
            val edge = KNOB.toPx()
            val y = center.y
            val x = edge + (size.width - 2 * edge) * (value - range.first) / (range.last - range.first)
            drawLine(rest, Offset(edge, y), Offset(size.width - edge, y), 4.dp.toPx(), StrokeCap.Round)
            drawLine(accent, Offset(edge, y), Offset(x, y), 4.dp.toPx(), StrokeCap.Round)
            // A drop of glass around a solid core.
            drawCircle(accent.copy(alpha = .30f), edge * 1.35f, Offset(x, y))
            drawCircle(accent, edge * .8f, Offset(x, y))
            drawCircle(Color.White.copy(alpha = .7f), edge * 1.35f, Offset(x, y), style = Stroke(1.dp.toPx()))
        }
        IconButton(I.PLUS, name + t(", besarkan", ", larger"), enabled = value < range.last) { set(value + STEP) }
    }
}
private const val STEP = 5
private val KNOB = 10.dp

@Composable
internal fun Toggle(on: Boolean) = Box(Modifier.size(44.dp, 26.dp).clip(CircleShape).background(if (on) look.accent else look.line).border(1.dp, Color.White.copy(alpha = .18f), CircleShape).padding(3.dp)) {
    Box(Modifier.offset(x = if (on) 18.dp else 0.dp).size(20.dp).clip(CircleShape).background(if (on) look.on else look.ink))
}

/** Offer pictures, kept in memory and in the cache folder that Android may empty. */
private object Pictures {
    private val memory = object : LruCache<String, ImageBitmap>(12_000_000) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }
    private val lines = Semaphore(6)
    private val APPLE = Regex("^https://[\\w-]+\\.mzstatic\\.com/.*")
    private fun allowed(url: String) = listOf("https://www.gamerpower.com/offers/", "https://cdn1.epicgames.com/", "https://lh3.googleusercontent.com/").any { url.startsWith(it) } ||
        APPLE.matches(url)

    fun known(url: String, width: Int): ImageBitmap? = memory.get("$width $url")
    suspend fun load(c: Context, url: String, width: Int): ImageBitmap? {
        if (!allowed(url)) return null
        return try {
            lines.withPermit { withContext(Dispatchers.IO) { read(c, url, width) } }?.also { memory.put("$width $url", it) }
        } catch (e: java.io.IOException) { null }
    }
    private fun read(c: Context, url: String, width: Int): ImageBitmap? {
        val dir = File(c.cacheDir, "gambar").apply { mkdirs() }
        val file = File(dir, UUID.nameUUIDFromBytes(url.toByteArray()).toString())
        val data = if (file.exists()) file.readBytes() else Remote.bytes(url).also { fresh ->
            dir.listFiles()?.takeIf { it.size > 400 }?.sortedBy { it.lastModified() }?.take(200)?.forEach { it.delete() }
            val part = File.createTempFile("unduh", null, dir)
            part.writeBytes(fresh)
            part.renameTo(file)
        }
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, o)
        o.inSampleSize = 1
        while (o.outWidth / (o.inSampleSize * 2) >= width) o.inSampleSize *= 2
        o.inJustDecodeBounds = false
        return BitmapFactory.decodeByteArray(data, 0, data.size, o)?.asImageBitmap()
    }
}

/** The picture of an offer, or an icon while there is none. width is in pixels. */
@Composable
internal fun Art(url: String, icon: String, width: Int, modifier: Modifier) {
    val context = LocalContext.current
    val picture by key(url) { produceState(Pictures.known(url, width)) { if (value == null) value = Pictures.load(context, url, width) } }
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(look.card), Alignment.Center) {
        picture?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } ?: Icon(icon, look.muted)
    }
}
