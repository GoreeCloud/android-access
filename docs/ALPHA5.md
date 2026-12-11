# Alpha.5 — typed fictional read results

Local nonprivileged policy lab. No real device or installed-app data, shell execution, ADB/root broker, network, exported service, actual Android permission grants or persistent authorization data.

A closed DemoResult contract separates allowed responses from denial reasons (invalid clock, background, locked, inactive, absent grant). The only allowed payloads are two fixed synthetic fixtures. Authorization, one-use consumption and result creation occur in one synchronized model operation; no external dispatch or configurable command executor exists. The old boolean request method delegates to the typed read.

The Apps page displays the last scoped result, explicit denial explanations, one-use consumption and a dismiss action. Model-owned result visibility is cleared on pause, stop, lockdown, clock failure, bulk revocation and matching scope revocation/expiry. A consumed one-use result can remain visible in the active foreground until dismissed or replaced; no capability survives consumption. All outputs are synthetic and never persisted. This is not an Android IPC/security boundary or public SDK.

Five new unit tests cover typed denials, synthetic payloads, lifecycle and grant invalidation, and dismiss behavior. The emulator-only smoke helper checks successful fictional output and a subsequent denied read. No production or Stable claim.
