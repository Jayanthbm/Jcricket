@file:OptIn(com.google.android.horologist.annotations.ExperimentalHorologistApi::class)
package com.jayanth.jcricket.wear.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.google.android.horologist.compose.layout.AppScaffold
import com.google.android.horologist.compose.layout.ScreenScaffold
import com.google.android.horologist.compose.layout.rememberColumnState
import com.google.android.horologist.compose.layout.ScalingLazyColumn
import com.jayanth.jcricket.data.model.v2.MatchV2
import com.jayanth.jcricket.data.model.v2.ScorecardData
import com.jayanth.jcricket.wear.ui.theme.BgDark
import com.jayanth.jcricket.wear.ui.theme.CardBgDark
import com.jayanth.jcricket.wear.ui.theme.FormatOdiColor
import com.jayanth.jcricket.wear.ui.theme.FormatT20Color
import com.jayanth.jcricket.wear.ui.theme.FormatTestColor
import com.jayanth.jcricket.wear.ui.theme.LiveColor
import com.jayanth.jcricket.wear.ui.theme.ResultColor
import com.jayanth.jcricket.wear.ui.theme.TextPrimaryDark
import com.jayanth.jcricket.wear.ui.theme.TextSecondaryDark
import com.jayanth.jcricket.wear.ui.theme.UpcomingColor
import com.jayanth.jcricket.wear.ui.viewmodel.WearMatchViewModel
import com.jayanth.jcricket.wear.ui.viewmodel.WearUiState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
fun WearHomeScreen(viewModel: WearMatchViewModel, modifier: Modifier = Modifier) {
    val selectedMatch by viewModel.selectedMatch.collectAsState()
    val matchDetails by viewModel.matchDetails.collectAsState()
    val detailsLoading by viewModel.detailsLoading.collectAsState()
    val scorecard by viewModel.scorecard.collectAsState()
    val scorecardLoading by viewModel.scorecardLoading.collectAsState()
    val isAmbient by viewModel.isAmbient.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.setPollingActive(true)
            else if (event == Lifecycle.Event.ON_PAUSE) viewModel.setPollingActive(false)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AppScaffold {
        if (selectedMatch != null) {
            WearMatchDetailsScreen(
                match = selectedMatch!!,
                details = matchDetails,
                isLoading = detailsLoading,
                scorecard = scorecard,
                scorecardLoading = scorecardLoading,
                isAmbient = isAmbient,
                onBack = { viewModel.selectMatch(null) },
                onLoadScorecard = { viewModel.loadScorecard() },
            )
        } else {
            WearMatchListScreen(viewModel = viewModel, isAmbient = isAmbient, onMatchClick = { viewModel.selectMatch(it) })
        }
    }
}

