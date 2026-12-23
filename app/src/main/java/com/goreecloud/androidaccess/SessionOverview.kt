package com.goreecloud.androidaccess

/** Display-only projection of fictional grants; never an authorization decision. */
internal data class SessionRow(
    val client: DemoClient,
    val capability: Capability,
    val once: Boolean,
    val remainingSeconds: Long
)

internal fun visibleDemoSessions(snapshot: Snapshot): List<SessionRow> {
    if (!snapshot.foreground || snapshot.mode != LabMode.ACTIVE || snapshot.now < 0) return emptyList()
    return snapshot.grants.asSequence()
        .filter { it.expiresAt > snapshot.now }
        .sortedWith(compareBy<Grant> { it.expiresAt }.thenBy { it.client.ordinal }.thenBy { it.capability.ordinal })
        .map {
            val remainingMillis = it.expiresAt - snapshot.now
            val seconds = remainingMillis / 1000 + if (remainingMillis % 1000 == 0L) 0 else 1
            SessionRow(it.client, it.capability, it.once, seconds)
        }.toList()
}
