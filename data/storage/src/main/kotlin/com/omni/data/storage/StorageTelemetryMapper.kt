package com.omni.data.storage

import com.omni.core.model.MeasurementSource
import com.omni.core.model.StorageTelemetry
import com.omni.core.model.TelemetryValue
import com.omni.domain.StorageCalculator
import java.io.File

object StorageTelemetryMapper {

    /**
     * Builds [StorageTelemetry] from raw byte counts. Any internally
     * inconsistent reading (e.g. available > total, which some broken
     * `StatFs` results can produce) is marked UNKNOWN instead of being
     * passed through as a plausible-looking number.
     */
    fun fromRaw(
        totalBytes: Long,
        availableBytes: Long,
        ownCacheBytes: Long?,
        timestampEpochMs: Long
    ): StorageTelemetry {
        val source = MeasurementSource.STATFS
        val used = StorageCalculator.usedBytes(totalBytes, availableBytes)
        val percent = StorageCalculator.usedPercent(totalBytes, availableBytes)

        val total: TelemetryValue<Long> = if (totalBytes > 0L) {
            TelemetryValue.available(totalBytes, source, timestampEpochMs, unit = "bytes")
        } else {
            TelemetryValue.unknown(source, timestampEpochMs, unit = "bytes",
                note = "Total capacity not reported")
        }

        val available: TelemetryValue<Long> = if (availableBytes >= 0L && availableBytes <= totalBytes && totalBytes > 0L) {
            TelemetryValue.available(availableBytes, source, timestampEpochMs, unit = "bytes")
        } else {
            TelemetryValue.unknown(source, timestampEpochMs, unit = "bytes",
                note = "Available capacity not reported or inconsistent with total")
        }

        val usedValue: TelemetryValue<Long> = if (used != null) {
            TelemetryValue.available(used, MeasurementSource.CALCULATED, timestampEpochMs, unit = "bytes")
        } else {
            TelemetryValue.unknown(MeasurementSource.CALCULATED, timestampEpochMs, unit = "bytes")
        }

        val usedPercent: TelemetryValue<Double> = if (percent != null) {
            TelemetryValue.available(percent, MeasurementSource.CALCULATED, timestampEpochMs, unit = "%")
        } else {
            TelemetryValue.unknown(MeasurementSource.CALCULATED, timestampEpochMs, unit = "%")
        }

        val ownCache: TelemetryValue<Long> = if (ownCacheBytes != null && ownCacheBytes >= 0L) {
            TelemetryValue.available(
                ownCacheBytes, MeasurementSource.STATFS, timestampEpochMs,
                unit = "bytes"
            )
        } else {
            TelemetryValue.unknown(source, timestampEpochMs, unit = "bytes",
                note = "Own cache size could not be measured")
        }

        return StorageTelemetry(
            totalBytes = total,
            availableBytes = available,
            usedBytes = usedValue,
            usedPercent = usedPercent,
            ownCacheBytes = ownCache
        )
    }

    /**
     * Sums the sizes of files under [root] (OMNI's own cache directory),
     * bounded so a pathological cache cannot stall collection:
     * at most [maxEntries] entries are visited.
     *
     * This measures only OMNI's own files. It is never presented as other
     * apps' storage usage.
     */
    fun measureOwnDirectoryBytes(root: File, maxEntries: Int = 5_000): Long {
        if (!root.exists()) return 0L
        var total = 0L
        var visited = 0
        root.walkTopDown()
            .onEnter { visited < maxEntries }
            .forEach { file ->
                visited++
                if (file.isFile) {
                    total += file.length()
                }
            }
        return total
    }
}
