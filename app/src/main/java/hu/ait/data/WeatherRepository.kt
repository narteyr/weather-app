package hu.ait.data

import hu.ait.data.entities.ForecastResponse
import hu.ait.data.entities.GeoLocation
import hu.ait.weatherinfo.BuildConfig
import hu.ait.weatherinfo.network.WeatherAPI
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The one place the app gets weather from. The city list, the details screen and the widget
 * all use it, so a city fetched for its card opens instantly on the details screen
 * (no second API call).
 *
 * - Results are cached per city for [CACHE_DURATION_MS] so the weather never gets stale.
 * - If two screens ask for the same city at the same time, they share one request.
 * - Failed requests are not cached, so trying again really retries.
 */
@Singleton
class WeatherRepository @Inject constructor(
    private val weatherAPI: WeatherAPI
) {
    // Lives as long as the app; SupervisorJob so one failed city doesn't cancel the others
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val weatherCache = RequestCache<WeatherData>(scope)
    private val forecastCache = RequestCache<ForecastResponse>(scope)

    /** Current weather for a city ("London" or "London,GB"). */
    suspend fun getWeather(cityName: String, forceRefresh: Boolean = false): WeatherData =
        weatherCache.get(cityName, forceRefresh) {
            weatherAPI.getWeather(
                WeatherRequestDao(cityName = cityName.trim(), appId = BuildConfig.WEATHER_API_KEY).toQueryMap()
            )
        }

    /** 5-day forecast (3-hour steps) for a city: used for the one-line summary. */
    suspend fun getForecast(cityName: String, forceRefresh: Boolean = false): ForecastResponse =
        forecastCache.get(cityName, forceRefresh) {
            weatherAPI.getForecastByCity(city = cityName.trim(), apiKey = BuildConfig.WEATHER_API_KEY)
        }

    /**
     * Weather where the user is. Returns it with the city key it's cached under ("Budapest,HU"),
     * so the "My location" card is then just a normal city card that loads instantly.
     */
    suspend fun weatherAt(lat: Double, lon: Double): Pair<String, WeatherData> {
        val data = weatherAPI.getWeatherByCoordinates(lat, lon, apiKey = BuildConfig.WEATHER_API_KEY)
        val city = listOf(data.name, data.sys.country).filter { !it.isNullOrBlank() }.joinToString(",")
        weatherCache.put(city, data)
        return city to data
    }

    /** City search for the search bar (up to 5 places). Not cached: results depend on every letter typed. */
    suspend fun searchCities(query: String): List<GeoLocation> =
        weatherAPI.searchCities(query = query.trim(), apiKey = BuildConfig.WEATHER_API_KEY)

    /** Instant lookup without a network call: returns fresh cached data, or null. */
    fun cachedWeather(cityName: String): WeatherData? = weatherCache.peek(cityName)

    fun cachedForecast(cityName: String): ForecastResponse? = forecastCache.peek(cityName)

    companion object {
        const val CACHE_DURATION_MS = 10 * 60 * 1000L   // 10 minutes
    }
}

/** Per-city cache of in-flight or finished requests (see [WeatherRepository]). */
private class RequestCache<T>(private val scope: CoroutineScope) {
    private class Entry<T>(val request: Deferred<T>, val createdAt: Long)

    private val entries = ConcurrentHashMap<String, Entry<T>>()

    private fun key(cityName: String) = cityName.trim().lowercase()

    private fun Entry<T>.isFresh(now: Long) = now - createdAt < WeatherRepository.CACHE_DURATION_MS

    suspend fun get(cityName: String, forceRefresh: Boolean, load: suspend () -> T): T {
        val key = key(cityName)
        val now = System.currentTimeMillis()
        val cached = entries[key]
        val entry = if (!forceRefresh && cached != null && cached.isFresh(now)) {
            cached
        } else {
            Entry(scope.async { load() }, now).also { entries[key] = it }
        }
        return try {
            entry.request.await()
        } catch (error: Exception) {
            entries.remove(key, entry)      // don't keep failures around
            throw error
        }
    }

    /** Stores a value we already have (e.g. weather fetched by coordinates). */
    fun put(cityName: String, value: T) {
        entries[key(cityName)] = Entry(CompletableDeferred(value), System.currentTimeMillis())
    }

    @OptIn(ExperimentalCoroutinesApi::class)   // getCompleted() reads a finished request's result
    fun peek(cityName: String): T? {
        val entry = entries[key(cityName)] ?: return null
        val done = entry.request.isCompleted && !entry.request.isCancelled
        return if (entry.isFresh(System.currentTimeMillis()) && done) {
            runCatching { entry.request.getCompleted() }.getOrNull()
        } else null
    }
}
