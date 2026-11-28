package hu.ait.weatherinfo.ui.screens.details

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.ait.weatherinfo.forecast.toText
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil.compose.AsyncImage
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import hu.ait.data.WeatherData
import hu.ait.weatherinfo.R
import hu.ait.weatherinfo.ui.theme.Coral
import hu.ait.weatherinfo.ui.theme.EaseOutExpo
import hu.ait.weatherinfo.ui.theme.Ink
import hu.ait.weatherinfo.ui.theme.MapStyles
import hu.ait.weatherinfo.ui.theme.Paper
import hu.ait.weatherinfo.ui.theme.StatusBarIcons
import hu.ait.weatherinfo.ui.theme.WeatherGlyph
import hu.ait.weatherinfo.ui.theme.WeatherTone
import hu.ait.weatherinfo.ui.theme.animatedCount
import hu.ait.weatherinfo.ui.theme.loadingPulse
import hu.ait.weatherinfo.ui.theme.rememberRevealed
import hu.ait.weatherinfo.ui.theme.revealOnEnter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin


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

    // If the list already loaded this city, use it from the very first frame,
    // so the screen opens fully colored instead of flashing the loading look
    val cached = remember(cityName) { weatherDetailsViewModel.cachedWeather(cityName) }
    val state = weatherDetailsViewModel.weatherDetailsUiState.let {
        if (it is WeatherDetailsUiState.Init && cached != null) WeatherDetailsUiState.Success(cached) else it
    }
    val data = (state as? WeatherDetailsUiState.Success)?.result
    val condition = data?.weather?.firstOrNull()
    val tone = data?.let { WeatherTone.forWeather(condition?.main, condition?.icon) }

    // White icons on dark blocks (indigo, teal...), dark icons on light ones (coral, ice...)
    StatusBarIcons(lightIcons = tone?.isDark ?: isSystemInDarkTheme())

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Fixed at the top; only the tiles below scroll
        WeatherHero(
            cityName = cityName,
            data = data,
            tone = tone,
            headline = weatherDetailsViewModel.headline?.toText(LocalContext.current.resources),
            onBack = onBack
        )

        AnimatedContent(
            targetState = state,
            contentKey = { it::class },     // only animate when the kind of state changes
            transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(200)) },
            modifier = Modifier.weight(1f),
            label = "detailsState"
        ) { current ->
            when (current) {
                WeatherDetailsUiState.Init,
                WeatherDetailsUiState.Loading -> LoadingTiles()

                is WeatherDetailsUiState.Error -> ErrorView(
                    message = stringResource(current.messageRes, current.message),
                    onRetry = { weatherDetailsViewModel.fetchWeatherDetails(cityName) }
                )

                is WeatherDetailsUiState.Success -> DetailsGrid(
                    weatherData = current.result,
                    tone = WeatherTone.forWeather(
                        current.result.weather.firstOrNull()?.main,
                        current.result.weather.firstOrNull()?.icon
                    )
                )
            }
        }
    }
}


/**
 * The big color block: city, giant temperature, condition, high/low, and an animated glyph.
 * It starts neutral while loading, then floods with the weather's color.
 */
