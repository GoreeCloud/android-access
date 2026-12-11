# Alpha.21 — read-only fictional Access Sessions

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.21 |
| Last edited | 2026-12-11T10:42:09+00:00 |
| Status | Isolated local candidate; hosted acceptance outstanding |

Home exposes a centralized, read-only overview of the existing fictional grant snapshot. Displays only foreground active nonexpired grants, sorts nearest expiry first with stable ties, distinguishes one-operation and timed grants and shows rounded remaining time. No new operations, actual privileges or permission decisions. Existing refresh/expiry, pause, lockdown and recovery behavior unchanged. Six unit tests exercise projection, expiry, invalid lifecycle, stable order, arithmetic and real fictional model consumption/revocation. Synthetic smoke adds stopped empty state after existing acceptance. Active overview rendered runtime qualification remains outstanding. Client search now bounded120 characters, composition/foreground-epoch memory only, no saved-state persistence, autocorrection disabled as a request only. No new permissions, dependencies, network, storage or real SDK. No production release.
