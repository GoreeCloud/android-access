# Alpha.9 — internal inspection service

The application now binds an explicitly declared, nonexported same-process Android service for its own package metadata. Access Doctor and optional support diagnostics consume the same narrow interface. The service never reads another application's data, requests system privileges, exposes AIDL/custom Binder transactions, or runs as a foreground/started daemon. The synthetic consent lab remains separate.

The activity binds on resume and closes its inspection lease before unbinding on pause. A connection identity check discards delayed callbacks. Null binding, disconnection and binding death transition to unavailable. Each lease is an opaque in-memory object; replacement, close, unbind and destruction invalidate stale access. The gate checks same UID and PID via Binder/Process in the local service wrapper. This is defense-in-depth for a same-process API, not a security sandbox or external client authentication. A caller with arbitrary code execution in the process is outside the guarantee. Only one own-package read operation is exposed; no user-controlled targets, paths, commands or network transport.

Six JVM tests cover unavailable, nonlocal, current/replaced/closed/disconnected and destroyed leases. The decoded APK contract allows exactly one nonexported service with no extra attributes or filters; no additional permissions or externally callable components. Source manifest contract also checks the declaration. Emulator service binding, pause, restart, support and external negative testing are separate runtime gates; KVM access is currently unavailable. No privilege backend, public SDK, Shizuku compatibility or accepted release.

Reference: https://developer.android.com/develop/background-work/services/bound-services
