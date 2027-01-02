package com.gathin.phonehome.ui.components

import com.gathin.phonehome.ui.theme.SheetInkDim
import com.gathin.phonehome.ui.theme.DangerRedDim
import com.gathin.phonehome.ui.theme.FolderGlassScrimBottom
import com.gathin.phonehome.ui.theme.FolderGlassScrimTop
import com.gathin.phonehome.ui.theme.ErrorSoft
import com.gathin.phonehome.ui.theme.MutedOnGlass
import com.gathin.phonehome.ui.theme.SheetInk
import android.content.Context
import android.os.Build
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.edit
import com.gathin.phonehome.R
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.FolderData
import kotlinx.coroutines.delay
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
    onToggleLarge: (Boolean) -> Unit = {},
    columnsSetting: Int = 0
) {
    var renaming by remember(folder.id) { mutableStateOf(false) }
    var confirmDelete by remember(folder.id) { mutableStateOf(false) }
    var draft by remember(folder.id) { mutableStateOf(folder.name) }
    var pickerOpen by remember(folder.id) { mutableStateOf(false) }
    var pickerQuery by remember(folder.id) { mutableStateOf("") }
    var removedUndoLabel by remember(folder.id) { mutableStateOf<String?>(null) }
    val undoAction = LocalUndoAction.current
    var orderedApps by remember(folder.id) { mutableStateOf(apps) }
    var draggingPkg by remember(folder.id) { mutableStateOf<String?>(null) }
    var dragPos by remember(folder.id) { mutableStateOf(Offset.Zero) }
    var cardOrigin by remember(folder.id) { mutableStateOf(Offset.Zero) }
    var gridRect by remember(folder.id) { mutableStateOf<Rect?>(null) }
    var removeZoneRect by remember(folder.id) { mutableStateOf<Rect?>(null) }
    val bounds = remember(folder.id) { mutableStateMapOf<String, Rect>() }
    val haptic = LocalHapticFeedback.current
    val renameFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(renaming) {
        if (renaming) {
            delay(180)
            runCatching { renameFocus.requestFocus() }
            keyboard?.show()
        }
    }
    val density = LocalDensity.current
    val overlaySize = with(density) { 60.dp.toPx() }
    val overlayShadow = with(density) { 12.dp.toPx() }
    val swipeDismissPx = with(density) { 90.dp.toPx() }
    val tapSlopPx = with(density) { 24.dp.toPx() }
    val context = LocalContext.current
    val hintPrefs = remember { context.getSharedPreferences("home_hints", Context.MODE_PRIVATE) }
    var showCloseHint by remember(folder.id) {
        mutableStateOf(!hintPrefs.getBoolean("folder_close_hint_seen", false))
    }
    LaunchedEffect(showCloseHint) {
        if (showCloseHint) {
            hintPrefs.edit { putBoolean("folder_close_hint_seen", true) }
            delay(4500)
            showCloseHint = false
        }
    }

    LaunchedEffect(apps) {
        if (draggingPkg == null) orderedApps = apps
    }
    LaunchedEffect(removedUndoLabel) {
        if (removedUndoLabel != null) {
            delay(4000)
            removedUndoLabel = null
        }
    }

    // Enter like the glass it is: fade in from 0.96 scale (never scale(0)), 200 ms strong ease-out.
    // Only the launcher's effects path animates; with effects off the folder appears instantly.
    val motionEffects = LocalEffectsEnabled.current
    var folderAppeared by remember { mutableStateOf(!motionEffects) }
    val folderEnterAlpha by animateFloatAsState(
        targetValue = if (folderAppeared) 1f else 0f,
        animationSpec = tween(durationMillis = com.gathin.phonehome.ui.theme.Motion.BaseMs, easing = FastOutSlowInEasing),
        label = "folderEnterAlpha"
    )
    val folderEnterScale by animateFloatAsState(
        targetValue = if (folderAppeared) 1f else com.gathin.phonehome.ui.theme.Motion.EnterScale,
        animationSpec = tween(durationMillis = com.gathin.phonehome.ui.theme.Motion.BaseMs, easing = FastOutSlowInEasing),
        label = "folderEnterScale"
    )
    LaunchedEffect(Unit) { folderAppeared = true }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .dialogBlur()
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .pointerInput(Unit) {
                    // Empty background: tap or swipe down closes the folder. Gestures inside the
                    // grid/header/buttons consume their down/move so they never trigger this.
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        var totalY = 0f
                        var cancelled = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (!cancelled && totalY > -tapSlopPx) onDismiss()
                                break
                            }
                            totalY += change.position.y - change.previousPosition.y
                            if (change.isConsumed) cancelled = true
                            if (!cancelled && totalY > swipeDismissPx) {
                                onDismiss()
                                cancelled = true
                                break
                            }
                        }
                    }
                }
                .onGloballyPositioned { cardOrigin = it.boundsInRoot().topLeft }
        ) {
            FolderPopupBackground()
            // The opened folder is a frosted glass panel: header (name + app count), a centred
            // icon grid and a tidy action footer — instead of bare icons floating over the home.
            val panelEffects = LocalEffectsEnabled.current
            val panelGlass = panelEffects && LocalGlassEffect.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val widePanel = maxWidth >= 600.dp
                    val gridColumns = when (columnsSetting) {
                        3, 4 -> columnsSetting
                        else -> if (widePanel) 4 else 3
                    }
                    val panelWidth = if (widePanel) 460.dp else (maxWidth - 8.dp).coerceAtMost(400.dp)
                    val panelMaxHeight = (maxHeight - 8.dp).coerceAtLeast(220.dp)
                    val cellWidth = if (widePanel) 96.dp else 88.dp
                    Column(
                        modifier = Modifier
                            .width(panelWidth)
                            .heightIn(max = panelMaxHeight)
                            .graphicsLayer {
                                if (motionEffects) {
                                    alpha = folderEnterAlpha
                                    scaleX = folderEnterScale
                                    scaleY = folderEnterScale
                                }
                            }
                            .clip(RoundedCornerShape(28.dp))
                            .then(
                                if (panelGlass) {
                                    Modifier.iosGlassSurface(cornerRadius = 28.dp)
                                } else {
                                    Modifier.background(SheetInk)
                                }
                            )
                            .pointerInput(Unit) { detectTapGestures { } }
                            .padding(top = 12.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (pickerOpen) {
                            FolderNameRow(name = folder.name, showRename = false, onRename = {})
                            Spacer(Modifier.height(8.dp))
                            FolderSearchField(
                                query = pickerQuery,
                                onQueryChange = { pickerQuery = it.take(40) },
                                placeholder = stringResource(R.string.drawer_search_placeholder)
                            )
                            Spacer(Modifier.height(8.dp))
                            val queryNorm = pickerQuery.trim()
                            val pickerApps = availableApps
                                .distinctBy { it.packageName }
                                .filter { queryNorm.isEmpty() || it.label.contains(queryNorm, ignoreCase = true) }
                            if (availableApps.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.folder_picker_no_apps),
                                    color = MutedOnGlass,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(vertical = 24.dp)
                                )
                            } else if (pickerApps.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.folder_picker_nothing_found),
                                    color = MutedOnGlass,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(vertical = 24.dp)
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f, fill = false)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    pickerApps.chunked(gridColumns).forEach { rowApps ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                                        ) {
                                            rowApps.forEach { app ->
                                                Box(
                                                    modifier = Modifier
                                                        .width(cellWidth)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .clickable(role = Role.Button) {
                                                            onAdd(app)
                                                            pickerOpen = false
                                                            pickerQuery = ""
                                                        }
                                                        .semantics { contentDescription = app.label }
                                                ) {
                                                    FolderAppCell(app = app, modifier = Modifier.fillMaxWidth())
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            FolderPanelDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(Unit) { detectTapGestures { } },
                                horizontalArrangement = Arrangement.Center
                            ) {
                                IconButton(onClick = { pickerOpen = false; pickerQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = stringResource(R.string.settings_cancel),
                                        tint = Color.White
                                    )
                                }
                            }
                        } else {
                            FolderNameRow(
                                name = folder.name,
                                showRename = true,
                                onRename = {
                                    draft = folder.name
                                    renaming = true
                                }
                            )
                            if (orderedApps.isNotEmpty()) {
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.folder_apps_count,
                                        orderedApps.size,
                                        orderedApps.size
                                    ),
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            if (showCloseHint) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.folder_close_hint),
                                    color = Color.White.copy(alpha = 0.70f),
                                    style = MaterialTheme.typography.labelSmall,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            if (orderedApps.isEmpty()) {
                                Column(
                                    modifier = Modifier.padding(vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = stringResource(R.string.folder_empty),
                                        color = MutedOnGlass,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    TextButton(onClick = { pickerQuery = ""; pickerOpen = true }) {
                                        Text(stringResource(R.string.folder_add_app))
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f, fill = false)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .onGloballyPositioned { gridRect = it.boundsInRoot() },
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    orderedApps.chunked(gridColumns).forEach { rowApps ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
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
                                                            if (moved) {
                                                                val zone = removeZoneRect
                                                                val gRect = gridRect
                                                                val inGrid = gRect?.contains(pointerRoot) == true
                                                                if (zone?.contains(pointerRoot) == true || !inGrid) {
                                                                    onRemove(app)
                                                                    orderedApps = orderedApps.filterNot { it.packageName == pkg }
                                                                    removedUndoLabel = app.label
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
                                                        .width(cellWidth)
                                                        .onGloballyPositioned { bounds[pkg] = it.boundsInRoot() }
                                                        .then(gestureModifier)
                                                        .graphicsLayer { alpha = if (draggingPkg == pkg) 0.3f else 1f }
                                                        .semantics { contentDescription = app.label }
                                                ) {
                                                    FolderAppCell(app = app, modifier = Modifier.fillMaxWidth())
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            FolderPanelDivider()
                            // Icon-only bottom bar: add, toggle large/small folder, delete.
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(Unit) { detectTapGestures { } },
                                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { pickerQuery = ""; pickerOpen = true }) {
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
                                IconButton(onClick = {
                                    val collator = java.text.Collator.getInstance(java.util.Locale.getDefault()).apply {
                                        strength = java.text.Collator.PRIMARY
                                    }
                                    val sorted = orderedApps.sortedWith { a, b -> collator.compare(a.label, b.label) }
                                    orderedApps = sorted
                                    onReorder(sorted.map { it.packageName })
                                }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                                        contentDescription = stringResource(R.string.folder_sort),
                                        tint = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                                IconButton(onClick = { confirmDelete = true }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.folder_delete),
                                        tint = ErrorSoft
                                    )
                                }
                            }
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
                        .background(DangerRedDim)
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
            // Undo banner inside the full-screen folder (the root snackbar is hidden behind the
            // dialog window, so removals need their own visible Undo here).
            val removedLabel = removedUndoLabel
            if (removedLabel != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 112.dp)
                        .zIndex(6f)
                        .clip(RoundedCornerShape(50))
                        .background(SheetInkDim)
                        .pointerInput(Unit) { detectTapGestures { } }
                        .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.folder_removed_undo, removedLabel),
                        color = Color.White,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    TextButton(onClick = {
                        undoAction?.invoke()
                        removedUndoLabel = null
                    }) {
                        Text(
                            text = stringResource(R.string.undo_action),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp
                        )
                    }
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
                    label = { Text(stringResource(R.string.folder_name_label)) },
                    modifier = Modifier.focusRequester(renameFocus)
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

/**
 * Folder name shown directly above the icons (not pinned to the screen top) with a small pencil
 * rename button. Taps on the title row are swallowed so they don't close the folder.
 */
@Composable
private fun FolderNameRow(
    name: String,
    showRename: Boolean,
    onRename: () -> Unit
) {
    Row(
        modifier = Modifier.pointerInput(Unit) { detectTapGestures { } },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = name,
            color = Color.White,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 240.dp)
        )
        if (showRename) {
            IconButton(
                onClick = onRename,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.folder_rename),
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun FolderSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String
) {
    Row(
        modifier = Modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.10f))
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 14.sp,
                    maxLines = 1
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.drawer_clear_search),
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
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
            fontSize = (12 * labelScale).sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(top = 5.dp)
        )
    }
}
@Composable
private fun FolderPanelDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp)
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.10f))
    )
}

