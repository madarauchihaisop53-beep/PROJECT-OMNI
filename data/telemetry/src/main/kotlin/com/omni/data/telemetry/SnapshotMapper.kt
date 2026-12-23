package com.omni.data.telemetry

import com.omni.core.database.SnapshotEntity
import com.omni.core.model.Availability
import com.omni.core.model.BatteryHealthReport
import com.omni.core.model.BatteryStatus
import com.omni.core.model.BatteryTelemetry
import com.omni.core.model.ChargingSource
import com.omni.core.model.DeviceInfo
import com.omni.core.model.MeasurementSource
import com.omni.core.model.MemoryPressure
import com.omni.core.model.MemoryTelemetry
import com.omni.core.model.StorageTelemetry
import com.omni.core.model.TelemetrySnapshot
import com.omni.core.model.TelemetryValue

/**
 * Converts between the Room entity and the domain snapshot.
 *
 * Persistence rules:
 * - Only AVAILABLE measurements store a value; UNKNOWN/UNAVAILABLE/FAILED
 *   store null plus the availability name, so a restored snapshot can never
 *   turn "unknown" into a numeric zero.
 * - Enum measurements store their enum name; unparseable names restore as
 *   UNKNOWN rather than crashing.
 * - Per-field source is reconstructed from the field convention on restore
 *   (memory -> ActivityManager, battery -> sticky broadcast, ...), and the
 *   snapshot timestamp is used for every restored measurement.
 */
object SnapshotMapper {

    fun toEntity(snapshot: TelemetrySnapshot): SnapshotEntity {
        val device = snapshot.device
        val memory = snapshot.memory
        val storage = snapshot.storage
        val battery = snapshot.battery

        return SnapshotEntity(
            id = 0L,
            timestampEpochMs = snapshot.timestampEpochMs,
            manufacturer = device.manufacturer.value,
            brand = device.brand.value,
            model = device.model.value,
            deviceCodename = device.deviceCodename.value,
            deviceName = device.deviceName.value,
            androidVersionRelease = device.androidVersionRelease.value,
            androidSdkInt = device.androidSdkInt.value,
            hardware = device.hardware.value,
            board = device.board.value,
            productCodename = device.productCodename.value,
            buildId = device.buildId.value,
            buildIncremental = device.buildIncremental.value,
            buildCodename = device.buildCodename.value,
            securityPatch = device.securityPatch.value,
            supportedAbis = device.supportedAbis.value?.joinToString(","),
            screenWidthPx = device.screenWidthPx.value,
            screenHeightPx = device.screenHeightPx.value,
            screenDensityDpi = device.screenDensityDpi.value,
            memoryTotalBytes = memory.totalBytes.value,
            memoryAvailableBytes = memory.availableBytes.value,
            memoryUsedBytes = memory.usedBytes.value,
            memoryUsedPercent = memory.usedPercent.value,
            memoryLowFlag = memory.lowMemoryFlag.value,
            memoryPressure = memory.pressure.value?.name,
            memoryAvailability = memory.totalBytes.availability.name,
            ownAppPssBytes = memory.ownAppPssBytes.value,
            ownAppPssAvailability = memory.ownAppPssBytes.availability.name,
            storageTotalBytes = storage.totalBytes.value,
            storageAvailableBytes = storage.availableBytes.value,
            storageUsedBytes = storage.usedBytes.value,
            storageUsedPercent = storage.usedPercent.value,
            ownCacheBytes = storage.ownCacheBytes.value,
            storageAvailability = storage.totalBytes.availability.name,
            batteryPercent = battery.percent.value,
            batteryStatus = battery.status.value?.name,
            batteryChargingSource = battery.chargingSource.value?.name,
            batteryPluggedIn = battery.pluggedIn.value,
            batteryTemperatureCelsius = battery.temperatureCelsius.value,
            batteryVoltageMillivolts = battery.voltageMillivolts.value,
            batteryTechnology = battery.technology.value,
            batteryHealthReport = battery.healthReport.value?.name,
            batteryAvailability = battery.percent.availability.name
        )
    }

