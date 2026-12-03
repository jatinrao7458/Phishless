package com.phishless.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.phishless.app.BuildConfig
import com.phishless.app.data.ApiClient
import com.phishless.app.data.BackendMode
import com.phishless.app.data.SessionStore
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

    val scope = rememberCoroutineScope()
    val previewUrl = if (selectedMode == BackendMode.WIFI) {
        wifiUrl.trim().trimEnd('/').ifBlank { BuildConfig.DEFAULT_WIFI_URL }
    } else {
        BuildConfig.ADB_REVERSE_URL
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
    ) {
        Text(
            text = "Backend Server Settings",
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Choose how the app reaches your laptop FastAPI server during development.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = selectedMode == BackendMode.WIFI,
                onClick = { selectedMode = BackendMode.WIFI },
            )
            Text("Wi-Fi IP (same Wi-Fi / hotspot)")
        }

        if (selectedMode == BackendMode.WIFI) {
            OutlinedTextField(
                value = wifiUrl,
                onValueChange = { wifiUrl = it },
                label = { Text("Laptop Wi-Fi URL") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, bottom = 12.dp),
            )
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

        Spacer(modifier = Modifier.height(24.dp))
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Back")
        }
    }
}
