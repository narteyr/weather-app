package hu.ait.weatherinfo.ui.screens.details

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import hu.ait.data.WeatherData
import hu.ait.data.WeatherRequestDao
import hu.ait.weatherinfo.BuildConfig
import hu.ait.weatherinfo.R
import hu.ait.weatherinfo.network.WeatherAPI
import kotlinx.coroutines.launch
import javax.inject.Inject


sealed interface WeatherDetailsUiState {
    object Init: WeatherDetailsUiState
    object Loading: WeatherDetailsUiState
    data class Success(val result: WeatherData): WeatherDetailsUiState
    data class Error(@StringRes val messageRes: Int, val message: String): WeatherDetailsUiState
}

@HiltViewModel
class WeatherDetailsViewModel @Inject constructor(val weatherAPI: WeatherAPI): ViewModel() {

    var weatherDetailsUiState by
        mutableStateOf<WeatherDetailsUiState>(WeatherDetailsUiState.Init);

    fun fetchWeatherDetails(cityName: String) {
        weatherDetailsUiState = WeatherDetailsUiState.Loading

        val requestDao = WeatherRequestDao(
            cityName = cityName,
            appId = BuildConfig.WEATHER_API_KEY)

        viewModelScope.launch {
            weatherDetailsUiState = try {
                val result = weatherAPI.getWeather(requestDao.toQueryMap())
                WeatherDetailsUiState.Success(result)
            } catch(error: Exception) {
                WeatherDetailsUiState.Error(
                    messageRes = R.string.something_went_wrong,
                    message = error.message ?: ""
                )
            }
        }
    }
}