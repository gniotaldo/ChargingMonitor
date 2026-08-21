package com.gniotaldo.chargingmonitor.presentation

import com.gniotaldo.chargingmonitor.domain.BatteryInfo
import com.gniotaldo.chargingmonitor.domain.ChargingStatus
import com.gniotaldo.chargingmonitor.domain.PluggedStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class BatteryInfoFormatterTest {

    @Test
    fun testFormatNotificationTitle_Charging() {
        val info = BatteryInfo(
            percentage = 45,
            isCharging = true,
            chargingStatus = ChargingStatus.CHARGING,
            pluggedStatus = PluggedStatus.AC,
            voltageInVolts = null,
            temperatureInCelsius = null,
            currentInAmps = null,
            powerInWatts = null,
            chargeCounterMah = null,
            fullCapacityMah = null,
            designCapacityMah = null,
            cycleCount = null,
            healthStatus = null,
            chargingTechnology = null,
            chargingLimit = null
        )
        val result = BatteryInfoFormatter.format(info, null)
        assertEquals("Charging • 45%", result.title)
    }

    @Test
    fun testFormatNotificationTitle_Discharging() {
        val info = BatteryInfo(
            percentage = 45,
            isCharging = false,
            chargingStatus = ChargingStatus.DISCHARGING,
            pluggedStatus = PluggedStatus.NONE,
            voltageInVolts = null,
            temperatureInCelsius = null,
            currentInAmps = null,
            powerInWatts = null,
            chargeCounterMah = null,
            fullCapacityMah = null,
            designCapacityMah = null,
            cycleCount = null,
            healthStatus = null,
            chargingTechnology = null,
            chargingLimit = null
        )
        val result = BatteryInfoFormatter.format(info, null)
        assertEquals("Discharging • 45%", result.title)
    }

    @Test
    fun testFormatNotificationText() {
        val info = BatteryInfo(
            percentage = 45,
            isCharging = true,
            chargingStatus = ChargingStatus.CHARGING,
            pluggedStatus = PluggedStatus.AC,
            voltageInVolts = 4.2f,
            temperatureInCelsius = 31.5f,
            currentInAmps = 1.5f,
            powerInWatts = 6.3f,
            chargeCounterMah = null,
            fullCapacityMah = null,
            designCapacityMah = null,
            cycleCount = null,
            healthStatus = null,
            chargingTechnology = null,
            chargingLimit = null
        )
        
        val result = BatteryInfoFormatter.format(info, null)
        
        assertEquals("6.3 W • 4.2 V • 1.5 A • 31.5°C", result.compactText) 
    }
}
