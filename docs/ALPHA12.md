# Alpha.12 — Support draft loss prevention

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.12 |
| Last edited | 2026-12-11T03:04:10+00:00 |
| Status | Local development; release qualification outstanding |

Explicit Back from an edited report opens a discard confirmation, even for incomplete text or an opted-in metadata checkbox. Keep editing preserves the draft; Discard returns to Support and clears the draft and status. Empty drafts exit without confirmation. Preview back returns to editing, not discard. Existing foreground lifecycle disposal remains intentionally unchanged: pausing discards all draft state, including a pending dialog. No report persistence, network access, new permissions, telemetry, external privilege capability or transport changes.

The text-entry warning now distinguishes app-memory storage from the independent behavior of keyboards and Android. Do not enter secrets or personal information. IME learning, autofill and recents capture are not qualified; no blanket privacy guarantee. Existing share and private-report destinations unchanged. The proposed smoke extension uses fictional input and checks cancellation, confirmed discard, fresh draft and the previous background-discard path; runtime execution remains outstanding until actually verified.

Current application source is isolated from the unpublished transport QA changes. No new canonical APK publication while the retention exception remains open.
