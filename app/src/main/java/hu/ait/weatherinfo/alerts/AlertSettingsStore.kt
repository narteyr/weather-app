package hu.ait.weatherinfo.alerts

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Alert settings and memory, saved on the phone (SharedPreferences):
 * - whether alerts are on
 * - the last known location (saved while the app is open, so the background check
 *   never needs the "allow all the time" location permission)
 * - which events were already notified, so nobody gets the same ping twice
 */
@Singleton
class AlertSettingsStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("tintcast_alerts", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit { putBoolean(KEY_ENABLED, value) }

    /** Last known location, or null if we never got one. */
    val location: Pair<Double, Double>?
        get() = if (prefs.contains(KEY_LAT) && prefs.contains(KEY_LON))
            prefs.getString(KEY_LAT, null)!!.toDouble() to prefs.getString(KEY_LON, null)!!.toDouble()
        else null

    fun saveLocation(lat: Double, lon: Double) = prefs.edit {
        // Stored as strings: SharedPreferences has no Double
        putString(KEY_LAT, lat.toString())
        putString(KEY_LON, lon.toString())
    }

    /** Forgets the location (and the place name that came with it), e.g. when location access is taken away. */
    fun clearLocation() = prefs.edit {
        remove(KEY_LAT)
        remove(KEY_LON)
        remove(KEY_PLACE)
    }

    /** City name the forecast came back with, shown as "Watching: Budapest". */
    var placeName: String?
        get() = prefs.getString(KEY_PLACE, null)
        set(value) = prefs.edit { putString(KEY_PLACE, value) }

    var lastCheckedMillis: Long
        get() = prefs.getLong(KEY_LAST_CHECKED, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_CHECKED, value) }

    /**
     * Of these event ids, returns the ones never notified before, and marks them as notified,
     * in one locked step. Two checks running at the same moment (e.g. the periodic one and
     * "check now") can't both claim the same event, so nobody gets a double ping.
     * Events older than a week are forgotten so the list stays small.
     */
    fun claimNew(alertIds: Collection<String>, nowMillis: Long = System.currentTimeMillis()): Set<String> =
        synchronized(this) {
            val weekAgo = nowMillis - 7 * 24 * 60 * 60 * 1000L
            val kept = prefs.getStringSet(KEY_NOTIFIED, emptySet())!!
                .filter { (it.substringAfter('|').toLongOrNull() ?: 0L) > weekAgo }
            val known = kept.map { it.substringBefore('|') }.toSet()
            val fresh = alertIds.filterNot { it in known }.toSet()
            if (fresh.isNotEmpty()) {
                // commit = write now, so the next check sees it immediately
                prefs.edit(commit = true) { putStringSet(KEY_NOTIFIED, (kept + fresh.map { "$it|$nowMillis" }).toSet()) }
            }
            fresh
        }

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_LAT = "lat"
        const val KEY_LON = "lon"
        const val KEY_PLACE = "place"
        const val KEY_LAST_CHECKED = "last_checked"
        const val KEY_NOTIFIED = "notified"
    }
}
