# Activation transport qualification

## Review scope

December 10, 2026: examined pinned MuntashirAkon/libadb-android commit c849886ebc6d48e7b46d967e78a6bb65c90c3b74 (version 3.1.1). Retrieved 28 exact Git blobs, verified Git blob SHA-1 and recorded SHA-256 for each in a private review directory. Includes main library source, manifest, build metadata, README/COPYING, service documentation and public-key test. Targeted review of transport, pairing, TLS, stream and dependency boundaries; not a complete line-by-line audit or executable qualification. No upstream code copied into the app, dependency added, compiled or executed.

| Review area | Observation and disposition |
|---|---|
| License | COPYING permits GPL-3.0-or-later OR Apache-2.0; source headers also contain conjunctive BSD-3-Clause and MIT notices. README flags an LGPL dependency. Complete direct/transitive redistribution and attribution review before adoption. |
| Dependencies | libadb/build.gradle: annotation 1.9.1, Bouncy Castle bcprov-jdk15to18 1.81, spake2-android 2.2.1; build uses JitPack. Require exact source/build provenance and dependency/license/security qualification. |
| Scope | Library manifest adds INTERNET; generic destination and service-stream interfaces exceed the app's typed read-only boundary. No direct consumer exposure. |
| Peer authentication | SslUtils.java has a static TLS context and all-accepting X509 trust manager. PairingConnectionCtx.java uses PAKE with TLS-exporter binding. Pairing protocol design does not establish that a later connection is bound to the intended local device; review pairing-to-connect identity and key lifecycle independently. This observation is not a confirmed exploitable vulnerability. |
| Lifecycle | AdbConnection.java uses socket construction before bounded connection wait and open() has unbounded waits. Review cancellation, timeouts, resource ceilings, cleanup and stale connection identities. |
| Compatibility/privacy | PairingConnectionCtx reflects Conscrypt APIs and logs peer information; AdbMdns uses service discovery. Qualify API 30+ compatibility, minimize discovery/diagnostics and never expose pairing secrets. |
| Parsing | AdbProtocol validates header magic, supported command types and bounded payload length. This useful existing validation does not establish robustness; malformed-frame and resource tests remain required. |

## Decision

Unmodified library is not admitted. Evaluate a narrowly scoped, owner-authorized external Android SDK platform-tools bootstrap on a disposable emulator as the first isolated feasibility target, not an app feature or production enrollment. Wireless pairing is an Android 11+ user-authorized workflow; never infer authorization from a missing user restriction or silently enable debugging. Keep pairing/connection identity, cancellation, revocation and operation admission distinct. Before implementing any app transport, qualify a concrete dependency revision and provenance, establish peer authentication across pairing and reconnect, enforce user/profile policy and typed capabilities, bound operations and test negative cases. No arbitrary command strings, general elevated IPC, background reconnect, hidden API bypass, root installation or unattended device enrollment.

The first step of that evaluation is the [host transport check](HOST-TRANSPORT.md).

Official reference: https://developer.android.com/tools/adb

## Runtime input admission

The verified Alpha.11 hosted run 48692373579 and local build have identical 64 runtime input rows (identity, length and SHA-256). Baseline security/runtime-input-baseline.json is a change-control snapshot, not complete license/security approval, not Gradle dependency verification or a build-time dependency lock. Both CI jobs check exact equality after resolution and reject additions, removals and byte changes. A legitimate dependency change requires explicit reviewed baseline update with provenance and security evidence; never automatically regenerate to pass CI. No new app permissions or dependencies. The gate does not prevent malicious code in existing artifacts or replace independent upstream review.
