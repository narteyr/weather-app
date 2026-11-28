package hu.ait.data.entities

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * OpenWeatherMap's free 5-day forecast (/data/2.5/forecast): one entry every 3 hours, ~40 entries.
 * Optional fields have defaults because the API leaves them out when they don't apply
 * (e.g. no "snow" block on a dry day).
 */
@Serializable
data class ForecastResponse(
    @SerialName("list")
    val list: List<ForecastEntry> = emptyList(),
    @SerialName("city")
    val city: ForecastCity,
)

@Serializable
data class ForecastCity(
    @SerialName("name")
    val name: String = "",
    @SerialName("country")
    val country: String? = null,
    @SerialName("timezone")
    val timezone: Int = 0,          // shift from UTC in seconds
)

@Serializable
data class ForecastEntry(
    @SerialName("dt")
    val dt: Long,                   // time of this 3-hour step (Unix seconds, UTC)
    @SerialName("main")
    val main: ForecastMain,
    @SerialName("weather")
    val weather: List<Weather> = emptyList(),
    @SerialName("wind")
    val wind: ForecastWind = ForecastWind(),
    @SerialName("rain")
    val rain: Precipitation? = null,
    @SerialName("snow")
    val snow: Precipitation? = null,
)

@Serializable
data class ForecastMain(
    @SerialName("temp")
    val temp: Double,
    @SerialName("feels_like")
    val feelsLike: Double = temp,
    @SerialName("temp_min")
    val tempMin: Double = temp,
    @SerialName("temp_max")
    val tempMax: Double = temp,
)

@Serializable
data class ForecastWind(
    @SerialName("speed")
    val speed: Double = 0.0,        // m/s
    @SerialName("gust")
    val gust: Double? = null,       // m/s
)

/** Rain or snow that falls during the 3-hour step, in mm. */
@Serializable
data class Precipitation(
    @SerialName("3h")
    val threeHours: Double = 0.0,
)
