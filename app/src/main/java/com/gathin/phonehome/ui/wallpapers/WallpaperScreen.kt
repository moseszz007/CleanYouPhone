package com.gathin.phonehome.ui.wallpapers

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.gathin.phonehome.R
import com.gathin.phonehome.data.wallpaper.Wallpaper
import com.gathin.phonehome.data.wallpaper.WallpaperCategory
import com.gathin.phonehome.data.wallpaper.WallpaperCrop
import com.gathin.phonehome.data.wallpaper.WallpaperCropSpec
import com.gathin.phonehome.data.wallpaper.WallpaperSource
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class WallpaperCropTarget(
    val wallpaper: Wallpaper? = null,
    val localUri: android.net.Uri? = null,
    val bitmap: ImageBitmap
)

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
    onApply: (Wallpaper, WallpaperCropSpec, Float) -> Unit,
    onApplyLocal: (android.net.Uri, WallpaperCropSpec, Float) -> Unit = { _, _, _ -> },
    onClear: () -> Unit,
    loadThumb: suspend (Wallpaper) -> ImageBitmap?,
    loadPreview: suspend (Wallpaper) -> ImageBitmap? = { null },
    loadLocalPreview: suspend (android.net.Uri) -> ImageBitmap? = { null }
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    val container = LocalWindowInfo.current.containerSize
    val aspect = if (container.width > 0 && container.height > 0) {
        container.width.toFloat() / container.height
    } else {
        0.5f
    }
    var cropTarget by remember { mutableStateOf<WallpaperCropTarget?>(null) }
    var previewLoading by remember { mutableStateOf(false) }
    val localPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                previewLoading = true
                val preview = runCatching { loadLocalPreview(uri) }.getOrNull()
                previewLoading = false
                if (preview != null) {
                    cropTarget = WallpaperCropTarget(localUri = uri, bitmap = preview)
                } else {
                    // No preview available: apply the image as before (uncropped).
                    onApplyLocal(uri, WallpaperCropSpec(), 0f)
                }
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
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
                    if (applying || previewLoading) {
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
                                applying = applying || previewLoading,
                                onClick = {
                                    scope.launch {
                                        previewLoading = true
                                        val preview = runCatching { loadPreview(wallpaper) }.getOrNull()
                                        previewLoading = false
                                        if (preview != null) {
                                            cropTarget = WallpaperCropTarget(wallpaper = wallpaper, bitmap = preview)
                                        }
                                    }
                                }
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
        cropTarget?.let { target ->
            WallpaperCropOverlay(
                bitmap = target.bitmap,
                aspect = aspect,
                applying = applying,
                onCancel = { cropTarget = null },
                onApply = { spec ->
                    cropTarget = null
                    val wallpaper = target.wallpaper
                    if (wallpaper != null) {
                        onApply(wallpaper, spec, aspect)
                    } else {
                        target.localUri?.let { uri -> onApplyLocal(uri, spec, aspect) }
                    }
                }
            )
        }
    }
}

@Composable
private fun WallpaperCropOverlay(
    bitmap: ImageBitmap,
    aspect: Float,
    applying: Boolean,
    onCancel: () -> Unit,
    onApply: (WallpaperCropSpec) -> Unit
) {
    var spec by remember(bitmap) { mutableStateOf(WallpaperCropSpec()) }
    BackHandler(onBack = onCancel)
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.wallpapers_back))
                }
                Text(
                    text = stringResource(R.string.wallpapers_crop_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { spec = WallpaperCropSpec() },
                    enabled = spec != WallpaperCropSpec()
                ) {
                    Text(stringResource(R.string.wallpapers_crop_reset))
                }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                // Fit the screen-aspect frame into the free space: width-limited on tall phones,
                // height-limited in landscape / split-window (fillMaxWidth + aspectRatio would overflow).
                val frameWidth = minOf(maxWidth, maxHeight * aspect)
                val frameHeight = frameWidth / aspect
                CropViewport(
                    bitmap = bitmap,
                    aspect = aspect,
                    spec = spec,
                    onSpec = { spec = WallpaperCrop.clamp(it, bitmap.width, bitmap.height, aspect) },
                    modifier = Modifier.size(frameWidth, frameHeight)
                )
            }
            Text(
                text = stringResource(R.string.wallpapers_crop_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
            )
            Button(
                onClick = { onApply(spec) },
                enabled = !applying,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Text(stringResource(R.string.wallpapers_apply))
            }
        }
    }
}

@Composable
private fun CropViewport(
    bitmap: ImageBitmap,
    aspect: Float,
    spec: WallpaperCropSpec,
    onSpec: (WallpaperCropSpec) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSpec = rememberUpdatedState(spec)
    val currentOnSpec = rememberUpdatedState(onSpec)
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .pointerInput(bitmap, aspect) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val s = currentSpec.value
                    val newZoom = (s.zoom * zoom).coerceIn(WallpaperCrop.MIN_ZOOM, WallpaperCrop.MAX_ZOOM)
                    val fw = WallpaperCrop.fractionWidth(bitmap.width, bitmap.height, aspect, s.zoom)
                    val fh = WallpaperCrop.fractionHeight(bitmap.width, bitmap.height, aspect, s.zoom)
                    val width = size.width.coerceAtLeast(1).toFloat()
                    val height = size.height.coerceAtLeast(1).toFloat()
                    val next = s.copy(
                        centerX = s.centerX - pan.x / width * fw,
                        centerY = s.centerY - pan.y / height * fh,
                        zoom = newZoom
                    )
                    currentOnSpec.value(WallpaperCrop.clamp(next, bitmap.width, bitmap.height, aspect))
                }
            }
    ) {
        val crop = WallpaperCrop.cropRect(bitmap.width, bitmap.height, aspect, spec)
        drawImage(
            image = bitmap,
            srcOffset = IntOffset(crop.left, crop.top),
            srcSize = IntSize(crop.width, crop.height),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.Medium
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
