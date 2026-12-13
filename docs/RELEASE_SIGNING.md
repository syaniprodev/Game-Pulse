# Release Signing

The Gradle signing config and the `Build APK` workflow already support a signed release APK. What is missing is the release keystore and the four repository secrets: this repository does not contain a keystore, and the current environment cannot read or set GitHub secrets. Until those exist, CI produces the debug APK only and skips the release steps.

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

1. `HAS_RELEASE_KEYSTORE` is true only when `KEYSTORE_BASE64` is non-empty.
2. The keystore is decoded to `$RUNNER_TEMP/release.keystore`.
3. `gradle :app:assembleRelease` runs with `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` in the environment; `app/build.gradle.kts` creates the `release` signing config only when all four are present.
4. The signed APK is uploaded as the `gamepulse-release-apk` artifact.

Without the secrets, `assembleRelease` would produce an unsigned APK and the workflow skips that step entirely.

## 5. Verify the artifact

Download `gamepulse-release-apk` from the workflow run, then:

```powershell
keytool -printcert -jarfile app-release.apk
```

or, with Android build tools:

```powershell
apksigner verify --print-certs app-release.apk
```

The certificate fingerprint must match the keystore used above. Also install the APK on a device and confirm it updates over a previous build signed with the same key.

## Status

- Workflow and Gradle plumbing: done.
- Keystore and secrets: **pending, requires the repository owner**. This is why the release-signing task stays open in `PLAN.md`.
