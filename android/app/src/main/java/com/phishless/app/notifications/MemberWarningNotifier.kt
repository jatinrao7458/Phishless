package com.phishless.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.phishless.app.MainActivity
import com.phishless.app.data.AnalyzeResult

data class WarningResultPayload(
    val verdict: String,
    val confidence: Int,
    val scamType: String?,
    val redFlags: List<String>,
    val explanationEn: String,
    val explanationHi: String,
    val advice: String,
    val preferredLanguage: String,
    val sourceLabel: String,
)

/**
 * Shows cautious local warning notifications on the member's phone when an
 * unknown-sender message is classified as 'suspicious' or 'scam'.
 * Never fires for 'safe' messages, and never blocks or deletes any SMS.
 */
object MemberWarningNotifier {

    const val CHANNEL_ID = "phishless_scam_warnings"
    const val EXTRA_OPEN_WARNING = "open_warning_result"
    private const val EXTRA_VERDICT = "warn_verdict"
    private const val EXTRA_CONFIDENCE = "warn_confidence"
    private const val EXTRA_SCAM_TYPE = "warn_scam_type"
    private const val EXTRA_RED_FLAGS = "warn_red_flags"
    private const val EXTRA_EXPLAIN_EN = "warn_explain_en"
    private const val EXTRA_EXPLAIN_HI = "warn_explain_hi"
    private const val EXTRA_ADVICE = "warn_advice"
    private const val EXTRA_LANG = "warn_lang"
    private const val EXTRA_SOURCE = "warn_source"

    fun showWarning(
        context: Context,
        preferredLanguage: String,
        sourceLabel: String,
        result: AnalyzeResult,
    ) {
        val verdict = result.verdict.lowercase()
        if (verdict != "suspicious" && verdict != "scam") return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val isHindi = preferredLanguage.equals("Hindi", ignoreCase = true)
        val title = when {
            verdict == "scam" && isHindi -> "सावधान: यह संभावित धोखाधड़ी (scam) संदेश हो सकता है"
            verdict == "scam" -> "Warning: Likely scam message"
            isHindi -> "सावधान रहें: संदिग्ध संदेश मिला है"
            else -> "Be careful: Suspicious message"
        }

        val reason = result.redFlags.firstOrNull().orEmpty()
        val explanation = if (isHindi && result.explanationHi.isNotBlank()) {
            result.explanationHi
        } else {
            result.explanationEn
        }
        val adviceLine = result.advice.ifBlank {
            if (isHindi) "किसी भी लिंक पर क्लिक न करें और ओटीपी/पैसे न भेजें।"
            else "Do not click links or share OTP, PIN, or money."
        }

        val bodyText = buildString {
            if (reason.isNotBlank()) append(reason).append(". ")
            if (explanation.isNotBlank()) append(explanation).append(" ")
            append(adviceLine)
        }.trim()

        val notifId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
        val tapIntent = createWarningResultIntent(
            context = context,
            payload = WarningResultPayload(
                verdict = verdict,
                confidence = result.confidence,
                scamType = result.scamType,
                redFlags = result.redFlags,
                explanationEn = result.explanationEn,
                explanationHi = result.explanationHi,
                advice = adviceLine,
                preferredLanguage = preferredLanguage,
                sourceLabel = sourceLabel,
            ),
        )

        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle(title)
            .setContentText(explanation.ifBlank { bodyText })
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notifId, notification)
    }

    fun createWarningResultIntent(context: Context, payload: WarningResultPayload): Intent =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_WARNING, true)
            putExtra(EXTRA_VERDICT, payload.verdict)
            putExtra(EXTRA_CONFIDENCE, payload.confidence)
            putExtra(EXTRA_SCAM_TYPE, payload.scamType ?: "")
            putStringArrayListExtra(EXTRA_RED_FLAGS, ArrayList(payload.redFlags))
            putExtra(EXTRA_EXPLAIN_EN, payload.explanationEn)
            putExtra(EXTRA_EXPLAIN_HI, payload.explanationHi)
            putExtra(EXTRA_ADVICE, payload.advice)
            putExtra(EXTRA_LANG, payload.preferredLanguage)
            putExtra(EXTRA_SOURCE, payload.sourceLabel)
        }

    fun extractPayload(intent: Intent?): WarningResultPayload? {
        if (intent == null || !intent.getBooleanExtra(EXTRA_OPEN_WARNING, false)) return null
        return WarningResultPayload(
            verdict = intent.getStringExtra(EXTRA_VERDICT) ?: "suspicious",
            confidence = intent.getIntExtra(EXTRA_CONFIDENCE, 50),
            scamType = intent.getStringExtra(EXTRA_SCAM_TYPE)?.ifBlank { null },
            redFlags = intent.getStringArrayListExtra(EXTRA_RED_FLAGS) ?: emptyList(),
            explanationEn = intent.getStringExtra(EXTRA_EXPLAIN_EN) ?: "",
            explanationHi = intent.getStringExtra(EXTRA_EXPLAIN_HI) ?: "",
            advice = intent.getStringExtra(EXTRA_ADVICE) ?: "",
            preferredLanguage = intent.getStringExtra(EXTRA_LANG) ?: "English",
            sourceLabel = intent.getStringExtra(EXTRA_SOURCE) ?: "SMS",
        )
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Scam Warnings",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Alerts when an unknown-sender message looks suspicious or like a scam."
        }
        manager.createNotificationChannel(channel)
    }
}
