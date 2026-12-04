package com.jayanth.jcricket.ui.views.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import com.jayanth.jcricket.ui.theme.JcricketTheme
import com.jayanth.jcricket.ui.theme.NightHairline
import com.jayanth.jcricket.ui.theme.NightTextPrimary
import com.jayanth.jcricket.ui.theme.NightTextTertiary
import com.jayanth.jcricket.ui.theme.OverlineLabel
import com.jayanth.jcricket.ui.theme.ScoreNumeral

/** One stat in a [FactRail]: label above, value below. */
data class Fact(val label: String, val value: String?)

/**
 * The three-up stat rail under a score (CRR / partnership / last wicket, for example).
 * Dividers are hairlines; values are monospace.
 */
@Composable
fun FactRail(
    facts: List<Fact>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        facts.forEachIndexed { index, fact ->
            if (index > 0) {
                ColumnDivider()
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            ) {
                Text(
                    text = fact.label.uppercase(),
                    // A third of a 320dp rail cannot hold "PARTNERSHIP" at 10sp, and wrapping it
                    // breaks the word in half; shrink the label instead.
                    style = OverlineLabel.copy(fontSize = 9.sp, letterSpacing = 0.4.sp),
                    color = NightTextTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                ScoreText(
                    text = fact.value,
                    style = ScoreNumeral.copy(fontSize = 13.sp),
                    color = NightTextPrimary,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun ColumnDivider() {
    Box(
        Modifier
            .width(1.dp)
            .fillMaxHeight()
            .padding(vertical = 2.dp)
            .background(NightHairline)
    )
}

@Preview(backgroundColor = 0xFF070C16, showBackground = true)
@Composable
private fun FactRailPreview() {
    JcricketTheme {
        FactRail(
            facts = listOf(
                Fact("CRR", "7.43"),
                Fact("Partnership", "46 (34)"),
                Fact("Last wkt", "79/4"),
            ),
            modifier = Modifier.padding(12.dp),
        )
    }
}
