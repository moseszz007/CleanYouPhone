package com.gathin.phonehome.data.model

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object AppLock {
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val PREFIX = "pbkdf2"

    fun isValidPin(pin: String): Boolean = pin.length == 4 && pin.all { it.isDigit() }

    fun newSaltHex(): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return salt.joinToString("") { "%02x".format(it) }
    }

    /** Stored format: "pbkdf2$120000$<saltHex>$<hashHex>" — per-PIN random salt, PBKDF2-HMAC-SHA256. */
    fun hashPin(pin: String, saltHex: String): String =
        "$PREFIX$$ITERATIONS$$saltHex$${derive(pin, saltHex, ITERATIONS).joinToString("") { "%02x".format(it) }}"

    /** Accepts the new pbkdf2 format and legacy SHA-256("gathin-phonehome:" + pin) hashes (smooth upgrade). */
    fun matches(pin: String, stored: String): Boolean {
        if (stored.isEmpty()) return false
        if (stored.startsWith("$PREFIX$")) {
            val parts = stored.split('$')
            if (parts.size != 4) return false
            val iter = parts[1].toIntOrNull()?.takeIf { it in 1..1_000_000 } ?: return false
            val actual = derive(pin, parts[2], iter).joinToString("") { "%02x".format(it) }
            return MessageDigest.isEqual(actual.toByteArray(), parts[3].toByteArray())
        }
        return MessageDigest.isEqual(legacyHash(pin).toByteArray(), stored.toByteArray())
    }

    fun isLegacy(stored: String): Boolean = stored.isNotEmpty() && !stored.startsWith("$PREFIX$")

    private fun derive(pin: String, saltHex: String, iterations: Int): ByteArray {
        val salt = ByteArray(saltHex.length / 2) { i -> saltHex.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun legacyHash(pin: String): String =
        MessageDigest.getInstance("SHA-256").digest(("gathin-phonehome:" + pin).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
