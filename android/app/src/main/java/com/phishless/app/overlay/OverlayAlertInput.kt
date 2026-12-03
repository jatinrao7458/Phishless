package com.phishless.app.overlay

import android.content.Intent

/**
 * Reusable trigger-agnostic input for showing a warning overlay from SMS, RCS notifications,
 * or future detection paths. Never stores or accepts raw message text or full sender numbers.
 */
data class OverlayAlertInput(
    val verdict: String,
    val reason: String,
    val advice: String,
    val language: String = "English",
    val redFlags: List<String> = emptyList(),
    val confidence: Int = 50,
    val scamType: String? = null,
    val explanationEn: String = "",
    val explanationHi: String = "",
    val sourceLabel: String = "Message",
) {
    fun writeToIntent(intent: Intent) {
        intent.putExtra(EXTRA_VERDICT, verdict.lowercase())
        intent.putExtra(EXTRA_REASON, reason)
        intent.putExtra(EXTRA_ADVICE, advice)
        intent.putExtra(EXTRA_LANGUAGE, language)
        intent.putStringArrayListExtra(EXTRA_RED_FLAGS, ArrayList(redFlags))
        intent.putExtra(EXTRA_CONFIDENCE, confidence)
        intent.putExtra(EXTRA_SCAM_TYPE, scamType ?: "")
        intent.putExtra(EXTRA_EXPLAIN_EN, explanationEn)
        intent.putExtra(EXTRA_EXPLAIN_HI, explanationHi)
        intent.putExtra(EXTRA_SOURCE_LABEL, sourceLabel)
    }

    companion object {
        private const val EXTRA_VERDICT = "ov_verdict"
        private const val EXTRA_REASON = "ov_reason"
        private const val EXTRA_ADVICE = "ov_advice"
        private const val EXTRA_LANGUAGE = "ov_language"
        private const val EXTRA_RED_FLAGS = "ov_red_flags"
        private const val EXTRA_CONFIDENCE = "ov_confidence"
        private const val EXTRA_SCAM_TYPE = "ov_scam_type"
        private const val EXTRA_EXPLAIN_EN = "ov_explain_en"
        private const val EXTRA_EXPLAIN_HI = "ov_explain_hi"
        private const val EXTRA_SOURCE_LABEL = "ov_source_label"

        fun fromIntent(intent: Intent?): OverlayAlertInput? {
            if (intent == null) return null
            val verdict = intent.getStringExtra(EXTRA_VERDICT)?.trim()?.lowercase().orEmpty()
            if (verdict.isEmpty()) return null
            return OverlayAlertInput(
                verdict = verdict,
                reason = intent.getStringExtra(EXTRA_REASON).orEmpty(),
                advice = intent.getStringExtra(EXTRA_ADVICE).orEmpty(),
                language = intent.getStringExtra(EXTRA_LANGUAGE) ?: "English",
                redFlags = intent.getStringArrayListExtra(EXTRA_RED_FLAGS) ?: emptyList(),
                confidence = intent.getIntExtra(EXTRA_CONFIDENCE, 50),
                scamType = intent.getStringExtra(EXTRA_SCAM_TYPE)?.ifBlank { null },
                explanationEn = intent.getStringExtra(EXTRA_EXPLAIN_EN).orEmpty(),
                explanationHi = intent.getStringExtra(EXTRA_EXPLAIN_HI).orEmpty(),
                sourceLabel = intent.getStringExtra(EXTRA_SOURCE_LABEL) ?: "Message",
            )
        }
    }
}
