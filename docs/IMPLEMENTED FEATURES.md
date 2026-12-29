# Implemented features

Current source: 0.1.0-alpha.30, a development preview. Apps, access and results are made up, except the computer helper, which reads three real details. There is no root service, no client SDK and no release.

| Feature | What works | Since |
|---|---|---|
| Computer helper | Start a read-only helper from your own computer over USB, with a one-time code, consent, a time limit and Stop everything. Tested on an emulator only | Alpha.25 |
| Widget | Shows whether anything has access, says when a computer waits for an answer, and has Stop. Three sizes. Tested on an emulator only | Alpha.26 |
| Setup guide | Three short steps, shown on first use and again from Settings | Alpha.7, Alpha.26 |
| Tips | Three, each shown once. Highlight a real control when space permits; scrollable text-only fallback on very short large-text screens. Can be ended and shown again | Alpha.30 |
| Practice | Two made-up apps ask for access. Allow one read or 5, 15 or 60 minutes, read, unplug, stop or lock | Alpha.1 to Alpha.5, Alpha.26 |
| Automatic end | Leaving the app or locking ends every practice access; a new process starts locked | Alpha.4 |
| Activity | Up to 50 entries in memory, in plain sentences, with search, four filters and confirmed clearing while practice is stopped | Alpha.19, Alpha.20, Alpha.26 |
| Tools | Android version, installed build, permission count and helper state, for this app only; and why a computer is still needed | Alpha.6 to Alpha.11, Alpha.26 |
| Support | Bug report with a last look, chosen sharing, a private link for security problems and a question before throwing it away | Alpha.8, Alpha.12 |
| Look | Dark or light and four colors, remembered on the device | Alpha.14, Alpha.18 |
| Screenshot choices | Block, allow until leaving, or always allow, with a separate choice for recent apps; starts blocked | Alpha.24 |
| Official icon | The approved Plugged-in shell icon, with adaptive and themed versions | Alpha.22 |
| Navigation and theme | Shared GoreeCloud UI theme and compact navigation; a rail on large screens | Alpha.16, Alpha.17 |

## Evidence

Each change is checked by JVM tests, Python contract tests, lint, manifest and signature checks, an exact list of 64 runtime inputs, and a scripted run on an Android 16 (API 36) emulator. The pull request and its workflow runs hold the result for each exact revision.

## Known limits

- Runtime checks cover one emulator image. Other Android versions, manufacturers and screen sizes are not qualified.
- Choices are joined to their labels for screen readers. Every page is pictured in dark, light and the largest text on each run. A full screen reader review has not been done.
- Requests to hide Recents previews or turn off keyboard correction depend on Android and the keyboard. They are not guarantees.
