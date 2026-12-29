# Alpha.30 — interactive tips

| Document control | Value |
|---|---|
| Internal document revision | rev.2 |
| External document version | 0.1.0-alpha.30 |
| Last edited | 2026-12-29T14:31:00+00:00 |
| Status | Development preview; see the pull request for hosted results |

Three tips point at real controls, each shown once. The app's amber cable plugs into the control, and the rest of the screen fades.

| When | Points at |
|---|---|
| The first time on Home | Connect your computer |
| The first time a made-up app has access for a while | Unplug |
| The first time in Settings, unless the widget is already there | Home screen widget |

- Pressing the control does what it always does. **Got it** and the back button close one tip. **No more tips** ends all of them.
- **Show the tips again** in Settings starts over.
- No tip shows while a computer has access, or over a question about access.
- While a tip shows, a screen reader and a keyboard stay in it.

**Home screen widget** is new in Settings. It asks Android to add the widget, and Android asks you. Where the home screen does not allow that, the line says how to add it by hand.

Which tips were seen is stored on the device, with the other settings. No permission or dependency was added.

The hosted first-use checks exposed a layout state bug: the original target bounds were read only after composition. The target now observes those bounds during composition so positioning or scrolling can publish it without an unrelated UI update. The existing three tip and safety checks remain required; new hosted results are pending.

Not tested: a screen reader in use, a real keyboard, and a tablet.
