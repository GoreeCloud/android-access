# Alpha.6 — result visibility, self-inspection and packaged APK boundary

The previous Alpha.5 UI smoke reached a correct fictional device payload but could not see the one-use consumption line below the viewport. Alpha.6 replaces the inline panel with a scrollable result dialog showing the scoped client, capability, typed outcome and dismissal control. The model's existing lifecycle clearing and one-use semantics are unchanged.

Access Doctor now uses public PackageManager APIs to inspect **only Android Access's own installed package**: version/code, minimum/target/runtime Android API levels, declared permission count and debuggable flag. Display is explicit, local, in memory and dismissed or cleared on pause. No device identifiers, other app enumeration, file access, network or privileged system operations. The fictional read broker is still entirely synthetic; self-inspection is not an external capability or SDK.

The AndroidX profile-installer permission-protected exported receiver is unnecessary for this development lab and is removed during manifest merging. Automatic AndroidX startup initialization remains. CI additionally decodes the actual debug APK manifest and rejects unknown permissions, services, receivers, aliases, providers or launcher changes. The permitted generated receiver guard permission is signature-scoped and the AndroidX startup provider is not exported. No permission is added.

Runtime qualification remains separate from source and APK contracts. No physical-device acceptance, privileged backend, production signing or Stable claim.

Lint initially reported MissingClass on the merge-only removal marker. A narrowly scoped tools:ignore on that tombstone alone permits lint to inspect the remaining app; the independently decoded APK contract rejects any receiver. No project-wide lint suppression.
