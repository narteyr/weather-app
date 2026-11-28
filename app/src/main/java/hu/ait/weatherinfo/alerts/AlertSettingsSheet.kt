package hu.ait.weatherinfo.alerts

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import hu.ait.weatherinfo.R
import hu.ait.weatherinfo.ui.theme.Paper
import hu.ait.weatherinfo.ui.theme.Teal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Bottom sheet opened from the bell on the Places screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertSettingsSheet(
    viewModel: AlertsViewModel,
    onDismiss: () -> Unit,
) {
    val state = viewModel.uiState
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var askedForPermission by remember { mutableStateOf(false) }

    // Coming back from the phone's Settings app: permissions may have changed
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    // Location always; notifications only need asking on Android 13+
    val permissions = remember {
        buildList {
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        askedForPermission = true
        viewModel.refresh()
        // Without a location there's nothing to watch, so only turn on if it was allowed
        if (result[Manifest.permission.ACCESS_COARSE_LOCATION] == true || viewModel.uiState.locationAllowed) {
            viewModel.setEnabled(true)
        }
    }
    val openAppSettings = {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
        ) {
            Text(stringResource(R.string.alerts_title), style = MaterialTheme.typography.headlineSmall, color = colors.onBackground)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.alerts_subtitle), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)

            Spacer(Modifier.height(20.dp))

            // Master switch
            SettingRow(
                title = stringResource(R.string.alerts_switch),
                detail = when {
                    !state.enabled -> null
                    state.placeName != null -> stringResource(R.string.alerts_watching, state.placeName) +
                        (if (state.lastCheckedMillis > 0) " · " + stringResource(
                            R.string.alerts_last_checked,
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(state.lastCheckedMillis))
                        ) else "")
                    else -> stringResource(R.string.alerts_watching_unknown)
                },
                checked = state.enabled,
                emphasized = true,
                onCheckedChange = { on ->
                    when {
                        !on -> viewModel.setEnabled(false)
                        state.locationAllowed && state.notificationsAllowed -> viewModel.setEnabled(true)
                        else -> permissionLauncher.launch(permissions)
                    }
                }
            )

            // Explain what's missing, with a way to fix it
            if (askedForPermission && !state.locationAllowed) {
                PermissionNote(stringResource(R.string.alerts_need_location), openAppSettings)
            } else if (state.enabled && !state.notificationsAllowed) {
                PermissionNote(stringResource(R.string.alerts_need_notifications), openAppSettings)
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = colors.outlineVariant)

            // Just so people know what to expect; Tintcast decides when to alert, nothing to set up
            Text(
                text = stringResource(R.string.alerts_what_we_watch_label).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.alerts_what_we_watch),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface
            )
        }
    }
}


@Composable
private fun SettingRow(
    title: String,
    detail: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    emphasized: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val alpha = if (enabled) 1f else 0.45f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                color = colors.onSurface.copy(alpha = alpha)
            )
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant.copy(alpha = alpha))
            }
        }
        Spacer(Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            // Teal when on: the app's "rain" color, which also tints the alert notifications
            colors = SwitchDefaults.colors(checkedTrackColor = Teal, checkedThumbColor = Paper)
        )
    }
}


@Composable
private fun PermissionNote(text: String, onOpenSettings: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainerHigh)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
            Text(
                text = stringResource(R.string.alerts_open_settings),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clickable(onClick = onOpenSettings)
            )
        }
    }
}
