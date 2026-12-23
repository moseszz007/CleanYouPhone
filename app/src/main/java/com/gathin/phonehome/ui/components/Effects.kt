package com.gathin.phonehome.ui.components

import androidx.compose.runtime.compositionLocalOf

/**
 * Global visual-effects switch: false when the user disables effects or enables Lite mode.
 * Used to skip glass gradients, shadows, item animations, scale feedback etc.
 */
val LocalEffectsEnabled = compositionLocalOf { true }

/** Icon scale multiplier (0.8..1.2), derived from the "icon size" setting. */
val LocalIconScale = compositionLocalOf { 1f }

/** Label scale multiplier (0.8..1.2), derived from the "label size" setting. */
val LocalLabelScale = compositionLocalOf { 1f }

/** packageName -> active notification count. Empty when dots are disabled or no access. */
val LocalNotificationBadges = compositionLocalOf { emptyMap<String, Int>() }
