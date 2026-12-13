# HoYoLAB Sync Design (Genshin Resin)

Status: adapter implemented behind explicit user action, but the endpoint is **Unofficial** and two request details remain **unconfirmed**. Do not present synced values as authoritative game data; always show the source and sync age.

Researched: 2026-12-13. Register entry: `docs/DATA_SOURCES.md`.

## 1. Classification and scope

- HoYoLAB Real-Time Notes is an official HoYoverse product feature, but there is **no public developer API**. The endpoint used by the HoYoLAB app and community libraries is private and may change or block clients at any time.
- Scope of this adapter: Genshin Impact Original Resin only (`current_resin`, `max_resin`, `resin_recovery_time`).
- WuWa is not covered. Wuthering Waves is a Kuro Games product and HoYoLAB has no data for it.
- Manual Resin entry always remains available and is the fallback.

## 2. Endpoint

Community-verified endpoint template (international/HoYoLAB server):

```text
https://sg-public-api.hoyolab.com/event/game_record/genshin/api/dailyNote?server={server}&role_id={uid}
```

- `server` values for Genshin: `os_usa` (UID 6), `os_euro` (7), `os_asia` (8/18), `os_cht` (9).
- A no-cookie probe of this endpoint returned HTTP 200 with `retcode 10001` ("Please login"), confirming the route is live (2026-12 research).
- The older `bbs-api-os.hoyolab.com/game_record/genshin/api/dailyNote` form returned HTTP 403 in the same probe and is not used.
- This URL exists in community code (genshin.py, hoyoapi) and was only probed without credentials. It has not been validated with a real session in this project.

## 3. Authentication

- The user supplies their own HoYoLAB session cookie: `ltoken_v2` + `ltuid_v2` (legacy `ltoken` + `ltuid` also exists).
- Never ask for a HoYoverse/game account password.
- The cookie is stored encrypted on-device (Android Keystore AES-GCM) and is never logged, exported in backups, or sent anywhere except the HoYoLAB host.
- Logging out of HoYoLAB invalidates the cookie; the user must paste a fresh one.

## 4. Dynamic Secret (DS) header

The request needs a `DS` header: `timestamp,random,md5hex`. Two documented algorithm variants exist for the overseas daily note, and community implementations disagree on which is currently correct:

| Profile | `x-rpc-client_type` | Salt | Algorithm |
|---|---|---|---|
| A (genshin.py style) | `4` | `6s25p5ox5y14umn1p61aqyyvbvvl3lrt` | `md5("salt=$salt&t=$t&r=$r")`, `r` = 6 letters |
| B (HoYoLAB app style / OSX4) | `5` | `h4c1d6ywfq5bsbnbhm1bzq7bxzzv6srt` | `md5("salt=$salt&t=$t&r=$r&b=&q=$q")`, `r` = 100001..200000, `q` = query params sorted by key |

`x-rpc-app_version` is `1.5.0` in genshin.py. The app version and salts change over time and are the most likely cause of future breakage.

Client behavior: try Profile A, and if the server rejects the request with an authentication-style code (`10001` / `-100`), retry once with Profile B. At most two requests per sync. Which profile works today is **unconfirmed**.

## 5. Response schema (observed fields)

Documented response example (Qiita article, 2024, real HoYoLAB capture):

```json
{
  "retcode": 0,
  "message": "OK",
  "data": {
    "current_resin": 57,
    "max_resin": 200,
    "resin_recovery_time": "68245"
  }
}
```

- `resin_recovery_time` is seconds until full, encoded as a string (some implementations type it as a number). Parser accepts both.
- Unknown fields (expeditions, commissions, home coin, transformer, ...) are ignored; GamePulse only stores Resin.
- `retcode != 0` is an error. `10001` is treated as "session expired / not logged in".

## 6. Mapping into GamePulse

