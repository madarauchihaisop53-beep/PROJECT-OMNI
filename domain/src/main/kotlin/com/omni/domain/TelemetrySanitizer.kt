package com.omni.domain

import com.omni.core.common.TelemetryValidator
import com.omni.core.model.MeasurementField
import com.omni.core.model.TelemetrySnapshot

/**
 * Applies [TelemetryValidator] findings to a snapshot: any measurement that
 * failed validation is downgraded to FAILED with the validator's reason, so
 * invalid data is never persisted or displayed as a real reading.
 *
 * The snapshot timestamp itself is not rewritten (it comes from the injected
 * clock at collection time); all other measurement fields are downgradable.
 */
object TelemetrySanitizer {

    fun sanitize(snapshot: TelemetrySnapshot, nowEpochMs: Long): TelemetrySnapshot {
        val violations = TelemetryValidator.validateSnapshot(snapshot, nowEpochMs)
        if (violations.isEmpty()) return snapshot

        val reasons = violations.associate { it.field to it.message }
        var result = snapshot

        fun reason(field: MeasurementField): String =
            reasons[field] ?: "Failed validation"

        if (MeasurementField.MEMORY_TOTAL_BYTES in reasons) {
            result = result.copy(memory = result.memory.copy(
                totalBytes = result.memory.totalBytes.failed(
                    reason(MeasurementField.MEMORY_TOTAL_BYTES)
                )
            ))
        }
        if (MeasurementField.MEMORY_AVAILABLE_BYTES in reasons) {
            result = result.copy(memory = result.memory.copy(
                availableBytes = result.memory.availableBytes.failed(
                    reason(MeasurementField.MEMORY_AVAILABLE_BYTES)
                )
            ))
        }
        if (MeasurementField.MEMORY_USED_BYTES in reasons) {
            result = result.copy(memory = result.memory.copy(
                usedBytes = result.memory.usedBytes.failed(
                    reason(MeasurementField.MEMORY_USED_BYTES)
                )
            ))
        }
        if (MeasurementField.MEMORY_USED_PERCENT in reasons) {
            result = result.copy(memory = result.memory.copy(
                usedPercent = result.memory.usedPercent.failed(
                    reason(MeasurementField.MEMORY_USED_PERCENT)
                )
            ))
        }
        if (MeasurementField.OWN_APP_PSS_BYTES in reasons) {
            result = result.copy(memory = result.memory.copy(
                ownAppPssBytes = result.memory.ownAppPssBytes.failed(
                    reason(MeasurementField.OWN_APP_PSS_BYTES)
                )
            ))
        }
        if (MeasurementField.STORAGE_TOTAL_BYTES in reasons) {
            result = result.copy(storage = result.storage.copy(
                totalBytes = result.storage.totalBytes.failed(
                    reason(MeasurementField.STORAGE_TOTAL_BYTES)
                )
            ))
        }
        if (MeasurementField.STORAGE_AVAILABLE_BYTES in reasons) {
            result = result.copy(storage = result.storage.copy(
                availableBytes = result.storage.availableBytes.failed(
                    reason(MeasurementField.STORAGE_AVAILABLE_BYTES)
                )
            ))
        }
        if (MeasurementField.STORAGE_USED_BYTES in reasons) {
            result = result.copy(storage = result.storage.copy(
                usedBytes = result.storage.usedBytes.failed(
                    reason(MeasurementField.STORAGE_USED_BYTES)
                )
            ))
        }
        if (MeasurementField.STORAGE_USED_PERCENT in reasons) {
            result = result.copy(storage = result.storage.copy(
                usedPercent = result.storage.usedPercent.failed(
                    reason(MeasurementField.STORAGE_USED_PERCENT)
                )
            ))
        }
        if (MeasurementField.OWN_CACHE_BYTES in reasons) {
            result = result.copy(storage = result.storage.copy(
                ownCacheBytes = result.storage.ownCacheBytes.failed(
                    reason(MeasurementField.OWN_CACHE_BYTES)
                )
            ))
        }
        if (MeasurementField.BATTERY_PERCENT in reasons) {
            result = result.copy(battery = result.battery.copy(
                percent = result.battery.percent.failed(
                    reason(MeasurementField.BATTERY_PERCENT)
                )
            ))
        }
        if (MeasurementField.BATTERY_TEMPERATURE_CELSIUS in reasons) {
            result = result.copy(battery = result.battery.copy(
                temperatureCelsius = result.battery.temperatureCelsius.failed(
                    reason(MeasurementField.BATTERY_TEMPERATURE_CELSIUS)
                )
            ))
        }
        if (MeasurementField.BATTERY_VOLTAGE_MILLIVOLTS in reasons) {
            result = result.copy(battery = result.battery.copy(
                voltageMillivolts = result.battery.voltageMillivolts.failed(
                    reason(MeasurementField.BATTERY_VOLTAGE_MILLIVOLTS)
                )
            ))
        }

        return result
    }
}
