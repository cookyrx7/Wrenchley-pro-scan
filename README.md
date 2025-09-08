# Wrenchley Pro Scan (Android)
- Pro tabs: Dashboard • Live • DTCs • Service • Topology • Adapter
- Classic BT SPP and BLE transport (auto-discovered notify/write characteristics)
- Auto VIN read + decoder + multi-frame assembler
- Topology probe (OBD + UDS) with friendly ECU names and response-id inference
- Gauges with decoded PIDs: RPM, Speed, Coolant, Boost (MAP-BARO), MAF, Battery, STFT/LTFT, λ
- Brand catalogs (JSON) & demo bi-di actions (success parsing); Security Access seed/key demo
- Adapter script runner for CAN-FD enablement (depends on your adapter vendor commands)

## Build
Open in Android Studio. Pair OBDLink MX+. In **Adapter** choose BLE or Classic, Scan → Connect.
Use the script box for any adapter-specific CAN-FD commands (e.g., OBDLink STP/STF…).
