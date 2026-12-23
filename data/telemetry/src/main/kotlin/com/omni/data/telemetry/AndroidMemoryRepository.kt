package com.omni.data.telemetry

import android.app.ActivityManager
import android.content.Context
import android.os.Process
import com.omni.core.common.TimeProvider
import com.omni.core.model.MemoryTelemetry
import com.omni.domain.MemoryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * System-wide memory via `ActivityManager.getMemoryInfo`, plus OMNI's own
 * process PSS via `getProcessMemoryInfo` for the `myPid()` process only.
 *
 * No other app's memory is queried or implied: Android does not expose
 * trustworthy per-app RAM attribution to normal apps, so OMNI never
 * presents any.
 */
@Singleton
class AndroidMemoryRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timeProvider: TimeProvider
) : MemoryRepository {

    override suspend fun getMemoryTelemetry(): MemoryTelemetry {
        val activityManager =
            context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return MemoryTelemetry.unavailable(timeProvider.nowEpochMs())

        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)

        val ownPssBytes: Long? = try {
            val infos = activityManager.getProcessMemoryInfo(intArrayOf(Process.myPid()))
            val totalPssKb = infos?.firstOrNull()?.totalPss
            totalPssKb?.let { it.toLong() * 1024L }
        } catch (e: Exception) {
            null
        }

        return MemoryTelemetryMapper.fromRaw(
            totalBytes = memoryInfo.totalMem,
            availableBytes = memoryInfo.availMem,
            lowMemoryFlag = memoryInfo.lowMemory,
            ownAppPssBytes = ownPssBytes,
            timestampEpochMs = timeProvider.nowEpochMs()
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class MemoryModule {

    @Binds
    @Singleton
    abstract fun bindMemoryRepository(repository: AndroidMemoryRepository): MemoryRepository
}
