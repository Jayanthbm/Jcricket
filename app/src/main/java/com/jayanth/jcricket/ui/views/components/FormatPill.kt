package com.jayanth.jcricket.ui.views.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.jayanth.jcricket.ui.theme.NightFormatOdi
import com.jayanth.jcricket.ui.theme.NightFormatT20
import com.jayanth.jcricket.ui.theme.NightFormatTest
import com.jayanth.jcricket.ui.theme.NightTextTertiary
import com.jayanth.jcricket.ui.theme.ScoreNumeralSmall

/**
 * Format chip. The label is the API's `formatLabel`; unknown formats fall back to neutral rather
 * than inventing a colour or a name.
 */
@Composable
fun FormatPill(
    format: String?,
    label: String?,
    modifier: Modifier = Modifier,
) {
    val accent = formatAccent(format)
    Text(
        text = label ?: format ?: "",
        style = ScoreNumeralSmall,
        color = accent,
        maxLines = 1,
        modifier = modifier
            .background(accent.copy(alpha = 0.10f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

fun formatAccent(format: String?): Color = when (format?.uppercase()) {
    "T20", "T10", "T20I" -> NightFormatT20
    "ODI", "ODM", "ODI_M" -> NightFormatOdi
    "TEST", "MDM" -> NightFormatTest
    else -> NightTextTertiary
}
