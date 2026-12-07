package com.gathin.phonehome.data.model

import androidx.compose.runtime.Immutable

enum class SeniorSize { LARGE, EXTRA_LARGE, MAXIMUM }

enum class SeniorScheme { LIGHT, DARK, SYSTEM }

@Immutable
data class SeniorModeConfig(
    val enabled: Boolean = false,
    val size: SeniorSize = SeniorSize.LARGE,
    val scheme: SeniorScheme = SeniorScheme.SYSTEM,
    val packages: List<String> = emptyList(),
    val contactName: String? = null,
    val contactNumber: String? = null,
    val lockEditing: Boolean = false,
    val hideOtherApps: Boolean = false
) {
    val hasContact: Boolean
        get() = !contactNumber.isNullOrBlank()
}
