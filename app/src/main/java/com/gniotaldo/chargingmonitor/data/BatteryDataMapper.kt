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
        chargingCurrentInMicroamps: Int
    ): BatteryInfo {
        val percentage = if (scale > 0) (level * 100) / scale else -1
        val temperature = if (temperatureRaw > 0) temperatureRaw / 10f else -1f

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

        return BatteryInfo(
            percentage = percentage,
            voltageInMillivolts = voltageInMillivolts,
            temperatureInCelsius = temperature,
            chargingCurrentInMicroamps = chargingCurrentInMicroamps,
            isCharging = isCharging,
            chargingStatus = chargingStatus,
            pluggedStatus = pluggedStatus
        )
    }
}
