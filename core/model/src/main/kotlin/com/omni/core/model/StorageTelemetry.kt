package com.omni.core.model

/**
 * Storage capacity of the internal data partition, obtained with `StatFs`.
 *
 * Scope is intentionally narrow and is stated in [scopeLabel]: a normal app
 * can only legitimately report the volume it can stat. OMNI does not claim
 * to have scanned every app's private storage.
 */
data class StorageTelemetry(
    val totalBytes: TelemetryValue<Long>,
    val availableBytes: TelemetryValue<Long>,
    val usedBytes: TelemetryValue<Long>,
    val usedPercent: TelemetryValue<Double>,
    val ownCacheBytes: TelemetryValue<Long>,
    val scopeLabel: String = SCOPE_INTERNAL_DATA_PARTITION
) {
    companion object {
        const val SCOPE_INTERNAL_DATA_PARTITION = "Internal data partition"
    }
}
