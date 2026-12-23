package com.omni.core.common

import com.omni.core.model.BatteryStatus
import com.omni.core.model.BatteryTelemetry
import com.omni.core.model.ChargingSource
import com.omni.core.model.DeviceInfo
import com.omni.core.model.MeasurementField
import com.omni.core.model.MeasurementSource
import com.omni.core.model.MemoryPressure
import com.omni.core.model.MemoryTelemetry
import com.omni.core.model.StorageTelemetry
import com.omni.core.model.TelemetrySnapshot
import com.omni.core.model.TelemetryValue
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetryValidatorTest {

    private val now = 1_700_000_000_000L

    private fun availOf(value: Double) =
        TelemetryValue.available(value, MeasurementSource.BATTERY_STICKY_BROADCAST, now)

    private fun snapshotWith(
        batteryPercent: Double = 50.0,
        batteryTemp: Double = 25.0,
        memoryTotal: Long = 4_000L,
        memoryAvailable: Long = 1_000L,
        storageTotal: Long = 10_000L,
        storageAvailable: Long = 4_000L
    ): TelemetrySnapshot {
        val device = DeviceInfo.unknown(now)
        val memory = MemoryTelemetry(
            totalBytes = TelemetryValue.available(memoryTotal, MeasurementSource.ACTIVITY_MANAGER, now),
            availableBytes = TelemetryValue.available(
                memoryAvailable, MeasurementSource.ACTIVITY_MANAGER, now
            ),
            usedBytes = TelemetryValue.available(
                3_000L, MeasurementSource.CALCULATED, now
            ),
            usedPercent = TelemetryValue.available(75.0, MeasurementSource.CALCULATED, now),
            lowMemoryFlag = TelemetryValue.available(
                false, MeasurementSource.ACTIVITY_MANAGER, now
            ),
            pressure = TelemetryValue.available(
                MemoryPressure.NORMAL, MeasurementSource.CALCULATED, now
            ),
            ownAppPssBytes = TelemetryValue.available(
                100L * 1024 * 1024, MeasurementSource.PROCESS_MEMORY_INFO, now
            )
        )
        val storage = StorageTelemetry(
            totalBytes = TelemetryValue.available(storageTotal, MeasurementSource.STATFS, now),
            availableBytes = TelemetryValue.available(
                storageAvailable, MeasurementSource.STATFS, now
            ),
            usedBytes = TelemetryValue.available(6_000L, MeasurementSource.CALCULATED, now),
            usedPercent = TelemetryValue.available(60.0, MeasurementSource.CALCULATED, now),
            ownCacheBytes = TelemetryValue.available(1024L, MeasurementSource.STATFS, now)
        )
        val battery = BatteryTelemetry(
            percent = availOf(batteryPercent),
            status = TelemetryValue.available(
                BatteryStatus.CHARGING, MeasurementSource.BATTERY_STICKY_BROADCAST, now
            ),
            chargingSource = TelemetryValue.available(
                ChargingSource.USB, MeasurementSource.BATTERY_STICKY_BROADCAST, now
            ),
            pluggedIn = TelemetryValue.available(
                true, MeasurementSource.BATTERY_STICKY_BROADCAST, now
            ),
            temperatureCelsius = availOf(batteryTemp),
            voltageMillivolts = TelemetryValue.available(
                3900, MeasurementSource.BATTERY_STICKY_BROADCAST, now
            ),
            technology = TelemetryValue.available(
                "Li-ion", MeasurementSource.BATTERY_STICKY_BROADCAST, now
            ),
            healthReport = TelemetryValue.unknown(
                MeasurementSource.BATTERY_STICKY_BROADCAST, now
            )
        )
        return TelemetrySnapshot(
            timestampEpochMs = now,
            device = device,
            memory = memory,
            storage = storage,
            battery = battery
        )
    }

    @Test
    fun validSnapshot_hasNoViolations() {
        val violations = TelemetryValidator.validateSnapshot(snapshotWith(), now)
        assertTrue("expected no violations, got $violations", violations.isEmpty())
    }

    @Test
    fun batteryPercentAbove100_isFlagged() {
        val violations = TelemetryValidator.validateSnapshot(
            snapshotWith(batteryPercent = 150.0), now
        )
        assertTrue(violations.any { it.field == MeasurementField.BATTERY_PERCENT })
    }

    @Test
    fun batteryPercentNegative_isFlagged() {
        val violations = TelemetryValidator.validateSnapshot(
            snapshotWith(batteryPercent = -1.0), now
        )
        assertTrue(violations.any { it.field == MeasurementField.BATTERY_PERCENT })
    }

    @Test
    fun implausibleTemperature_isFlagged() {
        val violations = TelemetryValidator.validateSnapshot(
            snapshotWith(batteryTemp = 250.0), now
        )
        assertTrue(
            violations.any { it.field == MeasurementField.BATTERY_TEMPERATURE_CELSIUS }
        )
    }

    @Test
    fun availableMemoryGreaterThanTotal_isFlagged() {
        val violations = TelemetryValidator.validateSnapshot(
            snapshotWith(memoryTotal = 1_000L, memoryAvailable = 2_000L), now
        )
        assertTrue(violations.any { it.field == MeasurementField.MEMORY_AVAILABLE_BYTES })
    }

    @Test
    fun availableStorageGreaterThanTotal_isFlagged() {
        val violations = TelemetryValidator.validateSnapshot(
            snapshotWith(storageTotal = 1_000L, storageAvailable = 9_999L), now
        )
        assertTrue(violations.any { it.field == MeasurementField.STORAGE_AVAILABLE_BYTES })
    }

    @Test
    fun futureTimestamp_isFlagged() {
        val snapshot = snapshotWith().copy(timestampEpochMs = now + 60 * 60 * 1000L)
        val violations = TelemetryValidator.validateSnapshot(snapshot, now)
        assertTrue(violations.any { it.field == MeasurementField.SNAPSHOT_TIMESTAMP })
    }
}
