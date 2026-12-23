package com.omni.feature.storage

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
import com.omni.core.designsystem.OmniProgressRing
import com.omni.core.designsystem.OmniTelemetryBar
import com.omni.core.designsystem.SectionHeading
import com.omni.core.designsystem.UNAVAILABLE_LABEL
import com.omni.core.model.StorageTelemetry
import com.omni.core.model.TelemetryValue

@Composable
fun StorageScreen(viewModel: StorageViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val current = state) {
        StorageUiState.Loading -> LoadingState(
            message = "Measuring storage…",
            modifier = modifier
        )
        is StorageUiState.Error -> ErrorState(
            message = current.message,
            modifier = modifier,
            onRetry = { viewModel.refresh() }
        )
        is StorageUiState.Loaded -> StorageContent(
            storage = current.storage,
            isRefreshing = current.isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = modifier
        )
    }
}

@Composable
private fun StorageContent(
    storage: StorageTelemetry,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val usedPercent = storage.usedPercent.value

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Storage",
                style = MaterialTheme.typography.headlineMedium,
                color = OmniColors.OnDarkText
            )
            Text(
                text = storage.scopeLabel,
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
                            text = "Space used",
                            style = MaterialTheme.typography.titleMedium,
                            color = OmniColors.OnDarkText
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${byteText(storage.usedBytes)} of ${byteText(storage.totalBytes)}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = OmniColors.Silver
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${byteText(storage.availableBytes)} available to apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = OmniColors.SecondaryText
                        )
                    }
                    OmniProgressRing(
                        fraction = (usedPercent?.div(100.0))?.toFloat() ?: 0f,
                        size = 108.dp,
                        color = if (usedPercent == null) OmniColors.Disabled else OmniColors.AccentBlue
                    ) {
                        Text(
                            text = usedPercent?.let {
                                PercentFormatter.formatPercent(it, decimals = 0)
                            } ?: UNAVAILABLE_LABEL,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = OmniColors.OnDarkText
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                OmniTelemetryBar(fraction = (usedPercent?.div(100.0))?.toFloat() ?: 0f)
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeading("Breakdown")
                Spacer(Modifier.height(14.dp))
                InfoRow("Total capacity", byteText(storage.totalBytes))
                Spacer(Modifier.height(12.dp))
                InfoRow("Used", byteText(storage.usedBytes))
                Spacer(Modifier.height(12.dp))
                InfoRow(
                    "Available",
                    byteText(storage.availableBytes),
                    note = "Space Android reports as available to this app"
                )
                Spacer(Modifier.height(12.dp))
                InfoRow(
                    "OMNI's own cache",
                    byteText(storage.ownCacheBytes),
                    note = "Only OMNI's cache folder — measured directly"
                )
                Spacer(Modifier.height(6.dp))
                AvailabilityNote(storage.ownCacheBytes.availability)
            }
        }

        item {
            NoteCard(
                title = "What this scope means",
                body = "These figures describe the internal data partition that a normal app can stat with StatFs. OMNI has not scanned — and cannot legitimately scan — every other app's private storage, so it never claims a per-app storage breakdown."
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
                Text(if (isRefreshing) "Refreshing…" else "Refresh storage information")
            }
        }
    }
}

private fun byteText(value: TelemetryValue<Long>): String =
    value.value?.let { ByteFormatter.format(it) } ?: UNAVAILABLE_LABEL
