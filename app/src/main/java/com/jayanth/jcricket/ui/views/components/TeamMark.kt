package com.jayanth.jcricket.ui.views.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.jayanth.jcricket.ui.theme.JcricketTheme
import com.jayanth.jcricket.ui.theme.NightSurfaceRaised
import com.jayanth.jcricket.ui.theme.NightTextSecondary
import com.jayanth.jcricket.ui.theme.ScoreNumeralSmall

/**
 * Team icon with a monogram underneath. The worker's icon URLs can fail on a cold isolate, so the
 * monogram is the real content and the image is an enhancement — never render an empty circle.
 */
@Composable
fun TeamMark(
    icon: String?,
    shortName: String?,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
) {
    val label = shortName?.take(3)?.uppercase().orEmpty().ifBlank { "?" }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(NightSurfaceRaised),
        contentAlignment = Alignment.Center,
    ) {
        // The team name is announced by the row; the monogram is decoration.
        Text(
            text = label,
            style = ScoreNumeralSmall,
            color = NightTextSecondary,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics {},
        )
        if (!icon.isNullOrBlank()) {
            AsyncImage(
                model = icon,
                contentDescription = null, // the team name sits next to the mark in every layout
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Preview(backgroundColor = 0xFF070C16, showBackground = true)
@Composable
private fun TeamMarkPreview() {
    JcricketTheme {
        TeamMark(icon = null, shortName = "GG")
    }
}
