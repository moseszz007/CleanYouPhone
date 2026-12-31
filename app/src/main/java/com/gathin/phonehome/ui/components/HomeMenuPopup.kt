package com.gathin.phonehome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.gathin.phonehome.R
import com.gathin.phonehome.ui.theme.AppShapes

@Composable
fun HomeMenuPopup(
    anchor: Rect?,
    onSettings: () -> Unit,
    onSearch: (() -> Unit)? = null,
    onWallpapers: () -> Unit,
    onRefresh: () -> Unit,
    onCompact: () -> Unit,
    onEdit: () -> Unit = {},
    onAutoFolders: (() -> Unit)? = null,
    onAutoArrange: (() -> Unit)? = null,
    onAddWidget: (() -> Unit)? = null,
    onWidgetOrder: (() -> Unit)? = null,
    onAddPage: (() -> Unit)? = null,
    onRemoveEmptyPage: (() -> Unit)? = null,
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
                .iosGlassSurface(cornerRadius = AppShapes.M, strong = true)
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                MenuRow(text = stringResource(R.string.dialog_menu_settings), onClick = onSettings)
                if (onSearch != null) {
                    MenuRow(text = stringResource(R.string.drawer_search_placeholder), onClick = onSearch)
                }
                MenuRow(text = stringResource(R.string.wallpapers_title), onClick = onWallpapers)
                MenuRow(text = stringResource(R.string.dialog_menu_edit), onClick = onEdit)
                if (onAutoFolders != null) {
                    MenuRow(text = stringResource(R.string.dialog_menu_auto_folders), onClick = onAutoFolders)
                }
                if (onAutoArrange != null) {
                    MenuRow(text = stringResource(R.string.dialog_menu_auto_arrange), onClick = onAutoArrange)
                }
                if (onAddWidget != null) {
                    MenuRow(text = stringResource(R.string.dialog_menu_add_widget), onClick = onAddWidget)
                }
                if (onWidgetOrder != null) {
                    MenuRow(text = stringResource(R.string.widget_order_title), onClick = onWidgetOrder)
                }
                if (onAddPage != null) {
                    MenuRow(text = stringResource(R.string.dialog_menu_add_page), onClick = onAddPage)
                }
                if (onRemoveEmptyPage != null) {
                    MenuRow(text = stringResource(R.string.dialog_menu_remove_empty_page), onClick = onRemoveEmptyPage)
                }
                MenuRow(text = stringResource(R.string.dialog_menu_refresh), onClick = onRefresh)
                MenuRow(text = stringResource(R.string.dialog_menu_compact), onClick = onCompact)
                MenuRow(text = stringResource(R.string.dialog_close), onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun MenuRow(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClickLabel = text) { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            color = Color.White.copy(alpha = 0.94f)
        )
    }
}
