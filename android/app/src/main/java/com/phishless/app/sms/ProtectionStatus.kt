package com.phishless.app.sms

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Tracks only high-level non-sensitive status for display in the UI.
 * NEVER stores message text, URLs, or phone numbers.
 */
object ProtectionStatus {
    private val _lastEventSummary = MutableStateFlow("Waiting for incoming SMS from unknown senders.")
    val lastEventSummary: StateFlow<String> = _lastEventSummary

    private val timeFmt = DateTimeFormatter.ofPattern("hh:mm:ss a")

    fun record(summary: String) {
        val stamp = LocalTime.now().format(timeFmt)
        _lastEventSummary.value = "[$stamp] $summary"
    }
}
