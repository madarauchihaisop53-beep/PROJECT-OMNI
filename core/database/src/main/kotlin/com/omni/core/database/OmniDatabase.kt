package com.omni.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import com.google.dagger.Module
import com.google.dagger.Provides
import com.google.dagger.hilt.InstallIn
import com.google.dagger.hilt.android.qualifiers.ApplicationContext
import com.google.dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * OMNI's local Room database (schema version 1).
 *
 * Schema JSON is exported to `core/database/schemas/` on every build
 * (`room.schemaLocation`) and committed to the repository, so future schema
 * changes are reviewable and migrations can be tested against real schemas.
 */
@Database(
    entities = [SnapshotEntity::class],
    version = 1,
    exportSchema = true
)
abstract class OmniDatabase : RoomDatabase() {
    abstract fun snapshotDao(): SnapshotDao

    companion object {
        const val DATABASE_NAME = "omni.db"
        const val SCHEMA_VERSION = 1
    }
}

/**
 * Migrations for [OmniDatabase].
 *
 * Version 1 is the first schema, so there are no migrations yet. When the
 * schema changes in version 2, add `MIGRATION_1_2` here (using the exported
 * schema JSONs to derive it), bump [OmniDatabase] version, and add it to
 * [ALL]. There is deliberately NO destructive fallback: a missing migration
 * must fail loudly instead of silently discarding the user's history.
 */
object OmniMigrations {
    val ALL: Array<Migration> = emptyArray()
}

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
