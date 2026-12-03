package com.phishless.app.data

/**
 * Centralized plain-language consent wording shown to the member before linking.
 * Keep all consent text in this single file so Hindi translations can be added easily later.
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
}
