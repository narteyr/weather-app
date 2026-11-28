package hu.ait.weatherinfo

import android.os.Bundle
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import dagger.hilt.android.AndroidEntryPoint
import hu.ait.weatherinfo.ui.navigation.CityListScreenRoute
import hu.ait.weatherinfo.ui.navigation.WeatherDetailsScreenRoute
import hu.ait.weatherinfo.ui.screens.citylist.CityListScreen
import hu.ait.weatherinfo.ui.screens.details.WeatherDetailsScreen
import hu.ait.weatherinfo.ui.theme.EaseOutExpo
import hu.ait.weatherinfo.ui.theme.StatusBarIcons
import hu.ait.weatherinfo.ui.theme.WeatherInfoTheme

private const val SPLASH_EXIT_MS = 380L

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Must come before super.onCreate: shows the ink splash with the filling drop (Theme.Tintcast.Starting)
        val splashScreen = installSplashScreen()

        // Content draws behind transparent system bars; icons follow light / dark mode.
        // The details screen flips them to suit its color block (see StatusBarIcons).
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Leaving the splash: the drop zooms toward you while the splash fades into the app
        splashScreen.setOnExitAnimationListener { splash ->
            splash.iconView.animate()
                .scaleX(1.8f).scaleY(1.8f)
                .setDuration(SPLASH_EXIT_MS)
                .setInterpolator(AccelerateInterpolator())
                .start()
            splash.view.animate()
                .alpha(0f)
                .setDuration(SPLASH_EXIT_MS)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction { splash.remove() }
                .start()
        }

        setContent {
            WeatherInfoTheme {
                // Dark icons on paper, light icons on ink. Set here too because the splash screen
                // can leave its own (light) icons behind when it hands over to the app.
                // The details screen overrides this for its color block and restores it on leaving.
                StatusBarIcons(lightIcons = isSystemInDarkTheme())

                // No Scaffold padding: each screen draws edge to edge
                // and pads its own content away from the system bars.
                NavGraph(Modifier.fillMaxSize())
            }
        }
    }
}


@Composable
fun NavGraph(
    modifier : Modifier
) {
    val backStack = rememberNavBackStack(CityListScreenRoute)
    NavDisplay(
        backStack = backStack,
        onBack = {backStack.removeLastOrNull()},
        // Gives each screen on the back stack its own ViewModel (cleared when you leave it).
        // Without this every details screen shares one ViewModel and briefly shows the previous city.
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        // Opening a city: the details screen zooms in from slightly smaller while the list fades
        transitionSpec = {
            (fadeIn(tween(450)) + scaleIn(tween(650, easing = EaseOutExpo), initialScale = 0.92f)) togetherWith
                (fadeOut(tween(300)) + scaleOut(tween(650, easing = EaseOutExpo), targetScale = 1.04f))
        },
        // Going back: the reverse, so it feels like stepping out
        popTransitionSpec = {
            (fadeIn(tween(450)) + scaleIn(tween(650, easing = EaseOutExpo), initialScale = 1.04f)) togetherWith
                (fadeOut(tween(300)) + scaleOut(tween(650, easing = EaseOutExpo), targetScale = 0.92f))
        },
        entryProvider = entryProvider {
            entry<CityListScreenRoute> {
                CityListScreen(modifier = modifier){
                    backStack.add(WeatherDetailsScreenRoute(it))
                }
            }

            entry<WeatherDetailsScreenRoute> {
                WeatherDetailsScreen(
                    modifier = modifier,
                    cityName = it.cityName,
                    onBack = { backStack.removeLastOrNull() }
                )
            }
        }
    )
}
