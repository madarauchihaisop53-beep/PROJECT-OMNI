package com.omni.feature.dashboard

import com.omni.core.model.BatteryStatus
import com.omni.core.model.BatteryTelemetry
import com.omni.core.model.ChargingSource
import com.omni.core.model.DeviceInfo
import com.omni.core.model.MeasurementSource
import com.omni.core.model.MemoryTelemetry
import com.omni.core.model.StorageTelemetry
import com.omni.core.model.TelemetrySnapshot
import com.omni.core.model.TelemetryValue
import com.omni.domain.BatteryRepository
import com.omni.domain.SnapshotRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
class DashboardViewModelTest {

    private val now = 1_700_000_000_000L
    private val mainDispatcher = StandardTestDispatcher()

    private fun <T> avail(value: T) =
        TelemetryValue.available(value, MeasurementSource.BATTERY_STICKY_BROADCAST, now)

    private fun battery(percent: Double = 66.0): BatteryTelemetry = BatteryTelemetry(
        percent = avail(percent),
        status = avail(BatteryStatus.CHARGING),
        chargingSource = avail(ChargingSource.USB),
        pluggedIn = avail(true),
        temperatureCelsius = avail(30.0),
        voltageMillivolts = avail(4100),
        technology = avail("Li-ion"),
        healthReport = TelemetryValue.unknown(MeasurementSource.BATTERY_STICKY_BROADCAST, now)
    )

    private fun snapshot(percent: Double = 66.0): TelemetrySnapshot {
        fun <T> u(source: MeasurementSource) = TelemetryValue.unknown<T>(source, now)
        val memory = MemoryTelemetry(
            u(MeasurementSource.ACTIVITY_MANAGER), u(MeasurementSource.ACTIVITY_MANAGER),
            u(MeasurementSource.CALCULATED), u(MeasurementSource.CALCULATED),
            u(MeasurementSource.ACTIVITY_MANAGER), u(MeasurementSource.CALCULATED),
            u(MeasurementSource.PROCESS_MEMORY_INFO)
        )
        val storage = StorageTelemetry(
            u(MeasurementSource.STATFS), u(MeasurementSource.STATFS),
            u(MeasurementSource.CALCULATED), u(MeasurementSource.CALCULATED),
            u(MeasurementSource.STATFS)
        )
        return TelemetrySnapshot(
            timestampEpochMs = now,
            device = DeviceInfo.unknown(now),
            memory = memory,
            storage = storage,
            battery = battery(percent)
        )
    }

    private class FakeSnapshotRepository(
        initial: TelemetrySnapshot?,
        private val toPersist: TelemetrySnapshot
    ) : SnapshotRepository {
        val latest = MutableStateFlow(initial)
        var persistCalls = 0

        override suspend fun collectSnapshot(): TelemetrySnapshot = toPersist

        override suspend fun collectAndPersistSnapshot(): TelemetrySnapshot {
            persistCalls++
            latest.value = toPersist
            return toPersist
        }

        override fun observeLatestSnapshot(): Flow<TelemetrySnapshot?> = latest
        override suspend fun getSnapshotHistory(limit: Int): List<TelemetrySnapshot> =
            listOfNotNull(latest.value)
    }

    private class FakeBatteryRepository(
        private val battery: BatteryTelemetry
    ) : BatteryRepository {
        override suspend fun getBatteryTelemetry(): BatteryTelemetry = battery
        override fun observeBatteryTelemetry(): Flow<BatteryTelemetry> = flowOf(battery)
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
    fun firstLaunchWithNoHistory_collectsAndPersistsSnapshot() = runTest(mainDispatcher.scheduler) {
        val snapshots = FakeSnapshotRepository(initial = null, toPersist = snapshot())
        val viewModel = DashboardViewModel(snapshots, FakeBatteryRepository(battery()))

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is DashboardUiState.Loaded)
        assertEquals(66.0, (state as DashboardUiState.Loaded).liveBattery.percent.value!!, 0.001)
        assertEquals(1, snapshots.persistCalls)
    }

    @Test
    fun existingHistory_doesNotAutoCollectOnLaunch() = runTest(mainDispatcher.scheduler) {
        val snapshots = FakeSnapshotRepository(initial = snapshot(), toPersist = snapshot())
        val viewModel = DashboardViewModel(snapshots, FakeBatteryRepository(battery()))

        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is DashboardUiState.Loaded)
        assertEquals(0, snapshots.persistCalls)
    }

    @Test
    fun refresh_persistsFreshSnapshot() = runTest(mainDispatcher.scheduler) {
        val snapshots = FakeSnapshotRepository(initial = snapshot(), toPersist = snapshot(percent = 70.0))
        val viewModel = DashboardViewModel(snapshots, FakeBatteryRepository(battery()))
        advanceUntilIdle()

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(1, snapshots.persistCalls)
        val state = viewModel.uiState.value as DashboardUiState.Loaded
        assertEquals(70.0, state.snapshot.battery.percent.value!!, 0.001)
    }
}
