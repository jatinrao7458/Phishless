package com.phishless.app.sms

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import android.util.Log
import androidx.core.content.ContextCompat
import com.phishless.app.data.ApiClient
import com.phishless.app.data.SessionStore
import java.util.concurrent.Executors

/**
 * Receives incoming SMS broadcasts.
 * - Never blocks, hides, or deletes any SMS.
 * - If caller is not a signed-in member, or sender is a saved contact, does nothing.
 * - Never logs or stores message text or raw phone numbers.
 */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val sender = messages.firstOrNull()?.displayOriginatingAddress?.trim().orEmpty()
        val body = messages.joinToString(separator = "") { it.displayMessageBody ?: "" }.trim()
        if (body.isEmpty()) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()

        executor.execute {
            try {
                handleIncomingSms(appContext, sender, body)
            } catch (e: Exception) {
                Log.w(TAG, "SMS check skipped (${e.javaClass.simpleName})")
                ProtectionStatus.record("Skipped SMS check due to unexpected error.")
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleIncomingSms(context: Context, sender: String, body: String) {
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
            // Privacy gate requires contacts permission so saved contacts are never sent to AI
            Log.i(TAG, "SMS skipped: contacts permission not granted yet.")
            ProtectionStatus.record("Skipped SMS: grant Contacts permission so saved contacts stay private.")
            return
        }

        if (ContactChecker.isSavedContact(context, sender)) {
            Log.i(TAG, "SMS ignored: sender is a saved contact.")
            ProtectionStatus.record("Ignored SMS from saved contact (never analyzed).")
            return
        }

        val apiClient = ApiClient()
        val backendUrl = sessionStore.getActiveBackendUrl()

        var analyzeResult = apiClient.analyzeSms(
            accessToken = session.accessToken,
            backendUrl = backendUrl,
            message = body,
            sender = sender,
        )

        // If access token expired (401), refresh once via Supabase and retry
        if (analyzeResult.isFailure && analyzeResult.exceptionOrNull()?.message?.contains("401") == true) {
            val refreshed = apiClient.refreshSession(session, backendUrl)
            refreshed.onSuccess { updatedSession ->
                sessionStore.saveSession(updatedSession)
                session = updatedSession
                analyzeResult = apiClient.analyzeSms(
                    accessToken = updatedSession.accessToken,
                    backendUrl = backendUrl,
                    message = body,
                    sender = sender,
                )
            }
        }

        analyzeResult.onSuccess { verdict ->
            Log.i(TAG, "Unknown-sender SMS analyzed: verdict=${verdict.verdict}")
            ProtectionStatus.record(
                "Analyzed unknown-sender SMS -> verdict=${verdict.verdict.uppercase()} (${verdict.confidence}%)"
            )
            // Part 4 will trigger the member warning notification here when verdict is suspicious/scam
        }.onFailure { err ->
            // Quietly skip on network/server/limit error — never store raw message text on disk
            Log.w(TAG, "Unknown-sender SMS skipped (${err.javaClass.simpleName})")
            ProtectionStatus.record("Skipped SMS check (offline or server unavailable).")
        }
    }

    companion object {
        private const val TAG = "PhishlessSms"
        private val executor = Executors.newSingleThreadExecutor()
    }
}
