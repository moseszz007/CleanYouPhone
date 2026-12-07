package com.gathin.phonehome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

@Composable
fun HomeMenuPopup(
    anchor: Rect?,
    onSettings: () -> Unit,
    onWallpapers: () -> Unit,
    onRefresh: () -> Unit,
    onCompact: () -> Unit,
    onDismiss: () -> Unit
) {
    val margin = with(LocalDensity.current) { 8.dp.roundToPx() }
    val positionProvider = remember(anchor, margin) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val left = anchor?.left?.toInt()
                    ?: ((windowSize.width - popupContentSize.width) / 2)
                val x = left.coerceIn(
                    margin,
                    (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
                )
                val below = (anchor?.bottom?.toInt() ?: (windowSize.height / 2)) + margin
                val above =
                    (anchor?.top?.toInt() ?: (windowSize.height / 2)) - popupContentSize.height - margin
                val y = if (below + popupContentSize.height <= windowSize.height - margin) {
                    below
                } else {
                    above.coerceAtLeast(margin)
                }
                return IntOffset(x, y)
            }
        }
    }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = Modifier
                .width(240.dp)
                .clip(RoundedCornerShape(20.dp))
                .iosGlassSurface(cornerRadius = 20.dp, strong = true)
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                MenuRow(text = "Настройки лаунчера", onClick = onSettings)
                MenuRow(text = "Обои", onClick = onWallpapers)
                MenuRow(text = "Обновить приложения", onClick = onRefresh)
                MenuRow(text = "Убрать пустые ячейки", onClick = onCompact)
                MenuRow(text = "Закрыть", onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun MenuRow(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            color = Color.White.copy(alpha = 0.94f)
        )
    }
}
