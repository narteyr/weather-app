<p align="center">
  <img src="docs/icon.png" width="96" alt="Tintcast icon" />
</p>

# Tintcast

A weather app for Android, built with Jetpack Compose. Every city gets a card in the color of its sky, with the temperature up front and one plain-language line about the next 12 hours: *"Rain from 16:00, take an umbrella"*, *"Windy, gusts up to 59 km/h"*, *"Dry for the next 12 hours"*.

<p align="center">
  <img src="docs/screenshots/list_light.png" width="300" alt="Places, light theme" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/list_dark.png" width="300" alt="Places, dark theme" />
</p>

## Screenshots

### Launch

The system splash fills the drop with Tintcast's three bands, then the icon grows and fades into the app. On first launch the location card loads first.

<p align="center">
  <img src="docs/screenshots/splash.png" width="240" alt="Splash screen" />
  &nbsp;
  <img src="docs/screenshots/loading_dark.png" width="240" alt="Location card loading" />
</p>

### Places

The first card is always where you are (marked with an arrow, and it can't be removed). Each card shows the local time, the heads-up line, the temperature, the condition and today's high and low. The color and the large glyph in the corner come from the weather: coral for clear days, indigo for clear nights, cornflower for clouds, teal for rain, and so on.

| Light | Dark |
|:---:|:---:|
| <img src="docs/screenshots/list_light.png" width="300" /> | <img src="docs/screenshots/list_dark.png" width="300" /> |

### Search

Tapping the search bar shows popular places. Typing searches cities worldwide, showing each match's flag, region and country, with the matched letters in bold.

| Popular places | Results | Results, dark |
|:---:|:---:|:---:|
| <img src="docs/screenshots/search_popular_light.png" width="240" /> | <img src="docs/screenshots/search_light.png" width="240" /> | <img src="docs/screenshots/search_dark.png" width="240" /> |

### Details

Tapping a card opens the city in the same color. Below the hero are wind with a live compass, feels-like, humidity, a styled map, visibility, pressure, a sunrise-to-sunset arc and cloud cover. Data loaded for the card is reused, so the details open instantly with no second request.

| Clear day | Rain | Scrolled |
|:---:|:---:|:---:|
| <img src="docs/screenshots/details_light.png" width="240" /> | <img src="docs/screenshots/details_rain_light.png" width="240" /> | <img src="docs/screenshots/details_scrolled_light.png" width="240" /> |
| <img src="docs/screenshots/details_dark.png" width="240" /> | | <img src="docs/screenshots/details_scrolled_dark.png" width="240" /> |

### Weather alerts

One switch. When it's on, Tintcast checks the 5-day forecast for where you are every few hours and sends a notification only when something extreme is coming: heavy snow, extreme cold or heat, thunderstorms, strong gusts, very sunny hot days or heavy rain. If location isn't allowed, nothing is sent.

| Light | Dark |
|:---:|:---:|
| <img src="docs/screenshots/alerts_light.png" width="260" /> | <img src="docs/screenshots/alerts_dark.png" width="260" /> |

### Home-screen widgets

Three sizes, each matching the cards in the app and showing your location's weather. These are the previews shown in the widget picker.

<p align="center">
  <img src="docs/screenshots/widget_small.png" width="170" alt="Small widget, 2×2" />
  &nbsp;
  <img src="docs/screenshots/widget_medium.png" width="360" alt="Medium widget, 4×2" />
  &nbsp;
  <img src="docs/screenshots/widget_large.png" width="360" alt="Large widget, 4×4" />
</p>

## Features

- **Cards colored by the weather**, with an animated glyph (sun, moon, clouds, rain, storm, snow, mist) for each condition
- **Plain-language heads-up line** for the next 12 hours (storms, snow, rain from or until a time, wind, a big temperature swing, or dry)
- **My location card** first in the list, using approximate (city-level) location only
- **City search** with suggestions, flags and regions, plus a list of popular places
- **Add and remove cities**, with an empty state when the list is empty
- **Details screen** with a wind compass, feels-like, humidity, map, visibility, pressure, sun arc, clouds and sea-level pressure (shown when available)
- **Severe-weather notifications** up to 5 days ahead, enabled or disabled with a single switch
- **Home-screen widgets** in small (2×2), medium (4×2) and large (4×4)
- **Light and dark themes**, including a matching map style and status-bar icons
- **Animated splash screen** and an adaptive launcher icon with a themed (monochrome) layer
- **Shared request cache**: the list, the details screen and the widget share one 10-minute cache, so each city is fetched once

## Tech stack

- Kotlin, Jetpack Compose and Material 3
- Navigation 3 for list → details
- Hilt for dependency injection (including `@HiltWorker` workers)
- Retrofit and kotlinx.serialization for the [OpenWeatherMap](https://openweathermap.org/api) current weather, 5-day forecast and geocoding APIs
- Coil for the condition icons
- Google Maps Compose for the map tile
- WorkManager for the alert checks and widget refreshes
- Fused Location Provider for the user's approximate location
- Jetpack Glance for the widgets
- AndroidX SplashScreen
- Fonts: Fraunces for temperatures and titles, DM Sans for everything else

## Project structure

```
app/src/main/java/hu/ait/
├── data/                        # WeatherRepository (shared cache), API models, request DAO
│   └── entities/                # Main, Wind, Sys, Clouds, Forecast, GeoLocation, …
└── weatherinfo/
    ├── MainActivity.kt          # Splash, theme, NavDisplay: list → details
    ├── MainApplication.kt       # @HiltAndroidApp + WorkManager Hilt factory
    ├── alerts/                  # AlertRules, worker, notifier, location, settings sheet
    ├── di/                      # Retrofit / API module
    ├── forecast/                # ForecastSummary: the one-line heads-up
    ├── network/                 # WeatherAPI (Retrofit interface)
    ├── ui/
    │   ├── navigation/          # Route keys
    │   ├── screens/citylist/    # CityListScreen, CityCard, CityListViewModel
    │   ├── screens/details/     # WeatherDetailsScreen, WeatherDetailsViewModel
    │   └── theme/               # Colors, type, weather tones, glyphs, motion, map style
    └── widget/                  # Glance widgets, renderer, update worker
```

## Building

You need two free API keys:

- **OpenWeatherMap**: create an account at [openweathermap.org](https://openweathermap.org/api) and copy your key.
- **Google Maps SDK for Android**: create a key in the [Google Cloud console](https://console.cloud.google.com/google/maps-apis/credentials) and restrict it to Android apps with the package `hu.ait.weatherinfo` and your debug SHA-1. To get the SHA-1, run `./gradlew signingReport`.

Add them to `local.properties` in the project root. This file is git-ignored, so the keys stay on your machine:

```properties
WEATHER_API_KEY=your_openweathermap_key
WEATHER_API_BASE_URL=https://api.openweathermap.org
GOOGLE_MAPS_API_KEY=your_google_maps_key
```

Then:

1. Open the project in Android Studio and let Gradle sync.
2. Run the `app` configuration on an emulator or device running Android 7.0 (API 24) or newer.

Or from the command line:

```bash
./gradlew :app:installDebug
```

Run the unit tests (alert rules and the forecast summary) with:

```bash
./gradlew :app:testDebugUnitTest
```

## Screenshots, regenerating

The screenshots come from an emulator (1280×2856) and are put in a phone frame by a small script. Save new raw screenshots to `docs/screenshots/raw/` and run:

```bash
python3 docs/screenshots/tools/frame.py
```

The script needs Pillow (`pip install pillow`).
