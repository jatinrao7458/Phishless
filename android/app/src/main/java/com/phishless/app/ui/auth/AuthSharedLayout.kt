package com.phishless.app.ui.auth

import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.phishless.app.R
import com.phishless.app.data.AuthErrorKind
import com.phishless.app.ui.theme.PhishlessTheme

/**
 * Shared responsive container for auth and onboarding screens.
 * - On phones / folded Z Fold6: clean full-width layout with safe keyboard padding.
 * - On unfolded Z Fold6 / tablets (>= 600dp): framed centered card within maxFormWidth.
 */
@Composable
fun AuthScreenContainer(
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
        ) {
            if (topBar != null) {
                topBar()
            }
            BoxWithConstraints(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                val isWide = maxWidth >= 600.dp
                if (isWide) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.extraLarge,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .padding(horizontal = 32.dp, vertical = 24.dp)
                            .widthIn(max = PhishlessTheme.spacing.maxFormWidth)
                            .fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp, vertical = 24.dp),
                            content = content,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = PhishlessTheme.spacing.maxFormWidth)
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        content = content,
                    )
                }
            }
        }
    }
}

fun isValidEmailFormat(email: String): Boolean {
    val trimmed = email.trim()
    return trimmed.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()
}

@Composable
fun authErrorMessage(kind: AuthErrorKind): String = when (kind) {
    AuthErrorKind.WRONG_CREDENTIALS -> stringResource(R.string.err_wrong_credentials)
    AuthErrorKind.EMAIL_CONFIRM_STILL_ON -> stringResource(R.string.err_email_confirm_still_on)
    AuthErrorKind.EMAIL_AUTH_DISABLED -> stringResource(R.string.err_email_auth_disabled)
    AuthErrorKind.NO_INTERNET -> stringResource(R.string.err_no_internet)
    AuthErrorKind.SERVER_PROBLEM -> stringResource(R.string.err_server_problem)
    AuthErrorKind.SIGNUP_FAILED -> stringResource(R.string.err_signup_generic)
}
