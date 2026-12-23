# Alpha.20 — bounded fictional timeline history controls

| Document control | Value |
|---|---|
| Internal document revision | rev.2 |
| External document version | 0.1.0-alpha.20 |
| Last edited | 2026-12-23T09:22:00+00:00 |
| Status | Isolated local development; hosted acceptance outstanding |

Expose the existing fixed 50-event capacity and a confirmation-protected clear operation only for a foreground, stopped, recovered fictional lab with no grants or pending review. The operation is guarded again inside the synchronized model and cannot clear active, locked, background or clock-invalid history. A lifecycle marker records the number of removed events and sequence numbering continues monotonically. Authorization, recovery, grant state, result state, retention limit, shared UI, and no-persistence boundaries remain unchanged. Four JVM tests exercise the clear operation and its refusal paths. The existing synthetic smoke is extended at a separate stopped checkpoint. No real security audit deletion, storage cleanup, device monitoring, network or new privileges. No production deployment.

## Strengthened acceptance contract

The stopped-history scenario creates exactly three events through recovery, start and stop. It checks that clearing is disabled while active, cancellation retains the three-event capacity, and confirmation leaves one lifecycle marker identifying three removed events. Earlier searchable-timeline controls allow scrolling after the additional capacity UI. This is test/documentation-only qualification; application source and local APK unchanged. Runtime acceptance pending.

## Hosted failure and targeted correction

Workflow 48764687466 primary job passed; runtime job 149915474452 failed on the exact assertion for the filtered result count. The captured target-app hierarchy contained Filter: Allowed, the capacity controls and the search field, but not the result count. The acceptance script previously did not scroll for that assertion after the additional controls moved it lower. Enable existing bounded scroll handling for this assertion only, retaining the expected result count and all original behavioral checks. This is a test-only correction based on the observed hierarchy, not a confirmed application defect or runtime pass. A new hosted run is required.

## Second hosted failure and correction

Workflow 48766337450 passed the filtered result count and then failed with "Active history clear must be disabled". The test read the state of the button's text label. Compose exposes the label and the button as separate accessibility nodes, and the label can report enabled while the button is disabled.

The test now requires the label and every node containing it to be enabled before it treats a control as enabled. It also taps the control while the simulation runs and checks that no dialog opens, and checks that the control is enabled again once the simulation stops. Six Python tests cover the helper, including a disabled button around an enabled label. The run logs the state of each node, so the hosted result shows whether this explanation is right. The application is unchanged.
