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
        private const val CHANNEL_ID = "charging_monitor_channel_v2"
        private const val NOTIFICATION_ID = 1
        private const val TAG = "ChargingMonitorService"
        
        val isRunning = kotlinx.coroutines.flow.MutableStateFlow(false)
    }

    private val etaCalculator = com.gniotaldo.chargingmonitor.domain.ChargingEtaCalculator()

    override fun onCreate() {
        super.onCreate()
        isRunning.value = true
        Log.d(TAG, "Service onCreate")
        batteryDataProvider = AndroidBatteryDataProvider(this)
        createNotificationChannel()

        // Begin collecting battery data here so it only starts once
        serviceScope.launch {
            batteryDataProvider.getBatteryInfoFlow().collect { batteryInfo ->
                val etaSeconds = etaCalculator.calculateEtaSeconds(batteryInfo)
                val content = com.gniotaldo.chargingmonitor.presentation.BatteryInfoFormatter.format(batteryInfo, etaSeconds)
                
                Log.d(TAG, "Battery Update -> Title: ${content.title}, Text: ${content.compactText}")
                updateNotification(content)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "Service onStartCommand")
        
        // Start foreground immediately with a placeholder notification
        val placeholder = com.gniotaldo.chargingmonitor.presentation.BatteryInfoFormatter.NotificationContent("Charging Monitor", "Starting monitor...")
        startForeground(NOTIFICATION_ID, createNotification(placeholder))

        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning.value = false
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
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                setShowBadge(false)
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(content: com.gniotaldo.chargingmonitor.presentation.BatteryInfoFormatter.NotificationContent): Notification {
        val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            setPackage(null)
        } ?: Intent(this, com.gniotaldo.chargingmonitor.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pendingIntent: android.app.PendingIntent = android.app.PendingIntent.getActivity(
            this, 0, intent, android.app.PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(content.title)
            .setContentText(content.compactText)
            .setSmallIcon(R.drawable.ic_bolt)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true) // Don't alert/sound on every update
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
    }

    private fun updateNotification(content: com.gniotaldo.chargingmonitor.presentation.BatteryInfoFormatter.NotificationContent) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification(content))
    }
}
