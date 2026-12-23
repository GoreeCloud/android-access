package com.goreecloud.androidaccess

import org.junit.Assert.*
import org.junit.Test

class SupportDraftTest {
    private val draft = SupportDraft("Demo issue", "Open the lab", "Works", "Does not work")
    private val build = SelfDiagnostics.Available("0.1.0-alpha.8",8,36,37,30,1,true)
    @Test fun emptyDraftDoesNotRequireDiscardConfirmation() {
        assertFalse(SupportDraft().hasInput)
    }
    @Test fun incompleteDraftRequiresDiscardConfirmation() {
        assertTrue(SupportDraft(summary="partial").hasInput)
        assertTrue(SupportDraft(steps=" ").hasInput)
        assertTrue(SupportDraft(expected="expected only").hasInput)
        assertTrue(SupportDraft(actual="actual only").hasInput)
        assertTrue(SupportDraft(includeBuild=true).hasInput)
        assertFalse(SupportDraft(summary="partial").valid)
    }
    @Test fun missingRequiredFieldsCannotRender() {
        assertNull(SupportDraft().render(null))
        assertNull(draft.copy(steps=" ").render(null))
        assertNull(draft.copy(actual=" ").render(null))
    }
    @Test fun buildIsOptIn() {
        val result=draft.render(build)!!
        assertFalse(result.contains("Optional local build details"))
        assertFalse(result.contains("0.1.0-alpha.8"))
    }
    @Test fun reviewedBuildOnlyContainsApprovedFields() {
        val result=draft.copy(includeBuild=true).render(build)!!
        assertTrue(result.contains("Runtime API: 36"))
        assertTrue(result.contains("Declared permissions: 1"))
        assertTrue(result.contains("Debuggable: true"))
    }
    @Test fun unavailableBuildDoesNotFabricateDetails() {
        assertFalse(draft.copy(includeBuild=true).render(null)!!.contains("Optional local build details"))
    }
    @Test fun lengthLimitsEnforced() {
        assertNull(draft.copy(summary="a".repeat(121)).render(null))
        assertNull(draft.copy(steps="a".repeat(1601)).render(null))
        assertNull(draft.copy(expected="a".repeat(801)).render(null))
        assertNull(draft.copy(actual="a".repeat(1601)).render(null))
    }
}
