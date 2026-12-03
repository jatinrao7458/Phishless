package com.phishless.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.phishless.app.data.ApiClient
import com.phishless.app.data.SessionStore
import com.phishless.app.notifications.MemberWarningNotifier
import com.phishless.app.notifications.PhishlessFirebaseMessagingService
import com.phishless.app.notifications.PushTokenSync
import com.phishless.app.notifications.SupervisorPushPayload
import com.phishless.app.notifications.WarningResultPayload
import com.phishless.app.ui.EventsListScreen
import com.phishless.app.ui.HomeScreen
import com.phishless.app.ui.PairingScreen
import com.phishless.app.ui.PermissionsScreen
import com.phishless.app.ui.SettingsScreen
import com.phishless.app.ui.SignInScreen
import com.phishless.app.ui.SupervisorEventDetailScreen
import com.phishless.app.ui.WarningResultScreen
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val pendingWarning = MutableStateFlow<WarningResultPayload?>(null)
    private val pendingSupervisorPush = MutableStateFlow<SupervisorPushPayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        val sessionStore = SessionStore(applicationContext)

        setContent {
            var currentSession by remember { mutableStateOf(sessionStore.getSession()) }
            val apiClient = remember {
                ApiClient(
                    sessionStore = sessionStore,
                    onSessionRefreshed = { updated ->
                        runOnUiThread { currentSession = updated }
                    },
                )
            }

            MaterialTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding(),
                ) {
                    val navController = rememberNavController()
                    val warningPayload by pendingWarning.collectAsState()
                    val pushPayload by pendingSupervisorPush.collectAsState()
                    val startDestination = if (currentSession != null) "home" else "signin"

                    LaunchedEffect(currentSession?.userId) {
                        val active = currentSession
                        if (active != null) {
                            PushTokenSync.syncIfSupervisor(applicationContext, active)
                        }
                    }

                    LaunchedEffect(warningPayload) {
                        if (warningPayload != null) {
                            navController.navigate("warning_result") {
                                launchSingleTop = true
                            }
                        }
                    }

                    LaunchedEffect(pushPayload, currentSession?.userId) {
                        if (pushPayload != null && currentSession?.role == "supervisor") {
                            navController.navigate("supervisor_event_detail") {
                                launchSingleTop = true
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                    ) {
                        composable("signin") {
                            SignInScreen(
                                sessionStore = sessionStore,
                                apiClient = apiClient,
                                onSignedIn = { saved ->
                                    currentSession = saved
                                    PushTokenSync.syncIfSupervisor(applicationContext, saved)
                                    navController.navigate("home") {
                                        popUpTo("signin") { inclusive = true }
                                    }
                                },
                                onOpenSettings = { navController.navigate("settings") },
                            )
                        }

                        composable("home") {
                            val active = currentSession
                            if (active == null) {
                                navController.navigate("signin") {
                                    popUpTo("home") { inclusive = true }
                                }
                            } else {
                                HomeScreen(
                                    session = active,
                                    backendUrl = sessionStore.getActiveBackendUrl(),
                                    onOpenEvents = { navController.navigate("events") },
                                    onOpenPairing = { navController.navigate("pairing") },
                                    onOpenPermissions = { navController.navigate("permissions") },
                                    onOpenSettings = { navController.navigate("settings") },
                                    onSignOut = {
                                        PushTokenSync.unregisterCurrentToken(applicationContext, active)
                                        sessionStore.clearSession()
                                        currentSession = null
                                        navController.navigate("signin") {
                                            popUpTo("home") { inclusive = true }
                                        }
                                    },
                                )
                            }
                        }

                        composable("events") {
                            val active = currentSession
                            if (active == null) {
                                navController.navigate("signin") {
                                    popUpTo("events") { inclusive = true }
                                }
                            } else {
                                EventsListScreen(
                                    session = active,
                                    backendUrl = sessionStore.getActiveBackendUrl(),
                                    apiClient = apiClient,
                                    onBack = { navController.popBackStack() },
                                )
                            }
                        }

                        composable("pairing") {
                            val active = currentSession
                            if (active == null) {
                                navController.navigate("signin") {
                                    popUpTo("pairing") { inclusive = true }
                                }
                            } else {
                                PairingScreen(
                                    session = active,
                                    backendUrl = sessionStore.getActiveBackendUrl(),
                                    apiClient = apiClient,
                                    onBack = { navController.popBackStack() },
                                )
                            }
                        }

                        composable("permissions") {
                            PermissionsScreen(
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable("warning_result") {
                            val payload = warningPayload
                            if (payload == null) {
                                navController.popBackStack()
                            } else {
                                WarningResultScreen(
                                    payload = payload,
                                    onDone = {
                                        pendingWarning.value = null
                                        val dest = if (currentSession != null) "home" else "signin"
                                        navController.navigate(dest) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    },
                                )
                            }
                        }

                        composable("supervisor_event_detail") {
                            val active = currentSession
                            val payload = pushPayload
                            if (active == null || payload == null) {
                                navController.popBackStack()
                            } else {
                                SupervisorEventDetailScreen(
                                    pushPayload = payload,
                                    session = active,
                                    backendUrl = sessionStore.getActiveBackendUrl(),
                                    apiClient = apiClient,
                                    onDone = {
                                        pendingSupervisorPush.value = null
                                        navController.navigate("home") {
                                            popUpTo("home") { inclusive = true }
                                        }
                                    },
                                )
                            }
                        }

                        composable("settings") {
                            SettingsScreen(
                                sessionStore = sessionStore,
                                apiClient = apiClient,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val warning = MemberWarningNotifier.extractPayload(intent)
        if (warning != null) {
            pendingWarning.value = warning
            return
        }
        val push = PhishlessFirebaseMessagingService.extractPushPayload(intent)
        if (push != null) {
            pendingSupervisorPush.value = push
        }
    }
}
