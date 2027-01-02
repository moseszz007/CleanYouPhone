package com.gathin.phonehome.ui.components

import com.gathin.phonehome.ui.theme.WeatherGradients
import com.gathin.phonehome.ui.theme.WidgetColors
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gathin.phonehome.R
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.gathin.phonehome.ui.theme.AppShapes
import com.gathin.phonehome.data.model.HomeWidgets
import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.data.weather.formatWeatherTemperature
import com.gathin.phonehome.data.weather.weatherCondition
import com.gathin.phonehome.data.weather.weatherIconRes
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.lerp
import java.time.LocalDate
import java.time.Instant
import java.time.format.TextStyle
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.sin

@Composable
fun BuiltInWidgetsColumn(
    widgets: List<String>,
    weather: WeatherData?,
    accent: Color?,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    onClockClick: (() -> Unit)? = null,
    onWeatherClick: (() -> Unit)? = null
) {
    val smallTokens = setOf(HomeWidgets.CLOCK_TILE, HomeWidgets.CLOCK_DIGITAL, HomeWidgets.WEATHER_TILE, HomeWidgets.WEATHER_FORECAST)
    val ordered = widgets.distinct().filter { it == HomeWidgets.CLOCK_WEATHER || it in smallTokens }
    if (ordered.isEmpty()) return
    val weatherTileShown = HomeWidgets.WEATHER_TILE in ordered || HomeWidgets.WEATHER_FORECAST in ordered
    val clockWeather = if (weatherTileShown) null else weather
    val clockLabel = stringResource(R.string.widget_label_clock)
    val weatherLabel = stringResource(R.string.widget_label_weather)
    // Respect the order chosen on page 0: the big card takes a full row, small tiles pair up in rows of two.
    val rows = remember(ordered) {
        val result = ArrayList<List<String>>()
        val pending = ArrayList<String>()
        for (token in ordered) {
            if (token == HomeWidgets.CLOCK_WEATHER) {
                pending.chunked(2).forEach { result.add(it) }
                pending.clear()
                result.add(listOf(HomeWidgets.CLOCK_WEATHER))
            } else {
                pending.add(token)
                if (pending.size == 2) {
                    result.add(pending.toList())
                    pending.clear()
                }
            }
        }
        if (pending.isNotEmpty()) result.add(pending.toList())
        result
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            if (row.size == 1 && row[0] == HomeWidgets.CLOCK_WEATHER) {
                ClockWeatherCard(
                    modifier = Modifier.fillMaxWidth(),
                    accent = accent,
                    weather = clockWeather,
                    active = active,
                    onClockClick = onClockClick,
                    onWeatherClick = onWeatherClick
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { token ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val tileModifier = Modifier.fillMaxWidth()
                            when (token) {
                                HomeWidgets.CLOCK_TILE -> IosClockTile(tileModifier, active = active, onClick = onClockClick)
                                HomeWidgets.CLOCK_DIGITAL -> ClockWidget(modifier = tileModifier, active = active, onClick = onClockClick)
                                HomeWidgets.WEATHER_TILE -> IosWeatherTile(weather = weather, modifier = tileModifier, onWeatherClick = onWeatherClick)
                                else -> IosWeatherForecastTile(weather = weather, modifier = tileModifier, onWeatherClick = onWeatherClick)
                            }
                            Spacer(Modifier.height(5.dp))
                            // Same style as app icon labels on the home screen.
                            Text(
                                text = when (token) {
                                    HomeWidgets.WEATHER_TILE -> weatherLabel
                                    HomeWidgets.WEATHER_FORECAST -> weatherLabel
                                    else -> clockLabel
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = (11 * LocalLabelScale.current).sp
                                ),
                                color = LocalLabelColor.current ?: MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private const val CLOCK_DIAL_TICKS = 60

/**
 * Square clock widget: dark translucent dial, 60 ticks along the perimeter (elapsed seconds light up clockwise
 * from the top, the rest stay dim), big Barlow Condensed time in the center and the date below it.
 */
@Composable
fun ClockWidget(
    modifier: Modifier = Modifier,
    active: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val is24 = android.text.format.DateFormat.is24HourFormat(context)
    val locale = LocalLocale.current.platformLocale
    val zone = remember { ZoneId.systemDefault() }
    val timeFormatter = remember(is24, locale) {
        DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", locale)
    }
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)
    }
    val timeText = remember {
        mutableStateOf(Instant.ofEpochMilli(System.currentTimeMillis()).atZone(zone).format(timeFormatter))
    }
    val dateText = remember {
        mutableStateOf(Instant.ofEpochMilli(System.currentTimeMillis()).atZone(zone).format(dateFormatter))
    }
    val second = remember { mutableIntStateOf(((System.currentTimeMillis() / 1000L) % 60L).toInt()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, active, is24, locale) {
        if (!active) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = System.currentTimeMillis()
                // The draw phase reads this state, so a new second repaints the dial without recomposition.
                second.intValue = ((now / 1000L) % 60L).toInt()
                val zoned = Instant.ofEpochMilli(now).atZone(zone)
                val nextTime = zoned.format(timeFormatter)
                if (nextTime != timeText.value) timeText.value = nextTime
                val nextDate = zoned.format(dateFormatter)
                if (nextDate != dateText.value) dateText.value = nextDate
                delay((1000L - (now % 1000L)).coerceAtLeast(50L))
            }
        }
    }
    val timeFamily = remember {
        FontFamily(Font(R.font.barlow_condensed_semi_bold, FontWeight.SemiBold))
    }
    val clockDescription = stringResource(R.string.widget_clock_a11y, timeText.value)
    val openLabel = stringResource(R.string.widget_clock_open)
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(percent = 18))
            .semantics { contentDescription = clockDescription }
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClickLabel = openLabel, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .drawWithCache {
                val side = size.minDimension
                val radius = side * 0.18f
                val inset = side * 0.05f
                val tickLength = side * 0.06f
                val tickWidth = side * 0.012f
                val innerRadius = radius - inset
                val left = inset
                val top = inset
                val right = size.width - inset
                val bottom = size.height - inset
                val cx = size.width / 2f
                // Anchor path: the inset rounded rect, starting at the top centre and going clockwise.
                val path = Path().apply {
                    moveTo(cx, top)
                    lineTo(right - innerRadius, top)
                    arcTo(Rect(right - 2f * innerRadius, top, right, top + 2f * innerRadius), -90f, 90f, false)
                    lineTo(right, bottom - innerRadius)
                    arcTo(Rect(right - 2f * innerRadius, bottom - 2f * innerRadius, right, bottom), 0f, 90f, false)
                    lineTo(left + innerRadius, bottom)
                    arcTo(Rect(left, bottom - 2f * innerRadius, left + 2f * innerRadius, bottom), 90f, 90f, false)
                    lineTo(left, top + innerRadius)
                    arcTo(Rect(left, top, left + 2f * innerRadius, top + 2f * innerRadius), 180f, 90f, false)
                    lineTo(cx, top)
                    close()
                }
                val measure = PathMeasure()
                measure.setPath(path, false)
                val perimeter = measure.length
                val center = Offset(size.width / 2f, size.height / 2f)
                val ticks = List(CLOCK_DIAL_TICKS) { i ->
                    val point = measure.getPosition(perimeter * i / CLOCK_DIAL_TICKS)
                    val dx = center.x - point.x
                    val dy = center.y - point.y
                    val length = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
                    point to Offset(point.x + dx / length * tickLength, point.y + dy / length * tickLength)
                }
                val dialCorner = CornerRadius(radius)
                onDrawBehind {
                    val elapsed = second.intValue
                    drawRoundRect(color = WidgetColors.DialFill.copy(alpha = 0.9f), cornerRadius = dialCorner)
                    ticks.forEachIndexed { index, (start, end) ->
                        drawLine(
                            color = Color.White.copy(alpha = if (index <= elapsed) 1f else 0.25f),
                            start = start,
                            end = end,
                            strokeWidth = tickWidth,
                            cap = StrokeCap.Round
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val sidePx = with(density) { maxWidth.toPx() }
        val timeSize = with(density) { (sidePx * 0.32f).toSp() }
        val dateSize = with(density) { (sidePx * 0.07f).toSp() }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = timeText.value,
                color = Color.White,
                fontFamily = timeFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = timeSize,
                lineHeight = timeSize,
                letterSpacing = 0.sp,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false
            )
            Spacer(Modifier.height(with(density) { (sidePx * 0.015f).toDp() }))
            Text(
                text = dateText.value,
                color = Color.White.copy(alpha = 0.70f),
                fontSize = dateSize,
                lineHeight = dateSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000, widthDp = 160, heightDp = 160)
@Composable
private fun ClockWidgetPreview() {
    MaterialTheme {
        Box(modifier = Modifier.size(160.dp)) {
            ClockWidget(modifier = Modifier.fillMaxSize())
        }
    }
}

/** Analog clock tile with a soft gradient face and rounded hands. */
@Composable
fun IosClockTile(modifier: Modifier = Modifier, active: Boolean = true, onClick: (() -> Unit)? = null) {
    val effects = LocalEffectsEnabled.current
    val nowMs by produceState(initialValue = System.currentTimeMillis(), active) {
        if (!active) return@produceState
        while (true) {
            val current = System.currentTimeMillis()
            value = current
            val period = if (effects) 1000L else 60_000L
            delay((period - (current % period)).coerceAtLeast(200L))
        }
    }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val clockContext = LocalContext.current
    val clockIs24 = android.text.format.DateFormat.is24HourFormat(clockContext)
    val clockLocale = LocalLocale.current.platformLocale
    val clockTime = remember(nowMs, clockIs24, clockLocale) {
        Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern(if (clockIs24) "HH:mm" else "h:mm", clockLocale))
    }
    val clockDescription = stringResource(R.string.widget_clock_a11y, clockTime)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .semantics { contentDescription = clockDescription }
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        onClickLabel = stringResource(R.string.widget_clock_open),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .iosGlassSurface(cornerRadius = AppShapes.Xl, strong = true)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        val faceCenter = WidgetColors.ClockFaceCenter
        val faceEdge = if (dark) WidgetColors.ClockFaceEdgeDark else WidgetColors.ClockFaceEdgeLight
        val inkColor = WidgetColors.ClockInk
        val accentColor = WidgetColors.ClockAccent
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 1.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(faceCenter, faceEdge),
                    center = Offset(center.x - radius * 0.25f, center.y - radius * 0.3f),
                    radius = radius * 1.45f
                ),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.07f),
                radius = radius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            // 12 hour ticks: longer and bolder at 12 / 3 / 6 / 9.
            for (i in 0 until 12) {
                val angle = Math.toRadians(i * 30.0 - 90.0)
                val major = i % 3 == 0
                val inner = radius * if (major) 0.79f else 0.85f
                val outer = radius * 0.93f
                val dx = cos(angle).toFloat()
                val dy = sin(angle).toFloat()
                drawLine(
                    color = inkColor.copy(alpha = if (major) 0.88f else 0.48f),
                    start = Offset(center.x + dx * inner, center.y + dy * inner),
                    end = Offset(center.x + dx * outer, center.y + dy * outer),
                    strokeWidth = if (major) 2.6.dp.toPx() else 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            fun hand(angleDeg: Float, lengthFactor: Float, widthDp: Float, color: Color, alpha: Float = 1f) {
                val angle = Math.toRadians(angleDeg.toDouble() - 90.0)
                val dx = cos(angle).toFloat()
                val dy = sin(angle).toFloat()
                drawLine(
                    color = color.copy(alpha = alpha),
                    start = center,
                    end = Offset(center.x + dx * radius * lengthFactor, center.y + dy * radius * lengthFactor),
                    strokeWidth = widthDp.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            val hour = ((nowMs / 3_600_000L) % 24L).toInt()
            val minute = ((nowMs / 60_000L) % 60L).toInt()
            val second = ((nowMs / 1000L) % 60L).toInt()
            val hourAngle = ((hour % 12) + minute / 60f) * 30f
            val minuteAngle = (minute + second / 60f) * 6f
            hand(hourAngle, 0.46f, 4.4f, inkColor)
            hand(minuteAngle, 0.68f, 3.2f, inkColor)
            if (effects) {
                hand(second * 6f, 0.77f, 1.6f, accentColor)
            }
            drawCircle(color = WidgetColors.ClockPivot, radius = 4.6.dp.toPx(), center = center)
            drawCircle(color = inkColor, radius = 3.4.dp.toPx(), center = center)
            if (effects) {
                drawCircle(color = accentColor, radius = 1.8.dp.toPx(), center = center)
            }
        }
    }
}

/** iOS-style weather tile: city, large thin temperature, condition and the day low/high on a sky gradient. */
@Composable
fun IosWeatherTile(
    weather: WeatherData?,
    modifier: Modifier = Modifier,
    onWeatherClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(30.dp)
    if (weather == null) {
        Column(
            modifier = modifier
                .aspectRatio(1f)
                .iosGlassSurface(cornerRadius = AppShapes.Xl, strong = true)
                .widgetSheen(cornerRadius = AppShapes.Xl, glow = Color.White, glowAlpha = 0.26f)
                .padding(15.dp)
        ) {
            Spacer(Modifier.weight(1f))
            Text(
                text = "—°",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 44.sp,
                fontWeight = FontWeight.Normal
            )
        }
        return
    }
    val nextCityLabel = stringResource(R.string.widget_weather_details)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Brush.verticalGradient(weatherTileColors(weather.code, weather.day)))
            .then(
                if (onWeatherClick != null) {
                    Modifier.clickable(onClickLabel = nextCityLabel, onClick = onWeatherClick)
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = weather.city,
                    color = Color.White.copy(alpha = 0.96f),
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                weather.aqi?.let { aqi ->
                    Box(
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.widget_weather_aqi, aqi),
                            color = Color.White.copy(alpha = 0.94f),
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            Text(
                text = weather.temperature.toString() + "°",
                color = Color.White,
                fontSize = 42.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-1.5).sp,
                style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
            Spacer(Modifier.weight(1f))
            Image(
                painter = painterResource(weatherIconRes(weather.code, weather.day)),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = weatherCondition(weather.code),
                color = Color.White.copy(alpha = 0.95f),
                fontSize = 13.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            weather.feelsLike?.let { feels ->
                Text(
                    text = stringResource(R.string.widget_weather_feels_short, formatWeatherTemperature(feels)),
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = stringResource(R.string.widget_weather_low_high, weather.min, weather.max),
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** iOS-style forecast weather tile: current temperature with high/low and the next four days. */
@Composable
fun IosWeatherForecastTile(
    weather: WeatherData?,
    modifier: Modifier = Modifier,
    onWeatherClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(30.dp)
    if (weather == null) {
        Box(
            modifier = modifier
                .aspectRatio(1f)
                .iosGlassSurface(cornerRadius = AppShapes.Xl, strong = true)
                .widgetSheen(cornerRadius = AppShapes.Xl, glow = Color.White, glowAlpha = 0.26f)
                .padding(13.dp)
        ) {
            Text(
                text = "—°",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 40.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }
        return
    }
    val nextCityLabel = stringResource(R.string.widget_weather_details)
    val locale = LocalLocale.current.platformLocale
    val days = remember(weather.forecast, locale) {
        weather.forecast.drop(1).take(4).mapNotNull { day ->
            val label = runCatching {
                LocalDate.parse(day.date).dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            }.getOrNull()?.trimEnd('.')?.replaceFirstChar { it.titlecase(locale) } ?: return@mapNotNull null
            label to day
        }
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Brush.verticalGradient(weatherTileColors(weather.code, weather.day)))
            .then(
                if (onWeatherClick != null) {
                    Modifier.clickable(onClickLabel = nextCityLabel, onClick = onWeatherClick)
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 11.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = weather.city,
                        color = Color.White.copy(alpha = 0.96f),
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    weather.feelsLike?.let { feels ->
                        Text(
                            text = stringResource(R.string.widget_weather_feels_short, formatWeatherTemperature(feels)),
                            color = Color.White.copy(alpha = 0.84f),
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                Image(
                    painter = painterResource(weatherIconRes(weather.code, weather.day)),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = weather.temperature.toString() + "°",
                    color = Color.White,
                    fontSize = 34.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-1).sp,
                    style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f)
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.widget_weather_high_short, weather.max),
                        color = Color.White.copy(alpha = 0.95f),
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = stringResource(R.string.widget_weather_low_short, weather.min),
                        color = Color.White.copy(alpha = 0.95f),
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                days.forEach { (label, day) ->
                    val dayDescription = stringResource(
                        R.string.widget_weather_day_a11y,
                        label,
                        weatherCondition(day.code),
                        day.max,
                        day.min
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) { contentDescription = dayDescription },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            color = Color.White.copy(alpha = 0.95f),
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.width(32.dp)
                        )
                        Image(
                            painter = painterResource(weatherIconRes(day.code, true)),
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = day.min.toString(),
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = day.max.toString() + "°",
                            color = Color.White.copy(alpha = 0.96f),
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/** Vertical sky gradient for the weather tiles: deeper on top, lighter near the bottom by day; deep at night. */
private fun weatherTileColors(code: Int, day: Boolean): List<Color> {
    val g = WeatherGradients.widget(code, day)
    return if (day) {
        listOf(lerp(g[1], g[2], 0.35f), g[1], lerp(g[0], Color.White, 0.14f))
    } else {
        listOf(g[2], g[1], g[0])
    }
}
