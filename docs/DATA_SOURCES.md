# Data Source Register

This register is intentionally conservative. No adapter should be implemented from an unverified endpoint or guessed payload.

| Game | Candidate source | Classification until verified | Fallback | Status |
|---|---|---|---|---|
| Genshin | HoYoLAB Real-Time Notes | Official product feature; technical access method must be validated | Manual input | Research required |
| Genshin | Community endpoint / third-party package | Community or unofficial | Manual input | Research required |
| WuWa | Public/community tracker endpoint | Community or unofficial | Manual input | Research required |
| WuWa | Screenshot OCR | Local user-selected input | Manual input | Optional later phase |
| Clash | User-initiated village data export | Game-provided export snapshot | Manual timer entry | Parser format needs fixtures |
| Clash | Public Supercell API | Official, limited fields | Export snapshot | Supplement only; validate field coverage |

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
