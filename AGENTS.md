# Android Access engineering guidance

Android Access is a native Android-only development project; the protected main branch and reviewable pull requests govern source changes. The owner-maintained project documentation in OpenCloud is authoritative for governance and requirements; repository documentation and verified CI are authoritative for source and exact implementation evidence.

## Commands
- Gradle 9.7.1 / JDK 21: `gradle --offline --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`.
- Source manifest: `python3 tests/manifest_contract.py`.
- Decode the debug APK with SDK apkanalyzer and pipe to `python3 tests/apk_contract.py` with pipefail.
- Evidence tool: see docs/RUNTIME-EVIDENCE.md.
- Screens: reuse `Look.kt` and `helper/HelperScreens.kt`. No cards or panels. Solid cable means real access, dotted means practice. Look at the `helper-screens` pictures of the hosted run after any visual change.
- Helper: `python3 tests/helper_lab_contract.py`; `tests/helper_lab.py` and `tests/helper_app.py` run only on the hosted emulator.
- Runtime smoke: explicit disposable emulator only; see tests/emulator_smoke.py and the hosted workflow. No physical device mutation without separately verified device scope.
- Validate workflow changes with actionlint and shell syntax checks.

## Boundaries and definition of done
The current app is a policy lab, a same-process own-package inspection service and a read-only computer helper. The helper runs only the fixed operations in `HelperOperation.kt`; adding one, or letting another app use it, needs its own review. Do not introduce unrestricted command execution, external service exposure, debugging activation, root, real client grants or persisted authorization data without reviewed architecture, threat model and applicable qualification. Keep secrets and private records outside repository source, fixtures and logs. Inspect shared GoreeCloud components before implementing common functions; document integration and licensing gaps. Use existing issue/PR and work records rather than duplicates. Preserve required android and android-runtime checks, scoped source changes and rollback; distinguish local tests, hosted tests, actual runtime, independent review and release acceptance. Report unverified or skipped checks. No Stable or Candidate designation without the governing gates.
