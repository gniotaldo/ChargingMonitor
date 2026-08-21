package com.gniotaldo.chargingmonitor.domain

data class BatteryInfo(
    val percentage: Int,
    val voltageInMillivolts: Int,
    val temperatureInCelsius: Float,
    val chargingCurrentInMicroamps: Int,
    val isCharging: Boolean,
    val chargingStatus: ChargingStatus,
    val pluggedStatus: PluggedStatus
) {
    val powerInWatts: Float
        get() {
            // Power (W) = Voltage (V) * Current (A)
            val voltageInVolts = voltageInMillivolts / 1000f
            // Absolute value because current might be reported as negative when discharging,
            // or we might only care about magnitude. Let's keep it raw for now.
            val currentInAmps = chargingCurrentInMicroamps / 1_000_000f
            return voltageInVolts * currentInAmps
        }
}

enum class ChargingStatus {
    UNKNOWN, CHARGING, DISCHARGING, NOT_CHARGING, FULL
}

enum class PluggedStatus {
    NONE, AC, USB, WIRELESS
}
