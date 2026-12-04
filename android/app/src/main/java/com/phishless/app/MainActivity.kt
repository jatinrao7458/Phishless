package com.phishless.app

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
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
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.phishless.app.data.ApiClient
import com.phishless.app.data.SessionStore
import com.phishless.app.data.SupabaseAuthRepository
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
import com.phishless.app.ui.SupervisorEventDetailScreen
import com.phishless.app.ui.WarningResultScreen
import com.phishless.app.ui.auth.AuthLandingScreen
import com.phishless.app.ui.auth.AuthSignInScreen
import com.phishless.app.ui.auth.CreateAccountScreen
import com.phishless.app.ui.auth.ForgotPasswordScreen
import com.phishless.app.ui.auth.WelcomeScreen
import com.phishless.app.ui.components.DesignSystemPreviewScreen
import com.phishless.app.ui.theme.AppLocaleHelper
import com.phishless.app.ui.theme.PhishlessTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val pendingWarning = MutableStateFlow<WarningResultPayload?>(null)
    private val pendingSupervisorPush = MutableStateFlow<SupervisorPushPayload?>(null)
    private val pendingDesignPreview = MutableStateFlow(false)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleHelper.wrapBaseContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
        )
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
            val authRepository = remember {
                SupabaseAuthRepository(
                    sessionStore = sessionStore,
                    apiClient = apiClient,
                    onSessionChanged = { updated ->
                        runOnUiThread { currentSession = updated }
                    },
                )
            }

            PhishlessTheme(darkTheme = false) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding(),
                ) {
                    val navController = rememberNavController()
                    val warningPayload by pendingWarning.collectAsState()
                    val pushPayload by pendingSupervisorPush.collectAsState()
                    val openPreview by pendingDesignPreview.collectAsState()
                    val startDestination = remember {
                        when {
                            currentSession != null -> "home"
                            !authRepository.hasCompletedOnboarding() -> "welcome"
                            else -> "signin"
                        }
                    }

                    LaunchedEffect(openPreview) {
                        if (openPreview) {
                            pendingDesignPreview.value = false
                            navController.navigate("design_preview") {
                                launchSingleTop = true
                            }
                        }
                    }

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
                        if (pushPayload != null && currentSession != null) {
                            navController.navigate("supervisor_event_detail") {
                                launchSingleTop = true
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                    ) {
                        composable("welcome") {
                            val currentLang = AppLocaleHelper.currentLanguageTag(this@MainActivity)
                            WelcomeScreen(
                                onCreateAccount = {
                                    authRepository.markOnboardingCompleted()
                                    navController.navigate("signup")
                                },
                                onSignIn = {
                                    authRepository.markOnboardingCompleted()
                                    navController.navigate("signin")
                                },
                                onSkipIntro = {
                                    authRepository.markOnboardingCompleted()
                                    navController.navigate("signin") {
                                        popUpTo("welcome") { inclusive = true }
                                    }
                                },
                                currentLangTag = currentLang,
                                onToggleLanguage = {
                                    val nextTag = if (currentLang == "hi") "en" else "hi"
                                    AppLocaleHelper.setAppLanguage(this@MainActivity, nextTag)
                                },
                            )
                        }

                        composable("signin") {
                            val currentLang = AppLocaleHelper.currentLanguageTag(this@MainActivity)
                            AuthSignInScreen(
                                authRepository = authRepository,
                                onSignedIn = { saved ->
                                    PushTokenSync.syncIfSupervisor(applicationContext, saved)
                                    navigateClearingBackStack(navController, "landing")
                                },
                                onNavigateCreateAccount = { navController.navigate("signup") },
                                onNavigateForgotPassword = { navController.navigate("forgot_password") },
                                onOpenSettings = { navController.navigate("settings") },
                                onBack = if (navController.previousBackStackEntry != null) {
                                    { navController.popBackStack() }
                                } else {
                                    null
                                },
                                currentLangTag = currentLang,
                                onToggleLanguage = {
                                    val nextTag = if (currentLang == "hi") "en" else "hi"
                                    AppLocaleHelper.setAppLanguage(this@MainActivity, nextTag)
                                },
                            )
                        }

                        composable("signup") {
                            CreateAccountScreen(
                                authRepository = authRepository,
                                onSignedIn = { saved ->
                                    PushTokenSync.syncIfSupervisor(applicationContext, saved)
                                    navigateClearingBackStack(navController, "landing")
                                },
                                onNavigateSignIn = {
                                    navController.navigate("signin") {
                                        popUpTo("signup") { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable("forgot_password") {
                            ForgotPasswordScreen(
                                onBackToSignIn = { navController.popBackStack() },
                            )
                        }

                        composable("landing") {
                            val active = currentSession
                            LaunchedEffect(active) {
                                if (active == null) {
                                    navigateToSignInIfNeeded(navController)
                                }
                            }
                            if (active != null) {
                                AuthLandingScreen(
                                    session = active,
                                    onContinueHome = {
                                        navController.navigate("home") {
                                            popUpTo("landing") { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onSignOut = {
                                        authRepository.signOut(applicationContext, active)
                                        navigateClearingBackStack(navController, "signin")
                                    },
                                )
                            }
                        }

                        composable("design_preview") {
                            DesignSystemPreviewScreen(
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable("home") {
                            val active = currentSession
                            LaunchedEffect(active) {
                                if (active == null) {
                                    navigateToSignInIfNeeded(navController)
                                }
                            }
                            if (active != null) {
                                HomeScreen(
                                    session = active,
                                    backendUrl = sessionStore.getActiveBackendUrl(),
                                    onOpenEvents = { navController.navigate("events") },
                                    onOpenPairing = { navController.navigate("pairing") },
                                    onOpenSettings = { navController.navigate("settings") },
                                    onSignOut = {
                                        authRepository.signOut(applicationContext, active)
                                        navigateClearingBackStack(navController, "signin")
                                    },
                                )
                            }
                        }

                        composable("events") {
                            val active = currentSession
                            LaunchedEffect(active) {
                                if (active == null) {
                                    navigateToSignInIfNeeded(navController)
                                }
                            }
                            if (active != null) {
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
                            LaunchedEffect(active) {
                                if (active == null) {
                                    navigateToSignInIfNeeded(navController)
                                }
                            }
                            if (active != null) {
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
                            LaunchedEffect(payload) {
                                if (payload == null) {
                                    navController.popBackStack()
                                }
                            }
                            if (payload != null) {
                                WarningResultScreen(
                                    payload = payload,
                                    onDone = {
                                        pendingWarning.value = null
                                        val dest = if (currentSession != null) "home" else "signin"
                                        navigateClearingBackStack(navController, dest)
                                    },
                                )
                            }
                        }

                        composable("supervisor_event_detail") {
                            val active = currentSession
                            val payload = pushPayload
                            LaunchedEffect(active, payload) {
                                if (active == null || payload == null) {
                                    navController.popBackStack()
                                }
                            }
                            if (active != null && payload != null) {
                                SupervisorEventDetailScreen(
                                    pushPayload = payload,
                                    session = active,
                                    backendUrl = sessionStore.getActiveBackendUrl(),
                                    apiClient = apiClient,
                                    onDone = {
                                        pendingSupervisorPush.value = null
                                        navController.navigate("home") {
                                            popUpTo("home") { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                )
                            }
                        }

                        composable("settings") {
                            SettingsScreen(
                                session = currentSession,
                                sessionStore = sessionStore,
                                apiClient = apiClient,
                                onOpenPermissions = { navController.navigate("permissions") },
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
        if (intent?.getBooleanExtra("open_design_preview", false) == true) {
            pendingDesignPreview.value = true
            return
        }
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

    private fun navigateClearingBackStack(navController: NavHostController, route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.id) { inclusive = false }
            launchSingleTop = true
        }
    }

    private fun navigateToSignInIfNeeded(navController: NavHostController) {
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        if (currentRoute != "signin") {
            navigateClearingBackStack(navController, "signin")
        }
    }
}
