package com.phishless.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.phishless.app.BuildConfig
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class UserSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val name: String,
    val role: String,
    val preferredLanguage: String,
)

enum class BackendMode(val label: String) {
    WIFI("Cloud / Custom Server URL"),
    ADB_REVERSE("USB adb reverse (localhost)"),
}

/**
 * Encrypts sensitive session tokens with an Android Keystore AES-GCM key
 * and stores app backend settings in SharedPreferences.
 */
class SessionStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        // One-time migration so existing test phones automatically switch from old local dev URLs
        // to the live Render backend on update, while still allowing local overrides in Settings.
        if (!prefs.getBoolean(KEY_MIGRATED_CLOUD_V1, false) &&
            BuildConfig.DEFAULT_WIFI_URL.startsWith("https://")
        ) {
            prefs.edit()
                .putString(KEY_BACKEND_MODE, BackendMode.WIFI.name)
                .putString(KEY_WIFI_URL, BuildConfig.DEFAULT_WIFI_URL.trimEnd('/'))
                .putBoolean(KEY_MIGRATED_CLOUD_V1, true)
                .apply()
        }
    }

    fun saveSession(session: UserSession) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, encrypt(session.accessToken))
            .putString(KEY_REFRESH_TOKEN, encrypt(session.refreshToken))
            .putString(KEY_USER_ID, session.userId)
            .putString(KEY_EMAIL, session.email)
            .putString(KEY_NAME, session.name)
            .putString(KEY_ROLE, session.role)
            .putString(KEY_LANG, session.preferredLanguage)
            .apply()
    }

    fun getSession(): UserSession? {
        val encAccess = prefs.getString(KEY_ACCESS_TOKEN, null) ?: return null
        val encRefresh = prefs.getString(KEY_REFRESH_TOKEN, null) ?: return null
        val access = decrypt(encAccess) ?: return null
        val refresh = decrypt(encRefresh) ?: return null
        val userId = prefs.getString(KEY_USER_ID, null) ?: return null
        val role = prefs.getString(KEY_ROLE, null) ?: return null

        return UserSession(
            accessToken = access,
            refreshToken = refresh,
            userId = userId,
            email = prefs.getString(KEY_EMAIL, "") ?: "",
            name = prefs.getString(KEY_NAME, "") ?: "",
            role = role,
            preferredLanguage = prefs.getString(KEY_LANG, "English") ?: "English",
        )
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_EMAIL)
            .remove(KEY_NAME)
            .remove(KEY_ROLE)
            .remove(KEY_LANG)
            .apply()
    }

    fun getBackendMode(): BackendMode {
        val raw = prefs.getString(KEY_BACKEND_MODE, BackendMode.WIFI.name)
        return runCatching { BackendMode.valueOf(raw ?: BackendMode.WIFI.name) }
            .getOrDefault(BackendMode.WIFI)
    }

    fun getWifiUrl(): String =
        prefs.getString(KEY_WIFI_URL, BuildConfig.DEFAULT_WIFI_URL)
            ?.trim()
            ?.ifBlank { BuildConfig.DEFAULT_WIFI_URL }
            ?: BuildConfig.DEFAULT_WIFI_URL

    fun getActiveBackendUrl(): String = when (getBackendMode()) {
        BackendMode.WIFI -> getWifiUrl().trimEnd('/')
        BackendMode.ADB_REVERSE -> BuildConfig.ADB_REVERSE_URL.trimEnd('/')
    }

    fun saveBackendSettings(mode: BackendMode, wifiUrl: String) {
        val cleaned = wifiUrl.trim().trimEnd('/').ifBlank { BuildConfig.DEFAULT_WIFI_URL }
        prefs.edit()
            .putString(KEY_BACKEND_MODE, mode.name)
            .putString(KEY_WIFI_URL, cleaned)
            .apply()
    }

    fun saveFcmToken(token: String) {
        prefs.edit().putString(KEY_FCM_TOKEN, encrypt(token)).apply()
    }

    fun getFcmToken(): String? {
        val enc = prefs.getString(KEY_FCM_TOKEN, null) ?: return null
        return decrypt(enc)
    }

    fun hasCompletedOnboarding(): Boolean =
        prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    fun markOnboardingCompleted() {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + cipherText.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(cipherText, 0, combined, 1 + iv.size, cipherText.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String? = runCatching {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        val ivLen = combined[0].toInt() and 0xFF
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val cipherText = combined.copyOfRange(1 + ivLen, combined.size)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(cipherText), Charsets.UTF_8)
    }.getOrNull()

    companion object {
        private const val PREFS_NAME = "phishless_secure_prefs"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "phishless_session_aes_key"
        private const val AES_GCM = "AES/GCM/NoPadding"

        private const val KEY_ACCESS_TOKEN = "enc_access_token"
        private const val KEY_REFRESH_TOKEN = "enc_refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_EMAIL = "email"
        private const val KEY_NAME = "name"
        private const val KEY_ROLE = "role"
        private const val KEY_LANG = "preferred_language"
        private const val KEY_BACKEND_MODE = "backend_mode"
        private const val KEY_WIFI_URL = "wifi_url"
        private const val KEY_FCM_TOKEN = "enc_fcm_token"
        private const val KEY_MIGRATED_CLOUD_V1 = "migrated_cloud_render_v1"
        private const val KEY_ONBOARDING_DONE = "onboarding_completed_v1"
    }
}
