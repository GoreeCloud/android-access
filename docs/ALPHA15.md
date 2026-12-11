# Alpha.15 — bounded Support privacy improvements

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.15 |
| Last edited | 2026-12-11T03:50:02+00:00 |
| Status | Development; runtime and privacy acceptance pending |

On API 33 and later, the activity requests exclusion of screenshots from the Recents overview using the public Activity API before rendering its content. API 30–32 retain their prior behavior. This is not a global screenshot, recording, sharing, or operating-system privacy guarantee. Ordinary screenshots remain possible. No FLAG_SECURE or accessibility restriction is introduced.

All four Support text fields request auto-correction disabled using existing Compose keyboard options. A keyboard may ignore this preference, learn from input or otherwise process text independently. No claim that autofill or learning is prevented. The report warning accurately describes these limitations. Existing explicit keep/discard, preview, background disposal and user-selected sharing are unchanged.

Existing regression smoke checks are retained and updated to Alpha.15. They do not prove OEM Recents behavior or keyboard compliance. Dedicated controlled privacy verification across supported versions and assistive technologies remains required. No new dependencies, permissions, network, external access, or persistent report storage. No canonical APK publication during the existing retention exception.
