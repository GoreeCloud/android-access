# Alpha.13 — truthful build version display

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.13 |
| Last edited | 2026-12-11T03:22:12+00:00 |
| Status | Development; runtime qualification required |

Alpha.12 package metadata correctly identified its version, but the shared page header still displayed a fixed Alpha.11 label. Replace the hardcoded label with the generated BuildConfig.VERSION_NAME, produced from the same Gradle version declaration used for the APK. Enable BuildConfig generation without adding runtime dependencies. Unit test the generated prerelease version/code and package identity; require the visible version and installed package diagnostics to agree in the existing disposable emulator acceptance test. Preserve prior Support and policy checks.

No change to the app's privileges, permissions, transport, persistence or network access. No new canonical APK while the artifact retention exception remains unresolved. No release designation or physical-device claim.
