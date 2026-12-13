# Battery and Background-Restriction Testing

Reminders rely on `AlarmManager` (`RTC_WAKEUP`, exact when allowed, `setAndAllowWhileIdle` otherwise). Android can defer alarms in Doze, battery saver, or OEM background restrictions, so delivery must be verified on a real device, not only an emulator. `WorkManager` is not used yet; when background sync is added, test it separately with a minimum 15-minute interval and exponential backoff.

## Automated coverage

- `app/src/androidTest/java/com/gamepulse/core/notification/ReminderSchedulerTest.kt` runs against the real `AlarmManager` on the CI emulator: scheduling, diff-based replacement, cancellation of dropped reminders, persisted state across `ReminderScheduler` instances, and delivery bookkeeping.
- CI runs it through `.github/workflows/instrumented-tests.yml` on an API 34 emulator.
- Doze, battery saver, OEM restrictions, reboot, and timezone changes cannot be proven by that test; use the checklist below.

## Manual device checklist

Prerequisites: debug APK installed, notification permission granted, at least one resource snapshot and one upgrade timer, and a reminder that triggers within a few minutes (a short timer is easiest).

| Scenario | How to set it up | Expected result |
|---|---|---|
| Exact alarms allowed | Settings → Apps → Special access → Alarms & reminders → allow GamePulse | Settings card says exact alarms are available; reminder fires close to its trigger time. |
| Exact alarms denied | Revoke the same special access | Settings card explains the inexact fallback; reminder still arrives, possibly late. |
| Doze | `adb shell dumpsys deviceidle force-idle`, wait past the trigger time, then `adb shell dumpsys deviceidle unforce` | Alarm is deferred while idle and delivered after leaving idle; it is not silently lost. |
| Battery saver | Enable battery saver (or `adb shell settings put global low_power 1`) | Reminder may be delayed; it still arrives. Turn it off with `low_power 0`. |
| Battery optimization whitelist | Settings card → "Buka pengaturan baterai" → don't optimize GamePulse | Card reports that battery optimization no longer restricts reminders. |
| Reboot | Schedule a reminder, `adb reboot` | `BootReceiver` re-plans; the reminder fires after boot and is not duplicated. |
| Timezone change | Change the device timezone, or `adb shell setprop persist.sys.timezone <zone>` on a debuggable build | Timers keep their absolute `finishAt`; the reminder is rescheduled, not shifted by the offset twice. |
| App update | Reinstall with `adb install -r <apk>` | `MY_PACKAGE_REPLACED` re-plans reminders. |
| Force-stop | `adb shell am force-stop com.gamepulse` | Alarms are cleared until the app is opened again (known limitation, not a bug). |
| Notification permission denied | Deny POST_NOTIFICATIONS, let a reminder fire, then grant it | The reminder that fired while denied is lost and is not replayed (known limitation). |

## Evidence log

Record device, Android/OEM version, and result for each run. Do not mark the PLAN item done until a physical-device pass exists.

| Date | Device / Android / OEM | Scenarios passed | Notes |
|---|---|---|---|
| — | Belum diuji di perangkat fisik | — | Automated alarm tests and this checklist only. |

## Do not

- Keep a process or wake lock alive to count down.
- Claim second-exact delivery; Doze can defer even exact alarms.
- Add `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` just to bypass the settings screen; the app links to the system battery-optimization list instead.
