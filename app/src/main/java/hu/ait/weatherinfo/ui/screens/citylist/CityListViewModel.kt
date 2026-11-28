package hu.ait.weatherinfo.ui.screens.citylist

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject


sealed interface CityListUiState {
    object Init: CityListUiState
    object Searching: CityListUiState
}


@HiltViewModel
class CityListViewModel @Inject constructor(): ViewModel() {
    var cityListUiState by mutableStateOf<CityListUiState>(CityListUiState.Init)
        private set

    var selectedCities  = mutableStateListOf<String>()
    init {
        getDefaultCity()
    }

    var query by mutableStateOf("")

    fun onSearchCity() {
        cityListUiState = CityListUiState.Searching
    }

    fun onQueryChange(newQuery: String) {
        query = newQuery
    }

    fun onCitySelected(selectedQuery: String) {
        val city = selectedQuery.trim()

        if(city.isNotBlank() && selectedCities.none { it.equals(city, ignoreCase = true)})
        {
            selectedCities.add(city)
        }
        query = ""
        cityListUiState = CityListUiState.Init
    }

    fun onRemoveCity(city: String) {
        selectedCities.remove(city)
    }



    fun getDefaultCity() {
        //makes a request for user's location
        selectedCities.add(DEFAULT_CITY)
    }

    companion object {
        val suggestedCities = listOf(
            "budapest",
            "accra",
            "boston",
            "london",
            "krakow",
            "Maryland",
            "Rome"
        )
        const val DEFAULT_CITY = "Budapest"
    }
}