@Composable
fun WearMatchListScreen(viewModel: WearMatchViewModel, isAmbient: Boolean, onMatchClick: (MatchV2) -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val columnState = rememberColumnState()

    ScreenScaffold(scrollState = columnState, timeText = { if (!isAmbient) TimeText() }) {
        ScalingLazyColumn(columnState = columnState, modifier = Modifier.fillMaxSize()) {
            item {
                Text("Live Scores", style = MaterialTheme.typography.title3, fontWeight = FontWeight.Bold,
                    color = TextPrimaryDark, modifier = Modifier.padding(bottom = 8.dp))
            }
            when (val state = uiState) {
                is WearUiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                        if (isAmbient) Text("Loading...", color = TextSecondaryDark, fontSize = 12.sp)
                        else CircularProgressIndicator(indicatorColor = UpcomingColor)
                    }
                }
                is WearUiState.Success -> {
                    if (state.matches.isEmpty()) item { Text("No active matches", color = TextSecondaryDark, fontSize = 12.sp, modifier = Modifier.padding(vertical = 12.dp)) }
                    else items(state.matches.size) { idx ->
                        val m = state.matches[idx]
                        WearMatchCard(match = m, isAmbient = isAmbient, onClick = { onMatchClick(m) }, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
                is WearUiState.Error -> item {
                    Text("Error: ${state.message}", color = LiveColor, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
            if (!isAmbient) item {
                androidx.wear.compose.material.Chip(
                    onClick = { viewModel.fetchMatches(isRefresh = true) },
                    colors = androidx.wear.compose.material.ChipDefaults.secondaryChipColors(backgroundColor = CardBgDark, contentColor = TextPrimaryDark),
                    label = { Text(if (isRefreshing) "Refreshing..." else "Refresh", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(0.8f)
                )
            }
        }
    }
}

@Composable
fun WearMatchCard(match: MatchV2, isAmbient: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val formatColor = if (isAmbient) TextSecondaryDark else when (match.format?.uppercase()) {
        "T20" -> FormatT20Color; "ODI" -> FormatOdiColor; "TEST" -> FormatTestColor; else -> UpcomingColor
    }
    val isLive = match.isLive
    val statusColor = if (isAmbient) TextSecondaryDark else if (isLive) LiveColor else TextSecondaryDark

    androidx.wear.compose.material.TitleCard(
        onClick = onClick,
        title = { Text("${match.teams.getOrNull(0)?.shortName ?: ""} vs ${match.teams.getOrNull(1)?.shortName ?: ""}", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        time = { Text(match.format ?: "", color = formatColor, fontWeight = FontWeight.Bold, fontSize = 9.sp) },
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            match.teams.forEach { t ->
                val score = t.innings.lastOrNull()?.display ?: t.score
                if (score != null) Text("${t.shortName}: $score", fontSize = 11.sp, color = TextPrimaryDark, fontFamily = FontFamily.Monospace)
            }
            Spacer(Modifier.height(2.dp))
            val statusText = if (match.isUpcoming) (match.startTimeText ?: match.status ?: "") else (match.status ?: "")
            Text(statusText, color = statusColor, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun WearMatchDetailsScreen(
    match: MatchV2,
    details: MatchV2?,
    isLoading: Boolean,
    scorecard: ScorecardData?,
    scorecardLoading: Boolean,
    isAmbient: Boolean,
    onBack: () -> Unit,
    onLoadScorecard: () -> Unit,
) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    var showScorecard by remember { mutableStateOf(false) }

    ScreenScaffold(timeText = { if (!isAmbient) TimeText() }) {
        Column(Modifier.fillMaxSize()) {
            Text("${match.teams.getOrNull(0)?.shortName ?: ""} vs ${match.teams.getOrNull(1)?.shortName ?: ""}",
                style = MaterialTheme.typography.title3, fontWeight = FontWeight.Bold, color = TextPrimaryDark,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp))
            if (showScorecard) WearScorecardPage(scorecard, scorecardLoading, isAmbient, Modifier.weight(1f))
            else WearSummaryPage(match, details, isLoading, isAmbient, Modifier.weight(1f))
            if (!isAmbient) androidx.wear.compose.material.Chip(
                onClick = { showScorecard = !showScorecard; if (showScorecard) onLoadScorecard() },
                colors = androidx.wear.compose.material.ChipDefaults.secondaryChipColors(backgroundColor = CardBgDark, contentColor = TextPrimaryDark),
                label = { Text(if (showScorecard) "Hide scorecard" else "Scorecard", fontSize = 12.sp) },
                modifier = Modifier.fillMaxWidth(0.8f).padding(top = 4.dp)
            )
            if (!isAmbient) androidx.wear.compose.material.Chip(
                onClick = onBack,
                colors = androidx.wear.compose.material.ChipDefaults.secondaryChipColors(backgroundColor = CardBgDark, contentColor = TextPrimaryDark),
                label = { Text("Back", fontSize = 12.sp) },
                modifier = Modifier.fillMaxWidth(0.8f).padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun WearSummaryPage(match: MatchV2, details: MatchV2?, isLoading: Boolean, isAmbient: Boolean, modifier: Modifier = Modifier) {
    val live = details?.live
    ScalingLazyColumn(columnState = rememberColumnState(), modifier = modifier) {
        if (isLoading && details == null) item {
            Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                if (isAmbient) Text("Loading...", color = TextSecondaryDark, fontSize = 12.sp)
                else CircularProgressIndicator(indicatorColor = UpcomingColor)
            }
        }
        if (live != null) {
            item {
                androidx.wear.compose.material.Card(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        live.battingTeam?.shortName?.let { Text(it.uppercase(), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = if (isAmbient) TextPrimaryDark else UpcomingColor) }
                        Text(live.score?.display ?: "", fontWeight = FontWeight.Black, fontSize = 18.sp, color = TextPrimaryDark)
                        Text("Overs: ${live.score?.overs ?: "-"}", fontSize = 11.sp, color = TextSecondaryDark, fontFamily = FontFamily.Monospace)
                    }
                }
            }
            if (live.score?.runRate != null || live.target?.requiredRunRate != null) item {
                androidx.wear.compose.material.Card(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        live.score?.runRate?.let { rr -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("CRR:", fontSize = 10.sp, color = TextSecondaryDark); Text(String.format(java.util.Locale.US, "%.2f", rr), fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace) } }
                        live.target?.requiredRunRate?.let { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("RRR:", fontSize = 10.sp, color = TextSecondaryDark); Text(String.format(java.util.Locale.US, "%.2f", it), fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace) } }
                    }
                }
            }
            val striker = live.batsmen?.striker; val nonStriker = live.batsmen?.nonStriker
            val bowler = live.bowlers?.striker; val bowlerNon = live.bowlers?.nonStriker
            if (striker != null || nonStriker != null || bowler != null || bowlerNon != null) item {
                androidx.wear.compose.material.Card(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (striker != null && !striker.name.isNullOrBlank()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${striker.name}*", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${striker.runs ?: 0} (${striker.balls ?: 0})", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = TextPrimaryDark)
                        }
                        if (nonStriker != null && !nonStriker.name.isNullOrBlank()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(nonStriker.name ?: "", fontSize = 10.sp, color = TextSecondaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${nonStriker.runs ?: 0} (${nonStriker.balls ?: 0})", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextSecondaryDark)
                        }
                        if (bowler != null && !bowler.name.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${bowler.name}*", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text("${bowler.wickets ?: 0}-${bowler.runs ?: 0} (${bowler.overs ?: "-"})", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextPrimaryDark)
                            }
                        }
                        if (bowlerNon != null && !bowlerNon.name.isNullOrBlank()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(bowlerNon.name ?: "", fontSize = 10.sp, color = TextSecondaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${bowlerNon.wickets ?: 0}-${bowlerNon.runs ?: 0} (${bowlerNon.overs ?: "-"})", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextSecondaryDark)
                        }
                    }
                }
            }
            val lastWicket = live?.lastWicket
            if (lastWicket?.text != null) item {
                androidx.wear.compose.material.Card(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Text(lastWicket.text ?: "", fontSize = 10.sp, color = TextSecondaryDark, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            val target = live?.target
            if (target != null) item {
                androidx.wear.compose.material.Card(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("TARGET ${target.runs ?: ""}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = UpcomingColor)
                        target.runsNeeded?.let { Text("Need $it from ${target.ballsRemaining ?: 0} balls", fontSize = 10.sp, color = TextPrimaryDark) }
                    }
                }
            }
            if (live?.recentBalls?.isNotEmpty() == true) item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    live.recentBalls.takeLast(5).forEach { b ->
                        val (bg, fg) = if (b.lowercase().contains("w")) Pair(LiveColor, TextPrimaryDark) else if (b.contains("4")) Pair(FormatOdiColor, TextPrimaryDark) else if (b.contains("6")) Pair(FormatTestColor, TextPrimaryDark) else Pair(CardBgDark, TextPrimaryDark)
                        Box(Modifier.padding(2.dp).size(20.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
                            Text(b, color = fg, fontSize = 8.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        } else if (details != null) {
            if (details.inningsSummary.isNotEmpty()) item {
                androidx.wear.compose.material.Card(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("RESULT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        details.inningsSummary.forEach { inn ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(inn.team?.name ?: "", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimaryDark)
                                Text("${inn.score?.runs ?: 0}/${inn.score?.wickets ?: 0} (${inn.score?.overs ?: "-"})", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = TextPrimaryDark)
                            }
                        }
                        details.result?.text?.let { Text(it, fontSize = 10.sp, color = TextSecondaryDark, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                    }
                }
            } else item {
                androidx.wear.compose.material.Card(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(match.series?.name ?: "", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (isAmbient) TextPrimaryDark else UpcomingColor, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        match.matchDesc?.let { Text(it, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimaryDark, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                        val venueText = listOfNotNull(match.venue?.name, match.venue?.city).filter { it.isNotBlank() }.joinToString(", ")
                        if (venueText.isNotEmpty()) Text(venueText, fontSize = 10.sp, color = TextSecondaryDark, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        match.startTimeText?.let { Text(it, fontSize = 10.sp, color = TextSecondaryDark, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                        match.toss?.let { toss ->
                            val decision = toss.decision
                            if (!toss.winnerTeamName.isNullOrBlank() && !decision.isNullOrBlank())
                                Text("${toss.winnerTeamName} won toss & elected to ${decision.lowercase()}", fontSize = 9.sp, color = TextPrimaryDark, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
            item {
                val statusText = if (match.isUpcoming && match.startTimeText != null) match.startTimeText else match.status
                Text(statusText ?: "", color = if (match.isLive) LiveColor else ResultColor, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
        if (isLoading && details == null) item {
            Box(Modifier.fillMaxWidth().height(60.dp), contentAlignment = Alignment.Center) {
                if (isAmbient) Text("Loading...", color = TextSecondaryDark, fontSize = 12.sp)
                else CircularProgressIndicator(indicatorColor = UpcomingColor)
            }
        }
    }
}

@Composable
fun WearScorecardPage(scorecard: ScorecardData?, loading: Boolean, isAmbient: Boolean, modifier: Modifier = Modifier) {
    if (loading && scorecard == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (isAmbient) Text("Loading...", color = TextSecondaryDark, fontSize = 12.sp)
            else CircularProgressIndicator(indicatorColor = UpcomingColor)
        }
        return
    }
    val innings = scorecard?.innings ?: emptyList()
    if (innings.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No scorecard", color = TextSecondaryDark, fontSize = 12.sp)
        }
        return
    }
    ScalingLazyColumn(columnState = rememberColumnState(), modifier = modifier) {
        innings.forEach { inn ->
            item {
                Text("${inn.battingTeam?.shortName ?: ""} ${inn.score?.display ?: ""}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextPrimaryDark, modifier = Modifier.padding(top = 6.dp))
            }
            item {
                Text("BATTING", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, modifier = Modifier.padding(top = 4.dp))
            }
            inn.batting.forEach { b ->
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(b.name ?: "", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimaryDark, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(b.dismissalText ?: "", fontSize = 8.sp, color = TextSecondaryDark, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Text("${b.runs ?: 0}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextPrimaryDark)
                        Text("${b.balls ?: 0}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextSecondaryDark)
                        Text(if (b.strikeRate != null) String.format(java.util.Locale.US, "%.0f", b.strikeRate) else "-", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextSecondaryDark)
                    }
                }
            }
            if (inn.didNotBat.isNotEmpty()) item {
                Text("Did not bat: ${inn.didNotBat.mapNotNull { it.name }.joinToString(", ")}", fontSize = 9.sp, color = TextSecondaryDark, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            val extras = inn.extras
            extras?.text?.let { t -> item { Text("Extras: $t (${extras.total ?: 0})", fontSize = 9.sp, color = TextSecondaryDark) } }
            item { Text("Total: ${inn.score?.display ?: "-"}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimaryDark) }
            if (inn.powerplay.isNotEmpty()) item {
                Text("PP: ${inn.powerplay.joinToString(" ") { it.oversText ?: "" }}", fontSize = 9.sp, color = TextSecondaryDark)
            }
            if (inn.fallOfWickets.isNotEmpty()) item {
                Text("FOW: ${inn.fallOfWickets.mapNotNull { it.display }.joinToString(", ")}", fontSize = 9.sp, color = TextSecondaryDark, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            item {
                Text("BOWLING", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, modifier = Modifier.padding(top = 6.dp))
            }
            inn.bowling.forEach { b ->
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(b.name ?: "", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("${b.overs ?: "-"} ${b.wickets ?: 0}-${b.runs ?: 0}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextPrimaryDark)
                    }
                }
            }
        }
    }
}

private fun formatStartDate(timestamp: Long): String {
    if (timestamp <= 0) return ""
    return try {
        val date = java.util.Date(timestamp)
        java.text.SimpleDateFormat("EEE d MMM hh:mm a", java.util.Locale.getDefault()).format(date)
    } catch (e: Exception) { "" }
}
