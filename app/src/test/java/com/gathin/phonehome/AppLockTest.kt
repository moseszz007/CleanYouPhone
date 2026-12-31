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
    fun hashesWithRandomSaltAndMatchesPin() {
        val salt = AppLock.newSaltHex()
        val hash = AppLock.hashPin("2468", salt)
        assertTrue(hash.startsWith("pbkdf2$120000$" + salt + "$"))
        assertTrue(AppLock.matches("2468", hash))
        assertFalse(AppLock.matches("0000", hash))
        assertFalse(AppLock.matches("2468", ""))
        // Same PIN with another salt produces another hash and still matches.
        val other = AppLock.hashPin("2468", AppLock.newSaltHex())
        assertTrue(other != hash)
        assertTrue(AppLock.matches("2468", other))
    }

    @Test
    fun legacySha256HashStillMatchesAndIsDetected() {
        val legacy = java.security.MessageDigest.getInstance("SHA-256")
            .digest("gathin-phonehome:1357".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        assertTrue(AppLock.matches("1357", legacy))
        assertFalse(AppLock.matches("0000", legacy))
        assertTrue(AppLock.isLegacy(legacy))
        assertFalse(AppLock.isLegacy(AppLock.hashPin("1357", AppLock.newSaltHex())))
        assertFalse(AppLock.matches("1357", "pbkdf2\$bad\$00\$00"))
    }
}
