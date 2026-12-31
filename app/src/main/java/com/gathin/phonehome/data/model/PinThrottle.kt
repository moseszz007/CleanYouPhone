package com.gathin.phonehome.data.model

/** Brute-force throttle shared by every PIN prompt of the process (main-thread-safe, clock injectable). */
object PinThrottle {
    const val MAX_ATTEMPTS = 5
    private var failures = 0
    private var lockedUntil = 0L

    @Synchronized
    fun remainingLockMs(now: Long): Long = (lockedUntil - now).coerceAtLeast(0L)

    /** Records a failed attempt; returns the lockout duration in ms (0 = no lockout yet). */
    @Synchronized
    fun recordFailure(now: Long): Long {
        failures += 1
        if (failures >= MAX_ATTEMPTS) {
            val penalty = 30_000L * (failures - MAX_ATTEMPTS + 1) // 30 s, 60 s, 90 s...
            lockedUntil = now + penalty
            return penalty
        }
        return 0L
    }

    @Synchronized
    fun recordSuccess() {
        failures = 0
        lockedUntil = 0L
    }
}
