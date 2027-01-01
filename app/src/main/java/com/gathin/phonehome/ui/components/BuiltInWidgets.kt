package com.gathin.phonehome.ui.components

import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import com.gathin.phonehome.ui.theme.WeatherGradients
import com.gathin.phonehome.ui.theme.WidgetColors
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gathin.phonehome.R
import com.gathin.phonehome.ui.theme.AppShapes
import com.gathin.phonehome.data.model.HomeWidgets
import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.data.weather.formatWeatherTemperature
import com.gathin.phonehome.data.weather.weatherCondition
import com.gathin.phonehome.data.weather.weatherIconRes
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BuiltInWidgetsColumn(
    widgets: List<String>,
    weather: WeatherData?,
    glass: Boolean,
    accent: Color?,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    onClockClick: (() -> Unit)? = null,
    onWeatherClick: (() -> Unit)? = null
) {
    val smallTokens = setOf(HomeWidgets.CLOCK_TILE, HomeWidgets.CLOCK_DIGITAL, HomeWidgets.WEATHER_TILE)
    val ordered = widgets.distinct().filter { it == HomeWidgets.CLOCK_WEATHER || it in smallTokens }
    if (ordered.isEmpty()) return
    val weatherTileShown = HomeWidgets.WEATHER_TILE in ordered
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
                ClockWidget(
                    modifier = Modifier.fillMaxWidth(),
                    glass = glass,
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
                                HomeWidgets.CLOCK_DIGITAL -> IosDigitalClockTile(weather = clockWeather, modifier = tileModifier, active = active, onClick = onClockClick)
                                else -> IosWeatherTile(weather = weather, modifier = tileModifier, onWeatherClick = onWeatherClick)
                            }
                            Spacer(Modifier.height(5.dp))
                            // Same style as app icon labels on the home screen.
                            Text(
                                text = if (token == HomeWidgets.WEATHER_TILE) weatherLabel else clockLabel,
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

/** Liquid-glass digital clock tile: date, big thin time, weather chip; no per-frame work. */
@Composable
fun IosDigitalClockTile(
    weather: WeatherData?,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val nowMs by produceState(initialValue = System.currentTimeMillis(), active) {
        if (!active) return@produceState
        while (true) {
            val current = System.currentTimeMillis()
            value = current
            val period = 60_000L
            delay((period - (current % period)).coerceAtLeast(500L))
        }
    }
    val context = LocalContext.current
    val is24 = android.text.format.DateFormat.is24HourFormat(context)
    val locale = LocalLocale.current.platformLocale
    val dateTime = remember(nowMs) { Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault()) }
    val timeText = remember(dateTime, is24, locale) {
        dateTime.format(DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", locale))
    }
    val amPm = remember(dateTime, is24, locale) {
        if (is24) "" else dateTime.format(DateTimeFormatter.ofPattern("a", locale))
    }
    val dateText = remember(dateTime, locale) {
        dateTime.format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))
            .replaceFirstChar { it.titlecase(locale) }
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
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
            .then(
                if (LocalShadeGlass.current && MaterialTheme.colorScheme.background.luminance() < 0.5f) {
                    Modifier.shadeGlassSurface(cornerRadius = AppShapes.Xl)
                } else {
                    Modifier.iosGlassSurface(cornerRadius = AppShapes.Xl, strong = true)
                }
            )
            .widgetSheen(cornerRadius = AppShapes.Xl, glow = WidgetColors.ClockTileGlow, glowAlpha = 0.30f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 15.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = dateText.uppercase(locale),
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeText,
                    color = Color.White,
                    fontSize = if (is24) 44.sp else 34.sp,
                    lineHeight = if (is24) 44.sp else 34.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = (-0.5).sp,
                    style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
                if (amPm.isNotEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = amPm,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 5.dp),
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (weather != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(weatherIconRes(weather.code, weather.day)),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = (if (weather.temperature > 0) "+" else "") + weather.temperature + "°",
                        color = Color.White.copy(alpha = 0.94f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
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
            .then(
                if (LocalShadeGlass.current && MaterialTheme.colorScheme.background.luminance() < 0.5f) {
                    Modifier.shadeGlassSurface(cornerRadius = AppShapes.Xl)
                } else {
                    Modifier.iosGlassSurface(cornerRadius = AppShapes.Xl, strong = true)
                }
            )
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
    val gradient = widgetWeatherGradient(weather.code, weather.day)
    val glow = WeatherGradients.widgetGlow(weather.code, weather.day)
    val shadeGlass = LocalShadeGlass.current && MaterialTheme.colorScheme.background.luminance() < 0.5f
    val nextCityLabel = stringResource(R.string.widget_weather_details)
    val effects = LocalEffectsEnabled.current
    val bob = if (effects) {
        val transition = rememberInfiniteTransition(label = "weatherTile")
        transition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "weatherTileBob"
        ).value
    } else {
        0f
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .then(
                if (shadeGlass) {
                    Modifier.shadeGlassSurface(cornerRadius = AppShapes.Xl)
                } else {
                    Modifier
                        .background(Brush.linearGradient(gradient))
                        .widgetSheen(cornerRadius = AppShapes.Xl, glow = Color.White, glowAlpha = 0.30f, sheenAlpha = 0.22f)
                        .border(1.dp, Color.White.copy(alpha = 0.20f), shape)
                }
            )
            .then(
                if (onWeatherClick != null) {
                    Modifier.clickable(onClickLabel = nextCityLabel, onClick = onWeatherClick)
                } else {
                    Modifier
                }
            )
    ) {
        if (!shadeGlass) {
            // Soft sky glow in the corner: warm for the sun, cool for the moon and storms.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(glow.copy(alpha = 0.60f), Color.Transparent),
                                center = Offset(size.width * 0.84f, size.height * 0.12f),
                                radius = size.maxDimension * 0.78f
                            )
                        )
                    }
            )
        }
        // Large translucent weather icon, gently floating when effects are on.
        Image(
            painter = painterResource(weatherIconRes(weather.code, weather.day)),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 14.dp, y = 14.dp)
                .size(98.dp)
                .graphicsLayer {
                    alpha = 0.24f
                    translationY = bob.dp.toPx()
                }
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = weather.city,
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Image(
                    painter = painterResource(weatherIconRes(weather.code, weather.day)),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = (if (weather.temperature > 0) "+" else "") + weather.temperature + "°",
                color = Color.White,
                fontSize = 42.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1).sp,
                style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
            Text(
                text = weatherCondition(weather.code),
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = stringResource(R.string.widget_weather_hi_lo, weather.max, weather.min),
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


private fun widgetWeatherGradient(code: Int, day: Boolean): List<Color> =
    WeatherGradients.widget(code, day)
