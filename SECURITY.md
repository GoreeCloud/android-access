# Security

Android Access is an Android-only development candidate. The current source is a local policy lab with one real helper. The owner's computer starts it through ADB, it reads three fixed details after consent, and it changes nothing. Other apps cannot use it. See [how the app recognises it](docs/HELPER-PROTOTYPE.md). No supported Stable release exists.

Report security problems to GoreeCloud Support, as described under [Report a problem](#report-a-problem). The Android app's general bug-report editor is not a secure vulnerability intake; its user-directed share operation does not confirm delivery.

Stable or Anchor qualification requires exact-revision vulnerability assessment, dependency and provenance review, packaged artifact and runtime checks, remediation and independent verification. Wardveil integration remains unqualified.

## Report a problem

Security problems in Android Access go to **GoreeCloud Support**, like those of every GoreeCloud product. Please don't open a public issue.

1. Open the [private form](https://github.com/GoreeCloud/support/security/advisories/new). Only GoreeCloud can read what you write there. You need a GitHub account.
2. Write "Android Access", and the version or the commit.
3. Say what happens and how to make it happen again. Leave out passwords, keys and personal data, yours and those of other people.

Support has no server of its own yet. Until it has, this form on GitHub takes its place.
