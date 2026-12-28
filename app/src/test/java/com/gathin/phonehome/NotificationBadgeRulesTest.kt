package com.gathin.phonehome

import com.gathin.phonehome.data.model.NotificationBadgeRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationBadgeRulesTest {

    @Test
    fun normalNotificationsCount() {
        assertTrue(NotificationBadgeRules.counts("com.chat", 0, "com.gathin.phonehome"))
        val map = NotificationBadgeRules.badges(
            listOf("com.chat" to 0, "com.chat" to 0, "com.mail" to 0),
            ownerPackage = "com.gathin.phonehome"
        )
        assertEquals(mapOf("com.chat" to 2, "com.mail" to 1), map)
    }

    @Test
    fun ownPackageIsIgnored() {
        assertFalse(NotificationBadgeRules.counts("com.gathin.phonehome", 0, "com.gathin.phonehome"))
        val map = NotificationBadgeRules.badges(
            listOf("com.gathin.phonehome" to 0, "com.chat" to 0),
            ownerPackage = "com.gathin.phonehome"
        )
        assertEquals(mapOf("com.chat" to 1), map)
    }

    @Test
    fun nonBadgeableFlagsAreIgnored() {
        val summary = NotificationBadgeRules.FLAG_GROUP_SUMMARY
        val ongoing = NotificationBadgeRules.FLAG_ONGOING_EVENT
        val foreground = NotificationBadgeRules.FLAG_FOREGROUND_SERVICE
        assertFalse(NotificationBadgeRules.counts("com.music", ongoing, "owner"))
        assertFalse(NotificationBadgeRules.counts("com.chat", summary, "owner"))
        assertFalse(NotificationBadgeRules.counts("com.tracker", foreground, "owner"))
        assertFalse(NotificationBadgeRules.counts("com.chat", summary or ongoing, "owner"))
        assertFalse(NotificationBadgeRules.counts("com.chat", foreground or ongoing, "owner"))
        // A notification with an unrelated flag still counts.
        assertTrue(NotificationBadgeRules.counts("com.chat", 0x00000010, "owner"))
    }

    @Test
    fun badgesSkipFilteredAndKeepOthers() {
        val map = NotificationBadgeRules.badges(
            listOf(
                "com.chat" to NotificationBadgeRules.FLAG_GROUP_SUMMARY,
                "com.chat" to NotificationBadgeRules.FLAG_GROUP_SUMMARY,
                "com.chat" to 0,
                "com.music" to NotificationBadgeRules.FLAG_ONGOING_EVENT,
                "com.tracker" to NotificationBadgeRules.FLAG_FOREGROUND_SERVICE,
                "owner" to 0,
                "com.mail" to 0,
                "com.mail" to 0,
                "com.mail" to 0
            ),
            ownerPackage = "owner"
        )
        assertEquals(mapOf("com.chat" to 1, "com.mail" to 3), map)
    }

    @Test
    fun emptyInputGivesEmptyBadges() {
        assertEquals(emptyMap<String, Int>(), NotificationBadgeRules.badges(emptyList(), "owner"))
    }
}
