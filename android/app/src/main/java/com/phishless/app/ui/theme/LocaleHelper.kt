package com.phishless.app.ui.theme

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Manages English ("en") and Hindi ("hi") app UI language switching.
 * - Android 13+ (API 33+): uses system LocaleManager (syncs with Android App Languages Settings).
 * - Android 8–12 (API 26–32): persists tag and wraps base Context configuration.
 */
object AppLocaleHelper {

    private const val PREFS_NAME = "phishless_locale_prefs"
    private const val KEY_LANG_TAG = "ui_lang_tag"

    fun currentLanguageTag(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            val tag = locales?.get(0)?.language
            if (tag == "hi" || tag == "en") return tag
        }
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANG_TAG, null)
        if (saved == "hi" || saved == "en") return saved
        return if (Locale.getDefault().language == "hi") "hi" else "en"
    }

    fun setAppLanguage(activity: Activity, languageTag: String) {
        val cleanTag = if (languageTag == "hi") "hi" else "en"
        activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG_TAG, cleanTag)
            .apply()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.getSystemService(LocaleManager::class.java)?.applicationLocales =
                LocaleList.forLanguageTags(cleanTag)
        } else {
            activity.recreate()
        }
    }

    fun wrapBaseContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return base
        }
        val saved = base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANG_TAG, null) ?: return base
        val locale = Locale.forLanguageTag(saved)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
