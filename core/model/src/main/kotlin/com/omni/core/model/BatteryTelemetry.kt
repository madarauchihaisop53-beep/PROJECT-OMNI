package com.omni.core.model

enum class BatteryStatus {
    CHARGING,
    DISCHARGING,
    FULL,
    NOT_CHARGING,
    UNKNOWN_STATUS
}

enum class ChargingSource {
    NOT_PLUGGED,
    AC,
    USB,
    WIRELESS,
    DOCK,
    UNKNOWN_SOURCE
}

/**
 * The `EXTRA_HEALTH` state Android itself reports for the battery right now.
 *
 * This is explicitly NOT a measured "health percentage" or cycle count:
 * normal apps have no legitimate API for those. OMNI surfaces only the raw
 * system-reported state and labels it as such in the UI.
 */
enum class BatteryHealthReport {
    GOOD,
    OVERHEAT,
    DEAD,
    OVER_VOLTAGE,
    UNSPECIFIED_FAILURE,
    COLD,
    UNKNOWN_HEALTH_REPORT
}

data class BatteryTelemetry(
    val percent: TelemetryValue<Double>,
    val status: TelemetryValue<BatteryStatus>,
    val chargingSource: TelemetryValue<ChargingSource>,
    val pluggedIn: TelemetryValue<Boolean>,
    val temperatureCelsius: TelemetryValue<Double>,
    val voltageMillivolts: TelemetryValue<Int>,
    val technology: TelemetryValue<String>,
    val healthReport: TelemetryValue<BatteryHealthReport>
) {
    companion object {
        fun unknown(timestampEpochMs: Long): BatteryTelemetry {
            fun <T> u() = TelemetryValue.unknown<T>(
                MeasurementSource.BATTERY_STICKY_BROADCAST,
                timestampEpochMs
            )

            return BatteryTelemetry(
                percent = u(),
                status = u(),
                chargingSource = u(),
                pluggedIn = u(),
                temperatureCelsius = u(),
                voltageMillivolts = u(),
                technology = u(),
                healthReport = u()
            )
        }
    }
}
