package com.omni.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class FormattingTest {

    @Test
    fun byteFormatter_bytesStayInBytes() {
        assertEquals("0 B", ByteFormatter.format(0L))
        assertEquals("512 B", ByteFormatter.format(512L))
        assertEquals("1023 B", ByteFormatter.format(1023L))
    }

    @Test
    fun byteFormatter_usesBinaryUnits() {
        assertEquals("1 KiB", ByteFormatter.format(1024L))
        assertEquals("1.5 KiB", ByteFormatter.format(1536L))
        assertEquals("1 MiB", ByteFormatter.format(1024L * 1024L))
        val eightGib = 8L * 1024L * 1024L * 1024L
        assertEquals("8 GiB", ByteFormatter.format(eightGib))
    }

    @Test
    fun byteFormatter_rejectsNegative() {
        try {
            ByteFormatter.format(-1L)
            fail("negative byte count must be rejected")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun byteFormatterShort_oneDecimal() {
        val sixGib = 6L * 1024L * 1024L * 1024L
        assertEquals("6.0 GiB", ByteFormatter.formatShort(sixGib))
        assertEquals("512 B", ByteFormatter.formatShort(512L))
    }

    @Test
    fun percentFormatter_formatsRange() {
        assertEquals("0.0%", PercentFormatter.formatPercent(0.0))
        assertEquals("42.5%", PercentFormatter.formatPercent(42.5))
        assertEquals("100%", PercentFormatter.formatPercent(100.0, decimals = 0))
        assertEquals("50.0%", PercentFormatter.formatFraction(0.5))
    }

    @Test
    fun percentFormatter_rejectsOutOfRange() {
        listOf(-0.1, 100.1, Double.NaN, Double.POSITIVE_INFINITY).forEach { bad ->
            try {
                PercentFormatter.formatPercent(bad)
                fail("percent $bad must be rejected")
            } catch (expected: IllegalArgumentException) {
                // expected
            }
        }
    }
}
