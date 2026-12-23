package com.omni.domain

import com.omni.core.model.Availability
import com.omni.core.model.BatteryStatus
import com.omni.core.model.BatteryTelemetry
import com.omni.core.model.ChargingSource
import com.omni.core.model.DeviceInfo
import com.omni.core.model.MeasurementSource
import com.omni.core.model.MemoryTelemetry
import com.omni.core.model.StorageTelemetry
import com.omni.core.model.TelemetrySnapshot
import com.omni.core.model.TelemetryValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetrySanitizerTest {

    private val now = 1_700_000_000_000L

    private fun snapshotWithBatteryPercent(percent: Double): TelemetrySnapshot {
        val battery = BatteryTelemetry(
            percent = TelemetryValue.available(
                percent, MeasurementSource.BATTERY_STICKY_BROADCAST, now
            ),
            status = TelemetryValue.available(
                BatteryStatus.CHARGING, MeasurementSource.BATTERY_STICKY_BROADCAST, now
            ),
            chargingSource = TelemetryValue.available(
                ChargingSource.AC, MeasurementSource.BATTERY_STICKY_BROADCAST, now
            ),
            pluggedIn = TelemetryValue.available(
                true, MeasurementSource.BATTERY_STICKY_BROADCAST, now
            ),
            temperatureCelsius = TelemetryValue.available(
                25.0, MeasurementSource.BATTERY_STICKY_BROADCAST, now
            ),
            voltageMillivolts = TelemetryValue.available(
                4000, MeasurementSource.BATTERY_STICKY_BROADCAST, now
            ),
            technology = TelemetryValue.available(
                "Li-ion", MeasurementSource.BATTERY_STICKY_BROADCAST, now
            ),
            healthReport = TelemetryValue.unknown(
                MeasurementSource.BATTERY_STICKY_BROADCAST, now
            )
        )
        fun <T> u(source: MeasurementSource) = TelemetryValue.unknown<T>(source, now)
        val memory = MemoryTelemetry(
            totalBytes = u(MeasurementSource.ACTIVITY_MANAGER),
            availableBytes = u(MeasurementSource.ACTIVITY_MANAGER),
            usedBytes = u(MeasurementSource.CALCULATED),
            usedPercent = u(MeasurementSource.CALCULATED),
            lowMemoryFlag = u(MeasurementSource.ACTIVITY_MANAGER),
            pressure = u(MeasurementSource.CALCULATED),
            ownAppPssBytes = u(MeasurementSource.PROCESS_MEMORY_INFO)
        )
        val storage = StorageTelemetry(
            totalBytes = u(MeasurementSource.STATFS),
            availableBytes = u(MeasurementSource.STATFS),
            usedBytes = u(MeasurementSource.CALCULATED),
            usedPercent = u(MeasurementSource.CALCULATED),
            ownCacheBytes = u(MeasurementSource.STATFS)
        )
        return TelemetrySnapshot(
            timestampEpochMs = now,
            device = DeviceInfo.unknown(now),
            memory = memory,
            storage = storage,
            battery = battery
        )
    }

    @Test
    fun validSnapshot_passesThroughUnchanged() {
        val snapshot = snapshotWithBatteryPercent(42.0)
        val sanitized = TelemetrySanitizer.sanitize(snapshot, now)
        assertEquals(snapshot, sanitized)
    }

    @Test
    fun outOfRangeBatteryPercent_isDowngradedToFailedNotZero() {
        val snapshot = snapshotWithBatteryPercent(150.0)
        val sanitized = TelemetrySanitizer.sanitize(snapshot, now)

        assertEquals(Availability.FAILED, sanitized.battery.percent.availability)
        assertNull(sanitized.battery.percent.value)
        assertTrue(sanitized.battery.percent.note!!.contains("150.0"))
        // Unaffected measurements stay intact.
        assertEquals(25.0, sanitized.battery.temperatureCelsius.value)
    }
}
