package com.gathin.phonehome.ui.wallpapers

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.R
import com.gathin.phonehome.data.wallpaper.Wallpaper
import com.gathin.phonehome.data.wallpaper.WallpaperCategory
import com.gathin.phonehome.data.wallpaper.WallpaperSource
import com.gathin.phonehome.ui.components.GlassDialog

@Composable
fun WallpaperScreen(
    wallpapers: List<Wallpaper>,
    category: WallpaperCategory,
    source: WallpaperSource,
    columns: Int,
    loading: Boolean,
    error: String?,
    applying: Boolean,
    hasMore: Boolean = true,
    hasWallpaper: Boolean,
    onBack: () -> Unit,
    onCategory: (WallpaperCategory) -> Unit,
    onSource: (WallpaperSource) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onApply: (Wallpaper) -> Unit,
    onPickLocal: (android.net.Uri) -> Unit = {},
    onClear: () -> Unit,
    loadThumb: suspend (Wallpaper) -> ImageBitmap?
) {
    BackHandler(onBack = onBack)
    var confirmApply by remember { mutableStateOf<Wallpaper?>(null) }
    val localPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickLocal(uri)
    }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.wallpapers_back))
                }
                Text(
                    text = stringResource(R.string.wallpapers_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                if (applying) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
                TextButton(onClick = { localPicker.launch("image/*") }) {
                    Text(stringResource(R.string.wallpapers_pick_local))
                }
                TextButton(onClick = onClear, enabled = hasWallpaper) {
                    Text(stringResource(R.string.wallpapers_use_system))
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 2.dp)
            ) {
                items(WallpaperSource.entries.filter { it != WallpaperSource.REDDIT }) { item ->
                    FilterChip(
                        selected = item == source,
                        onClick = { onSource(item) },
                        label = { Text(stringResource(item.titleRes)) }
                    )
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(WallpaperCategory.entries.toList()) { item ->
                    FilterChip(
                        selected = item == category,
                        onClick = { onCategory(item) },
                        label = { Text(stringResource(item.titleRes)) }
                    )
                }
            }
            when {
                loading && wallpapers.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }

                error != null && wallpapers.isEmpty() -> Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(error, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onRetry) { Text(stringResource(R.string.wallpapers_retry)) }
                }

                wallpapers.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.wallpapers_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(
                        count = wallpapers.size,
                        key = { index -> wallpapers[index].id }
                    ) { index ->
                        val wallpaper = wallpapers[index]
                        WallpaperThumb(
                            wallpaper = wallpaper,
                            loadThumb = loadThumb,
                            applying = applying,
                            onClick = { confirmApply = wallpaper }
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (loading) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else if (hasMore) {
                                TextButton(onClick = onLoadMore) { Text(stringResource(R.string.wallpapers_more)) }
                            }
                        }
                    }
                }
            }
            if (error != null && wallpapers.isNotEmpty()) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
    confirmApply?.let { w ->
        GlassDialog(
            onDismissRequest = { confirmApply = null },
            title = stringResource(R.string.wallpapers_apply_title),
            text = { Text(stringResource(R.string.wallpapers_apply_message)) },
            confirmButton = { TextButton(onClick = { confirmApply = null; onApply(w) }) { Text(stringResource(R.string.wallpapers_apply)) } },
            dismissButton = { TextButton(onClick = { confirmApply = null }) { Text(stringResource(R.string.wallpapers_cancel)) } }
        )
    }
}

@Composable
private fun WallpaperThumb(
    wallpaper: Wallpaper,
    loadThumb: suspend (Wallpaper) -> ImageBitmap?,
    applying: Boolean,
    onClick: () -> Unit
) {
    var thumb by remember(wallpaper.id) { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember(wallpaper.id) { mutableStateOf(false) }
    LaunchedEffect(wallpaper.id) {
        val result = runCatching { loadThumb(wallpaper) }.getOrNull()
        thumb = result
        failed = result == null
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.62f)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = !applying, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = thumb
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (failed) {
            Icon(
                Icons.Outlined.BrokenImage,
                contentDescription = stringResource(R.string.wallpapers_thumb_error),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        } else {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        }
    }
}
