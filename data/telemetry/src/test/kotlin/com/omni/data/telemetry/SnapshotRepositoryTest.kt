package com.omni.data.telemetry

import com.omni.core.common.TimeProvider
import com.omni.core.database.SnapshotDao
import com.omni.core.database.SnapshotEntity
import com.omni.core.model.Availability
import com.omni.core.model.BatteryStatus
import com.omni.core.model.BatteryTelemetry
import com.omni.core.model.ChargingSource
import com.omni.core.model.DeviceInfo
import com.omni.core.model.MeasurementSource
import com.omni.core.model.MemoryTelemetry
import com.omni.core.model.StorageTelemetry
import com.omni.core.model.TelemetryValue
import com.omni.domain.BatteryRepository
import com.omni.domain.DeviceRepository
import com.omni.domain.MemoryRepository
import com.omni.domain.SnapshotRepository
import com.omni.domain.StorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** In-memory fake DAO - exercises repository persistence logic without Room. */
private class FakeSnapshotDao : SnapshotDao {
    val rows = mutableListOf<SnapshotEntity>()
    private val latestFlow = MutableStateFlow<SnapshotEntity?>(null)
    private var nextId = 1L

    private fun newestOrNull(): SnapshotEntity? =
        rows.maxWithOrNull(
            compareBy<SnapshotEntity> { it.timestampEpochMs }.thenBy { it.id }
        )

    override suspend fun insert(entity: SnapshotEntity): Long {
        val stored = entity.copy(id = nextId++)
        rows += stored
        latestFlow.value = newestOrNull()
        return stored.id
    }

    override fun observeLatest(): Flow<SnapshotEntity?> = latestFlow

    override suspend fun latest(limit: Int): List<SnapshotEntity> =
        rows.sortedWith(compareByDescending<SnapshotEntity> { it.timestampEpochMs }.thenByDescending { it.id })
            .take(limit)

    override suspend fun count(): Int = rows.size

    override suspend fun deleteOlderThan(olderThanEpochMs: Long) {
        rows.removeAll { it.timestampEpochMs < olderThanEpochMs }
        latestFlow.value = newestOrNull()
    }

    override suspend fun trimToLatest(keepLatest: Int) {
        val keep = latest(keepLatest).map { it.id }.toSet()
        rows.removeAll { it.id !in keep }
        latestFlow.value = newestOrNull()
    }
}

class SnapshotRepositoryTest {

    private val now = 1_700_000_000_000L
    private val timeProvider = TimeProvider { now }

    private fun <T> avail(value: T, source: MeasurementSource) =
        TelemetryValue.available(value, source, now)

    private fun fakeDevice() = DeviceInfo.unknown(now).copy(
        manufacturer = avail("ExampleCorp", MeasurementSource.BUILD_PROPERTIES),
        model = avail("TestPhone X1", MeasurementSource.BUILD_PROPERTIES),
        androidVersionRelease = avail("15", MeasurementSource.BUILD_PROPERTIES),
        androidSdkInt = avail(35, MeasurementSource.BUILD_PROPERTIES)
    )

    private fun fakeMemory() = MemoryTelemetry(
        totalBytes = avail(8_000_000_000L, MeasurementSource.ACTIVITY_MANAGER),
        availableBytes = avail(2_000_000_000L, MeasurementSource.ACTIVITY_MANAGER),
        usedBytes = avail(6_000_000_000L, MeasurementSource.CALCULATED),
        usedPercent = avail(75.0, MeasurementSource.CALCULATED),
        lowMemoryFlag = avail(false, MeasurementSource.ACTIVITY_MANAGER),
        pressure = avail(
            com.omni.core.model.MemoryPressure.NORMAL, MeasurementSource.CALCULATED
        ),
        ownAppPssBytes = avail(100L * 1024 * 1024, MeasurementSource.PROCESS_MEMORY_INFO)
    )

    private fun fakeStorage() = StorageTelemetry(
        totalBytes = avail(128_000_000_000L, MeasurementSource.STATFS),
        availableBytes = avail(32_000_000_000L, MeasurementSource.STATFS),
        usedBytes = avail(96_000_000_000L, MeasurementSource.CALCULATED),
        usedPercent = avail(75.0, MeasurementSource.CALCULATED),
        ownCacheBytes = avail(1_000_000L, MeasurementSource.STATFS)
    )

