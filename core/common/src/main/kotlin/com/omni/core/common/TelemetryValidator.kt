package com.omni.core.common

import com.omni.core.model.MeasurementField
import com.omni.core.model.TelemetrySnapshot

/**
 * Range and sanity validation applied to every measurement before it is
 * stored or displayed. Validation never invents a replacement value: the
 * caller (see `TelemetrySanitizer` in the domain module) downgrades flagged
 * measurements to FAILED so bad data cannot masquerade as a real reading.
 */
object TelemetryValidator {

    data class Violation(val field: MeasurementField, val message: String)

    // Battery sanity bounds. Deliberately wider than any real phone battery
    // so legitimate hardware is never rejected, while nonsense is caught.
    const val BATTERY_PERCENT_MIN = 0.0
    const val BATTERY_PERCENT_MAX = 100.0
    const val BATTERY_TEMP_MIN_C = -50.0
    const val BATTERY_TEMP_MAX_C = 80.0
    const val BATTERY_VOLTAGE_MIN_MV = 0
    const val BATTERY_VOLTAGE_MAX_MV = 20_000

    /** How far into the future a snapshot timestamp may be (clock skew). */
    const val MAX_FUTURE_SKEW_MS = 5 * 60 * 1000L

    fun validateSnapshot(snapshot: TelemetrySnapshot, nowEpochMs: Long): List<Violation> {
        val violations = mutableListOf<Violation>()

        if (snapshot.timestampEpochMs <= 0L ||
            snapshot.timestampEpochMs > nowEpochMs + MAX_FUTURE_SKEW_MS
        ) {
            violations += Violation(
                MeasurementField.SNAPSHOT_TIMESTAMP,
                "Snapshot timestamp ${snapshot.timestampEpochMs} is not plausible at $nowEpochMs"
            )
        }

        val memory = snapshot.memory
        val total = memory.totalBytes.value
        val available = memory.availableBytes.value
        if (total != null && total < 0L) {
            violations += Violation(MeasurementField.MEMORY_TOTAL_BYTES, "total memory $total < 0")
        }
        if (available != null && total != null && (available < 0L || available > total)) {
            violations += Violation(
                MeasurementField.MEMORY_AVAILABLE_BYTES,
                "available memory $available is outside 0..$total"
            )
        }
        memory.usedPercent.value?.let { percent ->
            if (!percent.isFinite() || percent !in 0.0..100.0) {
                violations += Violation(
                    MeasurementField.MEMORY_USED_PERCENT,
                    "memory used percent $percent outside 0..100"
                )
            }
        }
        memory.usedBytes.value?.let { used ->
            if (used < 0L || (total != null && used > total)) {
                violations += Violation(
                    MeasurementField.MEMORY_USED_BYTES,
                    "used memory $used is outside 0..$total"
                )
            }
        }
        memory.ownAppPssBytes.value?.let { pss ->
            if (pss < 0L) {
                violations += Violation(
                    MeasurementField.OWN_APP_PSS_BYTES,
                    "own app PSS $pss < 0"
                )
            }
        }

        val storage = snapshot.storage
        val sTotal = storage.totalBytes.value
        val sAvailable = storage.availableBytes.value
        if (sTotal != null && sTotal <= 0L) {
            violations += Violation(
                MeasurementField.STORAGE_TOTAL_BYTES,
                "total storage $sTotal <= 0"
            )
        }
        if (sAvailable != null && sTotal != null && (sAvailable < 0L || sAvailable > sTotal)) {
            violations += Violation(
                MeasurementField.STORAGE_AVAILABLE_BYTES,
                "available storage $sAvailable is outside 0..$sTotal"
            )
        }
        storage.usedPercent.value?.let { percent ->
            if (!percent.isFinite() || percent !in 0.0..100.0) {
                violations += Violation(
                    MeasurementField.STORAGE_USED_PERCENT,
                    "storage used percent $percent outside 0..100"
                )
            }
        }
        storage.usedBytes.value?.let { used ->
            if (used < 0L || (sTotal != null && used > sTotal)) {
                violations += Violation(
                    MeasurementField.STORAGE_USED_BYTES,
                    "used storage $used is outside 0..$sTotal"
                )
            }
        }
        storage.ownCacheBytes.value?.let { cache ->
            if (cache < 0L) {
                violations += Violation(
                    MeasurementField.OWN_CACHE_BYTES,
                    "own cache size $cache < 0"
                )
            }
        }

        snapshot.battery.percent.value?.let { percent ->
            if (!percent.isFinite() || percent !in BATTERY_PERCENT_MIN..BATTERY_PERCENT_MAX) {
                violations += Violation(
                    MeasurementField.BATTERY_PERCENT,
                    "battery percent $percent outside 0..100"
                )
            }
        }
        snapshot.battery.temperatureCelsius.value?.let { temp ->
            if (!temp.isFinite() || temp !in BATTERY_TEMP_MIN_C..BATTERY_TEMP_MAX_C) {
                violations += Violation(
                    MeasurementField.BATTERY_TEMPERATURE_CELSIUS,
                    "battery temperature $temp outside $BATTERY_TEMP_MIN_C..$BATTERY_TEMP_MAX_C"
                )
            }
        }
        snapshot.battery.voltageMillivolts.value?.let { voltage ->
            if (voltage !in BATTERY_VOLTAGE_MIN_MV..BATTERY_VOLTAGE_MAX_MV) {
                violations += Violation(
                    MeasurementField.BATTERY_VOLTAGE_MILLIVOLTS,
                    "battery voltage $voltage mV outside " +
                        "$BATTERY_VOLTAGE_MIN_MV..$BATTERY_VOLTAGE_MAX_MV"
                )
            }
        }

        return violations
    }
}
