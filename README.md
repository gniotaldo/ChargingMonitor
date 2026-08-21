# Charging Monitor

Android background service and app for monitoring battery stats during charging.

## Features
- **Background Service**: Accurately tracks charging state even when the app is closed. Auto-starts when charger is connected and auto-stops when disconnected.
- **Smart Notification**: Provides real-time compact notification with charging status, current percentage, and Estimated Time to Full (ETA).
- **Battery Health Tracking**: Reads raw Android battery stats (including Android 14+ devices via sysfs fallback) to calculate the actual State of Health (SoH) vs original design capacity.
- **Real-Time Telemetry**: Displays battery cycle count, exact power wattage, voltage, temperature, and current in Amps.
- **Multi-language Support**: Automatically adapts to system settings. Includes full Polish and English localization.
- **Dynamic Theming**: Modern Material 3 GUI with Light & Dark mode support.


## Requirements
- **Minimum**: API 24 (Android 7.0)
- **Target**: API 36 (Android 16)

## Build Instructions

**Debug Build (Fast compilation for testing):**
```bash
./gradlew assembleDebug
```

**Release Build (Optimized and minified):**
```bash
./gradlew assembleRelease
```
