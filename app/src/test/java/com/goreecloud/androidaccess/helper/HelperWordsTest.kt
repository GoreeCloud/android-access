package com.goreecloud.androidaccess.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HelperWordsTest {
    @Test fun clockCountsWholeSecondsUp() {
        assertEquals("0:00", HelperWords.clock(0))
        assertEquals("0:01", HelperWords.clock(1))
        assertEquals("1:48", HelperWords.clock(108_000))
        assertEquals("10:00", HelperWords.clock(599_001))
        assertEquals("4:00:00", HelperWords.clock(14_400_000))
        assertEquals("0:00", HelperWords.clock(-5))
    }

    @Test fun lengthsReadNaturally() {
        assertEquals("1 second", HelperWords.length(20))
        assertEquals("48 seconds", HelperWords.length(48_900))
        assertEquals("1 minute", HelperWords.length(119_000))
        assertEquals("1 hour", HelperWords.length(3_600_000))
        assertEquals("3 hours 5 minutes", HelperWords.length(11_100_000))
    }

    @Test fun summaryIsTrueForEachEnding() {
        assertEquals("It ran for 48 seconds, read three things and changed nothing.",
            HelperWords.summary(HelperEnd("stopped", 48_000, 3)))
        assertEquals("The cable was unplugged. It ran for 2 seconds, read one thing and changed nothing.",
            HelperWords.summary(HelperEnd("unplugged", 2_000, 1)))
        for (reason in listOf("time-up", "lost", "no-answer", "bad-answer")) {
            val text = HelperWords.summary(HelperEnd(reason, 1_000, 0))
            assertTrue(text, text.endsWith("read nothing and changed nothing.") && !text.startsWith("It ran"))
        }
    }

    @Test fun refusalsNeverSuggestAccess() {
        for (reason in listOf("wrong-code", "code-expired", "consent-expired", "lost", "anything")) {
            assertTrue(HelperWords.refusal(HelperEnd(reason, 0, 0)).second.endsWith("Nothing was allowed."))
        }
    }

    @Test fun answersAreShownInWords() {
        assertEquals("17", HelperWords.value(HelperAnswer(HelperOperation.ANDROID_VERSION, "17")))
        assertEquals("Owner", HelperWords.value(HelperAnswer(HelperOperation.ACTIVE_USER, "0")))
        assertEquals("User 10", HelperWords.value(HelperAnswer(HelperOperation.ACTIVE_USER, "10")))
        assertEquals("Shell", HelperWords.value(HelperAnswer(HelperOperation.ACCESS_LEVEL, "2000")))
        assertEquals("0", HelperWords.value(HelperAnswer(HelperOperation.ACCESS_LEVEL, "0")))
    }

    @Test fun theAppOffersOnlyThreeReads() {
        assertEquals(listOf("ANDROID_VERSION", "ACTIVE_USER", "ACCESS_LEVEL"), HelperOperation.entries.map { it.name })
    }
}
