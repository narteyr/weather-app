package hu.ait.weatherinfo.ui.theme

import androidx.compose.ui.graphics.Color

// "Color blocks": flat, confident poster colors. Neutrals are warm paper and ink;
// the weather itself supplies one bold color per city (see WeatherTone.kt).

// ---- Neutrals: light ("Paper") ----
val Paper = Color(0xFFF3EFE6)            // background
val PaperDeep = Color(0xFFE9E4D8)        // tiles
val PaperDeeper = Color(0xFFDFD8C9)      // search bar, pressed tiles
val PaperLine = Color(0xFFD5CDBC)        // hairlines
val InkSoft = Color(0xFF6B655B)          // secondary text on paper

// ---- Neutrals: dark ("Ink") ----
val Ink = Color(0xFF15130F)              // main text on paper / background at night
val InkRaised = Color(0xFF1F1D1A)        // tiles
val InkRaisedMore = Color(0xFF2A2724)    // search bar
val InkLine = Color(0xFF36322D)          // hairlines
val PaperSoft = Color(0xFFA39C90)        // secondary text on ink

// ---- Weather block colors ----
val Coral = Color(0xFFFF6B4A)            // clear day
val Indigo = Color(0xFF2E2C7A)           // clear night
val Cornflower = Color(0xFF8FB4E3)       // cloudy day
val Slate = Color(0xFF3A4254)            // cloudy night
val Teal = Color(0xFF11706F)             // rain
val Plum = Color(0xFF4E2A63)             // thunderstorm
val Ice = Color(0xFFD7E6EF)              // snow
val Stone = Color(0xFFBDB6A8)            // mist, fog, haze

val Danger = Color(0xFFD93D2B)
