package com.omni.data.device

import com.omni.core.model.DeviceInfo
import com.omni.core.model.MeasurementSource
import com.omni.core.model.TelemetryValue

/**
 * Raw, platform-agnostic snapshot of build/display fields. The Android
 * collector fills this from `android.os.Build` and display metrics; the
 * mapper below contains all normalisation rules and is unit-testable on the
 * JVM without any Android classes.
 */
data class RawDeviceInfo(
    val manufacturer: String?,
    val brand: String?,
    val model: String?,
    val deviceCodename: String?,
    val productCodename: String?,
    val deviceName: String?,
    val hardware: String?,
    val board: String?,
    val androidVersionRelease: String?,
    val androidSdkInt: Int?,
    val buildId: String?,
    val buildIncremental: String?,
    val buildCodename: String?,
    val securityPatch: String?,
    val supportedAbis: List<String>,
    val screenWidthPx: Int?,
    val screenHeightPx: Int?,
    val screenDensityDpi: Int?
)

object DeviceInfoMapper {

    fun fromRaw(raw: RawDeviceInfo, timestampEpochMs: Long): DeviceInfo {
        fun text(value: String?, source: MeasurementSource): TelemetryValue<String> {
            val trimmed = value?.trim().orEmpty()
            return if (trimmed.isEmpty()) {
                TelemetryValue.unknown(source, timestampEpochMs, note = "Not reported by the device")
            } else {
                TelemetryValue.available(trimmed, source, timestampEpochMs)
            }
        }

        fun <T> measurement(
            value: T?,
            source: MeasurementSource,
            isValid: (T) -> Boolean
        ): TelemetryValue<T> {
            return if (value != null && isValid(value)) {
                TelemetryValue.available(value, source, timestampEpochMs)
            } else {
                TelemetryValue.unknown(source, timestampEpochMs)
            }
        }

        val build = MeasurementSource.BUILD_PROPERTIES
        return DeviceInfo(
            manufacturer = text(raw.manufacturer, build),
            brand = text(raw.brand, build),
            model = text(raw.model, build),
            deviceCodename = text(raw.deviceCodename, build),
            productCodename = text(raw.productCodename, build),
            deviceName = text(raw.deviceName, MeasurementSource.SETTINGS_GLOBAL),
            hardware = text(raw.hardware, build),
            board = text(raw.board, build),
            androidVersionRelease = text(raw.androidVersionRelease, build),
            androidSdkInt = measurement(raw.androidSdkInt, build) { it > 0 },
            buildId = text(raw.buildId, build),
            buildIncremental = text(raw.buildIncremental, build),
            buildCodename = text(raw.buildCodename, build),
            securityPatch = text(raw.securityPatch, build),
            supportedAbis = if (raw.supportedAbis.isEmpty()) {
                TelemetryValue.unknown(build, timestampEpochMs)
            } else {
                TelemetryValue.available(
                    raw.supportedAbis.filter { it.isNotBlank() },
                    build,
                    timestampEpochMs
                )
            },
            screenWidthPx = measurement(raw.screenWidthPx, MeasurementSource.DISPLAY_METRICS) { it > 0 },
            screenHeightPx = measurement(raw.screenHeightPx, MeasurementSource.DISPLAY_METRICS) { it > 0 },
            screenDensityDpi = measurement(raw.screenDensityDpi, MeasurementSource.DISPLAY_METRICS) { it > 0 }
        )
    }
}
