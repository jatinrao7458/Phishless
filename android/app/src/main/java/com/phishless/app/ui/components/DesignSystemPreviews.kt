package com.phishless.app.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.phishless.app.R
import com.phishless.app.ui.theme.PhishlessTheme

@Composable
fun DesignSystemPreviewScreen(onBack: () -> Unit) {
    var darkMode by remember { mutableStateOf(false) }

    PhishlessTheme(darkTheme = darkMode) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                PhishlessTopBar(title = "Design System (Step 2)", onBack = onBack)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = { darkMode = !darkMode },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (darkMode) "Switch to Light Mode" else "Switch to Dark Mode")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                PhishlessDesignSystemShowcase()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhishlessDesignSystemShowcase() {
    Surface {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
        ) {
            PhishlessTopBar(title = stringResource(R.string.app_name), onBack = {})
            PhishlessBrandMark(showTagline = true)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VerdictBadge(VerdictLevel.SAFE)
                VerdictBadge(VerdictLevel.SUSPICIOUS)
                VerdictBadge(VerdictLevel.SCAM)
            }

            PhishlessMessageBanner(
                message = stringResource(R.string.signup_privacy_body),
                tone = BannerTone.INFO,
            )
            PhishlessMessageBanner(
                message = stringResource(R.string.err_wrong_credentials),
                tone = BannerTone.ERROR,
            )

            PhishlessTextField(
                value = "asha@example.com",
                onValueChange = {},
                label = stringResource(R.string.field_email_label),
                helperText = stringResource(R.string.field_email_helper),
            )
            PhishlessPasswordField(
                value = "Secret#123",
                onValueChange = {},
                label = stringResource(R.string.field_password_label),
                errorText = stringResource(R.string.err_password_short),
            )

            LanguageSelector(selectedLanguage = "English", onLanguageSelected = {})

            RoleSelectionCard(
                title = stringResource(R.string.role_guardian_title),
                description = stringResource(R.string.role_guardian_desc),
                selected = true,
                onClick = {},
            )
            RoleSelectionCard(
                title = stringResource(R.string.role_member_title),
                description = stringResource(R.string.role_member_desc),
                selected = false,
                onClick = {},
            )

            PhishlessPrimaryButton(text = stringResource(R.string.signin_button), onClick = {})
            PhishlessPrimaryButton(text = stringResource(R.string.signin_button), onClick = {}, isLoading = true)
            PhishlessSecondaryButton(text = stringResource(R.string.welcome_create_account), onClick = {})
        }
    }
}

@Preview(name = "1. Light", showBackground = true)
@Composable
fun PreviewDesignSystemLight() {
    PhishlessTheme(darkTheme = false) { PhishlessDesignSystemShowcase() }
}

@Preview(
    name = "2. Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun PreviewDesignSystemDark() {
    PhishlessTheme(darkTheme = true) { PhishlessDesignSystemShowcase() }
}

@Preview(name = "3. Large Font (1.6x)", showBackground = true, fontScale = 1.6f)
@Composable
fun PreviewDesignSystemLargeFont() {
    PhishlessTheme(darkTheme = false) { PhishlessDesignSystemShowcase() }
}

@Preview(name = "4. Hindi", showBackground = true, locale = "hi")
@Composable
fun PreviewDesignSystemHindi() {
    PhishlessTheme(darkTheme = false) { PhishlessDesignSystemShowcase() }
}
