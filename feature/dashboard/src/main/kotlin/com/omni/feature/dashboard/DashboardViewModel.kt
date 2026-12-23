package com.omni.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omni.core.model.BatteryTelemetry
import com.omni.core.model.TelemetrySnapshot
import com.omni.domain.BatteryRepository
import com.omni.domain.SnapshotRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DashboardUiState {
    data object Loading : DashboardUiState

    data class Loaded(
        val snapshot: TelemetrySnapshot,
        val liveBattery: BatteryTelemetry,
        val isRefreshing: Boolean = false,
        val refreshError: String? = null
    ) : DashboardUiState

    data class Error(val message: String) : DashboardUiState
}

/**
 * Presentation logic for Home.
 *
 * Data comes from two event-driven sources only:
 * - the latest persisted snapshot (Room Flow - updates after each refresh),
 * - live battery broadcasts (`ACTION_BATTERY_CHANGED`, no polling).
 *
 * A fresh snapshot is collected on first launch (when no history exists) and
 * whenever the user taps Refresh. There is no periodic collection.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val snapshotRepository: SnapshotRepository,
    private val batteryRepository: BatteryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<DashboardUiState>(DashboardUiState.Loading)
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                snapshotRepository.observeLatestSnapshot(),
                batteryRepository.observeBatteryTelemetry()
            ) { snapshot, battery -> snapshot to battery }
                .collect { (snapshot, battery) ->
                    if (snapshot != null) {
                        val current = _uiState.value
                        _uiState.value = DashboardUiState.Loaded(
                            snapshot = snapshot,
                            liveBattery = battery,
                            isRefreshing = (current as? DashboardUiState.Loaded)?.isRefreshing ?: false,
                            refreshError = (current as? DashboardUiState.Loaded)?.refreshError
                        )
                    }
                }
        }

        viewModelScope.launch {
            val latest = runCatching { snapshotRepository.observeLatestSnapshot().first() }
                .getOrNull()
            if (latest == null) {
                refreshInternal()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { refreshInternal() }
    }

    private suspend fun refreshInternal() {
        val current = _uiState.value
        if (current is DashboardUiState.Loaded) {
            _uiState.value = current.copy(isRefreshing = true, refreshError = null)
        }
        try {
            // Persisting the new snapshot updates the Room Flow collected
            // above, which republishes Loaded state.
            snapshotRepository.collectAndPersistSnapshot()
        } catch (e: Exception) {
            val state = _uiState.value
            _uiState.value = if (state is DashboardUiState.Loaded) {
                state.copy(
                    isRefreshing = false,
                    refreshError = e.message ?: "Refresh failed"
                )
            } else {
                DashboardUiState.Error(e.message ?: "Could not collect device telemetry")
            }
        } finally {
            val state = _uiState.value
            if (state is DashboardUiState.Loaded && state.isRefreshing) {
                // The combine collector may have overwritten isRefreshing;
                // the persisted snapshot itself proves refresh completed.
                _uiState.value = state.copy(isRefreshing = false)
            }
        }
    }
}
