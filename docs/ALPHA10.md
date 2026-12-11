# Alpha.10 — lifecycle reliability and support acceptance

Alpha.9 hosted workflow 48687744603 passed both Android jobs, including actual API 36 emulator smoke with the exact verified hosted APK. The local canonical APK and hosted APK are different debug-signed builds; source scope is shared, byte equivalence is not claimed.

Alpha.10 adds a five-second bounded main-thread connection timeout, cancellation on connect/disconnect, cleanup on failed bind and activity destruction, and a foreground epoch which invalidates Support and diagnostic display state even if pause/resume frames coalesce. Support resets the scroll position at editor/preview transitions. No new permissions, external service, arbitrary operations, privileged access or persisted report data.

Expanded emulator acceptance checks real own-package inspection after process restart, ordinary shell rejection at the nonexported component boundary, synthetic report preview, and loss of report contents after backgrounding. The test never sends a report or opens a sharing destination. Its bounded hosted test time is increased to 420 seconds. No guarantee of external IPC authentication or persistent production service.

Local JVM, build/lint, decoded APK and hosted runtime qualification are independent. No physical-device, accessibility, vulnerability, MIPS, Candidate or Stable claim. Previous Alpha.9 runtime evidence remains valid only for its exact hosted artifact.
