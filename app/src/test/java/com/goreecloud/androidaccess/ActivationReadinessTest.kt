package com.goreecloud.androidaccess

import org.junit.Assert.*
import org.junit.Test

class ActivationReadinessTest {
    private val no = Observation.NO
    private val yes = Observation.YES
    private val unknown = Observation.UNKNOWN
    @Test fun unsupportedVersionBlocks() {
        assertEquals(ActivationBlock.UNSUPPORTED_ANDROID, ActivationReadiness.assess(29,no,no).block)
    }
    @Test fun explicitRestrictionTakesPrecedence() {
        assertEquals(ActivationBlock.POLICY_RESTRICTED, ActivationReadiness.assess(36,yes,unknown).block)
    }
    @Test fun managedProfileBlocks() {
        assertEquals(ActivationBlock.MANAGED_PROFILE, ActivationReadiness.assess(36,no,yes).block)
    }
    @Test fun unknownPolicyFailsClosed() {
        assertEquals(ActivationBlock.POLICY_UNKNOWN, ActivationReadiness.assess(36,unknown,no).block)
        assertEquals(ActivationBlock.POLICY_UNKNOWN, ActivationReadiness.assess(36,no,unknown).block)
    }
    @Test fun unrestrictedIsNotAuthorized() {
        assertEquals(ActivationBlock.BACKEND_NOT_IMPLEMENTED, ActivationReadiness.assess(36,no,no).block)
    }
    @Test fun allObservationCombinationsRemainBlocked() {
        for (api in listOf(29,30,36,37)) for (r in Observation.entries) for (m in Observation.entries) {
            assertNotNull(ActivationReadiness.assess(api,r,m).block)
        }
    }
}
