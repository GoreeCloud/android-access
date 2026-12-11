# Alpha.4 — Access Recovery

This development candidate remains a nonprivileged local simulator. No actual ADB/root service, client authentication, privileged IPC, system permission grants, network or persistent grants.

- Every fresh application process starts locked with an explicit cold-start recovery reason. Confirm recovery while foregrounded before starting any new simulation. This is a conservative fresh-process gate, not persistence of a prior lockdown reason or session.
- Lock reason distinguishes fresh process, user lockdown, clock anomaly and review-counter exhaustion. A clock anomaly blocks recovery while invalid; exhaustion requires a new process.
- A bulk revoke operation clears all synthetic grants and pending reviews without restarting the active simulation. Diagnostics show local model counts and gate status.
- Added four JVM regression cases for fresh-process denial, restart isolation, bulk revocation and clock-reason handling. Extended emulator smoke to force-stop only the test app and verify fresh-process recovery on an authorized disposable emulator.
- No prior grants, review tokens or event history are persisted; the app remains offline. No physical-device or Stable claim.

See ALPHA3.md for the earlier foreground and adaptive layout foundation.
