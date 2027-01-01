package com.gathin.phonehome.ui.senior

import com.gathin.phonehome.ui.theme.SeniorPaletteColors
import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.gathin.phonehome.R
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.AppLock
import com.gathin.phonehome.data.model.PinThrottle
import com.gathin.phonehome.data.model.SENIOR_EMERGENCY_NUMBER
import com.gathin.phonehome.data.model.SeniorModeConfig
import com.gathin.phonehome.data.model.SeniorScheme
import com.gathin.phonehome.data.model.SeniorSize
import com.gathin.phonehome.data.weather.WeatherData
import com.gathin.phonehome.data.weather.iconRes
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.gathin.phonehome.ui.components.AppIcon
import com.gathin.phonehome.ui.components.LocalIconShape
import com.gathin.phonehome.ui.components.iconShapeFor
import com.gathin.phonehome.ui.components.PinDialog
import com.gathin.phonehome.ui.components.rememberContentPadding

data class SeniorPalette(
    val background: Color,
    val card: Color,
    val border: Color,
    val text: Color,
    val accent: Color,
    val accentText: Color
)

private data class SeniorMetrics(
    val icon: Dp,
    val label: TextUnit,
    val padding: Dp,
    val gap: Dp,
    val action: TextUnit
)

private fun metrics(size: SeniorSize): SeniorMetrics = when (size) {
    SeniorSize.LARGE -> SeniorMetrics(64.dp, 20.sp, 12.dp, 10.dp, 18.sp)
    SeniorSize.EXTRA_LARGE -> SeniorMetrics(72.dp, 22.sp, 14.dp, 12.dp, 20.sp)
    SeniorSize.MAXIMUM -> SeniorMetrics(80.dp, 24.sp, 16.dp, 14.dp, 22.sp)
}

fun seniorPalette(scheme: SeniorScheme, systemDark: Boolean): SeniorPalette {
    val dark = when (scheme) {
        SeniorScheme.LIGHT -> false
        SeniorScheme.DARK -> true
        SeniorScheme.SYSTEM -> systemDark
    }
    return if (dark) {
        SeniorPalette(
            background = SeniorPaletteColors.DarkBackground,
            card = SeniorPaletteColors.DarkCard,
            border = SeniorPaletteColors.DarkBorder,
            text = SeniorPaletteColors.DarkText,
            accent = SeniorPaletteColors.DarkAccent,
            accentText = SeniorPaletteColors.DarkAccentText
        )
    } else {
        SeniorPalette(
            background = SeniorPaletteColors.LightBackground,
            card = SeniorPaletteColors.LightCard,
            border = SeniorPaletteColors.LightBorder,
            text = SeniorPaletteColors.LightText,
            accent = SeniorPaletteColors.LightAccent,
            accentText = SeniorPaletteColors.LightAccentText
        )
    }
}

