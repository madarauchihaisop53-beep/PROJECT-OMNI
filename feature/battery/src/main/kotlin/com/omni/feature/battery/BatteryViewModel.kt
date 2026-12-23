package com.omni.feature.battery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omni.core.model.BatteryTelemetry
import com.omni.domain.BatteryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface BatteryUiState {
    data object Loading : BatteryUiState
    data class Loaded(
        val battery: BatteryTelemetry,
        val isRefreshing: Boolean = false
    ) : BatteryUiState
    data class Error(val message: String) : BatteryUiState
}

/**
 * Subscribes to the event-driven battery broadcast Flow for the lifetime of
 * the ViewModel. `collectAsStateWithLifecycle` in the UI pauses collection
 * while the screen is not visible, so no receiver stays registered in the
 * background.
 */
@HiltViewModel
class BatteryViewModel @Inject constructor(
    private val batteryRepository: BatteryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<BatteryUiState>(BatteryUiState.Loading)
    val uiState: StateFlow<BatteryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                batteryRepository.observeBatteryTelemetry().collect { battery ->
                    _uiState.update { current ->
                        BatteryUiState.Loaded(
                            battery = battery,
                            isRefreshing = (current as? BatteryUiState.Loaded)?.isRefreshing ?: false
                        )
                    }
                }
            } catch (e: Exception) {
                if (_uiState.value !is BatteryUiState.Loaded) {
                    _uiState.value = BatteryUiState.Error(
                        e.message ?: "Could not observe battery state"
                    )
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val current = _uiState.value
            if (current is BatteryUiState.Loaded) {
                _uiState.value = current.copy(isRefreshing = true)
            }
            try {
                val battery = batteryRepository.getBatteryTelemetry()
                _uiState.value = BatteryUiState.Loaded(battery = battery)
            } catch (e: Exception) {
                val state = _uiState.value
                _uiState.value = if (state is BatteryUiState.Loaded) {
                    state.copy(isRefreshing = false)
                } else {
                    BatteryUiState.Error(e.message ?: "Could not read battery state")
                }
            }
        }
    }
}
