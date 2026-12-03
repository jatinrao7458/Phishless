package com.phishless.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.phishless.app.R
import com.phishless.app.ui.theme.PhishlessTheme

@Composable
fun PhishlessTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.defaultMinSize(
                    minWidth = PhishlessTheme.spacing.touchMin,
                    minHeight = PhishlessTheme.spacing.touchMin,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        } else {
            Spacer(modifier = Modifier.width(8.dp))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
                .semantics { heading() },
        )

        if (actions != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}

enum class BannerTone {
    INFO,
    SUCCESS,
    ERROR,
}

@Composable
fun PhishlessMessageBanner(
    message: String,
    tone: BannerTone,
    modifier: Modifier = Modifier,
) {
    val verdict = PhishlessTheme.verdictColors
    val bgColor = when (tone) {
        BannerTone.INFO -> MaterialTheme.colorScheme.secondaryContainer
        BannerTone.SUCCESS -> verdict.safeBg
        BannerTone.ERROR -> MaterialTheme.colorScheme.errorContainer
    }
    val fgColor = when (tone) {
        BannerTone.INFO -> MaterialTheme.colorScheme.onSecondaryContainer
        BannerTone.SUCCESS -> verdict.safeFg
        BannerTone.ERROR -> MaterialTheme.colorScheme.onErrorContainer
    }
    val borderColor = when (tone) {
        BannerTone.INFO -> MaterialTheme.colorScheme.outlineVariant
        BannerTone.SUCCESS -> verdict.safeBorder
        BannerTone.ERROR -> MaterialTheme.colorScheme.error
    }
    val iconRes = when (tone) {
        BannerTone.INFO -> R.drawable.ic_info
        BannerTone.SUCCESS -> R.drawable.ic_check_circle
        BannerTone.ERROR -> R.drawable.ic_error_circle
    }

    Surface(
        color = bgColor,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                if (tone != BannerTone.INFO) {
                    liveRegion = LiveRegionMode.Polite
                }
            },
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(14.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = fgColor,
            )
        }
    }
}

@Composable
fun PhishlessSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
    ) { data ->
        Snackbar(
            snackbarData = data,
            shape = MaterialTheme.shapes.small,
            containerColor = MaterialTheme.colorScheme.onSurface,
            contentColor = MaterialTheme.colorScheme.surface,
            actionColor = MaterialTheme.colorScheme.primaryContainer,
        )
    }
}
