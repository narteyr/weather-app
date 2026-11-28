package hu.ait.weatherinfo.alerts

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import hu.ait.weatherinfo.BuildConfig
import hu.ait.weatherinfo.network.WeatherAPI
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Runs in the background (even when the app is closed): fetches the 5-day forecast
 * for the saved location and notifies about any new severe days.
 */
@HiltWorker
class WeatherAlertWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val weatherAPI: WeatherAPI,
    private val store: AlertSettingsStore,
    private val notifier: AlertNotifier,
    private val locationProvider: LocationProvider,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!store.enabled) return Result.success()

        // Alerts are only ever about where the user really is. If they took location access away,
        // forget the old spot and send nothing, rather than warning about a place they may have left.
        if (!locationProvider.hasPermission()) {
            store.clearLocation()
            return Result.success()
        }
        val (lat, lon) = store.location ?: return Result.success()   // no location yet: nothing to check

        val forecast = try {
            weatherAPI.getForecast(lat = lat, lon = lon, apiKey = BuildConfig.WEATHER_API_KEY)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            return Result.retry()      // offline or API hiccup: WorkManager tries again later
        }

        val place = forecast.city.name
        store.placeName = place
        store.lastCheckedMillis = System.currentTimeMillis()

        // Without notification permission, don't use up events: they'll be sent once it's allowed
        if (!notifier.canNotify()) return Result.success()

        // Every kind of severe weather is watched; the user only chooses alerts on or off
        val alerts = AlertRules.detect(forecast, nowSeconds = System.currentTimeMillis() / 1000)
        val newIds = store.claimNew(alerts.map { it.id })
        val newAlerts = alerts.filter { it.id in newIds }

        if (newAlerts.isNotEmpty()) notifier.notifyAlerts(newAlerts, place)
        return Result.success()
    }
}

/** Starts and stops the background checks. */
@Singleton
class AlertScheduler @Inject constructor(
    @ApplicationContext context: Context
) {
    private val workManager = WorkManager.getInstance(context)
    private val needsInternet = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** Every 6 hours; KEEP means turning alerts on twice doesn't reset the schedule. */
    fun start() {
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WeatherAlertWorker>(6, TimeUnit.HOURS)
                .setConstraints(needsInternet)
                .build()
        )
    }

    /** One check right now, e.g. just after alerts are switched on. */
    fun checkNow() {
        workManager.enqueueUniqueWork(
            CHECK_NOW_WORK,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<WeatherAlertWorker>().setConstraints(needsInternet).build()
        )
    }

    fun stop() {
        workManager.cancelUniqueWork(PERIODIC_WORK)
        workManager.cancelUniqueWork(CHECK_NOW_WORK)
    }

    private companion object {
        const val PERIODIC_WORK = "weather-alerts"
        const val CHECK_NOW_WORK = "weather-alerts-now"
    }
}
