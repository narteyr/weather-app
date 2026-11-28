package hu.ait.weatherinfo.ui.screens.details

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.grid.*
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import hu.ait.data.WeatherData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.ait.weatherinfo.R


@Composable
fun WeatherDetailsScreen(
    modifier: Modifier,
    cityName: String,
    onBack: () -> Unit,
    weatherDetailsViewModel: WeatherDetailsViewModel = hiltViewModel()
) {
    LaunchedEffect(cityName) {
        weatherDetailsViewModel.fetchWeatherDetails(cityName)
    }

    Column(modifier = modifier.fillMaxSize()) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back)
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            when (val state = weatherDetailsViewModel.weatherDetailsUiState) {
                WeatherDetailsUiState.Init,
                WeatherDetailsUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is WeatherDetailsUiState.Error -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(24.dp), contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(state.messageRes, state.message))
                    }
                }

                is WeatherDetailsUiState.Success -> {
                    WeatherDetailsContent(weatherData = state.result)
                }
            }
        }
    }
}


@Composable
fun WeatherDetailsContent(
    modifier: Modifier = Modifier,
    weatherData: WeatherData,
) {
    val main = weatherData.main
    val weather = weatherData.weather.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        WeatherHeader(
            cityName = weatherData.name,
            temperature = main.temp.roundToInt(),
            condition = weather?.main ?: ""
        )

        Spacer(Modifier.height(16.dp))

        WeatherSummaryCard(
            iconCode = weather?.icon,
            summary = weather?.description?.replaceFirstChar { it.uppercase() } ?: "",
            high = main.tempMax.roundToInt(),
            low = main.tempMin.roundToInt()
        )

        Spacer(Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                WindTile(
                    speed = weatherData.wind.speed.formatOr("m/s"),
                    gust = weatherData.wind.gust.formatOr("m/s"),
                    direction = weatherData.wind.deg?.let { degreesToCompass(it) } ?: NO_DATA
                )
            }

            item {
                DetailTile(Icons.Outlined.Thermostat, stringResource(R.string.feels_like),
                    "${main.feelsLike.roundToInt()}°",
                    stringResource(R.string.actual, main.temp.roundToInt())
                )
            }
            item {
                DetailTile(Icons.Outlined.WaterDrop, stringResource(R.string.humidity),
                    "${main.humidity}%", stringResource(R.string.relative_humidity)
                )
            }
            item {
                DetailTile(Icons.Outlined.Visibility, stringResource(R.string.visibility),
                    weatherData.visibility?.let { "${it / 1000} km" } ?: NO_DATA,
                    stringResource(R.string.max_reported_is_10_km)
                )
            }
            item {
                DetailTile(Icons.Outlined.Speed, stringResource(R.string.pressure),
                    "${main.pressure}", "hPa")
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                SunTile(
                    sunrise = weatherData.sys.sunrise?.let { formatLocalTime(it, weatherData.timezone) } ?: NO_DATA,
                    sunset = weatherData.sys.sunset?.let { formatLocalTime(it, weatherData.timezone) } ?: NO_DATA
                )
            }

            item {
                DetailTile(Icons.Outlined.Cloud, stringResource(R.string.cloud_cover),
                    weatherData.clouds.all?.let { "$it%" } ?: NO_DATA, stringResource(R.string.share_of_sky_covered)
                )
            }
            main.seaLevel?.let { seaLevel ->
                item {
                    DetailTile(Icons.Outlined.Waves, stringResource(R.string.sea_level),
                        "$seaLevel", stringResource(R.string.hpa)
                    )
                }
            }
        }
    }
}


private const val NO_DATA = "--"


// Credit: Asked Claude to help with formatting
fun Double?.formatOr(unit: String): String =
    this?.let { "${it.roundToInt()} $unit" } ?: NO_DATA


fun degreesToCompass(deg: Int): String {
    val directions = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    return directions[((deg % 360) / 45.0).roundToInt() % 8]
}

fun formatLocalTime(unixSeconds: Int, timezoneOffset: Int): String {
    val formatter = SimpleDateFormat("HH:mm", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return formatter.format(Date((unixSeconds + timezoneOffset) * 1000L))
}


@Composable
fun WeatherHeader(
    cityName: String,
    temperature: Int,
    condition: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = cityName.replaceFirstChar { it.uppercase() },
            fontSize = 34.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "$temperature°",
            fontSize = 96.sp,
            fontWeight = FontWeight.Thin,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = condition,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
        )
    }
}


@Composable
fun WeatherSummaryCard(
    iconCode: String?,
    summary: String,
    high: Int,
    low: Int,
) {
    TileSurface(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = "https://openweathermap.org/img/wn/${iconCode}@4x.png",
                contentDescription = null,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            HighLowItem(label = "High", value = "$high°")
            HighLowItem(label = "Low", value = "$low°")
        }
    }
}


@Composable
private fun HighLowItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 24.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}


@Composable
fun DetailTile(
    icon: ImageVector,
    label: String,
    value: String,
    note: String,
) {
    TileSurface(modifier = Modifier.aspectRatio(1f)) {
        TileLabel(icon = icon, label = label)
        Spacer(Modifier.height(8.dp))
        Text(
            text = value,
            fontSize = 32.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}


@Composable
fun WindTile(speed: String, gust: String, direction: String) {
    TileSurface(modifier = Modifier.fillMaxWidth()) {
        TileLabel(icon = Icons.Outlined.Air, label = "Wind")
        Spacer(Modifier.height(8.dp))
        WideTileRow(label = "Wind", value = speed)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        WideTileRow(label = "Gusts", value = gust)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        WideTileRow(label = "Direction", value = direction)
    }
}


@Composable
fun SunTile(sunrise: String, sunset: String) {
    TileSurface(modifier = Modifier.fillMaxWidth()) {
        TileLabel(icon = Icons.Outlined.WbTwilight, label = "Sun")
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            HighLowItem(label = "Sunrise", value = sunrise)
            HighLowItem(label = "Sunset", value = sunset)
        }
    }
}


@Composable
private fun WideTileRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurface)
        Text(value, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
    }
}


@Composable
private fun TileLabel(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TileSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(16.dp)
    ) {
        content()
    }
}
