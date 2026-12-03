package com.jayanth.jcricket.ui.views.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jayanth.jcricket.ui.theme.JcricketTheme
import com.jayanth.jcricket.ui.theme.NightSignal
import com.jayanth.jcricket.ui.theme.NightTextPrimary
import com.jayanth.jcricket.ui.theme.ScoreCard
import com.jayanth.jcricket.ui.theme.ScoreDisplay

/**
 * Every number in the app goes through here so tabular figures and truncation stay consistent.
 * [text] is always an API-authored string (`display`, `displayShort`, `figuresText`) — this
 * composable never builds one.
 */
@Composable
fun ScoreText(
    text: String?,
    modifier: Modifier = Modifier,
    style: TextStyle = ScoreCard,
    color: Color = NightTextPrimary,
) {
    Text(
        text = text ?: "—",
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Preview(backgroundColor = 0xFF070C16, showBackground = true)
@Composable
private fun ScoreTextPreview() {
    JcricketTheme {
        ScoreText(
            text = "125/4 (16.5)",
            style = ScoreDisplay,
            color = NightSignal,
            modifier = Modifier.padding(12.dp),
        )
    }
}
