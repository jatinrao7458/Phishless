package com.phishless.app.sms

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

/**
 * Checks whether an incoming SMS sender or notification title matches a saved contact.
 * Handles Indian formats (+91, 91, leading 0, spaces, dashes) AND display names.
 * Never sends or logs contact names or phone numbers.
 */
object ContactChecker {

    fun isSavedContactTitleOrNumber(context: Context, rawSenderOrTitle: String?): Boolean {
        val value = rawSenderOrTitle?.trim().orEmpty()
        if (value.isEmpty()) return false

        // If the label looks like a phone number, use phone-number matching first
        if (looksLikePhoneNumber(value)) {
            return isSavedContact(context, value)
        }

        // Otherwise, notifications often show the saved contact's display name (e.g. "Mom")
        return isSavedContactName(context, value)
    }

    fun isSavedContact(context: Context, rawSender: String?): Boolean {
        val sender = rawSender?.trim().orEmpty()
        if (sender.isEmpty()) return false

        // Alphanumeric sender headers (e.g. AD-HDFCBK) are treated as unknown senders
        val digitsOnly = sender.filter { it.isDigit() }
        if (digitsOnly.length < 7) return false

        if (lookupViaPhoneLookup(context, sender)) return true

        val normalizedSender = normalizeIndianNumber(sender)
        if (normalizedSender.isEmpty()) return false

        if (normalizedSender != sender && lookupViaPhoneLookup(context, normalizedSender)) {
            return true
        }

        return lookupByNormalizedDigits(context, normalizedSender)
    }

    internal fun looksLikePhoneNumber(raw: String): Boolean {
        val hasLetters = raw.any { it.isLetter() }
        if (hasLetters) return false
        return raw.count { it.isDigit() } >= 7
    }

    internal fun normalizeIndianNumber(raw: String): String {
        if (raw.any { it.isLetter() }) return ""
        var digits = raw.filter { it.isDigit() }
        if (digits.length < 7) return ""
        if (digits.length == 12 && digits.startsWith("91")) {
            digits = digits.substring(2)
        } else if (digits.length == 11 && digits.startsWith("0")) {
            digits = digits.substring(1)
        } else if (digits.length > 10) {
            digits = digits.takeLast(10)
        }
        return digits
    }

    private fun isSavedContactName(context: Context, displayName: String): Boolean {
        return runCatching {
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
                "LOWER(${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY}) = LOWER(?)",
                arrayOf(displayName),
                null,
            )?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        }.getOrDefault(false)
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
