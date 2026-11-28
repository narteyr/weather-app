package hu.ait.weatherinfo.network

import hu.ait.data.WeatherData
import retrofit2.http.GET
import retrofit2.http.QueryMap


interface WeatherAPI {
    @GET("/data/2.5/weather")
    suspend fun getWeather(@QueryMap params: Map<String, String>): WeatherData
}