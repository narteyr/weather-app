package hu.ait.weatherinfo.ui.screens.details

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import hu.ait.data.WeatherData
import hu.ait.data.WeatherRepository
import hu.ait.weatherinfo.R
import hu.ait.weatherinfo.forecast.ForecastSummary
import hu.ait.weatherinfo.forecast.Headline
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject


sealed interface WeatherDetailsUiState {
    object Init: WeatherDetailsUiState
    object Loading: WeatherDetailsUiState
    data class Success(val result: WeatherData): WeatherDetailsUiState
    data class Error(@StringRes val messageRes: Int, val message: String): WeatherDetailsUiState
}

@HiltViewModel
class WeatherDetailsViewModel @Inject constructor(
    private val weatherRepository: WeatherRepository
): ViewModel() {

    var weatherDetailsUiState by
        mutableStateOf<WeatherDetailsUiState>(WeatherDetailsUiState.Init)
        private set

    /** Fresh cached weather for this city, if the list already loaded it (no network call). */
    fun cachedWeather(cityName: String): WeatherData? = weatherRepository.cachedWeather(cityName)

    /** One-line summary of the next 12 hours; null until the forecast arrives (or if it fails). */
    var headline by mutableStateOf<Headline?>(null)
        private set

    fun fetchWeatherDetails(cityName: String) {
        loadHeadline(cityName)

        // The list usually loaded this city already: show it immediately, no spinner, no API call
        weatherRepository.cachedWeather(cityName)?.let {
            weatherDetailsUiState = WeatherDetailsUiState.Success(it)
            return
        }

        weatherDetailsUiState = WeatherDetailsUiState.Loading

        viewModelScope.launch {
            weatherDetailsUiState = try {
                WeatherDetailsUiState.Success(weatherRepository.getWeather(cityName))
            } catch (error: CancellationException) {
                throw error
            } catch(error: Exception) {
                WeatherDetailsUiState.Error(
                    messageRes = R.string.something_went_wrong,
                    message = error.message ?: ""
                )
            }
        }
    }

    private fun loadHeadline(cityName: String) {
        val now = System.currentTimeMillis() / 1000
        // Usually cached by the city list already
        weatherRepository.cachedForecast(cityName)?.let {
            headline = ForecastSummary.headline(it, now)
            return
        }
        viewModelScope.launch {
            headline = try {
                ForecastSummary.headline(weatherRepository.getForecast(cityName), now)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                null          // the summary is a bonus: the screen works without it
            }
        }
    }
}
