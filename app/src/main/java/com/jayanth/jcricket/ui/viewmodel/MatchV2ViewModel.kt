package com.jayanth.jcricket.ui.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jayanth.jcricket.R
import com.jayanth.jcricket.data.model.v2.ApiFailure
import com.jayanth.jcricket.data.model.v2.Commentary
import com.jayanth.jcricket.data.model.v2.InningsCard
import com.jayanth.jcricket.data.model.v2.MatchV2
import com.jayanth.jcricket.data.repository.MatchV2Repository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class MatchTab(@StringRes val labelRes: Int) {
    Live(R.string.match_tab_live),
    Scorecard(R.string.match_tab_scorecard),
    Commentary(R.string.match_tab_commentary),
}

/**
 * Tabs that make sense for a match state: a match that has not started has no scorecard, and a
 * finished match has no commentary feed. One tab means no tab bar at all.
 */
fun availableTabs(match: MatchV2?): List<MatchTab> = when {
    match == null -> listOf(MatchTab.Live)
    match.isUpcoming -> listOf(MatchTab.Live)
    match.isComplete -> listOf(MatchTab.Live, MatchTab.Scorecard)
    else -> MatchTab.entries.toList()
}

data class ScorecardUiState(
    val loading: Boolean = false,
    val innings: List<InningsCard> = emptyList(),
    val loadedInningsId: Int? = null,
    val error: String? = null,
)

data class CommentaryUiState(
    val loading: Boolean = false,
    val commentary: Commentary? = null,
    val error: String? = null,
)

data class MatchDetailsUiState(
    val loading: Boolean = true,
    val match: MatchV2? = null,
    /** Non-terminal failure: cached match stays on screen. */
    val error: String? = null,
    /** The match is gone; nothing to retry. */
    val terminalError: String? = null,
    val tab: MatchTab = MatchTab.Live,
    val refreshing: Boolean = false,
    val scorecard: ScorecardUiState = ScorecardUiState(),
    val commentary: CommentaryUiState = CommentaryUiState(),
)

/**
 * Match screen on v2: hub read once, then `/live` every 10 s while the match is in progress,
 * scorecard on demand per innings, commentary every 10 s while its tab is visible.
 * All polling stops with the screen or when the match completes (design, G7).
 */
class MatchV2ViewModel : ViewModel() {

    private val repository = MatchV2Repository()

    private val _uiState = MutableStateFlow(MatchDetailsUiState())
    val uiState: StateFlow<MatchDetailsUiState> = _uiState.asStateFlow()

    private val _openMatchId = MutableStateFlow<Int?>(null)
    val openMatchId: StateFlow<Int?> = _openMatchId.asStateFlow()

    private var liveJob: Job? = null
    private var commentaryJob: Job? = null
    private var awardJob: Job? = null
    private var visible = false
    private var inFlightLive = false

    fun open(matchId: Int) {
        if (_openMatchId.value == matchId && _uiState.value.match != null) return
        cancelJobs()
        _openMatchId.value = matchId
        _uiState.value = MatchDetailsUiState(loading = true)
        viewModelScope.launch {
            try {
                val match = repository.getMatch(matchId)
                _uiState.update { it.copy(loading = false, match = match, error = null) }
                onMatchUpdated(match)
            } catch (e: ApiFailure) {
                val terminal = e is ApiFailure.NotFound
                _uiState.update {
                    it.copy(
                        loading = false,
                        terminalError = if (terminal) e.message else null,
                        error = if (terminal) null else e.message,
                    )
                }
            }
        }
    }

    fun close() {
        cancelJobs()
        _openMatchId.value = null
        _uiState.value = MatchDetailsUiState(loading = true)
    }

    /** Called from the screen: polling only runs while the screen is visible. */
    fun setVisible(isVisible: Boolean) {
        visible = isVisible
        if (isVisible) {
            startLivePolling()
            val tab = _uiState.value.tab
            if (tab == MatchTab.Commentary && tab in availableTabs(_uiState.value.match)) {
                startCommentaryPolling()
            }
        } else {
            cancelJobs()
        }
    }

