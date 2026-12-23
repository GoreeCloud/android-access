# Host transport check

This is test code that runs on a computer, not a feature of the app. It asks one question before any real ADB access is designed into Android Access: can a session over the official Android platform tools be limited, stopped and withdrawn reliably?

The app has not changed. It still has no ADB access, no Internet permission and no new dependency.

## Rules a session follows

| Rule | How it works |
|---|---|
| Fixed operations only | Five are listed in `tests/host_transport.py`. Four read one value each and one only waits. Text commands are refused before anything runs. |
| Time limits | Each operation has its own limit, and the session has one too. |
| Cancel | Stops the running operation. The session stays open. |
| Revoke | Stops the running operation and ends the session. |
| Tied to one connection | The session remembers the connection number and the device's start-up ID. Both are checked before and after every operation. |
| Any doubt ends it | A timeout, disconnect, unexpected answer, oversized answer or changed connection closes the session for good. |
| One disposable emulator | It refuses to start if any other device is connected, or if the emulator, Android version, user, shell identity or app identity is not the expected one. It refuses root. |

## Tests

`tests/test_runtime_host_transport.py` runs against a stand-in for `adb` that is a real program, so stopping one is tested on a real process. `tests/host_transport_probe.py` repeats the main cases on the hosted emulator after the app test. It writes a receipt with pass or fail for each case, the platform tools version and the checksum of the tested app. The receipt has no device identifiers.

## What this does not prove

- **Pairing.** Nothing here pairs a device or handles a pairing key. ADB pairing cannot prove which phone a later connection reaches; see the [helper prototype](HELPER-PROTOTYPE.md).
- **Access from the app.** The commands run on the computer. The app takes no part.
- **What happens on the device after a stop.** Stopping ends the program on the computer. A command already started on the device may run until it finishes. Real operations will need their own way to stop on the device.
- **Physical phones.** None is used.
- **Hostile computers.** The checks prevent mistakes. They are not a defence against a computer that is already compromised.

## Origin and licence

The check uses `adb` from the Android SDK platform tools that GitHub's setup step installs. Its source is part of the Android Open Source Project under Apache-2.0. The packaged download comes under Google's Android SDK terms. Android Access does not include or redistribute it.

Reference: https://developer.android.com/tools/adb
