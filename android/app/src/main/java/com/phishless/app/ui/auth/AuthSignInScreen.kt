package com.phishless.app.ui.auth

import android.content.res.Configuration
import android.view.autofill.AutofillManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.phishless.app.R
import com.phishless.app.data.AuthErrorKind
import com.phishless.app.data.AuthRepository
import com.phishless.app.data.AuthSignInResult
import com.phishless.app.data.UserSession
import com.phishless.app.ui.components.BannerTone
import com.phishless.app.ui.components.PhishlessAutofillKind
import com.phishless.app.ui.components.PhishlessBrandMark
import com.phishless.app.ui.components.PhishlessMessageBanner
import com.phishless.app.ui.components.PhishlessPasswordField
import com.phishless.app.ui.components.PhishlessPrimaryButton
import com.phishless.app.ui.components.PhishlessSecondaryButton
import com.phishless.app.ui.components.PhishlessTextButton
import com.phishless.app.ui.components.PhishlessTextField
import com.phishless.app.ui.components.PhishlessTopBar
import com.phishless.app.ui.theme.PhishlessTheme
import kotlinx.coroutines.launch

@Composable
fun AuthSignInScreen(
    authRepository: AuthRepository,
    onSignedIn: (UserSession) -> Unit,
    onNavigateCreateAccount: () -> Unit,
    onNavigateForgotPassword: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)? = null,
    currentLangTag: String = "en",
    onToggleLanguage: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var email by rememberSaveable { mutableStateOf("") }
    // Password intentionally kept out of SavedInstanceState Bundle
    var password by remember { mutableStateOf("") }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
    var bannerErrorKind by rememberSaveable { mutableStateOf<AuthErrorKind?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val errEmailInvalid = stringResource(R.string.err_email_invalid)
    val errPasswordEmpty = stringResource(R.string.err_password_empty)

    fun submit() {
        var hasError = false
        if (!isValidEmailFormat(email)) {
            emailError = errEmailInvalid
            hasError = true
        } else {
            emailError = null
        }
        if (password.isBlank()) {
            passwordError = errPasswordEmpty
            hasError = true
        } else {
            passwordError = null
        }
        if (hasError || isLoading) return

        bannerErrorKind = null
        isLoading = true
        scope.launch {
            val outcome = authRepository.signIn(email, password)
            isLoading = false
            when (outcome) {
                is AuthSignInResult.Success -> {
                    runCatching { context.getSystemService(AutofillManager::class.java)?.commit() }
                    onSignedIn(outcome.session)
                }
                is AuthSignInResult.Failure -> bannerErrorKind = outcome.kind
            }
        }
    }

    AuthSignInContent(
        email = email,
        password = password,
        emailError = emailError,
        passwordError = passwordError,
        bannerError = bannerErrorKind?.let { authErrorMessage(it) },
        isLoading = isLoading,
        backendUrl = authRepository.getBackendUrl(),
        onEmailChange = {
            email = it
            if (emailError != null) emailError = null
            if (bannerErrorKind != null) bannerErrorKind = null
        },
        onPasswordChange = {
            password = it
            if (passwordError != null) passwordError = null
            if (bannerErrorKind != null) bannerErrorKind = null
        },
        onSubmit = ::submit,
        onNavigateCreateAccount = onNavigateCreateAccount,
        onNavigateForgotPassword = onNavigateForgotPassword,
        onOpenSettings = onOpenSettings,
        onBack = onBack,
        currentLangTag = currentLangTag,
        onToggleLanguage = onToggleLanguage,
    )
}

