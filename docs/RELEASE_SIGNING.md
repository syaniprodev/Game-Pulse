# Release Signing

`Build APK` produces a debug APK and an unsigned release APK without signing secrets. A separate job can sign the release APK on pushes to `main` once the repository owner configures all four secrets.

## 1. Create the keystore (once, outside the repository)

Requires JDK 17 (`keytool` on `PATH`). Keep the file outside the project directory; `.gitignore` already excludes `*.jks` and `*.keystore` as a second line of defense.

```powershell
keytool -genkeypair -v -keystore gamepulse-release.jks -alias gamepulse `
  -keyalg RSA -keysize 2048 -validity 10000
```

Back up the keystore and its passwords. Losing them means future updates cannot be signed with the same identity and must be published under a new package or app identity.

## 2. Base64-encode the keystore

PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("gamepulse-release.jks")) |
  Set-Content -NoNewline keystore.b64
```

bash:

```bash
base64 -w0 gamepulse-release.jks > keystore.b64
```

Delete `keystore.b64` after step 3; it is the keystore in plain text.

## 3. Add the repository secrets

GitHub → repository → Settings → Secrets and variables → Actions → New repository secret:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | contents of `keystore.b64` |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | `gamepulse` (or the alias used above) |
| `KEY_PASSWORD` | key password |

Or with an admin-scoped `gh` token:

```powershell
gh secret set KEYSTORE_BASE64 --repo syaniprodev/Game-Pulse < keystore.b64
gh secret set KEYSTORE_PASSWORD --repo syaniprodev/Game-Pulse
gh secret set KEY_ALIAS --repo syaniprodev/Game-Pulse
gh secret set KEY_PASSWORD --repo syaniprodev/Game-Pulse
```

## 4. How CI uses them

`.github/workflows/build-apk.yml`:

1. Pull requests, manual runs and pushes to `main` build the universal `gamepulse-debug-apk` and `gamepulse-release-arm64-v8a-unsigned-apk`. CI checks that the release APK contains native libraries only for `arm64-v8a`. The job summary lists each APK's size in bytes before artifact compression. The unsigned APK needs a signature before installation.
2. Only a successful build on a push to `syaniprodev/Game-Pulse`'s `main` branch can start signing. If any secret is missing, the signing steps are skipped.
3. A fresh runner downloads the unsigned APK from the same run. Only the signing step receives the secret values. It decodes the keystore in `$RUNNER_TEMP`, signs and verifies with `apksigner`, records the signed APK size and removes the keystore on exit.
4. The verified APK is uploaded as `gamepulse-release-arm64-v8a-apk`.

Local Gradle signing remains available with `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` set. CI keeps these values out of Gradle.

## 5. Verify the artifact

Extract `gamepulse-release-arm64-v8a-apk` from the workflow run and verify it with Android Build Tools.

```powershell
apksigner verify --print-certs app-release.apk
```

The certificate fingerprint must match the keystore used above. Also install the APK on a device and confirm it updates over a previous build signed with the same key.

## Status

- Workflow and Gradle plumbing: done.
- Keystore and secrets: **pending, requires the repository owner**. This is why the release-signing task stays open in `PLAN.md`.
