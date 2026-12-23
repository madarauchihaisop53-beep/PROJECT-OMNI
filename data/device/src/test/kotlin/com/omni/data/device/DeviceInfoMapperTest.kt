package com.omni.data.device

import com.omni.core.model.Availability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceInfoMapperTest {

    private val ts = 1_700_000_000_000L

    private fun raw(
        manufacturer: String? = "ExampleCorp",
        model: String? = "TestPhone X1",
        sdk: Int? = 35,
        abis: List<String> = listOf("arm64-v8a"),
        width: Int? = 1080,
        deviceName: String? = "My Phone"
    ) = RawDeviceInfo(
        manufacturer = manufacturer,
        brand = "Example",
        model = model,
        deviceCodename = "testdevice",
        productCodename = "testproduct",
        deviceName = deviceName,
        hardware = "testboard-hw",
        board = "testboard",
        androidVersionRelease = "15",
        androidSdkInt = sdk,
        buildId = "ABC1.123",
        buildIncremental = "456",
        buildCodename = "REL",
        securityPatch = "2026-01-05",
        supportedAbis = abis,
        screenWidthPx = width,
        screenHeightPx = 2400,
        screenDensityDpi = 440
    )

    @Test
    fun mapsAllFieldsAsAvailable() {
        val info = DeviceInfoMapper.fromRaw(raw(), ts)
        assertEquals("ExampleCorp", info.manufacturer.value)
        assertEquals("TestPhone X1", info.model.value)
        assertEquals("My Phone", info.deviceName.value)
        assertEquals(35, info.androidSdkInt.value)
        assertEquals(listOf("arm64-v8a"), info.supportedAbis.value)
        assertEquals(Availability.AVAILABLE, info.manufacturer.availability)
    }

    @Test
    fun blankAndNullFieldsBecomeUnknownNotEmptyStrings() {
        val info = DeviceInfoMapper.fromRaw(
            raw(manufacturer = "  ", model = null, deviceName = ""), ts
        )
        assertEquals(Availability.UNKNOWN, info.manufacturer.availability)
        assertEquals(Availability.UNKNOWN, info.model.availability)
        assertEquals(Availability.UNKNOWN, info.deviceName.availability)
        assertNull(info.manufacturer.value)
        assertNull(info.model.value)
    }

    @Test
    fun valuesAreTrimmed() {
        val info = DeviceInfoMapper.fromRaw(raw(manufacturer = "  Acme  "), ts)
        assertEquals("Acme", info.manufacturer.value)
    }

    @Test
    fun invalidSdkAndDimensionsBecomeUnknown() {
        val info = DeviceInfoMapper.fromRaw(raw(sdk = 0, width = -5), ts)
        assertEquals(Availability.UNKNOWN, info.androidSdkInt.availability)
        assertEquals(Availability.UNKNOWN, info.screenWidthPx.availability)
        assertEquals(2400, info.screenHeightPx.value)
    }

    @Test
    fun emptyAbiListIsUnknownAndBlankAbisFiltered() {
        val empty = DeviceInfoMapper.fromRaw(raw(abis = emptyList()), ts)
        assertEquals(Availability.UNKNOWN, empty.supportedAbis.availability)

        val mixed = DeviceInfoMapper.fromRaw(raw(abis = listOf("arm64-v8a", " ")), ts)
        assertEquals(Availability.AVAILABLE, mixed.supportedAbis.availability)
        assertTrue(mixed.supportedAbis.value!!.none { it.isBlank() })
    }
}
