package com.gniotaldo.chargingmonitor.domain

import kotlinx.coroutines.flow.Flow

interface BatteryDataProvider {
    /**
     * Emits the current battery information.
     * Updates are triggered whenever the system broadcasts a battery state change.
     */
    fun getBatteryInfoFlow(): Flow<BatteryInfo>
}
