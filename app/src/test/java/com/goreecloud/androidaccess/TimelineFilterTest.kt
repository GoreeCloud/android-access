package com.goreecloud.androidaccess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineFilterTest {
    private val events = listOf(
        Event(5, EventKind.SECURITY, "Lockdown"),
        Event(4, EventKind.DENIED, "Denied demo request"),
        Event(3, EventKind.ALLOWED, "Allowed fictional read"),
        Event(2, EventKind.CONSENT, "Approved demo client"),
        Event(1, EventKind.LIFECYCLE, "Simulation started")
    )

    @Test fun allPreservesSnapshotOrder() {
        assertEquals(events, selectTimelineEvents(events, TimelineFilter.ALL, ""))
    }
    @Test fun combinedAttentionIncludesOnlyDenialsAndSecurity() {
        assertEquals(events.take(2), selectTimelineEvents(events, TimelineFilter.ATTENTION, ""))
    }
    @Test fun individualCategoriesMatchExactly() {
        val filters = listOf(TimelineFilter.SECURITY, TimelineFilter.DENIED, TimelineFilter.ALLOWED,
            TimelineFilter.CONSENT, TimelineFilter.LIFECYCLE)
        filters.zip(events).forEach { (filter, event) ->
            assertEquals(listOf(event), selectTimelineEvents(events, filter, ""))
        }
    }
    @Test fun trimmedCaseInsensitiveSearchMatchesMessageOrCategory() {
        assertEquals(listOf(events[2]), selectTimelineEvents(events, TimelineFilter.ALL, "  FICTIONAL "))
        assertEquals(listOf(events[0]), selectTimelineEvents(events, TimelineFilter.ALL, "security"))
    }
    @Test fun searchAndCategoryIntersect() {
        assertTrue(selectTimelineEvents(events, TimelineFilter.DENIED, "fictional").isEmpty())
        assertEquals(listOf(events[1]), selectTimelineEvents(events, TimelineFilter.DENIED, "demo"))
    }
    @Test fun exactSequenceSearchAndEmptyResults() {
        assertEquals(listOf(events[2]), selectTimelineEvents(events, TimelineFilter.ALL, "#3"))
        assertTrue(selectTimelineEvents(events, TimelineFilter.ALL, "#30").isEmpty())
        assertTrue(selectTimelineEvents(emptyList(), TimelineFilter.ALL, "").isEmpty())
        assertEquals(events, selectTimelineEvents(events, TimelineFilter.ALL, "   "))
    }
    @Test fun boundedQueryDoesNotChangeInputSnapshot() {
        val snapshot = events.toList()
        assertTrue(selectTimelineEvents(events, TimelineFilter.ALL, "x".repeat(1000)).isEmpty())
        assertEquals(snapshot, events)
    }
}
