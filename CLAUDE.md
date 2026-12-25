# GlucoGuard - Wear OS Glucose Alarm App

## Project Goal
A minimal Wear OS app for 24/7 glucose monitoring via LibreLinkUp API. Focuses on safety (vibration alarms) and reliability on Samsung Wear OS 4+, without requiring manual battery optimization bypasses.

## Architecture & Stability Choice

### 1. The "Indestructible" Service
- **`GlucoseMonitorService`**: A Foreground Service (`dataSync` type) using a Partial WakeLock.
- **`AlarmManager` Strategy**: Instead of a software loop, we use `setExactAndAllowWhileIdle`. This forces the system to wake the app even in Doze mode, making it resilient to Samsung's aggressive background killing without needing the "Ignore Battery Optimizations" system dialog.
- **Self-Healing**: Every poll schedules the next one. If the process is killed, the next Alarm triggers a service restart.

### 2. Battery Optimization (Adaptive Polling)
The app dynamically adjusts polling frequency to save battery while maintaining safety:
- **1 min**: Default, or when near thresholds, or with steep trends (↑/↓).
- **2, 5, or 10 min**: When glucose is stable (→) and far from thresholds.
- **Capped below the no-data alarm**: the interval never exceeds the no-data threshold − 1 min (9 min with the default 10), so one failed poll cannot fire a false "no data" alarm. The no-data threshold cannot be set below 2 min.
- **Slight Trend Multiplier**: Threshold distances are doubled (x2) when the trend is moving away or slightly towards a limit (↘/↗) to balance safety and power.

### 3. UX & Integration
- **Ongoing Activity**: Displays live glucose (e.g., "140↗") in the watch launcher/recents.
- **Alarm Flow**: Out-of-range detected → `VibrationHelper` starts → `MainActivity` (on resume) or `AlarmActivity` (via FullScreenIntent) handles the UI.
- **Silence While Charging** (setting, on by default): on a charger, glucose and no-data alarms are skipped and any active alarm is cleared (`ChargingHelper`). Unplugging triggers an immediate poll so alarms resume at once. The settings test alarm always vibrates.
- **Shake to Snooze** (setting, on by default, never in DND): while an alarm vibrates, `VibrationHelper` runs `ShakeDetector` (3 peaks ≥ 2.5g within 1.5s) and holds a partial WakeLock so the accelerometer keeps reporting with the screen off. A shake sends the same `ACTION_SNOOZE` broadcast as the alarm screen, with the last-used snooze length. Tuned on 2026-12-09: a real shake peaked at 3.2–4.7g.

### 4. Remote Logging (Sentry)
- **Project**: `evolve-productive/glucoguard` on sentry.io. The DSN is read at build time from `SENTRY_DSN` or `~/.config/glucoguard/sentry_dsn`, never committed; without it Sentry stays off.
- **Logging**: use `AppLog` (not `android.util.Log`): it writes to logcat and sends the line to Sentry as a log and a breadcrumb. `AppLog.report` also opens an issue.
- **Release builds**: `scripts/build-release.sh` builds, signs (keystore in `~/keys`, password in the macOS Keychain) and uploads the ProGuard mapping to Sentry with the logged-in Sentry CLI, so crash stack traces are readable.
- **Health data**: pass `health = true` for messages with glucose values or thresholds. `HealthDataPolicy` sends them in clear only for the owner's LibreLinkUp account (matched by email SHA-256, never the email itself, since the repo is public); for anyone else digits are redacted. No screenshots or view hierarchy.

## Key Constraints (Samsung Wear OS 4+)
- **Battery Dialogs**: Standard `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` is often blocked/flickers. We bypass this by using `AlarmManager` + `SCHEDULE_EXACT_ALARM`.
- **DND**: App respects system Do Not Disturb by switching to a "DND Profile" with stricter thresholds (Config.kt).

## Parked Decisions
- **Alarm vibration through DND** (`docs/parked/dnd-alarm-vibration.md`): analysis, risks and proposal. Parked by the owner on 2026-12-25; do not implement until reopened.

## Distribution (decided 2026-10-08)
- **No Play Store**: The app will not be published on Google Play. Health-app policy requirements and technical limits outweigh the benefits.
- **GitHub Releases**: Distributed as open source, with a signed release APK attached to GitHub Releases. Every release must be signed with the same keystore, or users have to uninstall before updating.

## To-Do for GitHub Release
- [ ] **Test**: Install and verify the minified release APK on a real watch (login, glucose reading, alarm).
- [ ] **Assets**: Capture screenshots (Main, Settings, Alarm) using Device Mirroring for the README.
- [ ] **Release Notes**: Write install steps and medical disclaimers (Unofficial app, not for medical decisions).

## Implementation Status (Quick Ref)
- [x] **Security**: Credentials in `EncryptedSharedPreferences`.
- [x] **Reliability**: Persistence across reboots (`BootCompletedReceiver`).
- [x] **Safety**: 10-minute WakeLock safety timeout.
- [x] **Compliance**: Privacy policy hosted on GitHub Pages.
- [x] **Localization**: English and Italian support.

## Documentation Guidelines (README.md)
- **Structure**: Maintain a clear separation between **User Guide** (first) and **Technical Notes** (second).
- **Why GlucoGuard?**: Always highlight the lack of reliable alternatives in 2026, the vibration-only focus, and the DND-specific profiles as the primary selling points.
- **Companion Status**: Explicitly mention it as a companion app to visualization suites like Gluroo.
- **Setup Flow**: Never remove or over-simplify the LibreLinkUp caregiver invitation flow; it is the #1 point of failure for users.
- **Clarity**: Keep the tone helpful for users and technical for contributors.
