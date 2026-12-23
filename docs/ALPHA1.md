# Alpha.1 — local policy lab

A nonprivileged, in-memory simulation for fictional clients and two fictional read capabilities. Native Kotlin/Compose foundation; Android only. Start/stop, explicit consent, timed and one-use grants, deny/revoke, latchable lockdown, bounded event history, diagnostic view and theme switch. Activity stop revokes demo grants. No real installed-app enumeration, IPC, ADB, root, Android permission grants, network or persistence. No device data is collected other than the API level displayed locally. Clock rollback/overflow fail closed. The simulator is not an authentication boundary. Demo events are not a production audit trail.

Qualification: JVM tests, debug APK build, lint and manifest contract; exact evidence recorded after execution. No Stable or production release claim.
