# Notification System Plan

## Work split
- AlarmManager: time-sensitive user reminders such as resource thresholds and upgrade completion, subject to Android exact-alarm rules.
- WorkManager: deferrable refresh, maintenance, or export cleanup. It is not the precision countdown mechanism.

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

## Do not
- Keep the app awake just to count down.
- Poll game APIs every second.
- Claim delivery at an exact second when Android can defer the alarm.
