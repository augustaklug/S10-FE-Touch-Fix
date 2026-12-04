# Test protocol

## Baseline

Record model, exact build, Android version, CSC, Touch Fix version, Shizuku version and whether USB is attached. Do not run the protection on an unverified build. Start with a 1 s interval, screen-off economy disabled, WakeLock disabled and Notes boost disabled. Enable auto-resume if testing reboot.

With protection active and accepted calls increasing:

- Turn the screen off and on once; disconnect USB.
- Leave the screen on without touching for two minutes; test capacitive touch.
- Lock for five minutes and unlock; test again.
- Open a note in Samsung Notes, write, exit, wait 30 seconds, then test touch.
- Repeat several screen off/on cycles; lock for 30 minutes and test.
- Use the tablet normally for several hours.
- Reboot, manually start Shizuku and check whether protection resumes; open Touch Fix if Android blocked its automatic launch.

The maintainer reported all proposed functional tests successful on X520XXSBDZK3 with v0.3.1. Individual timings and raw logs were not independently recorded in this repository. Repeat on additional devices before claiming broad compatibility.

## Failure investigation

Use the S Pen if touch fails. Mark the event in Touch Fix and export the diagnostic history **before reconnecting USB**, if possible. Test whether a physical screen cycle restores touch without stopping protection. Compare disconnected, wall charger, and PC with ADB (no external command loop). Change only one experimental setting at a time (WakeLock, Notes boost, or interval); monitor battery impact. Do not assume accepted commands imply physical touch is functioning.

Read-only diagnostics (Windows PowerShell, from platform-tools):

```powershell
.\adb.exe shell getprop ro.product.model
.\adb.exe shell getprop ro.build.PDA
.\adb.exe shell getprop ro.build.version.incremental
.\adb.exe shell getprop ro.build.version.release
.\adb.exe shell getprop ro.csc.sales_code
.\adb.exe shell service list | Select-String "InputDevice|secinput"
.\adb.exe shell dumpsys SemInputDeviceManagerService
.\adb.exe shell cat /sys/class/sec/tsp/cmd_result
.\adb.exe logcat -d -s S10FETouchFix
```

For an unsupported build, start with read-only diagnostics. Verify interface, transaction and argument semantics through independent analysis before any mutating call. Never disable the allowlist as a shortcut.

## Reporting

Include exact build, symptoms, USB/power state, settings, reproduction steps, expected/actual result and a redacted diagnostic excerpt. Remove serial numbers, identifiers, personal content and private paths. Do not upload proprietary Samsung JARs, full firmware images, signing keys or unredacted logs.
