package com.gathin.phonehome

import com.gathin.phonehome.data.model.AppLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTest {

    @Test
    fun validatesOnlyFourDigits() {
        assertTrue(AppLock.isValidPin("1234"))
        assertFalse(AppLock.isValidPin("123"))
        assertFalse(AppLock.isValidPin("12a4"))
        assertFalse(AppLock.isValidPin("12345"))
    }

    @Test
    fun hashesAndMatchesPin() {
        val hash = AppLock.hashPin("2468")
        assertEquals(hash, AppLock.hashPin("2468"))
        assertTrue(AppLock.matches("2468", hash))
        assertFalse(AppLock.matches("0000", hash))
        assertFalse(AppLock.matches("2468", ""))
    }
}
