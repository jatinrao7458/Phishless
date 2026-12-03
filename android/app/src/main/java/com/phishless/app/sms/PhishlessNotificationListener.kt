package com.phishless.app.sms

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object NotificationListenerStatus {
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected

    fun setConnected(connected: Boolean) {
        _isConnected.value = connected
    }

    fun isPermissionEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners",
        ) ?: return false
        val expected = ComponentName(context, PhishlessNotificationListener::class.java).flattenToString()
        val shortName = ComponentName(context, PhishlessNotificationListener::class.java).flattenToShortString()
        return flat.split(":").any { it.equals(expected, ignoreCase = true) || it.equals(shortName, ignoreCase = true) }
    }
}

/**
 * Supplement to SmsReceiver for RCS / chat notifications from messaging apps ONLY.
 * Strictly ignores all non-messaging apps before reading any notification content.
 */
class PhishlessNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationListenerStatus.setConnected(true)
        Log.i(TAG, "Messaging notification listener connected.")
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationListenerStatus.setConnected(false)
        Log.w(TAG, "Messaging notification listener disconnected.")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        // 1. Strict privacy scope: act ONLY on allowed messaging apps.
        // Return immediately for every other app without reading extras.
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        if (pkg !in allowedMessagingPackages()) return

        val notification = sbn.notification ?: return

        // 2. Ignore ongoing alerts and group summary notifications ("N new messages")
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extracted = extractLatestIncomingMessage(notification) ?: return
        val (senderLabel, body) = extracted
        if (body.isBlank() || SUMMARY_TEXT_RE.matches(body)) return

        MessageCheckRunner.submitAsync(
            context = applicationContext,
            sourceLabel = "RCS/Chat",
            senderOrTitle = senderLabel,
            body = body,
        )
    }

    private fun allowedMessagingPackages(): Set<String> {
        val defaultSms = runCatching { Telephony.Sms.getDefaultSmsPackage(this) }.getOrNull()
        return buildSet {
            add("com.google.android.apps.messaging")
            add("com.android.mms")
            if (!defaultSms.isNullOrBlank()) add(defaultSms)
        }
    }

    private fun extractLatestIncomingMessage(notification: Notification): Pair<String, String>? {
        val extras = notification.extras ?: return null
        val fallbackTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()

        // Prefer MessagingStyle so updated conversation notifications only check the newest message
        // and own outgoing replies are skipped cleanly.
        val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        if (style != null) {
            val lastMsg = style.messages.lastOrNull() ?: return null
            val senderPerson = lastMsg.person

            // Own outgoing reply: person is null or matches the local user
            if (senderPerson == null) return null
            val localKey = style.user.key
            val localName = style.user.name?.toString()?.trim()
            if (!localKey.isNullOrBlank() && senderPerson.key == localKey) return null
            val senderName = senderPerson.name?.toString()?.trim().orEmpty()
            if (!localName.isNullOrBlank() && senderName.equals(localName, ignoreCase = true)) return null

            val senderLabel = senderName.ifBlank { fallbackTitle }
            val body = lastMsg.text?.toString()?.trim().orEmpty()
            return senderLabel to body
        }

        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString()
            ?.trim()
            .orEmpty()
        if (text.isEmpty()) return null
        return fallbackTitle to text
    }

    companion object {
        private const val TAG = "PhishlessSms"
        private val SUMMARY_TEXT_RE = Regex(
            "^(\\d+\\s+new\\s+messages?|checking\\s+for\\s+messages|new\\s+messages)$",
            RegexOption.IGNORE_CASE,
        )
    }
}