    private fun fakeBattery(percent: Double = 66.0) = BatteryTelemetry(
        percent = avail(percent, MeasurementSource.BATTERY_STICKY_BROADCAST),
        status = avail(BatteryStatus.CHARGING, MeasurementSource.BATTERY_STICKY_BROADCAST),
        chargingSource = avail(ChargingSource.USB, MeasurementSource.BATTERY_STICKY_BROADCAST),
        pluggedIn = avail(true, MeasurementSource.BATTERY_STICKY_BROADCAST),
        temperatureCelsius = avail(30.0, MeasurementSource.BATTERY_STICKY_BROADCAST),
        voltageMillivolts = avail(4100, MeasurementSource.BATTERY_STICKY_BROADCAST),
        technology = avail("Li-ion", MeasurementSource.BATTERY_STICKY_BROADCAST),
        healthReport = TelemetryValue.unknown(MeasurementSource.BATTERY_STICKY_BROADCAST, now)
    )

    private fun repository(
        dao: FakeSnapshotDao,
        battery: BatteryTelemetry = fakeBattery()
    ) = SnapshotRepositoryImpl(
        deviceRepository = object : DeviceRepository {
            override suspend fun getDeviceInfo(): DeviceInfo = fakeDevice()
        },
        memoryRepository = object : MemoryRepository {
            override suspend fun getMemoryTelemetry(): MemoryTelemetry = fakeMemory()
        },
        storageRepository = object : StorageRepository {
            override suspend fun getStorageTelemetry(): StorageTelemetry = fakeStorage()
        },
        batteryRepository = object : BatteryRepository {
            override suspend fun getBatteryTelemetry(): BatteryTelemetry = battery
            override fun observeBatteryTelemetry(): Flow<BatteryTelemetry> = flowOf(battery)
        },
        snapshotDao = dao,
        timeProvider = timeProvider
    )

    @Test
    fun collectAndPersist_storesValidatedSnapshotAndReturnsId() = runTest {
        val dao = FakeSnapshotDao()
        val repo = repository(dao)

        val snapshot = repo.collectAndPersistSnapshot()

        assertTrue(snapshot.id > 0L)
        assertEquals(1, dao.count())
        assertEquals(now, snapshot.timestampEpochMs)
        assertEquals("TestPhone X1", snapshot.device.model.value)
        assertEquals(66.0, snapshot.battery.percent.value!!, 0.001)

        val latest = repo.observeLatestSnapshot().first()
        assertEquals(snapshot.id, latest?.id)
        val restored = latest ?: throw AssertionError("expected a persisted snapshot")
        assertEquals(66.0, restored.battery.percent.value!!, 0.001)
        assertEquals("TestPhone X1", restored.device.model.value)
        assertEquals(75.0, restored.storage.usedPercent.value!!, 0.001)
    }

    @Test
    fun collectAndPersist_outOfRangeBattery_isSanitisedBeforeStorage() = runTest {
        val dao = FakeSnapshotDao()
        val repo = repository(dao, battery = fakeBattery(percent = 250.0))

        val snapshot = repo.collectAndPersistSnapshot()

        assertEquals(Availability.FAILED, snapshot.battery.percent.availability)
        assertNull(snapshot.battery.percent.value)

        val stored = dao.latest(1).single()
        assertNull("invalid percent must not be persisted", stored.batteryPercent)
        assertEquals(Availability.FAILED.name, stored.batteryAvailability)
    }

    @Test
    fun unknownMeasurements_roundTripAsUnknownNotZero() = runTest {
        val dao = FakeSnapshotDao()
        val repo = repository(dao)

        repo.collectAndPersistSnapshot()
        val restored = repo.observeLatestSnapshot().first()!!

        // healthReport was UNKNOWN with no value at collection time.
        assertEquals(Availability.UNKNOWN, restored.battery.healthReport.availability)
        assertNull(restored.battery.healthReport.value)
        // Available values survive the round trip.
        assertEquals(30.0, restored.battery.temperatureCelsius.value!!, 0.001)
        assertEquals(100L * 1024 * 1024, restored.memory.ownAppPssBytes.value)
    }

    @Test
    fun history_isBoundedAndNewestFirst() = runTest {
        val dao = FakeSnapshotDao()
        val repo = repository(dao)
        repeat(3) { repo.collectAndPersistSnapshot() }

        assertEquals(3, dao.count())
        val history = repo.getSnapshotHistory(limit = 2)
        assertEquals(2, history.size)
        assertTrue(history.all { it.timestampEpochMs == now })
        assertTrue(history[0].id > history[1].id)
    }

    @Test
    fun retentionConstants_areBounded() {
        assertEquals(200, SnapshotRepository.MAX_RETAINED_SNAPSHOTS)
        assertTrue(SnapshotRepository.MAX_SNAPSHOT_AGE_MS > 0L)
        assertTrue(SnapshotRepository.MAX_SNAPSHOT_AGE_MS < 400L * 24 * 60 * 60 * 1000)
    }
}
