package com.omni.feature.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omni.core.model.DeviceInfo
import com.omni.domain.DeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DeviceUiState {
    data object Loading : DeviceUiState
    data class Loaded(val device: DeviceInfo, val isRefreshing: Boolean = false) : DeviceUiState
    data class Error(val message: String) : DeviceUiState
}

@HiltViewModel
class DeviceViewModel @Inject constructor(
    private val deviceRepository: DeviceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<DeviceUiState>(DeviceUiState.Loading)
    val uiState: StateFlow<DeviceUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun refresh() {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val current = _uiState.value
            if (current is DeviceUiState.Loaded) {
                _uiState.value = current.copy(isRefreshing = true)
            }
            try {
                val device = deviceRepository.getDeviceInfo()
                _uiState.value = DeviceUiState.Loaded(device = device)
            } catch (e: Exception) {
                val state = _uiState.value
                _uiState.value = if (state is DeviceUiState.Loaded) {
                    state.copy(isRefreshing = false)
                } else {
                    DeviceUiState.Error(e.message ?: "Could not read device information")
                }
            }
        }
    }
}
