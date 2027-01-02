package com.gathin.phonehome.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.gathin.phonehome.data.model.SettingsSearch
import com.gathin.phonehome.data.model.UnitConverter
import com.gathin.phonehome.ui.dashboard.CalculatorEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wallpaper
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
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
    recentApps: List<AppInfo> = emptyList(),
    frequentApps: List<AppInfo> = emptyList(),
    searchHistory: List<String> = emptyList(),
    onHistoryPick: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
    columns: Int,
    background: ImageBitmap?,
    showLabels: Boolean = true,
    onQueryChange: (String) -> Unit,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect?) -> Unit,
    onWebSearch: (String) -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenWallpapers: () -> Unit = {},
    focusSearchKey: Int = 0,
    onClose: () -> Unit
) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(query) {
        gridState.scrollToItem(0)
    }
    // A new Recent row is inserted ABOVE the alphabet sections. LazyGrid keeps the previous first
    // visible item ("Д") anchored, which hid the new row above the viewport - scroll back to the top.
    LaunchedEffect(recentApps, frequentApps) {
        gridState.scrollToItem(0)
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(focusSearchKey) {
        if (focusSearchKey > 0) {
            runCatching { searchFocusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    val calcResult = remember(query) {
        val trimmed = query.trim()
        if (trimmed.any { it.isDigit() } && trimmed.any { it in "+-*/%()." }) {
            CalculatorEngine.evaluate(trimmed)?.let { CalculatorEngine.format(it) }
        } else {
            null
        }
    }
    val conversionResult = remember(query) { UnitConverter.convert(query.trim()) }
    val systemSettings = remember(query) { SettingsSearch.match(query) }
    var contacts by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var contactsGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        contactsGranted = granted
    }
    LaunchedEffect(query, contactsGranted) {
        val q = query.trim()
        contacts = if (q.length < 2 || !contactsGranted) emptyList() else searchContacts(context, q)
    }
    val settingsMatch = remember(query) {
        val q = query.trim().lowercase()
        q.isNotEmpty() && listOf(
            "настрой", "обои", "фон", "тема", "эффект", "лёгк", "сетк", "док", "погод", "часы",
            "виджет", "экран", "settings", "theme", "wallpaper", "effect", "light", "grid", "dock",
            "weather", "clock", "widget", "screen"
        ).any { q in it || it in q }
    }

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
    // The "Recent" and "Frequently used" blocks are rendered before the alphabet sections, so the
    // letter index bar must skip them.
    val topBlocksOffset = if (query.isBlank()) {
        (if (searchHistory.isNotEmpty()) 1 else 0) +
            (if (recentApps.isNotEmpty()) 1 + recentApps.size else 0) +
            (if (frequentApps.isNotEmpty()) 1 + frequentApps.size else 0)
    } else {
        0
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
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .focusRequester(searchFocusRequester)
                    .padding(top = 12.dp)
                    .siriGlow(cornerRadius = 24.dp),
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
                    .edgeFade(
                        enabled = LocalEffectsEnabled.current,
                        top = 26.dp,
                        bottom = 34.dp
                    )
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
                        val trimmedQuery = query.trim()
                        if (trimmedQuery.length >= 2 && !contactsGranted) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "contacts_permission") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                        .clickable { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.drawer_contacts_permission),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (settingsMatch) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "settings_result") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .clickable { onOpenSettings() }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.Settings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(R.string.drawer_settings_result),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            item(span = { GridItemSpan(maxLineSpan) }, key = "wallpapers_result") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .clickable { onOpenWallpapers() }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.Wallpaper,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(R.string.drawer_wallpapers_result),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        if (calcResult != null) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "calc_result") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                        .clickable { onQueryChange(calcResult) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$query =",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = calcResult,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (conversionResult != null) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "unit_result") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                        .clickable { onQueryChange(conversionResult) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$query =",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = conversionResult,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        systemSettings.forEach { shortcut ->
                            item(span = { GridItemSpan(maxLineSpan) }, key = "sys_setting_${shortcut.id}") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .clickable {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(shortcut.action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.Settings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(shortcut.titleRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        contacts.forEachIndexed { index, (name, number) ->
                            item(span = { GridItemSpan(maxLineSpan) }, key = "contact_${name}_$index") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .clickable {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_DIAL, ("tel:" + Uri.encode(number)).toUri())
                                                )
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = number,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.drawer_call),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        item(span = { GridItemSpan(maxLineSpan) }, key = "web_search") {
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
                    if (query.isNotBlank() && apps.isEmpty() && contacts.isEmpty() &&
                        calcResult == null && conversionResult == null && !settingsMatch
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "no_results") {
                            Text(
                                text = stringResource(R.string.drawer_nothing_found),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 28.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else if (query.isNotBlank() && apps.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "results_count") {
                            Text(
                                text = stringResource(R.string.drawer_results_count, apps.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                    }
                    if (query.isBlank() && searchHistory.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "search_history") {
                            Column(modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.drawer_search_history_title),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = onClearHistory,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.drawer_search_history_clear),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    searchHistory.forEach { term ->
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clickable(role = Role.Button, onClickLabel = term) { onHistoryPick(term) },
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = term,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (query.isBlank() && recentApps.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "recent_header") {
                            Text(
                                text = stringResource(R.string.drawer_recent_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        itemsIndexed(
                            items = recentApps,
                            span = { _, _ -> GridItemSpan(1) },
                            key = { _, app -> "recent_" + app.key }
                        ) { _, app ->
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
                    if (query.isBlank() && frequentApps.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "frequent_header") {
                            Text(
                                text = stringResource(R.string.drawer_frequent_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        itemsIndexed(
                            items = frequentApps,
                            span = { _, _ -> GridItemSpan(1) },
                            key = { _, app -> "frequent_" + app.key }
                        ) { _, app ->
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
                                        indexJob = scope.launch { gridState.scrollToItem((headerPositions[letter] ?: 0) + topBlocksOffset) }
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
                                                    indexJob = scope.launch { gridState.scrollToItem((headerPositions[letter] ?: 0) + topBlocksOffset) }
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

private suspend fun searchContacts(context: android.content.Context, query: String): List<Pair<String, String>> =
    withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return@withContext emptyList()
        }
        val result = mutableListOf<Pair<String, String>>()
        val seen = HashSet<String>()
        runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI,
                Uri.encode(query)
            )
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext() && result.size < 5) {
                    val name = cursor.getString(0) ?: continue
                    val number = cursor.getString(1) ?: continue
                    if (seen.add("$name|$number")) result += name to number
                }
            }
        }
        result
    }
