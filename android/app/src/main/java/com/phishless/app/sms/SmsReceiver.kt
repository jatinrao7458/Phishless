package com.phishless.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import java.util.concurrent.Executors

/**
 * Primary SMS path: receives incoming cellular SMS broadcasts.
 * Never blocks, hides, or deletes any SMS, and never logs or stores message text.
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
                MessageCheckRunner.processSync(appContext, "SMS", sender, body)
            } catch (e: Exception) {
                Log.w(TAG, "SMS check skipped (${e.javaClass.simpleName})")
                ProtectionStatus.record(
                    summary = "Skipped SMS check due to unexpected error.",
                    sourceLabel = "SMS",
                    senderLabel = sender,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "PhishlessSms"
        private val executor = Executors.newSingleThreadExecutor()
    }
}
