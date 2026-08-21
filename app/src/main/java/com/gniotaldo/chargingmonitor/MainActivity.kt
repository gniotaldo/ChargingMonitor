package com.gniotaldo.chargingmonitor

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.repeatOnLifecycle
import com.gniotaldo.chargingmonitor.data.AndroidBatteryDataProvider
import com.gniotaldo.chargingmonitor.domain.BatteryInfo
import com.gniotaldo.chargingmonitor.domain.ChargingEtaCalculator
import com.gniotaldo.chargingmonitor.domain.PluggedStatus
import com.gniotaldo.chargingmonitor.service.ChargingMonitorService
import com.gniotaldo.chargingmonitor.ui.theme.ChargingMonitorTheme
import kotlinx.coroutines.delay
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startMonitorService()
        }
    }

    private lateinit var dataProvider: AndroidBatteryDataProvider
    private val etaCalculator = ChargingEtaCalculator()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dataProvider = AndroidBatteryDataProvider(this)
        enableEdgeToEdge()
        setContent {
            ChargingMonitorTheme {
                var batteryInfo by remember { mutableStateOf<BatteryInfo?>(null) }
                var etaSeconds by remember { mutableStateOf<Long?>(null) }
                
                val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                LaunchedEffect(lifecycleOwner) {
                    lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                        dataProvider.getBatteryInfoFlow().collect { info ->
                            batteryInfo = info
                            etaSeconds = etaCalculator.calculateEtaSeconds(info)
                        }
                    }
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(
                        modifier = Modifier.padding(innerPadding),
                        batteryInfo = batteryInfo,
                        etaSeconds = etaSeconds,
                        onStartClick = { requestNotificationPermissionAndStart() },
                        onStopClick = { stopMonitorService() }
                    )
                }
            }
        }
    }

    private fun requestNotificationPermissionAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startMonitorService()
        }
    }

    private fun startMonitorService() {
        val intent = Intent(this, ChargingMonitorService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun stopMonitorService() {
        val intent = Intent(this, ChargingMonitorService::class.java)
        stopService(intent)
    }
}

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    batteryInfo: BatteryInfo?,
    etaSeconds: Long?,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit
) {
    val isServiceRunning by ChargingMonitorService.isRunning.collectAsState()

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = androidx.compose.ui.res.painterResource(id = android.R.drawable.ic_lock_idle_charging),
            contentDescription = "Charging Icon",
            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp).size(48.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Charging Monitor",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        if (batteryInfo != null) {
            BatteryStatsGrid(batteryInfo, etaSeconds, modifier = Modifier.weight(1f))
        } else {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val statusColor = if (isServiceRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            val statusText = if (isServiceRunning) "Enabled" else "Disabled"
            
            Text(
                text = "Background service: $statusText",
                style = MaterialTheme.typography.bodySmall,
                color = statusColor,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            if (isServiceRunning) {
                OutlinedButton(
                    onClick = onStopClick,
                    modifier = Modifier.fillMaxWidth(0.8f)
                ) {
                    Text("Stop Background Service")
                }
            } else {
                Button(
                    onClick = onStartClick,
                    modifier = Modifier.fillMaxWidth(0.8f)
                ) {
                    Text("Start Background Service")
                }
            }
        }
    }
}

@Composable
fun BatteryStatsGrid(info: BatteryInfo, etaSeconds: Long?, modifier: Modifier = Modifier) {
    val stats = mutableListOf<Pair<String, String>>()
    
    stats.add("Battery" to "${info.percentage}%")
    
    val statusText = when (info.chargingStatus) {
        com.gniotaldo.chargingmonitor.domain.ChargingStatus.CHARGING -> "Charging"
        com.gniotaldo.chargingmonitor.domain.ChargingStatus.DISCHARGING -> "Discharging"
        com.gniotaldo.chargingmonitor.domain.ChargingStatus.FULL -> "Full"
        com.gniotaldo.chargingmonitor.domain.ChargingStatus.NOT_CHARGING -> "Not Charging"
        com.gniotaldo.chargingmonitor.domain.ChargingStatus.UNKNOWN -> "Unknown"
    }
    stats.add("Status" to statusText)

    info.powerInWatts?.let { stats.add("Power" to String.format(Locale.US, "%.1f W", it)) }
    info.voltageInVolts?.let { stats.add("Voltage" to String.format(Locale.US, "%.1f V", it)) }
    info.currentInAmps?.let { stats.add("Current" to String.format(Locale.US, "%.1f A", it)) }
    info.temperatureInCelsius?.let { stats.add("Temp" to String.format(Locale.US, "%.1f°C", it)) }

    if (info.pluggedStatus != PluggedStatus.NONE) {
        stats.add("Plug Type" to info.pluggedStatus.name)
    }
    info.healthStatus?.let { stats.add("Health" to it) }
    info.cycleCount?.let { stats.add("Cycles" to it.toString()) }
    info.chargeCounterMah?.let { stats.add("Capacity" to "$it mAh") }

    if (etaSeconds != null) {
        val h = etaSeconds / 3600
        val m = (etaSeconds % 3600) / 60
        val etaFormatted = if (h > 0) "${h}h ${m}m" else "${m}m"
        stats.add("Full in" to etaFormatted)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(stats) { stat ->
            StatCard(label = stat.first, value = stat.second)
        }
    }
}

@Composable
fun StatCard(label: String, value: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}