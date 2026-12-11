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
