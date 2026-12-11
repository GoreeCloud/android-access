# Alpha.14 — local appearance preference continuity

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.14 |
| Last edited | 2026-12-11T03:32:42+00:00 |
| Status | Development; runtime acceptance pending |

Previously dark/light appearance survived screen recreation but reset on a fresh app process. Persist only the chosen Boolean using the existing app-private appearance_and_guidance preferences. Default stays dark when the setting is absent; setup completion remains independent. The full switch row is now one labeled toggle target, with a visible current appearance label. This is a local UI preference, not policy state. No grants, reviews, audit events or report content are persisted. The existing cloud-backup and device-transfer exclusion contracts remain unchanged. No new permission, network, dependency, cloud synchronization or integration claim.

The extended disposable emulator test switches to light, restarts, verifies light and the still-locked recovery gate, switches back to dark and verifies it after another restart. No physical-device or screen-reader acceptance claim until separately qualified. No new canonical APK publication during the artifact retention exception.
