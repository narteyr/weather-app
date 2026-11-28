package hu.ait.weatherinfo.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import hu.ait.data.WeatherRepository
import hu.ait.weatherinfo.forecast.ForecastSummary
import hu.ait.weatherinfo.forecast.toText
import hu.ait.weatherinfo.ui.screens.details.formatLocalTime
import hu.ait.weatherinfo.ui.screens.citylist.CityListViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlin.math.roundToInt

/**
 * Fetches the weather for the widgets (the app's first card) and saves it into each widget's state,
 * then redraws them. Runs in the background, hourly and on demand.
 */
@HiltWorker
class WidgetUpdateWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val repository: WeatherRepository,
    private val cityStore: WidgetCityStore,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val manager = GlanceAppWidgetManager(context)
        val widgets = listOf(SmallTintcastWidget(), MediumTintcastWidget(), LargeTintcastWidget())
            .flatMap { widget -> manager.getGlanceIds(widget::class.java).map { id -> widget to id } }
        if (widgets.isEmpty()) return Result.success()       // no widget on the home screen

        // The same city as the first card in the app: the user's location when it's allowed
        val city = cityStore.city ?: CityListViewModel.DEFAULT_CITY
        val (weather, forecast) = try {
            coroutineScope {
                val weather = async { repository.getWeather(city) }
                val forecast = async { repository.getForecast(city) }
                weather.await() to forecast.await()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            return Result.retry()      // offline: keep showing the last weather, try again later
        }

        val condition = weather.weather.firstOrNull()
        val headline = ForecastSummary.headline(forecast, System.currentTimeMillis() / 1000)
            .toText(context.resources)

        widgets.forEach { (widget, id) ->
            updateAppWidgetState(context, id) { state ->
                state[WidgetKeys.CITY] = weather.name
                state[WidgetKeys.TEMP] = weather.main.temp.roundToInt()
                state[WidgetKeys.HIGH] = weather.main.tempMax.roundToInt()
                state[WidgetKeys.LOW] = weather.main.tempMin.roundToInt()
                state[WidgetKeys.CONDITION] = condition?.description?.replaceFirstChar { it.uppercase() } ?: ""
                state[WidgetKeys.CONDITION_MAIN] = condition?.main ?: ""
                state[WidgetKeys.ICON] = condition?.icon ?: ""
                state[WidgetKeys.HEADLINE] = headline
                state[WidgetKeys.FEELS_LIKE] = weather.main.feelsLike.roundToInt()
                state[WidgetKeys.HUMIDITY] = weather.main.humidity
                state[WidgetKeys.WIND_KMH] = ((weather.wind.speed ?: 0.0) * 3.6).roundToInt()
                state[WidgetKeys.SUNRISE] = weather.sys.sunrise?.let { formatLocalTime(it, weather.timezone) } ?: "--"
                state[WidgetKeys.SUNSET] = weather.sys.sunset?.let { formatLocalTime(it, weather.timezone) } ?: "--"
                state[WidgetKeys.UPDATED_AT] = System.currentTimeMillis()
            }
            widget.update(context, id)
        }
        return Result.success()
    }
}
