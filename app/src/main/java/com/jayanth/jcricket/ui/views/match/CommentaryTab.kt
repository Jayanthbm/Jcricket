package com.jayanth.jcricket.ui.views.match

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jayanth.jcricket.data.model.v2.Commentary
import com.jayanth.jcricket.R
import com.jayanth.jcricket.data.model.v2.CommentaryEntry
import com.jayanth.jcricket.ui.theme.BodyMuted
import com.jayanth.jcricket.ui.theme.NightHairline
import com.jayanth.jcricket.ui.theme.NightLive
import com.jayanth.jcricket.ui.theme.NightSignal
import com.jayanth.jcricket.ui.theme.NightSurface
import com.jayanth.jcricket.ui.theme.NightTextPrimary
import com.jayanth.jcricket.ui.theme.NightTextSecondary
import com.jayanth.jcricket.ui.theme.NightTextTertiary
import com.jayanth.jcricket.ui.theme.OverlineLabel
import com.jayanth.jcricket.ui.theme.ScoreNumeral
import com.jayanth.jcricket.ui.theme.ScoreNumeralSmall
import com.jayanth.jcricket.ui.views.components.InlineError
import com.jayanth.jcricket.ui.views.components.SkeletonCard

/** Newest first, straight from `/commentary`. Over summaries become the dividers. */
@Composable
fun CommentaryTab(
    commentary: Commentary?,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    when {
        loading && commentary == null -> Column(
            modifier = modifier
                .fillMaxSize()
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(4) { SkeletonCard(height = 62.dp) }
        }

        commentary == null || !commentary.available || commentary.entries.isEmpty() -> Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (error != null) {
                InlineError(message = error, onRetry = onRetry)
            } else {
                Text(
                    text = stringResource(R.string.commentary_empty),
                    style = BodyMuted.copy(fontSize = 14.sp),
                    color = NightTextSecondary,
                )
                Text(
                    text = stringResource(R.string.commentary_empty_hint),
                    style = OverlineLabel,
                    color = NightTextTertiary,
                )
            }
        }

        else -> LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(commentary.entries, key = { it.id }) { entry ->
                when (entry.type) {
                    "OVER" -> OverRow(entry)
                    "INFO" -> InfoRow(entry)
                    else -> BallRow(entry)
                }
            }
            if (error != null) {
                item(key = "error") { InlineError(message = error, onRetry = onRetry) }
            }
        }
    }
}

@Composable
private fun BallRow(entry: CommentaryEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(NightSurface.copy(alpha = if (entry.isWicket) 0.9f else 0f), RoundedCornerShape(8.dp))
            .padding(vertical = 7.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = entry.label.orEmpty(),
            style = ScoreNumeralSmall,
            color = if (entry.isWicket) NightLive else NightTextTertiary,
            modifier = Modifier.width(32.dp),
            maxLines = 1,
        )
        Column(modifier = Modifier.weight(1f)) {
            // Commentary is prose: let it wrap fully instead of cutting the delivery description.
            Text(
                text = entry.text.orEmpty(),
                style = BodyMuted,
                color = NightTextPrimary,
            )
        }
        entry.outcome?.takeIf { entry.isWicket || entry.isBoundary }?.let {
            Text(
                text = it,
                style = ScoreNumeralSmall,
                color = if (entry.isWicket) NightLive else NightSignal,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun OverRow(entry: CommentaryEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = entry.teamName.orEmpty(),
            style = OverlineLabel,
            color = NightTextSecondary,
        )
        Text(
            text = entry.summaryText.orEmpty(),
            style = ScoreNumeralSmall,
            color = NightTextTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        entry.score?.display?.let {
            Text(it, style = ScoreNumeral, color = NightTextPrimary)
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(NightHairline)
    )
}

@Composable
private fun InfoRow(entry: CommentaryEntry) {
    Text(
        text = entry.text.orEmpty(),
        style = BodyMuted.copy(fontSize = 12.sp, fontStyle = FontStyle.Italic),
        color = NightTextTertiary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 6.dp),
    )
}
