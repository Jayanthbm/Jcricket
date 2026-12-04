package com.jayanth.jcricket.wear.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jayanth.jcricket.data.model.v2.MatchV2
import com.jayanth.jcricket.data.model.v2.ScorecardData
import com.jayanth.jcricket.data.repository.MatchV2Repository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface WearUiState {
    object Loading : WearUiState
    data class Success(val matches: List<MatchV2>) : WearUiState
    data class Error(val message: String) : WearUiState
}

class WearMatchViewModel : ViewModel() {
    private val repository = MatchV2Repository()

    private val _uiState = MutableStateFlow<WearUiState>(WearUiState.Loading)
    val uiState: StateFlow<WearUiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _selectedMatch = MutableStateFlow<MatchV2?>(null)
    val selectedMatch: StateFlow<MatchV2?> = _selectedMatch.asStateFlow()

    private val _matchDetails = MutableStateFlow<MatchV2?>(null)
    val matchDetails: StateFlow<MatchV2?> = _matchDetails.asStateFlow()

    private val _scorecard = MutableStateFlow<ScorecardData?>(null)
    val scorecard: StateFlow<ScorecardData?> = _scorecard.asStateFlow()

    /** Squad lines for an upcoming match, taken from the commentary INFO entries (same as phone). */
    private val _squads = MutableStateFlow<List<String>>(emptyList())
    val squads: StateFlow<List<String>> = _squads.asStateFlow()

    private val _detailsLoading = MutableStateFlow(false)
    val detailsLoading: StateFlow<Boolean> = _detailsLoading.asStateFlow()

    private val _scorecardLoading = MutableStateFlow(false)
    val scorecardLoading: StateFlow<Boolean> = _scorecardLoading.asStateFlow()

    private val _isAmbient = MutableStateFlow(false)
    val isAmbient: StateFlow<Boolean> = _isAmbient.asStateFlow()

    private var isPollingActive = true
    private var pollingJob: Job? = null
    private var detailsJob: Job? = null

    init {
        fetchMatches()
        startPolling()
    }

    fun fetchMatches(isRefresh: Boolean = false) {
        viewModelScope.launch {
            if (isRefresh) _isRefreshing.value = true else _uiState.value = WearUiState.Loading
            try {
                val matches = repository.getMatches()
                val sorted = matches.sortedWith(compareByDescending<MatchV2> { it.isLive }
                    .thenByDescending { it.isUpcoming }
                    .thenBy { it.startTime ?: "" })
                _uiState.value = WearUiState.Success(sorted)
            } catch (e: Exception) {
                if (!isRefresh) _uiState.value = WearUiState.Error(e.message ?: "Failed to fetch matches")
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun selectMatch(match: MatchV2?) {
        detailsJob?.cancel()
        _selectedMatch.value = match
        _matchDetails.value = null
        _scorecard.value = null
        _squads.value = emptyList()
        if (match == null) return
        if (match.isUpcoming) loadSquads(match.id)
        detailsJob = viewModelScope.launch {
            _detailsLoading.value = true
            try { _matchDetails.value = repository.getMatch(match.id) } catch (e: Exception) { e.printStackTrace() }
            finally { _detailsLoading.value = false }
        }
    }

    private fun loadSquads(matchId: Int) {
        viewModelScope.launch {
            try {
                val lines = repository.getCommentary(matchId)?.entries
                    ?.filter { it.type == "INFO" && !it.text.isNullOrBlank() && it.text != "Squads:" }
                    ?.mapNotNull { it.text }
                    .orEmpty()
                _squads.value = lines
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    fun loadScorecard() {
        val match = _selectedMatch.value ?: return
        if (_scorecard.value != null || _scorecardLoading.value) return
        viewModelScope.launch {
            _scorecardLoading.value = true
            try { _scorecard.value = repository.getScorecard(match.id) } catch (e: Exception) { e.printStackTrace() }
            finally { _scorecardLoading.value = false }
        }
    }

    fun refreshMatchDetails() {
        val match = _selectedMatch.value ?: return
        viewModelScope.launch {
            try { _matchDetails.value = repository.getMatch(match.id) } catch (e: Exception) { e.printStackTrace() }
        }
    }

    fun setAmbientMode(enabled: Boolean) {
        if (_isAmbient.value == enabled) return
        _isAmbient.value = enabled
        if (enabled) { pollingJob?.cancel(); pollingJob = null }
        else if (isPollingActive) startPolling()
    }

    fun setPollingActive(active: Boolean) {
        if (isPollingActive == active) return
        isPollingActive = active
        if (active) { if (!_isAmbient.value) startPolling() } else { pollingJob?.cancel(); pollingJob = null }
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            var failures = 0
            while (true) {
                if (_isAmbient.value) break
                val match = _selectedMatch.value
                if (match == null) {
                    delay(15000L + (failures * 10000L).coerceAtMost(45000L))
                    try { fetchMatches(isRefresh = true); failures = 0 } catch (e: Exception) { failures++ }
                } else {
                    val state = _matchDetails.value?.state?.lowercase() ?: ""
                    val isLive = state == "in progress" || state == "innings break"
                    val delayMs = if (isLive) 10000L + (failures * 5000L).coerceAtMost(20000L) else 30000L
                    delay(delayMs)
                    try {
                        _matchDetails.value = if (isLive) repository.getLive(match.id) else repository.getMatch(match.id)
                        failures = 0
                    } catch (e: Exception) { if (isLive) failures++ }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
        detailsJob?.cancel()
    }
}
