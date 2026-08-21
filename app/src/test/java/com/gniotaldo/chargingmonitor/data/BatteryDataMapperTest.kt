package com.gniotaldo.chargingmonitor.data

import android.os.BatteryManager
import com.gniotaldo.chargingmonitor.domain.ChargingStatus
import com.gniotaldo.chargingmonitor.domain.PluggedStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryDataMapperTest {

    @Test
    fun testPercentageCalculation() {
        val info = BatteryDataMapper.mapToDomain(
            level = 75,
            scale = 100,
            voltageInMillivolts = 0,
            temperatureRaw = 0,
            statusInt = 0,
            pluggedInt = 0,
            chargingCurrentInMicroamps = 0
        )
        assertEquals(75, info.percentage)
    }

    @Test
    fun testTemperatureCalculation() {
        val info = BatteryDataMapper.mapToDomain(
            level = 0,
            scale = 0,
            voltageInMillivolts = 0,
            temperatureRaw = 315, // 31.5 Celsius
            statusInt = 0,
            pluggedInt = 0,
            chargingCurrentInMicroamps = 0
        )
        assertEquals(31.5f, info.temperatureInCelsius, 0.01f)
    }

    @Test
    fun testChargingStatus() {
        val info = BatteryDataMapper.mapToDomain(
            level = 0,
            scale = 0,
            voltageInMillivolts = 0,
            temperatureRaw = 0,
            statusInt = BatteryManager.BATTERY_STATUS_CHARGING,
            pluggedInt = 0,
            chargingCurrentInMicroamps = 0
        )
        assertTrue(info.isCharging)
        assertEquals(ChargingStatus.CHARGING, info.chargingStatus)
    }

    @Test
    fun testPowerCalculation() {
        val info = BatteryDataMapper.mapToDomain(
            level = 0,
            scale = 0,
            voltageInMillivolts = 4200, // 4.2V
            temperatureRaw = 0,
            statusInt = 0,
            pluggedInt = 0,
            chargingCurrentInMicroamps = 1500000 // 1.5A
        )
        assertEquals(4.2f * 1.5f, info.powerInWatts, 0.01f)
    }
}
