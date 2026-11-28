package hu.ait.weatherinfo.ui.screens.citylist

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import hu.ait.data.WeatherData
import hu.ait.data.WeatherRepository
import hu.ait.weatherinfo.alerts.LocationProvider
import hu.ait.weatherinfo.forecast.ForecastSummary
import hu.ait.weatherinfo.forecast.Headline
import hu.ait.weatherinfo.widget.WidgetCityStore
import hu.ait.weatherinfo.widget.WidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds


sealed interface CityListUiState {
    object Init: CityListUiState
    object Searching: CityListUiState
}

data class PlaceSuggestion(
    val name: String,
    val region: String?,
    val countryCode: String,
) {
    val weatherQuery: String get() = "$name,$countryCode"

    val subtitle: String
        get() = listOfNotNull(region, Locale("", countryCode).displayCountry.ifBlank { countryCode })
            .joinToString(", ")

    val flag: String
        get() = countryCode.uppercase().filter { it in 'A'..'Z' }.take(2)
            .map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}

/** What the suggestions area shows while searching. */
sealed interface SearchState {
    object Popular : SearchState
    object Loading : SearchState
    data class Results(val places: List<PlaceSuggestion>) : SearchState
    object NoResults : SearchState
    object Failed : SearchState
}

/** The weather shown on one city's card. */
sealed interface CityWeatherState {
    object Loading : CityWeatherState
    /** [headline] is the one-line summary of the next 12 hours; null if the forecast didn't load. */
    data class Loaded(val data: WeatherData, val headline: Headline? = null) : CityWeatherState
    object Failed : CityWeatherState
}


