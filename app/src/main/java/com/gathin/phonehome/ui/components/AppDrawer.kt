package com.gathin.phonehome.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gathin.phonehome.R
import com.gathin.phonehome.data.AppInfo
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawer(
    query: String,
    apps: List<AppInfo>,
    columns: Int,
    background: ImageBitmap?,
    showLabels: Boolean = true,
    onQueryChange: (String) -> Unit,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect?) -> Unit,
    onWebSearch: (String) -> Unit,
    onClose: () -> Unit
) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(query) {
        gridState.scrollToItem(0)
    }
    val keyboard = LocalSoftwareKeyboardController.current

    val sections = remember(apps) {
        val collator = java.text.Collator.getInstance(java.util.Locale.getDefault()).apply {
            strength = java.text.Collator.PRIMARY
        }
        apps.groupBy { firstLetter(it.label) }
            .toList()
            .sortedWith(Comparator { a, b ->
                if (a.first == "#" && b.first != "#") return@Comparator 1
                if (b.first == "#" && a.first != "#") return@Comparator -1
                collator.compare(a.first, b.first)
            })
    }
    val items = remember(sections) {
        buildList<Any> {
            sections.forEach { (letter, list) ->
                add(letter)
                addAll(list)
            }
        }
    }
    val headerPositions = remember(sections) {
        val positions = LinkedHashMap<String, Int>()
        var index = 0
        sections.forEach { (letter, list) ->
            positions[letter] = index
            index += 1 + list.size
        }
        positions
    }
    var drag by remember { mutableFloatStateOf(0f) }
    val tileBounds = remember { mutableMapOf<String, Rect>() }

    val closeOnDownSwipe = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var total = 0f
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.changedToUpIgnoreConsumed()) break
                val delta = change.position.y - change.previousPosition.y
                total += delta
                val atTop = gridState.firstVisibleItemIndex == 0 &&
                    gridState.firstVisibleItemScrollOffset == 0
                if (atTop && total > 0f) {
                    change.consume()
                    if (total > 140f) {
                        onClose()
                        break
                    }
                } else {
                    total = 0f
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = {}
            )
    ) {
        if (background != null) {
            Image(
                bitmap = background,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Medium
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.09f), Color.Transparent, Color.White.copy(alpha = 0.03f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                placeholder = { Text(stringResource(R.string.drawer_search_placeholder)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.drawer_clear_search))
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                shape = RoundedCornerShape(24.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary
                )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { drag = 0f },
                            onDragEnd = {
                                if (drag > 140f) onClose()
                                drag = 0f
                            },
                            onVerticalDrag = { _, delta -> drag += delta }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = 34.dp)
                        .then(closeOnDownSwipe),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (query.isNotBlank()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            TextButton(
                                onClick = { onWebSearch(query.trim()) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(stringResource(R.string.drawer_web_search, query.trim()))
                            }
                        }
                    }
                    itemsIndexed(
                        items = items,
                        span = { _, item ->
                            if (item is String) GridItemSpan(maxLineSpan) else GridItemSpan(1)
                        },
                        key = { _, item ->
                            when (item) {
                                is String -> "header_$item"
                                is AppInfo -> item.key
                                else -> item.toString()
                            }
                        }
                    ) { _, item ->
                        if (item is String) {
                            Text(
                                text = item,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        } else {
                            val app = item as AppInfo
                            AppTile(
                                app = app,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { tileBounds[app.key] = it.boundsInRoot() },
                                showLabel = showLabels,
                                onClick = { onLaunch(app) },
                                onLongClick = { onLongPress(app, tileBounds[app.key]) }
                            )
                        }
                    }
                }
                val letters = headerPositions.keys.toList()
                var activeLetter by remember { mutableStateOf<String?>(null) }
                val letterBounds = remember { mutableStateMapOf<String, Rect>() }
                fun letterAt(y: Float): String? = letterBounds.entries
                    .minByOrNull { abs(it.value.center.y - y) }
                    ?.key
                val compactIndex = letters.size > 25
                var indexJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(30.dp)
                        .padding(vertical = 8.dp)
                        .pointerInput(letters) {
                            awaitEachGesture {
                                try {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    letterAt(down.position.y)?.let { letter ->
                                        activeLetter = letter
                                        indexJob?.cancel()
                                        indexJob = scope.launch { gridState.scrollToItem(headerPositions[letter] ?: 0) }
                                    }
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (change.changedToUpIgnoreConsumed()) break
                                        if (change.positionChanged()) {
                                            change.consume()
                                            letterAt(change.position.y)?.let { letter ->
                                                if (letter != activeLetter) {
                                                    activeLetter = letter
                                                    indexJob?.cancel()
                                                    indexJob = scope.launch { gridState.scrollToItem(headerPositions[letter] ?: 0) }
                                                }
                                            }
                                        }
                                    }
                                } finally {
                                    activeLetter = null
                                }
                            }
                        },
                    verticalArrangement = Arrangement.Center
                ) {
                    letters.forEach { letter ->
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = if (compactIndex) 8.sp else 10.sp,
                                fontWeight = if (activeLetter == letter) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (activeLetter == letter) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = if (compactIndex) 0.dp else 1.dp)
                                .onGloballyPositioned { letterBounds[letter] = it.boundsInParent() }
                        )
                    }
                }
                activeLetter?.let { letter ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 46.dp)
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun firstLetter(label: String): String {
    val ch = label.trim().firstOrNull()?.uppercaseChar() ?: return "#"
    return if (ch.isLetter()) ch.toString() else "#"
}
