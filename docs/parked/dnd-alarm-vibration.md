# Parked: mark alarm vibrations as "alarm" so they pass DND

**Status:** parked on 2026-12-25. The owner is not convinced yet; do not implement until this is reopened.

## What we know

Evidence comes from the watch's vibration history (`adb shell dumpsys vibrator_manager`), read on 2026-12-22.

- `VibrationHelper` calls `vibrate(effect)` with no attributes, so Android treats GlucoGuard's vibrations as generic (usage `UNKNOWN`).
- On the night of 2026-12-20/21, 13 GlucoGuard vibrations were logged as `ignored_for_settings`. All of them fell inside the scheduled Do Not Disturb window. The first one after DND ended (09:43) did vibrate. They were most likely the false "no data" alarms fixed in 1.0.3.
- Some daytime alarms were logged as `cancelled_by_screen_off`, for example 2026-12-22 at 09:56 and 13:37. With a generic vibration, the alarm stops when the screen turns off and starts again only at the next poll, which feels like about one burst per minute.

- On 2026-12-24 between 14:42 and 15:08 DND was on during the afternoon and glucose was 251–258 (above the DND high threshold). Sentry shows the alarm restarted at every poll, about once a minute, until glucose dropped back to 250. The owner remembers short vibrations, not a continuous one, and did not press any button. So this daytime DND did not block the vibration, unlike the scheduled night DND; the vibration was still cut at each screen-off.

## What we don't know

- Which setting dropped the night vibrations. It could be DND itself, or a sleep/bedtime mode turned on together with it. This was inferred from the timing, not tested.
- Whether a real night alarm (below 60 or above 250 with the DND thresholds) would be dropped. It goes through the same code, so very likely yes, but it has never been observed.

## Proposed change

Vibrate with `VibrationAttributes.USAGE_ALARM` (API 33+; `AudioAttributes.USAGE_ALARM` on older versions).

- It is one attribute on the existing vibrate call. It is not a new notification type and needs no permission.
- The app is not on the Play Store, so no store review can block it.
- The shake-to-snooze confirmation taps would stay generic feedback.

## Limits and risks

1. **Night wake-ups that may not be worth it.** A real "no data" at night is plausible: phone in airplane mode or in another room, network down, LibreLinkUp outage. Today DND silences it by accident. After the change it would vibrate after the no-data threshold and again at every poll. This is the biggest behaviour change.
2. **It may not be enough.** If DND is set to block alarms too ("total silence"), or the watch's sleep mode blocks everything, even alarm-usage vibrations are dropped. It must be tested with the real DND setup, not a simulated one.
3. **Daytime behaviour changes too.** Alarms would vibrate continuously until snoozed or shaken, instead of being cut when the screen turns off. That was the original design, but it is more insistent than what the owner is used to.
4. **Vibration strength** would follow the watch's "alarm vibration" intensity setting, which needs checking.
5. **Low regression risk elsewhere.** Snooze, shake to snooze, silence while charging and the DND thresholds are app logic and do not change.

## If reopened

- Use alarm usage for glucose alarms: they already have wider thresholds in DND, but when they fire they must reach the wrist.
- Decide separately whether "no data" stays silent in DND (on purpose, not by accident) or gets a longer night threshold, for example 30 minutes.
- Test on the watch with the real DND schedule and a temporary simulated glucose alarm.
