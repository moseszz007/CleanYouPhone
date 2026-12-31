package com.gathin.phonehome

import com.gathin.phonehome.data.model.PinThrottle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinThrottleTest {

    @After
    fun reset() {
        PinThrottle.recordSuccess()
    }

    @Test
    fun locksAfterFiveFailuresWithGrowingPenalty() {
        val t0 = 1_000_000L
        repeat(4) { assertEquals(0L, PinThrottle.recordFailure(t0)) }
        assertEquals(0L, PinThrottle.remainingLockMs(t0))
        // 5th failure -> 30 s lockout
        assertEquals(30_000L, PinThrottle.recordFailure(t0))
        assertEquals(30_000L, PinThrottle.remainingLockMs(t0))
        assertEquals(10_000L, PinThrottle.remainingLockMs(t0 + 20_000L))
        // 6th failure adds another 30 s: 30 s * (6 - 5 + 1) = 60 s
        assertEquals(60_000L, PinThrottle.recordFailure(t0))
        assertTrue(PinThrottle.remainingLockMs(t0 + 1_000L) > 0L)
    }

    @Test
    fun successResetsFailuresAndLock() {
        val t0 = 2_000_000L
        repeat(5) { PinThrottle.recordFailure(t0) }
        assertTrue(PinThrottle.remainingLockMs(t0) > 0L)
        PinThrottle.recordSuccess()
        assertEquals(0L, PinThrottle.remainingLockMs(t0))
        assertEquals(0L, PinThrottle.recordFailure(t0)) // counter restarted
    }
}
