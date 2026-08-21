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

import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate

class MainActivity : AppCompatActivity() {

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
        val sharedPrefs = getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
        val themePref = sharedPrefs.getInt("THEME_PREF", 0)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val uiModeManager = getSystemService(android.content.Context.UI_MODE_SERVICE) as android.app.UiModeManager
            uiModeManager.setApplicationNightMode(
                when (themePref) {
                    1 -> android.app.UiModeManager.MODE_NIGHT_NO
                    2 -> android.app.UiModeManager.MODE_NIGHT_YES
                    else -> android.app.UiModeManager.MODE_NIGHT_AUTO
                }
            )
        }
        AppCompatDelegate.setDefaultNightMode(
            when (themePref) {
                1 -> AppCompatDelegate.MODE_NIGHT_NO
                2 -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
        super.onCreate(savedInstanceState)
        dataProvider = AndroidBatteryDataProvider(this)
        enableEdgeToEdge()
        setContent {
            var themePref by remember { mutableIntStateOf(sharedPrefs.getInt("THEME_PREF", 0)) }
            val isDarkTheme = when (themePref) {
                1 -> false
                2 -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            ChargingMonitorTheme(darkTheme = isDarkTheme) {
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

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(
                        modifier = Modifier,
                        batteryInfo = batteryInfo,
                        etaSeconds = etaSeconds,
                        themePref = themePref,
                        onThemePrefChange = { newPref ->
                            themePref = newPref
                            sharedPrefs.edit().putInt("THEME_PREF", newPref).apply()
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                val uiModeManager = getSystemService(android.content.Context.UI_MODE_SERVICE) as android.app.UiModeManager
                                uiModeManager.setApplicationNightMode(
                                    when (newPref) {
                                        1 -> android.app.UiModeManager.MODE_NIGHT_NO
                                        2 -> android.app.UiModeManager.MODE_NIGHT_YES
                                        else -> android.app.UiModeManager.MODE_NIGHT_AUTO
                                    }
                                )
                            }
                            AppCompatDelegate.setDefaultNightMode(
                                when (newPref) {
                                    1 -> AppCompatDelegate.MODE_NIGHT_NO
                                    2 -> AppCompatDelegate.MODE_NIGHT_YES
                                    else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                                }
                            )
                        },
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
    themePref: Int,
    onThemePrefChange: (Int) -> Unit,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit
) {
    val isServiceRunning by ChargingMonitorService.isRunning.collectAsState()

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
            horizontalArrangement = Arrangement.End
        ) {
            var expanded by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { expanded = true }) {
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(android.R.drawable.ic_menu_preferences),
                        contentDescription = "Settings"
                    )
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    Text(
                        text = "App Theme",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    DropdownMenuItem(text = { Text("System") }, onClick = { onThemePrefChange(0); expanded = false })
                    DropdownMenuItem(text = { Text("Light") }, onClick = { onThemePrefChange(1); expanded = false })
                    DropdownMenuItem(text = { Text("Dark") }, onClick = { onThemePrefChange(2); expanded = false })
                }
            }
        }

        Icon(
            painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_bolt),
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
            BatteryStatsGrid(batteryInfo, etaSeconds, modifier = Modifier)
        } else {
            Box(modifier = Modifier, contentAlignment = Alignment.Center) {
                AnimatedLoadingScreen()
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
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
        
        Spacer(modifier = Modifier.weight(1f))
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
    
    if (info.healthStatus != null) {
        val healthText = if (info.stateOfHealth != null && info.stateOfHealth > 0) {
            "${info.healthStatus} (${info.stateOfHealth}%)"
        } else {
            info.healthStatus
        }
        stats.add("Health" to healthText)
    }
    
    info.cycleCount?.let { stats.add("Cycles" to it.toString()) }
    info.chargeCounterMah?.let { stats.add("Capacity" to "$it mAh") }

    if (etaSeconds != null) {
        val h = etaSeconds / 3600
        val m = (etaSeconds % 3600) / 60
        val etaFormatted = if (h > 0) "${h}h ${m}m" else "${m}m"
        stats.add("Full in" to etaFormatted)
    }

    Column(
        modifier = modifier.fillMaxWidth().padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val chunkedStats = stats.chunked(2)
        for (rowStats in chunkedStats) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (stat in rowStats) {
                    Box(modifier = Modifier.weight(1f)) {
                        StatCard(label = stat.first, value = stat.second)
                    }
                }
                // If there's an odd number of items, add an empty spacer for the second column
                if (rowStats.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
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

@Composable
fun AnimatedLoadingScreen() {
    var dotCount by remember { mutableStateOf(0) }
    
    LaunchedEffect(Unit) {
        while(true) {
            delay(500)
            dotCount = (dotCount + 1) % 4
        }
    }
    
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_bolt),
            contentDescription = "Loading",
            modifier = Modifier.size(64.dp).padding(bottom = 16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Loading data" + ".".repeat(dotCount),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}