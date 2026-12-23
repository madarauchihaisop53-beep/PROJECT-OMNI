package com.omni.privileged.shizuku

import org.junit.Assert.assertFalse
import org.junit.Test

class ShizukuBoundaryTest {

    @Test
    fun phase1_privilegedAccessIsNotAvailable() {
        // Guards against accidentally flipping this on without implementing
        // the guarded integration properly.
        assertFalse(ShizukuBoundary.PRIVILEGED_ACCESS_AVAILABLE)
    }
}
