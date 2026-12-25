package com.goreecloud.androidaccess.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HelperSetupTest {
    @Test fun android17HidesWhetherDebuggingIsOn() {
        assertNull(HelperSetup.debugging(0, 37))
        assertNull(HelperSetup.debugging(0, 38))
        assertEquals(true, HelperSetup.debugging(1, 37))
    }

    @Test fun olderAndroidIsBelieved() {
        assertEquals(false, HelperSetup.debugging(0, 36))
        assertEquals(true, HelperSetup.debugging(1, 36))
        assertEquals(false, HelperSetup.debugging(0, 30))
    }

    @Test fun aCodeNeedsTheCableAndDebuggingThatIsNotKnownToBeOff() {
        assertTrue(HelperSetup(true, true).ready)
        assertTrue(HelperSetup(null, true).ready)
        assertFalse(HelperSetup(false, true).ready)
        assertFalse(HelperSetup(null, false).ready)
        assertFalse(HelperSetup(true, false).ready)
    }
}
