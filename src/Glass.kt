package id.nggr.gratisin

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toIntSize

/* The glass look. Android 13 and later blur and bend what lies behind, Android 12 only blurs, and older versions get a nearly solid surface. */

/** Roundness of cards, and of controls. */
internal val CARD = RoundedCornerShape(22.dp)
internal val PILL = RoundedCornerShape(22.dp)

/** Height in pixels that the floating navigation bar covers, so pages can end above it. */
internal var barHeight by mutableIntStateOf(0)
@Composable
internal fun barSpace(): Dp = with(LocalDensity.current) { barHeight.toDp() }

/** What a pane of glass shows through. */
internal class Backdrop(val layer: GraphicsLayer) { var origin by mutableStateOf(Offset.Zero) }
@Composable
internal fun rememberBackdrop(): Backdrop { val layer = rememberGraphicsLayer(); return remember(layer) { Backdrop(layer) } }

/** Keeps a picture of this content for the glass that lies over it. */
internal fun Modifier.behindGlass(b: Backdrop) = onGloballyPositioned { b.origin = it.positionInRoot() }.drawWithContent {
    b.layer.record { this@drawWithContent.drawContent() }
    drawLayer(b.layer)
}

/** A bright rim that fades along the edge, like light falling on glass from above. */
@Composable
private fun rim() = Brush.linearGradient(
    if (look.light) listOf(Color.White, look.ink.copy(alpha = .10f), look.ink.copy(alpha = .05f), Color.White)
    else listOf(Color.White.copy(alpha = .38f), Color.White.copy(alpha = .07f), Color.White.copy(alpha = .05f), Color.White.copy(alpha = .22f)))

/** Glass that lies directly on the background: cards, fields, and buttons. */
@Composable
internal fun Modifier.glass(shape: Shape = PILL, color: Color = look.glass) = clip(shape).background(color).border(1.dp, rim(), shape)

/** How opaque glass is at the chosen transparency: solid at 0, normal at 50, and least at 100. */
internal fun veil(solid: Float, normal: Float, least: Float, clear: Int): Float =
    if (clear <= 50) solid + (normal - solid) * clear / 50f else normal + (least - normal) * (clear - 50) / 50f

/** Glass that floats over other content. tint is how much of its own color it normally has, and least how much it keeps so that text on it stays readable. */
@Composable
internal fun Modifier.floating(b: Backdrop, radius: Dp, blur: Dp, tint: Float, least: Float): Modifier {
    val shape = RoundedCornerShape(radius)
    // Without blur, text behind the glass would run through the text on it.
    if (Build.VERSION.SDK_INT < 31) return clip(shape).background(look.card.copy(alpha = veil(1f, .96f, .88f, look.clear))).border(1.dp, rim(), shape)
    val pane = rememberGraphicsLayer()
    var at by remember { mutableStateOf(Offset.Zero) }
    val bg = look.bg
    val color = (if (look.light) Color.White else look.card).copy(alpha = veil(1f, tint, least, look.clear))
    return onGloballyPositioned { at = it.positionInRoot() }.clip(shape).drawBehind {
        pane.renderEffect = effect(size.width, size.height, radius.toPx().coerceAtMost(size.minDimension / 2), blur.toPx())
        pane.record(size = size.toIntSize()) {
            drawRect(bg)
            translate(b.origin.x - at.x, b.origin.y - at.y) { drawLayer(b.layer) }
        }
        drawLayer(pane)
        drawRect(color)
    }.border(1.dp, rim(), shape)
}

@RequiresApi(31)
private fun effect(width: Float, height: Float, radius: Float, blur: Float): androidx.compose.ui.graphics.RenderEffect {
    val soft = RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP)
    return (if (Build.VERSION.SDK_INT >= 33) Lens.over(soft, width, height, radius) else soft).asComposeRenderEffect()
}

/** Bends the picture near the rim, as the rounded edge of thick glass does. */
@RequiresApi(33)
private object Lens {
    private const val CODE = """
uniform shader content;
uniform float2 size;
uniform float radius;
half4 main(float2 p) {
    float2 c = size / 2;
    float2 q = abs(p - c) - c + radius;
    float inside = radius - length(max(q, 0)) - min(max(q.x, q.y), 0);
    float depth = min(radius, 60.0);
    float t = clamp(1 - inside / depth, 0, 1);
    float2 n = q.x > 0 && q.y > 0 ? normalize(q) : (q.x > q.y ? float2(1, 0) : float2(0, 1));
    float2 bend = n * sign(p - c) * (1 - sqrt(1 - t * t)) * depth * 0.9;
    half4 o = content.eval(p - bend);
    o.r = content.eval(p - bend * 0.9).r;
    o.b = content.eval(p - bend * 1.1).b;
    return o;
}"""
    fun over(first: RenderEffect, width: Float, height: Float, radius: Float): RenderEffect {
        val shader = RuntimeShader(CODE)
        shader.setFloatUniform("size", width, height)
        shader.setFloatUniform("radius", radius)
        return RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(shader, "content"), first)
    }
}

/** Soft light in the accent color, so the glass has something to show. OLED stays black to save power. */
@Composable
internal fun Modifier.glow(): Modifier {
    val bg = look.bg
    val accent = look.accent
    if (bg == Color.Black) return background(bg)
    val strong = if (look.light) .20f else .24f
    return background(bg).drawBehind {
        fun spot(x: Float, y: Float, r: Float, a: Float) = drawRect(Brush.radialGradient(listOf(accent.copy(alpha = a), accent.copy(alpha = 0f)), Offset(size.width * x, size.height * y), size.width * r))
        spot(1f, .04f, .85f, strong)
        spot(0f, .48f, .75f, strong * .6f)
        spot(.9f, .95f, .8f, strong * .8f)
    }
}
