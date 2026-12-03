package com.phishless.app.overlay

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings

/**
 * Checks and opens the system "Display over other apps" (SYSTEM_ALERT_WINDOW) setting.
 * Watches AppOps changes so grants and revocations reflect immediately, including while in foreground.
 */
object OverlayPermissionHelper {

    fun isOverlayGranted(context: Context): Boolean =
        Settings.canDrawOverlays(context)

    fun openOverlaySettings(context: Context) {
        val packageIntent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val started = runCatching { context.startActivity(packageIntent) }.isSuccess
        if (!started) {
            val fallback = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    /**
     * Registers an AppOps watcher for SYSTEM_ALERT_WINDOW and returns an unregister lambda.
     */
    fun watchOverlayChanges(context: Context, onChanged: () -> Unit): () -> Unit {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return {}
        val mainHandler = Handler(Looper.getMainLooper())
        val listener = AppOpsManager.OnOpChangedListener { op, pkg ->
            if (op == AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW &&
                (pkg == null || pkg == context.packageName)
            ) {
                mainHandler.post(onChanged)
            }
        }
        val registered = runCatching {
            appOps.startWatchingMode(
                AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,
                context.packageName,
                listener,
            )
        }.isSuccess
        return if (registered) {
            { runCatching { appOps.stopWatchingMode(listener) } }
        } else {
            {}
        }
    }
}
