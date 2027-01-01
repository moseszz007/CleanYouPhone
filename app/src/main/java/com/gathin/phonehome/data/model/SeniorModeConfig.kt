package com.gathin.phonehome.data.model

import androidx.compose.runtime.Immutable

enum class SeniorSize { LARGE, EXTRA_LARGE, MAXIMUM }

enum class SeniorScheme { LIGHT, DARK, SYSTEM }

/** Quick-dial contact shown on the senior home screen. */
@Immutable
data class SeniorContact(
    val name: String? = null,
    val number: String = ""
) {
    val label: String
        get() = name?.takeIf { it.isNotBlank() } ?: number
}

@Immutable
data class SeniorModeConfig(
    val enabled: Boolean = false,
    val size: SeniorSize = SeniorSize.LARGE,
    val scheme: SeniorScheme = SeniorScheme.SYSTEM,
    val packages: List<String> = emptyList(),
    val contacts: List<SeniorContact> = emptyList(),
    val lockEditing: Boolean = false,
    val hideOtherApps: Boolean = false,
    /** Show the emergency "SOS 112" button on the senior home screen (off by default). */
    val sosEnabled: Boolean = false,
    /** SHA-256 hash of the PIN asked before opening senior settings; empty = no PIN. */
    val settingsPinHash: String = ""
) {
    val hasContacts: Boolean
        get() = contacts.any { it.number.isNotBlank() }

    val settingsPinRequired: Boolean
        get() = settingsPinHash.isNotEmpty()

    /** Adds a quick contact; an existing number updates its name, a full list ignores new numbers. */
    fun withContact(name: String?, number: String): SeniorModeConfig {
        val normalized = normalizeContactNumber(number)
        if (normalized.isBlank()) return this
        val cleanName = name?.trim()?.ifBlank { null }
        val existing = contacts.indexOfFirst { normalizeContactNumber(it.number) == normalized }
        val updated = contacts.toMutableList()
        if (existing >= 0) {
            updated[existing] = SeniorContact(cleanName ?: updated[existing].name, normalized)
        } else {
            if (contacts.size >= MAX_CONTACTS) return this
            updated += SeniorContact(cleanName, normalized)
        }
        return copy(contacts = updated)
    }

    fun withoutContact(number: String): SeniorModeConfig {
        val normalized = normalizeContactNumber(number)
        val updated = contacts.filterNot { normalizeContactNumber(it.number) == normalized }
        return if (updated.size == contacts.size) this else copy(contacts = updated)
    }

    companion object {
        const val MAX_CONTACTS = 6

        fun normalizeContactNumber(raw: String): String =
            raw.trim().filter { it.isDigit() || it == '+' }
    }
}

/** Single emergency number dialed from the senior SOS button. */
const val SENIOR_EMERGENCY_NUMBER = "112"
