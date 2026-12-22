# <img src="art/logo.svg" width="32" vertical-align="middle"> GlucoGuard for Wear OS

**GlucoGuard** is a high-reliability, background monitoring and alarm system for LibreLinkUp users on Wear OS. It is designed to be your "safety net": a minimalist app that ensures you never miss a glucose alert, even when your watch is in deep sleep.

---

## 🩺 User Guide

### Why GlucoGuard?
As of 2026, many existing glucose monitoring apps for Wear OS have stopped working or lack essential safety features. Most fail to provide a **dependable, vibration-only alarm system** that actually works on the watch. 

GlucoGuard was created to fill this gap with a focus on one fundamental goal: **Reliable Alerts**.
- **Vibration-Only Focus**: No disruptive sounds, just persistent vibration patterns that ensure you notice the alert.
- **Smart DND (Day/Night) Profiles**: Unlike other apps, GlucoGuard supports differentiated thresholds based on your watch's **Do Not Disturb** state. You can have strict limits during the day and safer, wider limits for the night to avoid alarm fatigue.
- **The Perfect Companion**: GlucoGuard is designed as a "safety net". We recommend using it alongside your favorite visualization app (like **Gluroo**) for your watchface. While other apps handle the "view", GlucoGuard handles the "safety".
- **Always-On Protection**: Uses advanced hardware Alarms to wake up and check your data even in deep sleep, bypassing the aggressive battery management of modern watches like the Samsung Galaxy series.

- **Adaptive Polling**: The app dynamically "relaxes" checks up to 10 minutes when you are stable and safe to save battery, but stays at 1 minute when near limits. Checks always run more often than your "No Data" alarm time (at most that time minus 1 minute), so a single missed check never triggers a false alarm.
- **Quiet on the Charger**: When the watch is on its charger it is not on your wrist, so alarms stay silent instead of rattling it off the table. As soon as you unplug it, GlucoGuard checks your glucose right away and alarms again if you are still out of range. On by default; you can turn it off in Settings → Thresholds.
- **Shake to Snooze**: Hands busy? Shake your wrist firmly three times while the alarm vibrates to snooze it for your usual snooze time; two short taps confirm it. Disabled in Do Not Disturb, so a movement in your sleep can never silence a night alarm. On by default; you can turn it off in Settings → Thresholds.

### Quick Setup
1. **Invite Yourself as a Caregiver**: In your official **FreeStyle Libre** phone app, go to "Connected Apps" -> "LibreLinkUp" and invite your own email (or a secondary one).
2. **Create a Caregiver Account**: Use the link in the invitation email to create a **separate** account on the **LibreLinkUp** platform.
3. **Accept the Invitation**: Log into the official **LibreLinkUp mobile app** at least once to accept the invitation and terms.
4. **Configure GlucoGuard**: Enter these caregiver credentials in the watch app's Settings. 
   *Note: GlucoGuard connects to the cloud, so your phone must be uploading data for the watch to receive it.*

---

## 🛠 Developer & Architecture Notes

### Stability & Resilience
- **`AlarmManager` Strategy**: To bypass Samsung Wear OS 4+ background restrictions, we use `setExactAndAllowWhileIdle`. This forces the system to grant a CPU window for the polling service even in Doze mode.
- **Foreground Service**: Runs as a `dataSync` type with a `Partial WakeLock` to ensure network completion.
- **Self-Healing**: Every poll schedules the next one. If the process is killed by the OS, the next hardware alarm will trigger a service restart.

### Adaptive Polling Algorithm
The polling frequency is dynamic based on:
- **Glucose Distance**: Distance from Low/High thresholds (30, 20, 10 mg/dL steps).
- **Trend Velocity**: Constants (→) vs Slight (↗/↘) vs Rapid (↑/↓).
- **Directional Multipliers**: Threshold distances are doubled (x2) when the trend is moving away from a limit to maximize battery life without compromising safety.

### Technical Stack
- **UI**: Jetpack Compose for Wear OS (Material 3).
- **Storage**: `EncryptedSharedPreferences` for secure credential storage.
- **API**: Direct integration with LibreLinkUp (Abbott) cloud.
- **Diagnostics**: Release APKs published by the maintainer send crash reports and app logs to the maintainer's Sentry project to debug alarm issues. Glucose values and thresholds in those logs are redacted, and no screenshots, email or credentials are sent. Builds from source have no Sentry DSN and send nothing.

---

## 📜 Disclaimer & License

**NOT FOR MEDICAL USE**: This is an unofficial, third-party application. It is NOT affiliated with Abbott Laboratories. Use it for informational purposes only. Never make medical decisions based on this app. Always verify with a blood glucose meter.

**License**: MIT License. Copyright (c) 2024-2026.
