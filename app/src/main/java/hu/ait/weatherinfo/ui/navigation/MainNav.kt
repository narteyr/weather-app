package hu.ait.weatherinfo.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable


@Serializable
data object CityListScreenRoute: NavKey{}


@Serializable
data class WeatherDetailsScreenRoute(val cityName: String): NavKey