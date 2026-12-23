package com.omni.domain

import com.omni.core.model.MemoryPressure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetryCalculatorsTest {

    // --- Battery ---

    @Test
    fun batteryPercent_computesFromLevelAndScale() {
        assertEquals(50.0, BatteryCalculator.percentFromLevelAndScale(50, 100)!!, 0.001)
        assertEquals(100.0, BatteryCalculator.percentFromLevelAndScale(100, 100)!!, 0.001)
        assertEquals(0.0, BatteryCalculator.percentFromLevelAndScale(0, 100)!!, 0.001)
        assertEquals(33.333, BatteryCalculator.percentFromLevelAndScale(1, 3)!!, 0.01)
    }

    @Test
    fun batteryPercent_missingOrInvalidInputsReturnNullNotZero() {
        assertNull(BatteryCalculator.percentFromLevelAndScale(-1, 100))
        assertNull(BatteryCalculator.percentFromLevelAndScale(50, -1))
        assertNull(BatteryCalculator.percentFromLevelAndScale(50, 0))
        assertNull(BatteryCalculator.percentFromLevelAndScale(120, 100))
    }

    // --- Memory ---

    @Test
    fun memoryUsed_isTotalMinusAvailable() {
        assertEquals(3_000L, MemoryCalculator.usedBytes(4_000L, 1_000L))
        assertEquals(75.0, MemoryCalculator.usedPercent(4_000L, 1_000L)!!, 0.001)
        assertEquals(0.0, MemoryCalculator.usedPercent(4_000L, 4_000L)!!, 0.001)
        assertEquals(100.0, MemoryCalculator.usedPercent(4_000L, 0L)!!, 0.001)
    }

    @Test
    fun memoryUsed_invalidInputsReturnNull() {
        assertNull(MemoryCalculator.usedBytes(0L, 0L))
        assertNull(MemoryCalculator.usedBytes(1_000L, 2_000L))
        assertNull(MemoryCalculator.usedBytes(1_000L, -5L))
        assertNull(MemoryCalculator.usedPercent(-1L, 0L))
    }

    @Test
    fun memoryPressure_bandsByAvailableFraction() {
        // 100 free of 1000 = 10% available -> HIGH (>=7% and <15%)
        assertEquals(
            MemoryPressure.HIGH,
            MemoryCalculator.pressureFor(1_000L, 100L, lowMemoryFlag = false)
        )
        // 300 free = 30% -> NORMAL
        assertEquals(
            MemoryPressure.NORMAL,
            MemoryCalculator.pressureFor(1_000L, 300L, lowMemoryFlag = false)
        )
        // 200 free = 20% -> MODERATE
        assertEquals(
            MemoryPressure.MODERATE,
            MemoryCalculator.pressureFor(1_000L, 200L, lowMemoryFlag = false)
        )
        // 10 free = 1% -> CRITICAL
        assertEquals(
            MemoryPressure.CRITICAL,
            MemoryCalculator.pressureFor(1_000L, 10L, lowMemoryFlag = false)
        )
    }

    @Test
    fun memoryPressure_lowMemoryFlagForcesCritical() {
        assertEquals(
            MemoryPressure.CRITICAL,
            MemoryCalculator.pressureFor(1_000L, 900L, lowMemoryFlag = true)
        )
    }

    @Test
    fun memoryPressure_invalidInputsAreUnknown() {
        assertEquals(
            MemoryPressure.UNKNOWN,
            MemoryCalculator.pressureFor(0L, 0L, lowMemoryFlag = false)
        )
        assertEquals(
            MemoryPressure.UNKNOWN,
            MemoryCalculator.pressureFor(100L, 200L, lowMemoryFlag = null)
        )
    }

    // --- Storage ---

    @Test
    fun storageUsed_isTotalMinusAvailable() {
        assertEquals(6_000L, StorageCalculator.usedBytes(10_000L, 4_000L))
        assertEquals(60.0, StorageCalculator.usedPercent(10_000L, 4_000L)!!, 0.001)
    }

    @Test
    fun storageUsed_invalidInputsReturnNull() {
        assertNull(StorageCalculator.usedBytes(0L, 0L))
        assertNull(StorageCalculator.usedBytes(100L, 101L))
        assertTrue(StorageCalculator.usedPercent(100L, 50L) != null)
    }
}
