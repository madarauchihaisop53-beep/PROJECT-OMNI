package com.omni.feature.battery

import com.omni.core.model.BatteryStatus
import com.omni.core.model.BatteryTelemetry
import com.omni.core.model.ChargingSource
import com.omni.core.model.MeasurementSource
import com.omni.core.model.TelemetryValue
import com.omni.domain.BatteryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
class BatteryViewModelTest {

    private val now = 1_700_000_000_000L
    private val mainDispatcher = StandardTestDispatcher()

    private fun battery(percent: Double): BatteryTelemetry {
        fun <T> avail(value: T) =
            TelemetryValue.available(value, MeasurementSource.BATTERY_STICKY_BROADCAST, now)
        fun <T> unk() = TelemetryValue.unknown<T>(MeasurementSource.BATTERY_STICKY_BROADCAST, now)
        return BatteryTelemetry(
            percent = avail(percent),
            status = avail(BatteryStatus.DISCHARGING),
            chargingSource = avail(ChargingSource.NOT_PLUGGED),
            pluggedIn = avail(false),
            temperatureCelsius = unk(),
            voltageMillivolts = unk(),
            technology = unk(),
            healthReport = unk()
        )
    }

    private class FakeBatteryRepository(
        initial: BatteryTelemetry,
        private val refreshed: BatteryTelemetry
    ) : BatteryRepository {
        val emitted = MutableStateFlow(initial)
        override suspend fun getBatteryTelemetry(): BatteryTelemetry = refreshed
        override fun observeBatteryTelemetry(): Flow<BatteryTelemetry> = emitted
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun broadcastUpdates_flowIntoUiState() = runTest(mainDispatcher.scheduler) {
        val repo = FakeBatteryRepository(battery(50.0), battery(90.0))
        val viewModel = BatteryViewModel(repo)
        advanceUntilIdle()

        var state = viewModel.uiState.value
        assertTrue(state is BatteryUiState.Loaded)
        assertEquals(50.0, (state as BatteryUiState.Loaded).battery.percent.value!!, 0.001)

        repo.emitted.value = battery(51.0)
        advanceUntilIdle()

        state = viewModel.uiState.value
        assertEquals(51.0, (state as BatteryUiState.Loaded).battery.percent.value!!, 0.001)
    }

    @Test
    fun refresh_reReadsBatteryOnce() = runTest(mainDispatcher.scheduler) {
        val repo = FakeBatteryRepository(battery(50.0), battery(90.0))
        val viewModel = BatteryViewModel(repo)
        advanceUntilIdle()

        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value as BatteryUiState.Loaded
        assertEquals(90.0, state.battery.percent.value!!, 0.001)
    }
}
