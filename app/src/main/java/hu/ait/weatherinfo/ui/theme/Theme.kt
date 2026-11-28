package hu.ait.weatherinfo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// Paper by day, ink by night (follows the phone's dark mode).
// The bold weather colors (WeatherTone) look the same in both.
private val PaperColors = lightColorScheme(
    primary = Ink,
    onPrimary = Paper,
    primaryContainer = PaperDeeper,
    onPrimaryContainer = Ink,
    secondary = InkSoft,
    onSecondary = Paper,
    tertiary = Coral,
    onTertiary = Ink,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = PaperDeep,
    onSurfaceVariant = InkSoft,
    surfaceContainerLowest = Paper,
    surfaceContainerLow = PaperDeep,
    surfaceContainer = PaperDeep,
    surfaceContainerHigh = PaperDeep,       // tiles
    surfaceContainerHighest = PaperDeeper,  // search bar
    outline = InkSoft,
    outlineVariant = PaperLine,
    error = Danger,
    onError = Paper,
)

private val InkColors = darkColorScheme(
    primary = Paper,
    onPrimary = Ink,
    primaryContainer = InkRaisedMore,
    onPrimaryContainer = Paper,
    secondary = PaperSoft,
    onSecondary = Ink,
    tertiary = Coral,
    onTertiary = Ink,
    background = Ink,
    onBackground = Paper,
    surface = Ink,
    onSurface = Paper,
    surfaceVariant = InkRaised,
    onSurfaceVariant = PaperSoft,
    surfaceContainerLowest = Ink,
    surfaceContainerLow = InkRaised,
    surfaceContainer = InkRaised,
    surfaceContainerHigh = InkRaised,
    surfaceContainerHighest = InkRaisedMore,
    outline = PaperSoft,
    outlineVariant = InkLine,
    error = Coral,
    onError = Ink,
)

// Big, soft corners: the blocks read as friendly shapes, not boxes
val WeatherShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(30.dp),       // cards and tiles
    extraLarge = RoundedCornerShape(40.dp),  // hero block, search bar
)

@Composable
fun WeatherInfoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) InkColors else PaperColors,
        typography = WeatherTypography,
        shapes = WeatherShapes,
        content = content
    )
}
