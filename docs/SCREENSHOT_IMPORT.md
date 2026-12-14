# Screenshot Import (OCR)

Status: implemented for Genshin Resin and WuWa Waveplate, but **currently hidden
from the UI** (December 2026). The code and tests are retained; the Genshin screen
offers HoYoLAB sync plus manual entry, and the WuWa screen is manual-only.
Classification: **Experimental**. A parsed value is never saved without the user
confirming it first.

Reviewed: 2026-12-13. Related register: `docs/DATA_SOURCES.md`.

## 1. Scope

- Genshin Impact: current Original Resin.
- Wuthering Waves: current Waveplate. Waveplate Crystal is read and shown for
  information only; it is not persisted because its cap and storage mechanic are
  unverified and `ResourceSnapshot` has no crystal field.
- Clash of Clans is not handled by OCR. It uses the in-game JSON export import
  (`docs/COC_IMPORT_FORMAT.md`).
- Manual entry remains the always-available fallback.

## 2. Flow

The flow below describes the retained implementation. `ScreenshotImportCard` is
currently not wired into any screen.

1. The user taps **Pilih gambar**. The Android photo picker opens through
   `ActivityResultContracts.PickVisualMedia`; no storage permission is requested.
2. The selected image is read locally and passed to on-device ML Kit text
   recognition (Latin model bundled in the APK).
3. `ScreenshotValueParser` turns the OCR text into zero or more candidates.
4. The UI shows each candidate with the raw OCR line. The user selects one and
   taps **Simpan**; only then is a `ResourceSnapshot` written.
5. The saved snapshot uses `sourceId = "screenshot-ocr"`, `SyncStatus.MANUAL`, the
   device clock as `observedAt`, and the locally configured maximum (not a
   number read from the screenshot). The source is registered as an experimental
   provider in `ProviderStatusCatalog`, but the screens currently filter it out.

## 3. Parser rules

The parser is intentionally conservative because no real screenshot fixture or
official UI layout documentation exists in this repository.

| Rule | Behavior |
|---|---|
| Label required | A line must contain `resin` (Genshin) or `waveplate` / `wave plate` (WuWa), or a number-only line must directly follow such a label line. Otherwise the numbers are ignored. |
| Other Resin kinds | Lines with `condensed`, `fragile`, or `transient` are ignored. |
| Preferred form | `current/max` (spaces allowed), for example `120 / 200`. |
| Lone number | Accepted only when exactly one number remains after removing time (`5:59`) and percentage tokens. |
| Ambiguous line | Two or more remaining numbers are skipped and reported. |
| Maximum check | A value above the configured maximum is rejected with a note. A different maximum on screen is noted but does not change the local configuration. |
| Duplicates | Repeated values are merged; at most three candidates are shown. |
| Crystal | Lines containing `crystal` are separated from Waveplate and reported read-only. |
| Negative numbers | Not matched. |

OCR of stylized fonts, non-Latin UI languages, or overlapping numbers can fail
or misread digits. The confirmation step exists precisely because OCR output is
not authoritative.

## 4. Privacy and security

- OCR runs on-device with the bundled ML Kit model. The image is not uploaded.
- The image is not copied into app storage; only the confirmed integer value is
  saved to Room.
- No account credentials are involved, and no new Android permission is needed.
- The OCR text is kept only in transient UI state, not logged.

## 5. Dependency

- `com.google.mlkit:text-recognition:16.0.1` (bundled Latin text recognition).
- ML Kit is a Google SDK governed by the ML Kit Terms of Service
  (https://developers.google.com/ml-kit/terms); it is not an open-source library.
  See `docs/THIRD_PARTY_NOTICES.md`.
- The bundled model increases APK size. The unbundled Play Services variant was
  not chosen because the app must work offline-first.

## 6. Limitations and open questions

- No sanitized screenshot fixture from a real device is committed.
- The exact in-game and HoYoLAB/Kuro launcher layouts are unverified; the parser
  depends on visible labels.
- Latin OCR only; a Chinese/Japanese UI screenshot will probably not parse.
- The photo picker and ML Kit path have no automated UI test; they need a device
  or emulator. The parser and snapshot provider have JVM unit tests.
- Waveplate Crystal parsing is informational until its mechanics are verified.
- Whether OCR should also cover Clash screens is undecided; the export import is
  the intended Clash path.

## 7. Tests

- `ScreenshotValueParserTest`: label requirement, pair and lone-number parsing,
  excluded Resin variants, recovery-timer stripping, ambiguity, maximum
  validation, screen/local maximum mismatch, crystal separation, deduplication,
  and negative numbers.
- `ScreenshotResourceProviderTest`: the confirmed value is stored with the
  `screenshot-ocr` source id, `MANUAL` status, absolute timestamp, and configured
  maximum.