    fun fromEntity(entity: SnapshotEntity): TelemetrySnapshot {
        val ts = entity.timestampEpochMs

        fun <T> restored(
            value: T?,
            availabilityName: String,
            source: MeasurementSource,
            unit: String? = null
        ): TelemetryValue<T> {
            val availability = parseAvailability(availabilityName)
            return if (value != null && availability == Availability.AVAILABLE) {
                TelemetryValue.available(value, source, ts, unit)
            } else {
                // Null stored value: the group availability describes the
                // group's primary field, so a secondary field that was
                // individually unknown/unavailable (e.g. battery temperature
                // on a device that does not expose it, while percent was
                // available) must restore as UNKNOWN - never AVAILABLE with
                // a null value, and never a fabricated zero. FAILED is
                // preserved when the whole group failed validation.
                TelemetryValue(
                    value = null,
                    availability = if (availability == Availability.FAILED) {
                        Availability.FAILED
                    } else {
                        Availability.UNKNOWN
                    },
                    source = source,
                    timestampEpochMs = ts,
                    unit = unit,
                    note = "Restored from local history"
                )
            }
        }

        // Device strings were only stored when AVAILABLE.
        fun text(value: String?, source: MeasurementSource): TelemetryValue<String> =
            if (value != null) {
                TelemetryValue.available(value, source, ts)
            } else {
                TelemetryValue.unknown(source, ts, note = "Not stored (was unavailable at collection)")
            }

        val build = MeasurementSource.BUILD_PROPERTIES
        val display = MeasurementSource.DISPLAY_METRICS
        // Bind to locals first: public properties from another module cannot
        // be smart-cast after a null check.
        val restoredSdkInt = entity.androidSdkInt
        val restoredAbis = entity.supportedAbis
        val restoredScreenWidthPx = entity.screenWidthPx
        val restoredScreenHeightPx = entity.screenHeightPx
        val restoredScreenDensityDpi = entity.screenDensityDpi
        val device = DeviceInfo(
            manufacturer = text(entity.manufacturer, build),
            brand = text(entity.brand, build),
            model = text(entity.model, build),
            deviceCodename = text(entity.deviceCodename, build),
            productCodename = text(entity.productCodename, build),
            deviceName = text(entity.deviceName, MeasurementSource.SETTINGS_GLOBAL),
            hardware = text(entity.hardware, build),
            board = text(entity.board, build),
            androidVersionRelease = text(entity.androidVersionRelease, build),
            androidSdkInt = if (restoredSdkInt != null) {
                TelemetryValue.available(restoredSdkInt, build, ts)
            } else {
                TelemetryValue.unknown(build, ts)
            },
            buildId = text(entity.buildId, build),
            buildIncremental = text(entity.buildIncremental, build),
            buildCodename = text(entity.buildCodename, build),
            securityPatch = text(entity.securityPatch, build),
            supportedAbis = if (!restoredAbis.isNullOrEmpty()) {
                TelemetryValue.available(restoredAbis.split(","), build, ts)
            } else {
                TelemetryValue.unknown(build, ts)
            },
            screenWidthPx = if (restoredScreenWidthPx != null) {
                TelemetryValue.available(restoredScreenWidthPx, display, ts)
            } else {
                TelemetryValue.unknown(display, ts)
            },
            screenHeightPx = if (restoredScreenHeightPx != null) {
                TelemetryValue.available(restoredScreenHeightPx, display, ts)
            } else {
                TelemetryValue.unknown(display, ts)
            },
            screenDensityDpi = if (restoredScreenDensityDpi != null) {
                TelemetryValue.available(restoredScreenDensityDpi, display, ts)
            } else {
                TelemetryValue.unknown(display, ts)
            }
        )

        val actMgr = MeasurementSource.ACTIVITY_MANAGER
        val calculated = MeasurementSource.CALCULATED
        val memory = MemoryTelemetry(
            totalBytes = restored(entity.memoryTotalBytes, entity.memoryAvailability, actMgr, "bytes"),
            availableBytes = restored(entity.memoryAvailableBytes, entity.memoryAvailability, actMgr, "bytes"),
            usedBytes = restored(entity.memoryUsedBytes, entity.memoryAvailability, calculated, "bytes"),
            usedPercent = restored(entity.memoryUsedPercent, entity.memoryAvailability, calculated, "%"),
            lowMemoryFlag = restored(entity.memoryLowFlag, entity.memoryAvailability, actMgr),
            pressure = restoredEnum<MemoryPressure>(ts, entity.memoryPressure, entity.memoryAvailability, calculated),
            ownAppPssBytes = restored(
                entity.ownAppPssBytes, entity.ownAppPssAvailability,
                MeasurementSource.PROCESS_MEMORY_INFO, "bytes"
            )
        )

        val statFs = MeasurementSource.STATFS
        val storage = StorageTelemetry(
            totalBytes = restored(entity.storageTotalBytes, entity.storageAvailability, statFs, "bytes"),
            availableBytes = restored(entity.storageAvailableBytes, entity.storageAvailability, statFs, "bytes"),
            usedBytes = restored(entity.storageUsedBytes, entity.storageAvailability, calculated, "bytes"),
            usedPercent = restored(entity.storageUsedPercent, entity.storageAvailability, calculated, "%"),
            ownCacheBytes = restored(entity.ownCacheBytes, entity.storageAvailability, statFs, "bytes")
        )

        val batteryBroadcast = MeasurementSource.BATTERY_STICKY_BROADCAST
        val battery = BatteryTelemetry(
            percent = restored(entity.batteryPercent, entity.batteryAvailability, batteryBroadcast, "%"),
            status = restoredEnum<BatteryStatus>(ts, entity.batteryStatus, entity.batteryAvailability, batteryBroadcast),
            chargingSource = restoredEnum<ChargingSource>(
                ts, entity.batteryChargingSource, entity.batteryAvailability, batteryBroadcast
            ),
            pluggedIn = restored(entity.batteryPluggedIn, entity.batteryAvailability, batteryBroadcast),
            temperatureCelsius = restored(
                entity.batteryTemperatureCelsius, entity.batteryAvailability, batteryBroadcast, "°C"
            ),
            voltageMillivolts = restored(
                entity.batteryVoltageMillivolts, entity.batteryAvailability, batteryBroadcast, "mV"
            ),
            technology = text(entity.batteryTechnology, batteryBroadcast),
            healthReport = restoredEnum<BatteryHealthReport>(
                ts, entity.batteryHealthReport, entity.batteryAvailability, batteryBroadcast
            )
        )

        return TelemetrySnapshot(
            id = entity.id,
            timestampEpochMs = ts,
            device = device,
            memory = memory,
            storage = storage,
            battery = battery
        )
    }

    private inline fun <reified E : Enum<E>> restoredEnum(
    ts: Long,
    storedName: String?,
    availabilityName: String,
    source: MeasurementSource
): TelemetryValue<E> {
    val parsed: E? = storedName?.let { runCatching { enumValueOf<E>(it) }.getOrNull() }
    val availability = parseAvailability(availabilityName)
    return if (parsed != null && availability == Availability.AVAILABLE) {
        TelemetryValue.available(parsed, source, ts)
    } else {
        TelemetryValue(
            value = null,
            availability = if (availability == Availability.FAILED) {
                Availability.FAILED
            } else {
                Availability.UNKNOWN
            },
            source = source,
            timestampEpochMs = ts,
            note = "Restored from local history"
        )
    }
}

    private fun parseAvailability(name: String): Availability =
        runCatching { Availability.valueOf(name) }.getOrDefault(Availability.UNKNOWN)
}
