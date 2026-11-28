package hu.ait.weatherinfo.forecast

import hu.ait.data.entities.ForecastCity
import hu.ait.data.entities.ForecastEntry
import hu.ait.data.entities.ForecastMain
import hu.ait.data.entities.ForecastResponse
import hu.ait.data.entities.ForecastWind
import hu.ait.data.entities.Precipitation
import hu.ait.data.entities.Weather
import org.junit.Assert.assertEquals
import org.junit.Test

class ForecastSummaryTest {

    // Monday 30 Nov 2026, 09:00 UTC; forecast steps every 3 hours from now
    private val now = 1_796_029_200L
    private fun step(i: Int) = now + i * 3 * 3_600L

    private fun entry(
        i: Int,
        temp: Double = 10.0,
        code: Int = 801,
        rainMm: Double? = null,
        snowMm: Double? = null,
        gust: Double? = null,
    ) = ForecastEntry(
        dt = step(i),
        main = ForecastMain(temp = temp),
        weather = listOf(Weather(description = "", icon = "02d", id = code, main = "")),
        wind = ForecastWind(speed = 3.0, gust = gust),
        rain = rainMm?.let { Precipitation(it) },
        snow = snowMm?.let { Precipitation(it) },
    )

    private fun headline(vararg entries: ForecastEntry, timezone: Int = 0) =
        ForecastSummary.headline(ForecastResponse(entries.toList(), ForecastCity(name = "Test", timezone = timezone)), now)

    @Test
    fun calmDayIsDry() {
        assertEquals(Headline.Dry, headline(entry(0), entry(1), entry(2), entry(3)))
    }

    @Test
    fun rainLaterSaysWhenItStarts() {
        // Rain arrives at step 2 = 15:00 UTC
        assertEquals(Headline.RainFrom("15:00"), headline(entry(0), entry(1), entry(2, rainMm = 2.0), entry(3)))
    }

    @Test
    fun rainNowSaysWhenItClears() {
        assertEquals(Headline.RainUntil("15:00"), headline(entry(0, rainMm = 1.0), entry(1, rainMm = 1.0), entry(2), entry(3)))
    }

    @Test
    fun rainThatNeverStops() {
        assertEquals(Headline.RainAllDay, headline(entry(0, code = 500), entry(1, code = 501), entry(2, code = 500)))
    }

    @Test
    fun aDropOfDrizzleBelowThresholdIsStillDry() {
        assertEquals(Headline.Dry, headline(entry(0), entry(1, rainMm = 0.1, code = 801)))
    }

    @Test
    fun stormBeatsRain() {
        assertEquals(Headline.StormsAround("12:00"), headline(entry(0, rainMm = 3.0), entry(1, code = 211), entry(2)))
    }

    @Test
    fun snowBeatsRain() {
        assertEquals(Headline.SnowFrom("12:00"), headline(entry(0), entry(1, snowMm = 1.0), entry(2, rainMm = 4.0)))
    }

    @Test
    fun strongGustsAreWindy() {
        // 15 m/s = 54 km/h
        assertEquals(Headline.Windy(54), headline(entry(0), entry(1, gust = 15.0)))
    }

    @Test
    fun bigDropIsTurningColder() {
        assertEquals(Headline.TurningColder(2, "18:00"), headline(entry(0, temp = 10.0), entry(1, temp = 6.0), entry(3, temp = 2.0)))
    }

    @Test
    fun bigRiseIsWarmingUp() {
        assertEquals(Headline.WarmingUp(19, "15:00"), headline(entry(0, temp = 12.0), entry(2, temp = 19.0)))
    }

    @Test
    fun onlyLooksTwelveHoursAhead() {
        // Rain at step 5 = 15 hours away: outside the window
        assertEquals(Headline.Dry, headline(entry(0), entry(1), entry(5, rainMm = 5.0)))
    }

    @Test
    fun timesAreInTheCitysTimeZone() {
        // 15:00 UTC is 17:00 in a UTC+2 city
        assertEquals(Headline.RainFrom("17:00"), headline(entry(0), entry(2, rainMm = 2.0), timezone = 7_200))
    }
}
