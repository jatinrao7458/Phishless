package com.phishless.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.unit.dp
import com.phishless.app.data.ApiClient
import com.phishless.app.data.EventItem
import com.phishless.app.data.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsListScreen(
    session: UserSession,
    backendUrl: String,
    apiClient: ApiClient,
    onBack: () -> Unit,
) {
    val isSupervisor = session.role == "supervisor"
    val scope = rememberCoroutineScope()

    var events by remember { mutableStateOf<List<EventItem>>(emptyList()) }
    var selectedVerdict by remember { mutableStateOf<String?>(null) }
    var isInitialLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var busyEventId by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun loadEvents(asPullRefresh: Boolean = false) {
        scope.launch {
            if (asPullRefresh) {
                isRefreshing = true
            } else if (events.isEmpty()) {
                isInitialLoading = true
            }
            errorMessage = null

            val res = withContext(Dispatchers.IO) {
                apiClient.listEvents(
                    accessToken = session.accessToken,
                    backendUrl = backendUrl,
                    verdict = selectedVerdict,
                    limit = 50,
                    offset = 0,
                )
            }
            isInitialLoading = false
            isRefreshing = false

            res.onSuccess { events = it }
                .onFailure { err -> errorMessage = err.message ?: "Could not load events." }
        }
    }

    LaunchedEffect(session.userId, backendUrl, selectedVerdict) {
        loadEvents(asPullRefresh = false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Family & My Alerts",
                style = MaterialTheme.typography.headlineSmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { loadEvents(asPullRefresh = true) }) {
                    Text("Refresh")
                }
                OutlinedButton(onClick = onBack) {
                    Text("Back")
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Verdict filter chips (delegated to GET /events?verdict=...)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val filters = listOf<Pair<String?, String>>(
                null to "All",
                "scam" to "Scam",
                "suspicious" to "Suspicious",
                "safe" to "Safe",
            )
            filters.forEach { (value, label) ->
                FilterChip(
                    selected = selectedVerdict == value,
                    onClick = { selectedVerdict = value },
                    label = { Text(label) },
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { loadEvents(asPullRefresh = true) },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                isInitialLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                errorMessage != null && events.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { loadEvents(asPullRefresh = false) }) {
                            Text("Retry")
                        }
                    }
                }

                events.isEmpty() -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp),
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "No flagged messages or family alerts yet.",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Pull down to refresh anytime. Genuine safe messages leave no trace.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (errorMessage != null) {
                            item {
                                Text(
                                    text = errorMessage!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }

                        items(events, key = { it.id }) { item ->
                            val isGuardedMember = item.memberId != session.userId
                            EventCard(
                                item = item,
                                isGuardedMember = isGuardedMember,
                                preferredLanguage = session.preferredLanguage,
                                isBusy = busyEventId == item.id,
                                onMarkSafe = {
                                    busyEventId = item.id
                                    errorMessage = null
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            apiClient.markEventSafe(
                                                accessToken = session.accessToken,
                                                backendUrl = backendUrl,
                                                eventId = item.id,
                                                note = "Marked safe by supervisor",
                                            )
                                        }
                                        busyEventId = null
                                        res.onSuccess { loadEvents(asPullRefresh = false) }
                                            .onFailure { err -> errorMessage = err.message ?: "Failed to update event." }
                                    }
                                },
                                onDelete = {
                                    busyEventId = item.id
                                    errorMessage = null
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            apiClient.deleteEvent(
                                                accessToken = session.accessToken,
                                                backendUrl = backendUrl,
                                                eventId = item.id,
                                            )
                                        }
                                        busyEventId = null
                                        res.onSuccess { loadEvents(asPullRefresh = false) }
                                            .onFailure { err -> errorMessage = err.message ?: "Failed to delete event." }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventCard(
    item: EventItem,
    isGuardedMember: Boolean,
    preferredLanguage: String,
    isBusy: Boolean,
    onMarkSafe: () -> Unit,
    onDelete: () -> Unit,
) {
    val isHindi = preferredLanguage.equals("Hindi", ignoreCase = true)
    val badgeColor = when (item.verdict) {
        "scam" -> MaterialTheme.colorScheme.errorContainer
        "suspicious" -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val explanation = if (isHindi && item.explanationHi.isNotBlank()) {
        item.explanationHi
    } else {
        item.explanationEn
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = badgeColor,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = item.verdict.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                Text(
                    text = formatEventTime(item.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isGuardedMember && item.memberName.isNotBlank()) {
                Text(
                    text = "Member: ${item.memberName}  •  ${item.kind.uppercase()}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Text(
                    text = "My phone  •  ${item.kind.uppercase()}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            val typeLabel = item.scamType?.ifBlank { null } ?: "Flagged message"
            Text(
                text = "$typeLabel  •  ${item.confidence}% confidence",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )

            if (explanation.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = explanation, style = MaterialTheme.typography.bodySmall)
            }

            if (item.redFlags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                item.redFlags.forEach { flag ->
                    Text(
                        text = "• $flag",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (item.reviewedAt != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Marked safe by guardian (${formatEventTime(item.reviewedAt)})" +
                        (item.originalVerdict?.let { " • originally $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isGuardedMember) {
                if (item.verdict != "safe") {
                    OutlinedButton(
                        onClick = onMarkSafe,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (isBusy) "Updating..." else "Mark as Safe")
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onDelete,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isBusy) "Deleting..." else "Delete")
                }
            }
        }
    }
}

private fun formatEventTime(iso: String): String = runCatching {
    val instant = Instant.parse(iso)
    DateTimeFormatter.ofPattern("dd MMM, hh:mm a")
        .withZone(ZoneId.systemDefault())
        .format(instant)
}.getOrDefault(iso)
