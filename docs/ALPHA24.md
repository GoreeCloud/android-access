# Alpha.24 — screenshot choices

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.24 |
| Last edited | 2026-12-23T20:00:00+00:00 |
| Status | Development preview; see the pull request for hosted results |

Settings now has a Screenshots section. The choice also covers screen recording and screen sharing.

| Choice | What it does |
|---|---|
| Block screenshots | Captures of the app are blank. This is the starting choice. |
| Allow until I leave | Allows captures until you leave the app or the screen turns off. It is never saved. |
| Always allow | Allows captures until you change it. It is remembered. |

**This changes the default.** Earlier versions allowed screenshots. This app is meant to control access to a phone, so it now starts blocked.

With Always allow, a second switch controls the picture in recent apps. It starts hidden. Android 12 and earlier cannot separate the two, so there the recent apps picture follows the main choice, and the app says so.

A saved value that is missing, damaged or unknown counts as blocked. The app has no screen for passwords, PINs or keys. If it gets one, that screen needs its own choice.

The emulator test takes real screen captures and checks that they are blank or visible: on first use, after each choice, after leaving, and in a new process. JVM tests cover saving, damaged values, leaving and the recent apps rule. The recent apps picture itself is not checked on a device. No permission or dependency was added.