@Composable
private fun WeatherHero(
    cityName: String,
    data: WeatherData?,
    tone: WeatherTone?,
    headline: String?,
    onBack: () -> Unit,
) {
    val container by animateColorAsState(
        tone?.container ?: MaterialTheme.colorScheme.surfaceContainerHigh, tween(900), label = "heroColor"
    )
    val content by animateColorAsState(
        tone?.content ?: MaterialTheme.colorScheme.onSurface, tween(900), label = "heroContent"
    )
    val condition = data?.weather?.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp))
            .background(container)
    ) {
        if (tone != null) {
            WeatherGlyph(
                kind = tone.kind,
                color = content,
                alpha = 0.16f,
                modifier = Modifier
                    .size(300.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 90.dp, y = 20.dp)
            )
        }

        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 26.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = content,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(content.copy(alpha = 0.12f))
                    .clickable(onClick = onBack)
                    .padding(10.dp)
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = data?.name ?: cityName.substringBefore(",").replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.headlineLarge,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = data?.let {
                    stringResource(R.string.local_time, formatLocalTime((System.currentTimeMillis() / 1000).toInt(), it.timezone))
                } ?: stringResource(R.string.loading),
                style = MaterialTheme.typography.labelMedium,
                color = content.copy(alpha = 0.7f)
            )

            Spacer(Modifier.height(4.dp))

            if (data != null) {
                // Counts up from 0 when the data arrives
                Text(
                    text = "${animatedCount(data.main.temp.roundToInt())}°",
                    style = MaterialTheme.typography.displayLarge,
                    color = content
                )
            } else {
                Box(
                    Modifier
                        .padding(vertical = 8.dp)
                        .size(width = 180.dp, height = 88.dp)
                        .loadingPulse(content, RoundedCornerShape(20.dp))
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (condition != null) {
                    AsyncImage(
                        model = "https://openweathermap.org/img/wn/${condition.icon}@4x.png",
                        contentDescription = null,
                        modifier = Modifier
                            .size(40.dp)
                            .offset(x = (-6).dp)
                    )
                    Text(
                        text = condition.description.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleMedium,
                        color = content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(
                            R.string.high_low,
                            data.main.tempMax.roundToInt(),
                            data.main.tempMin.roundToInt()
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = content.copy(alpha = 0.8f)
                    )
                } else {
                    Box(Modifier.size(width = 160.dp, height = 18.dp).loadingPulse(content))
                }
            }

            // Plain-language heads-up for the next 12 hours, e.g. "Rain from 16:00, take an umbrella"
            AnimatedVisibility(visible = headline != null, enter = fadeIn(tween(500)) + expandVertically()) {
                Text(
                    text = headline ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = content,
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(content.copy(alpha = 0.10f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}


@Composable
private fun LoadingTiles() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val color = MaterialTheme.colorScheme.onSurface
        Box(Modifier.fillMaxWidth().height(150.dp).loadingPulse(color, MaterialTheme.shapes.large))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f).aspectRatio(1f).loadingPulse(color, MaterialTheme.shapes.large))
            Box(Modifier.weight(1f).aspectRatio(1f).loadingPulse(color, MaterialTheme.shapes.large))
        }
    }
}


@Composable
private fun ErrorView(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Tile(modifier = Modifier.fillMaxWidth()) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.try_again),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 22.dp, vertical = 12.dp)
            )
        }
    }
}


