# Features

The Alpha.10 development branch contains a nonprivileged simulated policy model and native UI; see ALPHA10.md. No real system-access functionality is implemented. Runtime qualification remains pending.

I will deliver the following capabilities, subject to Android permission boundaries and qualification.

| Feature | Intended behavior |
|---|---|
| Activation | User-approved wireless debugging (Android 11+), optional USB activation and separately gated support for an already-rooted device |
| Access Guard | Deny-by-default per-app, per-capability policy, signing identity and profile awareness |
| Access Verify | Biometric/device credential for sensitive consent |
| Access Sessions | Once, 5/15/30/60 minutes, until lock/service stop; foreground duration only if reliably enforced; remembered policies do not imply unbounded sessions |
| Access Live | Status, connection mode, uptime, active sessions and request outcomes |
| Access Timeline | Local searchable, redacted decisions and activity history; retention controls |
| Access Profiles | Reusable least-privilege settings and development/maintenance profiles |
| Access Doctor | Supported capability report, recovery guidance, device compatibility and sanitized export |
| Access Lockdown | Stop accepting requests, revoke sessions and safely stop service; report already completed operations accurately |
| Access Connect | Versioned Kotlin/Java SDK, samples and documented migration from Shizuku integrations |
| Native affordances | Quick Settings, notifications, widget, shortcuts, predictive back, Sharesheet and TalkBack |
| Supported capability categories | Device/package information, permitted package management, permission inspection, settings, diagnostics, process/storage information, service status; each independently qualified |
| Offline | Core controls work without an account or internet; optional non-sensitive integrations only |

All functionality is planned. No unrestricted shell API, remote privileged execution, exploit, covert access or policy bypass is in scope.
