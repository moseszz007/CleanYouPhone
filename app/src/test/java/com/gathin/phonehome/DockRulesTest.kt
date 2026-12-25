package com.gathin.phonehome

import com.gathin.phonehome.data.model.DockRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockRulesTest {

    @Test
    fun fillsDockUpToFiveApps() {
        var dock = emptyList<String>()
        for (i in 1..5) {
            val result = DockRules.insert(dock, "pkg$i")
            assertTrue(result.changed)
            assertTrue(result.displaced.isEmpty())
            dock = result.dock
        }
        assertEquals(listOf("pkg1", "pkg2", "pkg3", "pkg4", "pkg5"), dock)
        assertEquals(5, dock.size)
    }

    @Test
    fun appendOnFullDockIsIgnored() {
        val full = listOf("a", "b", "c", "d", "e")
        val result = DockRules.insert(full, "f")
        assertFalse(result.changed)
        assertEquals(full, result.dock)
        assertTrue(result.displaced.isEmpty())
    }

    @Test
    fun dragInsertIntoFullDockDisplacesLast() {
        val full = listOf("a", "b", "c", "d", "e")
        val result = DockRules.insert(full, "x", index = 2)
        assertTrue(result.changed)
        assertEquals(listOf("a", "b", "x", "c", "d"), result.dock)
        assertEquals(listOf("e"), result.displaced)
    }

    @Test
    fun draggingExistingDockAppToSlotReordersWithoutDuplicates() {
        val dock = listOf("a", "b", "c")
        val result = DockRules.insert(dock, "c", index = 0)
        assertTrue(result.changed)
        assertEquals(listOf("c", "a", "b"), result.dock)
        assertTrue(result.displaced.isEmpty())
    }

    @Test
    fun movingExistingAppWithinFullDockKeepsAllApps() {
        val full = listOf("a", "b", "c", "d", "e")
        val first = DockRules.insert(full, "c", index = 0)
        assertTrue(first.changed)
        assertEquals(listOf("c", "a", "b", "d", "e"), first.dock)
        assertTrue(first.displaced.isEmpty())
        val last = DockRules.insert(full, "a", index = 4)
        assertTrue(last.changed)
        assertEquals(listOf("b", "c", "d", "e", "a"), last.dock)
        assertTrue(last.displaced.isEmpty())
    }

    @Test
    fun duplicateAppendIsNoOp() {
        val dock = listOf("a", "b")
        val result = DockRules.insert(dock, "b")
        assertFalse(result.changed)
        assertEquals(dock, result.dock)
    }

    @Test
    fun blankEntriesAreIgnored() {
        val result = DockRules.insert(listOf("", "a", ""), "b")
        assertEquals(listOf("a", "b"), result.dock)
    }
}