@Composable
fun SeniorHomeScreen(
    config: SeniorModeConfig,
    apps: List<AppInfo>,
    allApps: List<AppInfo>,
    weather: WeatherData?,
    onLaunch: (AppInfo) -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = seniorPalette(config.scheme, isSystemInDarkTheme())
    val tileMetrics = metrics(config.size)
    val context = LocalContext.current
    val resources = LocalResources.current
    val noCallPermissionText = stringResource(R.string.senior_no_call_permission)
    var showAllApps by rememberSaveable { mutableStateOf(false) }
    var pendingNumber by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmCallNumber by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmCallLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var pinDialogOpen by rememberSaveable { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }
    val pinWrongText = stringResource(R.string.pin_error_wrong)

    val callPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val number = pendingNumber
        pendingNumber = null
        if (number != null) {
            if (granted) startCall(context, number) else {
                Toast.makeText(context, noCallPermissionText, Toast.LENGTH_LONG).show()
                startDial(context, number)
            }
        }
    }

    fun call(number: String) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startCall(context, number)
        } else {
            pendingNumber = number
            callPermission.launch(Manifest.permission.CALL_PHONE)
        }
    }

    BackHandler(enabled = showAllApps) { showAllApps = false }

    val contentPadding = rememberContentPadding(720, 16)
    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        if (showAllApps) {
            SeniorAllApps(
                apps = allApps,
                palette = palette,
                onLaunch = { app ->
                    showAllApps = false
                    onLaunch(app)
                },
                onClose = { showAllApps = false }
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = contentPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    SeniorClock(palette, weather)
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SeniorActionCard(
                            title = stringResource(R.string.senior_action_phone),
                            icon = Icons.Filled.Call,
                            palette = palette,
                            metrics = tileMetrics,
                            modifier = Modifier.weight(1f),
                            onClick = { openDialer(context) }
                        )
                        SeniorActionCard(
                            title = stringResource(R.string.senior_action_messages),
                            icon = Icons.AutoMirrored.Filled.Chat,
                            palette = palette,
                            metrics = tileMetrics,
                            modifier = Modifier.weight(1f),
                            onClick = { openMessages(context) }
                        )
                    }
                }
                if (apps.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.senior_empty_apps),
                            color = palette.text,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 24.dp)
                        )
                    }
                } else {
                    items(apps.chunked(2), key = { row -> row.joinToString(",") { it.packageName } }) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(tileMetrics.gap)
                        ) {
                            row.forEach { app ->
                                SeniorAppTile(
                                    app = app,
                                    metrics = tileMetrics,
                                    palette = palette,
                                    onClick = { onLaunch(app) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                items(config.contacts.filter { it.number.isNotBlank() }, key = { "contact:" + it.number }) { contact ->
                    SeniorActionCard(
                        title = stringResource(R.string.senior_call_contact, contact.label),
                        icon = Icons.Filled.Phone,
                        palette = palette,
                        metrics = tileMetrics,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            confirmCallNumber = contact.number
                            confirmCallLabel = contact.label
                        }
                    )
                }
                if (config.sosEnabled) {
                    item {
                        SeniorSosButton(
                            palette = palette,
                            metrics = tileMetrics,
                            onClick = {
                                confirmCallNumber = SENIOR_EMERGENCY_NUMBER
                                confirmCallLabel = null
                            }
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FlashlightButton(palette, tileMetrics, Modifier.weight(1f))
                        RingerButton(palette, tileMetrics, Modifier.weight(1f))
                    }
                }
                if (!config.hideOtherApps) {
                    item {
                        SeniorWideButton(
                            title = stringResource(R.string.senior_all_apps),
                            icon = Icons.Filled.Apps,
                            palette = palette,
                            metrics = tileMetrics,
                            onClick = { showAllApps = true }
                        )
                    }
                }
                item {
                    SeniorSettingsButton(
                        palette = palette,
                        onOpen = {
                            if (config.settingsPinRequired) {
                                pinError = null
                                pinDialogOpen = true
                            } else {
                                onOpenSettings()
                            }
                        }
                    )
                }
            }
        }
    }

    confirmCallNumber?.let { number ->
        val label = confirmCallLabel
        val sos = label == null
        AlertDialog(
            onDismissRequest = { confirmCallNumber = null; confirmCallLabel = null },
            containerColor = palette.card,
            titleContentColor = palette.text,
            textContentColor = palette.text,
            title = {
                Text(stringResource(if (sos) R.string.senior_sos_confirm_title else R.string.senior_call_confirm_title))
            },
            text = {
                Text(
                    if (sos) stringResource(R.string.senior_sos_confirm_text)
                    else label + "\n" + number,
                    fontSize = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmCallNumber = null
                    confirmCallLabel = null
                    call(number)
                }) {
                    Text(
                        stringResource(if (sos) R.string.senior_sos_confirm_call else R.string.senior_call_confirm),
                        color = palette.accent,
                        fontSize = 18.sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmCallNumber = null; confirmCallLabel = null }) {
                    Text(stringResource(R.string.settings_cancel), color = palette.text, fontSize = 18.sp)
                }
            }
        )
    }

    if (pinDialogOpen) {
        PinDialog(
            title = stringResource(R.string.senior_pin_enter_title),
            confirmLabel = stringResource(R.string.settings_open),
            message = stringResource(R.string.senior_pin_enter_message),
            error = pinError,
            onDismiss = { pinDialogOpen = false; pinError = null },
            onConfirm = { pin ->
                val now = System.currentTimeMillis()
                val waitMs = PinThrottle.remainingLockMs(now)
                if (waitMs > 0) {
                    pinError = resources.getString(R.string.pin_error_throttled, ((waitMs + 999) / 1000).toInt())
                } else if (AppLock.matches(pin, config.settingsPinHash)) {
                    PinThrottle.recordSuccess()
                    pinDialogOpen = false
                    pinError = null
                    onOpenSettings()
                } else {
                    val penalty = PinThrottle.recordFailure(now)
                    pinError = if (penalty > 0) {
                        resources.getString(R.string.pin_error_throttled, (penalty / 1000).toInt())
                    } else {
                        pinWrongText
                    }
                }
            }
        )
    }
}

