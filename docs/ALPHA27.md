# Alpha.27 — connect on Android 17

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.27 |
| Last edited | 2026-12-25T12:20:00+00:00 |
| Status | Development preview; see the pull request for hosted results |

Since its September 2026 update, Android 17 tells every app that USB debugging is off, also when it is on. Alpha.26 believed that. It asked for USB debugging to be turned on again and never showed a code.

- On Android 17, the line now says **Check it** and opens Android's settings. The code is available as soon as the cable is in.
- On older versions nothing changes: Android still says whether it is on.
- After the helper ran, Android 17 shows "USB debugging may still be on".

Nothing is less safe. Without USB debugging, no computer can use a code, and every code still lasts two minutes and works once. No permission or dependency was added.

The app's file is also much smaller, because its code is now compressed inside it. The app itself is the same.

This was found on a phone. The hosted emulator runs Android 16, which does not hide the setting, so a unit test covers the new case.
