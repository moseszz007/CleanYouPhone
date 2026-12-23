package com.gathin.phonehome.ui.components

import android.graphics.Canvas
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gathin.phonehome.R
import com.gathin.phonehome.data.model.HomeWidgets
import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.data.weather.weatherCondition
import com.gathin.phonehome.data.weather.weatherIconRes
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BuiltInWidgetsColumn(
    widgets: List<String>,
    weather: WeatherData?,
    glass: Boolean,
    accent: Color?,
    modifier: Modifier = Modifier
) {
    val hasCard = HomeWidgets.CLOCK_WEATHER in widgets
    val hasClock = HomeWidgets.CLOCK_TILE in widgets
    val hasWeather = HomeWidgets.WEATHER_TILE in widgets
    if (!hasCard && !hasClock && !hasWeather) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (hasCard) {
            ClockWidget(
                modifier = Modifier.fillMaxWidth(),
                glass = glass,
                accent = accent,
                weather = weather
            )
        }
        if (hasClock || hasWeather) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hasClock) IosClockTile(Modifier.weight(1f))
                if (hasWeather) IosWeatherTile(weather = weather, modifier = Modifier.weight(1f))
                if (hasClock != hasWeather) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun IosClockTile(modifier: Modifier = Modifier) {
    val effects = LocalEffectsEnabled.current
    val nowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            val current = System.currentTimeMillis()
            value = current
            val period = if (effects) 1000L else 60_000L
            delay((period - (current % period)).coerceAtLeast(200L))
        }
    }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .iosGlassSurface(cornerRadius = 28.dp, strong = true)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        val faceColor = if (dark) Color(0xFFF7F7FA) else Color(0xFFFFFFFF)
        val inkColor = Color(0xFF1C1C1E)
        val accentColor = Color(0xFFFF9F0A)
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 1.dp.toPx()
            drawCircle(color = faceColor, radius = radius, center = center)
            val hour = ((nowMs / 3_600_000L) % 24L).toInt()
            val minute = ((nowMs / 60_000L) % 60L).toInt()
            val second = ((nowMs / 1000L) % 60L).toInt()
            // 12 hour ticks
            for (i in 0 until 12) {
                val angle = Math.toRadians(i * 30.0 - 90.0)
                val major = i % 3 == 0
                val inner = radius * if (major) 0.78f else 0.84f
                val outer = radius * 0.93f
                val dx = cos(angle).toFloat()
                val dy = sin(angle).toFloat()
                drawLine(
                    color = inkColor.copy(alpha = if (major) 0.9f else 0.55f),
                    start = Offset(center.x + dx * inner, center.y + dy * inner),
                    end = Offset(center.x + dx * outer, center.y + dy * outer),
                    strokeWidth = if (major) 2.6.dp.toPx() else 1.3.dp.toPx(),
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
            val hourAngle = ((hour % 12) + minute / 60f) * 30f
            val minuteAngle = (minute + second / 60f) * 6f
            hand(hourAngle, 0.46f, 4.2f, inkColor)
            hand(minuteAngle, 0.68f, 3.0f, inkColor)
            if (effects) {
                hand(second * 6f, 0.76f, 1.4f, accentColor)
            }
            drawCircle(color = inkColor, radius = 3.4.dp.toPx(), center = center)
            if (effects) {
                drawCircle(color = accentColor, radius = 1.8.dp.toPx(), center = center)
            }
        }
    }
}

@Composable
fun IosWeatherTile(weather: WeatherData?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(28.dp)
    if (weather == null) {
        Column(
            modifier = modifier
                .aspectRatio(1f)
                .iosGlassSurface(cornerRadius = 28.dp, strong = true)
                .padding(14.dp)
        ) {
            Text(
                text = "Погода",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                fontSize = 13.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "—°",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold
            )
        }
        return
    }
    val gradient = widgetWeatherGradient(weather.code, weather.day)
    Column(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Brush.linearGradient(gradient))
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = weather.city,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Image(
                painter = painterResource(weatherIconRes(weather.code, weather.day)),
                contentDescription = null,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = "${weather.temperature}°",
            color = Color.White,
            fontSize = 40.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = weatherCondition(weather.code),
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = stringResource(R.string.dashboard_weather_minmax, weather.max, weather.min),
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 11.sp
        )
    }
}

private fun widgetWeatherGradient(code: Int, day: Boolean): List<Color> {
    if (!day) {
        return when {
            code >= 95 -> listOf(Color(0xFF35285F), Color(0xFF171029))
            code in 50..67 || code in 80..84 -> listOf(Color(0xFF243B57), Color(0xFF0F1B2B))
            else -> listOf(Color(0xFF1D2A4A), Color(0xFF0D1324))
        }
    }
    return when {
        code == 0 -> listOf(Color(0xFF3E9BEA), Color(0xFF1D5DA8))
        code == 1 || code == 2 -> listOf(Color(0xFF4E8FC6), Color(0xFF295A86))
        code == 3 -> listOf(Color(0xFF667585), Color(0xFF3A4653))
        code == 45 || code == 48 -> listOf(Color(0xFF77808A), Color(0xFF4A545E))
        code in 50..67 || code in 80..84 -> listOf(Color(0xFF2F6391), Color(0xFF16324F))
        code in 68..79 || code in 85..90 -> listOf(Color(0xFF86AED0), Color(0xFF4C7396))
        code >= 95 -> listOf(Color(0xFF4B3C86), Color(0xFF1D1740))
        else -> listOf(Color(0xFF667585), Color(0xFF3A4653))
    }
}
