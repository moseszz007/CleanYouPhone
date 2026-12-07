package com.gathin.phonehome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
    highlight: Boolean = false
) {
    val bounds = remember { mutableMapOf<String, Rect>() }
    val base = modifier.iosGlassSurface(cornerRadius = 28.dp)
    val highlighted = if (highlight) {
        base.background(Color.White.copy(alpha = 0.12f))
    } else {
        base
    }
    Row(
        modifier = highlighted.padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        apps.take(4).forEach { app ->
            AppTile(
                app = app,
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { bounds[app.key] = it.boundsInRoot() },
                showLabel = false,
                onClick = { onLaunch(app) },
                onLongClick = { onLongPress(app, bounds[app.key]) }
            )
        }
        repeat(4 - apps.take(4).size) {
            Spacer(Modifier.weight(1f))
        }
    }
}
