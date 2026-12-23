# Alpha.21 — read-only fictional Access Sessions

| Document control | Value |
|---|---|
| Internal document revision | rev.2 |
| External document version | 0.1.0-alpha.21 |
| Last edited | 2026-12-23T09:26:00+00:00 |
| Status | Published for hosted acceptance; see the pull request for the result |

Home exposes a centralized, read-only overview of the existing fictional grant snapshot. Displays only foreground active nonexpired grants, sorts nearest expiry first with stable ties, distinguishes one-operation and timed grants and shows rounded remaining time. No new operations, actual privileges or permission decisions. Existing refresh/expiry, pause, lockdown and recovery behavior unchanged. Six unit tests exercise projection, expiry, invalid lifecycle, stable order, arithmetic and real fictional model consumption/revocation. Synthetic smoke adds stopped empty state after existing acceptance. Active overview rendered runtime qualification remains outstanding. Client search now bounded120 characters, composition/foreground-epoch memory only, no saved-state persistence, autocorrection disabled as a request only. No new permissions, dependencies, network, storage or real SDK. No production release.

## Active overview check

The emulator test now approves a second one-operation grant, opens the overview, and checks that it lists one active session with one operation remaining and an expiry. The earlier check that a stopped lab lists no sessions is unchanged. This covers one grant on one emulator image. Several grants at once, live countdown updates, large text and screen readers are still untested on screen.

## Time limit

Workflow 51297096721 passed every check it reached, including the active overview, and was then stopped by the 480-second limit before the last step. The previous run had used 454 of those seconds. The limit is now 720 seconds, inside the job's 25-minute limit. No check was removed or relaxed.
