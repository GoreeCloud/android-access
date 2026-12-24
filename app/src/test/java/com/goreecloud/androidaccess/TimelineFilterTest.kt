package com.goreecloud.androidaccess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineFilterTest {
    private val events = listOf(
        Event(6, EventKind.SECURITY, "You locked practice"),
        Event(5, EventKind.DENIED, "Made-up checker was refused the app list"),
        Event(4, EventKind.ALLOWED, "Made-up shop read phone details"),
        Event(3, EventKind.GRANTED, "You gave Made-up shop 5 minutes"),
        Event(2, EventKind.CONSENT, "Made-up shop asked for phone details"),
        Event(1, EventKind.LIFECYCLE, "Practice started")
    )

    @Test fun allPreservesSnapshotOrder() {
        assertEquals(events, selectTimelineEvents(events, TimelineFilter.ALL, ""))
    }
    @Test fun eachFilterShowsOnlyItsOwn() {
        assertEquals(events.subList(2, 4), selectTimelineEvents(events, TimelineFilter.ALLOWED, ""))
        assertEquals(events.subList(1, 2), selectTimelineEvents(events, TimelineFilter.REFUSED, ""))
        assertEquals(listOf(events[0], events[4], events[5]), selectTimelineEvents(events, TimelineFilter.PRACTICE, ""))
    }
    @Test fun everyKindHasExactlyOneFilterBesidesAll() {
        for (kind in EventKind.entries)
            assertEquals(kind.name, 1, (TimelineFilter.entries - TimelineFilter.ALL).count { it.includes(Event(1, kind, "")) })
    }
    @Test fun trimmedCaseInsensitiveSearchMatchesMessageOrCategory() {
        assertEquals(listOf(events[2], events[4]), selectTimelineEvents(events, TimelineFilter.ALL, "  PHONE DETAILS "))
        assertEquals(listOf(events[0]), selectTimelineEvents(events, TimelineFilter.ALL, "security"))
    }
    @Test fun searchAndCategoryIntersect() {
        assertTrue(selectTimelineEvents(events, TimelineFilter.REFUSED, "shop").isEmpty())
        assertEquals(listOf(events[1]), selectTimelineEvents(events, TimelineFilter.REFUSED, "checker"))
    }
    @Test fun exactSequenceSearchAndEmptyResults() {
        assertEquals(listOf(events[3]), selectTimelineEvents(events, TimelineFilter.ALL, "#3"))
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
