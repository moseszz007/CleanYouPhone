package com.gathin.phonehome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.data.AppInfo

@Composable
fun DockBar(
    apps: List<AppInfo>,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect?) -> Unit,
    modifier: Modifier = Modifier,
    glass: Boolean = false,
    accent: Color? = null,
    highlight: Boolean = false,
    slots: Int = 4
) {
    val slotCount = slots.coerceIn(4, 5)
    val bounds = remember { mutableMapOf<String, Rect>() }
    LaunchedEffect(apps) { bounds.clear() }
    val base = if (glass) {
        modifier.iosGlassSurface(cornerRadius = 28.dp, accent = accent)
    } else {
        modifier
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    }
    val highlighted = if (highlight) {
        base.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
    } else {
        base
    }
    Row(
        modifier = highlighted.padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val list = apps.take(slotCount)
        val full = list.size >= slotCount
        list.forEach { app ->
            AppTile(
                app = app,
                modifier = (if (full) Modifier.weight(1f) else Modifier)
                    .onGloballyPositioned { bounds[app.key] = it.boundsInRoot() },
                showLabel = false,
                onClick = { onLaunch(app) },
                onLongClick = { onLongPress(app, bounds[app.key]) }
            )
        }
    }
}
