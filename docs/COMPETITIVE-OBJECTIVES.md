# Competitive objectives

These are goals. No comparison testing has been done, so nothing here claims that Android Access matches or beats another product.

| Reference | Why it matters | Goal |
|---|---|---|
| [Shizuku](https://github.com/RikkaApps/Shizuku) | Main reference for user-approved activation and client apps | Match its supported activation and client lifecycle, then add permission per capability, expiring grants and a readable history |
| [App Manager](https://github.com/MuntashirAkon/AppManager) | Reference for package management and diagnostics | Match clarity of diagnostics without broad access |

## How success will be measured

- No approval grants more than the capability shown on screen.
- Every grant expires or can be revoked, and tests prove that revoked access stops.
- Unsupported devices get a clear explanation, not a failed action.
- Comparisons name the exact version and device tested.

## Verified gaps

- No real activation, client SDK or compatibility layer exists. Apps built for Shizuku do not work with Android Access.
- ADB shell access is not root, and Android Access will not describe it that way.
