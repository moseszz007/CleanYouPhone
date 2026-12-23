package com.gathin.phonehome.data.model

import java.security.MessageDigest

object AppLock {
    fun isValidPin(pin: String): Boolean = pin.length == 4 && pin.all { it.isDigit() }

    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("gathin-phonehome:" + pin).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun matches(pin: String, hash: String): Boolean = hash.isNotEmpty() && hashPin(pin) == hash
}
