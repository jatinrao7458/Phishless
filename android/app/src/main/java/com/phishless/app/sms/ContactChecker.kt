package com.phishless.app.sms

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

/**
 * Checks whether an incoming SMS sender matches any saved phone contact.
 * Handles Indian formats: +91, 91, leading 0, spaces, dashes, and parentheses.
 * Never sends or logs contact names or phone numbers.
 */
object ContactChecker {

    fun isSavedContact(context: Context, rawSender: String?): Boolean {
        val sender = rawSender?.trim().orEmpty()
        if (sender.isEmpty()) return false

        // Alphanumeric sender headers (e.g. AD-HDFCBK) are treated as unknown senders
        val digitsOnly = sender.filter { it.isDigit() }
        if (digitsOnly.length < 7) return false

        // 1. Fast indexed lookup via Android PhoneLookup
        if (lookupViaPhoneLookup(context, sender)) return true

        val normalizedSender = normalizeIndianNumber(sender)
        if (normalizedSender.isEmpty()) return false

        if (normalizedSender != sender && lookupViaPhoneLookup(context, normalizedSender)) {
            return true
        }

        // 2. Normalized 10-digit suffix comparison fallback across saved phone numbers
        return lookupByNormalizedDigits(context, normalizedSender)
    }

    internal fun normalizeIndianNumber(raw: String): String {
        var digits = raw.filter { it.isDigit() }
        if (digits.length == 12 && digits.startsWith("91")) {
            digits = digits.substring(2)
        } else if (digits.length == 11 && digits.startsWith("0")) {
            digits = digits.substring(1)
        } else if (digits.length > 10) {
            digits = digits.takeLast(10)
        }
        return digits
    }

    private fun lookupViaPhoneLookup(context: Context, phone: String): Boolean {
        return runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phone),
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null,
                null,
                null,
            )?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        }.getOrDefault(false)
    }

    private fun lookupByNormalizedDigits(context: Context, targetNormalized: String): Boolean {
        if (targetNormalized.length < 7) return false
        return runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                null,
                null,
                null,
            )?.use { cursor ->
                val colIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (colIdx < 0) return@use false
                while (cursor.moveToNext()) {
                    val saved = cursor.getString(colIdx) ?: continue
                    val normSaved = normalizeIndianNumber(saved)
                    if (normSaved.isNotEmpty() && normSaved == targetNormalized) {
                        return@use true
                    }
                }
                false
            } ?: false
        }.getOrDefault(false)
    }
}
