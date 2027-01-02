package com.gathin.phonehome.ui.dashboard

import com.gathin.phonehome.ui.theme.WeatherGradients
import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.compose.ui.viewinterop.AndroidView
import com.gathin.phonehome.R
import com.gathin.phonehome.ui.theme.AppShapes
import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.data.weather.iconRes
import com.gathin.phonehome.data.weather.weatherConditionRes
import com.gathin.phonehome.data.weather.weatherIconRes
import com.gathin.phonehome.ui.components.GlassDialog
import com.gathin.phonehome.ui.components.LocalEffectsEnabled
import com.gathin.phonehome.ui.components.iosGlassSurface
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.gathin.phonehome.ui.components.rememberContentPadding

@Composable
fun DashboardScreen(
    weather: WeatherData?,
    modifier: Modifier = Modifier,
    note: String = "",
    onNoteChange: (String) -> Unit = {},
    onDragProgress: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {}
) {
    var boxWidth by remember { mutableFloatStateOf(0f) }
    val widthState = rememberUpdatedState(boxWidth)
    val dragProgressNow = rememberUpdatedState(onDragProgress)
    val dragEndNow = rememberUpdatedState(onDragEnd)
    val dragSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { boxWidth = it.size.width.toFloat() }
            .pointerInput(dragSign) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        total = 0f
                        dragProgressNow.value(1f)
                    },
                    onDragEnd = { dragEndNow.value() },
                    onDragCancel = { dragEndNow.value() },
                    onHorizontalDrag = { change, dragAmount ->
                        total += dragAmount * dragSign
                        change.consume()
                        val w = widthState.value
                        if (w > 0f) {
                            dragProgressNow.value((1f + total / w).coerceIn(0f, 1f))
                        }
                    }
                )
            }
    ) {
        val horizontalPadding = rememberContentPadding(820, 18)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = horizontalPadding, end = horizontalPadding, top = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
            item(key = "weather") { WeatherCard(weather) }
            item(key = "bento") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CalendarCard(
                        compact = true,
                        modifier = Modifier
                            .weight(1.06f)
                            .fillMaxHeight()
                    )
                    NotesCard(
                        note = note,
                        onNoteChange = onNoteChange,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
            item(key = "calculator") { CalculatorCard() }
            item(key = "widgets") { AppWidgetsCard() }
            item(key = "hint") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_close_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .iosGlassSurface(cornerRadius = 16.dp)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NotesCard(
    note: String,
    onNoteChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier) {
        Column(modifier = Modifier.fillMaxHeight()) {
            CardTitle(Icons.Outlined.Edit, stringResource(R.string.dashboard_notes_title))
            Spacer(Modifier.height(8.dp))
            var text by remember(note) { mutableStateOf(note) }
            OutlinedTextField(
                value = text,
                onValueChange = { value ->
                    if (value.length <= 2000) {
                        text = value
                        onNoteChange(value)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                placeholder = { Text(stringResource(R.string.dashboard_notes_hint)) },
                minLines = 2,
                maxLines = 8,
                textStyle = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .iosGlassSurface(cornerRadius = AppShapes.L)
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
private fun CardTitle(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun CalendarCard(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val today = remember { LocalDate.now() }
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    val locale = androidx.compose.ui.platform.LocalLocale.current.platformLocale
    val monthTitle = remember(month, locale, compact) {
        val pattern = if (compact) "LLL yyyy" else "LLLL yyyy"
        val formatted = month.format(DateTimeFormatter.ofPattern(pattern, locale))
        formatted.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }
    val weekdays = remember(locale) {
        java.time.DayOfWeek.values().map { day ->
            val short = day.getDisplayName(java.time.format.TextStyle.SHORT, locale)
            short.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString() }
        }
    }
    val firstDay = remember(month) { month.atDay(1) }
    val offset = remember(month) { firstDay.dayOfWeek.value - 1 }
    val daysCount = remember(month) { month.lengthOfMonth() }
    val totalCells = ((offset + daysCount + 6) / 7) * 7
    val cells = remember(month) {
        (0 until totalCells).map { index ->
            val day = index - offset + 1
            if (day in 1..daysCount) day else null
        }
    }
    val cellHeight = if (compact) 22.dp else 34.dp
    val dayFont = if (compact) 11.sp else 13.sp
    val todaySize = if (compact) 20.dp else 30.dp
    val navSize = if (compact) 26.dp else 36.dp
    val chevronSize = if (compact) 18.dp else 24.dp
    GlassCard(modifier) {
        Column(modifier = if (compact) Modifier.fillMaxHeight() else Modifier) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (compact) {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    CardTitle(Icons.Outlined.CalendarMonth, monthTitle)
                    Spacer(Modifier.weight(1f))
                }
                IconButton(onClick = { month = month.minusMonths(1) }, modifier = Modifier.size(navSize)) {
                    Icon(
                        Icons.Filled.ChevronLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(chevronSize)
                    )
                }
                IconButton(onClick = { month = month.plusMonths(1) }, modifier = Modifier.size(navSize)) {
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(chevronSize)
                    )
                }
            }
            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
            Row(Modifier.fillMaxWidth()) {
                weekdays.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 9.sp else 11.sp),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
            cells.chunked(7).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { day ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(cellHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            if (day != null) {
                                val isToday = month == YearMonth.from(today) && day == today.dayOfMonth
                                if (isToday) {
                                    Box(
                                        modifier = Modifier
                                            .size(todaySize)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = day.toString(),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = dayFont
                                        )
                                    }
                                } else {
                                    Text(
                                        text = day.toString(),
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.9f),
                                        fontSize = dayFont
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun weatherGradient(code: Int, day: Boolean): List<Color> =
    WeatherGradients.sky(code, day)

@Composable
private fun WeatherCard(weather: WeatherData?) {
    if (weather == null) {
        GlassCard {
            Column {
                CardTitle(Icons.Outlined.Cloud, stringResource(R.string.dashboard_weather_title))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.dashboard_weather_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )
            }
        }
        return
    }
    val shape = RoundedCornerShape(28.dp)
    val gradient = remember(weather.code, weather.day) { weatherGradient(weather.code, weather.day) }
    val locale = androidx.compose.ui.platform.LocalLocale.current.platformLocale
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(gradient))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = weather.city,
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 14.sp
                )
                Text(
                    text = "${weather.temperature}°",
                    color = Color.White,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(weatherConditionRes(weather.code)),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp
                )
                weather.feelsLike?.let { feels ->
                    Text(
                        text = stringResource(R.string.widget_weather_feels_like, feels),
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp
                    )
                }
            }
            Image(
                painter = painterResource(weather.iconRes()),
                contentDescription = null,
                modifier = Modifier.size(76.dp)
            )
        }
        if (weather.forecast.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.18f))
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                weather.forecast.take(7).forEach { day ->
                    val dayLabel = remember(day.date) {
                        runCatching {
                            LocalDate.parse(day.date).format(DateTimeFormatter.ofPattern("EE", locale))
                                .replace(".", "")
                                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
                        }.getOrDefault(day.date.takeLast(2))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = dayLabel,
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = 11.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Image(
                            painter = painterResource(weatherIconRes(day.code, true)),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${day.max}°",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${day.min}°",
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorCard() {
    var expression by remember { mutableStateOf("") }
    var justEvaluated by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    val preview = remember(expression) {
        if (expression.isBlank()) null else CalculatorEngine.evaluate(expression)?.let { CalculatorEngine.format(it) }
    }
    fun display(text: String): String = text.replace("*", "×").replace("/", "÷").replace("-", "−")
    fun press(token: String) {
        when (token) {
            "C" -> {
                expression = ""
                justEvaluated = false
                showError = false
            }
            "⌫" -> {
                expression = expression.dropLast(1)
                justEvaluated = false
                showError = false
            }
            "=" -> {
                val value = CalculatorEngine.evaluate(expression)
                if (value == null) {
                    if (expression.isNotBlank()) showError = true
                } else {
                    expression = CalculatorEngine.format(value)
                    justEvaluated = true
                    showError = false
                }
            }
            else -> {
                showError = false
                if (justEvaluated) {
                    val isOperator = token.length == 1 && token[0] in "+-*/"
                    if (!isOperator) expression = ""
                    justEvaluated = false
                }
                val operators = "+-*/"
                if (token.length == 1 && token[0] in operators && expression.isNotEmpty() && expression.last() in operators) {
                    expression = expression.dropLast(1) + token
                } else if (token == "." && expression.isNotEmpty() && expression.last() == '.') {
                    // ignore duplicate dot
                } else {
                    expression += token
                }
            }
        }
    }
    GlassCard {
        Column {
            CardTitle(Icons.Outlined.Calculate, stringResource(R.string.dashboard_calculator_title))
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (expression.isEmpty()) "0" else display(expression),
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showError) {
                        Text(
                            text = stringResource(R.string.dashboard_calc_error),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 14.sp
                        )
                    } else if (preview != null && preview != expression) {
                        Text(
                            text = "= $preview",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                            fontSize = 15.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            val rows = listOf(
                listOf("C", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+")
            )
            fun toToken(label: String): String = when (label) {
                "÷" -> "/"
                "×" -> "*"
                "−" -> "-"
                else -> label
            }
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { label ->
                        val token = toToken(label)
                        val isOperator = label in listOf("÷", "×", "−", "+", "%", "C", "⌫")
                        CalcKey(
                            label = label,
                            modifier = Modifier.weight(1f),
                            operatorKey = isOperator,
                            onClick = { press(token) }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcKey(label = "0", modifier = Modifier.weight(2f), operatorKey = false, onClick = { press("0") })
                CalcKey(label = ".", modifier = Modifier.weight(1f), operatorKey = false, onClick = { press(".") })
                CalcKey(label = "=", modifier = Modifier.weight(1f), operatorKey = false, primary = true, onClick = { press("=") })
            }
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    modifier: Modifier = Modifier,
    operatorKey: Boolean,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    val effects = LocalEffectsEnabled.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (effects && pressed) 0.94f else 1f,
        animationSpec = tween(90),
        label = "calcKeyScale"
    )
    val background = when {
        primary -> MaterialTheme.colorScheme.primary
        operatorKey -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
    }
    val textColor = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
    Box(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(15.dp))
            .background(background)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = if (label == "=") 20.sp else 18.sp,
            fontWeight = if (primary || operatorKey) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun AppWidgetsCard() {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    val prefs = remember { context.getSharedPreferences("dashboard_widgets", Context.MODE_PRIVATE) }
    val hostId = remember {
        val existing = prefs.getInt("host_id", 0)
        if (existing > 0) existing else {
            val created = 20002 // reserved dashboard host id (home screen uses 20001, never collide)
            prefs.edit { putInt("host_id", created) }
            created
        }
    }
    val host = remember { AppWidgetHost(context, hostId) }
    var widgetIds by remember {
        mutableStateOf(
            prefs.getString("ids", "").orEmpty()
                .split(',')
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { runCatching { manager.getAppWidgetInfo(it) != null }.getOrDefault(false) }
        )
    }
    var showPicker by remember { mutableStateOf(false) }
    var pendingBindId by remember { mutableStateOf<Int?>(null) }
    var bindFailed by remember { mutableStateOf(false) }
    val providers = remember {
        runCatching { manager.installedProviders.filter { it.provider.packageName != context.packageName } }.getOrDefault(emptyList())
    }
    val bindLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val id = pendingBindId
        pendingBindId = null
        if (id != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                widgetIds = (widgetIds + id).distinct()
                prefs.edit { putString("ids", widgetIds.joinToString(",")) }
            } else {
                runCatching { host.deleteAppWidgetId(id) }
            }
        }
    }
    DisposableEffect(host) {
        runCatching { host.startListening() }
        onDispose { runCatching { host.stopListening() } }
    }
    fun persistIds(ids: List<Int>) {
        prefs.edit { putString("ids", ids.joinToString(",")) }
    }
    fun addProvider(provider: AppWidgetProviderInfo) {
        bindFailed = false
        val id = runCatching { host.allocateAppWidgetId() }.getOrNull() ?: return
        val allowed = runCatching { manager.bindAppWidgetIdIfAllowed(id, provider.provider) }.getOrDefault(false)
        if (allowed) {
            widgetIds = (widgetIds + id).distinct()
            persistIds(widgetIds)
        } else {
            pendingBindId = id
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
            }
            runCatching { bindLauncher.launch(intent) }.onFailure {
                runCatching { host.deleteAppWidgetId(id) }
                pendingBindId = null
                bindFailed = true
            }
        }
    }
    GlassCard {
        Column {
            CardTitle(Icons.Outlined.Widgets, stringResource(R.string.dashboard_widgets_title))
            Spacer(Modifier.height(2.dp))
            TextButton(
                onClick = { showPicker = true },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(4.dp))
                Text(
                    text = stringResource(R.string.dashboard_widgets_add),
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (bindFailed) {
                Text(
                    text = stringResource(R.string.dashboard_widgets_bind_failed),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            if (widgetIds.isEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.dashboard_widgets_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )
            } else {
                widgetIds.forEach { id ->
                    key(id) {
                        // Re-read on every composition: the provider may be updated/removed while the launcher is alive.
                        val info = runCatching { manager.getAppWidgetInfo(id) }.getOrNull()
                        if (info != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f))
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val label = remember {
                                        runCatching { info.loadLabel(context.packageManager).toString() }
                                            .getOrDefault(info.provider.packageName)
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = 4.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            runCatching { host.deleteAppWidgetId(id) }
                                            widgetIds = widgetIds.filterNot { it == id }
                                            persistIds(widgetIds)
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = stringResource(R.string.dashboard_widgets_remove),
                                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                AndroidView(
                                    factory = { ctx ->
                                        // A broken third-party widget must never crash the dashboard.
                                        runCatching { host.createView(ctx, id, info) }.getOrNull()
                                            ?: android.view.View(ctx)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (showPicker) {
        GlassDialog(
            onDismissRequest = { showPicker = false },
            title = stringResource(R.string.dashboard_widgets_pick_title),
            text = {
                if (providers.isEmpty()) {
                    Text(stringResource(R.string.dashboard_widgets_empty))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        itemsIndexed(
                            items = providers,
                            key = { index, _ -> "widget-provider-$index" }
                        ) { _, provider ->
                            val label = remember(provider) {
                                runCatching { provider.loadLabel(context.packageManager).toString() }
                                    .getOrDefault(provider.provider.packageName)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showPicker = false
                                        addProvider(provider)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = provider.provider.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.dialog_close))
                }
            }
        )
    }
}
