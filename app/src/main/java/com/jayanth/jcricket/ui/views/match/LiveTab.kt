package com.jayanth.jcricket.ui.views.match

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jayanth.jcricket.data.model.v2.Batsman
import com.jayanth.jcricket.data.model.v2.Bowler
import coil.compose.AsyncImage
import com.jayanth.jcricket.R
import com.jayanth.jcricket.data.model.v2.MatchV2
import com.jayanth.jcricket.data.model.v2.PlayerAward
import com.jayanth.jcricket.ui.theme.BodyMuted
import com.jayanth.jcricket.ui.theme.NightFormatOdi
import com.jayanth.jcricket.ui.theme.NightFormatT20
import com.jayanth.jcricket.ui.theme.NightFormatTest
import com.jayanth.jcricket.ui.theme.NightHairline
import com.jayanth.jcricket.ui.theme.NightLive
import com.jayanth.jcricket.ui.theme.NightSignal
import com.jayanth.jcricket.ui.theme.NightSurface
import com.jayanth.jcricket.ui.theme.NightSurfaceRaised
import com.jayanth.jcricket.ui.theme.NightTextPrimary
import com.jayanth.jcricket.ui.theme.NightTextSecondary
import com.jayanth.jcricket.ui.theme.NightTextTertiary
import com.jayanth.jcricket.ui.theme.OverlineLabel
import com.jayanth.jcricket.ui.theme.ScoreNumeral
import com.jayanth.jcricket.ui.theme.ScoreNumeralSmall
import java.util.Locale

/** Live tab: this over, the two batters, the two bowlers, the partnership. Nothing calculated. */
@Composable
fun LiveTab(
    match: MatchV2,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val live = match.live
    val partnershipLabel = stringResource(R.string.live_partnership)
    val lastWicketLabel = stringResource(R.string.live_last_wicket)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (live == null) {
            if (match.isComplete) {
                match.playerOfMatch.firstOrNull()?.let { player ->
                    item(key = "award") { AwardCard(player = player) }
                }
                item(key = "info") { MatchInfo(match) }
            } else {
                // The hero already carries the start time for an upcoming match.
                if (!match.isUpcoming) item(key = "no-live") { NoLiveBlock(match) }
                item(key = "info") { MatchInfo(match) }
            }
            return@LazyColumn
        }

        if (live.recentBalls.isNotEmpty()) {
            item(key = "balls") { RecentBalls(live.recentBalls) }
        }

        val batsmen = listOfNotNull(live.batsmen?.striker, live.batsmen?.nonStriker)
        if (batsmen.isNotEmpty()) {
            item(key = "bat-title") { TabTitle(stringResource(R.string.live_at_crease)) }
            items(batsmen, key = { "bat-${it.id ?: it.name}" }) { BatterRow(it) }
        }

        val bowlers = listOfNotNull(live.bowlers?.striker, live.bowlers?.nonStriker)
        if (bowlers.isNotEmpty()) {
            item(key = "bowl-title") { TabTitle(stringResource(R.string.live_bowling)) }
            items(bowlers, key = { "bowl-${it.id ?: it.name}" }) { BowlerRow(it) }
        }

        val facts = buildList {
            live.partnership?.display?.let { add(partnershipLabel to it) }
            live.lastWicket?.score?.let { add(lastWicketLabel to it) }
        }
        if (facts.isNotEmpty()) {
            item(key = "facts") {
                Panel {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        facts.forEach { (label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(label, style = OverlineLabel, color = NightTextTertiary)
                                Text(value, style = ScoreNumeral, color = NightTextPrimary)
                            }
                        }
                    }
                }
            }
        }

        if (live.recentPerformance.isNotEmpty()) {
            item(key = "perf") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    live.recentPerformance.forEach { performance ->
                        val value = listOfNotNull(
                            performance.runs?.let { "$it runs" },
                            performance.wickets?.let { "$it wkts" },
                        ).joinToString(" · ")
                        Column(
                            Modifier
                                .background(NightSurface, RoundedCornerShape(10.dp))
                                .border(1.dp, NightHairline, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = performance.label.orEmpty(),
                                style = OverlineLabel,
                                color = NightTextTertiary,
                            )
                            Text(value, style = ScoreNumeral, color = NightTextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentBalls(balls: List<String>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.live_this_over), style = OverlineLabel, color = NightTextTertiary)
        balls.forEach { ball ->
            val accent = ballAccent(ball)
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(accent.copy(alpha = 0.14f), CircleShape)
                    .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(ball, style = ScoreNumeralSmall, color = accent, maxLines = 1)
            }
        }
    }
}

