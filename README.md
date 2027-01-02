# Android Access

**Your access. Your control.**

Android Access is a planned native, open-source Android-only Shizuku alternative using Kotlin and Jetpack Compose. User-approved ADB and optional existing-root support, scoped local API mediation, granular consent, expiring sessions, audit history, diagnostics and a developer SDK; Alpha.30 development preview; no release.

## Status
Alpha.30 development preview: a [read-only helper](docs/ALPHA25.md) that your own computer starts over USB, a [widget](docs/ALPHA26.md) that shows who has access, and practice with made-up apps. The helper and widget have been tested on an emulator only. No client SDK, root support or public release exists. Core functionality is intended to be offline and user-controlled. No exploit, remote privileged interface or unrestricted command proxy is in scope.

- [Implemented features](docs/IMPLEMENTED%20FEATURES.md)
- [Planned features](docs/PLANNED%20FEATURES.md)
- [Roadmap](docs/ROADMAP.md)
- [Changelogs](docs/CHANGELOGS.md)
- [Integrations](docs/INTEGRATIONS.md)
- [Competitive objectives](docs/COMPETITIVE-OBJECTIVES.md)

## License
Apache-2.0 for first-party Android Access materials. The source-vendored GC UI theme, generated palettes, floating navigation and upstream palette tests retain their MIT license; the [exact upstream notice](app/src/main/assets/licenses/gc-ui-MIT.txt) is packaged in the APK. See [pinned source provenance](docs/GC-UI-SOURCE-PROVENANCE.json). This does not establish complete dependency-license clearance.

## Development
See [Alpha.30 interactive tips](docs/ALPHA30.md), [Alpha.29 until I leave](docs/ALPHA29.md), [Alpha.28 narrower widget](docs/ALPHA28.md), [Alpha.27 connect on Android 17](docs/ALPHA27.md), [Alpha.26 finished screens](docs/ALPHA26.md), [Alpha.25 connect your computer](docs/ALPHA25.md), [Alpha.24 screenshot choices](docs/ALPHA24.md), [Alpha.23 review fixes](docs/ALPHA23.md), [Alpha.22 official icon](docs/ALPHA22.md), [Alpha.21 read-only session overview](docs/ALPHA21.md), [Alpha.20 local history controls](docs/ALPHA20.md), [Alpha.19 searchable local timeline](docs/ALPHA19.md), [Alpha.18 local shared accents](docs/ALPHA18.md), [Alpha.17 shared compact navigation](docs/ALPHA17.md), [Alpha.16 shared native theme](docs/ALPHA16.md), [Alpha.15 Support privacy](docs/ALPHA15.md), [Alpha.14 local appearance preference](docs/ALPHA14.md), [Alpha.13 build version display](docs/ALPHA13.md), [Alpha.12 Support draft protection](docs/ALPHA12.md), [Alpha.11 scope and safety boundaries](docs/ALPHA11.md), [Alpha.10](docs/ALPHA10.md), [Alpha.9](docs/ALPHA9.md), [Alpha.8](docs/ALPHA8.md), [Alpha.7](docs/ALPHA7.md), [Alpha.6](docs/ALPHA6.md), [Alpha.5](docs/ALPHA5.md), [Alpha.4](docs/ALPHA4.md), [Alpha.3](docs/ALPHA3.md), [Alpha.2](docs/ALPHA2.md) and [Alpha.1](docs/ALPHA1.md). Use Gradle 9.7.1, JDK 21 and Android SDK 37.1; run the Android verification workflow or its documented Gradle tasks. Build tooling compatibility and full runtime qualification remain under review.