/**
 * Frosted backdrop for the opened folder. With a readable wallpaper the app paints its blurred
 * copy (same bitmap as the app drawer) under a light glass scrim; otherwise on Android 12+ the
 * dialog window itself is blurred by the compositor (`dialogBlur`) and the lighter scrim lets
 * the blurred home show through with a soft top sheen. When the firmware disables cross-window
 * blur and no app-blurred wallpaper is available, the flat dark sheet is used. Flat dark sheet
 * when glass is off.
 */
@Composable
private fun FolderPopupBackground() {
    val effects = LocalEffectsEnabled.current
    val glassOn = effects && LocalGlassEffect.current
    val backdrop = LocalGlassBackdrop.current
    val image = backdrop.image
    val scrim = Brush.verticalGradient(listOf(FolderGlassScrimTop, FolderGlassScrimBottom))
    if (glassOn && backdrop.enabled && image != null) {
        Image(
            bitmap = image,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.Medium
        )
        Box(modifier = Modifier.fillMaxSize().background(scrim))
    } else if (glassOn && Build.VERSION.SDK_INT >= 31 && backdrop.windowBlur) {
        // The dialog window is blurred behind by the compositor (dialogBlur): only the light scrim.
        Box(modifier = Modifier.fillMaxSize().background(scrim))
    } else {
        Box(modifier = Modifier.fillMaxSize().background(SheetInk))
    }
    if (glassOn) {
        // Soft light from above, like the liquid glass cards.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.White.copy(alpha = 0.10f),
                            0.28f to Color.Transparent,
                            1f to Color.White.copy(alpha = 0.03f)
                        )
                    )
                )
        )
    }
}
