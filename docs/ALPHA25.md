# Alpha.25 — connect your computer

| Document control | Value |
|---|---|
| Internal document revision | rev.1 |
| External document version | 0.1.0-alpha.25 |
| Last edited | 2026-12-24T12:40:00+00:00 |
| Status | Development preview; see the pull request for hosted results |

The app can now start a real helper from a computer, over USB. It can read three things and change nothing. Clients, grants and history elsewhere in the app are still a demo.

## How it works

1. On Home, choose **Connect your computer**. The app shows whether USB debugging is on and the cable is in.
2. The app shows a code. On the computer, run `ucli android-access start` and type it.
3. The app asks **Let your computer read three things?** Choose 10 minutes, 1 hour or 4 hours, then **Allow** or **Don't allow**.
4. While the helper runs, a notification and every page have **Stop everything**.

| It reads | How |
|---|---|
| Android version | `getprop` |
| Which user is active | `am get-current-user` |
| The helper's access level | `id -u` |

The answers stay in memory and disappear when the helper ends. The computer's command never receives them.

## When it ends

The helper stops when you say so, the time is up, the cable is unplugged, the computer's command ends, the app closes, or the helper is lost. The app says which, how long it ran, and that nothing was changed. A wrong or used code ends the code.

## What changed

- One new permission, for notifications. Android asks after the first Allow. The helper works without it.
- One new entry point, a content provider that only programs with Android's `DUMP` permission can call. The app then checks the user ID and the code. See the [helper prototype](HELPER-PROTOTYPE.md).
- No dependency, internet permission or stored data was added.

## Limits

- It needs a computer with ADB and the matching UCLI command. Starting without a computer is not available.
- Other apps cannot use it. There is no permission per app yet.
- Only the Android 16 emulator is tested. It has not run on a phone.
- The answers are read once.
