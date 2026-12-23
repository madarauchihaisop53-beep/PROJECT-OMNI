package com.omni.data.battery

import com.omni.core.model.BatteryHealthReport
import com.omni.core.model.BatteryStatus
import com.omni.core.model.BatteryTelemetry
import com.omni.core.model.ChargingSource
import com.omni.core.model.MeasurementSource
import com.omni.core.model.TelemetryValue
import com.omni.domain.BatteryCalculator

/**
 * Maps raw `ACTION_BATTERY_CHANGED` intent extras (already extracted to
 * primitives by the Android collector) to [BatteryTelemetry].
 *
 * The integer constants below are the documented values of
 * `android.os.BatteryManager` (`BATTERY_STATUS_*`, `BATTERY_PLUGGED_*`,
 * `BATTERY_HEALTH_*`). Keeping them as literals here makes the mapper pure
 * Kotlin and unit-testable without Android classes; the collector is
 * responsible for verifying it reads the real extras.
 */
object BatteryTelemetryMapper {

    // BatteryManager.BATTERY_STATUS_*
    const val STATUS_UNKNOWN = 1
    const val STATUS_CHARGING = 2
    const val STATUS_DISCHARGING = 3
    const val STATUS_NOT_CHARGING = 4
    const val STATUS_FULL = 5

    // BatteryManager.BATTERY_PLUGGED_*
    const val PLUGGED_NONE = 0
    const val PLUGGED_AC = 1
    const val PLUGGED_USB = 2
    const val PLUGGED_WIRELESS = 4
    const val PLUGGED_DOCK = 8

    // BatteryManager.BATTERY_HEALTH_*
    const val HEALTH_UNKNOWN = 1
    const val HEALTH_GOOD = 2
    const val HEALTH_OVERHEAT = 3
    const val HEALTH_DEAD = 4
    const val HEALTH_OVER_VOLTAGE = 5
    const val HEALTH_UNSPECIFIED_FAILURE = 6
    const val HEALTH_COLD = 7

    private val SOURCE = MeasurementSource.BATTERY_STICKY_BROADCAST

    fun fromRaw(
        level: Int,
        scale: Int,
        statusExtra: Int?,
        pluggedExtra: Int?,
        temperatureTenthsCelsius: Int?,
        voltageMillivolts: Int?,
        technology: String?,
        healthExtra: Int?,
        timestampEpochMs: Long
    ): BatteryTelemetry {
        val percentValue = BatteryCalculator.percentFromLevelAndScale(level, scale)
        val percent: TelemetryValue<Double> = if (percentValue != null) {
            TelemetryValue.available(percentValue, SOURCE, timestampEpochMs, unit = "%")
        } else {
            TelemetryValue.unknown(SOURCE, timestampEpochMs, unit = "%",
                note = "Battery level/scale not reported (level=$level, scale=$scale)")
        }

        val status: TelemetryValue<BatteryStatus> = when (statusExtra) {
            STATUS_CHARGING -> TelemetryValue.available(BatteryStatus.CHARGING, SOURCE, timestampEpochMs)
            STATUS_DISCHARGING -> TelemetryValue.available(BatteryStatus.DISCHARGING, SOURCE, timestampEpochMs)
            STATUS_NOT_CHARGING -> TelemetryValue.available(BatteryStatus.NOT_CHARGING, SOURCE, timestampEpochMs)
            STATUS_FULL -> TelemetryValue.available(BatteryStatus.FULL, SOURCE, timestampEpochMs)
            STATUS_UNKNOWN -> TelemetryValue.available(BatteryStatus.UNKNOWN_STATUS, SOURCE, timestampEpochMs)
            else -> TelemetryValue.unknown(SOURCE, timestampEpochMs, note = "Status extra missing")
        }

        val chargingSource: TelemetryValue<ChargingSource> = when {
            pluggedExtra == null -> TelemetryValue.unknown(SOURCE, timestampEpochMs, note = "Plugged extra missing")
            pluggedExtra and PLUGGED_AC != 0 -> TelemetryValue.available(ChargingSource.AC, SOURCE, timestampEpochMs)
            pluggedExtra and PLUGGED_USB != 0 -> TelemetryValue.available(ChargingSource.USB, SOURCE, timestampEpochMs)
            pluggedExtra and PLUGGED_WIRELESS != 0 -> TelemetryValue.available(ChargingSource.WIRELESS, SOURCE, timestampEpochMs)
            pluggedExtra and PLUGGED_DOCK != 0 -> TelemetryValue.available(ChargingSource.DOCK, SOURCE, timestampEpochMs)
            pluggedExtra == PLUGGED_NONE -> TelemetryValue.available(ChargingSource.NOT_PLUGGED, SOURCE, timestampEpochMs)
            else -> TelemetryValue.available(ChargingSource.UNKNOWN_SOURCE, SOURCE, timestampEpochMs)
        }

        val pluggedIn: TelemetryValue<Boolean> = when (pluggedExtra) {
            null -> TelemetryValue.unknown(SOURCE, timestampEpochMs, note = "Plugged extra missing")
            else -> TelemetryValue.available(pluggedExtra != PLUGGED_NONE, SOURCE, timestampEpochMs)
        }

        val temperature: TelemetryValue<Double> = if (temperatureTenthsCelsius != null) {
            TelemetryValue.available(
                temperatureTenthsCelsius / 10.0, SOURCE, timestampEpochMs, unit = "°C"
            )
        } else {
            TelemetryValue.unknown(SOURCE, timestampEpochMs, unit = "°C",
                note = "Temperature not exposed by this device")
        }

        val voltage: TelemetryValue<Int> = if (voltageMillivolts != null && voltageMillivolts >= 0) {
            TelemetryValue.available(voltageMillivolts, SOURCE, timestampEpochMs, unit = "mV")
        } else {
            TelemetryValue.unknown(SOURCE, timestampEpochMs, unit = "mV",
                note = "Voltage not reported")
        }

        val tech = technology?.trim().orEmpty()
        val technologyValue: TelemetryValue<String> = if (tech.isNotEmpty()) {
            TelemetryValue.available(tech, SOURCE, timestampEpochMs)
        } else {
            TelemetryValue.unknown(SOURCE, timestampEpochMs, note = "Technology not reported")
        }

        val health: TelemetryValue<BatteryHealthReport> = when (healthExtra) {
            HEALTH_GOOD -> TelemetryValue.available(BatteryHealthReport.GOOD, SOURCE, timestampEpochMs)
            HEALTH_OVERHEAT -> TelemetryValue.available(BatteryHealthReport.OVERHEAT, SOURCE, timestampEpochMs)
            HEALTH_DEAD -> TelemetryValue.available(BatteryHealthReport.DEAD, SOURCE, timestampEpochMs)
            HEALTH_OVER_VOLTAGE -> TelemetryValue.available(BatteryHealthReport.OVER_VOLTAGE, SOURCE, timestampEpochMs)
            HEALTH_UNSPECIFIED_FAILURE -> TelemetryValue.available(BatteryHealthReport.UNSPECIFIED_FAILURE, SOURCE, timestampEpochMs)
            HEALTH_COLD -> TelemetryValue.available(BatteryHealthReport.COLD, SOURCE, timestampEpochMs)
            else -> TelemetryValue.unknown(SOURCE, timestampEpochMs, note = "Health state not reported")
        }

        return BatteryTelemetry(
            percent = percent,
            status = status,
            chargingSource = chargingSource,
            pluggedIn = pluggedIn,
            temperatureCelsius = temperature,
            voltageMillivolts = voltage,
            technology = technologyValue,
            healthReport = health
        )
    }
}
