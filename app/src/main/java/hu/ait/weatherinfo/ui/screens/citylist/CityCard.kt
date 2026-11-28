package hu.ait.weatherinfo.ui.screens.citylist

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.ait.weatherinfo.forecast.toText
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import hu.ait.weatherinfo.R
import hu.ait.weatherinfo.ui.screens.details.formatLocalTime
import hu.ait.weatherinfo.ui.theme.WeatherGlyph
import hu.ait.weatherinfo.ui.theme.WeatherTone
import hu.ait.weatherinfo.ui.theme.animatedCount
import hu.ait.weatherinfo.ui.theme.loadingPulse
import hu.ait.weatherinfo.ui.theme.pressScale
import kotlin.math.roundToInt


@Composable
fun CityCard(
    cityName: String,
    weather: CityWeatherState?,
    onRemove: () -> Unit,
    isMyLocation: Boolean = false,          // the user's own location: marked, and can't be removed
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val data = (weather as? CityWeatherState.Loaded)?.data
    val condition = data?.weather?.firstOrNull()
    val tone = data?.let { WeatherTone.forWeather(condition?.main, condition?.icon) }

    // Neutral block while loading; it then floods with the weather's color
    val container by animateColorAsState(
        tone?.container ?: MaterialTheme.colorScheme.surfaceContainerHigh, tween(700), label = "cardColor"
    )
    val content by animateColorAsState(
        tone?.content ?: MaterialTheme.colorScheme.onSurface, tween(700), label = "cardContent"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .pressScale(interactionSource)
            .clip(MaterialTheme.shapes.large)
            .background(container)
            .clickable(interactionSource = interactionSource, indication = ripple(color = content)) { onClick() }
    ) {
        // Big animated weather shape in the top-right corner, cropped by the card's edges,
        // kept clear of the condition text at the bottom
        if (tone != null) {
            WeatherGlyph(
                kind = tone.kind,
                color = content,
                alpha = 0.14f,
                modifier = Modifier
                    .size(170.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 48.dp, y = (-44).dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 22.dp, end = 14.dp, top = 18.dp, bottom = 18.dp)
        ) {
            // Top: CITY + local time | remove
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isMyLocation) {
                            Icon(
                                imageVector = Icons.Rounded.NearMe,
                                contentDescription = stringResource(R.string.my_location),
                                tint = content,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(18.dp)
                            )
                        }
                        Text(
                            // Cities are stored as "London,GB" for the API; show just "London"
                            text = cityName.substringBefore(",").replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleLarge,
                            color = content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val headline = (weather as? CityWeatherState.Loaded)?.headline
                    Text(
                        text = when {
                            // "14:05 · Rain from 16:00, take an umbrella": local time + what to expect
                            data != null && headline != null -> stringResource(
                                R.string.time_and_headline,
                                formatLocalTime((System.currentTimeMillis() / 1000).toInt(), data.timezone),
                                headline.toText(LocalContext.current.resources)
                            )
                            data != null -> stringResource(
                                R.string.local_time,
                                formatLocalTime((System.currentTimeMillis() / 1000).toInt(), data.timezone)
                            )
                            weather is CityWeatherState.Failed -> stringResource(R.string.could_not_load)
                            else -> stringResource(R.string.loading)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = content.copy(alpha = 0.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isMyLocation) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.remove_city),
                        tint = content,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(content.copy(alpha = 0.12f))
                            .clickable { onRemove() }
                            .padding(8.dp)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Bottom: big temperature | condition + high/low
            Row(verticalAlignment = Alignment.Bottom) {
                if (data != null) {
                    Text(
                        text = "${animatedCount(data.main.temp.roundToInt(), 900)}°",
                        style = MaterialTheme.typography.displayMedium,
                        color = content
                    )
                } else if (weather is CityWeatherState.Failed) {
                    Text("--", style = MaterialTheme.typography.displayMedium, color = content.copy(alpha = 0.5f))
                } else {
                    Box(Modifier.size(width = 96.dp, height = 52.dp).loadingPulse(content))
                }

                Spacer(Modifier.weight(1f))

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (data != null) {
                        Text(
                            text = condition?.description?.replaceFirstChar { it.uppercase() } ?: "",
                            style = MaterialTheme.typography.titleSmall,
                            color = content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(150.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.high_low,
                                data.main.tempMax.roundToInt(),
                                data.main.tempMin.roundToInt()
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = content.copy(alpha = 0.75f)
                        )
                    } else if (weather !is CityWeatherState.Failed) {
                        Box(Modifier.size(width = 110.dp, height = 14.dp).loadingPulse(content))
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.size(width = 70.dp, height = 12.dp).loadingPulse(content))
                    }
                }
            }
        }
    }
}
