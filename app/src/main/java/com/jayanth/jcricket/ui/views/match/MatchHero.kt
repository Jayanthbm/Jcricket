package com.jayanth.jcricket.ui.views.match

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jayanth.jcricket.R
import com.jayanth.jcricket.data.model.v2.MatchV2
import com.jayanth.jcricket.data.model.v2.Target
import com.jayanth.jcricket.data.model.v2.TeamCard
import com.jayanth.jcricket.data.model.v2.TestContext
import com.jayanth.jcricket.data.model.v2.WinProbability
import com.jayanth.jcricket.ui.theme.BodyMuted
import com.jayanth.jcricket.ui.theme.CardTitle
import com.jayanth.jcricket.ui.theme.NightCanvas
import com.jayanth.jcricket.ui.theme.NightFormatT20
import com.jayanth.jcricket.ui.theme.NightHairline
import com.jayanth.jcricket.ui.theme.NightSignal
import com.jayanth.jcricket.ui.theme.NightSurface
import com.jayanth.jcricket.ui.theme.NightSurfaceRaised
import com.jayanth.jcricket.ui.theme.NightTextPrimary
import com.jayanth.jcricket.ui.theme.NightTextSecondary
import com.jayanth.jcricket.ui.theme.NightTextTertiary
import com.jayanth.jcricket.ui.theme.OverlineLabel
import com.jayanth.jcricket.ui.theme.ScoreCard
import com.jayanth.jcricket.ui.theme.ScoreNumeral
import com.jayanth.jcricket.ui.theme.ScoreNumeralSmall
import com.jayanth.jcricket.ui.views.components.FormatPill
import com.jayanth.jcricket.ui.views.components.ScoreText
import com.jayanth.jcricket.ui.views.components.TeamMark
import java.util.Locale

/**
 * Score is the hero. Every string here comes from the API (`display`, `status`, `result.text`);
 * target and win probability render their own numeric fields without inventing a narrative.
 */
@Composable
fun MatchHero(
    match: MatchV2,
    modifier: Modifier = Modifier,
    /** INFO entries from `/commentary`; only an upcoming match has something to show here. */
    squadLines: List<String> = emptyList(),
) {
    val live = match.live

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(
                brush = Brush.verticalGradient(listOf(NightSurfaceRaised, NightSurface)),
                shape = RoundedCornerShape(18.dp),
            )
            .border(1.dp, NightHairline, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // State is shown once, in the header above the card.
            FormatPill(format = match.format, label = match.formatLabel)
            // The series is already the header; repeating it here only squeezed it into an ellipsis.
            Text(
                text = match.matchDesc ?: match.series?.name.orEmpty(),
                style = OverlineLabel,
                color = NightTextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            match.teams.forEach { team ->
                TeamLine(team = team, emphasise = match.isLive && team.isBatting)
            }
        }

        match.status?.takeIf { it.isNotBlank() }?.let { status ->
            Text(
                text = status,
                style = BodyMuted,
                color = NightTextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }

        live?.target?.let { TargetBanner(it) }
        match.winProbability?.let { WinProbabilityBar(it) }
        live?.test?.let { TestStrip(it) }

        // No tabs before the first ball, so the match info lives in this card.
        if (match.isUpcoming) {
            match.venue?.short?.takeIf { it.isNotBlank() }?.let { venue ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.live_venue),
                        style = OverlineLabel,
                        color = NightTextTertiary,
                    )
                    Text(
                        text = venue,
                        style = ScoreNumeralSmall,
                        color = NightTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
            }

            if (squadLines.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.upcoming_squads),
                        style = OverlineLabel,
                        color = NightTextTertiary,
                    )
                    squadLines.forEach { line ->
                        Text(
                            text = line,
                            style = BodyMuted.copy(fontSize = 12.sp),
                            color = NightTextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamLine(team: TeamCard, emphasise: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TeamMark(icon = team.icon, shortName = team.shortName, size = 30.dp)
        Text(
            text = team.shortName ?: team.name.orEmpty(),
            style = CardTitle,
            color = if (emphasise) NightSignal else NightTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        // A match that has not started has no innings; skip the score instead of printing a dash.
        if (team.innings.isNotEmpty() || team.score != null) {
            ScoreText(
                text = team.innings.takeIf { it.size > 1 }?.let { team.score } ?: teamDisplay(team),
                style = ScoreCard,
                color = if (emphasise) NightSignal else NightTextPrimary,
                // A Test aggregate ("287/10 & 277/10") needs a second line rather than an ellipsis.
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun TargetBanner(target: Target) {
    // Two rows: numbers on top, the sentence below. A single row collapses at 320dp / 1.3x font.
    val need = listOfNotNull(
        target.runsNeeded?.let { stringResource(R.string.live_need, it) },
        target.ballsRemaining?.let { stringResource(R.string.live_from_balls, it) },
    ).joinToString(" ")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NightSignal.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.live_target),
                    style = OverlineLabel,
                    color = NightTextTertiary,
                    maxLines = 1,
                )
                target.runs?.let {
                    Text(
                        text = "$it",
                        style = ScoreCard.copy(fontSize = 18.sp),
                        color = NightSignal,
                        maxLines = 1,
                    )
                }
            }
            target.requiredRunRate?.let {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.live_rrr),
                        style = OverlineLabel,
                        color = NightTextTertiary,
                        maxLines = 1,
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f", it),
                        style = ScoreNumeral.copy(fontSize = 14.sp),
                        color = NightTextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        if (need.isNotBlank()) {
            Text(
                text = need,
                style = BodyMuted.copy(fontSize = 13.sp),
                color = NightTextPrimary,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun WinProbabilityBar(probability: WinProbability) {
    val team1 = probability.team1 ?: return
    val team2 = probability.team2 ?: return
    val first = (team1.percent ?: 0).coerceIn(0, 100)
    val second = (team2.percent ?: 0).coerceIn(0, 100)
    if (first == 0 && second == 0) return

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${team1.shortName.orEmpty()} ${first}%",
                style = OverlineLabel,
                color = NightTextSecondary,
            )
            Text(
                text = "${second}% ${team2.shortName.orEmpty()}",
                style = OverlineLabel,
                color = NightTextSecondary,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp),
        ) {
            Box(
                Modifier
                    .weight(first.coerceAtLeast(1).toFloat())
                    .height(5.dp)
                    .background(NightSignal, RoundedCornerShape(3.dp))
            )
            Box(
                Modifier
                    .weight(second.coerceAtLeast(1).toFloat())
                    .height(5.dp)
                    .background(NightSurfaceRaised, RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun TestStrip(test: TestContext) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(NightCanvas, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        test.day?.let { Fact(stringResource(R.string.test_day), "$it") }
        test.inningsNumber?.let { Fact(stringResource(R.string.test_innings), "$it") }
        test.leadRuns?.let { Fact(stringResource(R.string.test_lead), "$it") }
        test.trailRuns?.let { Fact(stringResource(R.string.test_trail), "$it") }
        test.target?.let { Fact(stringResource(R.string.test_target), "$it") }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = OverlineLabel, color = NightFormatT20)
        Text(value, style = ScoreNumeral, color = NightTextPrimary)
    }
}

private fun teamDisplay(team: TeamCard): String? =
    team.innings.lastOrNull()?.display ?: team.score
