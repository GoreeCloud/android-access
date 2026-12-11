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

## Compiled privacy regression contract

Run after the established debug build, using the pinned Kotlin/AGP class output and JDK javap:

```sh
python3 -m unittest discover -s tests -p 'test_runtime_*.py'
python3 tests/runtime_privacy_contract.py app/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes
```

The primary Android CI job now checks the compiled JVM class instructions: SDK 33 conditional branch skips the Recents request on lower versions; the request passes false before Compose content; the pinned Kotlin default-argument constructor explicitly initializes the shared keyboard auto-correction option with false; four expected report-field call sites reference those options. The contract is deliberately tied to the reviewed compiler shape and fails closed if it changes. It is a bounded static regression guard, not general bytecode dataflow analysis, packaged DEX verification, OEM Recents behavior or IME compliance. Nine synthetic validator tests include an operandless-instruction parser regression and negative controls for changed guards/arguments, missing calls and changed keyboard options. Existing APK and emulator tests remain mandatory.
