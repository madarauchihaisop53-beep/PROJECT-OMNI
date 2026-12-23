package com.omni.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import com.omni.core.common.TimeFormatter
import com.omni.core.designsystem.ErrorState
import com.omni.core.designsystem.GlassCard
import com.omni.core.designsystem.LoadingState
import com.omni.core.designsystem.OmniColors
import com.omni.core.designsystem.OmniProgressRing
import com.omni.core.designsystem.OmniTelemetryBar
import com.omni.core.designsystem.StatusChip
import com.omni.core.model.BatteryStatus
import com.omni.core.model.BatteryTelemetry
import com.omni.core.model.ChargingSource
import com.omni.core.model.TelemetrySnapshot
import com.omni.core.model.TelemetryValue

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenDevice: () -> Unit,
    onOpenPerformance: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenBattery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val current = state) {
        DashboardUiState.Loading -> LoadingState(
            message = "Collecting device telemetry…",
            modifier = modifier
        )
        is DashboardUiState.Error -> ErrorState(
            message = current.message,
            modifier = modifier,
            onRetry = { viewModel.refresh() }
        )
        is DashboardUiState.Loaded -> DashboardContent(
            state = current,
            onRefresh = { viewModel.refresh() },
            onOpenDevice = onOpenDevice,
            onOpenPerformance = onOpenPerformance,
            onOpenStorage = onOpenStorage,
            onOpenBattery = onOpenBattery,
            modifier = modifier
        )
    }
}

@Composable
private fun DashboardContent(
    state: DashboardUiState.Loaded,
    onRefresh: () -> Unit,
    onOpenDevice: () -> Unit,
    onOpenPerformance: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenBattery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = state.snapshot
    val battery = state.liveBattery

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "OMNI",
                    style = MaterialTheme.typography.displaySmall,
                    color = OmniColors.OnDarkText
                )
                Text(
                    text = "Device intelligence, on this device only.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OmniColors.SecondaryText
                )
            }
        }

        item {
            DeviceHeroCard(
                snapshot = snapshot,
                battery = battery,
                onClick = onOpenDevice
            )
        }

        if (battery.pluggedIn.value == true ||
            battery.status.value == BatteryStatus.CHARGING ||
            battery.status.value == BatteryStatus.FULL
        ) {
            item {
                StatusChip(
                    label = chargingLabel(battery),
                    accent = OmniColors.Success
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MemoryOverviewCard(
                    snapshot = snapshot,
                    onClick = onOpenPerformance,
                    modifier = Modifier.weight(1f)
                )
                StorageOverviewCard(
                    snapshot = snapshot,
                    onClick = onOpenStorage,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            BatteryOverviewCard(battery = battery, onClick = onOpenBattery)
        }

        if (state.refreshError != null) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Last refresh failed: ${state.refreshError}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OmniColors.Error
                    )
                }
            }
        }

        item {
            Column {
                Text(
                    text = "Last refreshed ${TimeFormatter.formatTimestamp(snapshot.timestampEpochMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = OmniColors.SecondaryText
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRefresh,
                    enabled = !state.isRefreshing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Refreshing…")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Refresh telemetry")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Every value above comes from this device's own system APIs at refresh time. Nothing is uploaded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OmniColors.SecondaryText
                )
            }
        }
    }
}

