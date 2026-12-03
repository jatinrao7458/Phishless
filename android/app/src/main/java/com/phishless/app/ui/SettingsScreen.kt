package com.phishless.app.ui

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.phishless.app.BuildConfig
import com.phishless.app.data.ApiClient
import com.phishless.app.data.BackendMode
import com.phishless.app.data.ConsentText
import com.phishless.app.data.SessionStore
import com.phishless.app.overlay.OverlayPermissionHelper
import com.phishless.app.overlay.OverlayRuntimeStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    sessionStore: SessionStore,
    apiClient: ApiClient,
    onBack: () -> Unit,
) {
    var selectedMode by remember { mutableStateOf(sessionStore.getBackendMode()) }
    var wifiUrl by remember { mutableStateOf(sessionStore.getWifiUrl()) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isTesting by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val overlayGranted = remember(refreshTick) { OverlayPermissionHelper.isOverlayGranted(context) }
    val overlayRunning by OverlayRuntimeStatus.isServiceRunning.collectAsState()
    val wasKilled by remember(refreshTick, overlayRunning) {
        mutableStateOf(OverlayRuntimeStatus.wasInterruptedBySystemKill(context))
    }
    val bgRestricted = remember(refreshTick) { OverlayRuntimeStatus.isBackgroundRestricted(context) }
    val batteryUnrestricted = remember(refreshTick) {
        OverlayRuntimeStatus.isIgnoringBatteryOptimizations(context)
    }
    val dndFilter = remember(refreshTick) { OverlayRuntimeStatus.getDndInterruptionFilter(context) }

    val scope = rememberCoroutineScope()
    val previewUrl = if (selectedMode == BackendMode.WIFI) {
        wifiUrl.trim().trimEnd('/').ifBlank { BuildConfig.DEFAULT_WIFI_URL }
    } else {
        BuildConfig.ADB_REVERSE_URL
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            text = "Backend Server Settings",
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Default live server: ${BuildConfig.DEFAULT_WIFI_URL}. You can also switch to a local Wi-Fi or USB dev server.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = selectedMode == BackendMode.WIFI,
                onClick = { selectedMode = BackendMode.WIFI },
            )
            Text("Live Cloud / Custom URL (HTTPS or Wi-Fi)")
        }

        if (selectedMode == BackendMode.WIFI) {
            OutlinedTextField(
                value = wifiUrl,
                onValueChange = { wifiUrl = it },
                label = { Text("Server URL") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, bottom = 8.dp),
            )
            if (wifiUrl.trim().trimEnd('/') != BuildConfig.DEFAULT_WIFI_URL.trimEnd('/')) {
                OutlinedButton(
                    onClick = {
                        wifiUrl = BuildConfig.DEFAULT_WIFI_URL
                        selectedMode = BackendMode.WIFI
                    },
                    modifier = Modifier.padding(start = 16.dp, bottom = 12.dp),
                ) {
                    Text("Use Live Render Server")
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = selectedMode == BackendMode.ADB_REVERSE,
                onClick = { selectedMode = BackendMode.ADB_REVERSE },
            )
            Column {
                Text("USB adb reverse (localhost)")
                Text(
                    text = "Uses ${BuildConfig.ADB_REVERSE_URL} after running: adb reverse tcp:8000 tcp:8000",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = {
                    sessionStore.saveBackendSettings(selectedMode, wifiUrl)
                    statusText = "Saved! Active URL: ${sessionStore.getActiveBackendUrl()}"
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Save")
            }

            OutlinedButton(
                onClick = {
                    sessionStore.saveBackendSettings(selectedMode, wifiUrl)
                    isTesting = true
                    statusText = "Checking $previewUrl/health..."
                    scope.launch {
                        val res = withContext(Dispatchers.IO) {
                            apiClient.checkHealth(sessionStore.getActiveBackendUrl())
                        }
                        isTesting = false
                        statusText = res.getOrElse { it.message ?: "Connection failed" }
                    }
                },
                enabled = !isTesting,
                modifier = Modifier.weight(1f),
            ) {
                Text("Test /health")
            }
        }

        if (statusText != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = statusText!!,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Known Detection Limits",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = ConsentText.KNOWN_LIMIT_NOTE,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Overlay & Background Health",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• Display over other apps: " +
                        if (overlayGranted) "ALLOWED" else "OFF (falling back to normal notifications)",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overlayGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                Spacer(modifier = Modifier.height(4.dp))
                val serviceStateLine = when {
                    !overlayGranted -> "Overlay service: NOT ACTIVE (permission is off)"
                    overlayRunning -> "Overlay service: RUNNING NOW (showing warning card/bubble)"
                    wasKilled -> "Overlay service: NOT RUNNING — was killed by phone/battery manager while showing an alert! Check Battery settings below."
                    else -> "Overlay service: IDLE (ready — sleeps to save battery until a scam/suspicious message arrives)"
                }
                Text(
                    text = "• $serviceStateLine",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (wasKilled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "• Background battery mode: " + when {
                        bgRestricted -> "RESTRICTED (phone may block overlay/RCS checks — change to Unrestricted)"
                        batteryUnrestricted -> "UNRESTRICTED (best reliability)"
                        else -> "Optimized by system (recommend setting to Unrestricted in App Info)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (bgRestricted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                val dndText = when (dndFilter) {
                    NotificationManager.INTERRUPTION_FILTER_NONE,
                    NotificationManager.INTERRUPTION_FILTER_ALARMS ->
                        "Total Silence / Alarms Only (overlays suppressed; notifications wait silently)"
                    NotificationManager.INTERRUPTION_FILTER_PRIORITY ->
                        "Priority Only (scam shows small collapsed bubble; suspicious stays notification-only)"
                    else -> "Off (full calm warning card shown)"
                }
                Text(
                    text = "• Do Not Disturb behavior: $dndText",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("App & Battery Settings")
                    }
                    if (wasKilled) {
                        OutlinedButton(
                            onClick = {
                                OverlayRuntimeStatus.clearKillFlag(context)
                                refreshTick++
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Clear Warning")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Back")
        }
    }
}
