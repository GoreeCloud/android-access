# Alpha.22 — official icon

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.22 |
| Last edited | 2026-12-23T10:12:00+00:00 |
| Status | Development preview; see the pull request for hosted results |

The app now uses its official icon, Plugged-in shell: a phone with a command prompt and a cable. The founder approved it on December 23, 2026. It replaces the first shield-and-check icon, which was never approved.

The four Android files are exact copies of the official ones in [brand-assets](https://github.com/GoreeCloud/brand-assets/tree/main/products/android-access). A test pins their contents, so an accidental change fails the build check. `ic_launcher.xml` sits in `mipmap-anydpi`, because the app supports only Android 11 and later.

Nothing else in the app changed: no new permission, dependency or network access. The icon has been drawn and compared with the approved artwork, but not yet checked in a real phone launcher.
