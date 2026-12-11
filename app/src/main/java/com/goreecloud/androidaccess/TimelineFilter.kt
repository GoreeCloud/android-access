package com.goreecloud.androidaccess

/** Read-only projections of the existing bounded fictional event snapshot. */
internal enum class TimelineFilter(val label: String, private val kinds: Set<EventKind>) {
    ALL("All events", EventKind.entries.toSet()),
    ATTENTION("Denials and security", setOf(EventKind.DENIED, EventKind.SECURITY)),
    LIFECYCLE("Lifecycle", setOf(EventKind.LIFECYCLE)),
    CONSENT("Consent", setOf(EventKind.CONSENT)),
    ALLOWED("Allowed", setOf(EventKind.ALLOWED)),
    DENIED("Denied", setOf(EventKind.DENIED)),
    SECURITY("Security", setOf(EventKind.SECURITY));

    fun includes(event: Event): Boolean = event.kind in kinds
}

internal const val TIMELINE_QUERY_LIMIT = 120

internal fun selectTimelineEvents(events: List<Event>, filter: TimelineFilter, query: String): List<Event> {
    val term = query.take(TIMELINE_QUERY_LIMIT).trim()
    return events.filter { event ->
        filter.includes(event) && (
            term.isEmpty() ||
            event.message.contains(term, ignoreCase = true) ||
            event.kind.name.contains(term, ignoreCase = true) ||
            "#${event.sequence}" == term
        )
    }
}
