package com.phishless.app.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.phishless.app.data.ConsentText
import com.phishless.app.overlay.OverlayPermissionHelper
import com.phishless.app.sms.NotificationListenerStatus
import com.phishless.app.sms.PhishlessNotificationListener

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
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }

    // Refresh permission, listener, and overlay status on resume or external AppOps revocation
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        val unwatchOverlay = OverlayPermissionHelper.watchOverlayChanges(context) {
            refreshTick++
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unwatchOverlay()
        }
    }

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
    val listenerEnabled = remember(refreshTick) {
        NotificationListenerStatus.isPermissionEnabled(context)
    }
    val listenerConnected by NotificationListenerStatus.isConnected.collectAsState()
    val overlayGranted = remember(refreshTick) {
        OverlayPermissionHelper.isOverlayGranted(context)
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
            text = "PhishLess explains why each permission is needed before opening Android's settings or popup.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 1. SMS Permission
        PermissionExplainCard(
            title = "1. Receive Incoming SMS",
            explanation = "So PhishLess can check unknown-sender SMS messages for scams the moment they arrive. " +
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
            explanation = "Needed on Android 13+ (including Android 15) so PhishLess can warn you immediately " +
                "when an unknown text looks suspicious or like a scam.",
            granted = notifGranted,
            buttonText = "Continue & Allow Notifications",
            onRequest = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 4. Notification Access (Google Messages RCS / Chat supplement)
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
                        text = ConsentText.NOTIF_LISTENER_TITLE,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = when {
                            listenerEnabled && listenerConnected -> "ACTIVE"
                            listenerEnabled && !listenerConnected -> "STOPPED"
                            else -> "OFF"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            listenerEnabled && listenerConnected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.error
                        },
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(text = ConsentText.NOTIF_LISTENER_READS, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = ConsentText.NOTIF_LISTENER_NEVER_READS, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = ConsentText.NOTIF_LISTENER_CONTROL,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )

                if (!listenerEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "On Android 15 sideloaded builds: if Android grays out PhishLess as a " +
                            "'Restricted setting', first open App Info below -> tap ⋮ (top right) -> " +
                            "'Allow restricted settings', then return to Notification Access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("I Understand — Open Notification Access")
                    }
                } else if (!listenerConnected) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Notification Access is enabled, but the service is currently disconnected or stopped by Android/HyperOS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = {
                                NotificationListenerService.requestRebind(
                                    ComponentName(context, PhishlessNotificationListener::class.java),
                                )
                                refreshTick++
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Reconnect Service")
                        }
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Open Settings")
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Manage Notification Access")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 5. Calm Warning Overlay (Display over other apps — Stage 4 Part 1)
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
                        text = ConsentText.OVERLAY_TITLE,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (overlayGranted) "ACTIVE" else "OFF (NOTIFICATION ONLY)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (overlayGranted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(text = ConsentText.OVERLAY_WHAT_IT_SHOWS, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = ConsentText.OVERLAY_WHAT_IT_NEVER_DOES, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = ConsentText.OVERLAY_CONTROL,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = ConsentText.OVERLAY_FALLBACK_NOTE,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overlayGranted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )

                Spacer(modifier = Modifier.height(10.dp))
                if (!overlayGranted) {
                    Button(
                        onClick = { OverlayPermissionHelper.openOverlaySettings(context) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("I Understand — Open Overlay Settings")
                    }
                } else {
                    OutlinedButton(
                        onClick = { OverlayPermissionHelper.openOverlaySettings(context) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Manage Overlay Permission")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Phone brand reliability card (HyperOS / One UI)
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Phone Brand Reliability & Restricted Settings",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• Restricted setting (Android 13-15 sideloads): open App Info below -> ⋮ (top right) -> Allow restricted settings.\n" +
                        "• POCO / Xiaomi HyperOS: in App Info -> Other permissions, check 'Display pop-up windows while running in the background' and 'Display pop-up windows'. Also check 'Display over other apps'.\n" +
                        "• Samsung One UI: check Settings -> Apps -> Special access -> 'Appear on top' is ON for PhishLess.\n" +
                        "• Battery: set PhishLess to Unrestricted / No restrictions so alerts stay alive.",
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
                    Text("Open PhishLess App Info")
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