@Composable
private fun DetailsGrid(
    weatherData: WeatherData,
    tone: WeatherTone,
) {
    val main = weatherData.main
    val revealed = rememberRevealed()

    // Where the sun is between sunrise (0) and sunset (1); null if we don't know
    val sunrise = weatherData.sys.sunrise
    val sunset = weatherData.sys.sunset
    val sunProgress = if (sunrise != null && sunset != null && sunset > sunrise) {
        ((weatherData.dt - sunrise).toFloat() / (sunset - sunrise)).coerceIn(0f, 1f)
    } else null

    // Bottom padding so the last tile clears the navigation bar
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp + bottomInset),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            WindTile(
                speed = weatherData.wind.speed.formatOr("m/s"),
                gust = weatherData.wind.gust.formatOr("m/s"),
                direction = weatherData.wind.deg?.let { degreesToCompass(it) } ?: NO_DATA,
                degrees = weatherData.wind.deg,
                modifier = Modifier.revealOnEnter(revealed, 0)
            )
        }

        // "Feels like" wears the weather's color: ties the tiles to the hero block
        item {
            DetailTile(
                Icons.Outlined.Thermostat, stringResource(R.string.feels_like),
                "${main.feelsLike.roundToInt()}°",
                stringResource(R.string.actual, main.temp.roundToInt()),
                Modifier.revealOnEnter(revealed, 1),
                container = tone.container,
                content = tone.content
            )
        }
        item {
            DetailTile(
                Icons.Outlined.WaterDrop, stringResource(R.string.humidity),
                "${main.humidity}%", stringResource(R.string.relative_humidity),
                Modifier.revealOnEnter(revealed, 2)
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            MapTile(
                cityLatLng = LatLng(weatherData.coord.lat, weatherData.coord.lon),
                modifier = Modifier.revealOnEnter(revealed, 3)
            )
        }

        item {
            DetailTile(
                Icons.Outlined.Visibility, stringResource(R.string.visibility),
                weatherData.visibility?.let { "${it / 1000} km" } ?: NO_DATA,
                stringResource(R.string.max_reported_is_10_km),
                Modifier.revealOnEnter(revealed, 4)
            )
        }
        item {
            DetailTile(
                Icons.Outlined.Speed, stringResource(R.string.pressure),
                "${main.pressure}", stringResource(R.string.hpa),
                Modifier.revealOnEnter(revealed, 5)
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            SunTile(
                sunrise = sunrise?.let { formatLocalTime(it, weatherData.timezone) } ?: NO_DATA,
                sunset = sunset?.let { formatLocalTime(it, weatherData.timezone) } ?: NO_DATA,
                progress = sunProgress,
                modifier = Modifier.revealOnEnter(revealed, 6)
            )
        }

        item {
            DetailTile(
                Icons.Outlined.Cloud, stringResource(R.string.cloud_cover),
                weatherData.clouds.all?.let { "$it%" } ?: NO_DATA,
                stringResource(R.string.share_of_sky_covered),
                Modifier.revealOnEnter(revealed, 7)
            )
        }
        main.seaLevel?.let { seaLevel ->
            item {
                DetailTile(
                    Icons.Outlined.Waves, stringResource(R.string.sea_level),
                    "$seaLevel", stringResource(R.string.hpa),
                    Modifier.revealOnEnter(revealed, 8)
                )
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


/** Flat rounded block: the building piece of the whole grid. */
@Composable
private fun Tile(
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(container)
            .padding(20.dp),
        content = content
    )
}


@Composable
fun DetailTile(
    icon: ImageVector,
    label: String,
    value: String,
    note: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: Color = MaterialTheme.colorScheme.onSurface,
) {
    Tile(modifier = modifier.aspectRatio(1f), container = container) {
        TileLabel(icon = icon, label = label, tint = content.copy(alpha = 0.65f))
        Spacer(Modifier.height(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall,
            color = content
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            color = content.copy(alpha = 0.65f)
        )
    }
}


@Composable
private fun StatItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}


@Composable
fun WindTile(
    speed: String,
    gust: String,
    direction: String,
    degrees: Int?,
    modifier: Modifier = Modifier,
) {
    Tile(modifier = modifier.fillMaxWidth()) {
        TileLabel(icon = Icons.Outlined.Air, label = stringResource(R.string.wind))
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                WideTileRow(label = stringResource(R.string.wind), value = speed)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                WideTileRow(label = stringResource(R.string.gusts), value = gust)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                WideTileRow(label = stringResource(R.string.direction), value = direction)
            }
            Spacer(Modifier.width(20.dp))
            WindCompass(degrees = degrees, modifier = Modifier.size(104.dp))
        }
    }
}


/**
 * A compass dial whose needle swings to the wind direction with a springy overshoot.
 * OpenWeatherMap's `deg` is where the wind comes FROM, so the arrow points the way it blows.
 */
@Composable
private fun WindCompass(degrees: Int?, modifier: Modifier = Modifier) {
    val rotation by animateFloatAsState(
        targetValue = ((degrees ?: 0) + 180).toFloat(),
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessVeryLow),
        label = "compass"
    )
    val ink = MaterialTheme.colorScheme.onSurface
    val faint = MaterialTheme.colorScheme.outline

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            // Solid dial, slightly darker than the tile
            drawCircle(color = ink.copy(alpha = 0.06f), radius = radius)
            // 36 tick marks, every 10°; longer at N/E/S/W
            for (i in 0 until 36) {
                rotate(degrees = i * 10f) {
                    val long = i % 9 == 0
                    drawLine(
                        color = if (long) ink else faint.copy(alpha = 0.5f),
                        start = Offset(center.x, center.y - radius + 5.dp.toPx()),
                        end = Offset(center.x, center.y - radius + (if (long) 13 else 9).dp.toPx()),
                        strokeWidth = (if (long) 2 else 1).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            // Needle: coral head, ink tail
            if (degrees != null) {
                rotate(degrees = rotation) {
                    val tip = Offset(center.x, center.y - radius + 20.dp.toPx())
                    val tail = Offset(center.x, center.y + radius - 20.dp.toPx())
                    drawLine(ink, tail, center, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Coral, center, tip, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    val head = Path().apply {
                        moveTo(tip.x, tip.y - 3.dp.toPx())
                        lineTo(tip.x - 7.dp.toPx(), tip.y + 9.dp.toPx())
                        lineTo(tip.x + 7.dp.toPx(), tip.y + 9.dp.toPx())
                        close()
                    }
                    drawPath(head, Coral)
                    drawCircle(ink, radius = 5.dp.toPx(), center = center)
                }
            }
        }
        Text(
            text = "N",
            style = MaterialTheme.typography.labelSmall,
            color = ink,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 15.dp)
        )
    }
}


@Composable
fun SunTile(
    sunrise: String,
    sunset: String,
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    Tile(modifier = modifier.fillMaxWidth()) {
        TileLabel(icon = Icons.Outlined.WbTwilight, label = stringResource(R.string.sun))
        Spacer(Modifier.height(12.dp))
        SunArc(
            progress = progress,
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
        )
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            StatItem(stringResource(R.string.sunrise), sunrise, Modifier.weight(1f))
            StatItem(stringResource(R.string.sunset), sunset, Modifier.weight(1f))
        }
    }
}


