package com.gniotaldo.chargingmonitor.data

import android.os.BatteryManager
import com.gniotaldo.chargingmonitor.domain.ChargingStatus
import com.gniotaldo.chargingmonitor.domain.PluggedStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class BatteryDataMapperTest {

    @Test
    fun testMapToDomain_Charging_ValidData() {
        val result = BatteryDataMapper.mapToDomain(
            level = 75,
            scale = 100,
            voltageInMillivolts = 4200,
            temperatureRaw = 350,
            statusInt = BatteryManager.BATTERY_STATUS_CHARGING,
            pluggedInt = BatteryManager.BATTERY_PLUGGED_AC,
            chargingCurrentInMicroamps = 1500000,
            chargeCounterMicroAh = 3000000,
            healthInt = BatteryManager.BATTERY_HEALTH_GOOD,
            cycleCountExtra = 120
        )

        assertEquals(75, result.percentage)
        assertEquals(4.2f, result.voltageInVolts!!, 0.01f)
        assertEquals(35.0f, result.temperatureInCelsius!!, 0.01f)
        assertEquals(1.5f, result.currentInAmps!!, 0.01f)
        assertEquals(6.3f, result.powerInWatts!!, 0.01f)
        assertEquals(3000, result.chargeCounterMah)
        assertEquals("Good", result.healthStatus)
        assertEquals(120, result.cycleCount)
        assertEquals(true, result.isCharging)
        assertEquals(ChargingStatus.CHARGING, result.chargingStatus)
        assertEquals(PluggedStatus.AC, result.pluggedStatus)
    }

    @Test
    fun testMapToDomain_Discharging_MissingData() {
        val result = BatteryDataMapper.mapToDomain(
            level = 20,
            scale = 0, // Invalid scale
            voltageInMillivolts = -1, // Unknown voltage
            temperatureRaw = -1, // Unknown temperature
            statusInt = BatteryManager.BATTERY_STATUS_DISCHARGING,
            pluggedInt = 0,
            chargingCurrentInMicroamps = -500000, // Discharging at 0.5A
            chargeCounterMicroAh = -1,
            healthInt = -1,
            cycleCountExtra = -1
        )

        assertEquals(-1, result.percentage)
        assertEquals(null, result.voltageInVolts)
        assertEquals(null, result.temperatureInCelsius)
        assertEquals(-0.5f, result.currentInAmps!!, 0.01f)
        assertEquals(null, result.powerInWatts)
        assertEquals(null, result.chargeCounterMah)
        assertEquals(null, result.healthStatus)
        assertEquals(null, result.cycleCount)
        assertEquals(false, result.isCharging)
        assertEquals(ChargingStatus.DISCHARGING, result.chargingStatus)
        assertEquals(PluggedStatus.NONE, result.pluggedStatus)
    }
}
