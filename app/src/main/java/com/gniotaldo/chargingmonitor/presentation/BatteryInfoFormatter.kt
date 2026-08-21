package com.gniotaldo.chargingmonitor.presentation

import com.gniotaldo.chargingmonitor.domain.BatteryInfo
import com.gniotaldo.chargingmonitor.domain.ChargingStatus
import com.gniotaldo.chargingmonitor.domain.PluggedStatus
import java.util.Locale

object BatteryInfoFormatter {

    data class NotificationContent(
        val title: String,
        val compactText: String,
        val expandedText: String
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

        // Expanded Text
        val expandedText = buildString {
            fun addRow(label: String, value: String) {
                append(label.padEnd(14))
                append(value)
                appendLine()
            }

            addRow("Battery", "${info.percentage}%")
            info.powerInWatts?.let { addRow("Power", String.format(Locale.US, "%.1f W", it)) }
            info.voltageInVolts?.let { addRow("Voltage", String.format(Locale.US, "%.1f V", it)) }
            info.currentInAmps?.let { addRow("Current", String.format(Locale.US, "%.1f A", it)) }
            info.temperatureInCelsius?.let { addRow("Temperature", String.format(Locale.US, "%.1f°C", it)) }
            
            val healthOrTechFound = info.healthStatus != null || info.pluggedStatus != PluggedStatus.NONE || info.cycleCount != null
            if (healthOrTechFound) appendLine()

            if (info.pluggedStatus != PluggedStatus.NONE) {
                addRow("Plug Type", info.pluggedStatus.name)
            }
            info.healthStatus?.let { addRow("Health", it) }
            info.cycleCount?.let { addRow("Cycles", it.toString()) }
            info.chargeCounterMah?.let { addRow("Capacity", "$it mAh") }

            if (etaFormatted != null) {
                appendLine()
                addRow("Full in", etaFormatted)
            }
        }.trimEnd()

        return NotificationContent(title, compactText, expandedText)
    }
}
