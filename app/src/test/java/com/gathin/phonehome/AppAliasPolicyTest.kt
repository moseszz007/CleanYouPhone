package com.gathin.phonehome

import com.gathin.phonehome.data.model.AppAliasPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class AppAliasPolicyTest {

    private data class Entry(val pkg: String, val activity: String, val label: String)

    private fun entries() = listOf(
        Entry("com.android.contacts", "com.android.contacts.PeopleActivityAlias", "Контакты"),
        Entry("com.android.contacts", "com.android.contacts.DialtactsActivityAlias", "Телефон"),
        Entry("com.example.notes", "com.example.notes.Main", "Заметки")
    )

    @Test
    fun preferredDialerAliasWins() {
        val chosen = AppAliasPolicy.pickOnePerPackage(
            items = entries(),
            packageName = { it.pkg },
            activityName = { it.activity },
            preferredActivity = mapOf(
                "com.android.contacts" to setOf("com.android.contacts.DialtactsActivityAlias")
            )
        )
        assertEquals(2, chosen.size)
        val contacts = chosen.first { it.pkg == "com.android.contacts" }
        assertEquals("com.android.contacts.DialtactsActivityAlias", contacts.activity)
        assertEquals("Телефон", contacts.label)
    }

    @Test
    fun withoutPreferredAliasFirstEntryIsKept() {
        val chosen = AppAliasPolicy.pickOnePerPackage(
            items = entries(),
            packageName = { it.pkg },
            activityName = { it.activity },
            preferredActivity = emptyMap()
        )
        assertEquals(2, chosen.size)
        assertEquals("com.android.contacts.PeopleActivityAlias", chosen.first { it.pkg == "com.android.contacts" }.activity)
    }

    @Test
    fun preferredAliasKeepsSingleEntryAndUnrelatedPackages() {
        val chosen = AppAliasPolicy.pickOnePerPackage(
            items = entries(),
            packageName = { it.pkg },
            activityName = { it.activity },
            preferredActivity = mapOf("com.example.notes" to setOf("com.example.notes.Main"))
        )
        assertEquals(2, chosen.size)
        assertEquals("com.example.notes", chosen.first { it.pkg == "com.example.notes" }.pkg)
    }
}
