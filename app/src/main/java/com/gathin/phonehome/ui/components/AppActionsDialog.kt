package com.gathin.phonehome.ui.components

import com.gathin.phonehome.ui.theme.ScrimFaint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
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
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.AppShortcut

/**
 * App long-press menu: app header, app shortcuts and a compact 4-column grid of icon actions
 * (instead of a long vertical list of text rows).
 */
@Composable
fun AppActionsDialog(
    app: AppInfo,
    favorite: Boolean,
    canUninstall: Boolean = true,
    shortcuts: List<AppShortcut> = emptyList(),
    onShortcut: (AppShortcut) -> Unit = {},
    onMove: (() -> Unit)? = null,
    onRename: (() -> Unit)? = null,
    onCreateFolder: (() -> Unit)? = null,
    onAddToFolder: (() -> Unit)? = null,
    onHide: (() -> Unit)? = null,
    onRemoveHome: (() -> Unit)? = null,
    onAddToDock: (() -> Unit)? = null,
    onRemoveFromDock: (() -> Unit)? = null,
    onLockApp: (() -> Unit)? = null,
    onUnlockApp: (() -> Unit)? = null,
    showFavoriteToggle: Boolean = true,
    anchor: Rect? = null,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onInfo: () -> Unit,
    onUninstall: () -> Unit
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
                val rect = anchor
                val centerX = rect?.center?.x?.toInt() ?: (windowSize.width / 2)
                val x = (centerX - popupContentSize.width / 2).coerceIn(
                    margin,
                    (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
                )
                val below = (rect?.bottom?.toInt() ?: (windowSize.height / 2)) + margin
                val above = (rect?.top?.toInt() ?: (windowSize.height / 2)) - popupContentSize.height - margin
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
        add(MenuAction(Icons.Outlined.OpenInNew, stringResource(R.string.settings_open), onOpen))
        if (showFavoriteToggle) {
            add(
                MenuAction(
                    icon = if (favorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    label = stringResource(if (favorite) R.string.menu_short_remove_home else R.string.menu_short_add_home),
                    onClick = onToggleFavorite
                )
            )
        }
        if (onMove != null) {
            add(MenuAction(Icons.Outlined.OpenWith, stringResource(R.string.dialog_move), onMove))
        }
        if (onRename != null) {
            add(MenuAction(Icons.Outlined.Edit, stringResource(R.string.dialog_rename), onRename))
        }
        if (onCreateFolder != null) {
            add(
                MenuAction(
                    Icons.Outlined.CreateNewFolder,
                    stringResource(R.string.dialog_create_folder),
                    onCreateFolder
                )
            )
        }
        if (onAddToFolder != null) {
            add(MenuAction(Icons.Outlined.DriveFileMove, stringResource(R.string.dialog_add_to_folder), onAddToFolder))
        }
        if (onAddToDock != null) {
            add(MenuAction(Icons.Outlined.VerticalAlignBottom, stringResource(R.string.menu_short_to_dock), onAddToDock))
        }
        if (onRemoveFromDock != null) {
            add(MenuAction(Icons.Outlined.VerticalAlignTop, stringResource(R.string.menu_short_from_dock), onRemoveFromDock))
        }
        if (onUnlockApp != null) {
            add(MenuAction(Icons.Outlined.LockOpen, stringResource(R.string.menu_short_unlock), onUnlockApp))
        }
        if (onLockApp != null) {
            add(MenuAction(Icons.Outlined.Lock, stringResource(R.string.menu_short_lock), onLockApp))
        }
        if (onHide != null) {
            add(MenuAction(Icons.Outlined.VisibilityOff, stringResource(R.string.menu_short_hide), onHide))
        }
        add(MenuAction(Icons.Outlined.Info, stringResource(R.string.dialog_about_app), onInfo))
        if (canUninstall) {
            add(MenuAction(Icons.Outlined.Delete, stringResource(R.string.dialog_uninstall), onUninstall, danger = true))
        }
    }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = Modifier
                .width(340.dp)
                .iosGlassSurface(cornerRadius = AppShapes.L, strong = true)
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(
                        app = app,
                        contentDescription = null,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(iconShapeFor(LocalIconShape.current, 30.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (onRemoveHome != null) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ScrimFaint)
                                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.dialog_remove_from_home)) { onRemoveHome() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "×", color = Color.White, fontSize = 18.sp)
                        }
                    }
                }
                if (shortcuts.isNotEmpty()) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp)) {
                        shortcuts.forEach { shortcut ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onShortcut(shortcut) }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (shortcut.icon != null) {
                                    Image(
                                        bitmap = shortcut.icon,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                    )
                                } else {
                                    Spacer(Modifier.size(24.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = shortcut.label,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                }
                ActionMenuGrid(
                    actions = actions,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp)
                )
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}
