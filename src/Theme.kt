package id.nggr.gratisin

import android.content.res.AssetManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density

/** name: on dark, on light */
internal val ACCENTS = linkedMapOf(
    "mint" to (0xff91d8b6 to 0xff116b4e), "lime" to (0xffb9dd62 to 0xff4c6600), "cyan" to (0xff68d0e2 to 0xff006475), "blue" to (0xff93bdfc to 0xff1d58ad),
    "violet" to (0xffc4acfb to 0xff6440b0), "pink" to (0xfff29ac3 to 0xffa3306a), "orange" to (0xfffbab74 to 0xff944400), "amber" to (0xffefc452 to 0xff735400))
/** name: label, file in assets */
internal val FONTS = linkedMapOf("inter" to ("Inter" to "Inter"),
    "jakarta" to ("Plus Jakarta Sans" to "Jakarta"), "cousine" to ("Cousine" to "Cousine"))

/** Percentages the two size sliders offer. Every slider moves in steps of five. */
internal val TEXT_SIZES = 80..140
internal val DISPLAY_SIZES = 80..125
/** Percentages of the transparency slider. */
internal val CLEAR = 0..100

private val families = HashMap<String, FontFamily>()
internal fun family(assets: AssetManager, name: String): FontFamily = families.getOrPut(name) {
    val file = FONTS.getValue(name).second + ".ttf"
    // Cousine has one weight, so Android thickens it itself.
    if (name == "cousine") FontFamily(Font(file, assets))
    else FontFamily(listOf(400, 600).map { Font(file, assets, FontWeight(it), FontStyle.Normal, FontVariation.Settings(FontVariation.weight(it))) })
}

internal class Look(val light: Boolean, val bg: Color, val card: Color, val line: Color, val ink: Color, val muted: Color, val good: Color, val bad: Color,
    val accent: Color, val font: FontFamily, val clear: Int) {
    /** The color of glass that lies on the background. */
    val glass = Color.White.copy(alpha = if (light) veil(.95f, .55f, .12f, clear) else veil(.16f, .07f, .015f, clear))
    val on = if (light) Color.White else Color(0xff17191c)
}
internal val LocalLook = compositionLocalOf<Look> { error("No look") }
internal val look: Look @Composable get() = LocalLook.current

/** Enlarges or shrinks everything by the chosen display size. Dialogs and popups start from Android's own size, so they need this again. */
@Composable
internal fun Sized(percent: Int = App.display, content: @Composable () -> Unit) {
    val real = LocalContext.current.resources.displayMetrics.density
    CompositionLocalProvider(LocalDensity provides Density(real * percent / 100f, LocalDensity.current.fontScale), content = content)
}

@Composable
internal fun Themed(activity: ComponentActivity, content: @Composable () -> Unit) {
    val assets = LocalContext.current.assets
    val mode = if (App.mode == "system") (if (isSystemInDarkTheme()) "dim" else "light") else App.mode
    val now = remember(mode, App.accent, App.font, App.clear) {
        val (dark, light) = ACCENTS.getValue(App.accent)
        val f = family(assets, App.font)
        when (mode) {
            "light" -> Look(true, Color(0xfffaf9f7), Color(0xfff0eeea), Color(0xffd9d5ce), Color(0xff1d1c1a), Color(0xff625f59), Color(0xff24834a), Color(0xffc23a26), Color(light), f, App.clear)
            "oled" -> Look(false, Color.Black, Color(0xff0e0e0f), Color(0xff2b2b2d), Color(0xfff2f2f2), Color(0xffa6a6a8), Color(0xff5fbf7f), Color(0xffe8705c), Color(dark), f, App.clear)
            else -> Look(false, Color(0xff17191c), Color(0xff202327), Color(0xff34383d), Color(0xffe8e9eb), Color(0xffa3a8ae), Color(0xff5fbf7f), Color(0xffe8705c), Color(dark), f, App.clear)
        }
    }
    LaunchedEffect(now.bg) {
        val bg = now.bg.toArgb()
        val bars = if (now.light) SystemBarStyle.light(bg, 0xff1d1c1a.toInt()) else SystemBarStyle.dark(bg)
        activity.enableEdgeToEdge(bars, bars)
        activity.window.decorView.setBackgroundColor(bg)
        // Read before the next start draws anything.
        Catalog.prefs(activity).edit().putInt("bg", bg).apply()
    }
    CompositionLocalProvider(LocalLook provides now) { Sized(content = content) }
}