@Composable
private fun SeniorSosButton(
    palette: SeniorPalette,
    metrics: SeniorMetrics,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SeniorPaletteColors.SosRed)
            .border(2.dp, palette.border, RoundedCornerShape(18.dp))
            .clickable(onClickLabel = stringResource(R.string.senior_sos_button), onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.senior_sos_button),
            color = Color.White,
            fontSize = (metrics.action.value + 6f).sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun SeniorClock(palette: SeniorPalette, weather: WeatherData?) {
    val locale = remember { Locale("ru", "RU") }
    val timeFormat = remember(locale) { SimpleDateFormat("HH:mm", locale) }
    val dateFormat = remember(locale) { SimpleDateFormat("EEEE, d MMMM", locale) }
    var now by remember { mutableStateOf(Date()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000)
        }
    }

    val dateText = dateFormat.format(now).replaceFirstChar { char ->
        if (char.isLowerCase()) char.titlecase(locale) else char.toString()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = timeFormat.format(now),
                color = palette.text,
                fontSize = 54.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            if (weather != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Image(
                        painter = painterResource(weather.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = (if (weather.temperature > 0) "+" else "") +
                                weather.temperature + "°",
                            color = palette.text,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = weather.city,
                            color = palette.text.copy(alpha = 0.85f),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        weather.feelsLike?.let { feels ->
                            Text(
                                text = stringResource(R.string.widget_weather_feels_like, feels),
                                color = palette.text.copy(alpha = 0.8f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = dateText,
            color = palette.text,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun SeniorAppTile(
    app: AppInfo,
    metrics: SeniorMetrics,
    palette: SeniorPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.card)
            .border(2.dp, palette.border, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = metrics.padding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(
            app = app,
            contentDescription = app.label,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(metrics.icon)
                .clip(iconShapeFor(LocalIconShape.current, metrics.icon))
        )
        Spacer(Modifier.height(8.dp))
        AutoFitLabel(
            text = app.label,
            maxSize = metrics.label,
            color = palette.text
        )
    }
}

@Composable
private fun AutoFitLabel(
    text: String,
    maxSize: TextUnit,
    color: Color
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
            .toInt()
            .coerceAtLeast(1)
        val fit = remember(text, widthPx, maxSize) {
            fitLabel(measurer, text, widthPx, maxSize)
        }
        Text(
            text = text,
            color = color,
            fontSize = fit.first,
            lineHeight = (fit.first.value * 1.12f).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.sp,
            textAlign = TextAlign.Center,
            maxLines = fit.second,
            overflow = TextOverflow.Visible,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private const val MIN_LABEL_SIZE = 14f

private fun fitLabel(
    measurer: TextMeasurer,
    text: String,
    widthPx: Int,
    maxSize: TextUnit
): Pair<TextUnit, Int> {
    var value = maxSize.value
    while (value >= MIN_LABEL_SIZE) {
        val size = value.sp
        val layout = measurer.measure(
            text = AnnotatedString(text),
            style = TextStyle(fontSize = size, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
            overflow = TextOverflow.Clip,
            constraints = Constraints(maxWidth = (widthPx * 0.96f).toInt().coerceAtLeast(1))
        )
        if (layout.lineCount <= 1) return size to 1
        value -= 1f
    }
    value = maxSize.value
    while (value >= MIN_LABEL_SIZE) {
        val size = value.sp
        val layout = measurer.measure(
            text = AnnotatedString(text),
            style = TextStyle(fontSize = size, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
            overflow = TextOverflow.Clip,
            constraints = Constraints(maxWidth = (widthPx * 0.96f).toInt().coerceAtLeast(1))
        )
        if (layout.lineCount <= 2) return size to 2
        value -= 1f
    }
    return MIN_LABEL_SIZE.sp to 2
}

@Composable
private fun SeniorActionCard(
    title: String,
    icon: ImageVector,
    palette: SeniorPalette,
    metrics: SeniorMetrics,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.card)
            .border(2.dp, palette.border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) palette.accent else palette.text,
            modifier = Modifier.size(30.dp)
        )
        Spacer(Modifier.width(8.dp))
        val measurer = rememberTextMeasurer()
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val widthPx = with(LocalDensity.current) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
            val fitSize = remember(title, widthPx, metrics.action) {
                var value = metrics.action.value
                var result = MIN_LABEL_SIZE
                while (value >= MIN_LABEL_SIZE) {
                    val layout = measurer.measure(
                        text = AnnotatedString(title),
                        style = TextStyle(fontSize = value.sp, fontWeight = FontWeight.Bold),
                        overflow = TextOverflow.Clip,
                        constraints = Constraints(maxWidth = widthPx)
                    )
                    if (layout.lineCount <= 1) {
                        result = value
                        break
                    }
                    value -= 1f
                }
                result.sp
            }
            Text(
                text = title,
                color = palette.text,
                fontSize = fitSize,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start
            )
        }
    }
}

@Composable
private fun SeniorWideButton(
    title: String,
    icon: ImageVector,
    palette: SeniorPalette,
    metrics: SeniorMetrics,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.card)
            .border(2.dp, palette.border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.text,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            color = palette.text,
            fontSize = metrics.action,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun SeniorSettingsButton(
    palette: SeniorPalette,
    onOpen: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.card)
            .border(2.dp, palette.border, RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val released = withTimeoutOrNull(3000L) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: return@withTimeoutOrNull true
                            if (change.changedToUpIgnoreConsumed()) return@withTimeoutOrNull true
                        }
                        @Suppress("UNREACHABLE_CODE")
                        true
                    }
                    if (released == null) onOpen()
                }
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = null,
            tint = palette.text,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = stringResource(R.string.settings_title),
                color = palette.text,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = stringResource(R.string.senior_settings_hold_hint),
                color = palette.text.copy(alpha = 1.0f),
                fontSize = 16.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FlashlightButton(palette: SeniorPalette, metrics: SeniorMetrics, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val flashlightUnavailableText = stringResource(R.string.senior_flashlight_unavailable)
    val flashlightErrorText = stringResource(R.string.senior_flashlight_error)
    val manager = remember {
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    }
    var enabled by remember { mutableStateOf(false) }
    val hasFlash = remember { context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_CAMERA_FLASH) }

    fun torchId(): String? {
        val cm = manager ?: return null
        return runCatching {
            cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    DisposableEffect(manager) {
        val m = manager
        if (m == null) return@DisposableEffect onDispose { }
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, torchEnabled: Boolean) {
                if (cameraId == torchId()) enabled = torchEnabled
            }
        }
        m.registerTorchCallback(callback, null)
        onDispose { m.unregisterTorchCallback(callback) }
    }

    SeniorActionCard(
        title = stringResource(R.string.senior_flashlight),
        icon = Icons.Filled.FlashlightOn,
        active = enabled,
        palette = palette,
        metrics = metrics,
        modifier = modifier,
        onClick = {
            if (!hasFlash || torchId() == null) {
                Toast.makeText(context, flashlightUnavailableText, Toast.LENGTH_LONG).show()
                return@SeniorActionCard
            }
            val id = torchId() ?: return@SeniorActionCard
            val target = !enabled
            if (runCatching { manager?.setTorchMode(id, target) }.isFailure) {
                Toast.makeText(context, flashlightErrorText, Toast.LENGTH_LONG).show()
            } else {
                enabled = target
            }
        }
    )
}

@Composable
private fun RingerButton(palette: SeniorPalette, metrics: SeniorMetrics, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val volumeErrorText = stringResource(R.string.senior_volume_error)
    val audio = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var loud by remember {
        mutableStateOf(
            audio?.ringerMode == AudioManager.RINGER_MODE_NORMAL &&
                (audio?.getStreamVolume(AudioManager.STREAM_RING) ?: 0) > 0
        )
    }

    DisposableEffect(audio) {
        val manager = audio
        if (manager == null) return@DisposableEffect onDispose { }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                loud = manager.ringerMode == AudioManager.RINGER_MODE_NORMAL &&
                    manager.getStreamVolume(AudioManager.STREAM_RING) > 0
            }
        }
        ContextCompat.registerReceiver(
            context, receiver,
            IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    SeniorActionCard(
        title = stringResource(R.string.senior_volume),
        icon = Icons.AutoMirrored.Filled.VolumeUp,
        active = loud,
        palette = palette,
        metrics = metrics,
        modifier = modifier,
        onClick = {
            val manager = audio ?: return@SeniorActionCard
            try {
                val max = manager.getStreamMaxVolume(AudioManager.STREAM_RING)
                if (loud) {
                    manager.setStreamVolume(AudioManager.STREAM_RING, (max * 0.4f).toInt(), 0)
                    loud = false
                } else {
                    manager.ringerMode = AudioManager.RINGER_MODE_NORMAL
                    manager.setStreamVolume(AudioManager.STREAM_RING, max, 0)
                    loud = true
                }
            } catch (e: SecurityException) {
                Toast.makeText(context, volumeErrorText, Toast.LENGTH_LONG).show()
            }
        }
    )
}

@Composable
private fun SeniorAllApps(
    apps: List<AppInfo>,
    palette: SeniorPalette,
    onLaunch: (AppInfo) -> Unit,
    onClose: () -> Unit
) {
    val contentPadding = rememberContentPadding(720, 16)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = contentPadding, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SeniorActionCard(
                title = stringResource(R.string.settings_back),
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                palette = palette,
                metrics = metrics(SeniorSize.LARGE),
                modifier = Modifier.weight(1f),
                onClick = onClose
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(apps, key = { it.packageName }) { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.card)
                        .border(2.dp, palette.border, RoundedCornerShape(16.dp))
                        .clickable { onLaunch(app) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(
                        app = app,
                        contentDescription = app.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = app.label,
                        color = palette.text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun startCall(context: Context, number: String) {
    val uri = ("tel:" + Uri.encode(number)).toUri()
    val intent = Intent(Intent.ACTION_CALL, uri)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(intent) }.isFailure) {
        startDial(context, number)
    }
}

private fun startDial(context: Context, number: String) {
    val uri = ("tel:" + Uri.encode(number)).toUri()
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun openDialer(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun openMessages(context: Context) {
    val messaging = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_APP_MESSAGING)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(messaging) }.isFailure) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, "sms:".toUri())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
