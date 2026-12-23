package com.omni.core.model

/** Normalised memory pressure band. A calculated indicator, not a system claim. */
enum class MemoryPressure {
    NORMAL,
    MODERATE,
    HIGH,
    CRITICAL,
    UNKNOWN
}

/**
 * System-wide memory information from `ActivityManager.MemoryInfo`, plus -
 * kept in a clearly separate field - this app's own process PSS.
 *
 * System-wide "available" memory includes reclaimable cache. OMNI therefore
 * describes the difference only as "not currently available to new
 * allocations" and never attributes system RAM usage to individual apps.
 */
data class MemoryTelemetry(
    val totalBytes: TelemetryValue<Long>,
    val availableBytes: TelemetryValue<Long>,
    val usedBytes: TelemetryValue<Long>,
    val usedPercent: TelemetryValue<Double>,
    val lowMemoryFlag: TelemetryValue<Boolean>,
    val pressure: TelemetryValue<MemoryPressure>,
    val ownAppPssBytes: TelemetryValue<Long>
) {
    companion object {
        fun unavailable(timestampEpochMs: Long): MemoryTelemetry {
            fun <T> u(source: MeasurementSource) =
                TelemetryValue.unavailable<T>(source, timestampEpochMs)

            return MemoryTelemetry(
                totalBytes = u(MeasurementSource.ACTIVITY_MANAGER),
                availableBytes = u(MeasurementSource.ACTIVITY_MANAGER),
                usedBytes = u(MeasurementSource.CALCULATED),
                usedPercent = u(MeasurementSource.CALCULATED),
                lowMemoryFlag = u(MeasurementSource.ACTIVITY_MANAGER),
                pressure = u(MeasurementSource.CALCULATED),
                ownAppPssBytes = u(MeasurementSource.PROCESS_MEMORY_INFO)
            )
        }
    }
}
