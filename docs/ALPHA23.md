# Alpha.23 — fixes from the full review

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.23 |
| Last edited | 2026-12-23T11:26:00+00:00 |
| Status | Development preview; see the pull request for hosted results |

The whole change since the first planning files was reviewed before its first merge to `main`. The review found these defects, all fixed here.

- **Unnamed choices:** the duration choices in the consent dialog and the build details checkbox in Support were not joined to their labels, so a screen reader could not name them. Each row is now one labelled control, at least 48 dp tall.
- **Status bar icons:** the app has its own light and dark setting, but the icons in the status and navigation bars followed the phone's setting. With the app dark and the phone light, dark icons sat on a dark background. They now follow the app.
- **False history entry:** opening Support or the setup guide recorded "Simulation stopped" even when nothing was running. Stopping now does and records nothing unless the simulation is active.
- **Notices:** `NOTICE` said that no outside source was included. It now names the GoreeCloud UI files and the packaged libraries. `SECURITY.md` no longer describes a draft branch.

The emulator test sets the phone to light, then checks the icon setting with the app dark and with the app light. It also checks that a duration choice and the checkbox are joined to their labels. One JVM test covers the history change. No permission, dependency, stored data or network access changed.
