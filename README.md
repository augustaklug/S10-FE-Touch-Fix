# S10 FE Touch Fix

**A rootless workaround for intermittent capacitive touchscreen freezes on the Samsung Galaxy Tab S10 FE Wi-Fi (SM-X520).**

English | [Português brasileiro](README.pt-BR.md)

> **v0.4.0 — signed release candidate.** Automated compilation, compatibility tests, translation checks and APK signature verification have passed. A release draft was generated on December 4, 2026; publication and physical device testing of v0.4.0 are still pending. The previous v0.3.1 worked on one tested SM-X520 running Android 17. This is a preventive workaround, not a repair of the underlying hardware or driver. Long-term reliability and battery impact have not been quantified.

[Releases / downloads](https://github.com/augustaklug/S10-FE-Touch-Fix/releases) · [Build and signing results](https://github.com/augustaklug/S10-FE-Touch-Fix/actions/runs/47439814367) · [MIT License](LICENSE)

## The problem

On the affected tablet, the capacitive touchscreen may stop reporting input after inactivity or a screen wake cycle, while the S Pen and external keyboard/touchpad remain usable. A screen off/on cycle can restore touch temporarily. Earlier observations identified the Himax HX83102J controller and `sec_touchscreen` input device; the root cause remains unconfirmed.

We found that Samsung Notes activates a touchscreen command called `set_note_mode,1`. Reapplying that mode periodically before a freeze prevented the issue in our tests. Applying it after a freeze does not necessarily restore touch immediately.

## Supported builds

| Model | Exact firmware build | Android | Evidence |
| --- | --- | --- | --- |
| SM-X520 | `X520ZCSBCZK2` | 16 | ADB command and Shizuku UserService v0.2 validated; earlier Notes/USB issue observed |
| SM-X520 | `X520XXSBDZK3` | 17 | ADB command validated; v0.3.1 functional tests reported successful, including unplugged use and exiting Notes |

The second build was installed from a global firmware package distributed for Brazil; the tested device reported active CSC `EUX`. Compatibility is determined by the exact build, not by CSC. Other models, LTE/5G variants and firmware builds are blocked until independently verified. No claim of compatibility with all Tab S10 FE devices is made.

## How it works

```mermaid
flowchart TD
    A[Touch Fix foreground service] --> B[Shizuku UserService - shell UID 2000]
    B --> C[Samsung SemInputDeviceManagerService]
    C --> D[set_note_mode,1]
    D --> E[Preventive touchscreen mode]
    A --> F[Retry and local diagnostic log]
```

The application uses a narrowly scoped Java Binder endpoint, checks the firmware in both the app and UserService, and accepts only the enable operation. It does not expose arbitrary shell commands. No root, bootloader unlock, Knox modification or firmware patching is required. A computer is not needed during normal operation once Shizuku is running.

## Install and use

### Download the APK

The first signed release draft has been generated. Once it is published, open [GitHub Releases](https://github.com/augustaklug/S10-FE-Touch-Fix/releases) and expand **Assets** to download:

- `S10-FE-Touch-Fix-v0.4.0.apk` — installable, signed Android application.
- `SHA256SUMS.txt` — SHA-256 checksum for integrity verification.

The draft is not publicly downloadable yet. Until publication, the source-build instructions below remain available. Do not download an APK from an untrusted mirror.

To verify the downloaded APK in Windows PowerShell, run the following in the download directory and compare the result with the published checksum:

```powershell
Get-FileHash .\S10-FE-Touch-Fix-v0.4.0.apk -Algorithm SHA256
```

**Migrating from a debug build:** Android only accepts an in-place update signed with the same key. If you installed an earlier development APK with a different signature, export any diagnostic logs and record your settings, uninstall the old Touch Fix, then install the signed APK and authorize it again in Shizuku. Uninstalling deletes local app data. Future official updates will use the same release key.

### First setup

1. Confirm the exact model and firmware match the compatibility table. Enable Developer options and USB or wireless debugging.
2. Install [Shizuku](https://github.com/RikkaApps/Shizuku/releases). Version 13.6.0.r1086.2650830c was used in our tests. Start it via ADB or wireless debugging using the instructions displayed by Shizuku; do not use root mode.
3. Install the downloaded APK (allow installation from that source if prompted), open Touch Fix, grant its Shizuku authorization and allow notifications. Set battery usage for both apps to unrestricted if available.
4. Set the interval to **1 second**. Leave screen-off economy, experimental WakeLock and Notes boost disabled initially. Enable restart-on-boot if desired.
5. Start protection and confirm the accepted-call counter increases. If touch has already stopped, use the physical power button to turn the screen off and on. Disconnect USB and test.

### After reboot

Unlock the device and manually start Shizuku via wireless debugging. If protection was previously enabled and restart-on-boot is selected, Touch Fix attempts to resume and reconnect automatically. If Android prevents its background launch, open Touch Fix and verify the status. Wireless pairing normally persists; a PC is not required if wireless debugging is available. Shizuku itself does not survive a reboot in ADB mode.

If the app stops working after a firmware update, do not bypass the compatibility checks. File an issue with the exact build instead.

## Build from source (Windows)

Requirements: Android Studio, JDK 17 or 21, Android SDK Platform 35, Build-Tools 35.0.0, Android Gradle Plugin 8.7.3 and Gradle 8.9. The project does not include a binary Gradle wrapper.

Open this repository root in Android Studio and sync. If the SDK location is missing, configure it in SDK Manager or create `local.properties` with `sdk.dir=C:/Users/YourUser/AppData/Local/Android/Sdk` (adjust to your real path).

Alternatively, from PowerShell at the repository root:

```powershell
powershell -ExecutionPolicy Bypass -File .\build-windows.ps1
```

The script retrieves Gradle from its official distribution URL and verifies the published SHA-256 before extraction when installing the cached distribution. Review the script before executing it. After building, install with ADB:

```powershell
C:\platform-tools\adb.exe install -r .\app\build\outputs\apk\debug\app-debug.apk
```

An update must use the same signing key as the previous installation. The APK built locally with the debug key is for testing. See [tests](tests/README.md) for the pure Java allowlist checks.

## Research and troubleshooting

- [Technical findings and observed evidence](docs/TECHNICAL-FINDINGS.md)
- [Testing and reporting protocol](docs/TESTING.md)
- [Changelog](CHANGELOG.md)
- [Full Portuguese documentation](README.pt-BR.md)

The app keeps rotating diagnostic logs locally and allows manual export. It does not collect note contents or upload diagnostics automatically. Review and redact logs before sharing. If Shizuku reports `provider is null`, revoking and regranting authorization and restarting Touch Fix resolved this issue on the tested setup.

## Limitations

This application is unofficial and not affiliated with Samsung. It uses an undocumented, firmware-specific Samsung interface; an accepted Binder call is not proof that physical touch is working. Long-term stability, power usage and broader device compatibility remain open questions. Do not execute undocumented transactions on unknown firmware or share proprietary firmware binaries. Contact Samsung support for persistent hardware issues.

## Automated builds and releases

[Android CI](https://github.com/augustaklug/S10-FE-Touch-Fix/actions/workflows/build.yml) builds debug and unsigned release APKs and tests the firmware allowlist and translations. The [signed release workflow](https://github.com/augustaklug/S10-FE-Touch-Fix/actions/workflows/release.yml) signs with the project's permanent key, verifies the APK and generates a checksum and an unpublished release draft for each valid version tag.

| Validation | v0.4.0 status |
| --- | --- |
| Automated Android build | [Passed](https://github.com/augustaklug/S10-FE-Touch-Fix/actions/runs/47438868964) |
| Compatibility and translation tests | Passed |
| APK signing and verification | [Passed](https://github.com/augustaklug/S10-FE-Touch-Fix/actions/runs/47439814367) |
| Release draft creation | Passed |
| Physical device validation of the signed APK | Pending |
| Public release publication | Pending |

See the [release guide](docs/RELEASING.md). The app follows the device language (Portuguese or English fallback). Automated checks do not exercise the physical touchscreen or establish battery life.

## License

This project's original code and documentation are licensed under the [MIT License](LICENSE). Third-party dependencies remain under their respective licenses. Samsung firmware and proprietary components are not distributed.
