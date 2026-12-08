# Alpha.2 — consent lifecycle and local privacy

This development candidate remains a nonprivileged, in-memory teaching model. It has no real client identity boundary, ADB/root access, privileged IPC, actual Android permission grants, network endpoints, or persistent grant state.

- A single model-owned review is bound to one fictional client and capability, has a unique increasing ID, and expires after 60 seconds.
- Approval consumes the review; stale or replayed review IDs fail closed. Cancellation, denial, scoped revocation, stop, lockdown and clock anomalies invalidate affected reviews.
- UI consent is driven by model snapshots rather than a detached UI-only pending request. An expired review disappears and demo grants show an expiration countdown.
- Fictional client search, denial/lockdown activity filtering, and saved navigation/appearance UI state are implemented; security state remains in memory.
- Android backup and Android 12+ data extraction rules exclude application data from cloud backup and device transfers. Platform behavior still requires runtime qualification.
- Min SDK 30, target SDK 37, compile SDK 37.1; activity-compose 1.13.0; AGP 9.4.0 and Gradle 9.7.1. Test the build and Android-version behavior before qualification.

Tests extend Alpha.1 with review expiration, replay, restart isolation, cancellation/denial, lockdown and concurrent-review/scope-revocation coverage. No device runtime or production-security acceptance is claimed.
