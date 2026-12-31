package com.gathin.phonehome

import com.gathin.phonehome.data.model.LaunchFrequency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LaunchFrequencyTest {

    @Test
    fun parseAndSerializeRoundTrip() {
        val counts = mapOf("com.a" to 3, "com.b" to 7)
        val raw = LaunchFrequency.serialize(counts)
        assertEquals(counts, LaunchFrequency.parse(raw))
    }

    @Test
    fun parseSkipsMalformedEntries() {
        val counts = LaunchFrequency.parse("com.a=2;broken;=5;com.b=x;com.c=0;com.d=4")
        assertEquals(mapOf("com.a" to 2, "com.d" to 4), counts)
        assertTrue(LaunchFrequency.parse(null).isEmpty())
        assertTrue(LaunchFrequency.parse("  ").isEmpty())
    }

    @Test
    fun recordIncrementsAndCaps() {
        var counts = LaunchFrequency.record(emptyMap(), "com.a")
        counts = LaunchFrequency.record(counts, "com.a")
        assertEquals(2, counts["com.a"])
        val maxed = LaunchFrequency.record(mapOf("com.a" to LaunchFrequency.MAX_COUNT), "com.a")
        assertEquals(LaunchFrequency.MAX_COUNT, maxed["com.a"])
    }

    @Test
    fun recordDropsLeastUsedBeyondLimit() {
        val base = (1..LaunchFrequency.MAX_TRACKED).associate { "pkg$it" to 100 - it }
        val next = LaunchFrequency.record(base, "com.new")
        assertEquals(LaunchFrequency.MAX_TRACKED, next.size)
        // pkg40 had the smallest count and is evicted; the new package stays.
        assertTrue("pkg40" !in next)
        assertEquals(1, next["com.new"])
    }

    @Test
    fun topFiltersSortsExcludesAndLimits() {
        val counts = mapOf("a" to 1, "b" to 5, "c" to 5, "d" to 9, "e" to 3)
        assertEquals(listOf("d", "b", "c", "e"), LaunchFrequency.top(counts))
        assertEquals(listOf("d", "c", "e"), LaunchFrequency.top(counts, exclude = setOf("b")))
        assertEquals(listOf("d", "b"), LaunchFrequency.top(counts, limit = 2))
        assertEquals(listOf("d", "b", "c", "e", "a"), LaunchFrequency.top(counts, minLaunches = 1))
        assertTrue(LaunchFrequency.top(counts, limit = 0).isEmpty())
    }
}
