package com.omni.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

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
