package com.omni.data.telemetry

import com.omni.core.model.Availability
import com.omni.core.model.MemoryPressure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MemoryTelemetryMapperTest {

    private val ts = 1_700_000_000_000L
    private val gib = 1024L * 1024L * 1024L

    @Test
    fun mapsSystemMemoryAndCalculatesUsed() {
        val memory = MemoryTelemetryMapper.fromRaw(
            totalBytes = 8 * gib,
            availableBytes = 2 * gib,
            lowMemoryFlag = false,
            ownAppPssBytes = 150L * 1024 * 1024,
            timestampEpochMs = ts
        )
        assertEquals(8 * gib, memory.totalBytes.value)
        assertEquals(2 * gib, memory.availableBytes.value)
        assertEquals(6 * gib, memory.usedBytes.value)
        assertEquals(75.0, memory.usedPercent.value!!, 0.001)
        assertEquals(false, memory.lowMemoryFlag.value)
        // 25% available is the NORMAL boundary.
        assertEquals(MemoryPressure.NORMAL, memory.pressure.value)
    }

    @Test
    fun availableGreaterThanTotal_isUnknownNotClamped() {
        val memory = MemoryTelemetryMapper.fromRaw(1_000L, 2_000L, false, null, ts)
        assertEquals(Availability.UNKNOWN, memory.availableBytes.availability)
        assertEquals(Availability.UNKNOWN, memory.usedBytes.availability)
        assertNull(memory.usedBytes.value)
        assertEquals(Availability.UNKNOWN, memory.usedPercent.availability)
    }

    @Test
    fun missingOwnPss_isUnavailableAndSeparateFromSystemValues() {
        val memory = MemoryTelemetryMapper.fromRaw(4 * gib, 1 * gib, false, null, ts)
        assertEquals(Availability.UNAVAILABLE, memory.ownAppPssBytes.availability)
        assertNull(memory.ownAppPssBytes.value)
        // System values are unaffected.
        assertEquals(Availability.AVAILABLE, memory.totalBytes.availability)
    }

    @Test
    fun lowMemoryFlagStillMappableWhenSystemValuesMissing() {
        val memory = MemoryTelemetryMapper.fromRaw(0L, 0L, null, -1L, ts)
        assertEquals(Availability.UNKNOWN, memory.totalBytes.availability)
        assertEquals(Availability.UNKNOWN, memory.lowMemoryFlag.availability)
        assertEquals(Availability.UNKNOWN, memory.pressure.availability)
        assertEquals(Availability.UNAVAILABLE, memory.ownAppPssBytes.availability)
    }
}
