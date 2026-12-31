package com.gathin.phonehome.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gathin.phonehome.R
import androidx.compose.ui.graphics.luminance
import com.gathin.phonehome.ui.theme.AppShapes
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.data.model.FolderPreview

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderTile(
    folder: FolderData,
    apps: List<AppInfo>,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    interactive: Boolean = true,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {}
) {
    val preview = remember(folder.packages, apps) {
        folder.packages.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
            .take(FolderPreview.MAX_VISIBLE)
    }
    val previewSpec = FolderPreview.spec(folder.packages.size)
    val wide = folder.large
    val large = previewSpec.columns > 2
    val iconScale = LocalIconScale.current
    val labelScale = LocalLabelScale.current
    val shadeGlass = LocalShadeGlass.current
    val badges = LocalNotificationBadges.current
    val badgeCount = remember(folder.packages, badges) { folder.packages.sumOf { badges[it] ?: 0 } }
    val openLabel = stringResource(R.string.settings_open)
    val actionsLabel = stringResource(R.string.home_actions)
    val clickModifier = if (interactive) {
        Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick,
            onClickLabel = openLabel,
            onLongClickLabel = actionsLabel
        )
    } else {
        Modifier
    }
    val description = stringResource(
        R.string.home_folder_description_count,
        folder.name,
        folder.packages.size
    )
    if (wide) {
        // Large folder: the glass tile is square (2 columns wide = 2 rows tall) and the label sits
        // OUTSIDE the frame, exactly like single icons and small folders.
        Column(
            modifier = modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .then(clickModifier)
                .padding(vertical = if (showLabel) 7.dp else 6.dp, horizontal = 4.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .then(
                        if (shadeGlass) Modifier.shadeGlassSurface(cornerRadius = AppShapes.L)
                        else Modifier.iosGlassSurface(cornerRadius = AppShapes.L)
                    )
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (preview.isEmpty()) {
                        Icon(
                            imageVector = Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(40.dp)
                        )
                    } else {
                        val layout = FolderPreview.spec(preview.size)
                        val cols = layout.columns
                        val rows = layout.rows.coerceAtLeast(1)
                        val gap = if (cols == 2) 8.dp else 6.dp
                        val cellW = (maxWidth - gap * (cols - 1)) / cols
                        val cellH = (maxHeight - gap * (rows - 1)) / rows
                        val mini = minOf(cellW, cellH, 72.dp).coerceAtLeast(14.dp)
                        val spacedEvenly = cols == 3 && rows == 2
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = if (spacedEvenly) Arrangement.SpaceEvenly else Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            preview.chunked(cols).forEachIndexed { index, row ->
                                if (index > 0 && !spacedEvenly) Spacer(Modifier.height(gap))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    row.forEach { app ->
                                        AppIcon(
                                            app = app,
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(mini)
                                                .clip(iconShapeFor(LocalIconShape.current, mini))
                                        )
                                    }
                                    repeat(cols - row.size) { Spacer(Modifier.size(mini)) }
                                }
                            }
                        }
                    }
                    NotificationBadge(
                        count = badgeCount,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp)
                    )
                    if (previewSpec.overflow > 0) {
                        Text(
                            text = "+" + previewSpec.overflow,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                }
            }
            if (showLabel) {
                val labelColor = LocalLabelColor.current ?: MaterialTheme.colorScheme.onBackground
                val labelShadow = if (labelColor.luminance() < 0.5f) {
                    Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 1.5f), 6f)
                } else {
                    Shadow(Color.White.copy(alpha = 0.85f), Offset(0f, 1f), 5f)
                }
                Text(
                    text = folder.name,
                    maxLines = if (LocalTwoLineLabels.current) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = (12 * labelScale).sp,
                        shadow = labelShadow
                    ),
                    color = labelColor,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
        }
        return
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .then(clickModifier)
            .padding(vertical = if (showLabel) 7.dp else 6.dp, horizontal = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = description
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size((56 * iconScale).dp)
                .then(
                    if (shadeGlass) Modifier.shadeGlassSurface(cornerRadius = AppShapes.S)
                    else Modifier.iosGlassSurface(cornerRadius = AppShapes.S)
                )
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (preview.isEmpty()) {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
            } else if (large) {
                val mini = (13 * iconScale).dp
                val gap = (1.5 * iconScale).dp
                val columns = FolderPreview.spec(preview.size).columns
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    preview.chunked(columns).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            row.forEach { app ->
                                AppIcon(
                                    app = app,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(mini)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                            repeat(columns - row.size) { Spacer(Modifier.size(mini)) }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    preview.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            row.forEach { app ->
                                AppIcon(
                                    app = app,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size((18 * iconScale).dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                            repeat(2 - row.size) { Spacer(Modifier.size((18 * iconScale).dp)) }
                        }
                    }
                }
            }
            if (previewSpec.overflow > 0) {
                Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                    Text(
                        text = "+" + previewSpec.overflow,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            NotificationBadge(
                count = badgeCount,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
            )
        }
        if (showLabel) {
            val labelColor = LocalLabelColor.current ?: MaterialTheme.colorScheme.onBackground
            val labelShadow = if (labelColor.luminance() < 0.5f) {
                Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 1.5f), 6f)
            } else {
                Shadow(Color.White.copy(alpha = 0.85f), Offset(0f, 1f), 5f)
            }
            Text(
                text = folder.name,
                maxLines = if (LocalTwoLineLabels.current) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = (12 * labelScale).sp,
                    shadow = labelShadow
                ),
                color = labelColor,
                modifier = Modifier.padding(top = 5.dp)
            )
        }
    }
}
