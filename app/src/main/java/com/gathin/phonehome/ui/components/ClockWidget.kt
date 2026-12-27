package com.gathin.phonehome.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.data.weather.conditionRes
import com.gathin.phonehome.data.weather.formatWeatherTemperature
import com.gathin.phonehome.data.weather.iconRes
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ClockWidget(
    modifier: Modifier = Modifier,
    glass: Boolean = false,
    accent: Color? = null,
    weather: WeatherData? = null,
    compact: Boolean = false,
    active: Boolean = true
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
    val plate = if (glass) {
        Modifier
            .iosGlassSurface(cornerRadius = 30.dp, accent = accent)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    } else {
        Modifier
    }
    Column(modifier = modifier.then(plate)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = now.format(timeFormatter),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = if (compact) 40.sp else 52.sp,
                    lineHeight = if (compact) 44.sp else 56.sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (weather != null) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .widthIn(max = if (compact) 104.dp else 124.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(weather.iconRes()),
                            contentDescription = stringResource(weather.conditionRes()),
                            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onBackground),
                            modifier = Modifier.size(if (compact) 24.dp else 30.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = (if (weather.temperature > 0) "+" else "") + weather.temperature + "°",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (compact) 24.sp else 30.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1
                        )
                    }
                    weather.feelsLike?.let { feels ->
                        Text(
                            text = stringResource(
                                R.string.widget_weather_feels_short,
                                formatWeatherTemperature(feels)
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = if (compact) 10.sp else 12.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = now.format(dateFormatter),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = if (compact) 12.sp else 15.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (weather != null) {
                Text(
                    text = weather.city,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = if (compact) 12.sp else 14.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}
