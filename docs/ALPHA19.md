# Alpha.19 — searchable local activity timeline

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.19 |
| Last edited | 2026-12-11T10:10:59+00:00 |
| Status | Development candidate; hosted acceptance pending |

Expand the existing read-only fictional event view with seven category choices, counts, bounded case-insensitive search by message/category/exact #sequence, results count, reset and distinct empty states. The existing 50-event snapshot, newest-first order, authorization model, event retention and privacy boundaries remain unchanged. Search and filter state live only in the current Activity composition and foreground epoch; no saved state, report export or event persistence. Autocorrect-off request is not an IME privacy guarantee. Reuse shared theme and standard selectable radio rows. Seven pure JVM tests cover the filter projection. Existing synthetic emulator test checks category selection, navigation reset, empty search and reset; actual execution required. No real audit trail, external app monitoring, permissions, network, SDK, broker, or production release.
