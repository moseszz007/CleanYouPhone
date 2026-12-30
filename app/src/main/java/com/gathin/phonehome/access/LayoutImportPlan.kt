package com.gathin.phonehome.access

import java.text.Collator

/**
 * Pure logic for applying an imported stock layout in "all apps on screens" mode:
 * the copied stock pages come first (trailing empty cells removed), then all remaining
 * installed apps follow as extra pages in alphabetical order.
 */
object LayoutImportPlan {

    fun allAppsOrder(
        importedTokens: List<String>,
        gapPrefix: String,
        installedVisible: List<String>,
        importedPackages: Set<String>,
        labelOf: (String) -> String
    ): List<String> {
        val trimmed = importedTokens.dropLastWhile { it.startsWith(gapPrefix) }
        val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
        val remaining = installedVisible
            .asSequence()
            .filter { it.isNotBlank() && it !in importedPackages }
            .distinct()
            .sortedWith { a, b -> collator.compare(labelOf(a), labelOf(b)) }
            .toList()
        return trimmed + remaining
    }
}
