package hu.ait.weatherinfo.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import hu.ait.weatherinfo.R
import hu.ait.weatherinfo.ui.theme.Ink
import hu.ait.weatherinfo.ui.theme.Paper
import hu.ait.weatherinfo.ui.theme.WeatherKind
import hu.ait.weatherinfo.ui.theme.WeatherTone
import hu.ait.weatherinfo.ui.theme.drawWeatherGlyph
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Canvas as ComposeCanvas

/** The three widgets in the picker. */
enum class WidgetVariant { SMALL, MEDIUM, LARGE }

/** Everything a widget shows, read from the widget's saved state. */
data class WidgetData(
    val city: String,
    val temp: Int,
    val high: Int,
    val low: Int,
    val condition: String,
    val conditionMain: String,
    val icon: String,
    val headline: String?,
    val feelsLike: Int,
    val humidity: Int,
    val windKmh: Int,
    val sunrise: String,
    val sunset: String,
)

/**
 * Draws a widget as an image, so it looks exactly like the city cards in the app:
 * the same Fraunces / DM Sans fonts, colors, spacing and weather glyph.
 * (Home-screen widgets can't use an app's own fonts directly, but an image of the card can.)
 */
object WidgetRenderer {

    fun render(context: Context, data: WidgetData?, variant: WidgetVariant, widthDp: Float, heightDp: Float): Bitmap {
        // Capped density keeps the image small enough for the launcher's memory limit
        val d = min(context.resources.displayMetrics.density, 2.75f)
        val w = (widthDp * d).roundToInt().coerceAtLeast(1)
        val h = (heightDp * d).roundToInt().coerceAtLeast(1)
        val bitmap = createBitmap(w, h)
        val canvas = Canvas(bitmap)
        val fonts = Fonts(context)

        val tone = data?.let { WeatherTone.forWeather(it.conditionMain, it.icon) }
        val bg = tone?.container ?: Ink
        val fg = tone?.content ?: Paper

        // Rounded block, same corners as the cards
        val corner = 28 * d
        val clip = Path().apply { addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), corner, corner, Path.Direction.CW) }
        canvas.clipPath(clip)
        canvas.drawColor(bg.toArgb())

        if (data == null) {
            drawLoading(canvas, context, fonts, fg, d, w)
            return bitmap
        }

        when (variant) {
            WidgetVariant.SMALL -> drawSmall(canvas, data, tone!!, fonts, fg, d, w, h)
            WidgetVariant.MEDIUM -> drawCard(canvas, data, tone!!, fonts, fg, d, w, h)
            WidgetVariant.LARGE -> drawLarge(canvas, data, tone!!, fonts, fg, d, w, h)
        }
        return bitmap
    }

    // ---- Layouts ----

    /** 4x2: a copy of the city card (CityCard.kt): city, heads-up line, temperature, condition, H/L. */
    private fun drawCard(canvas: Canvas, data: WidgetData, tone: WeatherTone, f: Fonts, fg: Color, d: Float, w: Int, h: Int) {
        val glyph = 170 * d
        drawGlyph(canvas, tone.kind, fg, d, x = w - glyph + 48 * d, y = -44 * d, size = glyph)

        val left = 22 * d
        val right = w - 18 * d
        val top = 18 * d
        val bottom = h - 18 * d

        var y = top + text(canvas, data.city, f.frauncesSemiBold, 23, d, fg, left, top, right - left - 40 * d, letterSpacing = -0.01f)
        data.headline?.let {
            multiline(canvas, it, f.dmSansMedium, 13, d, fg.copy(alpha = 0.8f), left, y + 2 * d, (right - left) * 0.8f, maxLines = 2)
        }

        // Bottom row: temperature left, condition + H/L right
        val tempPaint = paint(f.frauncesLight, 64, d, fg, letterSpacing = -0.03f)
        canvas.drawText("${data.temp}°", left, bottom - tempPaint.descent() * 0.4f, tempPaint)

        val hl = paint(f.dmSansMedium, 13, d, fg.copy(alpha = 0.75f)).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(highLow(data), right, bottom - hl.descent(), hl)
        val cond = paint(f.dmSansBold, 15, d, fg).apply { textAlign = Paint.Align.RIGHT }
        val condText = TextUtils.ellipsize(data.condition, cond, 150 * d, TextUtils.TruncateAt.END).toString()
        canvas.drawText(condText, right, bottom - hl.descent() - hl.textSize * 1.25f, cond)
    }

    /** 2x2: city, big temperature, condition, with the glyph filling the corner. */
    private fun drawSmall(canvas: Canvas, data: WidgetData, tone: WeatherTone, f: Fonts, fg: Color, d: Float, w: Int, h: Int) {
        val glyph = w * 0.85f
        drawGlyph(canvas, tone.kind, fg, d, x = w - glyph * 0.62f, y = -glyph * 0.18f, size = glyph)

        val pad = 16 * d
        text(canvas, data.city, f.frauncesSemiBold, 18, d, fg, pad, pad, w - 2 * pad, letterSpacing = -0.01f)

        val cond = paint(f.dmSansMedium, 12, d, fg.copy(alpha = 0.8f))
        val condBaseline = h - pad - cond.descent()
        canvas.drawText(TextUtils.ellipsize(data.condition, cond, w - 2 * pad, TextUtils.TruncateAt.END).toString(), pad, condBaseline, cond)

        val temp = paint(f.frauncesLight, 54, d, fg, letterSpacing = -0.03f)
        canvas.drawText("${data.temp}°", pad, condBaseline - cond.textSize * 1.3f, temp)
    }

    /** 4x4: the card on top, then four tiles: feels like, humidity, wind, sunrise / sunset. */
    private fun drawLarge(canvas: Canvas, data: WidgetData, tone: WeatherTone, f: Fonts, fg: Color, d: Float, w: Int, h: Int) {
        val cardHeight = (176 * d).roundToInt().coerceAtMost((h * 0.55f).roundToInt())
        canvas.save()
        canvas.clipRect(0, 0, w, cardHeight)
        drawCard(canvas, data, tone, f, fg, d, w, cardHeight)
        canvas.restore()

        val pad = 14 * d
        val gap = 10 * d
        val gridTop = cardHeight.toFloat()
        val tileW = (w - 2 * pad - gap) / 2
        val tileH = (h - gridTop - pad - gap) / 2
        val tiles = listOf(
            R.string.feels_like to "${data.feelsLike}°",
            R.string.humidity to "${data.humidity}%",
            R.string.wind to "${data.windKmh} km/h",
            R.string.sun to "${data.sunrise} · ${data.sunset}",
        )
        val tileFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg.copy(alpha = 0.10f).toArgb() }
        tiles.forEachIndexed { i, (label, value) ->
            val x = pad + (i % 2) * (tileW + gap)
            val y = gridTop + (i / 2) * (tileH + gap)
            canvas.drawRoundRect(RectF(x, y, x + tileW, y + tileH), 20 * d, 20 * d, tileFill)
            val inner = 14 * d
            // Uppercase label, like the tiles on the details screen
            text(canvas, f.context.getString(label).uppercase(), f.dmSansBold, 10, d, fg.copy(alpha = 0.7f), x + inner, y + inner, tileW - 2 * inner, letterSpacing = 0.12f)
            val valuePaint = paint(f.frauncesRegular, if (i == 3) 17 else 23, d, fg, letterSpacing = -0.02f)
            canvas.drawText(
                TextUtils.ellipsize(value, valuePaint, tileW - 2 * inner, TextUtils.TruncateAt.END).toString(),
                x + inner, y + tileH - inner - valuePaint.descent(), valuePaint
            )
        }
    }

    private fun drawLoading(canvas: Canvas, context: Context, f: Fonts, fg: Color, d: Float, w: Int) {
        val pad = 16 * d
        val y = pad + text(canvas, context.getString(R.string.app_name), f.frauncesSemiBold, 18, d, fg, pad, pad, w - 2 * pad)
        text(canvas, context.getString(R.string.widget_loading), f.dmSansMedium, 12, d, fg.copy(alpha = 0.7f), pad, y + 4 * d, w - 2 * pad)
    }

    // ---- Drawing helpers ----

    /** The glyph at 14% opacity, drawn as one layer so overlapping shapes don't show seams. */
    private fun drawGlyph(canvas: Canvas, kind: WeatherKind, color: Color, d: Float, x: Float, y: Float, size: Float) {
        val layer = canvas.saveLayerAlpha(x, y, x + size, y + size, (0.14f * 255).roundToInt())
        canvas.translate(x, y)
        CanvasDrawScope().draw(Density(d), LayoutDirection.Ltr, ComposeCanvas(canvas), Size(size, size)) {
            // A still frame; storms show their bolt
            drawWeatherGlyph(kind, color, flash = 1f)
        }
        canvas.restoreToCount(layer)
    }

    /** One line, ellipsized to [maxWidth]. Returns the line height used. */
    private fun text(
        canvas: Canvas, value: String, font: Typeface, sp: Int, d: Float, color: Color,
        x: Float, top: Float, maxWidth: Float, letterSpacing: Float = 0f,
    ): Float {
        val p = paint(font, sp, d, color, letterSpacing)
        val shown = TextUtils.ellipsize(value, p, maxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(shown, x, top - p.ascent(), p)
        return p.descent() - p.ascent()
    }

    private fun multiline(
        canvas: Canvas, value: String, font: Typeface, sp: Int, d: Float, color: Color,
        x: Float, top: Float, width: Float, maxLines: Int,
    ) {
        val p = paint(font, sp, d, color)
        val layout = StaticLayout.Builder.obtain(value, 0, value.length, p, width.roundToInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        canvas.withTranslation(x, top) { layout.draw(this) }
    }

    private fun paint(font: Typeface, sp: Int, d: Float, color: Color, letterSpacing: Float = 0f) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font
            textSize = sp * d
            this.color = color.toArgb()
            this.letterSpacing = letterSpacing
        }

    private fun highLow(data: WidgetData) = "H ${data.high}°  ·  L ${data.low}°"

    private class Fonts(val context: Context) {
        val frauncesLight: Typeface = ResourcesCompat.getFont(context, R.font.fraunces_light)!!
        val frauncesRegular: Typeface = ResourcesCompat.getFont(context, R.font.fraunces_regular)!!
        val frauncesSemiBold: Typeface = ResourcesCompat.getFont(context, R.font.fraunces_semibold)!!
        val dmSansBold: Typeface = ResourcesCompat.getFont(context, R.font.dmsans_bold)!!
        val dmSansMedium: Typeface = ResourcesCompat.getFont(context, R.font.dmsans_medium)!!
    }
}
