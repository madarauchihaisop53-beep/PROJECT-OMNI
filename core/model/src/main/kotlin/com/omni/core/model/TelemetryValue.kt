package com.omni.core.model

/**
 * Whether a measurement could be obtained at all. These four states are kept
 * deliberately distinct throughout OMNI:
 *
 * - [AVAILABLE]: a real value was collected from [MeasurementSource].
 * - [UNKNOWN]: the source was queried but returned no usable information
 *   (for example a missing `Intent` extra, or a blank build property).
 * - [UNAVAILABLE]: this platform/API level cannot expose the measurement to a
 *   normal (non-privileged) app, so collection was not attempted.
 * - [FAILED]: collection was attempted but the result was rejected, e.g. it
 *   failed range validation. The UI must never present this as a real value.
 */
enum class Availability {
    AVAILABLE,
    UNKNOWN,
    UNAVAILABLE,
    FAILED
}

/** Where a measurement came from. Lets the UI be honest about provenance. */
enum class MeasurementSource {
    BUILD_PROPERTIES,
    SETTINGS_GLOBAL,
    DISPLAY_METRICS,
    ACTIVITY_MANAGER,
    PROCESS_MEMORY_INFO,
    STATFS,
    BATTERY_STICKY_BROADCAST,
    BATTERY_MANAGER,
    CALCULATED,
    UNKNOWN_SOURCE
}

/**
 * Identifies a single measured field. Used by validation/sanitisation so an
 * invalid measurement can be downgraded to [Availability.FAILED] instead of
 * being stored or displayed as if it were real data.
 */
enum class MeasurementField {
    SNAPSHOT_TIMESTAMP,
    MEMORY_TOTAL_BYTES,
    MEMORY_AVAILABLE_BYTES,
    MEMORY_USED_BYTES,
    MEMORY_USED_PERCENT,
    OWN_APP_PSS_BYTES,
    STORAGE_TOTAL_BYTES,
    STORAGE_AVAILABLE_BYTES,
    STORAGE_USED_BYTES,
    STORAGE_USED_PERCENT,
    OWN_CACHE_BYTES,
    BATTERY_PERCENT,
    BATTERY_TEMPERATURE_CELSIUS,
    BATTERY_VOLTAGE_MILLIVOLTS
}

/**
 * A single telemetry measurement with its unit, timestamp, provenance and
 * availability state. An [Availability.AVAILABLE] value is guaranteed by the
 * constructor to be non-null; all other states must carry a null value so
 * "unknown" can never be rendered as a numeric zero.
 */
data class TelemetryValue<T>(
    val value: T?,
    val availability: Availability,
    val source: MeasurementSource,
    val timestampEpochMs: Long,
    val unit: String? = null,
    val note: String? = null
) {
    init {
        require(availability != Availability.AVAILABLE || value != null) {
            "An AVAILABLE TelemetryValue must carry a non-null value."
        }
        require(availability == Availability.AVAILABLE || value == null) {
            "A ${availability.name} TelemetryValue must not carry a value; " +
                "unknown/unavailable/failed must never look like a real measurement."
        }
        require(timestampEpochMs > 0L) {
            "timestampEpochMs must be a positive epoch-millis instant, was $timestampEpochMs"
        }
    }

    val isAvailable: Boolean get() = availability == Availability.AVAILABLE && value != null

    /** Returns a FAILED copy of this measurement (used after validation). */
    fun failed(reason: String): TelemetryValue<T> = TelemetryValue(
        value = null,
        availability = Availability.FAILED,
        source = source,
        timestampEpochMs = timestampEpochMs,
        unit = unit,
        note = reason
    )

    companion object {
        fun <T> available(
            value: T,
            source: MeasurementSource,
            timestampEpochMs: Long,
            unit: String? = null
        ): TelemetryValue<T> = TelemetryValue(
            value = value,
            availability = Availability.AVAILABLE,
            source = source,
            timestampEpochMs = timestampEpochMs,
            unit = unit
        )

        fun <T> unknown(
            source: MeasurementSource,
            timestampEpochMs: Long,
            unit: String? = null,
            note: String? = null
        ): TelemetryValue<T> = TelemetryValue(
            value = null,
            availability = Availability.UNKNOWN,
            source = source,
            timestampEpochMs = timestampEpochMs,
            unit = unit,
            note = note
        )

        fun <T> unavailable(
            source: MeasurementSource,
            timestampEpochMs: Long,
            unit: String? = null,
            note: String? = null
        ): TelemetryValue<T> = TelemetryValue(
            value = null,
            availability = Availability.UNAVAILABLE,
            source = source,
            timestampEpochMs = timestampEpochMs,
            unit = unit,
            note = note
        )

        fun <T> failed(
            source: MeasurementSource,
            timestampEpochMs: Long,
            unit: String? = null,
            note: String? = null
        ): TelemetryValue<T> = TelemetryValue(
            value = null,
            availability = Availability.FAILED,
            source = source,
            timestampEpochMs = timestampEpochMs,
            unit = unit,
            note = note
        )
    }
}
