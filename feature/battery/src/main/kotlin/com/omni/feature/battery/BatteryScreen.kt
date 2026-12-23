package com.omni.feature.battery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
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
import com.omni.core.common.PercentFormatter
import com.omni.core.common.TimeFormatter
import com.omni.core.designsystem.AvailabilityNote
import com.omni.core.designsystem.ErrorState
import com.omni.core.designsystem.GlassCard
import com.omni.core.designsystem.InfoRow
import com.omni.core.designsystem.LoadingState
import com.omni.core.designsystem.NoteCard
import com.omni.core.designsystem.OmniColors
import com.omni.core.designsystem.OmniProgressRing
import com.omni.core.designsystem.SectionHeading
import com.omni.core.designsystem.StatusChip
import com.omni.core.designsystem.UNAVAILABLE_LABEL
import com.omni.core.model.BatteryHealthReport
import com.omni.core.model.BatteryStatus
import com.omni.core.model.BatteryTelemetry
import com.omni.core.model.ChargingSource

@Composable
fun BatteryScreen(viewModel: BatteryViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val current = state) {
        BatteryUiState.Loading -> LoadingState(
            message = "Listening for battery updates…",
            modifier = modifier
        )
        is BatteryUiState.Error -> ErrorState(
            message = current.message,
            modifier = modifier,
            onRetry = { viewModel.refresh() }
        )
        is BatteryUiState.Loaded -> BatteryContent(
            battery = current.battery,
            isRefreshing = current.isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = modifier
        )
    }
}

@Composable
private fun BatteryContent(
    battery: BatteryTelemetry,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val percent = battery.percent.value

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Battery",
                style = MaterialTheme.typography.headlineMedium,
                color = OmniColors.OnDarkText
            )
            Text(
                text = "Live values from Android's battery broadcast",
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
                    OmniProgressRing(
                        fraction = (percent?.div(100.0))?.toFloat() ?: 0f,
                        size = 122.dp,
                        color = if (percent == null) OmniColors.Disabled else OmniColors.AccentBlue
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (battery.status.value == BatteryStatus.CHARGING) {
                                    Icons.Filled.BatteryChargingFull
                                } else {
                                    Icons.Filled.BatteryFull
                                },
                                contentDescription = null,
                                tint = OmniColors.AccentBlue
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = percent?.let {
                                    PercentFormatter.formatPercent(it, decimals = 0)
                                } ?: UNAVAILABLE_LABEL,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = OmniColors.OnDarkText
                            )
                        }
                    }
                    Spacer(Modifier.width(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusLabel(battery.status.value),
                            style = MaterialTheme.typography.titleLarge,
                            color = OmniColors.OnDarkText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = chargingSourceLabel(battery.chargingSource.value)
                                ?: UNAVAILABLE_LABEL,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OmniColors.SecondaryText
                        )
                        Spacer(Modifier.height(10.dp))
                        StatusChip(
                            label = if (battery.pluggedIn.value == true) "Plugged in" else "On battery",
                            accent = if (battery.pluggedIn.value == true) {
                                OmniColors.Success
                            } else {
                                OmniColors.Silver
                            }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                InfoRow(
                    "Last update",
                    battery.percent.timestampEpochMs.let {
                        TimeFormatter.formatTime(it)
                    },
                    note = "Updates arrive from the system broadcast — OMNI does not poll"
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeading("Details")
                Spacer(Modifier.height(14.dp))

                InfoRow("Charging status", statusLabel(battery.status.value))
                AvailabilityNote(battery.status.availability)
                Spacer(Modifier.height(12.dp))

                InfoRow(
                    "Power source",
                    chargingSourceLabel(battery.chargingSource.value) ?: UNAVAILABLE_LABEL
                )
                AvailabilityNote(battery.chargingSource.availability)
                Spacer(Modifier.height(12.dp))

                InfoRow(
                    "Temperature",
                    battery.temperatureCelsius.value?.let { "%.1f °C".format(it) }
                        ?: UNAVAILABLE_LABEL,
                    note = "Only shown when this device exposes it to normal apps"
                )
                AvailabilityNote(battery.temperatureCelsius.availability)
                Spacer(Modifier.height(12.dp))

                InfoRow(
                    "Voltage",
                    battery.voltageMillivolts.value?.let { "$it mV" } ?: UNAVAILABLE_LABEL
                )
                AvailabilityNote(battery.voltageMillivolts.availability)
                Spacer(Modifier.height(12.dp))

                InfoRow(
                    "Technology",
                    battery.technology.value ?: UNAVAILABLE_LABEL
                )
                AvailabilityNote(battery.technology.availability)
                Spacer(Modifier.height(12.dp))

                InfoRow(
                    "System-reported state",
                    healthLabel(battery.healthReport.value) ?: UNAVAILABLE_LABEL,
                    note = "The health state Android itself reports right now — not a measured health percentage"
                )
                AvailabilityNote(battery.healthReport.availability)
            }
        }

        item {
            NoteCard(
                title = "About battery health",
                body = "Normal Android apps cannot legitimately read a measured battery-health percentage or charge-cycle count, so OMNI does not estimate one. The state above is exactly what Android reports; a \"—\" means this device did not report it."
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
                Text(if (isRefreshing) "Refreshing…" else "Re-read battery now")
            }
        }
    }
}

private fun statusLabel(status: BatteryStatus?): String = when (status) {
    BatteryStatus.CHARGING -> "Charging"
    BatteryStatus.DISCHARGING -> "Discharging"
    BatteryStatus.FULL -> "Fully charged"
    BatteryStatus.NOT_CHARGING -> "Not charging"
    BatteryStatus.UNKNOWN_STATUS -> "Unknown"
    null -> UNAVAILABLE_LABEL
}

private fun chargingSourceLabel(source: ChargingSource?): String? = when (source) {
    ChargingSource.AC -> "AC adapter"
    ChargingSource.USB -> "USB"
    ChargingSource.WIRELESS -> "Wireless charger"
    ChargingSource.DOCK -> "Dock"
    ChargingSource.NOT_PLUGGED -> "Not plugged in"
    ChargingSource.UNKNOWN_SOURCE -> "Unknown source"
    null -> null
}

private fun healthLabel(health: BatteryHealthReport?): String? = when (health) {
    BatteryHealthReport.GOOD -> "Good"
    BatteryHealthReport.OVERHEAT -> "Overheating"
    BatteryHealthReport.DEAD -> "Dead"
    BatteryHealthReport.OVER_VOLTAGE -> "Over voltage"
    BatteryHealthReport.UNSPECIFIED_FAILURE -> "Unspecified failure"
    BatteryHealthReport.COLD -> "Too cold"
    BatteryHealthReport.UNKNOWN_HEALTH_REPORT -> "Unknown"
    null -> null
}
