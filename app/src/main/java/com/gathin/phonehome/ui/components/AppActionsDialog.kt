package com.gathin.phonehome.ui.components

import com.gathin.phonehome.ui.theme.ErrorSoft
import com.gathin.phonehome.ui.theme.MutedOnGlass
import com.gathin.phonehome.ui.theme.ScrimFaint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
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
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = Modifier
                .width(252.dp)
                .iosGlassSurface(cornerRadius = AppShapes.L, strong = true)
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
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
                // Quick action buttons right under the app title, so "About" and "Uninstall"
                // are reachable with one tap after a long press (like stock launchers).
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionButton(
                        icon = Icons.Outlined.Info,
                        label = stringResource(R.string.dialog_about_app),
                        onClick = onInfo,
                        modifier = Modifier.weight(1f)
                    )
                    if (canUninstall) {
                        QuickActionButton(
                            icon = Icons.Outlined.Delete,
                            label = stringResource(R.string.dialog_uninstall),
                            onClick = onUninstall,
                            danger = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                if (shortcuts.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    shortcuts.forEach { shortcut ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onShortcut(shortcut) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (shortcut.icon != null) {
                                Image(
                                    bitmap = shortcut.icon,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Spacer(Modifier.size(26.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = shortcut.label,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                }
                DialogAction(stringResource(R.string.settings_open), onOpen)
                if (showFavoriteToggle) {
                    DialogAction(
                        if (favorite) stringResource(R.string.dialog_remove_from_home) else stringResource(R.string.dialog_add_to_home),
                        onToggleFavorite
                    )
                }
                if (onMove != null) {
                    DialogAction(stringResource(R.string.dialog_move), onMove)
                }
                if (onRename != null) {
                    DialogAction(stringResource(R.string.dialog_rename), onRename)
                }
                if (onCreateFolder != null) {
                    DialogAction(stringResource(R.string.dialog_create_folder), onCreateFolder)
                }
                if (onAddToFolder != null) {
                    DialogAction(stringResource(R.string.dialog_add_to_folder), onAddToFolder)
                }
                if (onAddToDock != null) {
                    DialogAction(stringResource(R.string.dialog_move_to_dock), onAddToDock)
                }
                if (onRemoveFromDock != null) {
                    DialogAction(stringResource(R.string.dialog_remove_from_dock), onRemoveFromDock)
                }
                if (onUnlockApp != null) {
                    DialogAction(stringResource(R.string.dialog_unlock_app), onUnlockApp)
                }
                if (onLockApp != null) {
                    DialogAction(stringResource(R.string.dialog_lock_app), onLockApp)
                }
                if (onHide != null) {
                    DialogAction(stringResource(R.string.dialog_hide_app), onHide)
                }
                Spacer(Modifier.height(2.dp))
                DialogAction(stringResource(R.string.dialog_close), onDismiss, color = MutedOnGlass)
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false
) {
    val tint = if (danger) ErrorSoft else Color.White
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .clickable(role = Role.Button, onClickLabel = label) { onClick() }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = tint,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DialogAction(
    text: String,
    onClick: () -> Unit,
    color: Color = Color.White
) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClickLabel = text, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    )
}
