package com.gathin.phonehome.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gathin.phonehome.R
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.FolderData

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
        folder.packages.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }.take(4)
    }
    val clickModifier = if (interactive) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier
    }
    val description = stringResource(
        R.string.home_folder_description_count,
        folder.name,
        folder.packages.size
    )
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
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .iosGlassSurface(cornerRadius = 18.dp)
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
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    preview.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            row.forEach { app ->
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                            repeat(2 - row.size) { Spacer(Modifier.size(18.dp)) }
                        }
                    }
                }
            }
            if (folder.packages.size > 4) {
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    Text(
                        text = "+" + (folder.packages.size - 4),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (showLabel) {
            Text(
                text = folder.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.sp,
                    shadow = Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 1.5f), 6f)
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 5.dp)
            )
        }
    }
}
