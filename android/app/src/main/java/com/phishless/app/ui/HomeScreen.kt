package com.phishless.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.phishless.app.R
import com.phishless.app.data.UserSession
import com.phishless.app.sms.ProtectionStatus
import com.phishless.app.sms.RecentSmsCheck
import com.phishless.app.ui.components.PhishlessBrandMark
import com.phishless.app.ui.components.PhishlessPrimaryButton
import com.phishless.app.ui.components.PhishlessSecondaryButton
import com.phishless.app.ui.components.VerdictBadge
import com.phishless.app.ui.components.VerdictLevel
import com.phishless.app.ui.theme.PhishlessTheme

@Composable
fun HomeScreen(
    session: UserSession,
    backendUrl: String,
    onOpenEvents: () -> Unit,
    onOpenPairing: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
) {
    val recentChecks by ProtectionStatus.recentChecks.collectAsState()

    HomeScreenContent(
        session = session,
        backendUrl = backendUrl,
        recentChecks = recentChecks,
        onOpenEvents = onOpenEvents,
        onOpenPairing = onOpenPairing,
        onOpenSettings = onOpenSettings,
        onSignOut = onSignOut,
    )
}

@Composable
internal fun HomeScreenContent(
    session: UserSession,
    backendUrl: String,
    recentChecks: List<RecentSmsCheck>,
    onOpenEvents: () -> Unit,
    onOpenPairing: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
) {
    val isHindi = session.preferredLanguage.equals("Hindi", ignoreCase = true)
    val latestCheck = recentChecks.firstOrNull()
    val lastThreeChecks = recentChecks.take(3)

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                PhishlessBrandMark(
                    logoSize = 34.dp,
                    showWordmark = false,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            OutlinedButton(
                onClick = onOpenSettings,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Hello, ${session.name.ifBlank { session.email }}",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.small,
        ) {
            Text(
                text = "ACTIVE PROTECTION & FAMILY GUARD",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Part 3: Dedicated Incoming SMS / Live Result card
        IncomingSmsStatusCard(
            latestCheck = latestCheck,
            isHindi = isHindi,
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Part 4: Last 3 SMS Checks card directly above View Family & My Alerts button
        RecentSmsChecksCard(
            checks = lastThreeChecks,
            isHindi = isHindi,
        )

        Spacer(modifier = Modifier.height(16.dp))

        PhishlessPrimaryButton(
            text = "View Family & My Alerts",
            onClick = onOpenEvents,
        )

        Spacer(modifier = Modifier.height(10.dp))
        PhishlessSecondaryButton(
            text = "Family Links (Guard or Get Guarded)",
            onClick = onOpenPairing,
        )

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onSignOut,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = PhishlessTheme.spacing.buttonMinHeight),
        ) {
            Text(
                text = "Sign Out",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Language: ${session.preferredLanguage}  |  Server: $backendUrl",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun IncomingSmsStatusCard(
    latestCheck: RecentSmsCheck?,
    isHindi: Boolean,
) {
    val verdictLevel = latestCheck?.verdict?.let { VerdictLevel.fromRaw(it) }
    val borderColor = when (verdictLevel) {
        VerdictLevel.SCAM -> PhishlessTheme.verdictColors.scamBorder
        VerdictLevel.SUSPICIOUS -> PhishlessTheme.verdictColors.suspiciousBorder
        VerdictLevel.SAFE -> PhishlessTheme.verdictColors.safeBorder
        null -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Incoming SMS Status",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (verdictLevel != null) {
                    VerdictBadge(level = verdictLevel)
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.extraSmall,
                    ) {
                        Text(
                            text = if (latestCheck == null) "Waiting" else "Checked",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (latestCheck == null) {
                Text(
                    text = "Waiting for incoming SMS from unknown senders.",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "When an unknown-sender text arrives, its safety verdict and reason will appear clearly right here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val summary = if (isHindi && latestCheck.summaryHi.isNotBlank()) {
                    latestCheck.summaryHi
                } else {
                    latestCheck.summaryEn
                }
                val confidenceSuffix = latestCheck.confidence?.let { " • $it% confidence" }.orEmpty()

                Text(
                    text = "${latestCheck.sourceLabel} • ${latestCheck.maskedSender} • ${latestCheck.timestamp}$confidenceSuffix",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (latestCheck.advice.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = latestCheck.advice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentSmsChecksCard(
    checks: List<RecentSmsCheck>,
    isHindi: Boolean,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Last 3 SMS Messages",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (checks.isEmpty()) "0 of 3" else "${checks.size} recent",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (checks.isEmpty()) {
                Text(
                    text = "No incoming SMS messages checked yet. The last 3 SMS checks on this phone will show here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                checks.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                    RecentSmsCheckRow(item = item, isHindi = isHindi)
                }
            }
        }
    }
}

@Composable
private fun RecentSmsCheckRow(
    item: RecentSmsCheck,
    isHindi: Boolean,
) {
    val summary = if (isHindi && item.summaryHi.isNotBlank()) {
        item.summaryHi
    } else {
        item.summaryEn
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${item.sourceLabel} • ${item.maskedSender}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = item.timestamp,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (item.verdict != null) {
                VerdictBadge(level = VerdictLevel.fromRaw(item.verdict))
                if (item.confidence != null) {
                    Text(
                        text = "${item.confidence}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.extraSmall,
                ) {
                    Text(
                        text = "Not analyzed",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(name = "Home - Waiting (Light)", showBackground = true)
@Composable
private fun PreviewHomeWaiting() {
    PhishlessTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreenContent(
                session = UserSession(
                    accessToken = "",
                    refreshToken = "",
                    userId = "u1",
                    email = "asha@example.com",
                    name = "Asha Sharma",
                    role = "member",
                    preferredLanguage = "English",
                ),
                backendUrl = "https://phishless.onrender.com",
                recentChecks = emptyList(),
                onOpenEvents = {},
                onOpenPairing = {},
                onOpenSettings = {},
                onSignOut = {},
            )
        }
    }
}

@Preview(name = "Home - Last 3 SMS (Light)", showBackground = true)
@Composable
private fun PreviewHomeWithChecks() {
    PhishlessTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreenContent(
                session = UserSession(
                    accessToken = "",
                    refreshToken = "",
                    userId = "u1",
                    email = "asha@example.com",
                    name = "Asha Sharma",
                    role = "member",
                    preferredLanguage = "English",
                ),
                backendUrl = "https://phishless.onrender.com",
                recentChecks = listOf(
                    RecentSmsCheck(
                        id = 3,
                        timestamp = "09:14:22 AM",
                        sourceLabel = "SMS",
                        maskedSender = "••••8912",
                        verdict = "scam",
                        confidence = 95,
                        summaryEn = "Claims urgent KYC expiry and pushes an untrusted lookalike bank link.",
                        advice = "Do not click any link or share your OTP.",
                    ),
                    RecentSmsCheck(
                        id = 2,
                        timestamp = "09:05:10 AM",
                        sourceLabel = "RCS/Chat",
                        maskedSender = "VM-COURIER",
                        verdict = "suspicious",
                        confidence = 72,
                        summaryEn = "Contains a shortened link asking to confirm delivery address.",
                    ),
                    RecentSmsCheck(
                        id = 1,
                        timestamp = "08:51:04 AM",
                        sourceLabel = "SMS",
                        maskedSender = "JD-SBIINB",
                        verdict = "safe",
                        confidence = 98,
                        summaryEn = "Standard one-time password message with no risky links.",
                    ),
                ),
                onOpenEvents = {},
                onOpenPairing = {},
                onOpenSettings = {},
                onSignOut = {},
            )
        }
    }
}
