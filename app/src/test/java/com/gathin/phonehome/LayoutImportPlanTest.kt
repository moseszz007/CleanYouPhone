package com.gathin.phonehome

import com.gathin.phonehome.access.LayoutImportPlan
import org.junit.Assert.assertEquals
import org.junit.Test

class LayoutImportPlanTest {

    private val gap = "gap:"

    @Test
    fun importedPagesComeFirstAndTrailingGapsAreTrimmed() {
        val imported = listOf("folder:p1", "app.a", "gap:x", "app.b", "gap:tail1", "gap:tail2")
        val order = LayoutImportPlan.allAppsOrder(
            importedTokens = imported,
            gapPrefix = gap,
            installedVisible = listOf("app.a", "app.b"),
            importedPackages = setOf("app.a", "app.b"),
            labelOf = { it }
        )
        assertEquals(listOf("folder:p1", "app.a", "gap:x", "app.b"), order)
    }

    @Test
    fun remainingAppsAreAppendedAlphabeticallyAndExcludedIfAlreadyImported() {
        val labels = mapOf(
            "p.zeta" to "Zeta",
            "p.alpha" to "Alpha",
            "p.beta" to "Beta",
            "p.folder" to "InsideFolder",
            "p.dock" to "DockApp"
        )
        val order = LayoutImportPlan.allAppsOrder(
            importedTokens = listOf("folder:f1", "p.a"),
            gapPrefix = gap,
            installedVisible = listOf("p.zeta", "p.alpha", "p.beta", "p.folder", "p.dock", "p.a", "p.alpha", " "),
            importedPackages = setOf("p.a", "p.folder", "p.dock"),
            labelOf = { labels[it].orEmpty() }
        )
        assertEquals(listOf("folder:f1", "p.a", "p.alpha", "p.beta", "p.zeta"), order)
    }

    @Test
    fun remainingAppsKeepTheirOrderWhenLabelsEqual() {
        val order = LayoutImportPlan.allAppsOrder(
            importedTokens = listOf("x1"),
            gapPrefix = gap,
            installedVisible = listOf("p2", "p1"),
            importedPackages = emptySet(),
            labelOf = { "Same" }
        )
        assertEquals(listOf("x1", "p2", "p1"), order)
    }
}
