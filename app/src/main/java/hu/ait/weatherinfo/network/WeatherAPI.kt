package hu.ait.weatherinfo.network

import hu.ait.data.WeatherData
import hu.ait.data.entities.ForecastResponse
import hu.ait.data.entities.GeoLocation
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.QueryMap


interface WeatherAPI {
    @GET("/data/2.5/weather")
    suspend fun getWeather(@QueryMap params: Map<String, String>): WeatherData

    // 5-day forecast in 3-hour steps, used for the severe-weather alerts
    @GET("/data/2.5/forecast")
    suspend fun getForecast(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("units") units: String = "metric",
        @Query("appid") apiKey: String
    ): ForecastResponse

    // The same 5-day forecast, by city name ("London,GB"): used for the cards' one-line summary
    @GET("/data/2.5/forecast")
    suspend fun getForecastByCity(
        @Query("q") city: String,
        @Query("units") units: String = "metric",
        @Query("appid") apiKey: String
    ): ForecastResponse

    // Current weather by coordinates: used by the widget for the user's own location
    @GET("/data/2.5/weather")
    suspend fun getWeatherByCoordinates(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("units") units: String = "metric",
        @Query("appid") apiKey: String
    ): WeatherData

    // City search: returns matching places with their country and region
    @GET("/geo/1.0/direct")
    suspend fun searchCities(
        @Query("q") query: String,
        @Query("limit") limit: Int = 5,
        @Query("appid") apiKey: String
    ): List<GeoLocation>
}
