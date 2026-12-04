package com.phishless.app.sms

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicLong

data class RecentSmsCheck(
    val id: Long,
    val timestamp: String,
    val sourceLabel: String,
    val maskedSender: String,
    val verdict: String?,
    val confidence: Int?,
    val summaryEn: String,
    val summaryHi: String = "",
    val advice: String = "",
)

/**
 * Tracks only high-level non-sensitive status and the last 3 SMS check summaries for UI display.
 * NEVER stores raw message text, URLs, or full phone numbers.
 */
object ProtectionStatus {
    private const val MAX_RECENT_CHECKS = 3
    private val nextId = AtomicLong(1L)

    private val _lastEventSummary = MutableStateFlow("Waiting for incoming SMS from unknown senders.")
    val lastEventSummary: StateFlow<String> = _lastEventSummary

    private val _recentChecks = MutableStateFlow<List<RecentSmsCheck>>(emptyList())
    val recentChecks: StateFlow<List<RecentSmsCheck>> = _recentChecks

    private val timeFmt = DateTimeFormatter.ofPattern("hh:mm:ss a")

    fun record(
        summary: String,
        sourceLabel: String = "SMS",
        senderLabel: String = "",
        summaryHi: String = "",
    ) {
        val stamp = LocalTime.now().format(timeFmt)
        _lastEventSummary.value = "[$stamp] $summary"
        prependCheck(
            RecentSmsCheck(
                id = nextId.getAndIncrement(),
                timestamp = stamp,
                sourceLabel = sourceLabel,
                maskedSender = maskSender(senderLabel),
                verdict = null,
                confidence = null,
                summaryEn = summary,
                summaryHi = summaryHi,
            )
        )
    }

    fun recordAnalysis(
        sourceLabel: String,
        senderOrTitle: String,
        verdict: String,
        confidence: Int,
        explanationEn: String,
        explanationHi: String,
        advice: String,
    ) {
        val stamp = LocalTime.now().format(timeFmt)
        val cleanVerdict = verdict.trim().lowercase()
        _lastEventSummary.value =
            "[$stamp] Analyzed unknown-sender $sourceLabel -> verdict=${cleanVerdict.uppercase()} ($confidence%)"

        val safeEn = explanationEn.trim().ifBlank {
            "Checked unknown-sender $sourceLabel (${cleanVerdict.uppercase()}, $confidence%)."
        }
        val safeHi = explanationHi.trim().ifBlank { safeEn }

        prependCheck(
            RecentSmsCheck(
                id = nextId.getAndIncrement(),
                timestamp = stamp,
                sourceLabel = sourceLabel,
                maskedSender = maskSender(senderOrTitle),
                verdict = cleanVerdict,
                confidence = confidence,
                summaryEn = safeEn,
                summaryHi = safeHi,
                advice = advice.trim(),
            )
        )
    }

    private fun prependCheck(item: RecentSmsCheck) {
        _recentChecks.value = listOf(item) + _recentChecks.value.take(MAX_RECENT_CHECKS - 1)
    }

    internal fun maskSender(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Unknown sender"
        if (trimmed.equals("Saved contact", ignoreCase = true)) return "Saved contact"
        val digits = trimmed.filter { it.isDigit() }
        return if (digits.length >= 6) {
            "••••${digits.takeLast(4)}"
        } else {
            trimmed.take(24)
        }
    }
}
