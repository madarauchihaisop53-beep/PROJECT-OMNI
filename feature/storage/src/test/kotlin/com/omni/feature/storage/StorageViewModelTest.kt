package com.omni.feature.storage

import com.omni.core.model.MeasurementSource
import com.omni.core.model.StorageTelemetry
import com.omni.core.model.TelemetryValue
import com.omni.domain.StorageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class StorageViewModelTest {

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

    @Test
    fun loadsStorageFromRepository() = runTest(mainDispatcher.scheduler) {
        fun <T> unk(source: MeasurementSource) = TelemetryValue.unknown<T>(source, now)
        val storage = StorageTelemetry(
            totalBytes = TelemetryValue.available(128_000L, MeasurementSource.STATFS, now),
            availableBytes = unk(MeasurementSource.STATFS),
            usedBytes = unk(MeasurementSource.CALCULATED),
            usedPercent = unk(MeasurementSource.CALCULATED),
            ownCacheBytes = unk(MeasurementSource.STATFS)
        )
        val repo = object : StorageRepository {
            override suspend fun getStorageTelemetry(): StorageTelemetry = storage
        }
        val viewModel = StorageViewModel(repo)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is StorageUiState.Loaded)
        assertEquals(128_000L, (state as StorageUiState.Loaded).storage.totalBytes.value)
    }
}
