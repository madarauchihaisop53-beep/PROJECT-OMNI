package com.omni.core.model

/**
 * Legitimate, normally-accessible device identification information.
 * Every field is a [TelemetryValue] because manufacturers legitimately leave
 * some properties blank; a blank property is reported as UNKNOWN, never as
 * an invented string.
 */
data class DeviceInfo(
    val manufacturer: TelemetryValue<String>,
    val brand: TelemetryValue<String>,
    val model: TelemetryValue<String>,
    val deviceCodename: TelemetryValue<String>,
    val productCodename: TelemetryValue<String>,
    val deviceName: TelemetryValue<String>,
    val hardware: TelemetryValue<String>,
    val board: TelemetryValue<String>,
    val androidVersionRelease: TelemetryValue<String>,
    val androidSdkInt: TelemetryValue<Int>,
    val buildId: TelemetryValue<String>,
    val buildIncremental: TelemetryValue<String>,
    val buildCodename: TelemetryValue<String>,
    val securityPatch: TelemetryValue<String>,
    val supportedAbis: TelemetryValue<List<String>>,
    val screenWidthPx: TelemetryValue<Int>,
    val screenHeightPx: TelemetryValue<Int>,
    val screenDensityDpi: TelemetryValue<Int>
) {
    companion object {
        fun unknown(timestampEpochMs: Long): DeviceInfo {
            fun <T> u(source: MeasurementSource = MeasurementSource.BUILD_PROPERTIES) =
                TelemetryValue.unknown<T>(source, timestampEpochMs)

            return DeviceInfo(
                manufacturer = u(),
                brand = u(),
                model = u(),
                deviceCodename = u(),
                productCodename = u(),
                deviceName = u(MeasurementSource.SETTINGS_GLOBAL),
                hardware = u(),
                board = u(),
                androidVersionRelease = u(),
                androidSdkInt = u(),
                buildId = u(),
                buildIncremental = u(),
                buildCodename = u(),
                securityPatch = u(),
                supportedAbis = u(),
                screenWidthPx = u(MeasurementSource.DISPLAY_METRICS),
                screenHeightPx = u(MeasurementSource.DISPLAY_METRICS),
                screenDensityDpi = u(MeasurementSource.DISPLAY_METRICS)
            )
        }
    }
}
