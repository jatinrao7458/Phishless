package com.phishless.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.phishless.app.R
import com.phishless.app.ui.theme.PhishlessTheme

@Composable
fun PhishlessBrandMark(
    modifier: Modifier = Modifier,
    logoSize: Dp = 72.dp,
    showWordmark: Boolean = true,
    showTagline: Boolean = false,
    centered: Boolean = true,
) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start

    Column(
        modifier = modifier,
        horizontalAlignment = alignment,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_phishless_logo),
            contentDescription = stringResource(R.string.cd_brand_logo),
            modifier = Modifier.size(logoSize),
        )
        if (showWordmark) {
            Spacer(modifier = Modifier.height(PhishlessTheme.spacing.sm))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = textAlign,
            )
        }
        if (showTagline) {
            Spacer(modifier = Modifier.height(PhishlessTheme.spacing.xs))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = textAlign,
            )
        }
    }
}
