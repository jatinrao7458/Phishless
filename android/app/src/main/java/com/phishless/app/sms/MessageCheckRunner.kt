package com.phishless.app.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.phishless.app.data.ApiClient
import com.phishless.app.data.SessionStore
import com.phishless.app.notifications.MemberWarningNotifier
import com.phishless.app.overlay.OverlayAlertInput
import com.phishless.app.overlay.PhishlessOverlayService
import java.util.concurrent.Executors

/**
 * Shared background processor for both SMS broadcasts and messaging notifications.
 * Enforces member role, saved-contact gate, deduplication, and silent failure handling.
 * Never logs or stores raw message text or phone numbers.
 */
object MessageCheckRunner {

    private const val TAG = "PhishlessSms"
    private val executor = Executors.newSingleThreadExecutor()

    fun submitAsync(context: Context, sourceLabel: String, senderOrTitle: String, body: String) {
        val appContext = context.applicationContext
        executor.execute {
            processSync(appContext, sourceLabel, senderOrTitle, body)
        }
    }

    fun processSync(context: Context, sourceLabel: String, senderOrTitle: String, body: String) {
        val trimmedBody = body.trim()
        if (trimmedBody.isEmpty()) return

        val sessionStore = SessionStore(context)
        var session = sessionStore.getSession()
        if (session == null || session.role != "member") {
            return
        }

        val hasContactsPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasContactsPerm) {
            Log.i(TAG, "$sourceLabel skipped: contacts permission not granted yet.")
            ProtectionStatus.record("Skipped $sourceLabel: grant Contacts permission so saved contacts stay private.")
            return
        }

        if (ContactChecker.isSavedContactTitleOrNumber(context, senderOrTitle)) {
            Log.i(TAG, "$sourceLabel ignored: sender is a saved contact.")
            ProtectionStatus.record("Ignored $sourceLabel from saved contact (never analyzed).")
            return
        }

        if (!MessageDeduplicator.tryClaim(senderOrTitle, trimmedBody)) {
            Log.i(TAG, "$sourceLabel skipped: duplicate message already checked.")
            return
        }

        val apiClient = ApiClient(sessionStore)
        val backendUrl = sessionStore.getActiveBackendUrl()

        val analyzeResult = apiClient.analyzeSms(
            accessToken = session.accessToken,
            backendUrl = backendUrl,
            message = trimmedBody,
            sender = senderOrTitle,
        )
        session = sessionStore.getSession() ?: session

        analyzeResult.onSuccess { verdict ->
            Log.i(TAG, "Unknown-sender $sourceLabel analyzed: verdict=${verdict.verdict}")
            ProtectionStatus.record(
                "Analyzed unknown-sender $sourceLabel -> verdict=${verdict.verdict.uppercase()} (${verdict.confidence}%)"
            )
            val normalizedVerdict = verdict.verdict.lowercase()
            if (normalizedVerdict == "suspicious" || normalizedVerdict == "scam") {
                val lang = session?.preferredLanguage ?: "English"
                val isHindi = lang.equals("Hindi", ignoreCase = true)
                val reasonLine = if (isHindi && verdict.explanationHi.isNotBlank()) {
                    verdict.explanationHi
                } else {
                    verdict.explanationEn.ifBlank { verdict.redFlags.firstOrNull().orEmpty() }
                }

                // Always post the standard notification first as the safety net.
                MemberWarningNotifier.showWarning(
                    context = context,
                    preferredLanguage = lang,
                    sourceLabel = sourceLabel,
                    result = verdict,
                )

                // Then show the calm overlay on top of other apps (returns false quietly if permission is off).
                val overlayShown = PhishlessOverlayService.showAlert(
                    context = context,
                    input = OverlayAlertInput(
                        verdict = normalizedVerdict,
                        reason = reasonLine,
                        advice = verdict.advice,
                        language = lang,
                        redFlags = verdict.redFlags,
                        confidence = verdict.confidence,
                        scamType = verdict.scamType,
                        explanationEn = verdict.explanationEn,
                        explanationHi = verdict.explanationHi,
                        sourceLabel = sourceLabel,
                    ),
                )
                Log.i(TAG, "Warning delivery: notification=sent, overlayShown=$overlayShown")
            }
        }.onFailure { err ->
            Log.w(TAG, "Unknown-sender $sourceLabel skipped (${err.javaClass.simpleName})")
            ProtectionStatus.record("Skipped $sourceLabel check (offline or server unavailable).")
        }
    }
}
