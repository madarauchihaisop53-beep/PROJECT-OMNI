package com.omni.di

import android.content.Context
import androidx.room.Room
import com.omni.core.database.OmniDatabase
import com.omni.core.database.OmniMigrations
import com.omni.core.database.SnapshotDao
import com.omni.data.battery.AndroidBatteryRepository
import com.omni.data.device.AndroidDeviceRepository
import com.omni.data.storage.AndroidStorageRepository
import com.omni.data.telemetry.AndroidMemoryRepository
import com.omni.data.telemetry.SnapshotRepositoryImpl
import com.omni.domain.BatteryRepository
import com.omni.domain.DeviceRepository
import com.omni.domain.MemoryRepository
import com.omni.domain.SnapshotRepository
import com.omni.domain.StorageRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt binding modules, kept in the `:app` composition root.
 *
 * Repository implementations in `data:*` expose only `@Inject` constructors;
 * the interface bindings and the Room database provider live here so there
 * is exactly one aggregating Hilt processing point (the documented setup:
 * the Hilt plugin is applied in `:app`, and `@HiltViewModel` factories).
 */

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): OmniDatabase =
        Room.databaseBuilder(
            context,
            OmniDatabase::class.java,
            OmniDatabase.DATABASE_NAME
        )
            .addMigrations(*OmniMigrations.ALL)
            .build()

    @Provides
    @Singleton
    fun provideSnapshotDao(database: OmniDatabase): SnapshotDao = database.snapshotDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DeviceModule {

    @Binds
    @Singleton
    abstract fun bindDeviceRepository(repository: AndroidDeviceRepository): DeviceRepository
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BatteryModule {

    @Binds
    @Singleton
    abstract fun bindBatteryRepository(repository: AndroidBatteryRepository): BatteryRepository
}

@Module
@InstallIn(SingletonComponent::class)
abstract class StorageModule {

    @Binds
    @Singleton
    abstract fun bindStorageRepository(repository: AndroidStorageRepository): StorageRepository
}

@Module
@InstallIn(SingletonComponent::class)
abstract class MemoryModule {

    @Binds
    @Singleton
    abstract fun bindMemoryRepository(repository: AndroidMemoryRepository): MemoryRepository
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SnapshotModule {

    @Binds
    @Singleton
    abstract fun bindSnapshotRepository(repository: SnapshotRepositoryImpl): SnapshotRepository
}
