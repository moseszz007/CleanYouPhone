package com.gathin.phonehome.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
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
import kotlinx.coroutines.withTimeoutOrNull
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
    onDropToDock: (AppInfo) -> Unit = {},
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
    LaunchedEffect(items, reorderMode) {
        if (!reorderMode && draggingKey == null) order = items
    }
    val gridState = rememberLazyGridState()
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    var draggingItem by remember { mutableStateOf<HomeItem?>(null) }
    var dragTargetKey by remember { mutableStateOf<String?>(null) }
    var containerOrigin by remember { mutableStateOf(Offset.Zero) }
    var dragLocal by remember { mutableStateOf(Offset.Zero) }
    var dragStartRoot by remember { mutableStateOf(Offset.Zero) }
    var dragBase by remember { mutableStateOf(Offset.Zero) }
    var lastPointerRoot by remember { mutableStateOf(Offset.Zero) }
    var deleteTargetRect by remember { mutableStateOf<Rect?>(null) }
    var cellHeightPx by remember { mutableStateOf(0f) }
    var itemGestureActive by remember { mutableStateOf(false) }
    val dockRect by rememberUpdatedState(dockDropRect)
    val hoverToDock by rememberUpdatedState(onDockHover)
    val dropToDock by rememberUpdatedState(onDropToDock)
    val reorderNow by rememberUpdatedState(reorderMode)
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val overlayHalf = with(density) { 40.dp.toPx() }

    LaunchedEffect(draggingKey) {
        if (draggingKey == null) {
            deleteTargetRect = null
            hoverToDock(false)
        }
    }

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

    fun targetAt(itemKey: String, pointerRoot: Offset): String? = order.firstOrNull { other ->
        other.key != itemKey && bounds[other.key]?.contains(pointerRoot) == true
    }?.key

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
        val anchor = order.firstNotNullOfOrNull { bounds[it.key] } ?: return null
        val spacing = with(density) { 8.dp.toPx() }
        val second = order.getOrNull(1)?.let { bounds[it.key] }
        val rowStart = order.getOrNull(columns)?.let { bounds[it.key] }
        val colStep = if (second != null) second.left - anchor.left else anchor.width + spacing
        val rowStep = if (rowStart != null) rowStart.top - anchor.top else anchor.height + spacing
        if (colStep <= 0f || rowStep <= 0f) return null
        val col = ((pointerRoot.x - anchor.left) / colStep).roundToInt()
        val row = ((pointerRoot.y - anchor.top) / rowStep).roundToInt()
        if (col !in 0 until columns || row !in 0 until rows) return null
        return row * columns + col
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    key(item.key) {
                    DisposableEffect(item.key) {
                        onDispose {
                            bounds.remove(item.key)
                            if (draggingKey == item.key) {
                                draggingKey = null
                                draggingItem = null
                                dragTargetKey = null
                            }
                        }
                    }
                    val folderDescription = if (item is HomeItem.Folder) {
                        stringResource(R.string.home_folder_description, item.folder.name)
                    } else ""
                    val tileModifier = Modifier
                        .animateItem()
                        .onGloballyPositioned {
                            bounds[item.key] = it.boundsInRoot()
                            if (cellHeightPx == 0f) cellHeightPx = it.size.height.toFloat()
                        }
                        .then(
                            if (draggingKey != null && draggingKey != item.key) Modifier else if (reorderMode) {
                                Modifier.pointerInput(item.key) {
                                    detectDragGestures(
                                        onDragStart = { _ ->
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            draggingKey = item.key
                                            draggingItem = item
                                            val rect = bounds[item.key]
                                            val center = rect?.center ?: Offset.Zero
                                            lastPointerRoot = center
                                            dragStartRoot = center
                                            dragBase =
                                                center - containerOrigin - Offset(overlayHalf, overlayHalf)
                                            dragLocal = dragBase
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val origin = bounds[item.key]?.topLeft
                                                ?: return@detectDragGestures
                                            val pointer = origin + change.position
                                            lastPointerRoot = pointer
                                            dragLocal = dragBase + (pointer - dragStartRoot)
                                            dragTargetKey = targetAt(item.key, pointer)
                                            val overDock = item is HomeItem.App &&
                                                dockRect?.contains(pointer) == true
                                            hoverToDock(overDock)
                                        },
                                        onDragEnd = {
                                            val overDock = item is HomeItem.App &&
                                                dockRect?.contains(lastPointerRoot) == true
                                            hoverToDock(false)
                                            val overTile = targetAt(item.key, lastPointerRoot) != null
                                            val droppedOnDelete = deleteTargetRect?.contains(lastPointerRoot) == true && !overTile
                                            if (overDock && item is HomeItem.App) {
                                                val updated = order.filterNot { it.key == item.key }
                                                order = updated
                                                onReorder(updated.map { it.token })
                                                dropToDock(item.app)
                                            } else if (droppedOnDelete) {
                                                removeFromHome(item)
                                            } else {
                                                val target = order.firstOrNull { it.key == dragTargetKey }
                                                when {
                                                    target is HomeItem.Gap -> fillGap(item, target)
                                                    target != null -> commitReorder(item.key, target.key)
                                                    else -> moveToSlot(item, slotAt(lastPointerRoot))
                                                }
                                            }
                                            draggingKey = null
                                            draggingItem = null
                                            dragTargetKey = null
                                        },
                                        onDragCancel = {
                                            hoverToDock(false)
                                            draggingKey = null
                                            draggingItem = null
                                            dragTargetKey = null
                                        }
                                    )
                                }
                            } else {
                                if (editingLocked) {
                                    Modifier.pointerInput(item.key) {
                                        detectTapGestures {
                                            when (item) {
                                                is HomeItem.App -> onLaunch(item.app)
                                                is HomeItem.Folder -> onOpenFolder(item.folder)
                                                is HomeItem.Gap -> Unit
                                            }
                                        }
                                    }
                                } else Modifier.pointerInput(item.key, editingLocked) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown()
                                        itemGestureActive = true
                                        try {
                                        var total = Offset.Zero
                                        val first = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes
                                                    .firstOrNull { it.id == down.id }
                                                    ?: return@withTimeoutOrNull "up"
                                                if (change.changedToUpIgnoreConsumed()) {
                                                    return@withTimeoutOrNull "up"
                                                }
                                                total += change.position - change.previousPosition
                                                if (total.getDistance() > viewConfiguration.touchSlop) {
                                                    return@withTimeoutOrNull "scroll"
                                                }
                                            }
                                            @Suppress("UNREACHABLE_CODE")
                                            "up"
                                        }
                                        if (first == "up") {
                                            when (item) {
                                                is HomeItem.App -> onLaunch(item.app)
                                                is HomeItem.Folder -> onOpenFolder(item.folder)
                                                is HomeItem.Gap -> Unit
                                            }
                                            return@awaitEachGesture
                                        }
                                        if (first == "scroll") {
                                            return@awaitEachGesture
                                        }
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        draggingKey = item.key
                                        draggingItem = item
                                        val rect = bounds[item.key]
                                        val center = rect?.center ?: Offset.Zero
                                        dragStartRoot = center
                                        dragBase =
                                            center - containerOrigin - Offset(overlayHalf, overlayHalf)
                                        dragLocal = dragBase
                                        var moved = false
                                        var movedDist = 0f
                                        var lastPointer = down.position
                                        lastPointerRoot =
                                            (rect?.topLeft ?: Offset.Zero) + down.position
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes
                                                .firstOrNull { it.id == down.id } ?: break
                                            if (change.changedToUpIgnoreConsumed()) break
                                            val delta = change.position - change.previousPosition
                                            movedDist += delta.getDistance()
                                            if (movedDist > viewConfiguration.touchSlop) moved = true
                                            change.consume()
                                            lastPointer = change.position
                                            val origin = bounds[item.key]?.topLeft ?: continue
                                            val pointer = origin + lastPointer
                                            lastPointerRoot = pointer
                                            dragLocal = dragBase + (pointer - dragStartRoot)
                                            dragTargetKey = targetAt(item.key, pointer)
                                            val overDock = item is HomeItem.App &&
                                                dockRect?.contains(pointer) == true
                                            hoverToDock(overDock)
                                        }
                                        draggingKey = null
                                        draggingItem = null
                                        val overDock = item is HomeItem.App &&
                                            dockRect?.contains(lastPointerRoot) == true
                                        hoverToDock(false)
                                        val overTile = targetAt(item.key, lastPointerRoot) != null
                                        val droppedOnDelete = deleteTargetRect?.contains(lastPointerRoot) == true && !overTile
                                        when {
                                            !moved -> when (item) {
                                                is HomeItem.App ->
                                                    onLongPress(item.app, bounds[item.key])
                                                is HomeItem.Folder ->
                                                    onOpenFolder(item.folder)
                                                is HomeItem.Gap -> Unit
                                            }
                                            overDock && item is HomeItem.App -> {
                                                val updated =
                                                    order.filterNot { it.key == item.key }
                                                order = updated
                                                onReorder(updated.map { it.token })
                                                dropToDock(item.app)
                                            }
                                            droppedOnDelete -> removeFromHome(item)
                                            else -> {
                                                val target = order.firstOrNull { it.key == dragTargetKey }
                                                when {
                                                    target is HomeItem.Gap -> fillGap(item, target)
                                                    target != null -> commitReorder(item.key, target.key)
                                                    else -> moveToSlot(item, slotAt(lastPointerRoot))
                                                }
                                            }
                                        }
                                        dragTargetKey = null
                                        } finally {
                                            itemGestureActive = false
                                        }
                                    }
                                }
                            }
                        )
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
                    Box(
                        modifier = tileModifier.graphicsLayer {
                            alpha = if (draggingKey == item.key) 0f else 1f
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
        }
        if (draggingKey != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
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
        draggingItem?.let { dragged ->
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
