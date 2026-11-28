package hu.ait.data


import hu.ait.data.entities.Clouds
import hu.ait.data.entities.Coord
import hu.ait.data.entities.Main
import hu.ait.data.entities.Sys
import hu.ait.data.entities.Weather
import hu.ait.data.entities.Wind
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WeatherData(
    @SerialName("base")
    val base: String? = null,
    @SerialName("clouds")
    val clouds: Clouds = Clouds(),
    @SerialName("cod")
    val cod: Int,
    @SerialName("coord")
    val coord: Coord,
    @SerialName("dt")
    val dt: Int,
    @SerialName("id")
    val id: Int,
    @SerialName("main")
    val main: Main,
    @SerialName("name")
    val name: String,
    @SerialName("sys")
    val sys: Sys,
    @SerialName("timezone")
    val timezone: Int,
    @SerialName("visibility")
    val visibility: Int? = null,
    @SerialName("weather")
    val weather: List<Weather>,
    @SerialName("wind")
    val wind: Wind = Wind()
)