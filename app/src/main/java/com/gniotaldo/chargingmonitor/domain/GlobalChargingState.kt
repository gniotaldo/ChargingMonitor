package com.gniotaldo.chargingmonitor.domain

import android.content.Context
import com.gniotaldo.chargingmonitor.data.AndroidBatteryDataProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

object GlobalChargingState {
    private val etaCalculator = ChargingEtaCalculator()

    private val _batteryInfo = MutableStateFlow<BatteryInfo?>(null)
    val batteryInfo: StateFlow<BatteryInfo?> = _batteryInfo

    private val _etaSeconds = MutableStateFlow<Long?>(null)
    val etaSeconds: StateFlow<Long?> = _etaSeconds

    private var providerJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)
    private var isStarted = false

    @Synchronized
    fun start(context: Context) {
        if (isStarted) return
        isStarted = true

        val provider = AndroidBatteryDataProvider(context.applicationContext)
        providerJob = scope.launch {
            provider.getBatteryInfoFlow().collect { info ->
                val eta = etaCalculator.calculateEtaSeconds(info)
                
                _batteryInfo.value = info
                _etaSeconds.value = eta
            }
        }
    }
}
