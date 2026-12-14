# Data Source Register

This register is intentionally conservative. No adapter should be implemented from an unverified endpoint or guessed payload. Researched December 2026.

## Source matrix

| Game | Source | Classification | Access / auth | Fields actually available | Fallback | Status |
|---|---|---|---|---|---|---|
| Genshin | HoYoLAB Real-Time Notes (daily-note endpoint used by the HoYoLAB app) | Unofficial — official product feature, but no public developer API; private endpoint used by community libraries | User's own HoYoLAB session cookies (`ltuid_v2` / `ltoken_v2`) plus the client DS signature headers | `current_resin`, `max_resin`, `resin_recovery_time` (seconds), expeditions, commissions, home coin | Manual input | Adapter implemented (user-triggered sync). DS profile is unconfirmed; see `docs/HOYOLAB_SYNC.md`. Rate limit is roughly 30 accounts/day per cookie; HoYoLAB may change or block the endpoint at any time |
| Genshin | Manual Resin entry | Manual | None | User-entered resin count and timestamp | Primary fallback | Available |
| Genshin | Screenshot OCR | Experimental | Local user-selected image, on-device ML Kit Latin OCR | Labeled Resin value (pair or lone number) after local parsing; layout unverified | Manual input | Code implemented but hidden from the UI (December 2026); see `docs/SCREENSHOT_IMPORT.md` |
| WuWa | Official PC launcher widget endpoint (`pc-launcher-sdk-api.kurogame.net`) | Community / Unofficial — undocumented API used by the official launcher widget; community apps extract the `oauthCode` from launcher cache | `oauthCode` + `playerId` + `region` | Waveplate current/max, Waveplate Crystal storage, recovery timestamps (community-documented `Base` fields) | Manual input | Adapter implemented but hidden from the UI (December 2026); the WuWa screen is manual-only. Token is temporary and Kuro does not document the API; see `docs/WUWA_SYNC.md` |
| WuWa | Manual Waveplate entry | Manual | None | User-entered waveplate count, crystal storage, timestamp | Primary fallback | Available |
| WuWa | Screenshot OCR | Experimental | Local user-selected image, on-device ML Kit Latin OCR | Labeled Waveplate value (pair or lone number) after local parsing; crystal shown read-only; layout unverified | Manual input | Code implemented but hidden from the UI (December 2026); see `docs/SCREENSHOT_IMPORT.md` |
| Clash | In-game village Data Export (`Settings → More Settings → Data Export → Copy`) | Official game feature; JSON snapshot; schema not officially documented | None | Buildings, walls, traps, troops, spells, heroes, pets, equipment, builder huts, helpers, and remaining upgrade timers for Home Village and Builder Base | Manual timer entry | Format confirmed as JSON text with entries keyed `data` / `lvl` / `cnt` / `timer`. A real sanitized export fixture exists in tests; the exact versioned schema is still undocumented |
| Clash | Supercell official API (`developer.clashofclans.com`) | Official | Developer JWT with IP allowlist | Player profile, troop/hero levels, clan, leagues, achievements. **No builder or upgrade timers** | Export snapshot | Supplement only; cannot drive upgrade countdowns |
| Clash | `clash-of-clans-data` 0.19.1 (`dataId` catalog) | Community | Local JSON package, MIT | `dataId` to entity name and Home Village / Builder Base classification | Community gists, ClashKingAssets, and stokonn/COCwidgt catalogue for cross-check; GoblinsFarm names | Used by `CocDataCatalog`; not an official Supercell schema. Attribution in `docs/THIRD_PARTY_NOTICES.md` |

## Key findings
- No public official API provides Genshin Resin or WuWa Waveplate values. Both require user-supplied session credentials against undocumented endpoints, or manual entry.
- Clash upgrade timers are only available from the in-game village export snapshot, not from the official Supercell API.
- Clash `data` ID names are community-derived, not documented by Supercell; a real export fixture and independent mappings confirm the timer-relevant IDs, while unnamed cosmetic IDs stay explicit.
- Session cookies and `oauthCode` values are credentials: store them only in secure local storage, never log or commit them, and never ask for game account passwords.

## Phase 5 adapter status (implemented December 2026)
- The manual adapter remains the always-available resource source. `ManualResourceProvider` saves a `ResourceSnapshot` with `sourceId = "manual"`, `SyncStatus.MANUAL`, and an absolute `observedAt` timestamp.
- The HoYoLAB adapter for Genshin Resin is implemented but user-triggered only: `HoYoLabClient` calls the private daily-note endpoint with the user's own cookie, and `HoYoLabResourceProvider` stores a `SYNCED` snapshot using the server's `max_resin`. The endpoint is unofficial, the DS profile is unconfirmed, and no sanitized response captured from a real account is committed. Design and open questions: `docs/HOYOLAB_SYNC.md`.
- HoYoLAB cookies and Kuro `oauthCode` values are stored encrypted with Android Keystore keys in separate DataStore files and are excluded from backup/restore. No game password is collected.
- The WuWa launcher adapter is implemented but hidden from the UI (December 2026); the WuWa screen currently offers manual entry only. `WuwaLauncherClient` posts the user's `oauthCode`, UID, and region to the undocumented launcher route with a bounded retry on server code `1005`, and `WuwaLauncherResourceProvider` stores a `SYNCED` Waveplate snapshot using the server's `MaxEnergy`. The endpoint and schema are community-documented, not official; no real-account fixture is committed. Design and open questions: `docs/WUWA_SYNC.md`.
- The Genshin and WuWa screens show each provider's classification, availability, and the age of the stored snapshot. A `SYNCED` snapshot older than one hour displays `STALE`; manual snapshots remain `MANUAL`.
- Background sync is not scheduled. The WuWa client retries server code `1005` at most three times and reports HTTP 429, but any periodic WorkManager sync still needs a rate-limit/backoff policy; the HoYoLAB limit is roughly 30 accounts/day per cookie.
- Optional screenshot import uses on-device ML Kit Latin OCR on a user-selected image. The parser requires a visible resource label and a candidate must be confirmed before it is saved as `sourceId = "screenshot-ocr"`. The image is never uploaded or persisted. The card is currently hidden from the UI (December 2026), and no real screenshot fixture or exact layout documentation exists yet, so it stays Experimental. See `docs/SCREENSHOT_IMPORT.md`.

## Provider acceptance checklist
- Source URL and owner.
- Official/community/unofficial classification.
- Terms and allowed use.
- Authentication method, if any.
- Endpoint and version.
- Sanitized example response / schema.
- Fields actually available.
- Rate limits and backoff.
- Expiration / token lifecycle.
- Failure and stale-data behavior.
- Security and privacy implications.

Never put secrets in source code, logs, screenshots, or committed config files.
