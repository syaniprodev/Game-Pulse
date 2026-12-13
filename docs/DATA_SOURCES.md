# Data Source Register

This register is intentionally conservative. No adapter should be implemented from an unverified endpoint or guessed payload. Researched December 2026.

## Source matrix

| Game | Source | Classification | Access / auth | Fields actually available | Fallback | Status |
|---|---|---|---|---|---|---|
| Genshin | HoYoLAB Real-Time Notes (daily-note endpoint used by the HoYoLAB app) | Unofficial — official product feature, but no public developer API; private endpoint used by community libraries | User's own HoYoLAB session cookies (`ltuid_v2` / `ltoken_v2`) plus the client DS signature headers | `current_resin`, `max_resin`, `resin_recovery_time` (seconds), expeditions, commissions, home coin | Manual input | Researched; feasible only with user cookies. Rate limit is roughly 30 accounts/day per cookie; HoYoLAB may change or block the endpoint at any time |
| Genshin | Manual Resin entry | Manual | None | User-entered resin count and timestamp | Primary fallback | Available |
| Genshin | Screenshot OCR | Experimental | Local user-selected image | Uncertain until implemented | Manual input | Optional later phase; needs confirmation before saving |
| WuWa | Official PC launcher widget endpoint (`pc-launcher-sdk-api.kurogame.net`) | Community / Unofficial — undocumented API used by the official launcher widget; community apps extract the `oauthCode` from launcher cache | `oauthCode` + `playerId` + `region` | Waveplate and related resource values (exact schema local to launcher widget) | Manual input | Researched; token is temporary (expires after about a week of inactivity) and Kuro does not document the API |
| WuWa | Manual Waveplate entry | Manual | None | User-entered waveplate count, crystal storage, timestamp | Primary fallback | Available |
| Clash | In-game village Data Export (`Settings → More Settings → Data Export → Copy`) | Official game feature; JSON snapshot; schema not officially documented | None | Buildings, walls, traps, troops, spells, heroes, pets, equipment, builder huts, helpers, and remaining upgrade timers for Home Village and Builder Base | Manual timer entry | Format confirmed as JSON text with entries keyed `data` / `lvl` / `cnt` / `timer`. Exact versioned schema still requires a real sanitized export fixture from the user |
| Clash | Supercell official API (`developer.clashofclans.com`) | Official | Developer JWT with IP allowlist | Player profile, troop/hero levels, clan, leagues, achievements. **No builder or upgrade timers** | Export snapshot | Supplement only; cannot drive upgrade countdowns |

## Key findings
- No public official API provides Genshin Resin or WuWa Waveplate values. Both require user-supplied session credentials against undocumented endpoints, or manual entry.
- Clash upgrade timers are only available from the in-game village export snapshot, not from the official Supercell API.
- Session cookies and `oauthCode` values are credentials: store them only in secure local storage, never log or commit them, and never ask for game account passwords.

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
