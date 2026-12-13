# Notification System

## Work split
- AlarmManager: time-sensitive user reminders such as resource thresholds and upgrade completion, subject to Android exact-alarm rules.
- WorkManager: deferrable refresh, maintenance, or export cleanup. It is not the precision countdown mechanism. Not implemented yet.

## Required behavior
- Unique notification identity by game/profile/timer/threshold.
- Cancel old pending reminders when source data changes.
- Reschedule after import, manual adjustment, timezone changes, and device reboot.
- Prevent duplicate delivery after process restart.
- Ask for Android 13+ notification permission at a contextual moment.
- Explain when exact alarm scheduling is unavailable and use an inexact fallback.

## Notification categories
- Resin threshold / full.
- Waveplate threshold / full.
- Crystal storage milestone / full, only when data model supports it.
- Builder available.
- Laboratory research completed.
- Pet House upgrade completed.
- Master Builder available.
- Star Laboratory research completed.

## Implemented (Phase 4)
- `domain/reminder/ReminderPlanner` derives the 80/90/100% resource thresholds and upgrade completion reminders from absolute timestamps. Each reminder carries the metadata needed to revalidate it at delivery (game, resource type, threshold, timer id).
- Request codes go through `RequestCodeAllocator`. Production uses the persisted `core/notification/ReminderRequestCodeStore`; tests use `InMemoryRequestCodeAllocator`. A hash collision can no longer silently drop a reminder.
- `core/notification/ReminderScheduler` applies a plan as a diff under one process-wide lock: unchanged alarms keep running, changed or dropped alarms are cancelled, new or changed ones are scheduled, and the persisted state is written after scheduling so a crash midway is reconciled by the next plan. Notifications of dropped reminders are cancelled too.
- `ReminderReceiver` re-derives the content from Room at delivery: a deleted or later-rescheduled timer, or a resource below its threshold, is dropped instead of shown with stale text. Timer titles distinguish builder, laboratory, pet house, Master Builder, and Star Laboratory.
- Tapping a reminder opens the matching tab (Home / Genshin / WuWa / Clash).
- `BootReceiver` re-plans on boot, time or timezone change, app update (`MY_PACKAGE_REPLACED`), and exact-alarm permission change.
- Settings shows the app permission, blocked channels, exact-alarm availability with a link to the system setting, and whether battery optimization restricts the app (with a link to the battery-optimization list).
- `ReminderSchedulerTest` (androidTest) covers scheduling, diff replacement, cancellation, persisted state across instances, and delivery bookkeeping on the CI emulator. Doze, battery saver, reboot, and OEM restrictions use the manual checklist in `docs/BATTERY_TESTING.md`.
- Exact alarms fall back to `setAndAllowWhileIdle`; a `SecurityException` at scheduling time also falls back instead of crashing.

## Known limitations
- WorkManager is not used yet, so nothing refreshes in the background.
- Reminders are rescheduled only while the UI is active or one of the listed broadcasts arrives; a force-stop clears alarms until the app is opened.
- Waveplate Crystal has no mechanics or snapshot yet, so it has no reminder.
- Thresholds are fixed at 80/90/100% and are not user-configurable.
- If POST_NOTIFICATIONS is denied when an alarm fires, that reminder is lost and is not retried after the permission is granted.
- Doze can defer even exact alarms; the app never claims second-exact delivery.
- Battery/Doze/OEM behavior has automated alarm tests and a device checklist (`docs/BATTERY_TESTING.md`) but no physical-device pass yet.

## Do not
- Keep the app awake just to count down.
- Poll game APIs every second.
- Claim delivery at an exact second when Android can defer the alarm.
