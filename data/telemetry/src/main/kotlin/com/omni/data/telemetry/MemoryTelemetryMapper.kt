package com.omni.data.telemetry

import com.omni.core.model.MeasurementSource
import com.omni.core.model.MemoryPressure
import com.omni.core.model.MemoryTelemetry
import com.omni.core.model.TelemetryValue
import com.omni.domain.MemoryCalculator

/**
 * Maps raw `ActivityManager.MemoryInfo` fields + own-process PSS to
 * [MemoryTelemetry]. Android classes stay in the collector; this mapper is
 * pure and unit-tested.
 *
 * System-wide figures and OMNI's own process PSS are kept in separate
 * fields with different sources, so the UI can never conflate them.
 */
object MemoryTelemetryMapper {

    fun fromRaw(
        totalBytes: Long,
        availableBytes: Long,
        lowMemoryFlag: Boolean?,
        ownAppPssBytes: Long?,
        timestampEpochMs: Long
    ): MemoryTelemetry {
        val systemSource = MeasurementSource.ACTIVITY_MANAGER

        val total: TelemetryValue<Long> = if (totalBytes > 0L) {
            TelemetryValue.available(totalBytes, systemSource, timestampEpochMs, unit = "bytes")
        } else {
            TelemetryValue.unknown(systemSource, timestampEpochMs, unit = "bytes",
                note = "System total memory not reported")
        }

        val available: TelemetryValue<Long> =
            if (totalBytes > 0L && availableBytes in 0..totalBytes) {
                TelemetryValue.available(availableBytes, systemSource, timestampEpochMs, unit = "bytes")
            } else {
                TelemetryValue.unknown(systemSource, timestampEpochMs, unit = "bytes",
                    note = "Available memory not reported or inconsistent with total")
            }

        val used = MemoryCalculator.usedBytes(totalBytes, availableBytes)
        val usedPercent = MemoryCalculator.usedPercent(totalBytes, availableBytes)

        val usedValue: TelemetryValue<Long> = if (used != null) {
            TelemetryValue.available(used, MeasurementSource.CALCULATED, timestampEpochMs, unit = "bytes")
        } else {
            TelemetryValue.unknown(MeasurementSource.CALCULATED, timestampEpochMs, unit = "bytes")
        }

        val usedPercentValue: TelemetryValue<Double> = if (usedPercent != null) {
            TelemetryValue.available(usedPercent, MeasurementSource.CALCULATED, timestampEpochMs, unit = "%")
        } else {
            TelemetryValue.unknown(MeasurementSource.CALCULATED, timestampEpochMs, unit = "%")
        }

        val lowMemory: TelemetryValue<Boolean> = if (lowMemoryFlag != null) {
            TelemetryValue.available(lowMemoryFlag, systemSource, timestampEpochMs)
        } else {
            TelemetryValue.unknown(systemSource, timestampEpochMs)
        }

        val pressureBand = MemoryCalculator.pressureFor(totalBytes, availableBytes, lowMemoryFlag)
        val pressure: TelemetryValue<MemoryPressure> =
            if (pressureBand != MemoryPressure.UNKNOWN) {
                TelemetryValue.available(pressureBand, MeasurementSource.CALCULATED, timestampEpochMs)
            } else {
                TelemetryValue.unknown(MeasurementSource.CALCULATED, timestampEpochMs)
            }

        val ownPss: TelemetryValue<Long> =
            if (ownAppPssBytes != null && ownAppPssBytes >= 0L) {
                TelemetryValue.available(
                    ownAppPssBytes, MeasurementSource.PROCESS_MEMORY_INFO,
                    timestampEpochMs, unit = "bytes"
                )
            } else {
                TelemetryValue.unavailable(
                    MeasurementSource.PROCESS_MEMORY_INFO, timestampEpochMs, unit = "bytes",
                    note = "Process memory info was not returned for this app"
                )
            }

        return MemoryTelemetry(
            totalBytes = total,
            availableBytes = available,
            usedBytes = usedValue,
            usedPercent = usedPercentValue,
            lowMemoryFlag = lowMemory,
            pressure = pressure,
            ownAppPssBytes = ownPss
        )
    }
}