    fun refresh() {
        val matchId = _openMatchId.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(refreshing = true) }
            try {
                val match = repository.getMatch(matchId)
                _uiState.update { it.copy(match = match, refreshing = false, error = null) }
                onMatchUpdated(match)
            } catch (e: ApiFailure) {
                _uiState.update { it.copy(refreshing = false, error = e.message) }
            }
        }
    }

    fun selectTab(tab: MatchTab) {
        if (tab !in availableTabs(_uiState.value.match)) return
        if (_uiState.value.tab == tab) return
        _uiState.update { it.copy(tab = tab) }
        when (tab) {
            MatchTab.Scorecard -> {
                stopCommentaryPolling()
                ensureScorecard()
            }
            MatchTab.Commentary -> {
                ensureCommentary()
                if (visible) startCommentaryPolling()
            }
            MatchTab.Live -> {
                stopCommentaryPolling()
            }
        }
    }

    fun retryScorecard() = ensureScorecard(force = true)

    fun retryCommentary() {
        _uiState.update { it.copy(commentary = it.commentary.copy(error = null)) }
        viewModelScope.launch { loadCommentary() }
    }

    // ---------------------------------------------------------------------------------------

    private fun onMatchUpdated(match: MatchV2) {
        // A live match can finish while commentary is open; fall back to a tab that still exists.
        if (_uiState.value.tab !in availableTabs(match)) {
            _uiState.update { it.copy(tab = MatchTab.Live) }
            stopCommentaryPolling()
        }
        if (match.isComplete && match.playerOfMatch.isEmpty()) scheduleAwardRead()
        // An upcoming match has no tabs, so its squads come from one commentary read.
        if (match.isUpcoming) ensureCommentary()
        if (_uiState.value.tab == MatchTab.Scorecard) {
            val inningsId = match.live?.inningsId
            if (inningsId != _uiState.value.scorecard.loadedInningsId) ensureScorecard()
        }
        if (match.isLive || match.state == "INNINGS_BREAK") startLivePolling() else stopLivePolling()
    }

    private fun startLivePolling() {
        if (!visible) return
        if (liveJob?.isActive == true) return
        val match = _uiState.value.match ?: return
        if (!(match.isLive || match.state == "INNINGS_BREAK")) return

        liveJob = viewModelScope.launch {
            while (isActive) {
                delay(LIVE_INTERVAL_MS)
                val current = _uiState.value.match ?: break
                if (!(current.isLive || current.state == "INNINGS_BREAK")) break
                if (inFlightLive) continue
                inFlightLive = true
                try {
                    val fresh = repository.getLive(current.id)
                    _uiState.update { it.copy(match = fresh, error = null) }
                    onMatchUpdated(fresh)
                } catch (e: ApiFailure) {
                    _uiState.update { it.copy(error = e.message) }
                } finally {
                    inFlightLive = false
                }
            }
        }
    }

    private fun stopLivePolling() {
        liveJob?.cancel()
        liveJob = null
    }

    private fun ensureScorecard(force: Boolean = false) {
        val state = _uiState.value
        val match = state.match ?: return
        val inningsId = match.live?.inningsId

        if (!force && state.scorecard.innings.isNotEmpty() && state.scorecard.loadedInningsId == inningsId) return

        viewModelScope.launch {
            _uiState.update { it.copy(scorecard = it.scorecard.copy(loading = true, error = null)) }
            try {
                val payload = repository.getScorecard(match.id)
                _uiState.update {
                    it.copy(
                        scorecard = ScorecardUiState(
                            loading = false,
                            innings = payload.innings,
                            loadedInningsId = inningsId,
                        )
                    )
                }
            } catch (e: ApiFailure) {
                _uiState.update {
                    it.copy(scorecard = it.scorecard.copy(loading = false, error = e.message))
                }
            }
        }
    }

    private fun ensureCommentary() {
        val state = _uiState.value
        if (state.commentary.commentary != null || state.commentary.loading) return
        viewModelScope.launch { loadCommentary() }
    }

    private suspend fun loadCommentary() {
        val match = _uiState.value.match ?: return
        _uiState.update { it.copy(commentary = it.commentary.copy(loading = true, error = null)) }
        try {
            val commentary = repository.getCommentary(match.id)
            _uiState.update { it.copy(commentary = CommentaryUiState(commentary = commentary)) }
        } catch (e: ApiFailure) {
            _uiState.update {
                it.copy(commentary = it.commentary.copy(loading = false, error = e.message))
            }
        }
    }

    private fun startCommentaryPolling() {
        if (commentaryJob?.isActive == true) return
        commentaryJob = viewModelScope.launch {
            while (isActive) {
                delay(COMMENTARY_INTERVAL_MS)
                val state = _uiState.value
                val match = state.match ?: break
                if (state.tab != MatchTab.Commentary) break
                if (!(match.isLive || match.state == "INNINGS_BREAK")) break
                loadCommentary()
            }
        }
    }

    private fun stopCommentaryPolling() {
        commentaryJob?.cancel()
        commentaryJob = null
    }

    /** Award can lag the final ball by a minute; one delayed hub read, no loop. */
    private fun scheduleAwardRead() {
        if (awardJob?.isActive == true) return
        val matchId = _openMatchId.value ?: return
        awardJob = viewModelScope.launch {
            delay(AWARD_DELAY_MS)
            try {
                val fresh = repository.getMatch(matchId)
                _uiState.update { it.copy(match = fresh) }
            } catch (e: ApiFailure) {
                // Nothing to do; the award simply is not there.
            }
        }
    }

    private fun cancelJobs() {
        stopLivePolling()
        stopCommentaryPolling()
        awardJob?.cancel()
        awardJob = null
    }

    override fun onCleared() {
        super.onCleared()
        cancelJobs()
    }

    private companion object {
        const val LIVE_INTERVAL_MS = 10_000L
        const val COMMENTARY_INTERVAL_MS = 10_000L
        const val AWARD_DELAY_MS = 60_000L
    }
}
