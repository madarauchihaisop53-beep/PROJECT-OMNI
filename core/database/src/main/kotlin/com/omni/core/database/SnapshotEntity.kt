package com.omni.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for one persisted telemetry snapshot.
 *
 * Stored separately from the domain models on purpose: the schema is a
 * persistence concern. Nullable columns represent measurements that were
 * UNKNOWN / UNAVAILABLE / FAILED at collection time - never a fabricated 0.
 * Availability per measurement group is stored alongside the values so a
 * restored snapshot never loses the distinction between "0" and "unknown".
 */
@Entity(tableName = "snapshots")
data class SnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampEpochMs: Long,

    // Device identity at collection time (raw strings; blank -> null).
    val manufacturer: String?,
    val brand: String?,
    val model: String?,
    val deviceCodename: String?,
    val deviceName: String?,
    val androidVersionRelease: String?,
    val androidSdkInt: Int?,
    val hardware: String?,
    val board: String?,
    val productCodename: String?,
    val buildId: String?,
    val buildIncremental: String?,
    val buildCodename: String?,
    val securityPatch: String?,
    /** Supported ABIs joined with commas; null when unknown. */
    val supportedAbis: String?,
    val screenWidthPx: Int?,
    val screenHeightPx: Int?,
    val screenDensityDpi: Int?,

    // System-wide memory (bytes).
    val memoryTotalBytes: Long?,
    val memoryAvailableBytes: Long?,
    val memoryUsedBytes: Long?,
    val memoryUsedPercent: Double?,
    val memoryLowFlag: Boolean?,
    val memoryPressure: String?,
    val memoryAvailability: String,
    val ownAppPssBytes: Long?,
    val ownAppPssAvailability: String,

    // Internal data partition storage (bytes).
    val storageTotalBytes: Long?,
    val storageAvailableBytes: Long?,
    val storageUsedBytes: Long?,
    val storageUsedPercent: Double?,
    val ownCacheBytes: Long?,
    val storageAvailability: String,

    // Battery telemetry.
    val batteryPercent: Double?,
    val batteryStatus: String?,
    val batteryChargingSource: String?,
    val batteryPluggedIn: Boolean?,
    val batteryTemperatureCelsius: Double?,
    val batteryVoltageMillivolts: Int?,
    val batteryTechnology: String?,
    val batteryHealthReport: String?,
    val batteryAvailability: String
)
