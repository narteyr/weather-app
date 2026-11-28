package hu.ait.weatherinfo.alerts

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Gets the phone's approximate location (city-level is plenty for weather).
 * Only used while the app is open; the result is saved for the background check.
 */
@Singleton
class LocationProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val client = LocationServices.getFusedLocationProviderClient(context)
    private val prefs = context.getSharedPreferences("tintcast_location", Context.MODE_PRIVATE)

    /** We ask for location once, on first launch; after that only the alerts switch asks again. */
    var askedOnce: Boolean
        get() = prefs.getBoolean("asked_once", false)
        set(value) = prefs.edit().putBoolean("asked_once", value).apply()

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** A fresh approximate fix, falling back to the last known one. Null if unavailable. */
    @SuppressLint("MissingPermission")   // checked by hasPermission() first
    suspend fun currentLocation(): Location? {
        if (!hasPermission()) return null
        return fresh() ?: last()
    }

    @SuppressLint("MissingPermission")
    private suspend fun fresh(): Location? = suspendCancellableCoroutine { cont ->
        val cancel = CancellationTokenSource()
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancel.token)
            .addOnSuccessListener { cont.resume(it) }
            .addOnFailureListener { cont.resume(null) }
        cont.invokeOnCancellation { cancel.cancel() }
    }

    @SuppressLint("MissingPermission")
    private suspend fun last(): Location? = suspendCancellableCoroutine { cont ->
        client.lastLocation
            .addOnSuccessListener { cont.resume(it) }
            .addOnFailureListener { cont.resume(null) }
    }
}
