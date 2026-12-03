package com.jayanth.jcricket.ui.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jayanth.jcricket.R
import com.jayanth.jcricket.data.model.v2.ApiFailure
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
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Home filters. [apiState] is the v2 `state` query value; `All` sends none. */
enum class HomeFilter(@StringRes val labelRes: Int, val apiState: String?) {
    All(R.string.home_filter_all, null),
    Live(R.string.home_filter_live, "LIVE"),
    Upcoming(R.string.home_filter_upcoming, "SCHEDULED"),
    Results(R.string.home_filter_results, "COMPLETE"),
}

data class HomeUiState(
    val loading: Boolean = true,
    val matches: List<MatchV2> = emptyList(),
    /** Local fetch time, `HH:mm`. Not the server's `meta.lastUpdated`. */
    val updatedAt: String? = null,
    val error: String? = null,
    val filter: HomeFilter = HomeFilter.All,
    val refreshing: Boolean = false,
)

/**
 * The featured feed. Fixed 30 s beat while the screen is visible, no backoff, no polling once the
 * screen is gone (design/v2-implementation.md, G7).
 */
class HomeViewModel : ViewModel() {

    private val repository = MatchV2Repository()

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null
    private var inFlight = false

    init {
        load(userInitiated = false)
    }

    fun startPolling() {
        if (pollingJob?.isActive == true) return
        pollingJob = viewModelScope.launch {
            while (isActive) {
                delay(POLL_INTERVAL_MS)
                load(userInitiated = false)
            }
        }
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    fun refresh() = load(userInitiated = true)

    fun selectFilter(filter: HomeFilter) {
        if (filter == _uiState.value.filter) return
        _uiState.update { it.copy(filter = filter, loading = true, matches = emptyList(), error = null) }
        load(userInitiated = false)
    }

    private fun load(userInitiated: Boolean) {
        if (inFlight) return
        inFlight = true
        viewModelScope.launch {
            if (userInitiated) _uiState.update { it.copy(refreshing = true) }
            try {
                val matches = repository.getMatches(state = _uiState.value.filter.apiState)
                _uiState.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        matches = matches,
                        updatedAt = LocalTime.now().format(CLOCK),
                        error = null,
                    )
                }
            } catch (e: ApiFailure) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        // Cached matches stay on screen; only an empty feed becomes terminal.
                        error = e.message ?: "Could not refresh",
                    )
                }
            } finally {
                inFlight = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
    }

    private companion object {
        const val POLL_INTERVAL_MS = 30_000L
        val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
