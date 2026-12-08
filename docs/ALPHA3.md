# Alpha.3 — foreground-safe policy lab and adaptive layout

This candidate is still a local, nonprivileged simulator. No real client authentication, ADB, root, system permission grant, hidden API access, exported broker, network or persistent security state.

- The model begins outside the foreground. Starting, approving, requesting and clearing lockdown require foreground state. Pausing invalidates all pending reviews and grants, stops active simulation and preserves a latched lockdown.
- The activity uses an Android ViewModel to retain in-memory lockdown and event state across activity configuration recreation. Process restart resets the simulator; no actual privileged state survives.
- The refresh loop is restricted to resumed activity state. Event filters use structured event types, not localized message-string searches.
- Compact screens use the floating bottom navigation, expanded screens use a rail and bounded content width. Navigation uses original vector strokes instead of text glyphs; consent text scrolls and page changes reset scroll position.
- Added three JVM regression tests: background start/approval rejection, pause revocation and lockdown preservation, and typed event classification.
- Emulator-only smoke helper uses explicit serial, emulator identity verification, bounded calls and private evidence. No physical-device mutation. Alpha.2 installed/launched on API 36, but its earlier UI assertion failed; do not claim acceptance. API 35 phone AVD image is missing. Alpha.3 runtime verification is separate from local build and unit tests.

Qualification at initial commit: local Gradle build, 22/22 JVM tests and manifest/backup contracts passed; exact CI and emulator results to be recorded on verification. No Stable claim.
