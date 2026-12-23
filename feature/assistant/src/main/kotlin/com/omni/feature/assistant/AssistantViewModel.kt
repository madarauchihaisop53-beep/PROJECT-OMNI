package com.omni.feature.assistant

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class AssistantUiState(
    val draft: String = "",
    /** True once the user tapped a suggestion or attempted to send. */
    val interactionAttempted: Boolean = false
)

val ASSISTANT_SUGGESTIONS: List<String> = listOf(
    "Why is my storage filling up?",
    "Is my battery healthy?",
    "What does memory pressure mean?"
)

/**
 * Phase 1 assistant state holder.
 *
 * There is deliberately no AI provider, network call or answer generation
 * here: the ViewModel only holds the local composer draft so the visual
 * foundation can be exercised without pretending intelligence exists.
 */
@HiltViewModel
class AssistantViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    fun onDraftChanged(text: String) {
        _uiState.update { it.copy(draft = text) }
    }

    fun onSuggestionSelected(suggestion: String) {
        _uiState.update { it.copy(draft = suggestion, interactionAttempted = true) }
    }

    fun onSendAttempted() {
        _uiState.update { it.copy(interactionAttempted = true) }
    }
}