private fun ballAccent(ball: String): Color = when (ball.uppercase()) {
    "W" -> NightLive
    "4" -> NightFormatOdi
    "6" -> NightFormatTest
    "WD", "NB", "LB", "B" -> NightFormatT20
    else -> NightTextSecondary
}

@Composable
private fun BatterRow(batsman: Batsman) {
    Panel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (batsman.isStriker) {
                Box(
                    Modifier
                        .size(5.dp)
                        .background(NightSignal, CircleShape)
                )
            }
            Text(
                text = batsman.name.orEmpty(),
                style = BodyMuted.copy(fontSize = 14.sp),
                color = NightTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${batsman.runs ?: 0} (${batsman.balls ?: 0})",
                style = ScoreNumeral,
                color = NightTextPrimary,
            )
            batsman.strikeRate?.let {
                Text(
                    text = String.format(Locale.US, "%.1f", it),
                    style = ScoreNumeralSmall,
                    color = NightTextTertiary,
                )
            }
        }
    }
}

@Composable
private fun BowlerRow(bowler: Bowler) {
    Panel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = bowler.name.orEmpty(),
                style = BodyMuted.copy(fontSize = 14.sp),
                color = NightTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            bowler.overs?.let {
                Text(
                    text = stringResource(R.string.live_overs, it),
                    style = ScoreNumeralSmall,
                    color = NightTextTertiary,
                )
            }
            Text(
                text = "${bowler.runs ?: 0}/${bowler.wickets ?: 0}",
                style = ScoreNumeral,
                color = NightTextPrimary,
            )
            bowler.economy?.let {
                Text(
                    text = String.format(Locale.US, "%.2f", it),
                    style = ScoreNumeralSmall,
                    color = NightTextTertiary,
                )
            }
        }
    }
}

@Composable
private fun NoLiveBlock(match: MatchV2) {
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (match.isUpcoming) {
                    stringResource(R.string.live_not_started)
                } else {
                    stringResource(R.string.live_no_data)
                },
                style = OverlineLabel,
                color = NightTextTertiary,
            )
            Text(
                text = (if (match.isUpcoming) match.startTimeText else match.status).orEmpty(),
                style = BodyMuted,
                color = NightTextSecondary,
            )
        }
    }
}

/** The verdict is in the hero; after the match the award is the thing worth showing. */
@Composable
private fun AwardCard(player: PlayerAward) {
    val initials = remember(player.name) {
        player.name.orEmpty().split(' ')
            .mapNotNull { word -> word.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
    }
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.live_award), style = OverlineLabel, color = NightSignal)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(NightSurfaceRaised),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(initials, style = ScoreNumeralSmall, color = NightTextSecondary)
                    player.faceImageUrl?.let { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = player.name.orEmpty(),
                        style = BodyMuted.copy(fontSize = 15.sp),
                        color = NightTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(player.batting, player.bowling).joinToString("   "),
                        style = ScoreNumeral,
                        color = NightTextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchInfo(match: MatchV2) {
    val toss = match.toss
    val venue = match.venue
    if (toss == null && venue == null) return
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            toss?.let {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.live_toss), style = OverlineLabel, color = NightTextTertiary)
                    Text(
                        text = listOfNotNull(it.winnerTeamShortName, it.decisionText)
                            .joinToString("  ·  "),
                        style = ScoreNumeralSmall,
                        color = NightTextSecondary,
                    )
                }
            }
            venue?.short?.takeIf { it.isNotBlank() }?.let {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.live_venue), style = OverlineLabel, color = NightTextTertiary)
                    Text(
                        text = it,
                        style = ScoreNumeralSmall,
                        color = NightTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun TabTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = OverlineLabel,
        color = NightTextTertiary,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
internal fun Panel(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(NightSurface, RoundedCornerShape(12.dp))
            .border(1.dp, NightHairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        content()
    }
}