/** Dashed arc from sunrise to sunset; a coral sun glides along it to the current time. */
@Composable
private fun SunArc(progress: Float?, modifier: Modifier = Modifier) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress ?: 0f,
        animationSpec = tween(durationMillis = 1800, delayMillis = 500, easing = EaseOutExpo),
        label = "sunArc"
    )
    val ink = MaterialTheme.colorScheme.onSurface
    val line = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        val stroke = 2.dp.toPx()
        val arcSize = Size(size.width - 28.dp.toPx(), (size.height - 12.dp.toPx()) * 2f)
        val topLeft = Offset(14.dp.toPx(), 12.dp.toPx())

        // Horizon
        drawLine(line, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2.dp.toPx())
        // The sun's full path across the sky
        drawArc(
            color = ink.copy(alpha = 0.25f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f)))
        )

        if (progress != null) {
            // Solid arc for the part of the day already passed
            drawArc(
                color = Coral,
                startAngle = 180f,
                sweepAngle = 180f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke * 2f, cap = StrokeCap.Round)
            )
            // Sun position on the ellipse
            val angle = PI * (1.0 - animatedProgress)
            val sun = Offset(
                x = topLeft.x + arcSize.width / 2f * (1f + cos(angle).toFloat()),
                y = topLeft.y + arcSize.height / 2f * (1f - sin(angle).toFloat())
            )
            drawCircle(Coral.copy(alpha = 0.25f), radius = 16.dp.toPx(), center = sun)
            drawCircle(Coral, radius = 9.dp.toPx(), center = sun)
        }
    }
}


@Composable
fun MapTile(
    cityLatLng: LatLng,
    modifier: Modifier = Modifier,
) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(cityLatLng, 10.5f)
    }
    val darkTheme = isSystemInDarkTheme()
    val mapStyle = remember(darkTheme) { MapStyles.forTheme(darkTheme) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(MaterialTheme.shapes.large)
    ) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            // Two-tone paper / ink style to match the app
            properties = MapProperties(mapStyleOptions = mapStyle),
            // A calm preview: no buttons, and gestures off so scrolling the page never gets stuck on the map
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                mapToolbarEnabled = false,
                compassEnabled = false,
                myLocationButtonEnabled = false,
                scrollGesturesEnabled = false,
                zoomGesturesEnabled = false,
                rotationGesturesEnabled = false,
                tiltGesturesEnabled = false
            )
        ) {
            // A solid coral dot instead of the default red pin
            MarkerComposable(state = rememberUpdatedMarkerState(position = cityLatLng)) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(Paper, CircleShape)
                        .padding(4.dp)
                        .background(Coral, CircleShape)
                )
            }
        }

        // Label chip: ink pill so it reads on any map
        Box(
            modifier = Modifier
                .padding(14.dp)
                .background(Ink.copy(alpha = 0.85f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            TileLabel(icon = Icons.Outlined.Map, label = stringResource(R.string.map), tint = Paper)
        }
    }
}


@Composable
private fun WideTileRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}


@Composable
private fun TileLabel(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = tint
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}
