package com.omni.data.battery

import com.omni.core.model.Availability
import com.omni.core.model.BatteryHealthReport
import com.omni.core.model.BatteryStatus
import com.omni.core.model.ChargingSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryTelemetryMapperTest {

    private val ts = 1_700_000_000_000L

    private fun map(
        level: Int = 75,
        scale: Int = 100,
        status: Int? = BatteryTelemetryMapper.STATUS_CHARGING,
        plugged: Int? = BatteryTelemetryMapper.PLUGGED_USB,
        tempTenths: Int? = 315,
        voltageMv: Int? = 4100,
        tech: String? = "Li-ion",
        health: Int? = BatteryTelemetryMapper.HEALTH_GOOD
    ) = BatteryTelemetryMapper.fromRaw(
        level, scale, status, plugged, tempTenths, voltageMv, tech, health, ts
    )

    @Test
    fun mapsFullReading() {
        val battery = map()
        assertEquals(75.0, battery.percent.value!!, 0.001)
        assertEquals(BatteryStatus.CHARGING, battery.status.value)
        assertEquals(ChargingSource.USB, battery.chargingSource.value)
        assertEquals(true, battery.pluggedIn.value)
        assertEquals(31.5, battery.temperatureCelsius.value!!, 0.001)
        assertEquals(4100, battery.voltageMillivolts.value)
        assertEquals("Li-ion", battery.technology.value)
        assertEquals(BatteryHealthReport.GOOD, battery.healthReport.value)
    }

    @Test
    fun missingLevelExtrasBecomeUnknownNeverZeroPercent() {
        val battery = map(level = -1, scale = -1)
        assertEquals(Availability.UNKNOWN, battery.percent.availability)
        assertNull(battery.percent.value)
    }

    @Test
    fun scaleIsHonoured() {
        // Some devices report level out of a non-100 scale.
        val battery = map(level = 3, scale = 4)
        assertEquals(75.0, battery.percent.value!!, 0.001)
    }

    @Test
    fun chargingSourceMapping() {
        assertEquals(ChargingSource.AC, map(plugged = BatteryTelemetryMapper.PLUGGED_AC).chargingSource.value)
        assertEquals(
            ChargingSource.WIRELESS,
            map(plugged = BatteryTelemetryMapper.PLUGGED_WIRELESS).chargingSource.value
        )
        assertEquals(
            ChargingSource.NOT_PLUGGED,
            map(plugged = BatteryTelemetryMapper.PLUGGED_NONE).chargingSource.value
        )
        assertEquals(Availability.UNKNOWN, map(plugged = null).chargingSource.availability)
        assertEquals(Availability.UNKNOWN, map(plugged = null).pluggedIn.availability)
    }

    @Test
    fun statusMapping() {
        assertEquals(BatteryStatus.FULL, map(status = BatteryTelemetryMapper.STATUS_FULL).status.value)
        assertEquals(
            BatteryStatus.DISCHARGING,
            map(status = BatteryTelemetryMapper.STATUS_DISCHARGING).status.value
        )
        assertEquals(Availability.UNKNOWN, map(status = null).status.availability)
        assertEquals(Availability.UNKNOWN, map(status = 999).status.availability)
    }

    @Test
    fun temperatureTenthsAreConvertedToCelsius() {
        assertEquals(25.0, map(tempTenths = 250).temperatureCelsius.value!!, 0.001)
        assertEquals(-5.0, map(tempTenths = -50).temperatureCelsius.value!!, 0.001)
        assertEquals(Availability.UNKNOWN, map(tempTenths = null).temperatureCelsius.availability)
    }

    @Test
    fun negativeVoltageIsUnknown() {
        assertEquals(Availability.UNKNOWN, map(voltageMv = -1).voltageMillivolts.availability)
        assertEquals(Availability.UNKNOWN, map(voltageMv = null).voltageMillivolts.availability)
    }

    @Test
    fun blankTechnologyIsUnknown() {
        assertEquals(Availability.UNKNOWN, map(tech = " ").technology.availability)
        assertEquals(Availability.UNKNOWN, map(tech = null).technology.availability)
    }

    @Test
    fun healthMapping_distinguishesReportedState() {
        assertEquals(
            BatteryHealthReport.OVERHEAT,
            map(health = BatteryTelemetryMapper.HEALTH_OVERHEAT).healthReport.value
        )
        assertEquals(
            BatteryHealthReport.COLD,
            map(health = BatteryTelemetryMapper.HEALTH_COLD).healthReport.value
        )
        assertEquals(Availability.UNKNOWN, map(health = null).healthReport.availability)
    }
}
