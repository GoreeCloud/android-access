# Dependency advisory review — partial runtime input BOM

The debug runtime input evidence generator records the resolved Gradle files and exact APK digest. The offline converter in tests/runtime_sbom.py maps those validated records to CycloneDX 1.5 Maven package URLs, SHA-256 hashes and component properties. It deliberately declares an incomplete composition: no fabricated dependency graph, embedded APK component completeness, build-time plugin coverage, native-library coverage, license clearance or signed attestation.

From the verified repository, build and generate runtime evidence first (docs/RUNTIME-EVIDENCE.md). Confirm the actual APK version with the installed Android SDK aapt. Use a new owner-private directory for evidence; the converter will not overwrite an existing file.

```sh
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s tests -p 'test_runtime_*.py'
python3 tests/runtime_sbom.py app/build/reports/runtime-evidence.json app/build/outputs/apk/debug/app-debug.apk --version 0.1.0-alpha.11 --output PRIVATE_STAGE/runtime-input.cdx.json
trivy sbom --cache-dir PRIVATE_STAGE/cache --download-db-only --timeout 120s
trivy sbom --cache-dir PRIVATE_STAGE/cache --skip-db-update --skip-java-db-update --offline-scan --scanners vuln --list-all-pkgs --ignorefile '' --format json --output PRIVATE_STAGE/advisory-scan.json --timeout 90s PRIVATE_STAGE/runtime-input.cdx.json
```

Verify database freshness, exact PURL multiset equality between input and reported packages, scanner errors/warnings, findings, and exact APK and report digests. Do not suppress unresolved findings. The scanner's third-party BOM warning limits confidence; compare a separately qualified packaged-component inventory and review advisories, applicability and licenses. No component downloads or network dependency identification are required for the offline scan itself.

## December 10, 2026 evidence

Application source 9bfbdb4; build-only correction 99291ca. Exact rebuilt local APK SHA256 7dd1b60b15b6a3e924056455509b77b088b5559b35179bb575c9f7c5a307b35a, 33136034 bytes; not the original canonical APK. Runtime input report SHA256 1ffb07c5f472db1c9076c69c27e3a3dc8d5e4d3de2338b49bec23fcbafa9bcbf. Partial BOM SHA256 787733c891de54217092d587df05077b2e96340efcb016bcf05dddb0b42efe5b. Trivy 0.77.0 database updated 2026-12-10T19:09:16Z, next update 2026-12-11T19:09:16Z. Scan report SHA256 7556ac97b35d8a6b22506217c1e06528e8bde4d203e4803da8f47e0f9e7dabc1. All 64 PURLs matched exactly; 0 matching advisories reported. Synthetic positive-control metadata for a known-vulnerable package triggered eight advisory IDs including CVE-2021-44228; no vulnerable artifact downloaded or executed. No proof of vulnerability absence. Complete packaged-component, build-time, source, license, Wardveil and runtime assessment remain gates. No app version or dependency changes.

References: https://trivy.dev/docs/latest/target/sbom/ and https://cyclonedx.org/specification/overview/
