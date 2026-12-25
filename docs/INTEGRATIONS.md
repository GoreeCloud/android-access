# Integrations

None of the six GoreeCloud platform integrations is complete. The app has no internet permission and needs no account.

| Platform | Today | Still needed |
|---|---|---|
| GoreeCloud UI | Partial: pinned theme, four palettes, compact navigation and type scale; the app adds its icon's colors ([provenance](GC-UI-SOURCE-PROVENANCE.json)) | Visual and accessibility acceptance |
| Mesh | None. The local inspection service is private to this app | A reviewed local service contract |
| Identity | None, and none needed for offline use | Verified caller identity for real clients |
| Open Sync | None. Preferences stay on the device | Sync for appearance only. Grants and credentials must never sync |
| Wardveil | None. Checks run in this repository only | Vulnerability evidence for the exact release |
| GoreeShield | None. Reports leave the app only when the user shares them | Shared consent and retention contract |

## Third-party components

AndroidX, Jetpack Compose and Kotlin libraries. The exact 64 runtime inputs are listed in the [baseline](../security/runtime-input-baseline.json), and CI rejects any change to them. A first review is in [dependency advisories](DEPENDENCY-ADVISORIES.md). No ADB library has been adopted; see the [transport review](TRANSPORT-REVIEW.md).

## GoreeCloud CLI

`ucli android-access start` starts the [computer helper](ALPHA25.md). It checks that GoreeCloud signed the installed app, then passes on the code from the phone.

## Planned product connections

App Store, APK Installer, Uninstaller, Launcher and Android Toolkit. Each needs explicit consent and its own test evidence.
