package com.gniotaldo.chargingmonitor.domain

data class BatteryInfo(
    // Podstawowe (zawsze dostępne z Intentu)
    val percentage: Int,
    val isCharging: Boolean,
    val chargingStatus: ChargingStatus,
    val pluggedStatus: PluggedStatus,

    // Pomiary fizyczne
    val voltageInVolts: Float?,
    val temperatureInCelsius: Float?,
    val currentInAmps: Float?,
    val powerInWatts: Float?,

    // Zaawansowane dane
    val chargeCounterMah: Int?,
    val fullCapacityMah: Int?, // Czasem wyliczane lub dostępne z systemu
    val designCapacityMah: Int?,
    val cycleCount: Int?,
    val healthStatusResId: Int?,
    val stateOfHealth: Int?,

    // Informacje o technologii ładowania
    val chargingTechnology: String?,
    val chargingLimit: Int?
)

enum class ChargingStatus {
    UNKNOWN, CHARGING, DISCHARGING, NOT_CHARGING, FULL
}

enum class PluggedStatus {
    NONE, AC, USB, WIRELESS
}
