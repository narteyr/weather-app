package hu.ait.weatherinfo.alerts

import hu.ait.data.entities.ForecastResponse
import kotlin.math.floor

/** Each kind of heads-up. All are always watched while alerts are on. */
enum class AlertKind {
    HEAVY_SNOW,
    EXTREME_COLD,
    EXTREME_HEAT,
    THUNDERSTORM,
    STRONG_WIND,
    SUNNY_AND_HOT,
    HEAVY_RAIN,
}

/**
 * One day that crosses a threshold.
 * @param dayIndex days since 1970 in the city's own time zone (so "Thursday" means Thursday there)
 * @param daysAway 0 = today, 1 = tomorrow, up to 5
 * @param value the number that triggered it: mm of snow/rain, °C, or gust in km/h
 */
data class WeatherAlert(
    val kind: AlertKind,
    val dayIndex: Long,
    val daysAway: Int,
    val value: Double,
) {
    /** Stable key so the same event is only ever notified once. */
    val id: String get() = "${kind.name}_$dayIndex"
}

/**
 * Turns a 5-day forecast into the days worth warning about.
 * Pure Kotlin (no Android), so it's easy to unit test.
 */
object AlertRules {
    const val HEAVY_SNOW_MM_PER_DAY = 5.0      // snow amount the API reports for the day
    const val EXTREME_COLD_C = -10.0
    const val EXTREME_HEAT_C = 33.0
    const val STRONG_GUST_KMH = 60.0
    const val SUNNY_HOT_C = 28.0
    const val HEAVY_RAIN_MM_PER_DAY = 15.0
    const val MAX_DAYS_AHEAD = 5

    private const val SECONDS_PER_DAY = 86_400.0
    private const val MS_TO_KMH = 3.6

    // OpenWeatherMap condition codes: https://openweathermap.org/weather-conditions
    private val THUNDERSTORM_CODES = 200..232
    private val HEAVY_SNOW_CODES = setOf(602, 622)
    private val HEAVY_RAIN_CODES = setOf(502, 503, 504, 522)
    private const val CLEAR_SKY_CODE = 800

    fun detect(forecast: ForecastResponse, nowSeconds: Long): List<WeatherAlert> {
        val offset = forecast.city.timezone
        val today = localDay(nowSeconds, offset)

        return forecast.list
            .groupBy { localDay(it.dt, offset) }
            .flatMap { (day, entries) ->
                val daysAway = (day - today).toInt()
                if (daysAway !in 0..MAX_DAYS_AHEAD) return@flatMap emptyList()

                val codes = entries.flatMap { e -> e.weather.map { it.id } }
                val snowMm = entries.sumOf { it.snow?.threeHours ?: 0.0 }
                val rainMm = entries.sumOf { it.rain?.threeHours ?: 0.0 }
                val low = entries.minOf { it.main.tempMin }
                val high = entries.maxOf { it.main.tempMax }
                val gustKmh = entries.maxOf { (it.wind.gust ?: it.wind.speed) * MS_TO_KMH }
                // Hottest clear-sky daytime step ("d" icons are daytime)
                val sunnyHigh = entries
                    .filter { e -> e.weather.any { it.id == CLEAR_SKY_CODE && it.icon.endsWith("d") } }
                    .maxOfOrNull { it.main.tempMax }

                buildList {
                    if (snowMm >= HEAVY_SNOW_MM_PER_DAY || codes.any { it in HEAVY_SNOW_CODES })
                        add(WeatherAlert(AlertKind.HEAVY_SNOW, day, daysAway, snowMm))
                    if (low <= EXTREME_COLD_C)
                        add(WeatherAlert(AlertKind.EXTREME_COLD, day, daysAway, low))
                    if (high >= EXTREME_HEAT_C)
                        add(WeatherAlert(AlertKind.EXTREME_HEAT, day, daysAway, high))
                    if (codes.any { it in THUNDERSTORM_CODES })
                        add(WeatherAlert(AlertKind.THUNDERSTORM, day, daysAway, 0.0))
                    if (gustKmh >= STRONG_GUST_KMH)
                        add(WeatherAlert(AlertKind.STRONG_WIND, day, daysAway, gustKmh))
                    // Extreme heat already covers very hot sunny days, so don't send both
                    if (sunnyHigh != null && sunnyHigh >= SUNNY_HOT_C && high < EXTREME_HEAT_C)
                        add(WeatherAlert(AlertKind.SUNNY_AND_HOT, day, daysAway, sunnyHigh))
                    if (rainMm >= HEAVY_RAIN_MM_PER_DAY || codes.any { it in HEAVY_RAIN_CODES })
                        add(WeatherAlert(AlertKind.HEAVY_RAIN, day, daysAway, rainMm))
                }
            }
            .sortedWith(compareBy({ it.daysAway }, { it.kind.ordinal }))
    }

    /** Day number (days since 1970) in the city's local time. */
    fun localDay(unixSeconds: Long, timezoneOffsetSeconds: Int): Long =
        floor((unixSeconds + timezoneOffsetSeconds) / SECONDS_PER_DAY).toLong()
}
