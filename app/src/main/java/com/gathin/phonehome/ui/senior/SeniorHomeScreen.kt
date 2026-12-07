package com.gathin.phonehome.ui.senior

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.gathin.phonehome.data.AppInfo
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
    val gap: Dp
)

private fun metrics(size: SeniorSize): SeniorMetrics = when (size) {
    SeniorSize.LARGE -> SeniorMetrics(64.dp, 20.sp, 12.dp, 10.dp)
    SeniorSize.EXTRA_LARGE -> SeniorMetrics(72.dp, 22.sp, 14.dp, 12.dp)
    SeniorSize.MAXIMUM -> SeniorMetrics(80.dp, 24.sp, 16.dp, 14.dp)
}

fun seniorPalette(scheme: SeniorScheme, systemDark: Boolean): SeniorPalette {
    val dark = when (scheme) {
        SeniorScheme.LIGHT -> false
        SeniorScheme.DARK -> true
        SeniorScheme.SYSTEM -> systemDark
    }
    return if (dark) {
        SeniorPalette(
            background = Color(0xFF000000),
            card = Color(0xFF121212),
            border = Color(0xFFFFD60A),
            text = Color(0xFFFFFFFF),
            accent = Color(0xFFFFD60A),
            accentText = Color(0xFF000000)
        )
    } else {
        SeniorPalette(
            background = Color(0xFFFFFFFF),
            card = Color(0xFFFFFFFF),
            border = Color(0xFF000000),
            text = Color(0xFF000000),
            accent = Color(0xFF0A57C2),
            accentText = Color(0xFFFFFFFF)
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
    var showAllApps by remember { mutableStateOf(false) }
    var pendingNumber by remember { mutableStateOf<String?>(null) }

    val callPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val number = pendingNumber
        pendingNumber = null
        if (number != null) {
            if (granted) startCall(context, number) else startDial(context, number)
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

    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            SeniorClock(palette, weather)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SeniorActionCard(
                    title = "Телефон",
                    icon = Icons.Filled.Call,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = { openDialer(context) }
                )
                SeniorActionCard(
                    title = "Сообщения",
                    icon = Icons.Filled.Chat,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = { openMessages(context) }
                )
            }
            Spacer(Modifier.height(8.dp))
            if (apps.isEmpty()) {
                Text(
                    text = "Нет выбранных приложений. Откройте настройки и отметьте нужные.",
                    color = palette.text,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 24.dp)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(tileMetrics.gap),
                    verticalArrangement = Arrangement.spacedBy(tileMetrics.gap)
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        SeniorAppTile(
                            app = app,
                            metrics = tileMetrics,
                            palette = palette,
                            onClick = { onLaunch(app) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (config.hasContact) {
                val number = config.contactNumber ?: ""
                SeniorActionCard(
                    title = "Позвонить: " + (config.contactName ?: number),
                    icon = Icons.Filled.Phone,
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { call(number) }
                )
                Spacer(Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlashlightButton(palette, Modifier.weight(1f))
                RingerButton(palette, Modifier.weight(1f))
            }

            Spacer(Modifier.height(8.dp))

            if (!config.hideOtherApps) {
                SeniorWideButton(
                    title = "Все приложения",
                    icon = Icons.Filled.Apps,
                    palette = palette,
                    onClick = { showAllApps = true }
                )
                Spacer(Modifier.height(8.dp))
            }
            SeniorSettingsButton(
                palette = palette,
                onOpen = onOpenSettings
            )
            Spacer(Modifier.height(6.dp))
        }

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
        }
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
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.card)
            .border(2.dp, palette.border, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = metrics.padding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(metrics.icon)
                .clip(RoundedCornerShape(18.dp))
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
        Text(
            text = title,
            color = palette.text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SeniorWideButton(
    title: String,
    icon: ImageVector,
    palette: SeniorPalette,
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
            fontSize = 20.sp,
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
                text = "Настройки",
                color = palette.text,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = "удерживайте 3 секунды",
                color = palette.text.copy(alpha = 0.75f),
                fontSize = 13.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FlashlightButton(palette: SeniorPalette, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val manager = remember {
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    }
    var enabled by remember { mutableStateOf(false) }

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
        onDispose {
            val id = torchId()
            if (id != null) runCatching { manager?.setTorchMode(id, false) }
        }
    }

    SeniorActionCard(
        title = "Фонарик",
        icon = Icons.Filled.FlashlightOn,
        active = enabled,
        palette = palette,
        modifier = modifier,
        onClick = {
            val id = torchId() ?: return@SeniorActionCard
            val target = !enabled
            if (runCatching { manager?.setTorchMode(id, target) }.isSuccess) {
                enabled = target
            }
        }
    )
}

@Composable
private fun RingerButton(palette: SeniorPalette, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val audio = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var loud by remember {
        mutableStateOf(audio?.ringerMode == AudioManager.RINGER_MODE_NORMAL)
    }

    SeniorActionCard(
        title = "Громкость",
        icon = Icons.Filled.VolumeUp,
        active = loud,
        palette = palette,
        modifier = modifier,
        onClick = {
            val manager = audio ?: return@SeniorActionCard
            val max = manager.getStreamMaxVolume(AudioManager.STREAM_RING)
            if (loud) {
                manager.ringerMode = AudioManager.RINGER_MODE_NORMAL
                manager.setStreamVolume(AudioManager.STREAM_RING, (max * 0.4f).toInt(), 0)
                loud = false
            } else {
                manager.ringerMode = AudioManager.RINGER_MODE_NORMAL
                manager.setStreamVolume(AudioManager.STREAM_RING, max, 0)
                loud = true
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SeniorActionCard(
                title = "Назад",
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                palette = palette,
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
                    Image(
                        bitmap = app.icon,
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
    val uri = Uri.parse("tel:" + Uri.encode(number))
    val intent = Intent(Intent.ACTION_CALL, uri)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(intent) }.isFailure) {
        startDial(context, number)
    }
}

private fun startDial(context: Context, number: String) {
    val uri = Uri.parse("tel:" + Uri.encode(number))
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
                Intent(Intent.ACTION_VIEW, Uri.parse("sms:"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
