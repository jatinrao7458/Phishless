package com.phishless.app.data

import android.content.Context
import com.phishless.app.notifications.PushTokenSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

enum class AuthErrorKind {
    WRONG_CREDENTIALS,
    EMAIL_CONFIRM_STILL_ON,
    EMAIL_AUTH_DISABLED,
    NO_INTERNET,
    SERVER_PROBLEM,
    SIGNUP_FAILED,
}

sealed class AuthSignInResult {
    data class Success(val session: UserSession) : AuthSignInResult()
    data class Failure(val kind: AuthErrorKind) : AuthSignInResult()
}

sealed class AuthSignUpResult {
    data class SignedIn(val session: UserSession) : AuthSignUpResult()
    data class Failure(val kind: AuthErrorKind) : AuthSignUpResult()
}

/**
 * Clean UI boundary over authentication, session persistence, and onboarding state.
 * Keeps screens decoupled from raw Supabase / FastAPI HTTP details.
 */
interface AuthRepository {
    fun getActiveSession(): UserSession?
    fun getBackendUrl(): String
    fun hasCompletedOnboarding(): Boolean
    fun markOnboardingCompleted()
    suspend fun signIn(email: String, password: String): AuthSignInResult
    suspend fun signUp(name: String, email: String, password: String, preferredLanguage: String): AuthSignUpResult
    fun signOut(appContext: Context, session: UserSession?)
}

class SupabaseAuthRepository(
    private val sessionStore: SessionStore,
    private val apiClient: ApiClient,
    private val onSessionChanged: (UserSession?) -> Unit,
) : AuthRepository {

    override fun getActiveSession(): UserSession? = sessionStore.getSession()

    override fun getBackendUrl(): String = sessionStore.getActiveBackendUrl()

    override fun hasCompletedOnboarding(): Boolean = sessionStore.hasCompletedOnboarding()

    override fun markOnboardingCompleted() {
        sessionStore.markOnboardingCompleted()
    }

    override suspend fun signIn(email: String, password: String): AuthSignInResult {
        val result = withContext(Dispatchers.IO) {
            apiClient.signIn(
                email = email.trim(),
                password = password,
                backendUrl = sessionStore.getActiveBackendUrl(),
            )
        }
        return result.fold(
            onSuccess = { session ->
                sessionStore.saveSession(session)
                onSessionChanged(session)
                AuthSignInResult.Success(session)
            },
            onFailure = { err ->
                AuthSignInResult.Failure(mapAuthError(err, forSignup = false))
            },
        )
    }

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
        preferredLanguage: String,
    ): AuthSignUpResult {
        val result = withContext(Dispatchers.IO) {
            apiClient.signUp(
                name = name.trim(),
                email = email.trim(),
                password = password,
                preferredLanguage = preferredLanguage,
                backendUrl = sessionStore.getActiveBackendUrl(),
            )
        }
        return result.fold(
            onSuccess = { session ->
                sessionStore.saveSession(session)
                onSessionChanged(session)
                AuthSignUpResult.SignedIn(session)
            },
            onFailure = { err ->
                AuthSignUpResult.Failure(mapAuthError(err, forSignup = true))
            },
        )
    }

    override fun signOut(appContext: Context, session: UserSession?) {
        if (session != null) {
            PushTokenSync.unregisterCurrentToken(appContext, session)
        }
        sessionStore.clearSession()
        onSessionChanged(null)
    }

    private fun mapAuthError(err: Throwable, forSignup: Boolean): AuthErrorKind {
        if (err is SocketTimeoutException) return AuthErrorKind.SERVER_PROBLEM
        if (err is IOException) return AuthErrorKind.NO_INTERNET

        val msg = err.message.orEmpty().lowercase()
        return when {
            "email signups are disabled" in msg ||
                "email logins are disabled" in msg ||
                "email_provider_disabled" in msg ||
                "signup_disabled" in msg ->
                AuthErrorKind.EMAIL_AUTH_DISABLED
            "confirm email is still enabled" in msg || "email not confirmed" in msg ->
                AuthErrorKind.EMAIL_CONFIRM_STILL_ON
            "invalid login" in msg || "invalid_credentials" in msg -> AuthErrorKind.WRONG_CREDENTIALS
            "timeout" in msg ||
                "timed out" in msg ||
                "rate limit" in msg ||
                "too many requests" in msg ||
                "429" in msg ||
                "database error" in msg ||
                "502" in msg ||
                "503" in msg ||
                "504" in msg ||
                "500" in msg ->
                AuthErrorKind.SERVER_PROBLEM
            "network" in msg || "could not reach" in msg || "unable to resolve" in msg ->
                AuthErrorKind.NO_INTERNET
            forSignup -> AuthErrorKind.SIGNUP_FAILED
            else -> AuthErrorKind.SERVER_PROBLEM
        }
    }
}