- `ResourceSnapshot(game = GENSHIN, resourceType = ORIGINAL_RESIN, currentValue = current_resin, maximumValue = max_resin, observedAt = now, regenerationInterval = 8 min, sourceId = "hoyolab", syncStatus = SYNCED)`.
- `maximumValue` comes from the server (`max_resin`), not from the local 200 assumption, so higher caps keep working.
- `observedAt` is the device clock at the moment of the response. Remaining time is always derived from that absolute timestamp.
- `resin_recovery_time` is validated but not persisted, because `ResourceSnapshot` has no field for partial tick progress. The derived ETA to full can therefore be up to one regeneration interval (8 minutes) early. Persisting the recovery offset is a future schema change, not a reason to falsify `observedAt`.

## 7. Scheduling and rate limits

- Sync is user-triggered from the Genshin screen. Background sync via WorkManager is intentionally not scheduled yet: the documented limit is roughly 30 accounts/day per cookie, and each cookie is one account.
- No polling loops, no per-second requests.
- When WorkManager sync is added, use a minimum 15-minute interval, exponential backoff, and never retry forever on an auth failure.

## 8. Failure behavior

| Failure | Display | Data |
|---|---|---|
| Cookie expired / invalid (`10001`, `-100`) | "Sesi HoYoLAB kedaluwarsa. Tempel cookie baru." | Keep the last snapshot; it ages into `STALE` after one hour |
| Rate limited / server error | Error text with retcode | Keep last snapshot |
| Network timeout / offline | Offline message | Keep last snapshot |
| Malformed / incomplete JSON | Parse error | Keep last snapshot |
| Different `max_resin` | Accepted | New snapshot with the server maximum |

The provider never deletes or overwrites the previous snapshot on failure. `SourceFreshness` relabels old `SYNCED` data as `STALE`.

## 9. Security and privacy

- Cookie input is masked in the UI.
- Storage: separate DataStore file with the cookie encrypted by an Android Keystore AES-GCM key. UID and server are stored as plain preferences; they are not credentials.
- The cookie is excluded from backup and restore.
- No cookie or response body is written to logs.
- HTTPS only (`usesCleartextTraffic=false`).

## 10. Provider acceptance checklist

| Item | State |
|---|---|
| Source URL and owner | HoYoverse-owned host; private endpoint used by the HoYoLAB app. Community-verified URL. |
| Classification | Unofficial |
| Terms and allowed use | Not documented for third-party clients; user's own account and cookie only. HoYoLAB may block clients. |
| Authentication | Cookie `ltoken_v2` / `ltuid_v2` |
| Endpoint and version | `sg-public-api.hoyolab.com/event/game_record/genshin/api/dailyNote`; app version `1.5.0` in community code, changes over time |
| Sanitized example response | Public documented example (section 5); no project-local fixture captured from a real account |
| Fields available | Resin current/max/recovery; other fields ignored |
| Rate limits | ~30 accounts/day per cookie (community-documented) |
| Token lifecycle | Cookie lives until HoYoLAB logout/expiry |
| Failure / stale behavior | Keep last snapshot, show stale/offline (section 8) |
| Security / privacy | Encrypted local storage, no password collection, no logging |

## 11. Open questions

1. Which DS profile (A or B) is accepted for the current HoYoLAB build? Verify with a real cookie on a test device.
2. Does `x-rpc-app_version` need to track the current HoYoLAB app version for this endpoint?
3. Does the endpoint remain on `sg-public-api.hoyolab.com` or move again?
4. Does a failed DS attempt count against the daily rate limit? Assume yes and keep retries minimal.

## 12. References

- genshin.py (thesadru/genshinstats): overseas salt, DS generation, daily note fields.
- HoYo-STA interface fact sheet (ikaros1017/HoYo-STA): endpoint probe results, header tables, DS variants.
- hoyoapi (vermaysha/hoyoapi): endpoint routes and TypeScript daily-note interface.
- Qiita (hir-247-30, 2024): real captured daily-note response example.
- snap-hutao / Starward: alternative DS salts and client implementations.
