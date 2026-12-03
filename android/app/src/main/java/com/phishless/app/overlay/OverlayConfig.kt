package com.phishless.app.overlay

/**
 * Single place to adjust all overlay timing, queuing, and helpline settings.
 */
object OverlayConfig {
    const val AUTO_COLLAPSE_AFTER_MS = 12_000L
    const val INTERACTION_AUTO_COLLAPSE_MS = 18_000L
    const val MAX_QUEUED_ALERTS = 3
    const val HELPLINE_NUMBER = "1930"
    const val CYBERCRIME_PORTAL_URL = "https://cybercrime.gov.in"
}
