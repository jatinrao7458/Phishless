package com.phishless.app.ui.auth

import android.content.res.Configuration
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.phishless.app.R
import com.phishless.app.ui.components.BannerTone
import com.phishless.app.ui.components.PhishlessAutofillKind
import com.phishless.app.ui.components.PhishlessMessageBanner
import com.phishless.app.ui.components.PhishlessPrimaryButton
import com.phishless.app.ui.components.PhishlessTextField
import com.phishless.app.ui.components.PhishlessTopBar
import com.phishless.app.ui.theme.PhishlessTheme

@Composable
fun ForgotPasswordScreen(
    onBackToSignIn: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var submitted by rememberSaveable { mutableStateOf(false) }

    val errInvalid = stringResource(R.string.err_email_invalid)

    fun submit() {
        if (!isValidEmailFormat(email)) {
            emailError = errInvalid
            return
        }
        emailError = null
        submitted = true
    }

    ForgotPasswordContent(
        email = email,
        emailError = emailError,
        submitted = submitted,
        onEmailChange = {
            email = it
            if (emailError != null) emailError = null
        },
        onSubmit = ::submit,
        onBackToSignIn = onBackToSignIn,
    )
}

@Composable
internal fun ForgotPasswordContent(
    email: String,
    emailError: String?,
    submitted: Boolean,
    onEmailChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBackToSignIn: () -> Unit,
) {
    AuthScreenContainer(
        topBar = { PhishlessTopBar(title = "", onBack = onBackToSignIn) },
    ) {
        PhishlessMessageBanner(
            message = stringResource(R.string.forgot_not_connected_badge),
            tone = BannerTone.INFO,
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.lg))

        if (submitted) {
            Text(
                text = stringResource(R.string.forgot_sent_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(PhishlessTheme.spacing.sm))
            PhishlessMessageBanner(
                message = stringResource(R.string.forgot_sent_body),
                tone = BannerTone.SUCCESS,
            )
            Spacer(modifier = Modifier.height(PhishlessTheme.spacing.xl))
            PhishlessPrimaryButton(
                text = stringResource(R.string.signup_go_to_signin),
                onClick = onBackToSignIn,
            )
        } else {
            Text(
                text = stringResource(R.string.forgot_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(PhishlessTheme.spacing.xs))
            Text(
                text = stringResource(R.string.forgot_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(PhishlessTheme.spacing.xl))

            PhishlessTextField(
                value = email,
                onValueChange = onEmailChange,
                label = stringResource(R.string.field_email_label),
                errorText = emailError,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                autofillKind = PhishlessAutofillKind.EMAIL,
            )

            Spacer(modifier = Modifier.height(PhishlessTheme.spacing.lg))

            PhishlessPrimaryButton(
                text = stringResource(R.string.forgot_button),
                onClick = onSubmit,
            )
        }
    }
}

@Preview(name = "Forgot Request", showBackground = true)
@Composable
private fun PreviewForgotRequest() {
    PhishlessTheme(darkTheme = false) {
        ForgotPasswordContent(
            email = "asha@example.com",
            emailError = null,
            submitted = false,
            onEmailChange = {},
            onSubmit = {},
            onBackToSignIn = {},
        )
    }
}

@Preview(name = "Forgot Sent (Dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreviewForgotSentDark() {
    PhishlessTheme(darkTheme = true) {
        ForgotPasswordContent(
            email = "asha@example.com",
            emailError = null,
            submitted = true,
            onEmailChange = {},
            onSubmit = {},
            onBackToSignIn = {},
        )
    }
}

@Preview(name = "Forgot Error Hindi Large", showBackground = true, locale = "hi", fontScale = 1.5f)
@Composable
private fun PreviewForgotErrorHindiLarge() {
    PhishlessTheme(darkTheme = false) {
        ForgotPasswordContent(
            email = "bad",
            emailError = "कृपया सही ईमेल पता लिखें।",
            submitted = false,
            onEmailChange = {},
            onSubmit = {},
            onBackToSignIn = {},
        )
    }
}
