package hu.ait.weatherinfo.alerts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the alert settings sheet shows. */
data class AlertSettingsUiState(
    val enabled: Boolean,
    val placeName: String?,
    val lastCheckedMillis: Long,
    val notificationsAllowed: Boolean,
    val locationAllowed: Boolean,
)

@HiltViewModel
class AlertsViewModel @Inject constructor(
    private val store: AlertSettingsStore,
    private val scheduler: AlertScheduler,
    private val locationProvider: LocationProvider,
    private val notifier: AlertNotifier,
) : ViewModel() {

    var uiState by mutableStateOf(readState())
        private set

    private fun readState() = AlertSettingsUiState(
        enabled = store.enabled,
        placeName = store.placeName,
        lastCheckedMillis = store.lastCheckedMillis,
        notificationsAllowed = notifier.canNotify(),
        locationAllowed = locationProvider.hasPermission(),
    )

    /** Re-reads settings, e.g. after a permission dialog or when the sheet opens. */
    fun refresh() {
        uiState = readState()
    }

    /**
     * Called every time the app opens: saves the current location so the
     * background check always watches where the user actually is.
     */
    fun onAppOpened() {
        if (!store.enabled) return
        if (!locationProvider.hasPermission()) {
            store.clearLocation()          // access was taken away: stop using the old location
            refresh()
            return
        }
        viewModelScope.launch {
            locationProvider.currentLocation()?.let { store.saveLocation(it.latitude, it.longitude) }
            refresh()
        }
    }

    /** Turn alerts on (after permissions were asked) or off. */
    fun setEnabled(enabled: Boolean) {
        store.enabled = enabled
        if (enabled) {
            viewModelScope.launch {
                locationProvider.currentLocation()?.let { store.saveLocation(it.latitude, it.longitude) }
                scheduler.start()
                scheduler.checkNow()
                refresh()
            }
        } else {
            scheduler.stop()
            store.clearLocation()          // alerts off: no reason to keep the user's location
        }
        refresh()
    }

}
