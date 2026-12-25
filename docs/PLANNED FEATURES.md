# Planned features

Nothing on this page is implemented. Each item needs its own security review and tests on real Android versions before it ships. What works today is in [implemented features](IMPLEMENTED%20FEATURES.md).

| Priority | Feature | Intended behavior | Must be true first |
|---|---|---|---|
| 1 | Activation without a computer | User-approved wireless debugging on Android 11 and later. Starting by USB is in [Alpha.25](ALPHA25.md) | The app recognises its helper through Android, not through the ADB connection; see the [helper prototype](HELPER-PROTOTYPE.md) |
| 1 | Access Guard | Deny by default, per app and per capability, checking signing identity and Android profile | Real caller identity is verified and denial tests pass |
| 1 | Access Verify | Fingerprint, face or screen lock for sensitive approvals | Access Guard |
| 2 | Real Access Sessions | One operation, 5, 15, 30 or 60 minutes, or until lock or service stop. A remembered choice never means unlimited access | Expiry is enforced outside the app's own screen |
| 2 | Access Lockdown | Refuse new requests, revoke sessions and stop the service safely | Activation |
| 2 | Real Access Timeline | Redacted local history of decisions, with retention controls and export | Redaction rules and a storage review |
| 3 | Access Connect | Versioned Kotlin and Java SDK with samples | A stable, reviewed interface |
| 3 | Access Profiles | Reusable least-privilege settings | Access Guard |
| 3 | Android surfaces | Quick Settings and shortcuts. The notification is in [Alpha.25](ALPHA25.md) and the widget in [Alpha.26](ALPHA26.md) | Activation |
| 3 | AI connection | A GoreeCloud AI server or an OpenRouter key in Settings, once this app has a use for AI | The shared GoreeCloud UI section, and a decision on internet access |
| 4 | Existing-root support | Optional, only on devices that are already rooted | Separate research and approval |

Capabilities are qualified one at a time: device and package information, permitted package management, permission inspection, settings, diagnostics, and process and storage information.

## Out of scope

Rooting a device, exploits, hidden access, bypassing device policy, remote privileged control and an unrestricted shell.
