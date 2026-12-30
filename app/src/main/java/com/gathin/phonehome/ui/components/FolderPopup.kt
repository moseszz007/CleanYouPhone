package com.gathin.phonehome.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gathin.phonehome.R
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.FolderData
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderPopup(
    folder: FolderData,
    apps: List<AppInfo>,
    onLaunch: (AppInfo) -> Unit,
    onRemove: (AppInfo) -> Unit,
    onDelete: () -> Unit,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit,
    availableApps: List<AppInfo> = emptyList(),
    onAdd: (AppInfo) -> Unit = {},
    onReorder: (List<String>) -> Unit = {},
    onToggleLarge: (Boolean) -> Unit = {}
) {
    var renaming by remember(folder.id) { mutableStateOf(false) }
    var confirmDelete by remember(folder.id) { mutableStateOf(false) }
    var draft by remember(folder.id) { mutableStateOf(folder.name) }
    var pickerOpen by remember(folder.id) { mutableStateOf(false) }
    var orderedApps by remember(folder.id) { mutableStateOf(apps) }
    var draggingPkg by remember(folder.id) { mutableStateOf<String?>(null) }
    var dragPos by remember(folder.id) { mutableStateOf(Offset.Zero) }
    var cardOrigin by remember(folder.id) { mutableStateOf(Offset.Zero) }
    var gridRect by remember(folder.id) { mutableStateOf<Rect?>(null) }
    var removeZoneRect by remember(folder.id) { mutableStateOf<Rect?>(null) }
    val bounds = remember(folder.id) { mutableStateMapOf<String, Rect>() }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val overlaySize = with(density) { 60.dp.toPx() }
    val overlayShadow = with(density) { 12.dp.toPx() }

    LaunchedEffect(apps) {
        if (draggingPkg == null) orderedApps = apps
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .dialogBlur()
                .fillMaxSize()
                .background(Color(0x9910141C))
                .statusBarsPadding()
                .navigationBarsPadding()
                .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) }
                .onGloballyPositioned { cardOrigin = it.boundsInRoot().topLeft }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // Clean full-screen header: folder name + pencil (rename), no extra captions/buttons.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Swallow taps on the header (empty spaces around title/buttons) so they
                        // don't close the folder.
                        .pointerInput(Unit) { detectTapGestures { } },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.size(44.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = folder.name,
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IconButton(
                            onClick = {
                                draft = folder.name
                                renaming = true
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.folder_rename),
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.dialog_close),
                            tint = Color.White
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                if (pickerOpen) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (availableApps.isEmpty()) {
                            Text(
                                text = stringResource(R.string.folder_picker_no_apps),
                                color = Color(0xFFB0B7C0),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        } else {
                            val pickerApps = availableApps.distinctBy { it.packageName }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 520.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                pickerApps.chunked(4).forEach { rowApps ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowApps.forEach { app ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable(role = Role.Button) {
                                                        onAdd(app)
                                                        pickerOpen = false
                                                    }
                                                    .semantics { contentDescription = app.label }
                                            ) {
                                                FolderAppCell(app = app, modifier = Modifier.fillMaxWidth())
                                            }
                                        }
                                        repeat(4 - rowApps.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        IconButton(onClick = { pickerOpen = false }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.settings_cancel),
                                tint = Color.White
                            )
                        }
                    }
                } else {
                    if (orderedApps.isEmpty()) {
                        Text(
                            text = stringResource(R.string.folder_empty),
                            color = Color(0xFFB0B7C0),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 16.dp)
                                .onGloballyPositioned { gridRect = it.boundsInRoot() },
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            orderedApps.chunked(4).forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                rowApps.forEach { app ->
                                val pkg = app.packageName
                                DisposableEffect(pkg) {
                                    onDispose { bounds.remove(pkg) }
                                }
                                val gestureModifier = Modifier.pointerInput(pkg) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()
                                        val pointerId = down.id
                                        val cellRect = bounds[pkg] ?: return@awaitEachGesture
                                        val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                        val slop = viewConfiguration.touchSlop
                                        var totalMove = 0f
                                        val early = withTimeoutOrNull(longPressTimeout) {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == pointerId }
                                                if (change == null || !change.pressed) return@withTimeoutOrNull "up"
                                                if (change.isConsumed) return@withTimeoutOrNull "cancel"
                                                totalMove += (change.position - change.previousPosition).getDistance()
                                                if (totalMove > slop) return@withTimeoutOrNull "move"
                                            }
                                            @Suppress("UNREACHABLE_CODE") "cancel"
                                        }
                                        when (early) {
                                            "up" -> {
                                                onLaunch(app)
                                                return@awaitEachGesture
                                            }
                                            "move", "cancel" -> return@awaitEachGesture
                                        }
                                        val pressedChange = currentEvent.changes.firstOrNull { it.id == pointerId }
                                        if (pressedChange == null || !pressedChange.pressed) return@awaitEachGesture
                                        var pointerRoot = cellRect.topLeft + pressedChange.position
                                        var moved = false
                                        var movedDistance = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        draggingPkg = pkg
                                        dragPos = pointerRoot
                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                                if (!change.pressed) {
                                                    change.consume()
                                                    break
                                                }
                                                val delta = change.position - change.previousPosition
                                                change.consume()
                                                if (delta != Offset.Zero) {
                                                    movedDistance += delta.getDistance()
                                                    if (movedDistance > slop) moved = true
                                                    pointerRoot += delta
                                                    dragPos = pointerRoot
                                                }
                                            }
                                            if (!moved) {
                                                onRemove(app)
                                                orderedApps = orderedApps.filterNot { it.packageName == pkg }
                                            } else {
                                                val zone = removeZoneRect
                                                val gRect = gridRect
                                                val inGrid = gRect?.contains(pointerRoot) == true
                                                if (zone?.contains(pointerRoot) == true || !inGrid) {
                                                    onRemove(app)
                                                    orderedApps = orderedApps.filterNot { it.packageName == pkg }
                                                } else {
                                                    val target = orderedApps.firstOrNull {
                                                        it.packageName != pkg && bounds[it.packageName]?.contains(pointerRoot) == true
                                                    }
                                                    if (target != null) {
                                                        val from = orderedApps.indexOfFirst { it.packageName == pkg }
                                                        val to = orderedApps.indexOfFirst { it.packageName == target.packageName }
                                                        if (from >= 0 && to >= 0 && from != to) {
                                                            val updated = orderedApps.toMutableList()
                                                            updated.add(to, updated.removeAt(from))
                                                            orderedApps = updated
                                                            onReorder(updated.map { it.packageName })
                                                        }
                                                    }
                                                }
                                            }
                                        } finally {
                                            draggingPkg = null
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .onGloballyPositioned { bounds[pkg] = it.boundsInRoot() }
                                        .then(gestureModifier)
                                        .graphicsLayer { alpha = if (draggingPkg == pkg) 0.3f else 1f }
                                        .semantics { contentDescription = app.label }
                                ) {
                                    FolderAppCell(app = app, modifier = Modifier.fillMaxWidth())
                                }
                                } // rowApps.forEach
                                repeat(4 - rowApps.size) { Spacer(Modifier.weight(1f)) }
                                } // Row
                            } // chunked
                        }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    // Icon-only bottom bar: add, toggle large/small folder, delete.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { pickerOpen = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = stringResource(R.string.folder_add_app),
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = { onToggleLarge(!folder.large) }) {
                            Icon(
                                imageVector = Icons.Outlined.GridView,
                                contentDescription = stringResource(
                                    if (folder.large) R.string.folder_view_icon else R.string.folder_view_tile
                                ),
                                tint = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.folder_delete),
                                tint = Color(0xFFFF8A80)
                            )
                        }
                    }
                }
            }
            if (draggingPkg != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .zIndex(4f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xF2D64545))
                        .onGloballyPositioned { removeZoneRect = it.boundsInRoot() }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.folder_remove_zone),
                        color = Color.White,
                        fontSize = 13.sp
                    )
                }
            }
            val draggedApp = draggingPkg?.let { pkg -> orderedApps.firstOrNull { it.packageName == pkg } }
            if (draggedApp != null) {
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (dragPos.x - cardOrigin.x - overlaySize / 2f).roundToInt(),
                                (dragPos.y - cardOrigin.y - overlaySize / 2f).roundToInt()
                            )
                        }
                        .size(60.dp)
                        .zIndex(5f)
                        .graphicsLayer {
                            scaleX = 1.1f
                            scaleY = 1.1f
                            shadowElevation = overlayShadow
                            shape = RoundedCornerShape(16.dp)
                            clip = false
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon(
                        app = draggedApp,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
            }
        }
    }

    if (renaming) {
        GlassDialog(
            onDismissRequest = { renaming = false },
            title = stringResource(R.string.folder_name_title),
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(24) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.folder_name_label)) }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRename(draft.trim())
                        renaming = false
                    },
                    enabled = draft.trim().isNotEmpty()
                ) {
                    Text(stringResource(R.string.settings_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { renaming = false }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            }
        )
    }

    if (confirmDelete) {
        GlassDialog(
            onDismissRequest = { confirmDelete = false },
            title = stringResource(R.string.folder_delete_confirm_title),
            text = { Text(stringResource(R.string.folder_delete_confirm_message, folder.name)) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(stringResource(R.string.folder_delete_action)) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.settings_cancel)) } }
        )
    }
}

@Composable
private fun FolderAppCell(
    app: AppInfo,
    modifier: Modifier = Modifier
) {
    val iconScale = LocalIconScale.current
    val labelScale = LocalLabelScale.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(
            app = app,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size((50 * iconScale).dp)
                .clip(iconShapeFor(LocalIconShape.current, (50 * iconScale).dp))
        )
        Text(
            text = app.label,
            color = Color.White,
            maxLines = if (LocalTwoLineLabels.current) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = (11 * labelScale).sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(top = 5.dp)
        )
    }
}
