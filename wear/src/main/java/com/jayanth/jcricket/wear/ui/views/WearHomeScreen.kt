@file:OptIn(com.google.android.horologist.annotations.ExperimentalHorologistApi::class)
package com.jayanth.jcricket.wear.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.google.android.horologist.compose.layout.rememberResponsiveColumnState
import com.google.android.horologist.compose.layout.ScalingLazyColumn
import com.jayanth.jcricket.data.model.v2.BattingRow
import com.jayanth.jcricket.data.model.v2.BowlingRow
import com.jayanth.jcricket.data.model.v2.Live
import com.jayanth.jcricket.data.model.v2.MatchV2
import com.jayanth.jcricket.data.model.v2.RecentPerformance
import com.jayanth.jcricket.data.model.v2.TestContext
import com.jayanth.jcricket.data.model.v2.WinProbability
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
    val squads by viewModel.squads.collectAsState()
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
                squads = squads,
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
    val columnState = rememberResponsiveColumnState(
        contentPadding = { PaddingValues(start = 0.dp, end = 0.dp, top = 28.dp, bottom = 6.dp) },
    )

    ScreenScaffold(scrollState = columnState, timeText = { if (!isAmbient) TimeText() }) {
        Box(Modifier.fillMaxSize()) {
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
        if (!isAmbient) Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(34.dp)
                .background(
                    Brush.verticalGradient(
                        0f to BgDark,
                        0.55f to BgDark.copy(alpha = 0.92f),
                        1f to Color.Transparent,
                    )
                )
        )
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
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Text(
                    "${match.teams.getOrNull(0)?.name ?: match.teams.getOrNull(0)?.shortName ?: ""} vs ${match.teams.getOrNull(1)?.name ?: match.teams.getOrNull(1)?.shortName ?: ""}",
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!match.format.isNullOrBlank()) Text(
                    match.format!!.uppercase(),
                    color = formatColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = 6.dp, top = 3.dp),
                )
            }
        },
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            match.teams.forEach { t ->
                val score = t.innings.lastOrNull()?.display ?: t.score
                if (score != null) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        t.name ?: t.shortName ?: "",
                        fontSize = 10.sp,
                        color = TextSecondaryDark,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Text(score, fontSize = 11.sp, color = TextPrimaryDark, fontFamily = FontFamily.Monospace, maxLines = 1)
                }
            }
            Spacer(Modifier.height(2.dp))
            val statusText = if (match.isUpcoming) (match.startTimeText ?: match.status ?: "") else (match.status ?: "")
            val echoesScore = match.isLive && match.teams.any { t ->
                val teamName = t.name ?: t.shortName
                teamName != null && statusText.startsWith(teamName)
            }
            if (statusText.isNotBlank() && !echoesScore) {
                Text(statusText, color = statusColor, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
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
    squads: List<String>,
    isAmbient: Boolean,
    onBack: () -> Unit,
    onLoadScorecard: () -> Unit,
) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    val pageCount = if (match.isUpcoming) 1 else 2
    val pagerState = rememberPagerState(pageCount = { pageCount })

    LaunchedEffect(pagerState.currentPage, pageCount) {
        if (pagerState.currentPage == 1) onLoadScorecard()
    }

    ScreenScaffold(timeText = { if (!isAmbient) TimeText() }) {
        Box(Modifier.fillMaxSize()) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                if (page == 0) WearSummaryPage(match, details, squads, isLoading, isAmbient)
                else WearScorecardPage(scorecard, scorecardLoading, isAmbient)
            }
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().height(36.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to BgDark,
                            0.75f to BgDark,
                            1f to Color.Transparent,
                        )
                    )
            )
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(26.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.3f to BgDark,
                            1f to BgDark,
                        )
                    )
            )
            if (pageCount > 1 && !isAmbient) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 28.dp)
                        .clip(RoundedCornerShape(50))
                        .background(BgDark.copy(alpha = 0.92f))
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(pageCount) { i ->
                        Box(
                            Modifier
                                .size(if (pagerState.currentPage == i) 5.dp else 4.dp)
                                .clip(CircleShape)
                                .background(if (pagerState.currentPage == i) UpcomingColor else TextSecondaryDark.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WearSummaryPage(
    match: MatchV2,
    details: MatchV2?,
    squads: List<String>,
    isLoading: Boolean,
    isAmbient: Boolean,
    modifier: Modifier = Modifier,
) {
    val data = details ?: match
    val live = data.live

    ScalingLazyColumn(
        columnState = rememberResponsiveColumnState(
            contentPadding = { PaddingValues(start = 8.dp, end = 8.dp, top = 52.dp, bottom = 64.dp) },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ),
        modifier = modifier.fillMaxSize(),
    ) {
        if (data.isUpcoming) item { UpcomingHeader(data, isAmbient) }
        else item { ScoreHeader(data, live, isAmbient) }

        data.winProbability?.let { wp -> item { WinProbabilityPanel(wp) } }

        if (live != null) {
            item { CreasePanel(live) }
            if (live.recentBalls.isNotEmpty()) item { ThisOverPanel(live.recentBalls) }
            item { LiveFactsPanel(live) }
            if (live.recentPerformance.isNotEmpty()) item { RecentPerformancePanel(live.recentPerformance) }
            live.test?.let { test -> item { TestPanel(test) } }
        }

        if (data.isComplete || (!data.isUpcoming && live == null)) item { ResultPanel(data) }

        if (data.isUpcoming) item { UpcomingPanel(data, squads) }

        val status = if (data.isUpcoming) null else data.status
        val statusEchoesScore = live != null && data.teams.any { t ->
            val teamName = t.name ?: t.shortName
            teamName != null && status?.startsWith(teamName) == true
        }
        val statusDuplicatesResult = !status.isNullOrBlank() && !data.result?.text.isNullOrBlank() &&
            status.trim().equals(data.result?.text?.trim(), ignoreCase = true)
        if (!status.isNullOrBlank() && !statusEchoesScore && !statusDuplicatesResult) item {
            Text(
                status,
                fontSize = 10.sp,
                color = TextSecondaryDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            )
        }
        if (isLoading && details == null) item {
            Box(Modifier.fillMaxWidth().height(28.dp), contentAlignment = Alignment.Center) {
                if (isAmbient) Text("Loading...", color = TextSecondaryDark, fontSize = 10.sp)
                else CircularProgressIndicator(indicatorColor = UpcomingColor, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ScoreHeader(data: MatchV2, live: Live?, isAmbient: Boolean) {
    val battingId = live?.battingTeam?.id ?: data.teams.firstOrNull { it.isBatting }?.id
    val winnerId = data.result?.winnerTeamId
    val battingTeam = data.teams.firstOrNull { it.id == battingId }
    val meta = buildList {
        live?.score?.runRate?.let { add("CRR ${fmt2(it)}") }
        val target = live?.target
        target?.requiredRunRate?.let { add("RRR ${fmt2(it)}") }
        target?.runs?.let { add("TGT $it") }
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        if (live != null && battingTeam != null) {
            Text(
                "${(battingTeam.name ?: battingTeam.shortName ?: "").uppercase()}  ·  BATTING",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = if (isAmbient) TextPrimaryDark else UpcomingColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                live.score?.display ?: battingTeam.innings.lastOrNull()?.display ?: battingTeam.score ?: "-",
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = TextPrimaryDark,
                maxLines = 1,
            )
            data.teams.filter { it.id != battingTeam.id }.forEach { team ->
                Row(Modifier.fillMaxWidth().padding(top = 1.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (team.name ?: team.shortName ?: "").uppercase(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondaryDark,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        team.innings.lastOrNull()?.display ?: team.score ?: "yet to bat",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TextSecondaryDark,
                        maxLines = 1,
                    )
                }
            }
        } else {
            Column(Modifier.padding(top = 10.dp)) {
            data.teams.forEach { team ->
                val isWinner = winnerId != null && team.id == winnerId
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (team.name ?: team.shortName ?: "").uppercase(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isWinner && !isAmbient) UpcomingColor else TextSecondaryDark,
                        maxLines = 2,
                        modifier = Modifier.width(88.dp),
                    )
                    Text(
                        team.innings.lastOrNull()?.display ?: team.score ?: "yet to bat",
                        fontSize = if ((team.innings.lastOrNull()?.display ?: team.score ?: "").length <= 9) 15.sp else 12.sp,
                        fontWeight = if (isWinner) FontWeight.Black else FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isWinner) TextPrimaryDark else TextSecondaryDark,
                        maxLines = 2,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            }
        }
        if (meta.isNotEmpty()) Text(
            meta.joinToString("   ·   "),
            fontSize = 9.sp,
            color = TextSecondaryDark,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )
    }
}

@Composable
private fun WinProbabilityPanel(probability: WinProbability) {
    val team1 = probability.team1 ?: return
    val team2 = probability.team2 ?: return
    val first = (team1.percent ?: 0).coerceIn(0, 100)
    val second = (team2.percent ?: 0).coerceIn(0, 100)
    if (first == 0 && second == 0) return
    Panel {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${team1.shortName.orEmpty()} $first%", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = UpcomingColor)
            Text("${team2.shortName.orEmpty()} $second%", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark)
        }
        Row(Modifier.fillMaxWidth().padding(top = 3.dp)) {
            Box(Modifier.weight(first.coerceAtLeast(1).toFloat()).height(4.dp).background(UpcomingColor))
            Box(Modifier.weight(second.coerceAtLeast(1).toFloat()).height(4.dp).background(TextSecondaryDark.copy(alpha = 0.25f)))
        }
    }
}

@Composable
private fun CreasePanel(live: Live) {
    val bats = listOfNotNull(live.batsmen?.striker, live.batsmen?.nonStriker)
    val bowls = listOfNotNull(live.bowlers?.striker, live.bowlers?.nonStriker)
    if (bats.isEmpty() && bowls.isEmpty()) return
    Panel {
        if (bats.isNotEmpty()) {
            SectionLabel("AT THE CREASE")
            bats.forEach { b ->
                Column(Modifier.fillMaxWidth().padding(top = 3.dp)) {
                    Text(
                        (if (b.isStriker) "${b.name} *" else b.name ?: ""),
                        fontSize = 11.sp,
                        fontWeight = if (b.isStriker) FontWeight.Bold else FontWeight.Normal,
                        color = TextPrimaryDark,
                        maxLines = 2,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "${b.runs ?: 0} (${b.balls ?: 0})",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextPrimaryDark,
                        )
                        Text(
                            "SR ${b.strikeRate?.let { fmt1(it) } ?: "-"}",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextSecondaryDark,
                        )
                    }
                }
            }
        }
        if (bowls.isNotEmpty()) {
            if (bats.isNotEmpty()) Spacer(Modifier.height(5.dp))
            SectionLabel("BOWLING")
            bowls.forEach { b ->
                Column(Modifier.fillMaxWidth().padding(top = 3.dp)) {
                    Text(
                        (if (b.isStriker) "${b.name} *" else b.name ?: ""),
                        fontSize = 11.sp,
                        fontWeight = if (b.isStriker) FontWeight.Bold else FontWeight.Normal,
                        color = TextPrimaryDark,
                        maxLines = 2,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "${b.overs ?: "-"}-${b.maidens ?: 0}-${b.runs ?: 0}-${b.wickets ?: 0}",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextPrimaryDark,
                        )
                        Text(
                            "econ ${b.economy?.let { fmt2(it) } ?: "-"}",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextSecondaryDark,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThisOverPanel(balls: List<String>) {
    Panel {
        SectionLabel("THIS OVER")
        Row(
            Modifier.fillMaxWidth().padding(top = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            balls.take(6).forEach { ball ->
                val accent = ballColor(ball)
                Box(
                    Modifier.size(20.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(ball, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
                }
            }
            if (balls.size > 6) Text("+${balls.size - 6}", fontSize = 9.sp, color = TextSecondaryDark)
        }
    }
}

private fun ballColor(ball: String): Color = when (ball.uppercase()) {
    "W" -> LiveColor
    "4" -> FormatOdiColor
    "6" -> FormatTestColor
    "WD", "NB", "LB", "B" -> FormatT20Color
    else -> TextSecondaryDark
}

@Composable
private fun LiveFactsPanel(live: Live) {
    val target = live.target
    val rows = buildList {
        live.partnership?.display?.let { add("P'SHIP" to it) }
        live.lastWicket?.score?.let { add("LAST WKT" to it) }
        target?.runsNeeded?.let { add("NEED" to "$it off ${target.ballsRemaining ?: 0}") }
    }
    val lastWicketText = live.lastWicket?.text
    if (rows.isEmpty() && lastWicketText.isNullOrBlank()) return
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            rows.forEach { (label, value) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark)
                    Text(value, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextPrimaryDark)
                }
            }
            if (!lastWicketText.isNullOrBlank()) {
                Text(lastWicketText, fontSize = 10.sp, color = TextSecondaryDark, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
private fun RecentPerformancePanel(performance: List<RecentPerformance>) {
    Panel {
        SectionLabel("RECENT")
        Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            performance.take(3).forEach { p ->
                Column(Modifier.weight(1f)) {
                    Text(p.label ?: "", fontSize = 9.sp, color = TextSecondaryDark, maxLines = 1)
                    Text(
                        listOfNotNull(p.runs?.let { "$it runs" }, p.wickets?.let { "$it wkts" }).joinToString(" · "),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun TestPanel(test: TestContext) {
    Panel {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            test.day?.let { Fact("DAY", "$it") }
            test.inningsNumber?.let { Fact("INN", "$it") }
            test.leadRuns?.let { Fact("LEAD", "$it") }
            test.trailRuns?.let { Fact("TRAIL", "$it") }
            test.target?.let { Fact("TGT", "$it") }
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = FormatT20Color)
        Text(value, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextPrimaryDark)
    }
}

@Composable
private fun ResultPanel(data: MatchV2) {
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            data.result?.text?.let { Text(it, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ResultColor) }
            data.playerOfMatch.firstOrNull()?.let { p ->
                val figures = listOfNotNull(p.batting?.let { "bat $it" }, p.bowling?.let { "bowl $it" }).joinToString("  ·  ")
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("POTM", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = FormatT20Color, modifier = Modifier.width(36.dp))
                        Text(p.name ?: "", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextPrimaryDark, lineHeight = 13.sp, maxLines = 2, modifier = Modifier.weight(1f))
                    }
                    if (figures.isNotEmpty()) Text(figures, fontSize = 9.sp, color = TextSecondaryDark, lineHeight = 12.sp, modifier = Modifier.padding(start = 36.dp))
                }
            }
            data.toss?.let { toss ->
                val decision = toss.decision
                if (!toss.winnerTeamName.isNullOrBlank() && !decision.isNullOrBlank()) {
                    Text("${toss.winnerTeamName} won the toss, elected to ${decision.lowercase()}", fontSize = 9.sp, lineHeight = 12.sp, color = TextSecondaryDark)
                }
            }
            val venue = listOfNotNull(data.venue?.name, data.venue?.city).filter { it.isNotBlank() }.joinToString(", ")
            if (venue.isNotEmpty()) Text(venue, fontSize = 9.sp, lineHeight = 12.sp, color = TextSecondaryDark)
            data.series?.name?.let { Text(it, fontSize = 9.sp, lineHeight = 12.sp, color = TextSecondaryDark) }
        }
    }
}

@Composable
private fun UpcomingHeader(data: MatchV2, isAmbient: Boolean) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            data.teams.joinToString("  vs  ") { it.name ?: it.shortName ?: "" },
            fontSize = 13.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Black,
            color = TextPrimaryDark,
            textAlign = TextAlign.Center,
            maxLines = 3,
        )
        data.startTimeText?.let {
            Text(it, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isAmbient) TextPrimaryDark else UpcomingColor, textAlign = TextAlign.Center)
        }
        val sub = listOfNotNull(data.formatLabel ?: data.format, data.matchDesc).joinToString(" · ")
        if (sub.isNotEmpty()) Text(sub, fontSize = 9.sp, color = TextSecondaryDark, textAlign = TextAlign.Center)
    }
}

@Composable
private fun UpcomingPanel(data: MatchV2, squads: List<String>) {
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            data.series?.name?.let { Text(it, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = FormatOdiColor) }
            val venue = listOfNotNull(data.venue?.name, data.venue?.city).filter { it.isNotBlank() }.joinToString(", ")
            if (venue.isNotEmpty()) Text(venue, fontSize = 10.sp, color = TextSecondaryDark)
            data.toss?.let { toss ->
                val decision = toss.decision
                if (!toss.winnerTeamName.isNullOrBlank() && !decision.isNullOrBlank()) {
                    Text("${toss.winnerTeamName} won the toss, elected to ${decision.lowercase()}", fontSize = 9.sp, color = TextSecondaryDark)
                }
            }
            if (squads.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                SectionLabel("SQUADS")
                squads.forEach { line ->
                    val idx = line.indexOf(" Squad:")
                    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        if (idx > 0) {
                            Text(
                                line.substring(0, idx),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = UpcomingColor,
                            )
                            Text(line.substring(idx + 7).trim(), fontSize = 9.sp, lineHeight = 12.sp, color = TextPrimaryDark)
                        } else {
                            Text(line, fontSize = 9.sp, lineHeight = 12.sp, color = TextPrimaryDark)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WearScorecardPage(scorecard: ScorecardData?, loading: Boolean, isAmbient: Boolean, modifier: Modifier = Modifier) {
    if (loading && scorecard == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (isAmbient) Text("Loading...", color = TextSecondaryDark, fontSize = 10.sp)
            else CircularProgressIndicator(indicatorColor = UpcomingColor, modifier = Modifier.size(20.dp))
        }
        return
    }
    val innings = scorecard?.innings ?: emptyList()
    if (innings.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No scorecard", color = TextSecondaryDark, fontSize = 10.sp)
        }
        return
    }
    ScalingLazyColumn(
        columnState = rememberResponsiveColumnState(
            contentPadding = { PaddingValues(start = 12.dp, end = 12.dp, top = 58.dp, bottom = 64.dp) },
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ),
        modifier = modifier.fillMaxSize(),
    ) {
        innings.forEach { inn ->
            item {
                Column(Modifier.padding(top = 6.dp, bottom = 2.dp)) {
                    Text(
                        (inn.battingTeam?.name ?: inn.battingTeam?.shortName ?: "").uppercase(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isAmbient) TextPrimaryDark else UpcomingColor,
                        maxLines = 1,
                    )
                    Text(
                        inn.score?.display ?: "",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = TextPrimaryDark,
                        maxLines = 1,
                    )
                }
            }
            item { BattingHeader() }
            inn.batting.forEach { b -> item { BattingLine(b) } }

            val extras = inn.extras
            if (!extras?.text.isNullOrBlank()) item {
                Text("Extras ${extras?.total ?: 0} (${extras?.text})", fontSize = 9.sp, color = TextSecondaryDark, modifier = Modifier.padding(top = 2.dp))
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("TOTAL", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark)
                    Text("${inn.score?.runs ?: 0}/${inn.score?.wickets ?: 0}  ${inn.score?.overs ?: ""} ov", fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = TextPrimaryDark)
                }
            }
            if (inn.fallOfWickets.isNotEmpty()) item {
                Text(
                    "FOW " + inn.fallOfWickets.mapNotNull { it.display }.joinToString(", "),
                    fontSize = 9.sp,
                    color = TextSecondaryDark,
                )
            }
            if (inn.powerplay.isNotEmpty()) item {
                Text(
                    "PP " + inn.powerplay.joinToString("  ") { it.oversText ?: "" },
                    fontSize = 9.sp,
                    color = TextSecondaryDark,
                )
            }
            if (inn.didNotBat.isNotEmpty()) item {
                Text(
                    "DNB " + inn.didNotBat.mapNotNull { it.name }.joinToString(", "),
                    fontSize = 9.sp,
                    color = TextSecondaryDark,
                )
            }
            item {
                Text("BOWLING", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, modifier = Modifier.padding(top = 6.dp, bottom = 1.dp))
            }
            item { BowlingHeader() }
            inn.bowling.forEach { b -> item { BowlingLine(b) } }
        }
    }
}

@Composable
private fun BattingHeader() {
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("BATTER", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, modifier = Modifier.weight(1f))
        Text("R", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, modifier = Modifier.width(26.dp), textAlign = TextAlign.End)
        Text("B", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, modifier = Modifier.width(24.dp), textAlign = TextAlign.End)
        Text("SR", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, modifier = Modifier.width(40.dp), textAlign = TextAlign.End)
    }
}

@Composable
private fun BattingLine(b: BattingRow) {
    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(b.name ?: "", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextPrimaryDark, maxLines = 2, modifier = Modifier.weight(1f))
            Text("${b.runs ?: 0}", fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = TextPrimaryDark, maxLines = 1, modifier = Modifier.width(26.dp), textAlign = TextAlign.End)
            Text("${b.balls ?: 0}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextSecondaryDark, maxLines = 1, modifier = Modifier.width(24.dp), textAlign = TextAlign.End)
            Text(b.strikeRate?.let { fmt1(it) } ?: "-", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextSecondaryDark, maxLines = 1, modifier = Modifier.width(40.dp), textAlign = TextAlign.End)
        }
        b.dismissalText?.takeIf { it.isNotBlank() }?.let {
            Text(it, fontSize = 9.sp, lineHeight = 12.sp, color = TextSecondaryDark, maxLines = 3, modifier = Modifier.fillMaxWidth())
        }
        if ((b.fours ?: 0) > 0 || (b.sixes ?: 0) > 0) {
            Text("${b.fours ?: 0}x4 ${b.sixes ?: 0}x6", fontSize = 8.sp, color = TextSecondaryDark, maxLines = 1)
        }
    }
}

@Composable
private fun BowlingHeader() {
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("BOWLER", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, modifier = Modifier.weight(1f))
        Text("O", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, modifier = Modifier.width(30.dp), textAlign = TextAlign.End)
        Text("M", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, modifier = Modifier.width(18.dp), textAlign = TextAlign.End)
        Text("R", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, modifier = Modifier.width(24.dp), textAlign = TextAlign.End)
        Text("W", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark, modifier = Modifier.width(16.dp), textAlign = TextAlign.End)
    }
}

@Composable
private fun BowlingLine(b: BowlingRow) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(b.name ?: "", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextPrimaryDark, maxLines = 2)
            b.economy?.let { Text("econ ${fmt2(it)}", fontSize = 9.sp, color = TextSecondaryDark) }
        }
        Text(b.overs ?: "-", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextPrimaryDark, modifier = Modifier.width(30.dp), textAlign = TextAlign.End)
        Text("${b.maidens ?: 0}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextSecondaryDark, modifier = Modifier.width(18.dp), textAlign = TextAlign.End)
        Text("${b.runs ?: 0}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextSecondaryDark, modifier = Modifier.width(24.dp), textAlign = TextAlign.End)
        Text("${b.wickets ?: 0}", fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = TextPrimaryDark, modifier = Modifier.width(16.dp), textAlign = TextAlign.End)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TextSecondaryDark)
}

@Composable
private fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardBgDark)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        content = content,
    )
}

private fun fmt1(value: Double) = String.format(java.util.Locale.US, "%.1f", value)

private fun fmt2(value: Double) = String.format(java.util.Locale.US, "%.2f", value)

private fun formatStartDate(timestamp: Long): String {
    if (timestamp <= 0) return ""
    return try {
        val date = java.util.Date(timestamp)
        java.text.SimpleDateFormat("EEE d MMM hh:mm a", java.util.Locale.getDefault()).format(date)
    } catch (e: Exception) { "" }
}
