package com.gathin.phonehome.ui.components

import androidx.compose.runtime.compositionLocalOf

/**
 * Global visual-effects switch: false when the user disables effects or enables Lite mode.
 * Used to skip glass gradients, shadows, item animations, scale feedback etc.
 */
val LocalEffectsEnabled = compositionLocalOf { true }
