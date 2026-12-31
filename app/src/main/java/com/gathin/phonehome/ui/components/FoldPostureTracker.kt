package com.gathin.phonehome.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.gathin.phonehome.data.model.FoldPosture

/**
 * Tracks the foldable posture through Jetpack WindowManager while the activity is in the foreground.
 * Layout consumption is opt-in via [LocalFoldPosture] and the pure rules in FoldPostureRules.
 */
@Composable
fun rememberFoldPosture(): FoldPosture {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() } ?: return FoldPosture.FLAT
    var posture by remember(activity) { mutableStateOf(FoldPosture.FLAT) }
    LaunchedEffect(activity) {
        runCatching {
            WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { info ->
                val feature = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
                posture = when {
                    feature == null -> FoldPosture.FLAT
                    feature.state != FoldingFeature.State.HALF_OPENED -> FoldPosture.FLAT
                    feature.orientation == FoldingFeature.Orientation.HORIZONTAL -> FoldPosture.TABLETOP
                    feature.orientation == FoldingFeature.Orientation.VERTICAL -> FoldPosture.BOOK
                    else -> FoldPosture.FLAT
                }
            }
        }
    }
    return posture
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
