# Charging Monitor

Android background service and utility for monitoring battery charging parameters.

## Requirements
- **Minimum**: API 24 (Android 7.0)
- **Target**: API 36 (Android 16)

## Features
- Retrieves data from `BatteryManager` (level, voltage, temperature, charging current).
- Calculates charging power.
- Uses native Foreground Service to keep the application alive during charging.

## Build Instructions
```bash
./gradlew assembleDebug
```
