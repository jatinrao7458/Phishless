package com.phishless.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.phishless.app.data.UserSession
import com.phishless.app.overlay.OverlayAlertInput
import com.phishless.app.overlay.OverlayPermissionHelper
import com.phishless.app.overlay.PhishlessOverlayService
import com.phishless.app.sms.NotificationListenerStatus
import com.phishless.app.sms.ProtectionStatus

@Composable
fun HomeScreen(
    session: UserSession,
    backendUrl: String,
    onOpenEvents: () -> Unit,
    onOpenPairing: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
) {
    val isSupervisor = session.role == "supervisor"
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        val unwatchOverlay = OverlayPermissionHelper.watchOverlayChanges(context) {
            resumeTick++
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unwatchOverlay()
        }
    }

    val permissionsReady = remember(resumeTick) { hasAllMemberPermissions(context) }
    val overlayGranted = remember(resumeTick) { OverlayPermissionHelper.isOverlayGranted(context) }
    var overlayTestStatus by remember { mutableStateOf<String?>(null) }
    val supNotifGranted = remember(resumeTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
    val supNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> resumeTick++ }
    val listenerEnabled = remember(resumeTick) { NotificationListenerStatus.isPermissionEnabled(context) }
    val listenerConnected by NotificationListenerStatus.isConnected.collectAsState()
    val lastSmsStatus by ProtectionStatus.lastEventSummary.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Phishless",
                style = MaterialTheme.typography.headlineSmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenSettings) {
                    Text("Settings")
                }
                OutlinedButton(onClick = onSignOut) {
                    Text("Sign Out")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Hello, ${session.name.ifBlank { session.email }}",
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.small,
        ) {
            Text(
                text = if (isSupervisor) "ROLE: SUPERVISOR (GUARDIAN)" else "ROLE: MEMBER (PROTECTED)",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (isSupervisor) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Guardian Dashboard",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "You are signed in as a Family Supervisor. You will receive push alerts " +
                            "when a linked member gets a suspicious or scam message.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (supNotifGranted) {
                            "Push notifications: ALLOWED"
                        } else {
                            "Push notifications: OFF (tap below to receive alerts)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (supNotifGranted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                }
            }
            if (!supNotifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { supNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Allow Push Alert Notifications")
                }
            }
        } else {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Member Protection Home",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (permissionsReady) {
                            "SMS & Contacts protection is active. Saved contacts are ignored; only unknown-sender texts are checked."
                        } else {
                            "Setup needed: grant SMS, Contacts, and Notification permissions so Phishless can check unknown-sender texts."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val rcsLine = when {
                        listenerEnabled && listenerConnected -> "Google Messages RCS listener: ACTIVE"
                        listenerEnabled && !listenerConnected -> "Google Messages RCS listener: STOPPED (tap Permissions to reconnect)"
                        else -> "Google Messages RCS listener: OFF (only plain cellular SMS checked)"
                    }
                    Text(
                        text = rcsLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (listenerEnabled && listenerConnected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (overlayGranted) {
                            "Calm warning overlay: ACTIVE (shows over other apps)"
                        } else {
                            "Calm warning overlay: OFF — falling back to normal notifications (tap Permissions below to enable)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (overlayGranted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = lastSmsStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            if (!overlayGranted) {
                Button(
                    onClick = onOpenPermissions,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Turn On Warning Overlay (Display over other apps)")
                }
            } else {
                OutlinedButton(
                    onClick = onOpenPermissions,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (permissionsReady && listenerEnabled && listenerConnected) {
                            "Permissions, RCS & Overlay (All Active)"
                        } else {
                            "Set Up SMS, Contacts, RCS & Overlay"
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Test Warning Overlay (Part 2)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap a button below, then press Home or open Chrome to inspect the overlay over another app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = {
                                val shown = PhishlessOverlayService.showAlert(
                                    context,
                                    OverlayAlertInput(
                                        verdict = "scam",
                                        reason = if (session.preferredLanguage.equals("Hindi", true)) {
                                            "यह संदेश नकली केवाईसी अपडेट और संदिग्ध लिंक के संकेत दिखाता है।"
                                        } else {
                                            "This message claims urgent KYC expiry and pushes an untrusted link."
                                        },
                                        advice = if (session.preferredLanguage.equals("Hindi", true)) {
                                            "लिंक पर क्लिक न करें और किसी को ओटीपी न बताएं।"
                                        } else {
                                            "Do not click any link or share your OTP or bank PIN."
                                        },
                                        language = session.preferredLanguage,
                                        redFlags = listOf(
                                            "Fake urgent bank/KYC warning",
                                            "Suspicious non-bank link",
                                            "Requests immediate action",
                                        ),
                                        confidence = 95,
                                        scamType = "Fake KYC Scam",
                                    ),
                                )
                                overlayTestStatus = if (shown) {
                                    "Scam overlay shown! Switch to Home screen or Chrome to test."
                                } else {
                                    "Overlay permission is OFF — enable it above first."
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Test Scam")
                        }

                        OutlinedButton(
                            onClick = {
                                val shown = PhishlessOverlayService.showAlert(
                                    context,
                                    OverlayAlertInput(
                                        verdict = "suspicious",
                                        reason = if (session.preferredLanguage.equals("Hindi", true)) {
                                            "अनजान भेजने वाले से एक संदिग्ध छोटा लिंक और ऑफर मिला है।"
                                        } else {
                                            "An unknown sender included a shortened link and an unusual offer."
                                        },
                                        advice = if (session.preferredLanguage.equals("Hindi", true)) {
                                            "भरोसा करने से पहले असली कंपनी से पुष्टि करें।"
                                        } else {
                                            "Verify with the official app or helpline before replying."
                                        },
                                        language = session.preferredLanguage,
                                        redFlags = listOf(
                                            "Shortened link hides destination",
                                            "Unknown sender not in contacts",
                                        ),
                                        confidence = 72,
                                        scamType = "Suspicious Link",
                                    ),
                                )
                                overlayTestStatus = if (shown) {
                                    "Suspicious overlay shown! Check the bubble & card."
                                } else {
                                    "Overlay permission is OFF — enable it above first."
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Test Suspicious")
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val shown = PhishlessOverlayService.showAlert(
                                context,
                                OverlayAlertInput(
                                    verdict = "safe",
                                    reason = "Genuine OTP message.",
                                    advice = "Safe.",
                                    language = session.preferredLanguage,
                                ),
                            )
                            overlayTestStatus = if (!shown) {
                                "Verified: SAFE verdict triggered NO overlay."
                            } else {
                                "Unexpected: safe showed an overlay."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Test Safe (Must Show No Overlay)")
                    }

                    if (overlayTestStatus != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = overlayTestStatus!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onOpenEvents,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (isSupervisor) "View Family Alerts" else "My Alert History")
        }

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onOpenPairing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (isSupervisor) "Invite Family / My Links" else "Family Sharing & Consent")
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Language: ${session.preferredLanguage}  |  Server: $backendUrl",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
