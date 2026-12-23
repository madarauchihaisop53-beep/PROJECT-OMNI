package com.omni.data.storage

import com.omni.core.model.Availability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.nio.file.Files

class StorageTelemetryMapperTest {

    private val ts = 1_700_000_000_000L

    @Test
    fun computesUsedAndPercentFromTotalAndAvailable() {
        val storage = StorageTelemetryMapper.fromRaw(
            totalBytes = 128_000L,
            availableBytes = 32_000L,
            ownCacheBytes = 500L,
            timestampEpochMs = ts
        )
        assertEquals(128_000L, storage.totalBytes.value)
        assertEquals(32_000L, storage.availableBytes.value)
        assertEquals(96_000L, storage.usedBytes.value)
        assertEquals(75.0, storage.usedPercent.value!!, 0.001)
        assertEquals(500L, storage.ownCacheBytes.value)
        assertEquals(Availability.AVAILABLE, storage.totalBytes.availability)
    }

    @Test
    fun availableGreaterThanTotal_isUnknownNotPlausibleNumbers() {
        val storage = StorageTelemetryMapper.fromRaw(1_000L, 2_000L, 0L, ts)
        assertEquals(Availability.UNKNOWN, storage.availableBytes.availability)
        assertEquals(Availability.UNKNOWN, storage.usedBytes.availability)
        assertEquals(Availability.UNKNOWN, storage.usedPercent.availability)
        assertNull(storage.usedBytes.value)
    }

    @Test
    fun zeroTotal_isUnknown() {
        val storage = StorageTelemetryMapper.fromRaw(0L, 0L, null, ts)
        assertEquals(Availability.UNKNOWN, storage.totalBytes.availability)
        assertEquals(Availability.UNKNOWN, storage.ownCacheBytes.availability)
    }

    @Test
    fun fullAndEmptyEdgeCases() {
        val full = StorageTelemetryMapper.fromRaw(100L, 0L, 0L, ts)
        assertEquals(100.0, full.usedPercent.value!!, 0.001)

        val empty = StorageTelemetryMapper.fromRaw(100L, 100L, 0L, ts)
        assertEquals(0.0, empty.usedPercent.value!!, 0.001)
        assertEquals(0L, empty.usedBytes.value)
    }

    @Test
    fun measureOwnDirectory_sumsOnlyOwnFiles() {
        val dir = Files.createTempDirectory("omni-cache-test").toFile()
        try {
            File(dir, "a.bin").writeBytes(ByteArray(100))
            val nested = File(dir, "sub").apply { mkdirs() }
            File(nested, "b.bin").writeBytes(ByteArray(250))
            assertEquals(350L, StorageTelemetryMapper.measureOwnDirectoryBytes(dir))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun measureOwnDirectory_missingDirectoryIsZero() {
        assertEquals(
            0L,
            StorageTelemetryMapper.measureOwnDirectoryBytes(File("/nonexistent/omni"))
        )
    }
}
