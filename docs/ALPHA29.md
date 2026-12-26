# Alpha.29 — "until I leave" ends at once

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.29 |
| Last edited | 2026-12-25T21:25:00+00:00 |
| Status | Development preview; see the pull request for hosted results |

"Allow until I leave" let pictures of the app through until Android had stopped the app. A busy phone can take seconds to do that. Someone who left and came straight back still had pictures allowed.

- The choice now ends the moment you leave. Stopping the app ends it too, for example when the screen turns off.
- Opening Android's settings or a link from the app also counts as leaving.
- "Always allow" and "Block" are unchanged.

This was found by running the emulator tests on Android 17. They are now part of every check, on two images. One hides from apps whether USB debugging is on, as real phones do, but cannot take pictures. The other can. Android 16 stays too.
