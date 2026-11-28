package hu.ait.weatherinfo.alerts

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import hu.ait.weatherinfo.MainActivity
import hu.ait.weatherinfo.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/** Shows the heads-up notifications. */
@Singleton
class AlertNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val manager = NotificationManagerCompat.from(context)

    /** True if the user allowed notifications (Android 13+ asks for permission). */
    fun canNotify(): Boolean {
        val permissionOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permissionOk && manager.areNotificationsEnabled()
    }

    /**
     * One notification per kind of weather: three cold days become
     * "Extreme cold on Thursday and 2 more days", not three separate pings.
     */
    fun notifyAlerts(alerts: List<WeatherAlert>, place: String) {
        alerts.groupBy { it.kind }.forEach { (kind, days) ->
            val first = days.minBy { it.daysAway }
            // The most extreme number across those days (coldest low, most snow...)
            val value = if (kind == AlertKind.EXTREME_COLD) days.minOf { it.value } else days.maxOf { it.value }
            val whenText = whenText(first) + moreDaysText(days.size - 1)
            show(
                id = NOTIFICATION_ID_BASE + kind.ordinal,
                title = context.getString(titleFor(kind), whenText),
                body = context.getString(bodyFor(kind), place, value.roundToInt())
            )
        }
    }

    @SuppressLint("MissingPermission")   // canNotify() checks the permission
    private fun show(id: Int, title: String, body: String) {
        if (!canNotify()) return
        ensureChannel()
        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tintcast)
            .setColor(ContextCompat.getColor(context, R.color.tintcast_teal))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(id, notification)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.alert_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = context.getString(R.string.alert_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun whenText(alert: WeatherAlert): String = when (alert.daysAway) {
        0 -> context.getString(R.string.alert_when_today)
        1 -> context.getString(R.string.alert_when_tomorrow)
        else -> {
            // dayIndex is already in the city's local time, so format it as UTC
            val weekday = SimpleDateFormat("EEEE", Locale.getDefault())
                .apply { timeZone = TimeZone.getTimeZone("UTC") }
                .format(Date(alert.dayIndex * 86_400_000L))
            context.getString(R.string.alert_when_on, weekday)
        }
    }

    private fun moreDaysText(extra: Int): String =
        if (extra <= 0) "" else " " + context.resources.getQuantityString(R.plurals.alert_more_days, extra, extra)

    private fun titleFor(kind: AlertKind) = when (kind) {
        AlertKind.HEAVY_SNOW -> R.string.alert_title_snow
        AlertKind.EXTREME_COLD -> R.string.alert_title_cold
        AlertKind.EXTREME_HEAT -> R.string.alert_title_heat
        AlertKind.THUNDERSTORM -> R.string.alert_title_storm
        AlertKind.STRONG_WIND -> R.string.alert_title_wind
        AlertKind.SUNNY_AND_HOT -> R.string.alert_title_sunny
        AlertKind.HEAVY_RAIN -> R.string.alert_title_rain
    }

    private fun bodyFor(kind: AlertKind) = when (kind) {
        AlertKind.HEAVY_SNOW -> R.string.alert_body_snow
        AlertKind.EXTREME_COLD -> R.string.alert_body_cold
        AlertKind.EXTREME_HEAT -> R.string.alert_body_heat
        AlertKind.THUNDERSTORM -> R.string.alert_body_storm
        AlertKind.STRONG_WIND -> R.string.alert_body_wind
        AlertKind.SUNNY_AND_HOT -> R.string.alert_body_sunny
        AlertKind.HEAVY_RAIN -> R.string.alert_body_rain
    }

    private companion object {
        const val CHANNEL_ID = "weather_alerts"
        const val NOTIFICATION_ID_BASE = 100
    }
}
