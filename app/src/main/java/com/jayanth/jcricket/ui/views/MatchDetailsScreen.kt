package com.jayanth.jcricket.ui.views

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import com.jayanth.jcricket.R
import com.jayanth.jcricket.data.model.v2.MatchV2
import com.jayanth.jcricket.ui.theme.NightCanvas
import com.jayanth.jcricket.ui.theme.NightHairline
import com.jayanth.jcricket.ui.theme.NightSignal
import com.jayanth.jcricket.ui.theme.NightSurface
import com.jayanth.jcricket.ui.theme.NightTextPrimary
import com.jayanth.jcricket.ui.theme.NightTextSecondary
import com.jayanth.jcricket.ui.theme.NightTextTertiary
import com.jayanth.jcricket.ui.theme.OverlineLabel
import com.jayanth.jcricket.ui.theme.ScoreNumeralSmall
import com.jayanth.jcricket.ui.viewmodel.MatchTab
import com.jayanth.jcricket.ui.viewmodel.MatchV2ViewModel
import com.jayanth.jcricket.ui.viewmodel.availableTabs
import com.jayanth.jcricket.ui.views.components.InlineError
import com.jayanth.jcricket.ui.views.components.SkeletonCard
import com.jayanth.jcricket.ui.views.components.StatePill
import com.jayanth.jcricket.ui.views.match.CommentaryTab
import com.jayanth.jcricket.ui.views.match.LiveTab
import com.jayanth.jcricket.ui.views.match.MatchHero
import com.jayanth.jcricket.ui.views.match.ScorecardTab

/**
 * Match screen: hub on open, then `/live` every 10 s while the match is running. Polling is owned
 * by [MatchV2ViewModel] and stops when this screen leaves the foreground.
 */
@Composable
fun MatchDetailsScreen(
    viewModel: MatchV2ViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val state by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalView.current.findViewTreeLifecycleOwner()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.setVisible(true)
                Lifecycle.Event.ON_STOP -> viewModel.setVisible(false)
                else -> Unit
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        viewModel.setVisible(true)
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
            viewModel.setVisible(false)
        }
    }

    val liveListState = rememberLazyListState()
    val scorecardListState = rememberLazyListState()
    val commentaryListState = rememberLazyListState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NightCanvas),
    ) {
        DetailHeader(match = state.match, onBack = onBack)

        val match = state.match
        when {
            state.terminalError != null -> TerminalState(
                message = state.terminalError.orEmpty(),
                onBack = onBack,
            )

            match == null && state.loading -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonCard(height = 180.dp)
                SkeletonCard(height = 60.dp)
                SkeletonCard(height = 60.dp)
            }

            match == null -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InlineError(
                    message = state.error ?: stringResource(R.string.match_load_failed),
                    onRetry = viewModel::refresh,
                )
            }

            else -> {
                val hero: @Composable () -> Unit = {
                    MatchHero(
                        match = match,
                        modifier = Modifier.padding(top = 4.dp),
                        squadLines = state.commentary.commentary?.entries
                            ?.filter { it.type == "INFO" && !it.text.isNullOrBlank() && it.text != "Squads:" }
                            ?.mapNotNull { it.text }
                            .orEmpty(),
                    )
                }

                if (match.isUpcoming) {
                    // No tabs before the first ball, and squads make the card tall: scroll instead.
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        hero()
                    }
                } else {
                    hero()

                    val tabs = availableTabs(match)
                    if (tabs.size > 1) {
                        TabBar(tabs = tabs, selected = state.tab, onSelect = viewModel::selectTab)
                    }

                    state.error?.let { message ->
                        InlineError(
                            message = message,
                            onRetry = viewModel::refresh,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                    when (state.tab) {
                        MatchTab.Live -> LiveTab(
                            match = match,
                            listState = liveListState,
                        )

                        MatchTab.Scorecard -> ScorecardTab(
                            innings = state.scorecard.innings,
                            loading = state.scorecard.loading,
                            error = state.scorecard.error,
                            onRetry = viewModel::retryScorecard,
                            listState = scorecardListState,
                        )

                        MatchTab.Commentary -> CommentaryTab(
                            commentary = state.commentary.commentary,
                            loading = state.commentary.loading,
                            error = state.commentary.error,
                            onRetry = viewModel::retryCommentary,
                            listState = commentaryListState,
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun DetailHeader(match: MatchV2?, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BackButton(onBack = onBack)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = match?.series?.name ?: stringResource(R.string.match_title_fallback),
                color = NightTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(match?.matchDesc, match?.venue?.city)
                    .filter { it.isNotBlank() }
                    .joinToString("  ·  "),
                style = OverlineLabel,
                color = NightTextTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        match?.let { StatePill(state = it.state, label = it.stateLabel) }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    val backLabel = stringResource(R.string.match_back)
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(NightSurface)
            .border(1.dp, NightHairline, CircleShape)
            .clickable(onClick = onBack)
            .semantics { contentDescription = backLabel },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "←",
            color = NightTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun TabBar(
    tabs: List<MatchTab>,
    selected: MatchTab,
    onSelect: (MatchTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { tab ->
            val isSelected = tab == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clickable { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(tab.labelRes),
                    style = ScoreNumeralSmall,
                    color = if (isSelected) NightSignal else NightTextSecondary,
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .fillMaxWidth(0.45f)
                        .size(width = 24.dp, height = 2.dp)
                        .background(
                            if (isSelected) NightSignal else NightCanvas,
                            androidx.compose.foundation.shape.RoundedCornerShape(1.dp),
                        )
                )
            }
        }
    }
}

@Composable
private fun TerminalState(message: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = message,
            color = NightTextSecondary,
            fontSize = 15.sp,
        )
        Text(
            text = stringResource(R.string.match_back_to_matches),
            style = ScoreNumeralSmall,
            color = NightSignal,
            modifier = Modifier
                .padding(top = 16.dp)
                .clickable(onClick = onBack),
        )
    }
}
