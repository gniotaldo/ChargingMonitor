package com.gniotaldo.chargingmonitor.data

import android.os.BatteryManager
import com.gniotaldo.chargingmonitor.domain.BatteryInfo
import com.gniotaldo.chargingmonitor.domain.ChargingStatus
import com.gniotaldo.chargingmonitor.domain.PluggedStatus

object BatteryDataMapper {

    /**
     * Maps raw primitive values obtained from Android APIs into a clean Domain object.
     */
    fun mapToDomain(
        level: Int,
        scale: Int,
        voltageInMillivolts: Int,
        temperatureRaw: Int,
        statusInt: Int,
        pluggedInt: Int,
        chargingCurrentInMicroamps: Int,
        chargeCounterMicroAh: Int,
        healthInt: Int,
        cycleCountExtra: Int,
        stateOfHealthRaw: Int
    ): BatteryInfo {
        val percentage = if (scale > 0) (level * 100) / scale else -1
        
        // Convert to standard units, use null if invalid or unknown (-1 usually means unknown in BatteryManager)
        val voltageInVolts = if (voltageInMillivolts > 0) voltageInMillivolts / 1000f else null
        val temperature = if (temperatureRaw > 0) temperatureRaw / 10f else null
        
        // Current could be positive or negative, but some devices report 0 if unsupported. 
        // We'll trust the raw value unless we know for sure it's invalid.
        val currentInAmps = chargingCurrentInMicroamps / 1_000_000f
        
        val powerInWatts = if (voltageInVolts != null) voltageInVolts * currentInAmps else null

        val isCharging = statusInt == BatteryManager.BATTERY_STATUS_CHARGING ||
                statusInt == BatteryManager.BATTERY_STATUS_FULL

        val chargingStatus = when (statusInt) {
            BatteryManager.BATTERY_STATUS_CHARGING -> ChargingStatus.CHARGING
            BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargingStatus.DISCHARGING
            BatteryManager.BATTERY_STATUS_FULL -> ChargingStatus.FULL
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargingStatus.NOT_CHARGING
            else -> ChargingStatus.UNKNOWN
        }

        val pluggedStatus = when (pluggedInt) {
            BatteryManager.BATTERY_PLUGGED_AC -> PluggedStatus.AC
            BatteryManager.BATTERY_PLUGGED_USB -> PluggedStatus.USB
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> PluggedStatus.WIRELESS
            else -> PluggedStatus.NONE
        }
        
        val chargeCounterMah = if (chargeCounterMicroAh > 0) chargeCounterMicroAh / 1000 else null
        
        val healthStatusResId = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> com.gniotaldo.chargingmonitor.R.string.health_good
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> com.gniotaldo.chargingmonitor.R.string.health_overheat
            BatteryManager.BATTERY_HEALTH_DEAD -> com.gniotaldo.chargingmonitor.R.string.health_dead
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> com.gniotaldo.chargingmonitor.R.string.health_over_voltage
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> com.gniotaldo.chargingmonitor.R.string.health_failure
            BatteryManager.BATTERY_HEALTH_COLD -> com.gniotaldo.chargingmonitor.R.string.health_cold
            else -> null
        }
        
        val cycleCount = if (cycleCountExtra > 0) cycleCountExtra else null
        
        val stateOfHealth = if (stateOfHealthRaw in 1..100) stateOfHealthRaw else null

        return BatteryInfo(
            percentage = percentage,
            isCharging = isCharging,
            chargingStatus = chargingStatus,
            pluggedStatus = pluggedStatus,
            voltageInVolts = voltageInVolts,
            temperatureInCelsius = temperature,
            currentInAmps = currentInAmps,
            powerInWatts = powerInWatts,
            chargeCounterMah = chargeCounterMah,
            fullCapacityMah = null, // Will calculate this dynamically if possible, or null
            designCapacityMah = null, // Not natively accessible without hacks
            cycleCount = cycleCount,
            healthStatusResId = healthStatusResId,
            stateOfHealth = stateOfHealth,
            chargingTechnology = null, // Derived later if fast charging
            chargingLimit = null
        )
    }
}
