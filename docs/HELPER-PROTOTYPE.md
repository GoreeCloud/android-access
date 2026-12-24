# Helper prototype

This is how Android Access recognises a helper that was started through ADB. Since [Alpha.25](ALPHA25.md) the app uses it. The rules live in `helper-shared`, which the app and a test-only app both build. A second test-only app plays an impostor. Neither test app is in Android Access.

## Why pairing is not enough

ADB pairing lets the phone recognise a computer. It does not let the other side recognise the phone: Android's own `adb` accepts any certificate from the phone, and the phone's ADB service makes a new random certificate key each time it starts. On the phone, another app could pretend to be the ADB service. Source checked at `packages/modules/adb` revision `1cf2f017d312f73b3dc53bda85ef2610e35a80e9`: `transport.cpp` and `daemon/auth.cpp`.

So the ADB connection only starts the helper. It is not trusted for anything else.

## How the helper is recognised

1. The app makes a one-time code of 8 letters and digits and keeps only its SHA-256 digest, in memory.
2. ADB starts the helper as Android's shell user. The helper reads the code from its input.
3. The helper calls the app over Binder. Android reports the caller's user ID, and the caller cannot choose it.
4. The app accepts only user ID 2000 with the right code, within two minutes. An offer allows one attempt, right or wrong. A caller with another user ID is refused before the code is looked at, so it cannot use up the offer.
5. The helper gets a new session value. It is needed for every later call, along with the user ID.
6. The helper waits. Nothing is read until the person allows it.

The helper runs only the operations listed in `HelperOperation.kt`. Each has a fixed command, a strict answer and a time limit. While a command runs, the helper keeps asking whether it is still wanted. If not, it ends that command on the device. If its input closes, because the computer's command ended, the helper stops at once. The app notices within 15 seconds.

## What is tested

`HelperGateTest.kt` covers the rules without a device. `tests/helper_app.py` uses the real app on the hosted emulator as a person would. `tests/helper_lab.py` runs these cases there with the test app:

| Case | Expected result |
|---|---|
| Another app has the right code | Blocked by permission. With the permission granted, refused by user ID. |
| The helper has the right code | Accepted, and three read-only operations answer |
| The code is used again | Refused, and the running session continues |
| Cancel | The command ends on the device; the session continues |
| Revoke | The command and the helper both end |
| Late code | Refused |
| Wrong code | Refused, and the right code no longer works |
| The helper is killed | The session closes |
| The app restarts | The old helper ends by itself |

## Limits

- Other programs started through ADB also run as the shell user. The one-time code separates the helper from them, but one of them could see it briefly in the process list while the helper joins. It works once.
- A compromised computer or a rooted device is not covered.
- The helper uses Android's `content` command for each call, which is slow. It avoids hidden Android interfaces. A lasting connection would need one, and that needs its own decision.
- The helper stays attached to ADB. Keeping it running after the cable is removed is not designed.
- There is no per-app permission and no use by other apps.
- Only the Android 16 emulator is tested. No phone is used.
