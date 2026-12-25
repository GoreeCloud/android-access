# Alpha.26 — finished screens and a widget

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.26 |
| Last edited | 2026-12-25T00:30:00+00:00 |
| Status | Development preview; see the pull request for hosted results |

Every page now has the look of the [computer helper](ALPHA25.md): the icon's colors, one amber cable, and no boxes around things. A solid cable is real access. A dotted cable is practice.

| Page | What changed |
|---|---|
| Setup guide | Three steps with one cable running through them |
| Home | Shows only real access |
| Apps | Practice with two made-up apps. Each thing they may read is a socket, and access is a plug with its time left |
| Activity | Plain sentences, search, and four filters |
| Tools | One check of this app, and why a computer is still needed |
| Settings | Dark, color, screenshots, AI, and help. The AI part says that the app uses none yet |
| Support | The same report, with shorter questions |

## The widget

**Who has access** shows whether anything can reach into the phone. When a computer waits for an answer, it says so. While the helper runs, it shows the time left and a Stop button. It never shows what was read, because other people can see a home screen.

It fits four wide by two high, two by two, and one row. It follows the app's own dark or light setting.

## What works differently

- **One button starts practice.** Unlocking and starting were two steps. A new process still begins locked, and nothing starts by itself.
- **The list of active sessions is gone.** Apps shows the same grants with their time left.
- **The search for made-up apps is gone.** There are two.
- **A computer that asks is shown at once,** whichever page was open.
- "Hide in recent apps" still appears only with Always allow, because it changes nothing before that.

## Under the hood

- The shared GoreeCloud UI theme and bottom bar are updated. Large text no longer breaks the bar's words. See the [provenance](GC-UI-SOURCE-PROVENANCE.json).
- One new component: the widget's receiver, which only Android can reach. No permission or dependency was added.
- An inexact alarm refreshes the widget when the helper's time is up, in case Android has closed the app.

## Limits

- If Android closes the app while the helper runs, the helper ends within 15 seconds, but the widget can keep counting until the time is up or someone taps it.
- Only the Android 16 emulator is tested. It has not run on a phone.
- A screen reader and other home screens are not tested.
