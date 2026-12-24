# Security

Android Access is an Android-only development candidate. The current source is a local policy lab with one real helper. The owner's computer starts it through ADB, it reads three fixed details after consent, and it changes nothing. Other apps cannot use it. See [how the app recognises it](docs/HELPER-PROTOTYPE.md). No supported Stable release exists.

Report suspected vulnerabilities via [GitHub private vulnerability reporting](https://github.com/GoreeCloud/android-access/security/advisories/new). Do not publish secrets, personal information, or exploit details in public issues. Include the affected version and minimal reproducible evidence through the private channel. The Android app's general bug-report editor is not a secure vulnerability intake; its user-directed share operation does not confirm delivery.

Stable or Anchor qualification requires exact-revision vulnerability assessment, dependency and provenance review, packaged artifact and runtime checks, remediation and independent verification. Wardveil integration remains unqualified.
