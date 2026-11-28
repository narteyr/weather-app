package hu.ait.weatherinfo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import dagger.hilt.android.AndroidEntryPoint
import hu.ait.weatherinfo.ui.navigation.CityListScreenRoute
import hu.ait.weatherinfo.ui.navigation.WeatherDetailsScreenRoute
import hu.ait.weatherinfo.ui.screens.citylist.CityListScreen
import hu.ait.weatherinfo.ui.screens.details.WeatherDetailsScreen
import hu.ait.weatherinfo.ui.theme.WeatherInfoTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WeatherInfoTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    NavGraph(Modifier.padding(innerPadding))
                }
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