@HiltViewModel
class CityListViewModel @Inject constructor(
    private val weatherRepository: WeatherRepository,
    private val widgetCityStore: WidgetCityStore,
    private val locationProvider: LocationProvider,
    @ApplicationContext private val context: Context,
): ViewModel() {
    var cityListUiState by mutableStateOf<CityListUiState>(CityListUiState.Init)
        private set

    var selectedCities  = mutableStateListOf<String>()

    /** The card that is the user's own location ("Budapest,HU"), always first; null without location. */
    var myLocationCity by mutableStateOf<String?>(null)
        private set

    /** True while finding the user's location for the first card (the list shows a loading card). */
    var locating by mutableStateOf(false)
        private set

    // True while the first card is only the Budapest stand-in (no location yet)
    private var placeholderDefault = false

    // City name -> its card's weather. A state map, so each card updates on its own as data arrives.
    val cityWeather = mutableStateMapOf<String, CityWeatherState>()

    var query by mutableStateOf("")

    var searchState by mutableStateOf<SearchState>(SearchState.Popular)
        private set
    private var searchJob: Job? = null

    init {
        getDefaultCity()
    }

    fun onSearchCity() {
        cityListUiState = CityListUiState.Searching
    }

    /** Back from search: drop what was typed and return to the list. */
    fun onSearchClosed() {
        query = ""
        searchJob?.cancel()
        searchState = SearchState.Popular
        cityListUiState = CityListUiState.Init
    }

    fun onQueryChange(newQuery: String) {
        query = newQuery
        searchJob?.cancel()          // a new letter replaces the previous search

        if (newQuery.isBlank()) {
            searchState = SearchState.Popular
            return
        }
        searchState = SearchState.Loading
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS.milliseconds)    // wait until the user pauses typing: fewer API calls
            searchState = try {
                val places = weatherRepository.searchCities(newQuery)
                    .map { PlaceSuggestion(it.name, it.state, it.country) }
                    .distinctBy { it.weatherQuery + it.region }
                if (places.isEmpty()) SearchState.NoResults else SearchState.Results(places)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                SearchState.Failed
            }
        }
    }

    fun onPlaceSelected(place: PlaceSuggestion) {
        onCitySelected(place.weatherQuery)
    }

    fun onCitySelected(selectedQuery: String) {
        val city = selectedQuery.trim()

        if(city.isNotBlank() && selectedCities.none { it.equals(city, ignoreCase = true)})
        {
            selectedCities.add(city)
            loadWeather(city)
            onCitiesChanged()
        }
        query = ""
        searchJob?.cancel()
        searchState = SearchState.Popular
        cityListUiState = CityListUiState.Init
    }

    fun onRemoveCity(city: String) {
        if (city == myLocationCity) return          // the location card stays, like "My Location" on phones
        if (city == DEFAULT_CITY) placeholderDefault = false
        selectedCities.remove(city)
        cityWeather.remove(city)
        onCitiesChanged()
    }

    /** The widget shows the first card (the user's location when allowed): keep it in sync. */
    private fun onCitiesChanged() {
        val first = selectedCities.firstOrNull()
        if (first != widgetCityStore.city) {
            widgetCityStore.city = first
            WidgetUpdater.refreshNow(context)
        }
    }

    /** Re-fetches every card, e.g. when coming back to the list after the cache expired. */
    fun refreshAll() {
        selectedCities.forEach { loadWeather(it) }
    }

    /** Fetches one city's weather. Each city runs in its own coroutine, so they load in parallel. */
    fun loadWeather(city: String) {
        if (cityWeather[city] !is CityWeatherState.Loaded) {
            cityWeather[city] = CityWeatherState.Loading
        }
        viewModelScope.launch {
            cityWeather[city] = try {
                val forecast = async { runCatching { weatherRepository.getForecast(city) }.getOrNull() }
                val weather = weatherRepository.getWeather(city)
                val headline = forecast.await()?.let { ForecastSummary.headline(it, System.currentTimeMillis() / 1000) }
                CityWeatherState.Loaded(weather, headline)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                CityWeatherState.Failed
            }
        }
    }

    /** First card: the user's location if allowed, otherwise Budapest as a stand-in. */
    fun getDefaultCity() {
        if (locationProvider.hasPermission()) refreshMyLocation() else addPlaceholderDefault()
        WidgetUpdater.refreshNow(context)      // app opened: bring the widget up to date too
    }

    /** Should the Places screen ask for location? Only once, on first launch. */
    fun shouldAskForLocation(): Boolean = !locationProvider.hasPermission() && !locationProvider.askedOnce

    fun onLocationPermissionResult(granted: Boolean) {
        locationProvider.askedOnce = true
        if (granted) refreshMyLocation()
    }

    /**
     * Puts the card for where the user is at the top, replacing the Budapest stand-in
     * (and an older location card if they moved). Falls back to the stand-in if location fails.
     */
    fun refreshMyLocation() {
        viewModelScope.launch {
            locating = true
            val location = locationProvider.currentLocation()
            val result = location?.let {
                try {
                    weatherRepository.weatherAt(it.latitude, it.longitude)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    null
                }
            }
            locating = false
            if (result == null) {
                addPlaceholderDefault()
                return@launch
            }
            val (city, _) = result

            myLocationCity?.takeIf { !it.equals(city, ignoreCase = true) }?.let { old ->
                selectedCities.remove(old)
                cityWeather.remove(old)
            }
            if (placeholderDefault) {
                selectedCities.remove(DEFAULT_CITY)
                cityWeather.remove(DEFAULT_CITY)
                placeholderDefault = false
            }
            // If the user had already added this city, it becomes the location card
            selectedCities.removeAll { it.equals(city, ignoreCase = true) }
            selectedCities.add(0, city)
            myLocationCity = city
            loadWeather(city)          // instant: the weather is already cached; also fetches the forecast
            onCitiesChanged()
        }
    }

    private fun addPlaceholderDefault() {
        if (selectedCities.isNotEmpty()) return
        selectedCities.add(DEFAULT_CITY)
        placeholderDefault = true
        loadWeather(DEFAULT_CITY)
        onCitiesChanged()
    }

    companion object {
        // Shown before the user types anything
        val popularPlaces = listOf(
            PlaceSuggestion("Budapest", null, "HU"),
            PlaceSuggestion("Accra", null, "GH"),
            PlaceSuggestion("Boston", "Massachusetts", "US"),
            PlaceSuggestion("London", "England", "GB"),
            PlaceSuggestion("Beijing", null, "CN"),
            PlaceSuggestion("New York", "New York", "US"),
            PlaceSuggestion("Rome", "Lazio", "IT"),
        )
        private const val SEARCH_DEBOUNCE_MS = 350L
        const val DEFAULT_CITY = "Budapest,HU"
    }
}
