package hu.ait.weatherinfo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import hu.ait.weatherinfo.R

// Fraunces: a soft, elegant serif. Light for big temperatures, SemiBold for city names.
// Used only for the few big things; everything you read is DM Sans.
val Fraunces = FontFamily(
    Font(R.font.fraunces_light, FontWeight.Light),
    Font(R.font.fraunces_regular, FontWeight.Normal),
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
)

// DM Sans: crisp, compact body face for everything you read rather than glance at.
val DMSans = FontFamily(
    Font(R.font.dmsans_regular, FontWeight.Normal),
    Font(R.font.dmsans_medium, FontWeight.Medium),
    Font(R.font.dmsans_bold, FontWeight.Bold),
)

val WeatherTypography = Typography(
    // Giant temperature in the details hero ("21°"): light and large reads as premium
    displayLarge = TextStyle(
        fontFamily = Fraunces, fontWeight = FontWeight.Light,
        fontSize = 112.sp, lineHeight = 112.sp, letterSpacing = (-0.03).em,
    ),
    // Temperature on a city card
    displayMedium = TextStyle(
        fontFamily = Fraunces, fontWeight = FontWeight.Light,
        fontSize = 64.sp, lineHeight = 64.sp, letterSpacing = (-0.03).em,
    ),
    // Big values inside detail tiles ("68%", "10 km")
    displaySmall = TextStyle(
        fontFamily = Fraunces, fontWeight = FontWeight.Normal,
        fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.02).em,
    ),
    // City name in the details hero
    headlineLarge = TextStyle(
        fontFamily = Fraunces, fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.01).em,
    ),
    // Screen title ("Places")
    headlineMedium = TextStyle(
        fontFamily = Fraunces, fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.02).em,
    ),
    // Small stats: high / low, sunrise / sunset
    headlineSmall = TextStyle(
        fontFamily = Fraunces, fontWeight = FontWeight.Normal,
        fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.01).em,
    ),
    // City name on a card
    titleLarge = TextStyle(
        fontFamily = Fraunces, fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp, lineHeight = 28.sp, letterSpacing = (-0.01).em,
    ),
    // Condition text ("Overcast clouds"), empty-state title
    titleMedium = TextStyle(
        fontFamily = DMSans, fontWeight = FontWeight.Bold,
        fontSize = 17.sp, lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = DMSans, fontWeight = FontWeight.Bold,
        fontSize = 15.sp, lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = DMSans, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = DMSans, fontWeight = FontWeight.Normal,
        fontSize = 15.sp, lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = DMSans, fontWeight = FontWeight.Normal,
        fontSize = 13.sp, lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = DMSans, fontWeight = FontWeight.Bold,
        fontSize = 14.sp, lineHeight = 20.sp,
    ),
    // Card details line ("H 24°  L 13°", local time)
    labelMedium = TextStyle(
        fontFamily = DMSans, fontWeight = FontWeight.Medium,
        fontSize = 13.sp, lineHeight = 18.sp,
    ),
    // Uppercase tile labels ("HUMIDITY", "WIND")
    labelSmall = TextStyle(
        fontFamily = DMSans, fontWeight = FontWeight.Bold,
        fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.12.em,
    ),
)
