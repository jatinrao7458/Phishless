package com.phishless.app.ui

import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phishless.app.data.ApiClient
import com.phishless.app.data.EventItem
import com.phishless.app.data.UserSession
import com.phishless.app.notifications.SupervisorPushPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SupervisorEventDetailScreen(
    pushPayload: SupervisorPushPayload,
    session: UserSession,
    backendUrl: String,
    apiClient: ApiClient,
    onDone: () -> Unit,
) {
    var eventItem by remember { mutableStateOf<EventItem?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isMarkingSafe by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val isHindi = session.preferredLanguage.equals("Hindi", ignoreCase = true)

    LaunchedEffect(pushPayload.eventId, reloadKey) {
        isLoading = true
        loadError = null
        val res = withContext(Dispatchers.IO) {
            apiClient.listEvents(session.accessToken, backendUrl, limit = 50, offset = 0)
        }
        isLoading = false
        res.onSuccess { list ->
            eventItem = list.firstOrNull { it.id == pushPayload.eventId }
        }.onFailure { err ->
            loadError = err.message ?: "Could not load alert details."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            text = "Family Alert Details",
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(12.dp))
        }

        val item = eventItem
        val displayVerdict = item?.verdict ?: pushPayload.verdict
        val displayMember = item?.memberName?.ifBlank { null } ?: pushPayload.memberName
        val displayType = item?.scamType ?: pushPayload.scamType

        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (displayVerdict == "scam") {
                    MaterialTheme.colorScheme.errorContainer
                } else if (displayVerdict == "safe") {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Alert for $displayMember",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Verdict: ${displayVerdict.uppercase()}" +
                        (displayType?.let { "  •  $it" } ?: "") +
                        (item?.let { "  •  ${it.confidence}%" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        if (item != null) {
            val explanation = if (isHindi && item.explanationHi.isNotBlank()) {
                item.explanationHi
            } else {
                item.explanationEn
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Why it was flagged",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = explanation.ifBlank { "No explanation recorded." },
                style = MaterialTheme.typography.bodyMedium,
            )
            if (item.redFlags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                item.redFlags.forEach { flag ->
                    Text(text = "• $flag", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (item.reviewedAt != null || (item.verdict == "safe" && item.originalVerdict != null)) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Marked safe by guardian",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (item.verdict != "safe") {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    enabled = !isMarkingSafe,
                    onClick = {
                        isMarkingSafe = true
                        statusMessage = null
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                apiClient.markEventSafe(
                                    session.accessToken,
                                    backendUrl,
                                    item.id,
                                    "Reviewed from guardian push alert",
                                )
                            }
                            isMarkingSafe = false
                            res.onSuccess {
                                eventItem = item.copy(
                                    verdict = "safe",
                                    originalVerdict = item.verdict,
                                    reviewedAt = "now",
                                )
                                statusMessage = "Marked as safe."
                            }.onFailure { err ->
                                statusMessage = err.message ?: "Failed to mark safe."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isMarkingSafe) "Saving..." else "Mark as Safe")
                }
            }
        } else if (!isLoading) {
            Spacer(modifier = Modifier.height(12.dp))
            if (loadError != null) {
                Text(
                    text = loadError!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { reloadKey++ },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Retry")
                }
            } else {
                Text(
                    text = "No message content is shared. If the link was revoked or event was deleted, full details are hidden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (statusMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = statusMessage!!, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Back to Home")
        }
    }
}
