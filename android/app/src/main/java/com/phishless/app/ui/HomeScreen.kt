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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.phishless.app.data.UserSession
import com.phishless.app.sms.ProtectionStatus

@Composable
fun HomeScreen(
    session: UserSession,
    backendUrl: String,
    onOpenPairing: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
) {
    val isSupervisor = session.role == "supervisor"
    val context = LocalContext.current
    val permissionsReady = hasAllMemberPermissions(context)
    val lastSmsStatus by ProtectionStatus.lastEventSummary.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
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
                        text = "You are signed in as a Family Supervisor. Create a 6-digit pairing " +
                            "code to link with a family member. Push alerts and event history come in Parts 5 & 6.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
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
                            "SMS & Contacts protection is active. Saved contacts are ignored; only unknown-sender SMS texts are checked."
                        } else {
                            "Setup needed: grant SMS, Contacts, and Notification permissions so Phishless can check unknown-sender texts."
                        },
                        style = MaterialTheme.typography.bodyMedium,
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
            OutlinedButton(
                onClick = onOpenPermissions,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (permissionsReady) "Permissions & POCO Background Settings (Ready)" else "Set Up SMS & Contacts Permissions",
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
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
