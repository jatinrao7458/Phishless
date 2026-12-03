package com.phishless.app.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.phishless.app.notifications.WarningResultPayload

@Composable
fun WarningResultScreen(
    payload: WarningResultPayload,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val isHindi = payload.preferredLanguage.equals("Hindi", ignoreCase = true)
    val isScam = payload.verdict == "scam"

    val headline = when {
        isScam && isHindi -> "संभावित धोखाधड़ी (Likely Scam)"
        isScam -> "Likely Scam Message"
        isHindi -> "संदिग्ध संदेश (Suspicious)"
        else -> "Suspicious Message — Be Careful"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            text = "Safety Warning",
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Cautious verdict banner
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isScam) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                val typeText = payload.scamType?.let { "$it  •  " } ?: ""
                Text(
                    text = "${typeText}Confidence: ${payload.confidence}% (${payload.sourceLabel})",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Plain-language explanation (profile language first)
        Text(
            text = "Why this looks risky",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (isHindi && payload.explanationHi.isNotBlank()) {
            Text(text = payload.explanationHi, style = MaterialTheme.typography.bodyLarge)
            if (payload.explanationEn.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = payload.explanationEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Text(text = payload.explanationEn, style = MaterialTheme.typography.bodyLarge)
            if (payload.explanationHi.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = payload.explanationHi,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (payload.redFlags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Red Flags Spotted",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            payload.redFlags.forEach { flag ->
                Text(text = "• $flag", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "What to Do Next",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = payload.advice, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Report a Cyber Scam (India)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• Call National Cyber Crime Helpline: 1930\n" +
                        "• Report online: https://cybercrime.gov.in\n" +
                        "• Do not delete the message from your SMS app if you plan to report it — Phishless never blocks or deletes messages.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930")),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Call 1930")
                    }
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://cybercrime.gov.in")),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("cybercrime.gov.in")
                    }
                }
            }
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
