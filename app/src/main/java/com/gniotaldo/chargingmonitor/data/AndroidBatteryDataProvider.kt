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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AndroidBatteryDataProvider(
    private val context: Context
) : BatteryDataProvider {

    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    override fun getBatteryInfoFlow(): Flow<BatteryInfo> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    trySend(parseBatteryIntent(intent))
                }
            }
        }
        
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        // Registering receiver. Since ACTION_BATTERY_CHANGED is sticky, it also triggers immediately.
        val intent = context.registerReceiver(receiver, filter)
        
        // If the sticky intent returned a result immediately (it usually does), try sending it
        if (intent != null) {
            trySend(parseBatteryIntent(intent))
        }

        awaitClose {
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
        
        // Current in microamperes
        val current = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)

        return BatteryDataMapper.mapToDomain(
            level = level,
            scale = scale,
            voltageInMillivolts = voltage,
            temperatureRaw = temperatureRaw,
            statusInt = statusInt,
            pluggedInt = pluggedInt,
            chargingCurrentInMicroamps = current
        )
    }
}
