package com.phishless.app.sms

import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Short-lived in-memory de-duplicator so a single message arriving through both
 * SmsReceiver and NotificationListenerService is analyzed only once.
 * Stores ONLY salted HMAC-SHA256 hashes (never raw message text) with a 3-minute TTL.
 */
object MessageDeduplicator {

    private const val TTL_MS = 3 * 60 * 1000L // 3 minutes
    private const val HMAC_ALGO = "HmacSHA256"

    private val processSalt: ByteArray = ByteArray(32).also { SecureRandom().nextBytes(it) }
    private val seenHashes = LinkedHashMap<String, Long>()

    @Synchronized
    fun tryClaim(senderOrTitle: String, body: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        pruneExpired(nowMs)
        val digest = computeHash(senderOrTitle, body)
        val existingExpiry = seenHashes[digest]
        if (existingExpiry != null && existingExpiry > nowMs) {
            return false
        }
        seenHashes[digest] = nowMs + TTL_MS
        return true
    }

    @Synchronized
    internal fun clearForTests() {
        seenHashes.clear()
    }

    private fun pruneExpired(nowMs: Long) {
        val it = seenHashes.entries.iterator()
        while (it.hasNext()) {
            if (it.next().value <= nowMs) {
                it.remove()
            }
        }
    }

    private fun computeHash(senderOrTitle: String, body: String): String {
        val normSender = ContactChecker.normalizeIndianNumber(senderOrTitle)
            .ifEmpty { senderOrTitle.trim().lowercase() }
        val payload = "$normSender\n${body.trim()}"
        val mac = Mac.getInstance(HMAC_ALGO).apply {
            init(SecretKeySpec(processSalt, HMAC_ALGO))
        }
        val bytes = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
