package hu.ait.weatherinfo.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.sin

/**
 * Big, flat, animated weather shapes, drawn in code (no image files):
 * a slowly spinning sun, a bobbing moon with twinkling stars, drifting clouds,
 * falling rain and snow, a flashing storm bolt, and sliding mist.
 *
 * Drawn fully opaque and faded as one layer by [alpha], so overlapping shapes
 * (like the circles that make a cloud) don't show darker seams.
 */
@Composable
fun WeatherGlyph(
    kind: WeatherKind,
    color: Color,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
) {
    val transition = rememberInfiniteTransition(label = "glyph")
    val spin by transition.animateFloat(
        0f, 360f, infiniteRepeatable(tween(48000, easing = LinearEasing)), label = "spin"
    )
    val fall by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "fall"
    )
    val drift by transition.animateFloat(
        -1f, 1f, infiniteRepeatable(tween(7000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "drift"
    )
    // A quick double flash every few seconds
    val flash by transition.animateFloat(
        0f, 0f,
        infiniteRepeatable(keyframes {
            durationMillis = 3600
            0f at 0
            0f at 2600
            1f at 2680
            0.15f at 2780
            1f at 2860
            0f at 3200
        }),
        label = "flash"
    )

    Canvas(modifier = modifier.graphicsLayer { this.alpha = alpha }) {
        drawWeatherGlyph(kind, color, spin, fall, drift, flash)
    }
}

/**
 * Draws one glyph filling this DrawScope. Shared by the animated [WeatherGlyph] and the
 * home-screen widget, which draws a still frame (default animation values) into an image.
 */
fun DrawScope.drawWeatherGlyph(
    kind: WeatherKind,
    color: Color,
    spin: Float = 0f,
    fall: Float = 0.35f,
    drift: Float = 0f,
    flash: Float = 0f,
) {
    val s = size.minDimension
    val c = center
    when (kind) {
        WeatherKind.Sun -> drawSun(c, s * 0.5f, spin, color)
        WeatherKind.Moon -> drawMoon(c, s * 0.5f, drift, color)
        WeatherKind.Clouds -> {
            drawCloud(Offset(c.x + drift * s * 0.05f, c.y + s * 0.06f), s * 0.9f, color)
            drawCloud(Offset(c.x + s * 0.22f - drift * s * 0.06f, c.y - s * 0.22f), s * 0.5f, color)
        }
        WeatherKind.Rain -> {
            drawCloud(Offset(c.x, c.y - s * 0.16f), s * 0.85f, color)
            drawDrops(c, s, fall, color, snow = false)
        }
        WeatherKind.Snow -> {
            drawCloud(Offset(c.x, c.y - s * 0.16f), s * 0.85f, color)
            drawDrops(c, s, fall, color, snow = true)
        }
        WeatherKind.Storm -> {
            drawBolt(c, s, color.copy(alpha = flash))
            drawCloud(Offset(c.x, c.y - s * 0.16f), s * 0.85f, color)
        }
        WeatherKind.Mist -> drawMist(c, s, drift, color)
    }
}


private fun DrawScope.drawSun(c: Offset, r: Float, spin: Float, color: Color) {
    drawCircle(color, radius = r * 0.52f, center = c)
    rotate(spin, pivot = c) {
        for (i in 0 until 12) {
            rotate(i * 30f, pivot = c) {
                drawLine(
                    color = color,
                    start = Offset(c.x, c.y - r * 0.68f),
                    end = Offset(c.x, c.y - r * 0.95f),
                    strokeWidth = r * 0.10f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun DrawScope.drawMoon(c: Offset, r: Float, drift: Float, color: Color) {
    val bob = Offset(0f, drift * r * 0.05f)
    val disc = Path().apply { addOval(Rect(c + bob, r * 0.7f)) }
    val bite = Path().apply { addOval(Rect(c + bob + Offset(r * 0.36f, -r * 0.24f), r * 0.58f)) }
    drawPath(Path.combine(PathOperation.Difference, disc, bite), color)

    // Three stars that twinkle out of step with each other
    val stars = listOf(Offset(0.55f, -0.6f), Offset(0.78f, 0.05f), Offset(0.35f, -0.15f))
    stars.forEachIndexed { i, p ->
        val twinkle = 0.35f + 0.65f * ((sin((drift + i * 0.7f) * PI).toFloat() + 1f) / 2f)
        drawCircle(color.copy(alpha = twinkle), radius = r * (0.05f + i * 0.012f), center = c + Offset(p.x * r, p.y * r))
    }
}

/** A cloud made from three circles on a rounded base. [w] is its width. */
private fun DrawScope.drawCloud(c: Offset, w: Float, color: Color) {
    drawCircle(color, radius = w * 0.20f, center = c + Offset(-w * 0.24f, w * 0.02f))
    drawCircle(color, radius = w * 0.27f, center = c + Offset(w * 0.02f, -w * 0.10f))
    drawCircle(color, radius = w * 0.18f, center = c + Offset(w * 0.27f, w * 0.04f))
    drawRoundRect(
        color = color,
        topLeft = c + Offset(-w * 0.44f, 0f),
        size = Size(w * 0.88f, w * 0.22f),
        cornerRadius = CornerRadius(w * 0.11f)
    )
}

/** Rain streaks or snowflakes falling under a cloud, looping forever. */
private fun DrawScope.drawDrops(c: Offset, s: Float, fall: Float, color: Color, snow: Boolean) {
    val top = c.y + s * 0.10f
    val depth = s * 0.42f
    for (i in 0 until 7) {
        val x = c.x + (i - 3) * s * 0.12f
        // Each drop starts at a different point of the loop so they don't fall in lines
        val progress = ((if (snow) fall * 0.5f else fall) + i * 0.37f) % 1f
        val y = top + progress * depth
        val fade = 1f - progress            // fades as it falls
        if (snow) {
            val sway = sin((progress * 2f + i) * PI).toFloat() * s * 0.02f
            drawCircle(color.copy(alpha = fade), radius = s * 0.025f, center = Offset(x + sway, y))
        } else {
            drawLine(
                color = color.copy(alpha = fade),
                start = Offset(x, y),
                end = Offset(x - s * 0.03f, y + s * 0.09f),
                strokeWidth = s * 0.03f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawBolt(c: Offset, s: Float, color: Color) {
    val bolt = Path().apply {
        moveTo(c.x + s * 0.04f, c.y)
        lineTo(c.x - s * 0.10f, c.y + s * 0.22f)
        lineTo(c.x + s * 0.01f, c.y + s * 0.22f)
        lineTo(c.x - s * 0.06f, c.y + s * 0.42f)
        lineTo(c.x + s * 0.13f, c.y + s * 0.15f)
        lineTo(c.x + s * 0.02f, c.y + s * 0.15f)
        close()
    }
    drawPath(bolt, color)
}

private fun DrawScope.drawMist(c: Offset, s: Float, drift: Float, color: Color) {
    val widths = listOf(0.80f, 0.60f, 0.86f, 0.52f)
    widths.forEachIndexed { i, w ->
        val shift = (if (i % 2 == 0) drift else -drift) * s * 0.07f
        drawRoundRect(
            color = color,
            topLeft = Offset(c.x - s * w / 2f + shift, c.y - s * 0.30f + i * s * 0.18f),
            size = Size(s * w, s * 0.09f),
            cornerRadius = CornerRadius(s * 0.045f)
        )
    }
}
