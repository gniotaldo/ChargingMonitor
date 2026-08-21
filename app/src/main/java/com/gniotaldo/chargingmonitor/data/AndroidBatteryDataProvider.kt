package com.gniotaldo.chargingmonitor.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.gniotaldo.chargingmonitor.domain.BatteryDataProvider
import com.gniotaldo.chargingmonitor.domain.BatteryInfo
import com.gniotaldo.chargingmonitor.domain.ChargingStatus
import com.gniotaldo.chargingmonitor.domain.PluggedStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AndroidBatteryDataProvider(
    private val context: Context
) : BatteryDataProvider {

    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    override fun getBatteryInfoFlow(): Flow<BatteryInfo> = callbackFlow {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    trySend(parseBatteryIntent(intent))
                }
            }
        }
        
        context.registerReceiver(receiver, filter)

        // Polling loop to get live current (and updated sticky intent) every 2 seconds
        val pollingJob = launch {
            while (isActive) {
                delay(2000)
                val latestIntent = context.registerReceiver(null, filter)
                if (latestIntent != null) {
                    trySend(parseBatteryIntent(latestIntent))
                }
            }
        }

        awaitClose {
            pollingJob.cancel()
            context.unregisterReceiver(receiver)
        }
    }

    private fun parseBatteryIntent(intent: Intent): BatteryInfo {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
        val temperatureRaw = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
        val statusInt = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val pluggedInt = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
        val healthInt = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)
        
        // Cycle count was added in API 34, but some manufacturers exposed it earlier.
        val cycleCountExtra = intent.getIntExtra("BATTERY_CYCLE_COUNT", -1)

        // Live properties
        val current = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val chargeCounter = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        
        // State of health (API 34+) or Sysfs fallback
        var stateOfHealth = -1
        try {
            val chargeFull = java.io.File("/sys/class/power_supply/battery/charge_full").readText().trim().toFloatOrNull()
            val chargeFullDesign = java.io.File("/sys/class/power_supply/battery/charge_full_design").readText().trim().toFloatOrNull()
            if (chargeFull != null && chargeFullDesign != null && chargeFullDesign > 0f) {
                stateOfHealth = ((chargeFull / chargeFullDesign) * 100).toInt()
            }
        } catch (e: Exception) {
            // Ignore if sysfs is not readable
        }

        if (stateOfHealth == -1 && android.os.Build.VERSION.SDK_INT >= 34) {
            try {
                stateOfHealth = batteryManager.getIntProperty(8) // BATTERY_PROPERTY_STATE_OF_HEALTH is 8
            } catch (e: SecurityException) {
                stateOfHealth = -1 // Requires BATTERY_STATS permission which is a system/signature permission
            } catch (e: Exception) {
                stateOfHealth = -1
            }
        }

        return BatteryDataMapper.mapToDomain(
            level = level,
            scale = scale,
            voltageInMillivolts = voltage,
            temperatureRaw = temperatureRaw,
            statusInt = statusInt,
            pluggedInt = pluggedInt,
            chargingCurrentInMicroamps = current,
            chargeCounterMicroAh = chargeCounter,
            healthInt = healthInt,
            cycleCountExtra = cycleCountExtra,
            stateOfHealthRaw = stateOfHealth
        )
    }
}
