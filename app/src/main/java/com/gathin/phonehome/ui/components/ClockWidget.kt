package com.gathin.phonehome.ui.components

import com.gathin.phonehome.ui.theme.WidgetGlow
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gathin.phonehome.R
import com.gathin.phonehome.ui.theme.AppShapes
import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.data.weather.conditionRes
import com.gathin.phonehome.data.weather.formatWeatherTemperature
import com.gathin.phonehome.data.weather.iconRes
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ClockWeatherCard(
    modifier: Modifier = Modifier,
    glass: Boolean = false,
    accent: Color? = null,
    weather: WeatherData? = null,
    compact: Boolean = false,
    active: Boolean = true,
    onClockClick: (() -> Unit)? = null,
    onWeatherClick: (() -> Unit)? = null
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        while (true) {
            val current = LocalDateTime.now()
            now = current
            val millisToNextMinute = 60_000L - (current.second * 1_000L + current.nano / 1_000_000L)
            delay(millisToNextMinute.coerceAtLeast(500L))
        }
    }
    val context = LocalContext.current
    val is24 = android.text.format.DateFormat.is24HourFormat(context)
    val locale = LocalLocale.current.platformLocale
    val timeFormatter = remember(is24, locale) {
        DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm a", locale)
    }
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEE, d MMMM", locale)
    }
    val primary = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val shadeGlass = LocalShadeGlass.current && MaterialTheme.colorScheme.background.luminance() < 0.5f
    val plate = if (glass) {
        Modifier
            .then(
                if (shadeGlass) Modifier.shadeGlassSurface(cornerRadius = AppShapes.Xl, accent = accent)
                else Modifier.iosGlassSurface(cornerRadius = AppShapes.Xl, accent = accent, lens = true)
            )
            .widgetSheen(
                cornerRadius = AppShapes.Xl,
                glow = accent ?: WidgetGlow,
                glowAlpha = 0.24f
            )
            .padding(
                horizontal = if (compact) 16.dp else 20.dp,
                vertical = if (compact) 12.dp else 15.dp
            )
    } else {
        Modifier
    }
    Column(modifier = modifier.then(plate)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (onClockClick != null) {
                            // No own rounded clip here: the clickable box is exactly the text box, so the
                            // 16 dp corner arc sliced the first/last glyph sitting in the corner. The card
                            // itself already clips its content to the big rounded shape.
                            Modifier
                                .clickable(
                                    onClickLabel = stringResource(R.string.widget_clock_open),
                                    onClick = onClockClick
                                )
                        } else {
                            Modifier
                        }
                    )
            ) {
                Text(
                    text = now.format(timeFormatter),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = if (compact) 40.sp else 56.sp,
                        lineHeight = if (compact) 42.sp else 58.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = (-0.5).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = primary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(if (compact) 0.dp else 2.dp))
                Text(
                    text = now.format(dateFormatter),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = if (compact) 11.sp else 14.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.2.sp
                    ),
                    color = secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (weather != null) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .padding(start = 10.dp)
                        .widthIn(max = if (compact) 112.dp else 136.dp)
                        .then(
                            if (onWeatherClick != null) {
                                // Same fix as the clock column: clipping the exact text box with a 16 dp
                                // radius cut the last letter of the city ("Пенза" -> "Пенз|").
                                Modifier
                                    .clickable(
                                        onClickLabel = stringResource(R.string.widget_weather_next_city),
                                        onClick = onWeatherClick
                                    )
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(weather.iconRes()),
                            contentDescription = stringResource(weather.conditionRes()),
                            colorFilter = ColorFilter.tint(primary),
                            modifier = Modifier.size(if (compact) 22.dp else 30.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = (if (weather.temperature > 0) "+" else "") + weather.temperature + "°",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (compact) 24.sp else 34.sp,
                                lineHeight = if (compact) 26.sp else 36.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.5).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = primary,
                            maxLines = 1
                        )
                    }
                    weather.feelsLike?.let { feels ->
                        // Feels-like is secondary data: plain secondary text instead of a pill that
                        // competed with the temperature number (craft floor: hierarchy over decoration).
                        Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
                        Text(
                            text = stringResource(
                                R.string.widget_weather_feels_short,
                                formatWeatherTemperature(feels)
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = if (compact) 10.sp else 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = secondary,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(if (compact) 3.dp else 4.dp))
                    Text(
                        text = weather.city,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = if (compact) 11.sp else 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}
