package com.omni.data.battery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.omni.core.common.TimeProvider
import com.omni.core.model.BatteryTelemetry
import com.omni.domain.BatteryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Battery telemetry from the sticky `ACTION_BATTERY_CHANGED` broadcast,
 * which any normal app may read without permissions.
 *
 * Updates are event-driven: the system delivers a new intent when battery
 * state changes, so OMNI never polls. The receiver is registered only while
 * a collector is active and is always unregistered in `awaitClose`.
 */
@Singleton
class AndroidBatteryRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timeProvider: TimeProvider
) : BatteryRepository {

    override suspend fun getBatteryTelemetry(): BatteryTelemetry {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = context.registerReceiver(null, filter)
            ?: return BatteryTelemetry.unknown(timeProvider.nowEpochMs())
        return sticky.toTelemetry()
    }

    override fun observeBatteryTelemetry(): Flow<BatteryTelemetry> = callbackFlow {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receivedContext: Context?, intent: Intent?) {
                if (intent != null) {
                    trySend(intent.toTelemetry())
                }
            }
        }
        // registerReceiver returns the current sticky intent immediately,
        // which seeds the flow with the latest known state.
        val sticky = context.registerReceiver(receiver, filter)
        if (sticky != null) {
            trySend(sticky.toTelemetry())
        }
        awaitClose { context.unregisterReceiver(receiver) }
    }

    private fun Intent.toTelemetry(): BatteryTelemetry {
        fun extraOrNull(name: String): Int? =
            if (hasExtra(name)) getIntExtra(name, 0) else null

        return BatteryTelemetryMapper.fromRaw(
            level = getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
            scale = getIntExtra(BatteryManager.EXTRA_SCALE, -1),
            statusExtra = extraOrNull(BatteryManager.EXTRA_STATUS),
            pluggedExtra = extraOrNull(BatteryManager.EXTRA_PLUGGED),
            temperatureTenthsCelsius = extraOrNull(BatteryManager.EXTRA_TEMPERATURE),
            voltageMillivolts = extraOrNull(BatteryManager.EXTRA_VOLTAGE),
            technology = getStringExtra(BatteryManager.EXTRA_TECHNOLOGY),
            healthExtra = extraOrNull(BatteryManager.EXTRA_HEALTH),
            timestampEpochMs = timeProvider.nowEpochMs()
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BatteryModule {

    @Binds
    @Singleton
    abstract fun bindBatteryRepository(repository: AndroidBatteryRepository): BatteryRepository
}
