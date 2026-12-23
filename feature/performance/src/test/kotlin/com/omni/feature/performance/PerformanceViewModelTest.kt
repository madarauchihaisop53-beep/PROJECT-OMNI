package com.omni.feature.performance

import com.omni.core.model.DeviceInfo
import com.omni.core.model.MeasurementSource
import com.omni.core.model.MemoryTelemetry
import com.omni.core.model.StorageTelemetry
import com.omni.core.model.TelemetrySnapshot
import com.omni.core.model.TelemetryValue
import com.omni.domain.MemoryRepository
import com.omni.domain.SnapshotRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PerformanceViewModelTest {

    private val mainDispatcher = StandardTestDispatcher()
    private val now = 1_700_000_000_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun <T> unk(source: MeasurementSource) = TelemetryValue.unknown<T>(source, now)

    private fun snapshotWithUsedPercent(percent: Double): TelemetrySnapshot {
        val memory = MemoryTelemetry(
            totalBytes = unk(MeasurementSource.ACTIVITY_MANAGER),
            availableBytes = unk(MeasurementSource.ACTIVITY_MANAGER),
            usedBytes = unk(MeasurementSource.CALCULATED),
            usedPercent = TelemetryValue.available(percent, MeasurementSource.CALCULATED, now),
            lowMemoryFlag = unk(MeasurementSource.ACTIVITY_MANAGER),
            pressure = unk(MeasurementSource.CALCULATED),
            ownAppPssBytes = unk(MeasurementSource.PROCESS_MEMORY_INFO)
        )
        val storage = StorageTelemetry(
            unk(MeasurementSource.STATFS), unk(MeasurementSource.STATFS),
            unk(MeasurementSource.CALCULATED), unk(MeasurementSource.CALCULATED),
            unk(MeasurementSource.STATFS)
        )
        return TelemetrySnapshot(
            timestampEpochMs = now,
            device = DeviceInfo.unknown(now),
            memory = memory,
            storage = storage,
            battery = com.omni.core.model.BatteryTelemetry.unknown(now)
        )
    }

    @Test
    fun history_isReversedOldestFirstForChart() = runTest(mainDispatcher.scheduler) {
        val memory = MemoryTelemetry(
            totalBytes = unk(MeasurementSource.ACTIVITY_MANAGER),
            availableBytes = unk(MeasurementSource.ACTIVITY_MANAGER),
            usedBytes = unk(MeasurementSource.CALCULATED),
            usedPercent = TelemetryValue.available(50.0, MeasurementSource.CALCULATED, now),
            lowMemoryFlag = unk(MeasurementSource.ACTIVITY_MANAGER),
            pressure = unk(MeasurementSource.CALCULATED),
            ownAppPssBytes = unk(MeasurementSource.PROCESS_MEMORY_INFO)
        )
        val memoryRepo = object : MemoryRepository {
            override suspend fun getMemoryTelemetry(): MemoryTelemetry = memory
        }
        // Repository returns newest-first (80, 60, 40); chart needs oldest-first.
        val snapshotRepo = object : SnapshotRepository {
            override suspend fun collectSnapshot(): TelemetrySnapshot = snapshotWithUsedPercent(50.0)
            override suspend fun collectAndPersistSnapshot(): TelemetrySnapshot = snapshotWithUsedPercent(50.0)
            override fun observeLatestSnapshot(): Flow<TelemetrySnapshot?> =
                flowOf(snapshotWithUsedPercent(50.0))
            override suspend fun getSnapshotHistory(limit: Int): List<TelemetrySnapshot> =
                listOf(
                    snapshotWithUsedPercent(80.0),
                    snapshotWithUsedPercent(60.0),
                    snapshotWithUsedPercent(40.0)
                )
        }

        val viewModel = PerformanceViewModel(memoryRepo, snapshotRepo)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is PerformanceUiState.Loaded)
        assertEquals(
            listOf(40f, 60f, 80f),
            (state as PerformanceUiState.Loaded).historyUsedPercent
        )
    }
}
