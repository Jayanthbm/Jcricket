package com.jayanth.jcricket.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.jayanth.jcricket.ui.theme.NightTextSecondary
import com.jayanth.jcricket.ui.theme.NightTextTertiary
import com.jayanth.jcricket.ui.theme.OverlineLabel
import com.jayanth.jcricket.ui.theme.ScoreNumeralSmall
import com.jayanth.jcricket.ui.viewmodel.HomeFilter
import com.jayanth.jcricket.ui.viewmodel.HomeViewModel
import com.jayanth.jcricket.ui.views.components.InlineError
import com.jayanth.jcricket.ui.views.components.SectionHeader
import com.jayanth.jcricket.ui.views.components.SkeletonCard

/**
 * The featured feed. Filters are one constant away from removal — they are still an open design
 * question (mockup Q1).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onMatchClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showFilters: Boolean = true,
) {
    val state by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalView.current.findViewTreeLifecycleOwner()
    val liveSection = stringResource(R.string.home_filter_live)
    val upcomingSection = stringResource(R.string.home_filter_upcoming)
    val resultsSection = stringResource(R.string.home_filter_results)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.startPolling()
                Lifecycle.Event.ON_STOP -> viewModel.stopPolling()
                else -> Unit
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        viewModel.startPolling()
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
            viewModel.stopPolling()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NightCanvas),
    ) {
        HomeHeader(
            liveCount = state.matches.count { it.isLive },
            updatedAt = state.updatedAt,
            onRefresh = viewModel::refresh,
        )

        if (showFilters) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomeFilter.entries.forEach { filter ->
                    FilterChip(
                        label = stringResource(filter.labelRes),
                        selected = state.filter == filter,
                        onClick = { viewModel.selectFilter(filter) },
                    )
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                state.loading && state.matches.isEmpty() -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(4) { SkeletonCard(height = 84.dp) }
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.error?.let { message ->
                        item(key = "error") {
                            InlineError(message = message, onRetry = viewModel::refresh)
                        }
                    }

                    val live = state.matches.filter { it.isLive }
                    val hero = live.firstOrNull()
                    if (hero != null) {
                        item(key = "hero-${hero.id}") {
                            LiveHeroCard(match = hero, onClick = { onMatchClick(hero.id) })
                        }
                    }
                    live.drop(1).takeIf { it.isNotEmpty() }?.let {
                        matchSection(liveSection, it, onMatchClick)
                    }
                    state.matches.filter { it.isUpcoming }.takeIf { it.isNotEmpty() }?.let {
                        matchSection(upcomingSection, it, onMatchClick)
                    }
                    state.matches.filter { it.isComplete }.takeIf { it.isNotEmpty() }?.let {
                        matchSection(resultsSection, it, onMatchClick)
                    }

                    if (state.matches.isEmpty() && state.error == null) {
                        item(key = "empty") { EmptyFeed(filter = state.filter) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    liveCount: Int,
    updatedAt: String?,
    onRefresh: () -> Unit,
) {
    val subtitle = buildList {
        if (liveCount > 0) add(stringResource(R.string.home_live_count, liveCount))
        updatedAt?.let { add(stringResource(R.string.home_updated, it)) }
    }.joinToString("   ·   ").ifBlank { stringResource(R.string.home_fetching) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = NightSignal,
                letterSpacing = (-0.4).sp,
            )
            Text(
                text = subtitle,
                style = OverlineLabel,
                color = NightTextTertiary,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        TextButton(onClick = onRefresh) {
            Text(
                text = stringResource(R.string.home_refresh),
                style = ScoreNumeralSmall,
                color = NightTextSecondary,
            )
        }
    }
}

@Composable
private fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) NightSignal.copy(alpha = 0.14f) else NightSurface)
            .border(
                width = 1.dp,
                color = if (selected) NightSignal.copy(alpha = 0.5f) else NightHairline,
                shape = RoundedCornerShape(999.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = ScoreNumeralSmall,
            color = if (selected) NightSignal else NightTextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyFeed(filter: HomeFilter) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = if (filter == HomeFilter.All) {
                stringResource(R.string.home_empty_all)
            } else {
                stringResource(
                    R.string.home_empty_filter,
                    stringResource(filter.labelRes).lowercase(),
                )
            },
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = NightTextSecondary,
        )
        Text(
            text = stringResource(R.string.home_empty_hint),
            style = OverlineLabel,
            color = NightTextTertiary,
        )
    }
}

private fun LazyListScope.matchSection(
    title: String,
    matches: List<MatchV2>,
    onMatchClick: (Int) -> Unit,
) {
    item(key = "header-$title") { SectionHeader(title) }
    items(matches, key = { "$title-${it.id}" }) { match ->
        MatchRow(match = match, onClick = { onMatchClick(match.id) })
    }
}
