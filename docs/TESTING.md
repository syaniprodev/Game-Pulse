# Testing Strategy

## Unit tests
- Resin ETA / threshold ETA / cap handling.
- Waveplate ETA / threshold ETA.
- Crystal storage rules after verified mechanics are configured.
- Timer remaining-time calculation from absolute timestamps.
- Completed timer transition.
- Invalid / past / missing timestamps.
- Duplicate notification-key generation.
- Accent HEX parsing and validation.
- Import parser fixtures for every supported schema version.

## Integration tests
- Room insert/update/delete and migration.
- DataStore appearance and accent persistence.
- Alarm scheduling/cancellation and reboot restoration.
- Import transaction rollback on malformed data.

## UI tests
- Five-tab morphing navigation.
- Glass intensity selection.
- Dark/light/system theme.
- Per-game accent editing and reset.
- Home Village / Builder Base switching.
- Accessibility and narrow screen layouts.

## Truthfulness
All demo values must display a DEMO or Preview marker. Tests must not use actual user credentials or live game account sessions.
