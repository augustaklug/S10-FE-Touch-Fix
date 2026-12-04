# Maintainer release guide / Guia de publicação

## Pipeline

`Android CI` runs on pushes to main, PRs to main and manual dispatch. It downloads Gradle 8.9 with a pinned SHA-256, uses JDK 17 and Android SDK 35, checks the firmware allowlist and bilingual resources, builds debug and unsigned release APKs, and retains a debug APK artifact for seven days. No signing secrets are used by CI.

`Signed release draft` runs on a pushed `vX.Y.Z` tag in the original repository. The tag must match `versionName`. It repeats the checks, builds an unsigned APK and passes it to a separate signing job. That job signs with the maintainer's key, verifies the signature and alignment, computes SHA-256, and creates an unpublished release draft. Signing secrets are passed only to the signing step. The release uses the changelog as notes. GitHub automatically supplies source archives when the release is published. A draft is not public until the maintainer publishes it.

## One-time key setup (Windows PowerShell)

Run locally, outside the repository. Never share the key, passwords, or Base64 value in chat, issues, commits or logs. Use strong passwords and keep an encrypted offline backup of the keystore, alias and passwords. Do not regenerate the key for later versions.

```powershell
$keytool = "$env:ProgramFiles\Android\Android Studio\jbr\bin\keytool.exe"
$dir = Join-Path $env:USERPROFILE 'TouchFixSigning'
New-Item -ItemType Directory -Force $dir | Out-Null
$ks = Join-Path $dir 'touchfix-release.jks'
if (Test-Path $ks) { throw 'Keystore already exists; do not replace it.' }
& $keytool -genkeypair -v -storetype JKS -keystore $ks -alias touchfix -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=S10 FE Touch Fix'
if ($LASTEXITCODE -ne 0) { throw 'Key generation failed.' }
```

If Android Studio is installed elsewhere, adjust `$keytool` or use `keytool` on PATH. Follow the password prompts; if the key password is the same as the store password, use that same value in both secrets.

Go to repository Settings > Secrets and variables > Actions > New repository secret. Add:

- `ANDROID_KEYSTORE_BASE64`: Base64 of the complete JKS file. Copy directly to the clipboard locally with `[Convert]::ToBase64String([IO.File]::ReadAllBytes($ks)) | Set-Clipboard`, paste into the GitHub secret form, then clear the clipboard (`Set-Clipboard -Value ''`). Avoid clipboard synchronization/history when handling secrets.
- `ANDROID_KEYSTORE_PASSWORD`: keystore password.
- `ANDROID_KEY_ALIAS`: `touchfix`.
- `ANDROID_KEY_PASSWORD`: key password.

Check Actions settings and limit repository write access. Treat any future changes to release workflows as security-sensitive. GitHub Secrets are not a substitute for a private backup.

## Build and publish

1. Check that CI passes on the exact reviewed source commit. Ensure `versionName`, increasing `versionCode`, UI version and changelog agree. If GitHub Actions is disabled, enable it in Settings.
2. Create/push the version tag locally from an up-to-date clone (example v0.4.0):

```powershell
git switch main
git pull --ff-only origin main
git tag -a v0.4.0 -m 'S10 FE Touch Fix v0.4.0'
git push origin refs/tags/v0.4.0
```

3. Inspect Actions > Signed release draft. If secrets were missing, configure them and rerun the failed job (while the build artifact still exists). If draft creation partially succeeded, inspect the draft before retrying; never silently overwrite a published release or reuse a version for different code.
4. Download the APK from the draft, verify `Get-FileHash .\S10-FE-Touch-Fix-v0.4.0.apk -Algorithm SHA256` against `SHA256SUMS.txt`. Test installation and the physical touchscreen, reboot, unplugged use, exiting Samsung Notes and both languages. An existing debug installation with a different signing key must be removed first; export diagnostics and note settings before uninstalling. Reauthorize Shizuku if needed. Keep the same release key for subsequent updates.
5. Only after device validation, edit the draft's notes to document the actual results and publish it manually. If a fix is required, increment the version and push a new tag rather than repointing a released tag.

## Current status

v0.3.1 was validated on one SM-X520 with X520XXSBDZK3. v0.4.0 is a release candidate with bilingual UI and build automation, not independently device-tested yet. CI does not execute the Samsung Binder interface or measure touch reliability. Low-level diagnostic exception details may remain in Portuguese.
