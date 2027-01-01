package com.gathin.phonehome

import com.gathin.phonehome.data.model.SeniorContact
import com.gathin.phonehome.data.model.SeniorModeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SeniorContactsTest {

    @Test
    fun normalizeContactNumberStripsFormatting() {
        assertEquals("+79001234567", SeniorModeConfig.normalizeContactNumber(" +7 (900) 123-45-67 "))
        assertEquals("112", SeniorModeConfig.normalizeContactNumber("112"))
        assertEquals("", SeniorModeConfig.normalizeContactNumber("  "))
    }

    @Test
    fun withContactAddsAndUpdatesByName() {
        val config = SeniorModeConfig()
        val first = config.withContact("Мама", "+7 900 123-45-67")
        assertTrue(first.hasContacts)
        assertEquals(listOf(SeniorContact("Мама", "+79001234567")), first.contacts)

        val renamed = first.withContact("Мамочка", "+79001234567")
        assertEquals(listOf(SeniorContact("Мамочка", "+79001234567")), renamed.contacts)

        val unnamed = first.withContact(null, "112")
        assertEquals(2, unnamed.contacts.size)
        assertEquals("Мама", unnamed.contacts[0].label)
        assertEquals("112", unnamed.contacts[1].label)
        assertFalse(unnamed.contacts[1].label.contains("—"))
    }

    @Test
    fun withContactIgnoresBlankNumber() {
        val config = SeniorModeConfig(contacts = listOf(SeniorContact("Мама", "112")))
        assertSame(config, config.withContact("Папа", "  "))
    }

    @Test
    fun withContactKeepsExistingNameWhenRenamingToBlank() {
        val config = SeniorModeConfig().withContact("Мама", "112")
        assertEquals("Мама", config.withContact(null, "112").contacts.single().name)
    }

    @Test
    fun contactsAreLimitedToMax() {
        var config = SeniorModeConfig()
        for (i in 1..SeniorModeConfig.MAX_CONTACTS) {
            config = config.withContact("Контакт " + i, "9000000" + i)
        }
        assertEquals(SeniorModeConfig.MAX_CONTACTS, config.contacts.size)
        val overflow = config.withContact("Лишний", "99999999999")
        assertEquals(SeniorModeConfig.MAX_CONTACTS, overflow.contacts.size)
        assertFalse(overflow.contacts.any { it.name == "Лишний" })
        // An existing number can still be updated when the list is full.
        val updated = config.withContact("Контакт 1+", "90000001")
        assertEquals("Контакт 1+", updated.contacts.first().name)
    }

    @Test
    fun withoutContactRemovesByNormalizedNumber() {
        val config = SeniorModeConfig()
            .withContact("Мама", "+7 900 123-45-67")
            .withContact("Папа", "112")
        val withoutMama = config.withoutContact("+79001234567")
        assertEquals(listOf(SeniorContact("Папа", "112")), withoutMama.contacts)
        assertSame(withoutMama, withoutMama.withoutContact("000"))
        assertFalse(withoutMama.withoutContact("112").hasContacts)
        assertNull(withoutMama.withoutContact("112").contacts.firstOrNull())
    }

    @Test
    fun settingsPinRequiredFollowsHash() {
        assertFalse(SeniorModeConfig().settingsPinRequired)
        assertTrue(SeniorModeConfig(settingsPinHash = "abc").settingsPinRequired)
    }

    @Test
    fun sosButtonIsOffByDefault() {
        assertFalse(SeniorModeConfig().sosEnabled)
        assertTrue(SeniorModeConfig(sosEnabled = true).sosEnabled)
    }

}
