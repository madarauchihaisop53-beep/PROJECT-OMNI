package com.omni.domain

import com.omni.core.model.MemoryPressure

/**
 * Pure calculation helpers shared by the data-layer mappers and unit tests.
 * Returning null means "cannot be calculated from these inputs" - callers
 * must surface that as UNKNOWN, never as zero.
 */
object BatteryCalculator {

    /**
     * Battery percentage from a `level`/`scale` pair (as reported by the
     * sticky `ACTION_BATTERY_CHANGED` intent). Returns null when either
     * input is missing/invalid instead of fabricating a percentage.
     */
    fun percentFromLevelAndScale(level: Int, scale: Int): Double? {
        if (level < 0 || scale <= 0 || level > scale) return null
        return level * 100.0 / scale
    }
}

object MemoryCalculator {

    fun usedBytes(totalBytes: Long, availableBytes: Long): Long? {
        if (totalBytes <= 0L || availableBytes < 0L || availableBytes > totalBytes) return null
        return totalBytes - availableBytes
    }

    /** Used memory as a percent (0..100). Null when inputs are unusable. */
    fun usedPercent(totalBytes: Long, availableBytes: Long): Double? {
        val used = usedBytes(totalBytes, availableBytes) ?: return null
        return used * 100.0 / totalBytes
    }

    /**
     * Derives a pressure band from the available fraction.
     *
     * Note: "available" from Android includes reclaimable cache, so these
     * thresholds are intentionally conservative and the result is presented
     * in the UI as an indicator over the raw numbers, never as a precise
     * system measurement. A system `lowMemory` flag forces at least HIGH.
     */
    fun pressureFor(totalBytes: Long, availableBytes: Long, lowMemoryFlag: Boolean?): MemoryPressure {
        if (totalBytes <= 0L || availableBytes < 0L || availableBytes > totalBytes) {
            return MemoryPressure.UNKNOWN
        }
        if (lowMemoryFlag == true) return MemoryPressure.CRITICAL

        val availableFraction = availableBytes.toDouble() / totalBytes.toDouble()
        return when {
            availableFraction >= 0.25 -> MemoryPressure.NORMAL
            availableFraction >= 0.15 -> MemoryPressure.MODERATE
            availableFraction >= 0.07 -> MemoryPressure.HIGH
            else -> MemoryPressure.CRITICAL
        }
    }
}

object StorageCalculator {

    fun usedBytes(totalBytes: Long, availableBytes: Long): Long? {
        if (totalBytes <= 0L || availableBytes < 0L || availableBytes > totalBytes) return null
        return totalBytes - availableBytes
    }

    fun usedPercent(totalBytes: Long, availableBytes: Long): Double? {
        val used = usedBytes(totalBytes, availableBytes) ?: return null
        return used * 100.0 / totalBytes
    }
}
