package com.jayanth.jcricket.ui.views.match

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jayanth.jcricket.R
import com.jayanth.jcricket.data.model.v2.BattingRow
import com.jayanth.jcricket.data.model.v2.BowlingRow
import com.jayanth.jcricket.data.model.v2.InningsCard
import com.jayanth.jcricket.ui.theme.BodyMuted
import com.jayanth.jcricket.ui.theme.NightHairline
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
import java.util.Locale

/**
 * Full scorecard for one innings at a time. Two-line rows: who and how out, then runs (balls) and
 * strike rate — no column grid, because dismissal text cannot be squeezed into a column at this
 * width.
 */
@Composable
fun ScorecardTab(
    innings: List<InningsCard>,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    var selectedId by remember { mutableStateOf<Int?>(null) }
    val selected = innings.firstOrNull { it.inningsId == selectedId } ?: innings.firstOrNull()

    when {
        loading && innings.isEmpty() -> Column(
            modifier = modifier
                .fillMaxSize()
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(3) { SkeletonCard(height = 72.dp) }
        }

        innings.isEmpty() -> Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (error != null) {
                InlineError(message = error, onRetry = onRetry)
            } else {
                Text(
                    text = stringResource(R.string.scorecard_unavailable),
                    style = BodyMuted.copy(fontSize = 14.sp),
                    color = NightTextSecondary,
                )
                Text(
                    text = stringResource(R.string.scorecard_unavailable_hint),
                    style = OverlineLabel,
                    color = NightTextTertiary,
                )
            }
        }

        selected != null -> LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (innings.size > 1) {
                item(key = "innings-switch") {
                    InningsSwitch(
                        innings = innings,
                        selectedId = selected.inningsId,
                        onSelect = { selectedId = it },
                    )
                }
            }

            item(key = "batting-title") {
                Column {
                    TabTitle(stringResource(R.string.scorecard_batting))
                    selected.score?.display?.let {
                        Text(it, style = ScoreNumeral, color = NightSignal)
                    }
                }
            }
            items(selected.batting.size, key = { "bat-$it" }) { index ->
                BattingLine(selected.batting[index])
            }

            val extras = selected.extras
            if (extras != null && (extras.total ?: 0) > 0) {
                item(key = "extras") {
                    Panel {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.scorecard_extras),
                                    style = OverlineLabel,
                                    color = NightTextTertiary,
                                )
                                extras.text?.let {
                                    Text(it, style = ScoreNumeralSmall, color = NightTextTertiary)
                                }
                            }
                            Text(
                                text = "${extras.total}",
                                style = ScoreNumeral,
                                color = NightTextPrimary,
                            )
                        }
                    }
                }
            }

            if (selected.bowling.isNotEmpty()) {
                item(key = "bowling-title") { TabTitle(stringResource(R.string.scorecard_bowling)) }
                items(selected.bowling.size, key = { "bowl-$it" }) { index ->
                    BowlingLine(selected.bowling[index])
                }
            }

            if (selected.fallOfWickets.isNotEmpty()) {
                item(key = "fow") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TabTitle(stringResource(R.string.scorecard_fall_of_wickets))
                        Text(
                            text = selected.fallOfWickets.joinToString("  ·  ") { it.display.orEmpty() },
                            style = ScoreNumeralSmall,
                            color = NightTextSecondary,
                        )
                    }
                }
            }

            if (selected.partnerships.isNotEmpty()) {
                item(key = "partnerships") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TabTitle(stringResource(R.string.scorecard_partnerships))
                        selected.partnerships.forEach { partnership ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = partnership.batsmen.joinToString(" & ") {
                                        it.name.orEmpty()
                                    },
                                    style = ScoreNumeralSmall,
                                    color = NightTextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${partnership.runs ?: 0} (${partnership.balls ?: 0})",
                                    style = ScoreNumeralSmall,
                                    color = NightTextPrimary,
                                )
                            }
                        }
                    }
                }
            }

            if (selected.powerplay.isNotEmpty()) {
                item(key = "powerplay") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        selected.powerplay.forEach { powerplay ->
                            Column(
                                Modifier
                                    .background(NightSurface, RoundedCornerShape(10.dp))
                                    .border(1.dp, NightHairline, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = powerplay.oversText.orEmpty(),
                                    style = OverlineLabel,
                                    color = NightTextTertiary,
                                )
                                Text(
                                    text = "${powerplay.runs ?: 0} runs",
                                    style = ScoreNumeral,
                                    color = NightTextPrimary,
                                )
                            }
                        }
                    }
                }
            }

            if (selected.didNotBat.isNotEmpty()) {
                item(key = "dnb") {
                    Text(
                        text = stringResource(
                            R.string.scorecard_did_not_bat,
                            selected.didNotBat.joinToString(", ") { it.name.orEmpty() },
                        ),
                        style = ScoreNumeralSmall,
                        color = NightTextTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun InningsSwitch(
    innings: List<InningsCard>,
    selectedId: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        innings.forEach { inningsCard ->
            val isSelected = inningsCard.inningsId == selectedId
            Row(
                modifier = Modifier
                    .background(
                        if (isSelected) NightSignal.copy(alpha = 0.14f) else NightSurface,
                        RoundedCornerShape(999.dp),
                    )
                    .border(
                        1.dp,
                        if (isSelected) NightSignal.copy(alpha = 0.5f) else NightHairline,
                        RoundedCornerShape(999.dp),
                    )
                    .clickable { onSelect(inningsCard.inningsId) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = inningsCard.battingTeam?.shortName.orEmpty(),
                    style = ScoreNumeralSmall,
                    color = if (isSelected) NightSignal else NightTextSecondary,
                )
                inningsCard.score?.displayShort?.let {
                    Text(
                        text = it,
                        style = ScoreNumeralSmall,
                        color = if (isSelected) NightSignal else NightTextTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun BattingLine(row: BattingRow) {
    Panel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.name.orEmpty(),
                    style = BodyMuted.copy(fontSize = 14.sp),
                    color = if (row.isNotOut) NightSignal else NightTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = row.dismissalText
                        ?: if (row.didNotBat) stringResource(R.string.scorecard_dnb_row) else "",
                    style = ScoreNumeralSmall,
                    color = NightTextTertiary,
                    // Test and substituted dismissals run past one line.
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${row.runs ?: 0} (${row.balls ?: 0})",
                style = ScoreNumeral,
                color = NightTextPrimary,
            )
            Text(
                text = row.strikeRate?.let { String.format(Locale.US, "%.1f", it) } ?: "",
                style = ScoreNumeralSmall,
                color = NightTextTertiary,
            )
        }
    }
}

@Composable
private fun BowlingLine(row: BowlingRow) {
    Panel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = row.name.orEmpty(),
                style = BodyMuted.copy(fontSize = 14.sp),
                color = NightTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = row.overs.orEmpty(),
                style = ScoreNumeralSmall,
                color = NightTextTertiary,
            )
            Text(
                text = "${row.runs ?: 0}/${row.wickets ?: 0}",
                style = ScoreNumeral,
                color = NightTextPrimary,
            )
            Text(
                text = row.economy?.let { String.format(Locale.US, "%.2f", it) } ?: "",
                style = ScoreNumeralSmall,
                color = NightTextTertiary,
            )
        }
    }
}
