package com.gathin.phonehome.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.gathin.phonehome.R
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.data.model.HomeItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeGrid(
    items: List<HomeItem>,
    allApps: List<AppInfo>,
    columns: Int,
    rows: Int = 2,
    showLabels: Boolean = true,
    reorderMode: Boolean = false,
    editingLocked: Boolean = false,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect?) -> Unit,
    onRemove: (AppInfo) -> Unit,
    onOpenFolder: (FolderData) -> Unit,
    onDeleteFolder: (FolderData) -> Unit,
    onReorder: (List<String>) -> Unit,
    onDoneReorder: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    dockDropRect: Rect? = null,
    onDockHover: (Boolean) -> Unit = {},
    onDropToDock: (AppInfo, Int?) -> Unit = { _, _ -> },
    onDropToFolder: (FolderData, AppInfo) -> Unit = { _, _ -> },
    onCombineToFolder: (AppInfo, AppInfo) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    if (items.isEmpty() && !reorderMode) {
        Text(
            text = stringResource(R.string.home_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }
    var order by remember { mutableStateOf(items) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragActive by remember { mutableStateOf(false) }
    var hoverFolderKey by remember { mutableStateOf<String?>(null) }
    var combineKey by remember { mutableStateOf<String?>(null) }
    var combineArmed by remember { mutableStateOf(false) }
    LaunchedEffect(items, reorderMode) {
        if (!reorderMode && draggingKey == null) order = items
    }
    val gridState = rememberLazyGridState()
    // Plain map: reads/writes happen only from layout/gesture callbacks, no snapshot invalidation.
    val bounds = remember { HashMap<String, Rect>() }
    var draggingItem by remember { mutableStateOf<HomeItem?>(null) }
    var containerOrigin by remember { mutableStateOf(Offset.Zero) }
    var dragLocal by remember { mutableStateOf(Offset.Zero) }
    var deleteTargetRect by remember { mutableStateOf<Rect?>(null) }
    var cellHeightPx by remember { mutableStateOf(0f) }
    var itemGestureActive by remember { mutableStateOf(false) }
    val dockRect by rememberUpdatedState(dockDropRect)
    val hoverToDock by rememberUpdatedState(onDockHover)
    val dropToDock by rememberUpdatedState(onDropToDock)
    val dropToFolder by rememberUpdatedState(onDropToFolder)
    val combineToFolder by rememberUpdatedState(onCombineToFolder)
    val reorderNow by rememberUpdatedState(reorderMode)
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val overlaySize = with(density) { 80.dp.toPx() }
    val spacingPx = with(density) { 8.dp.toPx() }

    val swipeUp by rememberUpdatedState(onSwipeUp)
    val swipeDown by rememberUpdatedState(onSwipeDown)
    val swipeThresholdPx = with(density) { 20.dp.toPx() }
    val swipeConnection = remember(density) {
        var accumulated = 0f
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.Drag || draggingKey != null) return Offset.Zero
                if (itemGestureActive || reorderNow) return Offset.Zero
                if (available.y < 0f && !gridState.canScrollForward) {
                    accumulated += available.y
                    if (accumulated < -swipeThresholdPx) {
                        accumulated = 0f
                        swipeUp()
                    }
                    return Offset(0f, available.y)
                }
                if (available.y > 0f && !gridState.canScrollBackward) {
                    accumulated += available.y
                    if (accumulated > swipeThresholdPx) {
                        accumulated = 0f
                        swipeDown()
                    }
                    return Offset(0f, available.y)
                }
                accumulated = 0f
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                accumulated = 0f
                return Velocity.Zero
            }
        }
    }

    fun clearDragState() {
        hoverToDock(false)
        dragActive = false
        draggingKey = null
        draggingItem = null
        deleteTargetRect = null
        itemGestureActive = false
        hoverFolderKey = null
        combineKey = null
        combineArmed = false
    }

    LaunchedEffect(combineKey, draggingKey) {
        val key = combineKey
        if (key != null && draggingKey != null) {
            delay(600L)
            if (combineKey == key && draggingKey != null) {
                combineArmed = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    fun targetAt(itemKey: String, pointerRoot: Offset): String? = order.firstOrNull { other ->
        other.key != itemKey && bounds[other.key]?.contains(pointerRoot) == true
    }?.key

    fun updateHover(item: HomeItem, pointerRoot: Offset) {
        if (item !is HomeItem.App) return
        val target = targetAt(item.key, pointerRoot)?.let { key -> order.firstOrNull { it.key == key } }
        val folderKey = if (target is HomeItem.Folder) target.key else null
        if (folderKey != hoverFolderKey) hoverFolderKey = folderKey
        val appKey = if (target is HomeItem.App) target.key else null
        if (appKey != combineKey) {
            combineKey = appKey
            combineArmed = false
        }
    }

    fun commitReorder(itemKey: String, targetKey: String?) {
        if (targetKey == null) return
        val from = order.indexOfFirst { it.key == itemKey }
        val to = order.indexOfFirst { it.key == targetKey }
        if (from >= 0 && to >= 0 && from != to) {
            val updated = order.toMutableList()
            updated.add(to, updated.removeAt(from))
            order = updated
            onReorder(updated.map { it.token })
        }
    }

    fun removeFromHome(item: HomeItem) {
        val updated = order.filterNot { it.key == item.key }
        order = updated
        onReorder(updated.map { it.token })
        when (item) {
            is HomeItem.App -> onRemove(item.app)
            is HomeItem.Folder -> onDeleteFolder(item.folder)
            is HomeItem.Gap -> Unit
        }
    }

    fun slotAt(pointerRoot: Offset): Int? {
        val limit = minOf(order.size, columns * rows)
        val anchorIndex = (0 until limit).firstOrNull { bounds[order[it].key] != null } ?: return null
        val anchor = bounds[order[anchorIndex].key] ?: return null
        var colStep = 0f
        var rowStep = 0f
        for (i in 0 until limit) {
            val rect = bounds[order[i].key] ?: continue
            if (colStep <= 0f && abs(rect.top - anchor.top) < 1f && abs(rect.left - anchor.left) > 1f) {
                colStep = abs(rect.left - anchor.left)
            }
            if (rowStep <= 0f && abs(rect.left - anchor.left) < 1f && abs(rect.top - anchor.top) > 1f) {
                rowStep = abs(rect.top - anchor.top)
            }
            if (colStep > 0f && rowStep > 0f) break
        }
        if (colStep <= 0f) colStep = anchor.width + spacingPx
        if (rowStep <= 0f) rowStep = anchor.height + spacingPx
        val anchorCol = anchorIndex % columns
        val anchorRow = anchorIndex / columns
        val centerX = anchor.left + anchor.width / 2f
        val centerY = anchor.top + anchor.height / 2f
        val col = ((pointerRoot.x - centerX) / colStep).roundToInt() + anchorCol
        val row = ((pointerRoot.y - centerY) / rowStep).roundToInt() + anchorRow
        if (row < 0) return null
        if (row >= rows) return rows * columns
        return row * columns + col.coerceIn(0, columns - 1)
    }

    fun moveToSlot(item: HomeItem, slot: Int?) {
        if (slot == null) return
        val from = order.indexOfFirst { it.key == item.key }
        if (from < 0) return
        val list = order.toMutableList()
        list.removeAt(from)
        val target = slot.coerceIn(0, list.size)
        if (target == from) return
        list.add(target, item)
        order = list
        onReorder(list.map { it.token })
    }

    fun fillGap(item: HomeItem, gap: HomeItem.Gap) {
        val from = order.indexOfFirst { it.key == item.key }
        if (from < 0) return
        val list = order.toMutableList()
        list.removeAt(from)
        val idx = list.indexOfFirst { it.key == gap.key }
        if (idx < 0) return
        list[idx] = item
        order = list
        onReorder(list.map { it.token })
    }

    fun finishDrop(item: HomeItem, pointerRoot: Offset, overDock: Boolean, deleteRect: Rect?, combined: Boolean) {
        val targetKey = targetAt(item.key, pointerRoot)
        val target = targetKey?.let { key -> order.firstOrNull { it.key == key } }
        val aboveGrid = pointerRoot.y < containerOrigin.y
        val droppedOnDelete = targetKey == null &&
            (deleteRect?.contains(pointerRoot) == true || aboveGrid)
        val dockSlot = dockRect?.let { rect ->
            if (rect.width > 0f) {
                (((pointerRoot.x - rect.left) / (rect.width / 4f)).toInt()).coerceIn(0, 3)
            } else {
                0
            }
        } ?: 0
        when {
            overDock && item is HomeItem.App -> {
                val updated = order.filterNot { it.key == item.key }
                order = updated
                onReorder(updated.map { it.token })
                dropToDock(item.app, dockSlot)
            }
            droppedOnDelete -> removeFromHome(item)
            target is HomeItem.Folder && item is HomeItem.App -> {
                val updated = order.filterNot { it.key == item.key }
                order = updated
                dropToFolder(target.folder, item.app)
            }
            combined && combineKey == targetKey && target is HomeItem.App && item is HomeItem.App -> {
                val updated = order.filterNot { it.key == item.key }
                order = updated
                combineToFolder(target.app, item.app)
            }
            target is HomeItem.Gap -> fillGap(item, target)
            target != null -> commitReorder(item.key, target.key)
            else -> moveToSlot(item, slotAt(pointerRoot))
        }
    }

    Box(
        modifier = modifier.onGloballyPositioned {
            containerOrigin = it.boundsInRoot().topLeft
        }
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(swipeConnection),
            contentPadding = PaddingValues(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            userScrollEnabled = !reorderMode
        ) {
            if (reorderMode) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.home_drag_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDoneReorder) { Text(stringResource(R.string.settings_done)) }
                    }
                }
            }
            items(order.take(columns * rows), key = { it.key }) { item ->
                if (item is HomeItem.Gap) {
                    Box(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .height(
                                if (cellHeightPx > 0f) with(density) { cellHeightPx.toDp() }
                                else if (showLabels) 89.dp else 68.dp
                            )
                            .onGloballyPositioned { bounds[item.key] = it.boundsInRoot() }
                    )
                    DisposableEffect(item.key) {
                        onDispose { bounds.remove(item.key) }
                    }
                } else {
                    DisposableEffect(item.key) {
                        onDispose {
                            bounds.remove(item.key)
                            if (draggingKey == item.key) {
                                clearDragState()
                            }
                        }
                    }
                    val folderDescription = if (item is HomeItem.Folder) {
                        stringResource(R.string.home_folder_description, item.folder.name)
                    } else ""
                    val gestureModifier = when {
                        reorderMode -> Modifier.pointerInput(item.key, reorderMode) {
                            var startPointerRoot = Offset.Zero
                            var pointerRoot = Offset.Zero
                            var dragBase = Offset.Zero
                            var lastOverDock = false
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    val rect = bounds[item.key] ?: return@detectDragGestures
                                    startPointerRoot = rect.topLeft + startOffset
                                    pointerRoot = startPointerRoot
                                    dragBase = rect.topLeft - containerOrigin + Offset(
                                        (rect.width - overlaySize) / 2f,
                                        (rect.height - overlaySize) / 2f
                                    )
                                    dragLocal = dragBase
                                    lastOverDock = false
                                    itemGestureActive = true
                                    dragActive = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    draggingKey = item.key
                                    draggingItem = item
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    pointerRoot += dragAmount
                                    dragLocal = dragBase + (pointerRoot - startPointerRoot)
                                    val overDock = item is HomeItem.App &&
                                        dockRect?.contains(pointerRoot) == true
                                    if (overDock != lastOverDock) {
                                        lastOverDock = overDock
                                        hoverToDock(overDock)
                                    }
                                    updateHover(item, pointerRoot)
                                },
                                onDragEnd = {
                                    val overDock = item is HomeItem.App &&
                                        dockRect?.contains(pointerRoot) == true
                                    val deleteRect = deleteTargetRect
                                    val finalPointer = pointerRoot
                                    finishDrop(item, finalPointer, overDock, deleteRect, false)
                                    clearDragState()
                                },
                                onDragCancel = {
                                    clearDragState()
                                }
                            )
                        }
                        editingLocked -> Modifier.pointerInput(item.key) {
                            detectTapGestures {
                                when (item) {
                                    is HomeItem.App -> onLaunch(item.app)
                                    is HomeItem.Folder -> onOpenFolder(item.folder)
                                    is HomeItem.Gap -> Unit
                                }
                            }
                        }
                        else -> Modifier.pointerInput(item.key, reorderMode, editingLocked) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val pointerId = down.id
                                val rect = bounds[item.key] ?: return@awaitEachGesture
                                val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                val slop = viewConfiguration.touchSlop
                                var totalMove = 0f
                                var moved = false
                                var completed = false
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
                                        when (item) {
                                            is HomeItem.App -> onLaunch(item.app)
                                            is HomeItem.Folder -> onOpenFolder(item.folder)
                                            is HomeItem.Gap -> Unit
                                        }
                                        return@awaitEachGesture
                                    }
                                    "move", "cancel" -> return@awaitEachGesture
                                }
                                val pressedChange = currentEvent.changes.firstOrNull { it.id == pointerId }
                                if (pressedChange == null || !pressedChange.pressed) return@awaitEachGesture
                                val startPointerRoot = rect.topLeft + pressedChange.position
                                var pointerRoot = startPointerRoot
                                val dragBase = rect.topLeft - containerOrigin + Offset(
                                    (rect.width - overlaySize) / 2f,
                                    (rect.height - overlaySize) / 2f
                                )
                                var lastOverDock = false
                                var movedDistance = 0f
                                itemGestureActive = true
                                dragActive = false
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                draggingKey = item.key
                                draggingItem = item
                                dragLocal = dragBase
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        if (!change.pressed) {
                                            change.consume()
                                            completed = true
                                            break
                                        }
                                        val delta = change.position - change.previousPosition
                                        change.consume()
                                        if (delta != Offset.Zero) {
                                            movedDistance += delta.getDistance()
                                            if (movedDistance > slop) {
                                                moved = true
                                                if (!dragActive) dragActive = true
                                            }
                                            pointerRoot += delta
                                            dragLocal = dragBase + (pointerRoot - startPointerRoot)
                                            val overDock = item is HomeItem.App &&
                                                dockRect?.contains(pointerRoot) == true
                                            if (overDock != lastOverDock) {
                                                lastOverDock = overDock
                                                hoverToDock(overDock)
                                            }
                                            updateHover(item, pointerRoot)
                                        }
                                    }
                                    if (completed) {
                                        if (moved) {
                                            val overDock = item is HomeItem.App &&
                                                dockRect?.contains(pointerRoot) == true
                                            val deleteRect = deleteTargetRect
                                            finishDrop(item, pointerRoot, overDock, deleteRect, combineArmed)
                                        } else {
                                            when (item) {
                                                is HomeItem.App ->
                                                    onLongPress(item.app, bounds[item.key])
                                                is HomeItem.Folder -> onOpenFolder(item.folder)
                                                is HomeItem.Gap -> Unit
                                            }
                                        }
                                    }
                                } finally {
                                    if (draggingKey == item.key) clearDragState()
                                }
                            }
                        }
                    }
                    val tileModifier = Modifier
                        .animateItem()
                        .onGloballyPositioned {
                            bounds[item.key] = it.boundsInRoot()
                            if (cellHeightPx == 0f) cellHeightPx = it.size.height.toFloat()
                        }
                        .then(gestureModifier)
                        .semantics {
                            when (item) {
                                is HomeItem.App -> {
                                    contentDescription = item.app.label
                                    onClick { onLaunch(item.app); true }
                                    onLongClick { onLongPress(item.app, bounds[item.key]); true }
                                }
                                is HomeItem.Folder -> {
                                    contentDescription = folderDescription
                                    onClick { onOpenFolder(item.folder); true }
                                    onLongClick { onOpenFolder(item.folder); true }
                                }
                                is HomeItem.Gap -> Unit
                            }
                        }
                    val highlighted = (item is HomeItem.Folder && hoverFolderKey == item.key) ||
                        (item is HomeItem.App && combineArmed && combineKey == item.key)
                    Box(
                        modifier = tileModifier
                            .then(
                                if (highlighted) {
                                    Modifier.border(
                                        2.dp,
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(22.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .graphicsLayer {
                                alpha = if (dragActive && draggingKey == item.key) 0f else 1f
                            }
                    ) {
                        ItemContent(
                            item = item,
                            allApps = allApps,
                            showLabels = showLabels,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        if (dragActive && draggingKey != null) {
            val deleteLiftY = if (containerOrigin.y > with(density) { 140.dp.toPx() }) {
                (-72).dp
            } else {
                0.dp
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = deleteLiftY)
                    .padding(top = 4.dp)
                    .size(76.dp)
                    .zIndex(3f)
                    .clip(CircleShape)
                    .background(Color(0xFFD64545))
                    .onGloballyPositioned { deleteTargetRect = it.boundsInRoot() },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("×", color = Color.White, fontSize = 30.sp)
                    Text(stringResource(R.string.folder_delete_action), color = Color.White, fontSize = 10.sp)
                }
            }
        }
        if (dragActive) draggingItem?.let { dragged ->
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            dragLocal.x.roundToInt(),
                            dragLocal.y.roundToInt()
                        )
                    }
                    .size(80.dp)
                    .zIndex(2f)
                    .graphicsLayer {
                        scaleX = 1.15f
                        scaleY = 1.15f
                        shadowElevation = with(density) { 16.dp.toPx() }
                        shape = RoundedCornerShape(16.dp)
                        clip = false
                    }
            ) {
                ItemContent(
                    item = dragged,
                    allApps = allApps,
                    showLabels = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun ItemContent(
    item: HomeItem,
    allApps: List<AppInfo>,
    showLabels: Boolean,
    modifier: Modifier = Modifier
) {
    when (item) {
        is HomeItem.App -> TileContent(
            app = item.app,
            showLabel = showLabels,
            modifier = modifier
        )
        is HomeItem.Folder -> FolderTile(
            folder = item.folder,
            apps = allApps,
            modifier = modifier,
            showLabel = showLabels,
            interactive = false
        )
        is HomeItem.Gap -> Box(modifier = modifier)
    }
}

@Composable
private fun TileContent(
    app: AppInfo,
    showLabel: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = if (showLabel) 8.dp else 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = null,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
        )
        if (showLabel) {
            Text(
                text = app.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 5.dp)
            )
        }
    }
}
