# Technical findings

## Observations and evidence

- On the investigated SM-X520, capacitive input stopped after inactivity; `sec_touchscreen` events and IRQ activity ceased. S Pen and external keyboard/touchpad remained usable. The earlier recorded input node was `/dev/input/event10`; input numbering can change across boots/builds. The underlying cause is unknown.
- The recorded controller is Himax HX83102J. Samsung Notes was observed to enable Note Mode; prevention works best before a freeze. Powering the screen off and on can restore the opportunity to prevent it again.
- In the earlier CHN setup, exiting Notes caused freezes when USB was disconnected but not when connected to ADB. No external ADB command loop was active. Power management as the cause remains a hypothesis, not a conclusion.
- An ordinary app could not find the Samsung service; a Shizuku UserService running as shell UID 2000 succeeded. The app reuses this approach rather than granting arbitrary shell access.

## Firmware and command validation

| Item | CHN | Global OXM |
| --- | --- | --- |
| PDA / incremental build | X520ZCSBCZK2 | X520XXSBDZK3 |
| Display ID | BP4A.251205.006.X520ZCSBCZK2 | CP2A.260605.016.X520XXSBDZK3 |
| Android | 16 | 17 |
| Binder service | SemInputDeviceManagerService | SemInputDeviceManagerService |
| Descriptor | com.samsung.android.hardware.secinputdev.ISemInputDeviceManager | same |
| Transaction | 27 | 27 |
| Device enum value | 100 | 100 |
| Command enum value | 10 | 10 |

Prior comparative DEX analysis in the project recorded transaction 27 as `setCommand(Device, Command, String)` returning an integer, with the command mapped to `set_note_mode`. The Samsung firmware binaries are deliberately not included. The transaction, serialization, firmware checks and descriptor checks can be inspected in `TouchUserService.java` and `FirmwareCompatibility.java`.

The Android 17 service dump reported HAL 2.0, `TSP(1)` with `set_note_mode` in its supported command list, and `NOTE_APP: 0` changing to `NOTE_APP: 1` when Notes was opened. The tested device had active CSC EUX.

**Only on the two verified builds above**, after exiting Samsung Notes and cycling the screen if necessary, the following PowerShell command was tested:

```powershell
.\adb.exe shell service call SemInputDeviceManagerService 27 i32 1 i32 100 i32 1 i32 10 s16 1
```

The two leading `i32 1` values are presence markers for the typed arguments. The payload sends device 100, command 10, string `1`. This is an undocumented interface and must not be tried on unverified firmware.

Actual results reported on X520XXSBDZK3, December 4, 2026:

```text
Result: Parcel( 00000000 00000001   '........')
```

```powershell
.\adb.exe shell dumpsys SemInputDeviceManagerService | Select-String "NOTE_APP"
# NOTE_APP: 1
.\adb.exe shell cat /sys/class/sec/tsp/cmd_result
# set_note_mode,1:OK
```

These confirm service and driver command acceptance, not the physical health of the controller. Subsequent functional tests with the v0.3.1 app were reported successful by the maintainer, including unplugged operation and exiting Samsung Notes. These are single-device observations; no instrumented long-term or power measurements were supplied.

## Implementation

- `FirmwareCompatibility`: exact build allowlist; checked by both client and privileged UserService.
- `TouchBinder`: limited endpoint for enabling Note Mode, authorization and compatibility checks.
- `TouchUserService`: shell UID 2000 check, service descriptor validation, fixed Parcel payload and transaction. No arbitrary shell command endpoint; no disable operation.
- `ProtectionService`: foreground service, periodic reapplication, screen/power event bursts, reconnect with exponential backoff and diagnostic logging.
- `BootReceiver`: optional resume when protection was enabled before reboot, subject to Android background restrictions; Shizuku still needs manual startup.
- `ProtectionTile`: Quick Settings access; opens the app and toggles protection.
- `DiagnosticLog`: local rotating logs, manually exportable; not a touch sensor measurement.

The v0.3.1 application logic is preserved in this repository preparation. Only documentation and repository housekeeping have changed.

## Open questions

- Root cause of the freeze and the relationship to inactivity or power management.
- Why the CHN setup was sensitive to exiting Notes while disconnected from USB.
- Battery impact of periodic commands and screen-off operation.
- Long-term stability, behavior after updates, and independent replication on additional SM-X520 devices.

## References

- [Shizuku API](https://github.com/RikkaApps/Shizuku-API)
- [Android foreground service types](https://developer.android.com/develop/background-work/services/fgs/service-types)
- [Android UsageStatsManager](https://developer.android.com/reference/android/app/usage/UsageStatsManager)
