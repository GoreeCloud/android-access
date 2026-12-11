package com.goreecloud.androidaccess

import org.junit.Assert.*
import org.junit.Test

/** Keep the generated prerelease metadata coherent; UI reads this same generated value. */
class BuildVersionTest {
    @Test fun prereleaseVersionMatchesCode() {
        val match = Regex("""0\.1\.0-alpha\.([1-9][0-9]*)""").matchEntire(BuildConfig.VERSION_NAME)
        assertNotNull(match)
        assertEquals(BuildConfig.VERSION_CODE, match!!.groupValues[1].toInt())
        assertEquals("com.goreecloud.androidaccess", BuildConfig.APPLICATION_ID)
    }
}
