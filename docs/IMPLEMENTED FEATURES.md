# Implemented features

Current source: 0.1.0-alpha.25, a development preview. Clients, grants, events and results are fictional, except the computer helper, which reads three real details. There is no root service, no client SDK and no release.

| Feature | What works | Since |
|---|---|---|
| Computer helper | Start a read-only helper from your own computer over USB, with a one-time code, consent, a time limit and Stop everything. Tested on an emulator only | Alpha.25 |
| Policy lab | Start, stop, lock down and recover a simulated access service with fictional clients | Alpha.1 |
| Consent and grants | Review and approve or deny one capability at a time, for one operation or a limited time; revoke one grant or all of them | Alpha.2 to Alpha.5 |
| Automatic revocation | Leaving the app or locking down revokes every grant; a new process needs recovery before anything runs | Alpha.4 |
| Access Sessions | Read-only list of active fictional grants, nearest expiry first, with time remaining | Alpha.21 |
| Access Timeline | Up to 50 events in memory, with categories, search, a capacity indicator and confirmed clearing while stopped | Alpha.19, Alpha.20 |
| Access Doctor | Installed build, Android version, declared permissions and local service connection for this app only | Alpha.6, Alpha.10 |
| Activation readiness | Read-only assessment; activation itself stays blocked | Alpha.11 |
| Support | Bug report editor with preview, chosen sharing, private vulnerability link and discard confirmation | Alpha.8, Alpha.12 |
| Appearance | Dark or light and four shared accents, remembered on the device | Alpha.14, Alpha.18 |
| Screenshot choices | Block, allow until leaving, or always allow, with a separate choice for recent apps; starts blocked | Alpha.24 |
| Official icon | The approved Plugged-in shell icon, with adaptive and themed versions | Alpha.22 |
| Navigation and theme | Shared GoreeCloud UI theme and compact navigation; a rail on large screens | Alpha.16, Alpha.17 |

## Evidence

Each change is checked by JVM tests, Python contract tests, lint, manifest and signature checks, an exact list of 64 runtime inputs, and a scripted run on an Android 16 (API 36) emulator. The pull request and its workflow runs hold the result for each exact revision.

## Known limits

- Runtime checks cover one emulator image. Other Android versions, manufacturers and screen sizes are not qualified.
- Duration choices and the build details checkbox are now joined to their labels for screen readers. A full screen reader, large text and visual review has not been done.
- Requests to hide Recents previews or turn off keyboard correction depend on Android and the keyboard. They are not guarantees.
