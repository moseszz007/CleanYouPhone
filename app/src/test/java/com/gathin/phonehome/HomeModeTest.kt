package com.gathin.phonehome

import com.gathin.phonehome.data.model.HomeMode
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeModeTest {

    @Test
    fun readsShortKeys() {
        assertEquals(HomeMode.ALL_APPS, HomeMode.fromKey("all"))
        assertEquals(HomeMode.DRAWER, HomeMode.fromKey("drawer"))
    }

    @Test
    fun readsLegacyEnumNames() {
        assertEquals(HomeMode.ALL_APPS, HomeMode.fromKey("ALL_APPS"))
        assertEquals(HomeMode.DRAWER, HomeMode.fromKey("DRAWER"))
    }

    @Test
    fun fallsBackToDrawer() {
        assertEquals(HomeMode.DRAWER, HomeMode.fromKey(null))
        assertEquals(HomeMode.DRAWER, HomeMode.fromKey("unknown"))
    }
}
