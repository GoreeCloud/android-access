# Roadmap

- **AA-PLAN-M01 — Foundation and threat model:** Initialize licensed protected repo, Kotlin/Compose design foundation, simulated broker only; review upstream source, licenses and threat model before any elevated implementation. Status: in progress. The simulated lab, protected repository and checks exist; the threat model and upstream review are open.
- **AA-PLAN-M02 — Core service and compatibility:** Specify local typed IPC, consent-driven service lifecycle, diagnostics and supported ADB activation; qualify against Android versions and OEM behavior. Status: started. A private inspection service, a read-only readiness check and a read-only helper started by USB exist. Other apps cannot use the helper.
- **AA-PLAN-M03 — Authorization and security:** Enforce verified caller identity, per-capability grants, expiration, revocation, audit redaction, lockdown and denial tests. Status: planned.
- **AA-PLAN-M04 — Premium Android experience:** Implement Home, Apps, Activity, Tools and Settings with adaptive layouts, accessibility, complete states and visual audit. Status: started. All five destinations exist for the simulation; visual and accessibility acceptance are open.
- **AA-PLAN-M05 — Developer SDK:** Publish versioned Kotlin/Java contracts, safe sample clients, errors, migration documentation and compatibility tests. Status: planned.
- **AA-PLAN-M06 — Ecosystem integration:** Qualify App Store, APK Installer, Uninstaller, Launcher and Toolkit integrations with explicit consent. Status: planned.
- **AA-PLAN-M07 — Advanced functionality:** Permission profiles, widgets, monitoring, diagnostics and separately gated existing-root research. Status: planned.
- **AA-PLAN-M08 — Stable qualification:** Physical devices, threat assessment, negative tests, performance, signed APK, reproducible evidence and Stable gate. Status: planned.

Each milestone closes only with recorded acceptance evidence. There are no target dates.
