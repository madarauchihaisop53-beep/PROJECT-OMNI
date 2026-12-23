package com.omni.feature.storage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omni.core.model.StorageTelemetry
import com.omni.domain.StorageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface StorageUiState {
    data object Loading : StorageUiState
    data class Loaded(val storage: StorageTelemetry, val isRefreshing: Boolean = false) : StorageUiState
    data class Error(val message: String) : StorageUiState
}

@HiltViewModel
class StorageViewModel @Inject constructor(
    private val storageRepository: StorageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<StorageUiState>(StorageUiState.Loading)
    val uiState: StateFlow<StorageUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun refresh() {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val current = _uiState.value
            if (current is StorageUiState.Loaded) {
                _uiState.value = current.copy(isRefreshing = true)
            }
            try {
                _uiState.value = StorageUiState.Loaded(storageRepository.getStorageTelemetry())
            } catch (e: Exception) {
                val state = _uiState.value
                _uiState.value = if (state is StorageUiState.Loaded) {
                    state.copy(isRefreshing = false)
                } else {
                    StorageUiState.Error(e.message ?: "Could not read storage information")
                }
            }
        }
    }
}
