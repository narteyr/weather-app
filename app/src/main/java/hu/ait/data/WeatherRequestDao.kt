package hu.ait.data

import kotlinx.serialization.Serializable

enum class WeatherUnit(val apiValue: String) {
    STANDARD("standard"),
    METRIC("metric"),
    IMPERIAL("imperial");

    override fun toString() = apiValue
}


data class WeatherRequestDao(
    val cityName: String,
    val appId: String,
    val unit: WeatherUnit = WeatherUnit.METRIC,
) {

    fun toQueryMap(): Map<String, String> = mapOf(
        "q" to cityName,
        "units" to unit.toString(),
        "appid" to appId
    )
}