@Composable
private fun DeviceHeroCard(
    snapshot: TelemetrySnapshot,
    battery: BatteryTelemetry,
    onClick: () -> Unit
) {
    val device = snapshot.device
    val batteryPercent = battery.percent.value

    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.model.value ?: device.deviceName.value ?: "This device",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OmniColors.OnDarkText
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = listOfNotNull(
                        device.manufacturer.value,
                        device.androidVersionRelease.value?.let { "Android $it" }
                    ).joinToString(" · ").ifEmpty { "Android version unknown" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = OmniColors.SecondaryText
                )
                if (device.androidSdkInt.value != null) {
                    Spacer(Modifier.height(8.dp))
                    StatusChip(label = "API ${device.androidSdkInt.value}")
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "View full device details",
                        style = MaterialTheme.typography.labelLarge,
                        color = OmniColors.AccentBlue
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = OmniColors.AccentBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            OmniProgressRing(
                fraction = (batteryPercent?.div(100.0))?.toFloat() ?: 0f,
                size = 92.dp,
                strokeWidth = 8.dp,
                color = if (batteryPercent == null) OmniColors.Disabled else OmniColors.AccentBlue
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = batteryPercent?.let {
                            PercentFormatter.formatPercent(it, decimals = 0)
                        } ?: "—",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = OmniColors.OnDarkText
                    )
                    Text(
                        text = "battery",
                        style = MaterialTheme.typography.bodySmall,
                        color = OmniColors.SecondaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun MemoryOverviewCard(
    snapshot: TelemetrySnapshot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val memory = snapshot.memory
    GlassCard(modifier = modifier, onClick = onClick) {
        Icon(
            imageVector = Icons.Filled.Memory,
            contentDescription = null,
            tint = OmniColors.AccentBlue,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "RAM",
            style = MaterialTheme.typography.labelMedium,
            color = OmniColors.SecondaryText
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = memoryValuesSummary(memory.usedPercent, memory.totalBytes),
            style = MaterialTheme.typography.headlineSmall,
            color = OmniColors.OnDarkText
        )
        Spacer(Modifier.height(10.dp))
        OmniTelemetryBar(fraction = ((memory.usedPercent.value ?: 0.0) / 100.0).toFloat())
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Available " + byteTextOrDash(memory.availableBytes),
            style = MaterialTheme.typography.bodySmall,
            color = OmniColors.SecondaryText
        )
    }
}

@Composable
private fun StorageOverviewCard(
    snapshot: TelemetrySnapshot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val storage = snapshot.storage
    GlassCard(modifier = modifier, onClick = onClick) {
        Icon(
            imageVector = Icons.Filled.Storage,
            contentDescription = null,
            tint = OmniColors.AccentBlue,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Storage",
            style = MaterialTheme.typography.labelMedium,
            color = OmniColors.SecondaryText
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = memoryValuesSummary(storage.usedPercent, storage.totalBytes),
            style = MaterialTheme.typography.headlineSmall,
            color = OmniColors.OnDarkText
        )
        Spacer(Modifier.height(10.dp))
        OmniTelemetryBar(fraction = ((storage.usedPercent.value ?: 0.0) / 100.0).toFloat())
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Free " + byteTextOrDash(storage.availableBytes),
            style = MaterialTheme.typography.bodySmall,
            color = OmniColors.SecondaryText
        )
    }
}

@Composable
private fun BatteryOverviewCard(battery: BatteryTelemetry, onClick: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (battery.status.value == BatteryStatus.CHARGING) {
                    Icons.Filled.BatteryChargingFull
                } else {
                    Icons.Filled.BatteryFull
                },
                contentDescription = null,
                tint = OmniColors.AccentBlue,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = battery.percent.value?.let {
                        "${PercentFormatter.formatPercent(it, decimals = 0)} · ${batteryStatusLabel(battery)}"
                    } ?: "Battery level unknown",
                    style = MaterialTheme.typography.titleMedium,
                    color = OmniColors.OnDarkText
                )
                Text(
                    text = chargingSourceLabel(battery),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OmniColors.SecondaryText
                )
            }
            if (battery.pluggedIn.value == true) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = OmniColors.Success,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Tap for live battery telemetry",
            style = MaterialTheme.typography.bodySmall,
            color = OmniColors.AccentBlue
        )
    }
}

private fun memoryValuesSummary(
    usedPercent: TelemetryValue<Double>,
    totalBytes: TelemetryValue<Long>
): String {
    val percentText = usedPercent.value?.let {
        PercentFormatter.formatPercent(it, decimals = 0)
    } ?: "—"
    val totalText = totalBytes.value?.let { ByteFormatter.formatShort(it) } ?: "—"
    return "$percentText of $totalText"
}

private fun byteTextOrDash(value: TelemetryValue<Long>): String =
    value.value?.let { ByteFormatter.formatShort(it) } ?: "—"

private fun chargingLabel(battery: BatteryTelemetry): String {
    val source = when (battery.chargingSource.value) {
        ChargingSource.AC -> "AC power"
        ChargingSource.USB -> "USB power"
        ChargingSource.WIRELESS -> "Wireless charging"
        ChargingSource.DOCK -> "Dock"
        else -> "Plugged in"
    }
    val status = if (battery.status.value == BatteryStatus.FULL) "Charged" else "Charging"
    return "$status · $source"
}

private fun batteryStatusLabel(battery: BatteryTelemetry): String =
    when (battery.status.value) {
        BatteryStatus.CHARGING -> "Charging"
        BatteryStatus.DISCHARGING -> "Discharging"
        BatteryStatus.FULL -> "Fully charged"
        BatteryStatus.NOT_CHARGING -> "Not charging"
        BatteryStatus.UNKNOWN_STATUS -> "Status unknown"
        null -> "Status unknown"
    }

private fun chargingSourceLabel(battery: BatteryTelemetry): String =
    when (battery.chargingSource.value) {
        ChargingSource.AC -> "Charging from AC"
        ChargingSource.USB -> "Charging over USB"
        ChargingSource.WIRELESS -> "Wireless charging"
        ChargingSource.DOCK -> "Charging from dock"
        ChargingSource.NOT_PLUGGED -> "Running on battery"
        ChargingSource.UNKNOWN_SOURCE -> "Power source unknown"
        null -> "Power source unknown"
    }
