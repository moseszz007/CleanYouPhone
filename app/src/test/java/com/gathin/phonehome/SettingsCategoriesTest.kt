package com.gathin.phonehome

import com.gathin.phonehome.ui.settings.SETTINGS_CATEGORIES
import com.gathin.phonehome.ui.settings.SETTINGS_SECTIONS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCategoriesTest {
    @Test
    fun everySettingsSectionBelongsToExactlyOneCategory() {
        val sectionKeys = SETTINGS_SECTIONS.map { it.key }
        val categorized = SETTINGS_CATEGORIES.flatMap { it.sectionKeys }
        assertEquals(categorized.size, categorized.distinct().size)
        assertEquals(sectionKeys.toSet(), categorized.toSet())
    }

    @Test
    fun categoryKeysAndTitlesAreUnique() {
        assertEquals(SETTINGS_CATEGORIES.map { it.key }.size, SETTINGS_CATEGORIES.map { it.key }.distinct().size)
        assertEquals(SETTINGS_CATEGORIES.map { it.titleRes }.size, SETTINGS_CATEGORIES.map { it.titleRes }.distinct().size)
        assertTrue(SETTINGS_CATEGORIES.all { it.sectionKeys.isNotEmpty() })
    }
}
