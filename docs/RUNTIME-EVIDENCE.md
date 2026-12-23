# Runtime input artifact evidence

Build the debug candidate first with the established Gradle and Android SDK toolchain. The evidence task resolves the existing debugRuntimeClasspath offline, hashes each selected module artifact and records the existing APK digest. It does not modify dependencies or the APK.

```sh
gradle --offline --no-daemon -I tools/runtime-evidence.init.gradle :app:runtimeEvidence
python3 tests/runtime_evidence.py app/build/reports/runtime-evidence.json app/build/outputs/apk/debug/app-debug.apk
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s tests -p test_runtime_evidence.py
```

Repeated selections with the same identity and bytes are consolidated; inconsistent bytes for one identity fail the task. The report contains coordinates, filenames, byte counts and SHA-256 digests, not host paths. The validator checks schema, sorted unique identities, format and exact APK hash. It does not independently rehash the source libraries; the Gradle generator does that. The report is a resolved runtime input inventory, not a complete packaged-component SBOM, signed attestation, license review or vulnerability scan. Do not use an empty advisory result or stale database as release clearance.

Alpha.10 exact local application ebd29c7: 65 observed Gradle selections, 64 unique artifact identities; duplicate AndroidX core selection had identical bytes. Six evidence-validator tests passed. No application code change or version bump for this tool.

For the partial CycloneDX conversion and bounded local advisory review, see [Dependency advisories](DEPENDENCY-ADVISORIES.md).

The runtime input baseline is an explicit, reviewed change-control snapshot. Validate both the APK association and exact resolved inputs:

```sh
python3 tests/runtime_admission.py app/build/reports/runtime-evidence.json app/build/outputs/apk/debug/app-debug.apk security/runtime-input-baseline.json
```

A mismatch is a review blocker, not a reason to auto-refresh the baseline. This is post-resolution runtime-input verification, not a pre-execution build-plugin security guarantee.

## Independent APK payload comparison

For already provenance- and signature-verified APKs in a private workspace, compare exact uncompressed non-directory ZIP entries without extraction or execution. Linux/POSIX JDK build environment; regular-file inputs only; bounded APK size, entry count and total expanded bytes. Unsafe names, duplicate entries, encrypted entries and unsupported file types fail closed. This is not a general untrusted-archive sandbox, signature verifier, APK signing-block equivalence proof, or runtime acceptance.

```sh
umask 077
python3 tests/runtime_apk_comparison.py FIRST.apk SECOND.apk --require-equal --output NEW_PRIVATE_RECEIPT.json
python3 -m unittest discover -s tests -p 'test_runtime_*.py'
```

Output is created exclusively; different payloads are explicitly listed and --require-equal exits nonzero on any difference. Distinct whole-file hashes are retained even if the compared payload matches. No existing archive is modified. Alpha.15 hosted runs 48708994933 and 48710230029 independently reproduced equal 121/121 uncompressed entry hashes and 5/5 DEX payload hashes. The former failed onboarding, the latter passed the full existing API36 smoke. No cause or runtime equivalence inferred from payload equality. Thirteen new comparison tests; no app code, dependency, APK or version change.
