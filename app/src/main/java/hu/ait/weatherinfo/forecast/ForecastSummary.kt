package hu.ait.weatherinfo.forecast

import android.content.res.Resources
import hu.ait.data.entities.ForecastEntry
import hu.ait.data.entities.ForecastResponse
import hu.ait.weatherinfo.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * The single most useful thing about the next 12 hours, as data
 * (turned into words by [toText], so it can be translated).
 * Times are already formatted in the city's local time, e.g. "16:00".
 */
sealed interface Headline {
    data class StormsAround(val time: String) : Headline
    data class SnowFrom(val time: String) : Headline
    data class SnowUntil(val time: String) : Headline
    object SnowAllDay : Headline
    data class RainFrom(val time: String) : Headline
    data class RainUntil(val time: String) : Headline
    object RainAllDay : Headline
    data class Windy(val gustKmh: Int) : Headline
    data class TurningColder(val temp: Int, val time: String) : Headline
    data class WarmingUp(val temp: Int, val time: String) : Headline
    object Dry : Headline
}

/**
 * Turns the forecast into one plain sentence, so people get a decision
 * ("take an umbrella") instead of numbers to interpret.
 *
 * Priority, most important first: storms, snow, rain, strong wind, a big temperature swing, dry.
 * Pure Kotlin (no Android), so it's unit tested.
 */
object ForecastSummary {
    const val HOURS_AHEAD = 12
    const val WET_MM = 0.3                  // less than this in 3 hours doesn't count as rain/snow
    const val WINDY_GUST_KMH = 50.0
    const val BIG_SWING_C = 6.0

    private const val MS_TO_KMH = 3.6

    fun headline(forecast: ForecastResponse, nowSeconds: Long): Headline {
        // The step happening now, plus the steps in the next 12 hours
        val window = forecast.list
            .filter { it.dt > nowSeconds - 3 * 3600 && it.dt <= nowSeconds + HOURS_AHEAD * 3600 }
            .sortedBy { it.dt }
        if (window.isEmpty()) return Headline.Dry

        val offset = forecast.city.timezone
        fun time(entry: ForecastEntry) = formatTime(entry.dt, offset)

        window.firstOrNull { it.isStorm() }?.let { return Headline.StormsAround(time(it)) }

        precipitation(window, ForecastEntry::isSnowy)?.let { (startIndex, endIndex) ->
            return when {
                startIndex > 0 -> Headline.SnowFrom(time(window[startIndex]))
                endIndex != null -> Headline.SnowUntil(time(window[endIndex]))
                else -> Headline.SnowAllDay
            }
        }

        precipitation(window, ForecastEntry::isRainy)?.let { (startIndex, endIndex) ->
            return when {
                startIndex > 0 -> Headline.RainFrom(time(window[startIndex]))
                endIndex != null -> Headline.RainUntil(time(window[endIndex]))
                else -> Headline.RainAllDay
            }
        }

        val maxGust = window.maxOf { (it.wind.gust ?: it.wind.speed) * MS_TO_KMH }
        if (maxGust >= WINDY_GUST_KMH) return Headline.Windy(maxGust.roundToInt())

        val now = window.first().main.temp
        val coldest = window.minBy { it.main.temp }
        val warmest = window.maxBy { it.main.temp }
        if (now - coldest.main.temp >= BIG_SWING_C) return Headline.TurningColder(coldest.main.temp.roundToInt(), time(coldest))
        if (warmest.main.temp - now >= BIG_SWING_C) return Headline.WarmingUp(warmest.main.temp.roundToInt(), time(warmest))

        return Headline.Dry
    }

    /**
     * Where wet weather starts in the window, and the first dry step after it (null if it never stops).
     * Null if nothing wet at all.
     */
    private fun precipitation(window: List<ForecastEntry>, isWet: (ForecastEntry) -> Boolean): Pair<Int, Int?>? {
        val start = window.indexOfFirst(isWet)
        if (start < 0) return null
        val end = (start + 1 until window.size).firstOrNull { !isWet(window[it]) }
        return start to end
    }

    fun formatTime(unixSeconds: Long, timezoneOffsetSeconds: Int): String =
        SimpleDateFormat("HH:mm", Locale.getDefault())
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date((unixSeconds + timezoneOffsetSeconds) * 1000L))
}

// OpenWeatherMap condition codes: 2xx storm, 3xx drizzle, 5xx rain, 6xx snow
private fun ForecastEntry.codes() = weather.map { it.id }
private fun ForecastEntry.isStorm() = codes().any { it in 200..232 }
private fun ForecastEntry.isSnowy() = (snow?.threeHours ?: 0.0) >= ForecastSummary.WET_MM || codes().any { it in 600..622 }
private fun ForecastEntry.isRainy() = (rain?.threeHours ?: 0.0) >= ForecastSummary.WET_MM || codes().any { it in 300..321 || it in 500..531 }


/** The sentence shown on cards, the details screen and the widget. */
fun Headline.toText(resources: Resources): String = when (this) {
    is Headline.StormsAround -> resources.getString(R.string.headline_storms, time)
    is Headline.SnowFrom -> resources.getString(R.string.headline_snow_from, time)
    is Headline.SnowUntil -> resources.getString(R.string.headline_snow_until, time)
    Headline.SnowAllDay -> resources.getString(R.string.headline_snow_all)
    is Headline.RainFrom -> resources.getString(R.string.headline_rain_from, time)
    is Headline.RainUntil -> resources.getString(R.string.headline_rain_until, time)
    Headline.RainAllDay -> resources.getString(R.string.headline_rain_all)
    is Headline.Windy -> resources.getString(R.string.headline_windy, gustKmh)
    is Headline.TurningColder -> resources.getString(R.string.headline_colder, temp, time)
    is Headline.WarmingUp -> resources.getString(R.string.headline_warmer, temp, time)
    Headline.Dry -> resources.getString(R.string.headline_dry)
}
