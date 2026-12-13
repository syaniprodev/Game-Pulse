# WuWa Launcher Sync Design (Waveplate)

Status: adapter implemented behind explicit user action. The endpoint is **Community / Unofficial**, documented by community tooling and real captures, not by Kuro Games. Do not present synced values as authoritative game data; always show the source and sync age.

Researched: 2026-12-13. Register entry: `docs/DATA_SOURCES.md`.

## 1. Classification and scope

- The endpoint is the same one used by the official Wuthering Waves **PC launcher widget**. It is undocumented, unauthenticated as a public API, and can change or block clients at any time.
- Scope of this adapter: Waveplate (`Energy`, `MaxEnergy`) and the recovery timestamps. `StoreEnergy` (Waveplate Crystal storage) is parsed and validated, but not persisted or displayed: no verified cap or storage mechanic exists yet, and `ResourceSnapshot` has no crystal field.
- Manual Waveplate entry always remains available and is the fallback.

## 2. Endpoint

Documented by community projects and captures:

```text
POST https://pc-launcher-sdk-api.kurogame.net/game/queryRole?_t={unixSeconds}
Content-Type: application/json

{"oauthCode": "<code>", "playerId": "<uid>", "region": "Asia"}
```

- `region` values observed in community code and captures: `America`, `Asia`, `Europe`, `HMT`, `SEA`.
- `_t` is the current UNIX time in seconds; the launcher sends it as a cache-busting query value.
- No official documentation exists for this route. It was not probed with real credentials in this project.

## 3. Authentication

- The user supplies `oauthCode`, extracted from the PC launcher cache (`%AppData%\KR_G153\A1730\KRSDKUserLauncherCache.json`, XOR-encoded with `0x05`), plus the in-game player UID and region.
- On Android the app cannot read the Windows launcher cache, so the user pastes the code manually.
- Never ask for a Kuro Games account password.
- `oauthCode` is a credential: stored encrypted on-device (Android Keystore AES-GCM), masked in the UI, never logged, and excluded from backup/restore. UID and region are plain preferences.
- The code is a temporary launcher token; community reports say it survives several days of inactivity but expires eventually. The user must paste a fresh one after expiry.

## 4. Response schema (community-documented)

Outer envelope:

```json
{
  "code": 0,
  "message": "success",
  "data": { "Asia": "{\"Base\":{...},\"BattlePass\":{...}}" },
  "timestamp": 1760701824950
}
```

- `data` is keyed by region and each value is a **JSON string**, which must be parsed a second time.
- Only `Base` fields are used:

| Field | Meaning | Use |
|---|---|---|
| `Energy` | current Waveplate | `currentValue` |
| `MaxEnergy` | Waveplate cap (240 at game version 2.7) | `maximumValue` |
| `EnergyRecoverTime` | epoch millis when Waveplate is full; `0` when full | validated, not persisted |
| `StoreEnergy` | Waveplate Crystal storage | parsed, not persisted |
| `StoreEnergyRecoverTime` | epoch millis for crystal storage; `0` while Waveplate regenerates | validated, not persisted |

Unknown fields (name, level, boxes, battle pass, birthday, ...) are ignored and never stored.

## 5. Mapping into GamePulse

- `ResourceSnapshot(game = WUTHERING_WAVES, resourceType = WAVEPLATE, currentValue = Energy, maximumValue = MaxEnergy, observedAt = now, regenerationInterval = 6 min, sourceId = "wuwa-launcher", syncStatus = SYNCED)`.
- `maximumValue` comes from the server, not from the local 240 assumption.
- `observedAt` is the device clock at the moment of the response. Remaining time is derived from that absolute timestamp.
- The recovery timestamps are validated but not persisted, because `ResourceSnapshot` has no partial-tick field. The derived ETA can therefore be up to one regeneration interval (6 minutes) early. Persisting them is a future schema change.

## 6. Scheduling and rate limits

- Sync is user-triggered from the WuWa screen. No polling and no background sync.
- Server code `1005` (`retrying`) means data is still being computed. The client retries at most three attempts total with a linear backoff (1 s, 2 s) and then reports the failure.
- HTTP 429 is reported as rate limited. Do not add automatic retries beyond the bounded `1005` retry.
- Community guidance: do not hammer the endpoint; heavy use can get the client blocked.

## 7. Failure behavior

| Failure | Display | Data |
|---|---|---|
| `oauthCode` expired (`code 1001`, "invalid token") | "Token launcher tidak valid. Ambil oauthCode baru dari launcher PC." | Keep the last snapshot; it ages into `STALE` after one hour |
| Server retrying (`code 1005`) | Retried, then "Server Kuro sedang menyiapkan data. Coba lagi." | Keep last snapshot |
| Rate limited (HTTP 429) | Rate-limit message | Keep last snapshot |
| Other server error (`code != 0`) | Error text with code and message | Keep last snapshot |
| Network timeout / offline | Offline message | Keep last snapshot |
| Malformed / incomplete JSON | Parse error | Keep last snapshot |
| Region missing from `data` | Parse error naming the region | Keep last snapshot |

The provider never deletes or overwrites the previous snapshot on failure. `SourceFreshness` relabels old `SYNCED` data as `STALE`.

## 8. Security and privacy

- `oauthCode` input is masked.
- Storage: separate DataStore file with the code encrypted by an Android Keystore AES-GCM key. UID and region are plain preferences.
- The credential is excluded from Android backup and device transfer, and from the app's own backup/restore.
- No credential or response body is written to logs.
- HTTPS only (`usesCleartextTraffic=false`).

## 9. Provider acceptance checklist

| Item | State |
|---|---|
| Source URL and owner | Kuro Games-operated host; undocumented launcher widget route. Community-documented. |
| Classification | Community / Unofficial |
| Terms and allowed use | Not documented. User's own account and token only; Kuro may block clients. |
| Authentication | `oauthCode` from launcher cache + player UID + region |
| Endpoint and version | `POST pc-launcher-sdk-api.kurogame.net/game/queryRole`; no version header documented |
| Sanitized example response | Community-published captures (see references); no project-local fixture from a real account |
| Fields available | Waveplate current/max, crystal storage, recovery timestamps |
| Rate limits | Undocumented; `1005` retry and 429 handling only |
| Token lifecycle | Temporary launcher token; expires after inactivity |
| Failure / stale behavior | Keep last snapshot, show stale/offline (section 7) |
| Security / privacy | Encrypted local storage, no password collection, no logging |

## 10. Open questions

1. How long does an `oauthCode` stay valid, and does it rotate when the launcher restarts?
2. Are the region wire values stable (`America`, `Asia`, `Europe`, `HMT`, `SEA`)?
3. What is the Waveplate Crystal cap and regeneration rule? Needed before persisting `StoreEnergy`.
4. Will Kuro change or block this route? Assume yes eventually and keep the manual fallback.

## 11. References

- みぃるんにっき (blog.3irun.moe, 2025-10): captured launcher request/response and field breakdown.
- `wuthery/kuro.py`: launcher routes and role-info models.
- `dlwlsdn3642/WuwaTracking`: launcher cache extraction and Android port of the widget.
- `kvnxiao/storekeeper`: launcher cache credential loading.
- SunsetMkt gist: launcher API endpoint notes.
