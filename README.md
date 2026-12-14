# MAXXLION™ Smart Power — Android App

**SHREE MADHAV POWER SOLUTION PRIVATE LIMITED** (Haldwani, Uttarakhand)

Unified Android mobile app for **MAXXLION™** Solar Hybrid Inverters (`PAB500W3V2M`, ESP32-C3 Wi-Fi SoftAP) and Smart LiFePO4 Batteries (JBD / Daly BLE BMS), with offline-first Store-and-Forward Cloud Sync.

## Architecture Overview
- **Module A (`core/network`, `InverterScreen`, `RawInspectorScreen`)**:
  - Elejoy Hybrid Inverter (`PAB500W3V2M`, ESP32-C3 SoftAP `PAB500W3V2M_XXXXXX` / `MAXXLION_XXXXXX`, pass `12345678`, `http://192.168.4.1:8080`, 2000ms poll).
  - **Android 10+ SoftAP Routing (`SoftApNetworkBinder`)**: Tracks `TRANSPORT_WIFI` networks without requiring `NET_CAPABILITY_INTERNET`, pins OkHttp `SocketFactory` + `Dns` directly to the Wi-Fi `Network`, and supports one-tap `WifiNetworkSpecifier` connection without dropping mobile data for cloud sync.
  - Endpoints: `GET /get_current_params`, `GET /read_version` (40-byte slice), `POST /soc_set`, `POST /restore_defaults`.
  - **On-Site Raw Inspector**: Live raw JSON viewer, scaling formula verification table, `DCState` U16 bitmap breakdown, and demo simulator with fault injection.
- **Module B (`core/ble`, `BatteryScreen`)**:
  - BLE scanner filtered to `MAXXLION_`, `xiaoxiang`, `JBD`, `DL-` prefixes.
  - JBD (`0xFF00` / `0xFF01` / `0xFF02`) & Daly (`0xFFF0` / `0xFFF1` / `0xFFF2`) GATT clients and frame parsers with checksum verification.
- **Module C (`core/sync`, `CloudSyncScreen`)**:
  - SQLite offline queue (`TelemetryQueueStore`) + `WorkManager` (`CloudSyncWorker`) pushing to `POST /api/v1/telemetry/sync` when validated internet returns.

## Build & Test
```powershell
cd d:\projects\maxlion-app
.\gradlew.bat testDebugUnitTest assembleDebug
```
APK output: `app\build\outputs\apk\debug\app-debug.apk`
