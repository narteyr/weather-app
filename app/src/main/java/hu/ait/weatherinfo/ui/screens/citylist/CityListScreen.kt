package hu.ait.weatherinfo.ui.screens.citylist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel


@Composable
fun CityListScreen(
    modifier: Modifier,
    cityListViewModel: CityListViewModel = hiltViewModel(),
    onDetailsClick: (String) -> Unit
) {
    val isSearching = cityListViewModel.cityListUiState is CityListUiState.Searching

    val focusManager = LocalFocusManager.current
    val selectCity: (String) -> Unit = {city ->
        focusManager.clearFocus()
        cityListViewModel.onCitySelected(city)
    }

    BackHandler(
        enabled = isSearching
    ) {
        focusManager.clearFocus()
    }

    Column(
        modifier = modifier.fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(text = "Places" , style = MaterialTheme.typography.headlineMedium)

        // Content area takes all the space above the search bar
        Box(modifier = Modifier.weight(1f)) {



            when(cityListViewModel.cityListUiState) {
                CityListUiState.Init -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(cityListViewModel.selectedCities) {
                                city ->
                            CityCard(
                                cityName = city,
                                onRemove = {cityListViewModel.onRemoveCity(city)}
                            ) {onDetailsClick(city)}
                        }
                    }
                }
                CityListUiState.Searching -> {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (cityListViewModel.query.isNotBlank()) {
                            CitySuggestionItem(
                                cityListViewModel.query,
                                cityListViewModel.query) { selectCity(it) }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxWidth()
                                .weight(1f)
                        ) {
                            items(CityListViewModel.suggestedCities) {
                                    city ->
                                CitySuggestionItem(
                                    city,
                                    cityListViewModel.query) {selectCity(it)}
                            }
                        }
                    }
                }
            }
        }


        CitySearchBar(
            query = cityListViewModel.query,
            onQueryChange = cityListViewModel::onQueryChange,
            onFocused = cityListViewModel::onSearchCity,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .imePadding(),
        )
    }

}



@Composable
fun CitySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier,
) {

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Search for a city")},
        leadingIcon =  {Icon(Icons.Default.Search, contentDescription = null)},
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        modifier = modifier.onFocusChanged{ if (it.isFocused) onFocused()}
    )
}


@Composable
fun CitySuggestionItem (
    cityName: String,
    query: String,
    onClick:(String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(onClick = {onClick(cityName)})
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = highlightMatch(cityName.replaceFirstChar {it.uppercase()}, query),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

fun highlightMatch(text: String, query: String): AnnotatedString = buildAnnotatedString {
    val start = text.indexOf(query, ignoreCase = true)
    if (query.isBlank() || start < 0) {
        append(text)
        return@buildAnnotatedString
    }
    append(text.substring(0, start))
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
        append(text.substring(start, start + query.length))
    }
    append(text.substring(start + query.length))
}




