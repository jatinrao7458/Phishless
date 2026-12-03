package com.phishless.app.notifications

import android.content.Context
import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import com.phishless.app.data.ApiClient
import com.phishless.app.data.SessionStore
import com.phishless.app.data.UserSession
import java.util.concurrent.Executors

/**
 * Syncs the supervisor's FCM token to the backend on sign-in / startup,
 * and removes it on sign-out.
 */
object PushTokenSync {

    private const val TAG = "PhishlessPush"
    private val executor = Executors.newSingleThreadExecutor()

    fun syncIfSupervisor(context: Context, session: UserSession) {
        if (session.role != "supervisor") return
        val appContext = context.applicationContext

        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                Log.w(TAG, "Could not fetch FCM token (${task.exception?.javaClass?.simpleName})")
                return@addOnCompleteListener
            }
            val token = task.result?.trim().orEmpty()
            if (token.isEmpty()) return@addOnCompleteListener

            executor.execute {
                val store = SessionStore(appContext)
                store.saveFcmToken(token)
                val res = ApiClient(store).registerDeviceToken(
                    accessToken = session.accessToken,
                    backendUrl = store.getActiveBackendUrl(),
                    fcmToken = token,
                )
                if (res.isSuccess) {
                    Log.i(TAG, "Registered supervisor device token with backend.")
                } else {
                    Log.w(TAG, "Failed to register device token (${res.exceptionOrNull()?.message})")
                }
            }
        }
    }

    fun unregisterCurrentToken(context: Context, session: UserSession) {
        val appContext = context.applicationContext
        val store = SessionStore(appContext)
        val token = store.getFcmToken() ?: return
        val backendUrl = store.getActiveBackendUrl()

        executor.execute {
            ApiClient(store).unregisterDeviceToken(
                accessToken = session.accessToken,
                backendUrl = backendUrl,
                fcmToken = token,
            )
        }
    }
}
