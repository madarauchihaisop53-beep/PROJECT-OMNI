package com.omni.data.telemetry

import com.omni.core.common.TimeProvider
import com.omni.core.database.SnapshotDao
import com.omni.core.model.TelemetrySnapshot
import com.omni.domain.BatteryRepository
import com.omni.domain.DeviceRepository
import com.omni.domain.MemoryRepository
import com.omni.domain.SnapshotRepository
import com.omni.domain.StorageRepository
import com.omni.domain.TelemetrySanitizer
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Orchestrates one-shot collection from the four domain repositories,
 * validates the result, persists it to Room and enforces bounded retention
 * (at most [SnapshotRepository.MAX_RETAINED_SNAPSHOTS] rows, nothing older
 * than [SnapshotRepository.MAX_SNAPSHOT_AGE_MS]).
 *
 * Collection happens on demand (app launch with no history, or an explicit
 * user refresh) - there is no periodic/background collection in Phase 1, so
 * OMNI performs no hidden background work and drains no battery polling.
 */
@Singleton
class SnapshotRepositoryImpl @Inject constructor(
    private val deviceRepository: DeviceRepository,
    private val memoryRepository: MemoryRepository,
    private val storageRepository: StorageRepository,
    private val batteryRepository: BatteryRepository,
    private val snapshotDao: SnapshotDao,
    private val timeProvider: TimeProvider
) : SnapshotRepository {

    override suspend fun collectSnapshot(): TelemetrySnapshot = withContext(Dispatchers.IO) {
        val timestamp = timeProvider.nowEpochMs()
        val raw = TelemetrySnapshot(
            timestampEpochMs = timestamp,
            device = deviceRepository.getDeviceInfo(),
            memory = memoryRepository.getMemoryTelemetry(),
            storage = storageRepository.getStorageTelemetry(),
            battery = batteryRepository.getBatteryTelemetry()
        )
        TelemetrySanitizer.sanitize(raw, timestamp)
    }

    override suspend fun collectAndPersistSnapshot(): TelemetrySnapshot {
        val snapshot = collectSnapshot()
        val entity = SnapshotMapper.toEntity(snapshot)
        val generatedId = snapshotDao.insert(entity)

        val cutoff = snapshot.timestampEpochMs - SnapshotRepository.MAX_SNAPSHOT_AGE_MS
        if (cutoff > 0L) {
            snapshotDao.deleteOlderThan(cutoff)
        }
        snapshotDao.trimToLatest(SnapshotRepository.MAX_RETAINED_SNAPSHOTS)

        return snapshot.copy(id = generatedId)
    }

    override fun observeLatestSnapshot(): Flow<TelemetrySnapshot?> =
        snapshotDao.observeLatest().map { entity ->
            entity?.let { SnapshotMapper.fromEntity(it) }
        }

    override suspend fun getSnapshotHistory(limit: Int): List<TelemetrySnapshot> {
        val boundedLimit = limit.coerceIn(1, SnapshotRepository.MAX_RETAINED_SNAPSHOTS)
        return withContext(Dispatchers.IO) {
            snapshotDao.latest(boundedLimit).map { SnapshotMapper.fromEntity(it) }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SnapshotModule {

    @Binds
    @Singleton
    abstract fun bindSnapshotRepository(
        repository: SnapshotRepositoryImpl
    ): SnapshotRepository
}
