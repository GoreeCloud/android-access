# Changelogs

Development previews only. Nothing here has been released. Dates are when the change was developed, in US Central time.

## Unreleased

- 2026-12-29: Correct large-text tip spacing around the cable, highlighted control and dismissal buttons; add layout-band regression tests.

- 2026-12-25: The emulator tests also run on Android 17, which hides from apps whether USB debugging is on.
- 2026-12-24: A test-only app stands in for the home screen, so the emulator test can show and use the widget.
- 2026-12-24: The emulator test uses the real helper as a person would, and keeps pictures of its screens for one day.
- 2026-12-24: The helper code moved to `helper-shared`, which the app and the test app both build.
- 2026-12-23: Added a separate, test-only [helper prototype](HELPER-PROTOTYPE.md) for the emulator. It is not part of the app.
- 2026-12-23: Added a [host transport check](HOST-TRANSPORT.md) for the emulator test. It is test code only; the app still has no ADB access.
- 2026-12-23: The emulator test reads a control's state from the button and its containers, not only from its label. It also checks that clearing history does nothing while the simulation runs.
- 2026-12-23: The emulator test checks an active session in the overview.
- 2026-12-23: The emulator test has 15 minutes to finish, up from 8, because it now covers more.
- 2026-12-23: Added the standard document set. Planned features and competitive objectives replace the earlier features and objectives pages.

## Development previews

| Version | Date | Change |
|---|---|---|
| [Alpha.30](ALPHA30.md) | 2026-12-26 | Three interactive tips, and a line in Settings that adds the widget |
| [Alpha.29](ALPHA29.md) | 2026-12-25 | "Allow until I leave" ends the moment you leave; emulator tests on Android 17 |
| [Alpha.28](ALPHA28.md) | 2026-12-25 | The one-row widget fits narrower home screens |
| [Alpha.27](ALPHA27.md) | 2026-12-25 | Connecting a computer works on Android 17, which no longer tells apps whether USB debugging is on |
| [Alpha.26](ALPHA26.md) | 2026-12-24 | Finished look for every page, a three-step setup guide, and a widget that shows who has access |
| [Alpha.25](ALPHA25.md) | 2026-12-24 | Connect a computer by USB to start a read-only helper, with consent, a time limit and Stop everything |
| [Alpha.24](ALPHA24.md) | 2026-12-23 | Screenshot choices in Settings; screenshots start blocked |
| [Alpha.23](ALPHA23.md) | 2026-12-23 | Fixes from the full review: labelled choices for screen readers, readable status bar icons, accurate history and notices |
| [Alpha.22](ALPHA22.md) | 2026-12-23 | Official icon, with adaptive and themed versions |
| [Alpha.21](ALPHA21.md) | 2026-12-11 | Read-only Access Sessions overview; shorter, unsaved client search |
| [Alpha.20](ALPHA20.md) | 2026-12-11 | History capacity indicator and confirmed clearing while stopped |
| [Alpha.19](ALPHA19.md) | 2026-12-11 | Timeline categories and search |
| [Alpha.18](ALPHA18.md) | 2026-12-11 | Choice of four shared accents |
| [Alpha.17](ALPHA17.md) | 2026-12-10 | Shared compact navigation |
| [Alpha.16](ALPHA16.md) | 2026-12-10 | Shared GoreeCloud UI theme |
| [Alpha.15](ALPHA15.md) | 2026-12-10 | Privacy: hides Recents previews where Android supports it and asks keyboards not to correct report text |
| [Alpha.14](ALPHA14.md) | 2026-12-10 | Remembers dark or light |
| [Alpha.13](ALPHA13.md) | 2026-12-10 | Fixed: the header showed the wrong version |
| [Alpha.12](ALPHA12.md) | 2026-12-10 | Asks before discarding an unfinished report |
| [Alpha.11](ALPHA11.md) | 2026-12-10 | Read-only activation readiness |
| [Alpha.10](ALPHA10.md) | 2026-12-10 | More reliable local service connection |
| [Alpha.9](ALPHA9.md) | 2026-12-10 | Private inspection service that other apps cannot start |
| [Alpha.8](ALPHA8.md) | 2026-12-10 | Support page and bug report editor |
| [Alpha.7](ALPHA7.md) | 2026-12-08 | First-run guide; fixed layout on small screens |
| [Alpha.6](ALPHA6.md) | 2026-12-08 | Diagnostics for this app and clearer results |
| [Alpha.5](ALPHA5.md) | 2026-12-08 | Fictional read results and denials |
| [Alpha.4](ALPHA4.md) | 2026-12-08 | Recovery step after a restart |
| [Alpha.3](ALPHA3.md) | 2026-12-08 | Works only in the foreground; adaptive layout |
| [Alpha.2](ALPHA2.md) | 2026-12-08 | Consent review and local privacy controls |
| [Alpha.1](ALPHA1.md) | 2026-12-08 | First local policy lab |
