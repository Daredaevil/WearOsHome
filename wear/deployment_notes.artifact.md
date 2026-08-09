# Arc OS — Play Store Deployment Track

## 1. Quality Checklist
- [x] **Round & Square Screen Coverage**: `OrbitCanvas.kt` handles screen rounding via `LocalConfiguration.current.isScreenRound`.
- [x] **Rotary Crown Compliance**: Core orbit mechanic relies on crown input, with touch drag as a fallback (`OrbitCanvas.kt`).
- [x] **Ambient Mode (AOD)**: Implemented in `ArcAmbientController.kt` and `AmbientGlanceScreen.kt`. Battery drain minimized by unregistering sensors.

## 2. Permission Rationale Dialog (Draft)
> **Title**: Improve your Orbit
> **Body**: Arc OS uses sensors to surface the right apps at the right time. We prioritize fitness apps during activity and media apps in the evening. Your data never leaves this watch.
> **Action**: [RationaleDialog.kt](file:///D:/Programs/Projects/Home/wear/src/main/java/com/arcos/launcher/ui/common/RationaleDialog.kt) implemented.

## 3. Privacy Policy (Draft Summary)
> **Local Processing**: All motion data and notification metadata are processed exclusively on the device.
> **Data Categories**: Heart rate/step signals (via Passive Monitoring) and Media Session status.
> **No Transmission**: No personal or sensor data is uploaded to external servers.

## 4. Release Strategy
- **Minified Build**: `assembleRelease` verified (ProGuard rules active).
- **Staged Rollout**: Recommended 5% start to monitor ambient burn-in behavior and sensor battery impact across OEM variations.
