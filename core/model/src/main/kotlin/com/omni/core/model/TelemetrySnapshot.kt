package com.omni.core.model

/**
 * One point-in-time, validated collection of everything OMNI knows about a
 * device. [id] is 0 until the snapshot has been persisted to Room.
 */
data class TelemetrySnapshot(
    val id: Long = 0L,
    val timestampEpochMs: Long,
    val device: DeviceInfo,
    val memory: MemoryTelemetry,
    val storage: StorageTelemetry,
    val battery: BatteryTelemetry
)
