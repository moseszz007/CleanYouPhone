package com.gathin.phonehome

import com.gathin.phonehome.data.model.UpdateCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckTest {

    @Test
    fun normalizeStripsPrefixAndSuffix() {
        assertEquals("1.2.37", UpdateCheck.normalize("v1.2.37-compose"))
        assertEquals("1.2.37", UpdateCheck.normalize(" V1.2.37 "))
        assertEquals("1.2.37", UpdateCheck.normalize("1.2.37"))
        assertEquals("", UpdateCheck.normalize(""))
    }

    @Test
    fun parseVersionHandlesTwoOrThreeParts() {
        assertEquals(listOf(1, 2, 37), UpdateCheck.parseVersion("v1.2.37-compose"))
        assertEquals(listOf(1, 2, 0), UpdateCheck.parseVersion("1.2"))
        assertEquals(listOf(2, 0, 1), UpdateCheck.parseVersion("2.0.1"))
        assertNull(UpdateCheck.parseVersion("abc"))
        assertNull(UpdateCheck.parseVersion("1"))
        assertNull(UpdateCheck.parseVersion("1.2.3.4"))
        assertNull(UpdateCheck.parseVersion("1.x.3"))
    }

    @Test
    fun isNewerComparesNumerically() {
        assertTrue(UpdateCheck.isNewer("1.2.37-compose", "v1.2.38"))
        assertTrue(UpdateCheck.isNewer("1.2.9", "v1.2.10"))
        assertTrue(UpdateCheck.isNewer("1.2.37", "v1.3.0"))
        assertTrue(UpdateCheck.isNewer("1.9.9", "v2.0"))
        assertFalse(UpdateCheck.isNewer("1.2.37-compose", "v1.2.37"))
        assertFalse(UpdateCheck.isNewer("1.2.38", "v1.2.37"))
        assertFalse(UpdateCheck.isNewer("1.2.37", "not-a-version"))
        assertFalse(UpdateCheck.isNewer("", "v1.2.38"))
    }

    @Test
    fun parsesReleaseJson() {
        val json = """{"url":"https://api.github.com/repos/moseszz007/CleanYouPhone/releases/1",
            "html_url":"https://github.com/moseszz007/CleanYouPhone/releases/tag/v1.2.38",
            "tag_name":"v1.2.38","name":"v1.2.38","draft":false}"""
        assertEquals("v1.2.38", UpdateCheck.parseTag(json))
        assertEquals(
            "https://github.com/moseszz007/CleanYouPhone/releases/tag/v1.2.38",
            UpdateCheck.parseUrl(json)
        )
        assertNull(UpdateCheck.parseTag("{}"))
        assertNull(UpdateCheck.parseUrl("{}"))
    }
}
