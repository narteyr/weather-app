package hu.ait.weatherinfo.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** What kind of weather to draw (picks the glyph). */
enum class WeatherKind { Sun, Moon, Clouds, Rain, Storm, Snow, Mist }

/**
 * One city's color block: a bold [container] color, and the [content] color
 * (ink or paper) that reads best on top of it.
 */
@Immutable
data class WeatherTone(
    val kind: WeatherKind,
    val container: Color,
    val content: Color,
) {
    /** True when the block is dark, so status bar icons should be light. */
    val isDark: Boolean get() = content == Paper

    companion object {
        /**
         * Picks the tone from OpenWeatherMap's `weather[0].main` ("Clear", "Rain", ...)
         * and its icon code, whose last letter is "d" for day or "n" for night.
         */
        fun forWeather(condition: String?, iconCode: String?): WeatherTone {
            val night = iconCode?.endsWith("n") == true
            return when (condition?.lowercase()) {
                "clear" -> if (night) WeatherTone(WeatherKind.Moon, Indigo, Paper)
                           else WeatherTone(WeatherKind.Sun, Coral, Ink)
                "clouds" -> if (night) WeatherTone(WeatherKind.Clouds, Slate, Paper)
                            else WeatherTone(WeatherKind.Clouds, Cornflower, Ink)
                "rain", "drizzle" -> WeatherTone(WeatherKind.Rain, Teal, Paper)
                "thunderstorm" -> WeatherTone(WeatherKind.Storm, Plum, Paper)
                "snow" -> WeatherTone(WeatherKind.Snow, Ice, Ink)
                else -> WeatherTone(WeatherKind.Mist, Stone, Ink)     // mist, fog, haze, smoke...
            }
        }
    }
}
