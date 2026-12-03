package com.phishless.app.ui.auth

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.phishless.app.R
import com.phishless.app.data.UserSession
import com.phishless.app.ui.components.BannerTone
import com.phishless.app.ui.components.PhishlessBrandMark
import com.phishless.app.ui.components.PhishlessMessageBanner
import com.phishless.app.ui.components.PhishlessPrimaryButton
import com.phishless.app.ui.components.PhishlessSecondaryButton
import com.phishless.app.ui.components.VerdictBadge
import com.phishless.app.ui.components.VerdictLevel
import com.phishless.app.ui.theme.PhishlessTheme

@Composable
fun AuthLandingScreen(
    session: UserSession,
    onContinueHome: () -> Unit,
    onSignOut: () -> Unit,
) {
    AuthScreenContainer {
        PhishlessBrandMark(
            logoSize = 64.dp,
            showWordmark = false,
            centered = false,
        )
        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.md))

        VerdictBadge(level = VerdictLevel.SAFE)

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.md))

        Text(
            text = "${stringResource(R.string.landing_signed_in_as)}: ${session.name.ifBlank { session.email }}",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.sm))

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = stringResource(R.string.landing_unified_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.landing_unified_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${stringResource(R.string.language_label)}: ${session.preferredLanguage}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.lg))

        PhishlessMessageBanner(
            message = stringResource(R.string.signup_privacy_body),
            tone = BannerTone.INFO,
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.xl))

        PhishlessPrimaryButton(
            text = stringResource(R.string.landing_continue_home),
            onClick = onContinueHome,
        )

        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.md))

        PhishlessSecondaryButton(
            text = stringResource(R.string.landing_sign_out),
            onClick = onSignOut,
        )
    }
}

@Preview(name = "Landing Light", showBackground = true)
@Composable
private fun PreviewLandingLight() {
    PhishlessTheme(darkTheme = false) {
        AuthLandingScreen(
            session = UserSession("a", "r", "1", "asha@example.com", "Asha Sharma", "member", "English"),
            onContinueHome = {},
            onSignOut = {},
        )
    }
}

@Preview(name = "Landing Dark Hindi", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, locale = "hi")
@Composable
private fun PreviewLandingDarkHindi() {
    PhishlessTheme(darkTheme = true) {
        AuthLandingScreen(
            session = UserSession("a", "r", "1", "asha@example.com", "आशा शर्मा", "member", "Hindi"),
            onContinueHome = {},
            onSignOut = {},
        )
    }
}

@Preview(name = "Landing Large Unfolded", showBackground = true, fontScale = 1.5f, widthDp = 840, heightDp = 640)
@Composable
private fun PreviewLandingLargeUnfolded() {
    PhishlessTheme(darkTheme = false) {
        AuthLandingScreen(
            session = UserSession("a", "r", "1", "asha@example.com", "Asha Sharma", "member", "English"),
            onContinueHome = {},
            onSignOut = {},
        )
    }
}
