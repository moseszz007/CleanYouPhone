package com.gathin.phonehome.ui.components

import com.gathin.phonehome.ui.theme.DialogInk
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gathin.phonehome.R
import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.data.weather.WeatherDay
import com.gathin.phonehome.data.weather.conditionRes
import com.gathin.phonehome.data.weather.formatWeatherTemperature
import com.gathin.phonehome.data.weather.weatherIconRes
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * In-app detailed weather sheet opened by tapping the weather part of the clock/weather card
 * or a weather tile: current conditions, feel-like, day range, multi-day forecast and quick
 * city switching (when several cities are configured).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherDetailDialog(
    weather: WeatherData?,
    cities: List<String>,
    activeCity: String?,
    onSelectCity: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val contentColor = if (dark) Color.White else DialogInk
    GlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.weather_details_title),
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_close), color = contentColor)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (weather == null) {
                    Text(
                        text = stringResource(R.string.dashboard_weather_unavailable),
                        color = contentColor.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(weatherIconRes(weather.code, weather.day)),
                            contentDescription = null,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = weather.city,
                                color = contentColor,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = (if (weather.temperature > 0) "+" else "") + weather.temperature + "°",
                                color = contentColor,
                                fontSize = 40.sp,
                                lineHeight = 42.sp,
                                fontWeight = FontWeight.Normal,
                                style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                    Text(
                        text = stringResource(weather.conditionRes()),
                        color = contentColor.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Spacer(Modifier.size(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        weather.feelsLike?.let { feels ->
                            WeatherChip(
                                text = stringResource(
                                    R.string.widget_weather_feels_short,
                                    formatWeatherTemperature(feels)
                                ),
                                color = contentColor
                            )
                        }
                        weather.aqi?.let { aqi ->
                            WeatherChip(
                                text = stringResource(R.string.widget_weather_aqi, aqi),
                                color = contentColor
                            )
                        }
                        WeatherChip(
                            text = stringResource(R.string.widget_weather_hi_lo, weather.max, weather.min),
                            color = contentColor
                        )
                    }
                    if (weather.forecast.isNotEmpty()) {
                        Spacer(Modifier.size(14.dp))
                        Text(
                            text = stringResource(R.string.weather_forecast_title),
                            color = contentColor.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Spacer(Modifier.size(4.dp))
                        val locale = LocalLocale.current.platformLocale
                        val formatter = remember(locale) {
                            DateTimeFormatter.ofPattern("EEE, d MMM", locale)
                        }
                        weather.forecast.take(7).forEach { day ->
                            ForecastRow(day = day, formatter = formatter, color = contentColor)
                        }
                    }
                }
                if (cities.size > 1) {
                    Spacer(Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.weather_cities_title),
                        color = contentColor.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(Modifier.size(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cities.forEach { city ->
                            val active = city == activeCity
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                        else Color.White.copy(alpha = 0.10f)
                                    )
                                    .clickable(
                                        onClickLabel = stringResource(R.string.action_select),
                                        role = Role.Button
                                    ) { onSelectCity(city) }
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = city,
                                    color = contentColor,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun WeatherChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = color.copy(alpha = 0.9f),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun ForecastRow(
    day: WeatherDay,
    formatter: DateTimeFormatter,
    color: Color
) {
    val label = remember(day.date, formatter) {
        runCatching {
            formatter.format(LocalDate.parse(day.date)).replaceFirstChar { it.titlecase() }
        }.getOrDefault(day.date)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Image(
            painter = painterResource(weatherIconRes(day.code, true)),
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${day.max}° / ${day.min}°",
            color = color,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
