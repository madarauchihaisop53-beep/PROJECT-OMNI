package com.omni.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Real Room persistence tests (in-memory database under Robolectric).
 * Covers insert/observe, null handling for unavailable measurements, and
 * both bounded-retention rules.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SnapshotDaoTest {

    private lateinit var database: OmniDatabase
    private lateinit var dao: SnapshotDao

    private fun entity(
        timestamp: Long,
        batteryPercent: Double? = 55.0,
        memoryTotal: Long? = 4_000_000_000L
    ) = SnapshotEntity(
        timestampEpochMs = timestamp,
        manufacturer = "Example",
        brand = "Example",
        model = "TestPhone X1",
        deviceCodename = "testdevice",
        deviceName = "Test Phone",
        androidVersionRelease = "15",
        androidSdkInt = 35,
        hardware = "test-hw",
        board = "testboard",
        productCodename = "testproduct",
        buildId = "ABC1.123",
        buildIncremental = "456",
        buildCodename = "REL",
        securityPatch = "2026-01-05",
        supportedAbis = "arm64-v8a",
        screenWidthPx = 1080,
        screenHeightPx = 2400,
        screenDensityDpi = 440,
        memoryTotalBytes = memoryTotal,
        memoryAvailableBytes = 1_000_000_000L,
        memoryUsedBytes = 3_000_000_000L,
        memoryUsedPercent = 75.0,
        memoryLowFlag = false,
        memoryPressure = "NORMAL",
        memoryAvailability = "AVAILABLE",
        ownAppPssBytes = 120L * 1024 * 1024,
        ownAppPssAvailability = "AVAILABLE",
        storageTotalBytes = 128_000_000_000L,
        storageAvailableBytes = 40_000_000_000L,
        storageUsedBytes = 88_000_000_000L,
        storageUsedPercent = 68.75,
        ownCacheBytes = 5_000_000L,
        storageAvailability = "AVAILABLE",
        batteryPercent = batteryPercent,
        batteryStatus = "CHARGING",
        batteryChargingSource = "USB",
        batteryPluggedIn = true,
        batteryTemperatureCelsius = 31.5,
        batteryVoltageMillivolts = 4100,
        batteryTechnology = "Li-ion",
        batteryHealthReport = "GOOD",
        batteryAvailability = "AVAILABLE"
    )

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            OmniDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.snapshotDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insert_thenObserveLatest_returnsNewest() = runTest {
        dao.insert(entity(timestamp = 1_000L))
        dao.insert(entity(timestamp = 2_000L, batteryPercent = 61.0))

        val latest = dao.observeLatest().first()
        assertEquals(2_000L, latest?.timestampEpochMs)
        assertEquals(61.0, latest?.batteryPercent)
        assertEquals(2, dao.count())
    }

    @Test
    fun unavailableMeasurements_persistAsNullNotZero() = runTest {
        dao.insert(
            entity(timestamp = 5_000L, batteryPercent = null, memoryTotal = null)
        )
        val latest = dao.observeLatest().first()
        assertNull(latest?.batteryPercent)
        assertNull(latest?.memoryTotalBytes)
    }

    @Test
    fun deleteOlderThan_removesOnlyOldRows() = runTest {
        dao.insert(entity(timestamp = 1_000L))
        dao.insert(entity(timestamp = 9_000L))
        dao.deleteOlderThan(5_000L)
        assertEquals(1, dao.count())
        assertEquals(9_000L, dao.observeLatest().first()?.timestampEpochMs)
    }

    @Test
    fun trimToLatest_keepsOnlyNewestRows() = runTest {
        repeat(5) { index -> dao.insert(entity(timestamp = (index + 1) * 1_000L)) }
        dao.trimToLatest(keepLatest = 2)
        assertEquals(2, dao.count())
        val history = dao.latest(limit = 10)
        assertEquals(listOf(5_000L, 4_000L), history.map { it.timestampEpochMs })
        assertTrue(history.all { it.id > 0L })
    }
}
