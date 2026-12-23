package com.omni.feature.performance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omni.core.model.MemoryTelemetry
import com.omni.domain.MemoryRepository
import com.omni.domain.SnapshotRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PerformanceUiState {
    data object Loading : PerformanceUiState

    data class Loaded(
        val memory: MemoryTelemetry,
        /** Oldest-first used-memory percentages from persisted history. */
        val historyUsedPercent: List<Float>,
        val isRefreshing: Boolean = false
    ) : PerformanceUiState

    data class Error(val message: String) : PerformanceUiState
}

@HiltViewModel
class PerformanceViewModel @Inject constructor(
    private val memoryRepository: MemoryRepository,
    private val snapshotRepository: SnapshotRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<PerformanceUiState>(PerformanceUiState.Loading)
    val uiState: StateFlow<PerformanceUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun refresh() {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val current = _uiState.value
            if (current is PerformanceUiState.Loaded) {
                _uiState.value = current.copy(isRefreshing = true)
            }
            try {
                val memory = memoryRepository.getMemoryTelemetry()
                val history = snapshotRepository.getSnapshotHistory(limit = 30)
                _uiState.value = PerformanceUiState.Loaded(
                    memory = memory,
                    historyUsedPercent = history
                        .asReversed()
                        .mapNotNull { it.memory.usedPercent.value?.toFloat() }
                )
            } catch (e: Exception) {
                val state = _uiState.value
                _uiState.value = if (state is PerformanceUiState.Loaded) {
                    state.copy(isRefreshing = false)
                } else {
                    PerformanceUiState.Error(e.message ?: "Could not read memory information")
                }
            }
        }
    }
}
