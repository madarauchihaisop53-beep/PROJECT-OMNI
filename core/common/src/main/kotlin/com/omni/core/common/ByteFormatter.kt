package com.omni.core.common

import java.util.Locale

/** IEC (binary, 1024-based) byte formatting. Pure function, unit-tested. */
object ByteFormatter {

    private val UNITS = arrayOf("B", "KiB", "MiB", "GiB", "TiB", "PiB")

    /**
     * Formats [bytes] using the largest IEC unit in which the value is >= 1,
     * with at most two significant decimals. Negative inputs are a caller bug
     * and are rejected rather than formatted into a plausible-looking string.
     */
    fun format(bytes: Long): String {
        require(bytes >= 0L) { "bytes must not be negative, was $bytes" }
        if (bytes < 1024L) return "$bytes B"

        var value = bytes.toDouble()
        var unitIndex = 0
        while (value >= 1024.0 && unitIndex < UNITS.lastIndex) {
            value /= 1024.0
            unitIndex++
        }
        return String.format(Locale.US, "%,.2f %s", value, UNITS[unitIndex])
            .replace(Regex("(\\.\\d*?)0+(\\s)"), "$1$2")
            .replace(Regex("\\.(\\s)"), "$1")
    }

    /** Short form for constrained UI surfaces: 1 decimal place, no commas. */
    fun formatShort(bytes: Long): String {
        require(bytes >= 0L) { "bytes must not be negative, was $bytes" }
        if (bytes < 1024L) return "$bytes B"
        var value = bytes.toDouble()
        var unitIndex = 0
        while (value >= 1024.0 && unitIndex < UNITS.lastIndex) {
            value /= 1024.0
            unitIndex++
        }
        return String.format(Locale.US, "%.1f %s", value, UNITS[unitIndex])
    }
}
