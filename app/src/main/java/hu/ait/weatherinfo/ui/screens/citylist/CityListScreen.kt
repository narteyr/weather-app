package hu.ait.weatherinfo.ui.screens.citylist

import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.Manifest
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.ait.weatherinfo.ui.theme.Teal
import hu.ait.weatherinfo.ui.theme.Paper
import hu.ait.weatherinfo.alerts.AlertsViewModel
import hu.ait.weatherinfo.alerts.AlertSettingsSheet
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.rounded.Add
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import hu.ait.weatherinfo.R
import hu.ait.weatherinfo.ui.theme.Coral
import hu.ait.weatherinfo.ui.theme.EaseOutExpo
import hu.ait.weatherinfo.ui.theme.WeatherGlyph
import hu.ait.weatherinfo.ui.theme.WeatherKind
import hu.ait.weatherinfo.ui.theme.rememberRevealed
import hu.ait.weatherinfo.ui.theme.revealOnEnter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@Composable
fun CityListScreen(
    modifier: Modifier,
    cityListViewModel: CityListViewModel = hiltViewModel(),
    onDetailsClick: (String) -> Unit
) {
    val isSearching = cityListViewModel.cityListUiState is CityListUiState.Searching

    val focusManager = LocalFocusManager.current

    BackHandler(
        enabled = isSearching
    ) {
        focusManager.clearFocus()
        cityListViewModel.onSearchClosed()
    }

    // First launch: ask once for location, so the first card (and the widget) can be where the user is
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        cityListViewModel.onLocationPermissionResult(granted)
    }
    LaunchedEffect(Unit) {
        if (cityListViewModel.shouldAskForLocation()) {
            locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    // Every time the list appears (also when coming back from details), make sure cards are fresh.
    // Cheap: the repository answers from its cache unless the data is older than 10 minutes.
    LaunchedEffect(Unit) { cityListViewModel.refreshAll() }

    val revealed = rememberRevealed()

    // Weather alerts: the bell opens the settings sheet; opening the app refreshes the saved location
    val alertsViewModel: AlertsViewModel = hiltViewModel()
    var showAlertSettings by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { alertsViewModel.onAppOpened() }
    if (showAlertSettings) {
        AlertSettingsSheet(viewModel = alertsViewModel, onDismiss = { showAlertSettings = false })
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        ScreenHeader(
            alertsOn = alertsViewModel.uiState.enabled,
            onAlertsClick = { showAlertSettings = true },
            modifier = Modifier.revealOnEnter(revealed, index = 0)
        )
        // Content area takes all the space above the search bar
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = cityListViewModel.cityListUiState,
                transitionSpec = {
                    (fadeIn(tween(350)) + slideInVertically(tween(500, easing = EaseOutExpo)) { it / 12 }) togetherWith
                        (fadeOut(tween(200)) + slideOutVertically(tween(300)) { -it / 20 })
                },
                label = "listOrSearch"
            ) { state ->
                when (state) {
                    CityListUiState.Init -> if (cityListViewModel.selectedCities.isEmpty()) {
                        // Finding the user's location: a loading card, not "no cities"
                        if (cityListViewModel.locating) {
                            CityCard(
                                cityName = stringResource(R.string.my_location),
                                weather = CityWeatherState.Loading,
                                isMyLocation = true,
                                onRemove = {},
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {}
                        } else {
                            EmptyCityListMessage()
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(
                                items = cityListViewModel.selectedCities,
                                key = { _, city -> city }      // each card keeps its own state
                            ) { index, city ->
                                CityCard(
                                    cityName = city,
                                    weather = cityListViewModel.cityWeather[city],
                                    isMyLocation = city == cityListViewModel.myLocationCity,
                                    onRemove = { cityListViewModel.onRemoveCity(city) },
                                    modifier = Modifier
                                        .animateItem()             // smooth add / remove / reorder
                                        .revealOnEnter(revealed, index + 1)
                                ) { onDetailsClick(city) }
                            }
                        }
                    }

                    CityListUiState.Searching -> SuggestionsPanel(
                        query = cityListViewModel.query,
                        searchState = cityListViewModel.searchState,
                        onSelect = { place ->
                            focusManager.clearFocus()
                            cityListViewModel.onPlaceSelected(place)
                        }
                    )
                }
            }
        }

        CitySearchBar(
            query = cityListViewModel.query,
            onQueryChange = cityListViewModel::onQueryChange,
            onFocused = cityListViewModel::onSearchCity,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(vertical = 12.dp)
                .revealOnEnter(revealed, index = 4),
        )
    }
}


// Today's date above a chunky "Places" title, with the alerts bell on the right
@Composable
private fun ScreenHeader(
    alertsOn: Boolean,
    onAlertsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()) }
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier.padding(start = 6.dp, top = 20.dp, bottom = 6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = today.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.places),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onBackground
            )
        }
        // Filled teal bell when alerts are on, outlined when off
        Icon(
            imageVector = if (alertsOn) Icons.Rounded.NotificationsActive else Icons.Outlined.NotificationsNone,
            contentDescription = stringResource(R.string.alerts_open),
            tint = if (alertsOn) Paper else colors.onSurface,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (alertsOn) Teal else colors.surfaceContainerHigh)
                .clickable(onClick = onAlertsClick)
                .padding(11.dp)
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
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.search_for_a_city), color = colors.onSurfaceVariant) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.onSurface) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.extraLarge,
        // Flat filled pill: no outline until focused, then a solid ink edge
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceContainerHighest,
            unfocusedContainerColor = colors.surfaceContainerHighest,
            focusedBorderColor = colors.onSurface,
            unfocusedBorderColor = Color.Transparent,
            focusedTextColor = colors.onSurface,
            unfocusedTextColor = colors.onSurface,
            cursorColor = colors.onSurface,
        ),
        modifier = modifier.onFocusChanged{ if (it.isFocused) onFocused()}
    )
}


// Suggestions shown while searching: open rows with plenty of space, no card around them
@Composable
private fun SuggestionsPanel(
    query: String,
    searchState: SearchState,
    onSelect: (PlaceSuggestion) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 20.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item(key = "label") {
            SectionLabel(
                stringResource(if (searchState is SearchState.Popular) R.string.popular_places else R.string.results)
            )
        }

        when (searchState) {
            SearchState.Popular -> items(CityListViewModel.popularPlaces, key = { it.weatherQuery }) { place ->
                SuggestionRow(place, query, onSelect, Modifier.animateItem())
            }

            is SearchState.Results -> items(searchState.places, key = { it.weatherQuery + it.region }) { place ->
                SuggestionRow(place, query, onSelect, Modifier.animateItem())
            }

            SearchState.Loading -> item(key = "loading") {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        stringResource(R.string.searching),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SearchState.NoResults -> item(key = "none") {
                SearchMessage(stringResource(R.string.no_places_match, query))
            }

            SearchState.Failed -> item(key = "failed") {
                SearchMessage(stringResource(R.string.search_failed))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun SearchMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 16.dp)
    )
}


// One place: flag, name (typed part in bold), region + country, and a ＋ to add it
@Composable
private fun SuggestionRow(
    place: PlaceSuggestion,
    query: String,
    onSelect: (PlaceSuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onSelect(place) }
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(place.flag, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = highlightMatch(place.name, query),
                // Medium weight so the bold typed part stands out
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = place.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.add_city),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp).size(22.dp)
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


// Shown when the user has removed every city
@Composable
fun EmptyCityListMessage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        WeatherGlyph(kind = WeatherKind.Sun, color = Coral, modifier = Modifier.size(120.dp))
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.no_cities_yet),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.search_to_add_city),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
