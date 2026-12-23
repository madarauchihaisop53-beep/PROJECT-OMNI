package com.omni.feature.assistant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.omni.core.designsystem.GlassCard
import com.omni.core.designsystem.OmniColors
import com.omni.core.designsystem.SectionHeading

/**
 * Phase 1 placeholder for conversational intelligence.
 *
 * This screen deliberately does NOT simulate answers, call a model or send
 * text anywhere. It is the visual/composer foundation for a future phase,
 * labelled as not connected so it can never be mistaken for a working AI.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssistantScreen(viewModel: AssistantViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Assistant",
                style = MaterialTheme.typography.headlineMedium,
                color = OmniColors.OnDarkText
            )
            Text(
                text = "Conversational intelligence — planned for a later phase",
                style = MaterialTheme.typography.bodyMedium,
                color = OmniColors.SecondaryText
            )
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Filled.SmartToy,
                        contentDescription = null,
                        tint = OmniColors.AccentBlue,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Not connected yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = OmniColors.OnDarkText
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Phase 1 builds the local foundation only: device telemetry, validated storage and the interface you see here. No AI provider is connected, nothing you type is sent off this device, and OMNI has no internet permission in this build.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OmniColors.SecondaryText
                        )
                    }
                }
            }
        }

        item {
            Column {
                SectionHeading("Try the composer (local only)")
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ASSISTANT_SUGGESTIONS.forEach { suggestion ->
                        AssistChip(
                            onClick = { viewModel.onSuggestionSelected(suggestion) },
                            label = { Text(suggestion) }
                        )
                    }
                }
                if (state.interactionAttempted) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Suggestions only fill the local draft below. Answers arrive in a future phase, once an on-device-first AI design is ready.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OmniColors.SecondaryText
                    )
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No conversation yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = OmniColors.Silver
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "When the assistant is connected in a later phase, answers will be grounded in the telemetry OMNI collects on this device — and it will say so when it is unsure, instead of inventing numbers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OmniColors.SecondaryText
                )
            }
        }

        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.draft,
                        onValueChange = { viewModel.onDraftChanged(it) },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Ask about your device (Phase 2)") },
                        shape = MaterialTheme.shapes.large
                    )
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { viewModel.onSendAttempted() },
                        enabled = false
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Send,
                            contentDescription = "Send (not available in Phase 1)",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = OmniColors.SecondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Draft stays on this device. Sending is disabled until an assistant is connected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OmniColors.SecondaryText
                    )
                }
            }
        }
    }
}
