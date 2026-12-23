package com.omni.domain

import com.omni.core.model.BatteryTelemetry
import com.omni.core.model.DeviceInfo
import com.omni.core.model.MemoryTelemetry
import com.omni.core.model.StorageTelemetry
import com.omni.core.model.TelemetrySnapshot
import kotlinx.coroutines.flow.Flow

/** Implementations live in `data:device`. */
interface DeviceRepository {
    suspend fun getDeviceInfo(): DeviceInfo
}

/**
 * Implementations live in `data:telemetry`. This is system-wide memory from
 * `ActivityManager`; there is deliberately no per-app attribution API here.
 */
interface MemoryRepository {
    suspend fun getMemoryTelemetry(): MemoryTelemetry
}

/** Implementations live in `data:storage`. */
interface StorageRepository {
    suspend fun getStorageTelemetry(): StorageTelemetry
}

/**
 * Implementations live in `data:battery`. [observeBatteryTelemetry] is
 * event-driven via `ACTION_BATTERY_CHANGED` broadcasts - OMNI performs no
 * polling for battery state.
 */
interface BatteryRepository {
    suspend fun getBatteryTelemetry(): BatteryTelemetry
    fun observeBatteryTelemetry(): Flow<BatteryTelemetry>
}

/**
 * Implementations live in `data:telemetry`. A repository owns the whole
 * collect-validate-persist cycle so the UI never touches Room or system
 * services directly.
 */
interface SnapshotRepository {

    /** Collects a fresh snapshot from all repositories and validates it. */
    suspend fun collectSnapshot(): TelemetrySnapshot

    /** Collects, validates, persists, prunes old history, returns the snapshot. */
    suspend fun collectAndPersistSnapshot(): TelemetrySnapshot

    /** Emits the most recently persisted snapshot, or null before the first one. */
    fun observeLatestSnapshot(): Flow<TelemetrySnapshot?>

    suspend fun getSnapshotHistory(limit: Int): List<TelemetrySnapshot>

    companion object {
        /** Bounded retention: keep at most this many snapshots... */
        const val MAX_RETAINED_SNAPSHOTS = 200

        /** ...and nothing older than this (90 days). */
        const val MAX_SNAPSHOT_AGE_MS: Long = 90L * 24L * 60L * 60L * 1000L
    }
}
