package com.omni.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TelemetryValueTest {

    @Test
    fun availableValue_carriesValueAndIsAvailable() {
        val value = TelemetryValue.available(
            value = 42,
            source = MeasurementSource.ACTIVITY_MANAGER,
            timestampEpochMs = 1_000L,
            unit = "count"
        )
        assertEquals(42, value.value)
        assertEquals(Availability.AVAILABLE, value.availability)
        assertTrue(value.isAvailable)
    }

    @Test
    fun availableWithNullValue_isRejected() {
        try {
            TelemetryValue<Int>(null, Availability.AVAILABLE, MeasurementSource.CALCULATED, 1_000L)
            fail("AVAILABLE with null value must be rejected")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun unknownCarriesNoValue_soItCannotRenderAsZero() {
        val value = TelemetryValue.unknown<Double>(
            MeasurementSource.BATTERY_STICKY_BROADCAST,
            1_000L,
            unit = "%"
        )
        assertNull(value.value)
        assertEquals(Availability.UNKNOWN, value.availability)
        assertFalse(value.isAvailable)
    }

    @Test
    fun unavailableAndFailed_areDistinctStates() {
        val unavailable = TelemetryValue.unavailable<String>(
            MeasurementSource.PROCESS_MEMORY_INFO, 1_000L
        )
        val failed = TelemetryValue.failed<String>(
            MeasurementSource.PROCESS_MEMORY_INFO, 1_000L, note = "rejected"
        )
        assertEquals(Availability.UNAVAILABLE, unavailable.availability)
        assertEquals(Availability.FAILED, failed.availability)
        assertNull(unavailable.value)
        assertNull(failed.value)
    }

    @Test
    fun unknownWithValue_isRejected() {
        try {
            TelemetryValue(7, Availability.UNKNOWN, MeasurementSource.CALCULATED, 1_000L)
            fail("UNKNOWN with a value must be rejected")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun nonPositiveTimestamp_isRejected() {
        try {
            TelemetryValue.available(1, MeasurementSource.CALCULATED, 0L)
            fail("timestamp 0 must be rejected")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun failedCopy_downgradesAvailableValue() {
        val original = TelemetryValue.available(150.0, MeasurementSource.BATTERY_STICKY_BROADCAST, 5L)
        val downgraded = original.failed("battery percent 150.0 outside 0..100")
        assertEquals(Availability.FAILED, downgraded.availability)
        assertNull(downgraded.value)
        assertEquals("battery percent 150.0 outside 0..100", downgraded.note)
        // Original is untouched (immutable).
        assertEquals(150.0, original.value)
    }
}
