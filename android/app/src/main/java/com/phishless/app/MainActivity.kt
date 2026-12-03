package com.phishless.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.phishless.app.data.ApiClient
import com.phishless.app.data.SessionStore
import com.phishless.app.ui.HomeScreen
import com.phishless.app.ui.PairingScreen
import com.phishless.app.ui.PermissionsScreen
import com.phishless.app.ui.SettingsScreen
import com.phishless.app.ui.SignInScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sessionStore = SessionStore(applicationContext)
        val apiClient = ApiClient()

        setContent {
            MaterialTheme {
                Surface {
                    val navController = rememberNavController()
                    var currentSession by remember { mutableStateOf(sessionStore.getSession()) }
                    val startDestination = if (currentSession != null) "home" else "signin"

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
                                    onOpenPairing = { navController.navigate("pairing") },
                                    onOpenPermissions = { navController.navigate("permissions") },
                                    onOpenSettings = { navController.navigate("settings") },
                                    onSignOut = {
                                        sessionStore.clearSession()
                                        currentSession = null
                                        navController.navigate("signin") {
                                            popUpTo("home") { inclusive = true }
                                        }
                                    },
                                )
                            }
                        }

                        composable("permissions") {
                            PermissionsScreen(
                                onBack = { navController.popBackStack() },
                            )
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
}
