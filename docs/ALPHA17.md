# Alpha.17 — shared compact navigation candidate

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.17 |
| Last edited | 2026-12-11T04:30:28+00:00 |
| Status | Isolated local development; runtime acceptance outstanding |

Reuse the exact unmodified GoreeFloatingNavigationBar and GoreeDestination types from the already reviewed and pinned gc-ui revision 3e7b713f0dd8d0308dfaaae91b724f976db319d3. Extend the source provenance and regression pin to cover the new file. Existing MIT notice applies and both CI stages continue to check the packaged notice. Compact navigation uses the same five stable enum IDs and labels; shared component handles repeated selected-destination taps, rounded container and gesture insets. Keep the existing expanded navigation rail and existing Scaffold content padding. No new dependencies, permissions, persistence or privileged behavior. The new synthetic smoke assertion checks labels and repeated Home selection, not complete accessibility or visual behavior. Existing smoke checks remain. Local candidate only until prior Alpha.16 hosted acceptance and this revision's qualification. No canonical APK expansion.

## Consumer opaque-color regression checks

AndroidAccessMossContrastTest checks nine relevant role pairs in both Moss appearances: labels on the solid navigation surface, selected-container labels, subdued content text, brand text, focus ring and outline comparisons. The engineering thresholds are 4.5:1 for the six text pairs and 3:1 for the three focus/outline pairs. Known black/white, same-color and symmetry references test the calculation. All 18 pairs passed preliminary independent calculations; the JVM suite must pass before acceptance. Minimum measured ratio across the text pairs was approximately 5.91:1; across focus/outline pairs approximately 4.95:1. These are static opaque-token checks, not measurement of rendered text or actual focus indicators, disabled states, overlays, contrast under tonal elevation, large fonts, or assistive technologies. No full accessibility conformance claim. Pinned upstream sources, application code, package version and build inputs are unchanged.
