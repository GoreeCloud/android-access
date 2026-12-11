# Alpha.8 — local Support and bug-reporting foundation

Android-only development candidate, not a release or privileged broker.

Settings > Support includes troubleshooting, official repository documentation, a dedicated private vulnerability-reporting link and an in-memory report editor. Report fields are bounded, required fields are checked and the complete text is previewed before the user can open the Android share chooser. Own-app build metadata is optional and off by default. No automatic logs, credentials, identifiers, attachments, telemetry, network permission or external submission API. The app does not confirm delivery; the user chooses a trusted destination and completes the transfer there. Drafts are discarded when exiting or pausing Support. Existing policy-lab grants are revoked upon opening Support. GitHub private vulnerability reporting was independently enabled and read back; the app opens the fixed official URL without including any draft text.

Five new JVM cases cover validation, bounds, optional diagnostic selection and unavailable diagnostics. Emulator helper adds Support discovery and editor acceptance; complete preview/share, destination delivery, offline error, accessibility and privacy review remain separate gates. No assertion of mandatory universal support compliance until those gates pass.

Repository OS classification: Android-only application, declared minimum API 30, prior development-candidate runtime evidence on API 36 emulator. Linux is a build/QA host, not a supported application runtime. No physical-device or Stable qualification. All six MIPS and vulnerability assessment remain release gates.
