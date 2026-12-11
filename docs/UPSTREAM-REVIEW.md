# Upstream provenance checkpoint

2026-12-08: GitHub metadata, HEAD and root license object readback only. No upstream implementation imported or executed.

| Reference | Observed commit | GitHub license identification |
|---|---|---|
| RikkaApps/Shizuku | b844bc491f1790c72328e1a8e5b2349f8978f0ea | Apache-2.0 |
| RikkaApps/Shizuku-API | 5ab1d6f844ca6d24fff691bdaa3bc44c308ce1ca | MIT |
| MuntashirAkon/libadb-android | c849886ebc6d48e7b46d967e78a6bb65c90c3b74 | NOASSERTION; inspect COPYING |
| MuntashirAkon/AppManager | dc4154f4c04399602895f31f9390bb66b25ea8a0 | NOASSERTION; inspect COPYING |
| GoreeCloud/android-toolkit | 70655c1c210984bc72a4a93436eaf8a6e3c59d8b | Apache-2.0 |

These observations do not qualify any dependency or authorize copying code. Source-level review, transitive dependencies, security advisories, exact rights, attribution and interoperability remain gates before adoption. The Alpha.1 lab uses only Android/Jetpack build and runtime dependencies and original simulation code; no ADB/root integration.

## Alpha.2 follow-up
- Exact libadb-android COPYING at c849886ebc6d48e7b46d967e78a6bb65c90c3b74 explicitly offers GPL-3.0-or-later or Apache-2.0, with additional component licenses possible. No source adopted; inspect LICENSES and component/dependency rights before any reuse.
- Exact App Manager COPYING at dc4154f4c04399602895f31f9390bb66b25ea8a0 specifies GPL-3.0-or-later and additional possible licenses. Keep as an independent UX/research reference; no copying into the Apache-licensed candidate.
- Android Toolkit README and tree at 70655c1c210984bc72a4a93436eaf8a6e3c59d8b describe sdk-core, android-kit, APK inspection tooling and explicit composite integration. No published Maven artifact or privileged broker is documented. The current in-memory lab needs neither networking nor atomic file writes; avoid redundant dependency integration. Review qualified SDK APIs before future reuse.
- Shizuku API tree at 5ab1d6f844ca6d24fff691bdaa3bc44c308ce1ca identifies its public Java client source and documented interfaces. Full source-level/security/compatibility review remains open. No upstream code executed or imported.

## Alpha.11 transport source checkpoint

See [Transport qualification](TRANSPORT-REVIEW.md) for the pinned 28-blob targeted LibADB review, integration blockers and runtime-input change-control decision. No dependency admitted.
