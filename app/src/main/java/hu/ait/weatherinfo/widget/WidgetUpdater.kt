package hu.ait.weatherinfo.widget

import android.content.Context
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Starts, stops and triggers the widget's background refresh. */
object WidgetUpdater {
    private const val PERIODIC_WORK = "widget-refresh"
    private const val NOW_WORK = "widget-refresh-now"

    private val needsInternet = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** Every hour while at least one widget is on the home screen. */
    fun start(context: Context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WidgetUpdateWorker>(1, TimeUnit.HOURS).setConstraints(needsInternet).build()
        )
    }

    /** Refresh right away: a widget was just added, the app opened, or the city list changed. */
    fun refreshNow(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            NOW_WORK,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<WidgetUpdateWorker>().setConstraints(needsInternet).build()
        )
    }

    /** The last widget was removed: no more background work. */
    fun stop(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK)
        WorkManager.getInstance(context).cancelUniqueWork(NOW_WORK)
    }
}

/**
 * Which city the widget shows when the app doesn't know the user's location:
 * the first city in their list. (The list itself only lives in memory, so we keep this one name.)
 */
@Singleton
class WidgetCityStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("tintcast_widget", Context.MODE_PRIVATE)

    var city: String?
        get() = prefs.getString(KEY_CITY, null)
        set(value) = prefs.edit { if (value == null) remove(KEY_CITY) else putString(KEY_CITY, value) }

    private companion object {
        const val KEY_CITY = "city"
    }
}
