package hu.ait.data.entities

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One result from OpenWeatherMap's Geocoding API (/geo/1.0/direct). */
@Serializable
data class GeoLocation(
    @SerialName("name")
    val name: String,
    @SerialName("country")
    val country: String,          // two-letter code, e.g. "GB"
    @SerialName("state")
    val state: String? = null,    // region, e.g. "England" (not always sent)
    @SerialName("lat")
    val lat: Double,
    @SerialName("lon")
    val lon: Double,
)
