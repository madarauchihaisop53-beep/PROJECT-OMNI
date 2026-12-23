package com.omni.feature.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.omni.core.designsystem.ErrorState
import com.omni.core.designsystem.GlassCard
import com.omni.core.designsystem.InfoRow
import com.omni.core.designsystem.LoadingState
import com.omni.core.designsystem.OmniColors
import com.omni.core.designsystem.SectionHeading
import com.omni.core.designsystem.UNAVAILABLE_LABEL
import com.omni.core.model.DeviceInfo
import com.omni.core.model.TelemetryValue

@Composable
fun DeviceScreen(viewModel: DeviceViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val current = state) {
        DeviceUiState.Loading -> LoadingState(
            message = "Reading device information…",
            modifier = modifier
        )
        is DeviceUiState.Error -> ErrorState(
            message = current.message,
            modifier = modifier,
            onRetry = { viewModel.refresh() }
        )
        is DeviceUiState.Loaded -> DeviceContent(
            device = current.device,
            isRefreshing = current.isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = modifier
        )
    }
}

@Composable
private fun DeviceContent(
    device: DeviceInfo,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Device",
                style = MaterialTheme.typography.headlineMedium,
                color = OmniColors.OnDarkText
            )
            Text(
                text = textOrDash(device.deviceName) + " · " +
                    textOrDash(device.manufacturer) + " " + textOrDash(device.model),
                style = MaterialTheme.typography.bodyMedium,
                color = OmniColors.SecondaryText
            )
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeading("Identity")
                Spacer(Modifier.height(14.dp))
                InfoRow("Manufacturer", textOrDash(device.manufacturer))
                Spacer(Modifier.height(12.dp))
                InfoRow("Brand", textOrDash(device.brand))
                Spacer(Modifier.height(12.dp))
                InfoRow("Model", textOrDash(device.model))
                Spacer(Modifier.height(12.dp))
                InfoRow("Device name", textOrDash(device.deviceName),
                    note = "The name you set in Android Settings")
                Spacer(Modifier.height(12.dp))
                InfoRow("Device codename", textOrDash(device.deviceCodename))
                Spacer(Modifier.height(12.dp))
                InfoRow("Product codename", textOrDash(device.productCodename))
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeading("Software")
                Spacer(Modifier.height(14.dp))
                InfoRow(
                    "Android version",
                    device.androidVersionRelease.value?.let { "Android $it" } ?: UNAVAILABLE_LABEL
                )
                Spacer(Modifier.height(12.dp))
                InfoRow(
                    "API level",
                    device.androidSdkInt.value?.toString() ?: UNAVAILABLE_LABEL
                )
                Spacer(Modifier.height(12.dp))
                InfoRow("Build ID", textOrDash(device.buildId))
                Spacer(Modifier.height(12.dp))
                InfoRow("Build incremental", textOrDash(device.buildIncremental))
                Spacer(Modifier.height(12.dp))
                InfoRow("Build codename", textOrDash(device.buildCodename))
                Spacer(Modifier.height(12.dp))
                InfoRow("Security patch", textOrDash(device.securityPatch))
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeading("Hardware & display")
                Spacer(Modifier.height(14.dp))
                InfoRow("Hardware", textOrDash(device.hardware))
                Spacer(Modifier.height(12.dp))
                InfoRow("Board", textOrDash(device.board))
                Spacer(Modifier.height(12.dp))
                InfoRow(
                    "CPU ABIs",
                    device.supportedAbis.value?.joinToString(", ") ?: UNAVAILABLE_LABEL,
                    note = "Instruction sets this device supports, most preferred first"
                )
                Spacer(Modifier.height(12.dp))
                InfoRow(
                    "Display",
                    displayText(device)
                )
            }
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
                Text(if (isRefreshing) "Refreshing…" else "Refresh device information")
            }
        }

        item {
            Text(
                text = "Fields marked — were not reported by this device. OMNI never invents a value.",
                style = MaterialTheme.typography.bodySmall,
                color = OmniColors.SecondaryText
            )
        }
    }
}

private fun textOrDash(value: TelemetryValue<String>): String =
    value.value ?: UNAVAILABLE_LABEL

private fun displayText(device: DeviceInfo): String {
    val width = device.screenWidthPx.value
    val height = device.screenHeightPx.value
    val dpi = device.screenDensityDpi.value
    if (width == null || height == null) return UNAVAILABLE_LABEL
    return if (dpi != null) {
        "$width × $height px · $dpi dpi"
    } else {
        "$width × $height px"
    }
}
