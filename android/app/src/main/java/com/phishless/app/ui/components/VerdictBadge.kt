package com.phishless.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.phishless.app.R
import com.phishless.app.ui.theme.PhishlessTheme

enum class VerdictLevel {
    SAFE,
    SUSPICIOUS,
    SCAM,
    ;

    companion object {
        fun fromRaw(raw: String?): VerdictLevel = when (raw?.trim()?.lowercase()) {
            "safe" -> SAFE
            "scam" -> SCAM
            else -> SUSPICIOUS
        }
    }
}

/**
 * Reusable high-contrast verdict badge combining colour, a distinct shield icon,
 * and plain-language text so meaning is never conveyed by colour alone.
 */
@Composable
fun VerdictBadge(
    level: VerdictLevel,
    modifier: Modifier = Modifier,
) {
    val palette = PhishlessTheme.verdictColors
    val (bg, fg, border, iconRes, labelRes) = when (level) {
        VerdictLevel.SAFE -> Quintuple(
            palette.safeBg,
            palette.safeFg,
            palette.safeBorder,
            R.drawable.ic_verdict_safe,
            R.string.verdict_safe,
        )
        VerdictLevel.SUSPICIOUS -> Quintuple(
            palette.suspiciousBg,
            palette.suspiciousFg,
            palette.suspiciousBorder,
            R.drawable.ic_shield_suspicious,
            R.string.verdict_suspicious,
        )
        VerdictLevel.SCAM -> Quintuple(
            palette.scamBg,
            palette.scamFg,
            palette.scamBorder,
            R.drawable.ic_shield_scam,
            R.string.verdict_scam,
        )
    }

    Surface(
        color = bg,
        shape = MaterialTheme.shapes.extraSmall,
        border = BorderStroke(1.5.dp, border),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelLarge,
                color = fg,
            )
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
)
