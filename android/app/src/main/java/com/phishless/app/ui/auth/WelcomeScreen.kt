package com.phishless.app.ui.auth

import android.content.res.Configuration
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.phishless.app.R
import com.phishless.app.ui.components.PhishlessBrandMark
import com.phishless.app.ui.components.PhishlessPrimaryButton
import com.phishless.app.ui.components.PhishlessSecondaryButton
import com.phishless.app.ui.components.PhishlessTextButton
import com.phishless.app.ui.theme.PhishlessTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private data class IntroCardData(
    val titleRes: Int,
    val bodyRes: Int,
)

@Composable
fun WelcomeScreen(
    onCreateAccount: () -> Unit,
    onSignIn: () -> Unit,
    onSkipIntro: () -> Unit,
    currentLangTag: String = "en",
    onToggleLanguage: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val introCards = remember {
        listOf(
            IntroCardData(R.string.welcome_card1_title, R.string.welcome_card1_body),
            IntroCardData(R.string.welcome_card2_title, R.string.welcome_card2_body),
            IntroCardData(R.string.welcome_card3_title, R.string.welcome_card3_body),
        )
    }
    val pagerState = rememberPagerState(pageCount = { introCards.size })
    val scope = rememberCoroutineScope()

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: language switch + Skip
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                if (onToggleLanguage != null) {
                    PhishlessTextButton(
                        text = if (currentLangTag == "hi") "English" else "हिन्दी",
                        onClick = onToggleLanguage,
                    )
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
                PhishlessTextButton(
                    text = stringResource(R.string.welcome_skip),
                    onClick = onSkipIntro,
                )
            }

            BoxWithConstraints(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                val isWide = maxWidth >= 680.dp
                if (isWide) {
                    // Adaptive unfolded Z Fold6 / tablet layout: two balanced panes
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 920.dp)
                            .padding(horizontal = 32.dp, vertical = 20.dp),
                    ) {
                        WelcomeHeaderSection(
                            centered = false,
                            modifier = Modifier.weight(1f),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            WelcomeCardsAndActions(
                                introCards = introCards,
                                pagerState = pagerState,
                                scope = scope,
                                reducedMotion = reducedMotion,
                                onCreateAccount = onCreateAccount,
                                onSignIn = onSignIn,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = PhishlessTheme.spacing.maxFormWidth)
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                    ) {
                        WelcomeHeaderSection(
                            centered = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.xl))
                        WelcomeCardsAndActions(
                            introCards = introCards,
                            pagerState = pagerState,
                            scope = scope,
                            reducedMotion = reducedMotion,
                            onCreateAccount = onCreateAccount,
                            onSignIn = onSignIn,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeHeaderSection(
    centered: Boolean,
    modifier: Modifier = Modifier,
) {
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    Column(modifier = modifier) {
        PhishlessBrandMark(
            logoSize = 80.dp,
            showWordmark = true,
            showTagline = false,
            centered = centered,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.lg))
        Text(
            text = stringResource(R.string.welcome_headline),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = textAlign,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { heading() },
        )
        Spacer(modifier = Modifier.height(PhishlessTheme.spacing.sm))
        Text(
            text = stringResource(R.string.welcome_promise),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun WelcomeCardsAndActions(
    introCards: List<IntroCardData>,
    pagerState: PagerState,
    scope: CoroutineScope,
    reducedMotion: Boolean,
    onCreateAccount: () -> Unit,
    onSignIn: () -> Unit,
) {
    HorizontalPager(
        state = pagerState,
        pageSpacing = 12.dp,
        modifier = Modifier.fillMaxWidth(),
    ) { page ->
        val card = introCards[page]
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "${page + 1} / ${introCards.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(card.titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(card.bodyRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(PhishlessTheme.spacing.md))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(introCards.size) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .size(if (active) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                )
            }
        }

        if (pagerState.currentPage < introCards.lastIndex) {
            PhishlessTextButton(
                text = stringResource(R.string.welcome_next),
                onClick = {
                    scope.launch {
                        val next = pagerState.currentPage + 1
                        if (reducedMotion) {
                            pagerState.scrollToPage(next)
                        } else {
                            pagerState.animateScrollToPage(next)
                        }
                    }
                },
            )
        } else {
            Spacer(modifier = Modifier.height(48.dp))
        }
    }

    Spacer(modifier = Modifier.height(PhishlessTheme.spacing.lg))

    PhishlessPrimaryButton(
        text = stringResource(R.string.welcome_create_account),
        onClick = onCreateAccount,
    )

    Spacer(modifier = Modifier.height(PhishlessTheme.spacing.md))

    PhishlessSecondaryButton(
        text = stringResource(R.string.welcome_sign_in),
        onClick = onSignIn,
    )
}

@Preview(name = "Welcome Light", showBackground = true)
@Composable
private fun PreviewWelcomeLight() {
    PhishlessTheme(darkTheme = false) {
        WelcomeScreen(onCreateAccount = {}, onSignIn = {}, onSkipIntro = {}, onToggleLanguage = {})
    }
}

@Preview(
    name = "Welcome Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewWelcomeDark() {
    PhishlessTheme(darkTheme = true) {
        WelcomeScreen(onCreateAccount = {}, onSignIn = {}, onSkipIntro = {}, onToggleLanguage = {})
    }
}

@Preview(name = "Welcome Hindi", showBackground = true, locale = "hi")
@Composable
private fun PreviewWelcomeHindi() {
    PhishlessTheme(darkTheme = false) {
        WelcomeScreen(onCreateAccount = {}, onSignIn = {}, onSkipIntro = {}, currentLangTag = "hi", onToggleLanguage = {})
    }
}

@Preview(name = "Welcome Large Font", showBackground = true, fontScale = 1.6f)
@Composable
private fun PreviewWelcomeLarge() {
    PhishlessTheme(darkTheme = false) {
        WelcomeScreen(onCreateAccount = {}, onSignIn = {}, onSkipIntro = {})
    }
}

@Preview(name = "Welcome Z Fold6 Unfolded", showBackground = true, widthDp = 840, heightDp = 640)
@Composable
private fun PreviewWelcomeUnfolded() {
    PhishlessTheme(darkTheme = false) {
        WelcomeScreen(onCreateAccount = {}, onSignIn = {}, onSkipIntro = {}, onToggleLanguage = {})
    }
}
