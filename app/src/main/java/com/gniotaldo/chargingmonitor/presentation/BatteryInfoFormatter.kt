package com.gniotaldo.chargingmonitor.presentation

import com.gniotaldo.chargingmonitor.domain.BatteryInfo
import com.gniotaldo.chargingmonitor.domain.ChargingStatus
import com.gniotaldo.chargingmonitor.domain.PluggedStatus
import java.util.Locale

object BatteryInfoFormatter {

    data class NotificationContent(
        val title: String,
        val compactText: String
    )

    fun format(info: BatteryInfo, etaSeconds: Long?): NotificationContent {
        // Title
        val statusText = when (info.chargingStatus) {
            ChargingStatus.CHARGING -> "Charging"
            ChargingStatus.DISCHARGING -> "Discharging"
            ChargingStatus.FULL -> "Full"
            ChargingStatus.NOT_CHARGING -> "Not Charging"
            ChargingStatus.UNKNOWN -> "Unknown"
        }
        val title = "$statusText • ${info.percentage}%"

        // Compact Text
        val compactParts = mutableListOf<String>()
        info.powerInWatts?.let { compactParts.add(String.format(Locale.US, "%.1f W", it)) }
        info.voltageInVolts?.let { compactParts.add(String.format(Locale.US, "%.1f V", it)) }
        info.currentInAmps?.let { compactParts.add(String.format(Locale.US, "%.1f A", it)) }
        info.temperatureInCelsius?.let { compactParts.add(String.format(Locale.US, "%.1f°C", it)) }
        
        var etaFormatted: String? = null
        if (etaSeconds != null) {
            val h = etaSeconds / 3600
            val m = (etaSeconds % 3600) / 60
            etaFormatted = if (h > 0) {
                "${h}h ${m}min"
            } else {
                "${m}min"
            }
            compactParts.add(etaFormatted)
        }
        
        val compactText = compactParts.joinToString(" • ")

        return NotificationContent(title, compactText)
    }
}
