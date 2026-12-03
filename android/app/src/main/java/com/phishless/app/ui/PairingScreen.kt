package com.phishless.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.phishless.app.data.ApiClient
import com.phishless.app.data.ConsentText
import com.phishless.app.data.FamilyLinkItem
import com.phishless.app.data.PairingCodeResult
import com.phishless.app.data.PairingPreviewResult
import com.phishless.app.data.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PairingScreen(
    session: UserSession,
    backendUrl: String,
    apiClient: ApiClient,
    onBack: () -> Unit,
) {
    var showInviteTab by remember { mutableStateOf(session.role == "supervisor") }
    val scope = rememberCoroutineScope()

    var links by remember { mutableStateOf<List<FamilyLinkItem>>(emptyList()) }
    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Supervisor state
    var generatedCode by remember { mutableStateOf<PairingCodeResult?>(null) }

    // Member state
    var codeInput by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<PairingPreviewResult?>(null) }
    var consentType by remember { mutableStateOf("self") }

    fun refreshLinks() {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                apiClient.listFamilyLinks(session.accessToken, backendUrl)
            }
            res.onSuccess { links = it }
                .onFailure { errorMessage = it.message ?: "Failed to load links." }
        }
    }

    LaunchedEffect(session.userId, backendUrl) {
        refreshLinks()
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
                text = "Family Protection Links",
                style = MaterialTheme.typography.headlineSmall,
            )
            OutlinedButton(onClick = onBack) {
                Text("Back")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (showInviteTab) {
                Button(
                    onClick = { showInviteTab = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Guard Family")
                }
                OutlinedButton(
                    onClick = { showInviteTab = false },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Get Guarded")
                }
            } else {
                OutlinedButton(
                    onClick = { showInviteTab = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Guard Family")
                }
                Button(
                    onClick = { showInviteTab = false },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Get Guarded")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (showInviteTab) {
            // ── SUPERVISOR: Create pairing code ──────────────────────────────
            Button(
                onClick = {
                    errorMessage = null
                    statusMessage = null
                    isBusy = true
                    scope.launch {
                        val res = withContext(Dispatchers.IO) {
                            apiClient.createPairingCode(session.accessToken, backendUrl)
                        }
                        isBusy = false
                        res.onSuccess { generatedCode = it }
                            .onFailure { errorMessage = it.message ?: "Could not create code." }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Create 6-Digit Pairing Code")
            }

            if (generatedCode != null) {
                val c = generatedCode!!
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Share this code with your family member:",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = c.code,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Valid for ${c.expiresInMinutes} minutes (expires at ${formatLocalTime(c.expiresAt)}) — single use only.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        } else {
            // ── MEMBER: Enter code, review plain-language consent, agree ─────
            if (preview == null) {
                Text(
                    text = "Enter the 6-digit code from your family supervisor:",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { updated ->
                        codeInput = updated.filter { it.isDigit() }.take(6)
                    },
                    label = { Text("6-digit code") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (codeInput.length != 6) {
                            errorMessage = "Please enter the 6-digit code."
                            return@Button
                        }
                        errorMessage = null
                        statusMessage = null
                        isBusy = true
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                apiClient.previewPairingCode(session.accessToken, backendUrl, codeInput)
                            }
                            isBusy = false
                            res.onSuccess { preview = it }
                                .onFailure { errorMessage = it.message ?: "Invalid or expired code." }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Review Consent & Continue")
                }
            } else {
                val p = preview!!
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${p.supervisorName} ${ConsentText.HEADER_SUFFIX}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = p.summary, style = MaterialTheme.typography.bodyMedium)

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "What IS shared:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        p.whatIsShared.forEach { item ->
                            Text(text = "• $item", style = MaterialTheme.typography.bodySmall)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "What is NOT shared:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        p.whatIsNotShared.forEach { item ->
                            Text(text = "• $item", style = MaterialTheme.typography.bodySmall)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = p.visibilityAndControl,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = consentType == "self",
                                onClick = { consentType = "self" },
                            )
                            Text(
                                text = ConsentText.CONSENT_SELF_LABEL,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = consentType == "guardian",
                                onClick = { consentType = "guardian" },
                            )
                            Text(
                                text = ConsentText.CONSENT_GUARDIAN_LABEL,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedButton(
                                onClick = { preview = null },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = {
                                    errorMessage = null
                                    isBusy = true
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            apiClient.acceptPairingCode(
                                                session.accessToken,
                                                backendUrl,
                                                codeInput,
                                                consentType,
                                            )
                                        }
                                        isBusy = false
                                        res.onSuccess {
                                            preview = null
                                            codeInput = ""
                                            statusMessage = "Linked with ${p.supervisorName}! You can stop sharing anytime below."
                                            refreshLinks()
                                        }.onFailure { err ->
                                            errorMessage = err.message ?: "Could not link."
                                        }
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("I Agree & Link")
                            }
                        }
                    }
                }
            }
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (statusMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = statusMessage!!,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "My Family Links",
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedButton(onClick = { refreshLinks() }) {
                Text("Refresh")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (links.isEmpty()) {
            Text(
                text = "No family links yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            links.forEach { link ->
                val linkAsSupervisor = link.myRoleInLink == "supervisor"
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = link.otherUserName.ifBlank { "Family User" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = (if (linkAsSupervisor) "Guarding" else "Guarded by") +
                                "  |  Status: ${link.status.uppercase()}  |  Consent: ${link.consentType}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (link.revokedAt != null) {
                            Text(
                                text = "Stopped at: ${formatLocalTime(link.revokedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (link.status == "active") {
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    errorMessage = null
                                    statusMessage = null
                                    isBusy = true
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            apiClient.revokeLink(
                                                session.accessToken,
                                                backendUrl,
                                                link.linkId,
                                            )
                                        }
                                        isBusy = false
                                        res.onSuccess {
                                            statusMessage = if (linkAsSupervisor) {
                                                "Link revoked."
                                            } else {
                                                "Sharing stopped immediately."
                                            }
                                            refreshLinks()
                                        }.onFailure { err ->
                                            errorMessage = err.message ?: "Failed to revoke link."
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                ),
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(if (linkAsSupervisor) "Revoke Link" else "Stop sharing")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatLocalTime(isoTimestamp: String): String = runCatching {
    val instant = Instant.parse(isoTimestamp)
    DateTimeFormatter.ofPattern("dd MMM, hh:mm a")
        .withZone(ZoneId.systemDefault())
        .format(instant)
}.getOrDefault(isoTimestamp)
