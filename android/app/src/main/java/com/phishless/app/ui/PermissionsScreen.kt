package com.phishless.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

fun hasAllMemberPermissions(context: Context): Boolean {
    val smsOk = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECEIVE_SMS,
    ) == PackageManager.PERMISSION_GRANTED
    val contactsOk = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CONTACTS,
    ) == PackageManager.PERMISSION_GRANTED
    val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    return smsOk && contactsOk && notifOk
}

@Composable
fun PermissionsScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    // Incrementing refreshTick forces recomposition right after a permission dialog returns
    var refreshTick by remember { mutableIntStateOf(0) }

    val smsGranted = remember(refreshTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val contactsGranted = remember(refreshTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val notifGranted = remember(refreshTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        refreshTick++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Protection Permissions",
                style = MaterialTheme.typography.headlineSmall,
            )
            OutlinedButton(onClick = onBack) {
                Text("Back")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Phishless asks for each permission one by one and explains why before the Android popup opens.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 1. SMS Permission
        PermissionExplainCard(
            title = "1. Receive Incoming SMS",
            explanation = "So Phishless can check unknown-sender SMS messages for scams the moment they arrive. " +
                "We never block, hide, or delete any message, and message text is never stored.",
            granted = smsGranted,
            buttonText = "Continue & Allow SMS",
            onRequest = { permLauncher.launch(Manifest.permission.RECEIVE_SMS) },
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Contacts Permission
        PermissionExplainCard(
            title = "2. Read Saved Contacts",
            explanation = "Used ONLY on your phone to ignore messages from people in your contacts. " +
                "Your contact list is never uploaded or shared.",
            granted = contactsGranted,
            buttonText = "Continue & Allow Contacts",
            onRequest = { permLauncher.launch(Manifest.permission.READ_CONTACTS) },
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 3. Notification Permission (Android 13+ / Android 15)
        PermissionExplainCard(
            title = "3. Show Warning Notifications",
            explanation = "Needed on Android 13+ (including Android 15) so Phishless can warn you immediately " +
                "when an unknown text looks suspicious or like a scam.",
            granted = notifGranted,
            buttonText = "Continue & Allow Notifications",
            onRequest = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )

        Spacer(modifier = Modifier.height(16.dp))

        // POCO / Xiaomi HyperOS background reliability card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "POCO / Xiaomi HyperOS Background Reliability",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Incoming SMS broadcasts are system-exempt on Android, so they can wake Phishless even when closed. " +
                        "On POCO / HyperOS, check App Info if background checks ever stop:\n" +
                        "• Battery / App battery saver (if shown): Unrestricted / No restrictions\n" +
                        "• Permissions: verify SMS, Contacts, and Notifications are Allowed\n" +
                        "• If Android 15 shows 'Restricted setting', tap ⋮ (top right) -> Allow restricted settings.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open Phishless App Info")
                }
            }
        }
    }
}

@Composable
private fun PermissionExplainCard(
    title: String,
    explanation: String,
    granted: Boolean,
    buttonText: String,
    onRequest: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (granted) "ALLOWED" else "NEEDED",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (granted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = explanation, style = MaterialTheme.typography.bodySmall)
            if (!granted) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onRequest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(buttonText)
                }
            }
        }
    }
}
