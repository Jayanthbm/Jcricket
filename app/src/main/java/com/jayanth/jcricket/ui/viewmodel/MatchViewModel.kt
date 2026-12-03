package com.jayanth.jcricket.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jayanth.jcricket.data.model.MatchDetailsData
import com.jayanth.jcricket.data.repository.MatchRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Details screen, id-driven. Still on the v1 endpoint until Phase 4 replaces the whole details
 * screen; the list no longer goes through here (that is [HomeViewModel] on v2).
 */
class MatchViewModel : ViewModel() {

    private val repository = MatchRepository()

    private val _selectedMatchId = MutableStateFlow<Int?>(null)
    val selectedMatchId: StateFlow<Int?> = _selectedMatchId.asStateFlow()

    private val _matchDetails = MutableStateFlow<MatchDetailsData?>(null)
    val matchDetails: StateFlow<MatchDetailsData?> = _matchDetails.asStateFlow()

    private val _detailsLoading = MutableStateFlow(false)
    val detailsLoading: StateFlow<Boolean> = _detailsLoading.asStateFlow()

    private val _detailsRefreshing = MutableStateFlow(false)
    val detailsRefreshing: StateFlow<Boolean> = _detailsRefreshing.asStateFlow()

    private var pollingJob: Job? = null

    init {
        startDetailsPolling()
    }

    fun openMatch(matchId: Int) {
        _selectedMatchId.value = matchId
        _matchDetails.value = null
        viewModelScope.launch {
            _detailsLoading.value = true
            try {
                _matchDetails.value = repository.getMatchDetails(matchId)
            } catch (e: Exception) {
                // Screen renders its own error state from a null payload.
            } finally {
                _detailsLoading.value = false
            }
        }
    }

    fun refreshMatchDetails() {
        val matchId = _selectedMatchId.value ?: return
        viewModelScope.launch {
            _detailsRefreshing.value = true
            try {
                _matchDetails.value = repository.getMatchDetails(matchId)
            } catch (e: Exception) {
                // Keep whatever is on screen.
            } finally {
                _detailsRefreshing.value = false
            }
        }
    }

    fun closeMatchDetails() {
        _selectedMatchId.value = null
        _matchDetails.value = null
    }

    private fun startDetailsPolling() {
        pollingJob = viewModelScope.launch {
            while (true) {
                val matchId = _selectedMatchId.value
                if (matchId == null) {
                    delay(IDLE_DELAY_MS)
                    continue
                }

                val state = _matchDetails.value?.state?.lowercase().orEmpty()
                val isLive = state == "in progress" || state == "innings break"
                if (!isLive) {
                    delay(IDLE_DELAY_MS)
                    continue
                }

                delay(LIVE_DELAY_MS)
                // The user may have gone back while we waited.
                if (_selectedMatchId.value != matchId) continue
                try {
                    _matchDetails.value = repository.getMatchDetails(matchId)
                } catch (e: Exception) {
                    // Suppress background errors; the next beat retries.
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
    }

    private companion object {
        const val LIVE_DELAY_MS = 10_000L
        const val IDLE_DELAY_MS = 30_000L
    }
}
