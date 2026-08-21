package com.gniotaldo.chargingmonitor.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.gniotaldo.chargingmonitor.R
import com.gniotaldo.chargingmonitor.data.AndroidBatteryDataProvider
import com.gniotaldo.chargingmonitor.domain.BatteryDataProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ChargingMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var batteryDataProvider: BatteryDataProvider

    companion object {
        private const val CHANNEL_ID = "charging_monitor_channel"
        private const val NOTIFICATION_ID = 1
        private const val TAG = "ChargingMonitorService"
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service onCreate")
        batteryDataProvider = AndroidBatteryDataProvider(this)
        createNotificationChannel()

        // Begin collecting battery data here so it only starts once
        serviceScope.launch {
            batteryDataProvider.getBatteryInfoFlow().collect { batteryInfo ->
                Log.d(TAG, "Battery Update: ${batteryInfo.percentage}% - ${batteryInfo.chargingStatus} - ${batteryInfo.powerInWatts}W")
                updateNotification("Battery: ${batteryInfo.percentage}% (${batteryInfo.chargingStatus})")
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "Service onStartCommand")
        
        // Start foreground immediately with a placeholder notification
        startForeground(NOTIFICATION_ID, createBasicNotification("Starting monitor..."))

        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "Service onDestroy")
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null // We don't support binding
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Charging Monitor"
            val descriptionText = "Displays real-time charging statistics"
            val importance = NotificationManager.IMPORTANCE_LOW // LOW so it doesn't pop up and make sound, but stays in tray
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                setShowBadge(false)
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createBasicNotification(contentText: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Charging Monitor")
            .setContentText(contentText)
            .setSmallIcon(R.mipmap.ic_launcher) // We'll need a better small icon eventually, using launcher for now
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(contentText: String) {
        val notification = createBasicNotification(contentText)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
