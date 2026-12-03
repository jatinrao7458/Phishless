package com.phishless.app.ui.auth

import android.content.res.Configuration
import android.view.autofill.AutofillManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.phishless.app.R
import com.phishless.app.data.AuthErrorKind
import com.phishless.app.data.AuthRepository
import com.phishless.app.data.AuthSignUpResult
import com.phishless.app.data.UserSession
import com.phishless.app.ui.components.BannerTone
import com.phishless.app.ui.components.LanguageSelector
import com.phishless.app.ui.components.PhishlessAutofillKind
import com.phishless.app.ui.components.PhishlessMessageBanner
import com.phishless.app.ui.components.PhishlessPasswordField
import com.phishless.app.ui.components.PhishlessPrimaryButton
import com.phishless.app.ui.components.PhishlessTextButton
import com.phishless.app.ui.components.PhishlessTextField
import com.phishless.app.ui.components.PhishlessTopBar
import com.phishless.app.ui.theme.PhishlessTheme
import kotlinx.coroutines.launch

@Composable
fun CreateAccountScreen(
    authRepository: AuthRepository,
    onSignedIn: (UserSession) -> Unit,
    onNavigateSignIn: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var language by rememberSaveable { mutableStateOf("English") }

    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
    var bannerErrorKind by rememberSaveable { mutableStateOf<AuthErrorKind?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val errNameRequired = stringResource(R.string.err_name_required)
    val errEmailInvalid = stringResource(R.string.err_email_invalid)
    val errPasswordShort = stringResource(R.string.err_password_short)

    fun submit() {
        var hasError = false
        if (name.isBlank()) {
            nameError = errNameRequired
            hasError = true
        } else {
            nameError = null
        }
        if (!isValidEmailFormat(email)) {
            emailError = errEmailInvalid
            hasError = true
        } else {
            emailError = null
        }
        if (password.length < 8) {
            passwordError = errPasswordShort
            hasError = true
        } else {
            passwordError = null
        }
        if (hasError || isLoading) return

        bannerErrorKind = null
        isLoading = true
        scope.launch {
            val outcome = authRepository.signUp(
                name = name,
                email = email,
                password = password,
                preferredLanguage = language,
            )
            isLoading = false
            when (outcome) {
                is AuthSignUpResult.SignedIn -> {
                    runCatching { context.getSystemService(AutofillManager::class.java)?.commit() }
                    onSignedIn(outcome.session)
                }
                is AuthSignUpResult.Failure -> bannerErrorKind = outcome.kind
            }
        }
    }

    CreateAccountContent(
        name = name,
        email = email,
        password = password,
        language = language,
        nameError = nameError,
        emailError = emailError,
        passwordError = passwordError,
        bannerError = bannerErrorKind?.let { authErrorMessage(it) },
        isLoading = isLoading,
        onNameChange = {
            name = it
            if (nameError != null) nameError = null
        },
        onEmailChange = {
            email = it
            if (emailError != null) emailError = null
            if (bannerErrorKind != null) bannerErrorKind = null
        },
        onPasswordChange = {
            password = it
            if (passwordError != null) passwordError = null
        },
        onLanguageChange = { language = it },
        onSubmit = ::submit,
        onNavigateSignIn = onNavigateSignIn,
        onBack = onBack,
    )
}

@Composable
internal fun CreateAccountContent(
    name: String,
    email: String,
    password: String,
    language: String,
    nameError: String?,
    emailError: String?,
    passwordError: String?,
    bannerError: String?,
    isLoading: Boolean,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onNavigateSignIn: () -> Unit,
    onBack: () -> Unit,
) {
    val emailFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }

    AuthScreenContainer(
        topBar = { PhishlessTopBar(title = "", onBack = onBack) },
    ) {

        Text(
            text = stringResource(R.string.signup_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.xs))
        Text(
            text = stringResource(R.string.signup_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.lg))

        if (bannerError != null) {
            PhishlessMessageBanner(message = bannerError, tone = BannerTone.ERROR)
            Spacer(modifier = Modifier.height(PhishlessTheme.spacing.lg))
        }

        PhishlessTextField(
            value = name,
            onValueChange = onNameChange,
            label = stringResource(R.string.field_name_label),
            helperText = stringResource(R.string.field_name_helper),
            errorText = nameError,
            enabled = !isLoading,
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { emailFocus.requestFocus() }),
            autofillKind = PhishlessAutofillKind.PERSON_NAME,
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.md))

        PhishlessTextField(
            value = email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.field_email_label),
            errorText = emailError,
            enabled = !isLoading,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { passwordFocus.requestFocus() }),
            autofillKind = PhishlessAutofillKind.EMAIL,
            modifier = Modifier.focusRequester(emailFocus),
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.md))

        val strengthHelper = passwordStrengthHint(password)
        PhishlessPasswordField(
            value = password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.field_password_new_label),
            helperText = strengthHelper,
            errorText = passwordError,
            enabled = !isLoading,
            isNewPassword = true,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.focusRequester(passwordFocus),
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.lg))

        LanguageSelector(
            selectedLanguage = language,
            onLanguageSelected = onLanguageChange,
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.lg))

        // Privacy promise + unified protection & under-18 parent approval note
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.signup_privacy_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.signup_privacy_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.signup_unified_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.signup_under18_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.xl))

        PhishlessPrimaryButton(
            text = stringResource(R.string.signup_button),
            onClick = onSubmit,
            isLoading = isLoading,
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.sm))

        PhishlessTextButton(
            text = stringResource(R.string.signup_have_account),
            onClick = onNavigateSignIn,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun passwordStrengthHint(password: String): String {
    if (password.isEmpty()) return stringResource(R.string.password_strength_weak)
    val hasLetter = password.any { it.isLetter() }
    val hasDigit = password.any { it.isDigit() }
    val hasSymbolOrMixedCase = password.any { !it.isLetterOrDigit() } ||
        (password.any { it.isUpperCase() } && password.any { it.isLowerCase() })
    return when {
        password.length >= 10 && hasLetter && hasDigit && hasSymbolOrMixedCase ->
            stringResource(R.string.password_strength_good)
        password.length >= 8 && hasLetter && hasDigit ->
            stringResource(R.string.password_strength_fair)
        else -> stringResource(R.string.password_strength_weak)
    }
}

@Preview(name = "Sign Up Form", showBackground = true)
@Composable
private fun PreviewSignUpForm() {
    PhishlessTheme(darkTheme = false) {
        CreateAccountContent(
            name = "Asha Sharma",
            email = "asha@example.com",
            password = "StrongPass9!",
            language = "English",
            nameError = null,
            emailError = null,
            passwordError = null,
            bannerError = null,
            isLoading = false,
            onNameChange = {},
            onEmailChange = {},
            onPasswordChange = {},
            onLanguageChange = {},
            onSubmit = {},
            onNavigateSignIn = {},
            onBack = {},
        )
    }
}

@Preview(name = "Sign Up Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreviewSignUpDark() {
    PhishlessTheme(darkTheme = true) {
        CreateAccountContent(
            name = "Asha Sharma",
            email = "asha@example.com",
            password = "StrongPass9!",
            language = "Hindi",
            nameError = null,
            emailError = null,
            passwordError = null,
            bannerError = null,
            isLoading = false,
            onNameChange = {},
            onEmailChange = {},
            onPasswordChange = {},
            onLanguageChange = {},
            onSubmit = {},
            onNavigateSignIn = {},
            onBack = {},
        )
    }
}

@Preview(name = "Sign Up Hindi Large", showBackground = true, locale = "hi", fontScale = 1.5f)
@Composable
private fun PreviewSignUpHindiLarge() {
    PhishlessTheme(darkTheme = false) {
        CreateAccountContent(
            name = "",
            email = "",
            password = "",
            language = "Hindi",
            nameError = "कृपया अपना नाम लिखें।",
            emailError = null,
            passwordError = null,
            bannerError = null,
            isLoading = false,
            onNameChange = {},
            onEmailChange = {},
            onPasswordChange = {},
            onLanguageChange = {},
            onSubmit = {},
            onNavigateSignIn = {},
            onBack = {},
        )
    }
}

@Preview(name = "Sign Up Loading + Error", showBackground = true, widthDp = 840, heightDp = 760)
@Composable
private fun PreviewSignUpErrorLoadingUnfolded() {
    PhishlessTheme(darkTheme = false) {
        CreateAccountContent(
            name = "Asha",
            email = "asha@example.com",
            password = "Secret12",
            language = "English",
            nameError = null,
            emailError = null,
            passwordError = null,
            bannerError = "Could not connect right now. Please check your mobile data or Wi-Fi and try again.",
            isLoading = true,
            onNameChange = {},
            onEmailChange = {},
            onPasswordChange = {},
            onLanguageChange = {},
            onSubmit = {},
            onNavigateSignIn = {},
            onBack = {},
        )
    }
}
