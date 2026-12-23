package com.omni.feature.device

import com.omni.core.model.DeviceInfo
import com.omni.core.model.MeasurementSource
import com.omni.core.model.TelemetryValue
import com.omni.domain.DeviceRepository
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
class DeviceViewModelTest {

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

    private fun device(model: String): DeviceInfo =
        DeviceInfo.unknown(now).copy(
            model = TelemetryValue.available(
                model, MeasurementSource.BUILD_PROPERTIES, now
            )
        )

    @Test
    fun loadsDeviceInfoFromRepository() = runTest(mainDispatcher.scheduler) {
        val repo = object : DeviceRepository {
            override suspend fun getDeviceInfo(): DeviceInfo = device("TestPhone X1")
        }
        val viewModel = DeviceViewModel(repo)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is DeviceUiState.Loaded)
        assertEquals("TestPhone X1", (state as DeviceUiState.Loaded).device.model.value)
    }

    @Test
    fun repositoryFailure_surfacesErrorState() = runTest(mainDispatcher.scheduler) {
        val repo = object : DeviceRepository {
            override suspend fun getDeviceInfo(): DeviceInfo =
                throw IllegalStateException("boom")
        }
        val viewModel = DeviceViewModel(repo)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is DeviceUiState.Error)
        assertEquals("boom", (state as DeviceUiState.Error).message)
    }
}
