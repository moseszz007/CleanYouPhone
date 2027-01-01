package com.gathin.phonehome.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.gathin.phonehome.R
import com.gathin.phonehome.ui.theme.AppShapes

/** Home-screen context menu: a compact 4-column grid of icon actions instead of a long text list. */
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
    val actions = buildList {
        add(MenuAction(Icons.Outlined.Settings, stringResource(R.string.settings_title), onSettings))
        if (onSearch != null) {
            add(MenuAction(Icons.Outlined.Search, stringResource(R.string.menu_short_search), onSearch))
        }
        add(MenuAction(Icons.Outlined.Wallpaper, stringResource(R.string.wallpapers_title), onWallpapers))
        add(MenuAction(Icons.Outlined.Edit, stringResource(R.string.menu_short_edit), onEdit))
        if (onAutoFolders != null) {
            add(MenuAction(Icons.Outlined.FolderOpen, stringResource(R.string.menu_short_folders), onAutoFolders))
        }
        if (onAutoArrange != null) {
            add(MenuAction(Icons.Outlined.GridView, stringResource(R.string.menu_short_arrange), onAutoArrange))
        }
        if (onAddWidget != null) {
            add(MenuAction(Icons.Outlined.Widgets, stringResource(R.string.menu_short_widget), onAddWidget))
        }
        if (onWidgetOrder != null) {
            add(MenuAction(Icons.Outlined.SwapVert, stringResource(R.string.menu_short_order), onWidgetOrder))
        }
        if (onAddPage != null) {
            add(MenuAction(Icons.Outlined.Add, stringResource(R.string.menu_short_add_page), onAddPage))
        }
        if (onRemoveEmptyPage != null) {
            add(
                MenuAction(
                    Icons.Outlined.RemoveCircleOutline,
                    stringResource(R.string.menu_short_remove_page),
                    onRemoveEmptyPage
                )
            )
        }
        add(MenuAction(Icons.Outlined.Refresh, stringResource(R.string.menu_short_refresh), onRefresh))
        add(MenuAction(Icons.Outlined.Compress, stringResource(R.string.menu_short_compact), onCompact))
    }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = Modifier
                .width(312.dp)
                .iosGlassSurface(cornerRadius = AppShapes.M, strong = true)
        ) {
            ActionMenuGrid(
                actions = actions,
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 8.dp)
            )
        }
    }
}
