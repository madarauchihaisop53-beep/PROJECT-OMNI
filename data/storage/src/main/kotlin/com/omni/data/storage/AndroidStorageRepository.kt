package com.omni.data.storage

import android.content.Context
import android.os.Environment
import android.os.StatFs
import com.omni.core.common.TimeProvider
import com.omni.core.model.StorageTelemetry
import com.omni.domain.StorageRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Storage capacity of the internal data partition via `StatFs` on
 * `Environment.getDataDirectory()` - a normal, permission-free API.
 *
 * `availableBytes` (not `freeBytes`) is used because it is the space
 * available to this app after system reserved blocks. Only OMNI's own
 * cache directory is measured separately; no other app's private storage
 * is claimed or accessed.
 */
@Singleton
class AndroidStorageRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timeProvider: TimeProvider
) : StorageRepository {

    override suspend fun getStorageTelemetry(): StorageTelemetry = withContext(Dispatchers.IO) {
        val dataDirectory = Environment.getDataDirectory()
        val statFs = StatFs(dataDirectory.absolutePath)
        val ownCacheBytes = StorageTelemetryMapper.measureOwnDirectoryBytes(context.cacheDir)
        StorageTelemetryMapper.fromRaw(
            totalBytes = statFs.totalBytes,
            availableBytes = statFs.availableBytes,
            ownCacheBytes = ownCacheBytes,
            timestampEpochMs = timeProvider.nowEpochMs()
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class StorageModule {

    @Binds
    @Singleton
    abstract fun bindStorageRepository(repository: AndroidStorageRepository): StorageRepository
}
