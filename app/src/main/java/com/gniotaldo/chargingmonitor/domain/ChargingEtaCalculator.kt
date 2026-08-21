package com.gniotaldo.chargingmonitor.domain

class ChargingEtaCalculator {
    private val currentRecords = mutableListOf<CurrentRecord>()

    private data class CurrentRecord(
        val timestamp: Long,
        val currentAmps: Float
    )

    /**
     * Returns estimated time to 100% in seconds based on instantaneous current (smoothed), or null if insufficient data.
     */
    fun calculateEtaSeconds(info: BatteryInfo): Long? {
        if (!info.isCharging || info.percentage >= 100) {
            currentRecords.clear()
            return null
        }

        val currentAmps = info.currentInAmps
        val chargeCounter = info.chargeCounterMah

        // Only add positive charging currents to the average. 
        // If it dips to 0 or negative, we just skip it, relying on the recent positive average.
        if (currentAmps != null && currentAmps > 0f) {
            val now = System.currentTimeMillis()
            currentRecords.add(CurrentRecord(now, currentAmps))
        }
        
        val now = System.currentTimeMillis()
        // Keep a rolling window of up to 3 minutes (180,000 ms) for deep smoothing
        currentRecords.removeAll { now - it.timestamp > 180_000 }

        // Wait at least 15 seconds of charging before showing ETA to avoid initial 0A readings
        if (currentRecords.isEmpty() || (now - currentRecords.first().timestamp) < 15_000) {
            return null
        }

        if (chargeCounter != null && chargeCounter > 0 && info.percentage > 0) {
            // Estimate full capacity
            val estFullCapacity = chargeCounter / (info.percentage / 100f)
            val remainingMah = estFullCapacity - chargeCounter
            
            if (remainingMah <= 0) return 0L
            
            // Average current over the available window
            val avgCurrentAmps = currentRecords.map { it.currentAmps }.average().toFloat()
            
            // If the average drops to basically zero, then we don't have an ETA
            if (avgCurrentAmps <= 0.05f) return null

            // Current is in Amps. We want mAh / hr. 
            // 1 Amp = 1000 mA. So avgCurrentAmps * 1000 = speed in mAh/hr.
            val speedMahPerHr = avgCurrentAmps * 1000f
            val hoursRemaining = remainingMah / speedMahPerHr
            
            return (hoursRemaining * 3600).toLong()
        }

        return null
    }
}
