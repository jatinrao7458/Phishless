package com.phishless.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.phishless.app.MainActivity
import com.phishless.app.data.ApiClient
import com.phishless.app.data.SessionStore
import java.util.concurrent.Executors

data class SupervisorPushPayload(
    val eventId: String,
    val memberName: String,
    val verdict: String,
    val scamType: String?,
)

/**
 * Receives Firebase Cloud Messaging pushes on the supervisor's phone.
 * Contains ONLY member name, scam type, verdict, and event_id — never message text.
 */
class PhishlessFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val appContext = applicationContext
        executor.execute {
            val store = SessionStore(appContext)
            store.saveFcmToken(token)
            val session = store.getSession() ?: return@execute
            if (session.role == "supervisor") {
                ApiClient().registerDeviceToken(
                    accessToken = session.accessToken,
                    backendUrl = store.getActiveBackendUrl(),
                    fcmToken = token,
                )
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val store = SessionStore(applicationContext)
        val session = store.getSession()
        if (session == null || session.role != "supervisor") {
            return
        }

        val data = remoteMessage.data
        val eventId = data["event_id"] ?: return
        val memberName = data["member_name"]?.ifBlank { null } ?: "Family Member"
        val verdict = data["verdict"] ?: "suspicious"
        val scamType = data["scam_type"]?.ifBlank { null }

        val title = remoteMessage.notification?.title ?: "Phishless Alert: $memberName"
        val body = remoteMessage.notification?.body
            ?: "Likely ${scamType ?: "potential scam"} ($verdict) — tap to review."

        showSupervisorNotification(applicationContext, eventId, memberName, verdict, scamType, title, body)
    }

    private fun showSupervisorNotification(
        context: Context,
        eventId: String,
        memberName: String,
        verdict: String,
        scamType: String?,
        title: String,
        body: String,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_EVENT, true)
            putExtra("event_id", eventId)
            putExtra("member_name", memberName)
            putExtra("verdict", verdict)
            putExtra("scam_type", scamType ?: "")
        }
        val notifId = (eventId.hashCode() and 0x7FFFFFFF).coerceAtLeast(1)
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notifId, notification)
        Log.i(TAG, "Displayed supervisor push alert for event.")
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Family Scam Alerts",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Alerts when a linked family member receives a suspicious or scam message."
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "PhishlessPush"
        const val CHANNEL_ID = "phishless_guardian_alerts"
        const val EXTRA_OPEN_EVENT = "open_supervisor_event"
        private val executor = Executors.newSingleThreadExecutor()

        /** Handles both foreground notifications and background FCM system-tray taps. */
        fun extractPushPayload(intent: Intent?): SupervisorPushPayload? {
            if (intent == null) return null
            val eventId = intent.getStringExtra("event_id")?.trim().orEmpty()
            if (eventId.isEmpty()) return null
            return SupervisorPushPayload(
                eventId = eventId,
                memberName = intent.getStringExtra("member_name")?.ifBlank { null } ?: "Family Member",
                verdict = intent.getStringExtra("verdict") ?: "suspicious",
                scamType = intent.getStringExtra("scam_type")?.ifBlank { null },
            )
        }
    }
}
