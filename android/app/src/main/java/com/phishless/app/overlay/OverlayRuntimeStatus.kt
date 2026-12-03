package com.phishless.app.overlay

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Tracks live overlay service state, unexpected OS/battery kills, DND status,
 * and Android background/battery restrictions for diagnostics in Settings.
 */
object OverlayRuntimeStatus {

    private const val PREFS_NAME = "phishless_overlay_prefs"
    private const val KEY_WAS_ACTIVE = "overlay_was_active"

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning

    fun markStarted(context: Context) {
        _isServiceRunning.value = true
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_WAS_ACTIVE, true)
            .apply()
    }

    fun markStoppedCleanly(context: Context) {
        _isServiceRunning.value = false
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_WAS_ACTIVE, false)
            .apply()
    }

    /**
     * Returns true if the overlay service was actively displaying an alert and its process
     * died unexpectedly (for example killed by an OEM battery manager) before a clean dismiss.
     */
    fun wasInterruptedBySystemKill(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_WAS_ACTIVE, false) && !_isServiceRunning.value
    }

    fun clearKillFlag(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_WAS_ACTIVE, false)
            .apply()
    }

    fun isBackgroundRestricted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        return am.isBackgroundRestricted
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun getDndInterruptionFilter(context: Context): Int {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return NotificationManager.INTERRUPTION_FILTER_ALL
        return nm.currentInterruptionFilter
    }
}
