# Alpha.28 — the widget fits narrower rows

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.28 |
| Last edited | 2026-12-25T16:20:00+00:00 |
| Status | Development preview; see the pull request for hosted results |

On a phone, the one-row widget was 266 dp wide. That was too narrow for the time, the word "left" and the Stop button, so "left" was squeezed into a column of letters.

- Below 290 dp, the widget leaves out the word "left".
- Below 250 dp, it also leaves out the small phone.
- The time and the Stop button always stay.

The hosted test now shows the widget in both narrower sizes. Nothing else changed.