@Composable
internal fun AuthSignInContent(
    email: String,
    password: String,
    emailError: String?,
    passwordError: String?,
    bannerError: String?,
    isLoading: Boolean,
    backendUrl: String,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onNavigateCreateAccount: () -> Unit,
    onNavigateForgotPassword: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)?,
    currentLangTag: String = "en",
    onToggleLanguage: (() -> Unit)? = null,
) {
    val passwordFocusRequester = remember { FocusRequester() }

    AuthScreenContainer(
        topBar = if (onBack != null || onToggleLanguage != null) {
            {
                PhishlessTopBar(
                    title = "",
                    onBack = onBack,
                    actions = if (onToggleLanguage != null) {
                        {
                            PhishlessTextButton(
                                text = if (currentLangTag == "hi") "English" else "हिन्दी",
                                onClick = onToggleLanguage,
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        } else {
            null
        },
    ) {
        PhishlessBrandMark(
            logoSize = 60.dp,
            showWordmark = false,
            centered = false,
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.md))

        Text(
            text = stringResource(R.string.signin_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.xs))
        Text(
            text = stringResource(R.string.signin_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.xl))

        if (bannerError != null) {
            PhishlessMessageBanner(
                message = bannerError,
                tone = BannerTone.ERROR,
            )
            Spacer(modifier = Modifier.height(PhishlessTheme.spacing.lg))
        }

        PhishlessTextField(
            value = email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.field_email_label),
            helperText = stringResource(R.string.field_email_helper),
            errorText = emailError,
            enabled = !isLoading,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(
                onNext = { passwordFocusRequester.requestFocus() },
            ),
            autofillKind = PhishlessAutofillKind.EMAIL,
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.md))

        PhishlessPasswordField(
            value = password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.field_password_label),
            errorText = passwordError,
            enabled = !isLoading,
            isNewPassword = false,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.focusRequester(passwordFocusRequester),
        )

        Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth(),
        ) {
            PhishlessTextButton(
                text = stringResource(R.string.signin_forgot_password),
                onClick = onNavigateForgotPassword,
                enabled = !isLoading,
            )
        }

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.sm))

        PhishlessPrimaryButton(
            text = stringResource(R.string.signin_button),
            onClick = onSubmit,
            isLoading = isLoading,
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.md))

        PhishlessSecondaryButton(
            text = stringResource(R.string.signin_no_account),
            onClick = onNavigateCreateAccount,
            enabled = !isLoading,
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.sm))

        PhishlessTextButton(
            text = "${stringResource(R.string.server_settings_button)} ($backendUrl)",
            onClick = onOpenSettings,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview(name = "Sign In Default", showBackground = true)
@Composable
private fun PreviewSignInDefault() {
    PhishlessTheme(darkTheme = false) {
        AuthSignInContent(
            email = "asha@example.com",
            password = "",
            emailError = null,
            passwordError = null,
            bannerError = null,
            isLoading = false,
            backendUrl = "https://phishless.onrender.com",
            onEmailChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onNavigateCreateAccount = {},
            onNavigateForgotPassword = {},
            onOpenSettings = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "Sign In Error + Loading (Dark)",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewSignInErrorDark() {
    PhishlessTheme(darkTheme = true) {
        AuthSignInContent(
            email = "bad-email",
            password = "secret",
            emailError = "Please enter a valid email address.",
            passwordError = null,
            bannerError = "Email or password did not match. Please check and try again.",
            isLoading = true,
            backendUrl = "https://phishless.onrender.com",
            onEmailChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onNavigateCreateAccount = {},
            onNavigateForgotPassword = {},
            onOpenSettings = {},
            onBack = {},
        )
    }
}

@Preview(name = "Sign In Hindi + Large Font", showBackground = true, locale = "hi", fontScale = 1.5f)
@Composable
private fun PreviewSignInHindiLarge() {
    PhishlessTheme(darkTheme = false) {
        AuthSignInContent(
            email = "",
            password = "",
            emailError = null,
            passwordError = null,
            bannerError = null,
            isLoading = false,
            backendUrl = "https://phishless.onrender.com",
            onEmailChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onNavigateCreateAccount = {},
            onNavigateForgotPassword = {},
            onOpenSettings = {},
            onBack = {},
        )
    }
}

@Preview(name = "Sign In Unfolded", showBackground = true, widthDp = 840, heightDp = 680)
@Composable
private fun PreviewSignInUnfolded() {
    PhishlessTheme(darkTheme = false) {
        AuthSignInContent(
            email = "asha@example.com",
            password = "",
            emailError = null,
            passwordError = null,
            bannerError = null,
            isLoading = false,
            backendUrl = "https://phishless.onrender.com",
            onEmailChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onNavigateCreateAccount = {},
            onNavigateForgotPassword = {},
            onOpenSettings = {},
            onBack = {},
        )
    }
}
