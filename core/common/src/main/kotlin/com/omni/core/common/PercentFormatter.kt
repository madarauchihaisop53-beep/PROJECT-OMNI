package com.omni.core.common

import java.util.Locale

/** Percentage formatting. [double] values are in the 0..100 range. */
object PercentFormatter {

    fun formatPercent(percent: Double, decimals: Int = 1): String {
        require(percent.isFinite() && percent in 0.0..100.0) {
            "percent must be finite and within 0..100, was $percent"
        }
        require(decimals in 0..3) { "decimals must be within 0..3, was $decimals" }
        val pattern = "%.${decimals}f%%"
        return String.format(Locale.US, pattern, percent)
    }

    /** Converts a 0.0..1.0 fraction to a formatted percent string. */
    fun formatFraction(fraction: Double, decimals: Int = 1): String {
        require(fraction.isFinite() && fraction in 0.0..1.0) {
            "fraction must be finite and within 0..1, was $fraction"
        }
        return formatPercent(fraction * 100.0, decimals)
    }
}
