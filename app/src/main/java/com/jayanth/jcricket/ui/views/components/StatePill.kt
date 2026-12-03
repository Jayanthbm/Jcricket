package com.jayanth.jcricket.ui.views.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jayanth.jcricket.ui.theme.JcricketTheme
import com.jayanth.jcricket.ui.theme.NightFormatT20
import com.jayanth.jcricket.ui.theme.NightLive
import com.jayanth.jcricket.ui.theme.NightSignal
import com.jayanth.jcricket.ui.theme.NightTextSecondary
import com.jayanth.jcricket.ui.theme.NightTextTertiary
import com.jayanth.jcricket.ui.theme.OverlineLabel
import com.jayanth.jcricket.ui.theme.ScoreNumeralSmall

/**
 * The one place a match state becomes colour. [state] is the API's machine state (`LIVE`,
 * `INNINGS_BREAK`, `COMPLETE`, …); [label] is its `stateLabel`, rendered verbatim.
 */
@Composable
fun StatePill(
    state: String?,
    label: String?,
    modifier: Modifier = Modifier,
) {
    val accent = stateAccent(state)
    val text = label ?: state?.replace('_', ' ')?.lowercase()?.replaceFirstChar { it.uppercase() } ?: ""

    Row(
        modifier = modifier
            .background(accent.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (state == "LIVE") {
            Box(
                Modifier
                    .size(5.dp)
                    .background(accent, CircleShape)
            )
        }
        Text(
            text = text,
            style = ScoreNumeralSmall,
            color = accent,
            maxLines = 1,
        )
    }
}

/** Live is coral, amber for interruptions, lime for scheduled, slate for finished. */
fun stateAccent(state: String?): Color = when (state) {
    "LIVE", "INNINGS_BREAK" -> NightLive
    "COMPLETE", "ABANDONED", "CANCELLED" -> NightTextSecondary
    "SCHEDULED", "UPCOMING" -> NightSignal
    "DELAYED", "STUMPS", "RAIN", "TEA", "LUNCH", "DRINKS" -> NightFormatT20
    else -> NightTextTertiary
}

@Preview(backgroundColor = 0xFF070C16, showBackground = true)
@Composable
private fun StatePillPreview() {
    JcricketTheme {
        Row(
            Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatePill("LIVE", "Live")
            StatePill("COMPLETE", "Completed")
            StatePill("SCHEDULED", "Upcoming")
            StatePill("DELAYED", "Delayed")
        }
    }
}
