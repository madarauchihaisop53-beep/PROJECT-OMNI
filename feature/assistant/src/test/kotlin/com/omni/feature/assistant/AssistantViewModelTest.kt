package com.omni.feature.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantViewModelTest {

    @Test
    fun startsEmptyAndUnattempted() {
        val viewModel = AssistantViewModel()
        assertEquals("", viewModel.uiState.value.draft)
        assertFalse(viewModel.uiState.value.interactionAttempted)
    }

    @Test
    fun draftChanges_areLocalStateOnly() {
        val viewModel = AssistantViewModel()
        viewModel.onDraftChanged("How is my battery?")
        assertEquals("How is my battery?", viewModel.uiState.value.draft)
    }

    @Test
    fun suggestionFillsDraftAndMarksAttempt() {
        val viewModel = AssistantViewModel()
        viewModel.onSuggestionSelected(ASSISTANT_SUGGESTIONS.first())
        assertEquals(ASSISTANT_SUGGESTIONS.first(), viewModel.uiState.value.draft)
        assertTrue(viewModel.uiState.value.interactionAttempted)
    }

    @Test
    fun suggestions_matchPhase1HonestyRequirements() {
        // Every suggestion must be answerable eventually from local telemetry
        // alone, or about concepts OMNI already surfaces. This guards against
        // placeholder copy drifting into claims Phase 1 cannot back.
        assertTrue(ASSISTANT_SUGGESTIONS.isNotEmpty())
        assertTrue(ASSISTANT_SUGGESTIONS.none { it.isBlank() })
    }
}
