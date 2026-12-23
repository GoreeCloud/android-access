# Alpha.11 — read-only activation readiness

Access Doctor adds an explicitly requested, nonpersistent activation assessment. Public Android UserManager APIs check the current user's debugging restriction and managed-profile status; Android API level is read locally. Unknown policy or an unqualified managed profile fails closed. Even unrestricted observations remain blocked because no activation backend exists. No real debugging toggle, pairing status, root availability, user identifiers, other profiles or device management state is inferred. No setting is changed or network connection initiated.

Android's public Settings.Global documentation states that ADB_ENABLED and DEVELOPMENT_SETTINGS_ENABLED report zero to third-party apps; those settings must not be treated as trustworthy authorization or readiness evidence. Future USB/wireless pairing and existing-root adapters require separate architecture and security qualification. Never circumvent device or profile policy.

Six JVM tests cover supported API and all observation combinations. The expanded emulator test checks that real local readiness remains blocked. Prior Alpha.10 hosted application workflow 48689244913 passed; engineering workflow 48690195189 successfully generated, validated and transferred 64 resolved runtime artifact records, but runtime repetition failed at initial onboarding while system UI owned the visible hierarchy. No claim that the app regressed or that the failure is conclusively transient. The smoke helper allows a bounded initial wait and does not interact with unknown system overlays. No test assertion removed. Runtime requalification required.

References:
- https://developer.android.com/reference/android/os/UserManager
- https://developer.android.com/reference/android/provider/Settings.Global
- https://developer.android.com/tools/adb

No ADB/root backend, actual external client access, public SDK, physical-device qualification, Candidate or Stable release.
