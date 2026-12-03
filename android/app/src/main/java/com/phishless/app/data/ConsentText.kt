package com.phishless.app.data

/**
 * Centralized plain-language consent and permission wording shown to the member.
 * Keep all user-facing disclosures in this single file so Hindi translations
 * can be added easily later.
 */
object ConsentText {
    const val HEADER_SUFFIX = "wants to help protect you from scams."

    const val SUMMARY =
        "Linking allows this family supervisor to see alerts when an unknown sender sends you a suspicious or scam message."

    val WHAT_IS_SHARED = listOf(
        "Safety verdicts (suspicious or scam) and plain-language warning reasons for messages and calls from unknown senders.",
    )

    val WHAT_IS_NOT_SHARED = listOf(
        "Messages or calls from your saved contacts.",
        "The actual text of your SMS/WhatsApp messages or call recordings/transcripts (never stored).",
    )

    const val VISIBILITY_AND_CONTROL =
        "This supervision is always visible to you in the app, and you can tap 'Stop sharing' at any time to cut access immediately."

    const val CONSENT_SELF_LABEL = "I am consenting for myself"
    const val CONSENT_GUARDIAN_LABEL = "I am a parent/guardian consenting for a child"

    // ── Notification Access explanation (Part 3B) ───────────────────────────
    const val NOTIF_LISTENER_TITLE = "4. RCS / Chat Alerts (Notification Access)"

    const val NOTIF_LISTENER_READS =
        "What it reads: ONLY incoming message notifications from Google Messages and your default SMS app, and ONLY from unknown senders."

    const val NOTIF_LISTENER_NEVER_READS =
        "What it NEVER reads: banking, UPI, email, social media, or any other app notifications — and never saved contacts. Message text is never stored or logged."

    const val NOTIF_LISTENER_CONTROL =
        "You can turn off Notification Access at any time in Android Settings."

    const val KNOWN_LIMIT_NOTE =
        "Known limit: RCS/chat messages will not trigger automatic checks if that chat is currently open on screen or the conversation is muted (no notification pops up). Standard cellular SMS still triggers normally."

    // ── Warning Overlay explanation (Stage 4, Part 1) ──────────────────────
    const val OVERLAY_TITLE = "5. Calm Warning Overlay (Display over other apps)"

    const val OVERLAY_WHAT_IT_SHOWS =
        "What it shows: ONLY a small warning bubble and card on top of other apps when an unknown sender sends a suspicious or scam message."

    const val OVERLAY_WHAT_IT_NEVER_DOES =
        "What it NEVER does: it never reads your screen, never blocks or deletes any message or app, and never records audio, video, or typing."

    const val OVERLAY_CONTROL =
        "You can turn 'Display over other apps' off at any time in Android Settings."

    const val OVERLAY_FALLBACK_NOTE =
        "If overlay permission is turned off, PhishLess automatically falls back to a normal notification so no scam warning is ever lost."

    // ── Overlay card copy in English & Hindi (Stage 4, Part 2) ──────────────
    data class OverlayCopy(
        val scamBadge: String,
        val suspiciousBadge: String,
        val bubbleScamShort: String,
        val bubbleSuspiciousShort: String,
        val defaultScamReason: String,
        val defaultSuspiciousReason: String,
        val defaultAdvice: String,
        val whyButton: String,
        val hideWhyButton: String,
        val reportButton: String,
        val dismissButton: String,
        val openDetailsButton: String,
        val foregroundNoticeTitle: String,
        val foregroundNoticeBody: String,
        val helplineNote: String,
        val noExtraFlags: String,
        val queuedSuffix: (Int) -> String,
        val bubbleContentDescription: (String) -> String,
    )

    private val OVERLAY_EN = OverlayCopy(
        scamBadge = "Likely scam",
        suspiciousBadge = "Suspicious",
        bubbleScamShort = "SCAM?",
        bubbleSuspiciousShort = "CHECK",
        defaultScamReason = "An unknown sender sent a message that shows common scam signs.",
        defaultSuspiciousReason = "An unknown sender sent an unusual message that may not be genuine.",
        defaultAdvice = "Do not click links or share OTP, PIN, or money.",
        whyButton = "Why?",
        hideWhyButton = "Hide",
        reportButton = "Report",
        dismissButton = "Dismiss",
        openDetailsButton = "Tap for full warning & 1930 helpline →",
        foregroundNoticeTitle = "PhishLess warning active",
        foregroundNoticeBody = "Showing a scam warning bubble on your screen.",
        helplineNote = "Need help? Call Cyber Helpline 1930 or tap Report (cybercrime.gov.in).",
        noExtraFlags = "Based on the message risk checks (message text is never shown here).",
        queuedSuffix = { count -> "+$count more" },
        bubbleContentDescription = { level ->
            "PhishLess safety alert: $level. Double tap to expand warning, or drag to move."
        },
    )

    private val OVERLAY_HI = OverlayCopy(
        scamBadge = "संभावित धोखाधड़ी (Likely scam)",
        suspiciousBadge = "संदिग्ध संदेश (Suspicious)",
        bubbleScamShort = "सावधान",
        bubbleSuspiciousShort = "जांचें",
        defaultScamReason = "किसी अनजान नंबर से आया संदेश धोखाधड़ी जैसा लग रहा है।",
        defaultSuspiciousReason = "किसी अनजान नंबर से आया यह संदेश संदिग्ध लग रहा है।",
        defaultAdvice = "किसी लिंक पर क्लिक न करें और ओटीपी, पिन या पैसे न भेजें।",
        whyButton = "क्यों?",
        hideWhyButton = "छिपाएं",
        reportButton = "रिपोर्ट",
        dismissButton = "बंद करें",
        openDetailsButton = "पूरी चेतावनी और 1930 हेल्पलाइन देखें →",
        foregroundNoticeTitle = "फिशलेस चेतावनी चालू है",
        foregroundNoticeBody = "स्क्रीन पर सुरक्षा चेतावनी दिखाई जा रही है।",
        helplineNote = "मदद के लिए हेल्पलाइन 1930 पर कॉल करें या रिपोर्ट (cybercrime.gov.in) खोलें।",
        noExtraFlags = "संदेश में जोखिम संकेत मिले हैं (संदेश का टेक्स्ट यहाँ नहीं दिखाया जाता)।",
        queuedSuffix = { count -> "+$count और" },
        bubbleContentDescription = { level ->
            "फिशलेस सुरक्षा चेतावनी: $level। चेतावनी खोलने के लिए दो बार टैप करें या खींचकर हटाएं।"
        },
    )

    fun overlayCopy(language: String): OverlayCopy =
        if (language.equals("Hindi", ignoreCase = true)) OVERLAY_HI else OVERLAY_EN
}
