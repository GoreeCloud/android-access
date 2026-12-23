# Alpha.18 — local shared accent selection

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.18 |
| Last edited | 2026-12-11T09:42:55+00:00 |
| Status | Local development candidate; hosted runtime outstanding |

Use the four existing GoreeAccent values (Iris, Lagoon, Ember, Moss), without changing the pinned theme or tokens. Settings exposes the current accent and a labeled single-selection dialog. Persist only the canonical ID in the existing private appearance_and_guidance preferences, default Moss for missing/unknown values and wrong stored type. No migration of authorization or report data; existing backup exclusions remain. Wallpaper colors remain off; no new dependency, permission, network or persistence of security data.

Expand the consumer contrast regression from 18 to 72 opaque role pairs (four supported accents, two appearances, nine pairs). This is not rendered or AT accessibility qualification. Two JVM tests cover canonical IDs and safe defaults. The existing synthetic emulator test is extended to select Lagoon, verify it after the existing fresh-process light-mode restart, restore Moss and verify it after the existing dark-mode restart; recovery must remain required. No new canonical APK, production release, or privileged activation. Local qualification before publication; prior hosted engineering run remains intact.
