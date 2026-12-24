package com.goreecloud.androidaccess

/** Read-only projections of the existing bounded fictional event snapshot. */
internal enum class TimelineFilter(val label: String, private val kinds: Set<EventKind>) {
    ALL("All", EventKind.entries.toSet()),
    ALLOWED("Allowed", setOf(EventKind.GRANTED, EventKind.ALLOWED)),
    REFUSED("Refused", setOf(EventKind.DENIED)),
    PRACTICE("Practice", setOf(EventKind.LIFECYCLE, EventKind.CONSENT, EventKind.SECURITY));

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
