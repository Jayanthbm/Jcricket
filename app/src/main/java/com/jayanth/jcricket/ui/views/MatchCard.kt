package com.jayanth.jcricket.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jayanth.jcricket.data.model.v2.MatchV2
import com.jayanth.jcricket.data.model.v2.TeamCard
import com.jayanth.jcricket.ui.theme.CardTitle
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
import com.jayanth.jcricket.ui.views.components.Fact
import com.jayanth.jcricket.ui.views.components.FactRail
import com.jayanth.jcricket.ui.views.components.FormatPill
import com.jayanth.jcricket.ui.views.components.ScoreText
import com.jayanth.jcricket.ui.views.components.StatePill
import com.jayanth.jcricket.ui.views.components.TeamMark
import java.util.Locale

/**
 * The one live match on the board gets the full card. Everything numbers-wise comes straight from
 * the API: `innings[].display`, `partnership.display`, `lastWicket.score`, and `runRate`.
 */
@Composable
fun LiveHeroCard(
    match: MatchV2,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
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
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatePill(state = match.state, label = match.stateLabel)
            FormatPill(format = match.format, label = match.formatLabel)
            Text(
                text = match.series?.name.orEmpty(),
                style = OverlineLabel,
                color = NightTextTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            match.teams.forEach { team ->
                HeroTeamLine(team = team, isLive = match.isLive)
            }
        }

        val facts = buildList {
            live?.score?.runRate?.let {
                add(Fact("CRR", String.format(Locale.US, "%.2f", it)))
            }
            // Three-up rail at 320dp cannot fit the full word without breaking it mid-word.
            live?.partnership?.display?.let { add(Fact("P'ship", it)) }
            live?.lastWicket?.score?.let { add(Fact("Last wkt", it)) }
        }
        if (facts.isNotEmpty()) {
            FactRail(facts = facts.take(3))
        }

        match.status
            ?.takeIf { it.isNotBlank() && !it.equals(match.stateLabel, ignoreCase = true) }
            ?.let { status ->
            Text(
                text = status,
                style = ScoreNumeral.copy(fontSize = 12.sp),
                color = NightTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HeroTeamLine(team: TeamCard, isLive: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TeamMark(icon = team.icon, shortName = team.shortName, size = 30.dp)
        Text(
            text = team.shortName ?: team.name.orEmpty(),
            style = CardTitle,
            color = if (team.isBatting && isLive) NightSignal else NightTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        ScoreText(
            text = teamDisplay(team),
            style = ScoreCard,
            color = if (team.isBatting && isLive) NightSignal else NightTextPrimary,
        )
    }
}

/**
 * Compact row for upcoming and finished matches. No gradient, no rail — the list stays scannable
 * under the hero.
 */
@Composable
fun MatchRow(
    match: MatchV2,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .background(NightSurface, RoundedCornerShape(12.dp))
            .border(1.dp, NightHairline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .heightIn(min = 44.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FormatPill(format = match.format, label = match.formatLabel)
            Text(
                text = match.matchDesc.orEmpty(),
                style = OverlineLabel,
                color = NightTextTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            StatePill(state = match.state, label = match.stateLabel)
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            match.teams.forEach { team ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TeamMark(icon = team.icon, shortName = team.shortName, size = 20.dp)
                    Text(
                        text = team.shortName ?: team.name.orEmpty(),
                        style = ScoreNumeral,
                        color = NightTextPrimary,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    // A scheduled match has no innings; an em dash beside every team is noise.
                    if (team.innings.isNotEmpty() || team.score != null) {
                        ScoreText(
                            text = teamDisplay(team),
                            style = ScoreNumeral,
                            color = NightTextPrimary,
                        )
                    }
                }
            }
        }

        val footer = when {
            match.isComplete && !match.result?.text.isNullOrBlank() -> match.result?.text
            match.isUpcoming -> match.startTimeText
            else -> match.status
        }
        footer?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                style = OverlineLabel,
                color = NightTextTertiary,
                // Verdicts are two lines in the longest real case (tie + super over).
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** `innings[].display` when an innings exists, else the flattened `score`, never a built string. */
private fun teamDisplay(team: TeamCard): String? =
    team.innings.lastOrNull()?.display ?: team.score
