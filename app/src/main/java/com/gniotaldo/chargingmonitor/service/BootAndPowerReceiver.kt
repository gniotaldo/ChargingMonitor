package com.gniotaldo.chargingmonitor.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.util.Log

class BootAndPowerReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d("BootAndPowerReceiver", "Received action: $action")
        
        when (action) {
            Intent.ACTION_POWER_CONNECTED -> {
                startMonitorService(context)
            }
            Intent.ACTION_POWER_DISCONNECTED -> {
                stopMonitorService(context)
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                if (isCharging(context)) {
                    startMonitorService(context)
                }
            }
        }
    }

    private fun startMonitorService(context: Context) {
        val serviceIntent = Intent(context, ChargingMonitorService::class.java)
        context.startForegroundService(serviceIntent)
    }

    private fun stopMonitorService(context: Context) {
        val serviceIntent = Intent(context, ChargingMonitorService::class.java)
        context.stopService(serviceIntent)
    }

    private fun isCharging(context: Context): Boolean {
        val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { ifilter ->
            context.registerReceiver(null, ifilter)
        }
        val status: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        return status == BatteryManager.BATTERY_STATUS_CHARGING ||
               status == BatteryManager.BATTERY_STATUS_FULL
    }
}
