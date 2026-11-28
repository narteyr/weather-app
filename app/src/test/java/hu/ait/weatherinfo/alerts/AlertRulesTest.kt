package hu.ait.weatherinfo.alerts

import hu.ait.data.entities.ForecastCity
import hu.ait.data.entities.ForecastEntry
import hu.ait.data.entities.ForecastMain
import hu.ait.data.entities.ForecastResponse
import hu.ait.data.entities.ForecastWind
import hu.ait.data.entities.Precipitation
import hu.ait.data.entities.Weather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertRulesTest {

    // Monday 30 Nov 2026, 12:00 UTC
    private val now = 1_796_040_000L
    private val day = 86_400L
    private val today = AlertRules.localDay(now, 0)

    /** Midday (12:00 UTC) of the day [daysAway] from now, plus [hour] hours. */
    private fun at(daysAway: Int, hour: Int = 0) = now + daysAway * day + hour * 3_600L

    private fun entry(
        dt: Long,
        temp: Double = 10.0,
        code: Int = 801,
        icon: String = "02d",
        gust: Double? = null,
        rainMm: Double? = null,
        snowMm: Double? = null,
    ) = ForecastEntry(
        dt = dt,
        main = ForecastMain(temp = temp, feelsLike = temp, tempMin = temp, tempMax = temp),
        weather = listOf(Weather(description = "", icon = icon, id = code, main = "")),
        wind = ForecastWind(speed = 3.0, gust = gust),
        rain = rainMm?.let { Precipitation(it) },
        snow = snowMm?.let { Precipitation(it) },
    )

    private fun forecast(vararg entries: ForecastEntry, timezone: Int = 0) =
        ForecastResponse(list = entries.toList(), city = ForecastCity(name = "Testville", timezone = timezone))

    private fun kinds(f: ForecastResponse) = AlertRules.detect(f, now).map { it.kind }

    @Test
    fun calmWeatherGivesNoAlerts() {
        assertTrue(AlertRules.detect(forecast(entry(at(1)), entry(at(2)), entry(at(3))), now).isEmpty())
    }

    @Test
    fun snowAddsUpOverTheDay() {
        // 3 steps of 2 mm = 6 mm, over the 5 mm threshold, two days from now
        val alerts = AlertRules.detect(
            forecast(entry(at(2), snowMm = 2.0), entry(at(2, 3), snowMm = 2.0), entry(at(2, 6), snowMm = 2.0)), now
        )
        assertEquals(1, alerts.size)
        assertEquals(AlertKind.HEAVY_SNOW, alerts[0].kind)
        assertEquals(2, alerts[0].daysAway)
        assertEquals(6.0, alerts[0].value, 0.001)
    }

    @Test
    fun lightSnowIsIgnored() {
        assertTrue(kinds(forecast(entry(at(1), snowMm = 1.0), entry(at(1, 3), snowMm = 1.0))).isEmpty())
    }

    @Test
    fun heavySnowCodeTriggersEvenWithLittleAmount() {
        assertEquals(listOf(AlertKind.HEAVY_SNOW), kinds(forecast(entry(at(1), code = 602, snowMm = 0.5))))
    }

    @Test
    fun extremeColdUsesTheColdestLow() {
        val alerts = AlertRules.detect(forecast(entry(at(3), temp = -4.0), entry(at(3, 6), temp = -12.0)), now)
        assertEquals(AlertKind.EXTREME_COLD, alerts.single().kind)
        assertEquals(-12.0, alerts.single().value, 0.001)
    }

    @Test
    fun extremeHeatReplacesSunnyAndHot() {
        // Clear and 34°: one heat alert, not also "sunny and hot"
        assertEquals(listOf(AlertKind.EXTREME_HEAT), kinds(forecast(entry(at(1), temp = 34.0, code = 800, icon = "01d"))))
    }

    @Test
    fun clearDaytimeAt28IsSunnyAndHot() {
        assertEquals(listOf(AlertKind.SUNNY_AND_HOT), kinds(forecast(entry(at(1), temp = 29.0, code = 800, icon = "01d"))))
    }

    @Test
    fun clearNightIsNotSunny() {
        assertTrue(kinds(forecast(entry(at(1), temp = 29.0, code = 800, icon = "01n"))).isEmpty())
    }

    @Test
    fun thunderstormCodeTriggersStorm() {
        assertEquals(listOf(AlertKind.THUNDERSTORM), kinds(forecast(entry(at(1), code = 211))))
    }

    @Test
    fun gustsAreConvertedToKmh() {
        // 17 m/s = 61.2 km/h (over 60); 16 m/s = 57.6 km/h (under)
        assertEquals(listOf(AlertKind.STRONG_WIND), kinds(forecast(entry(at(1), gust = 17.0))))
        assertTrue(kinds(forecast(entry(at(1), gust = 16.0))).isEmpty())
    }

    @Test
    fun heavyRainAddsUpOverTheDay() {
        assertEquals(
            listOf(AlertKind.HEAVY_RAIN),
            kinds(forecast(entry(at(1), rainMm = 8.0), entry(at(1, 3), rainMm = 8.0)))
        )
    }

    @Test
    fun onlyTheNextFiveDaysCount() {
        val alerts = AlertRules.detect(
            forecast(entry(at(-1), code = 211), entry(at(5), code = 211), entry(at(6), code = 211)), now
        )
        assertEquals(listOf(5), alerts.map { it.daysAway })
    }

    @Test
    fun daysFollowTheCitysTimeZone() {
        // 23:00 UTC is already the next day in a UTC+2 city
        val lateEvening = now + 11 * 3_600L
        val alert = AlertRules.detect(forecast(entry(lateEvening, code = 211), timezone = 7_200), now).single()
        assertEquals(1, alert.daysAway)
        assertEquals(today + 1, alert.dayIndex)
    }

    @Test
    fun idIsStableSoEventsAreNotifiedOnce() {
        val f = forecast(entry(at(2), code = 211))
        assertEquals(AlertRules.detect(f, now).single().id, AlertRules.detect(f, now + 3_600).single().id)
    }
}
