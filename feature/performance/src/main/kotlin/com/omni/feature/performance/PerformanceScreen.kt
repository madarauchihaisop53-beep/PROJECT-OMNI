package com.omni.feature.performance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.omni.core.common.ByteFormatter
import com.omni.core.common.PercentFormatter
import com.omni.core.designsystem.AvailabilityNote
import com.omni.core.designsystem.ErrorState
import com.omni.core.designsystem.GlassCard
import com.omni.core.designsystem.InfoRow
import com.omni.core.designsystem.LoadingState
import com.omni.core.designsystem.NoteCard
import com.omni.core.designsystem.OmniColors
import com.omni.core.designsystem.OmniLineChart
import com.omni.core.designsystem.OmniProgressRing
import com.omni.core.designsystem.OmniTelemetryBar
import com.omni.core.designsystem.SectionHeading
import com.omni.core.designsystem.StatusChip
import com.omni.core.designsystem.UNAVAILABLE_LABEL
import com.omni.core.model.MemoryPressure
import com.omni.core.model.MemoryTelemetry
import com.omni.core.model.TelemetryValue

@Composable
fun PerformanceScreen(viewModel: PerformanceViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val current = state) {
        PerformanceUiState.Loading -> LoadingState(
            message = "Reading memory information…",
            modifier = modifier
        )
        is PerformanceUiState.Error -> ErrorState(
            message = current.message,
            modifier = modifier,
            onRetry = { viewModel.refresh() }
        )
        is PerformanceUiState.Loaded -> PerformanceContent(
            memory = current.memory,
            history = current.historyUsedPercent,
            isRefreshing = current.isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = modifier
        )
    }
}

@Composable
private fun PerformanceContent(
    memory: MemoryTelemetry,
    history: List<Float>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val usedPercent = memory.usedPercent.value

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Performance",
                style = MaterialTheme.typography.headlineMedium,
                color = OmniColors.OnDarkText
            )
            Text(
                text = "System memory, as reported by Android",
                style = MaterialTheme.typography.bodyMedium,
                color = OmniColors.SecondaryText
            )
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Memory in use",
                            style = MaterialTheme.typography.titleMedium,
                            color = OmniColors.OnDarkText
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Total − available (available includes reclaimable cache)",
                            style = MaterialTheme.typography.bodySmall,
                            color = OmniColors.SecondaryText
                        )
                        Spacer(Modifier.height(10.dp))
                        memory.pressure.value?.let { pressure ->
                            StatusChip(
                                label = "Pressure: ${pressureLabel(pressure)}",
                                accent = pressureAccent(pressure)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    OmniProgressRing(
                        fraction = (usedPercent?.div(100.0))?.toFloat() ?: 0f,
                        size = 108.dp,
                        color = if (usedPercent == null) OmniColors.Disabled else OmniColors.AccentBlue
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = usedPercent?.let {
                                    PercentFormatter.formatPercent(it, decimals = 0)
                                } ?: UNAVAILABLE_LABEL,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = OmniColors.OnDarkText
                            )
                            Text(
                                text = "in use",
                                style = MaterialTheme.typography.bodySmall,
                                color = OmniColors.SecondaryText
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                OmniTelemetryBar(
                    fraction = (usedPercent?.div(100.0))?.toFloat() ?: 0f
                )
                Spacer(Modifier.height(14.dp))
                InfoRow("Total memory", byteText(memory.totalBytes))
                Spacer(Modifier.height(10.dp))
                InfoRow("Available memory", byteText(memory.availableBytes))
                Spacer(Modifier.height(10.dp))
                InfoRow("Not currently available", byteText(memory.usedBytes))
                Spacer(Modifier.height(10.dp))
                InfoRow(
                    "System low-memory flag",
                    memory.lowMemoryFlag.value?.let { if (it) "Set" else "Clear" }
                        ?: UNAVAILABLE_LABEL,
                    note = "Set by Android when it is reclaiming memory aggressively"
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeading("OMNI app process — separate figure")
                Spacer(Modifier.height(10.dp))
                InfoRow("Own process PSS", byteText(memory.ownAppPssBytes))
                Spacer(Modifier.height(6.dp))
                AvailabilityNote(memory.ownAppPssBytes.availability)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "This is only OMNI's own memory footprint. Android does not give normal apps reliable per-app RAM attribution for other apps, so OMNI never shows or implies it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OmniColors.SecondaryText
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeading("Memory in use over time")
                Spacer(Modifier.height(12.dp))
                if (history.size >= 2) {
                    OmniLineChart(values = history)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${history.size} saved snapshots · oldest → newest",
                        style = MaterialTheme.typography.bodySmall,
                        color = OmniColors.SecondaryText
                    )
                } else {
                    Text(
                        text = "Not enough history yet. Refresh telemetry on Home a few times (or across days) and this chart will plot the saved snapshots.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OmniColors.SecondaryText
                    )
                }
            }
        }

        item {
            NoteCard(
                title = "How to read \"available\"",
                body = "Android counts memory held by reclaimable caches as available, because it can be freed instantly for new work. OMNI's \"in use\" is therefore total minus available — an honest indicator, not a precise accounting of any single app."
            )
        }

        item {
            Button(
                onClick = onRefresh,
                enabled = !isRefreshing,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(if (isRefreshing) "Refreshing…" else "Refresh memory information")
            }
        }
    }
}

private fun byteText(value: TelemetryValue<Long>): String =
    value.value?.let { ByteFormatter.format(it) } ?: UNAVAILABLE_LABEL

private fun pressureLabel(pressure: MemoryPressure): String = when (pressure) {
    MemoryPressure.NORMAL -> "Normal"
    MemoryPressure.MODERATE -> "Moderate"
    MemoryPressure.HIGH -> "High"
    MemoryPressure.CRITICAL -> "Critical"
    MemoryPressure.UNKNOWN -> "Unknown"
}

private fun pressureAccent(pressure: MemoryPressure) = when (pressure) {
    MemoryPressure.NORMAL -> OmniColors.Success
    MemoryPressure.MODERATE -> OmniColors.AccentBlue
    MemoryPressure.HIGH -> OmniColors.Warning
    MemoryPressure.CRITICAL -> OmniColors.Error
    MemoryPressure.UNKNOWN -> OmniColors.Disabled
}
