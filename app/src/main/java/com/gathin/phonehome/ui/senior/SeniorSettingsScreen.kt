package com.gathin.phonehome.ui.senior

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.gathin.phonehome.R
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.SeniorModeConfig
import com.gathin.phonehome.data.model.SeniorScheme
import com.gathin.phonehome.data.model.SeniorSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.gathin.phonehome.ui.components.GlassSwitch
import com.gathin.phonehome.ui.components.PinDialog
import com.gathin.phonehome.ui.components.rememberContentPadding

@Composable
fun SeniorSettingsScreen(
    config: SeniorModeConfig,
    apps: List<AppInfo>,
    onBack: () -> Unit,
    onEnabled: (Boolean) -> Unit,
    onSize: (SeniorSize) -> Unit,
    onScheme: (SeniorScheme) -> Unit,
    onPackages: (List<String>) -> Unit,
    onAddContact: (String, String) -> Unit,
    onRemoveContact: (String) -> Unit,
    onSetPin: (String) -> Unit,
    onClearPin: () -> Unit,
    onLockEditing: (Boolean) -> Unit,
    onHideOtherApps: (Boolean) -> Unit,
    onSosEnabled: (Boolean) -> Unit
) {
    val palette = seniorPalette(config.scheme, androidx.compose.foundation.isSystemInDarkTheme())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var contactName by remember { mutableStateOf("") }
    var contactNumber by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf<String?>(null) }
    val contactReadFailedHint = stringResource(R.string.senior_settings_contact_read_failed)
    val contactsDeniedHint = stringResource(R.string.senior_settings_contacts_permission_denied)
    val invalidNumberHint = stringResource(R.string.senior_settings_invalid_number)
    val addedHint = stringResource(R.string.senior_settings_contact_added)
    val limitHint = pluralStringResource(
        R.plurals.senior_settings_contacts_limit,
        SeniorModeConfig.MAX_CONTACTS,
        SeniorModeConfig.MAX_CONTACTS
    )
    val pinSavedHint = stringResource(R.string.senior_pin_saved)
    val pinClearedHint = stringResource(R.string.senior_pin_cleared)
    var pinDialogOpen by remember { mutableStateOf(false) }
    var pinHint by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBack)

    val pickContact = rememberLauncherForActivityResult(
        ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) { readContact(context, uri) }
                if (result != null) {
                    contactName = result.first
                    contactNumber = result.second
                    hint = null
                } else {
                    hint = contactReadFailedHint
                }
            }
        }
    }

    val contactPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pickContact.launch(null)
        } else {
            hint = contactsDeniedHint
        }
    }

    val selectedApps = config.packages.mapNotNull { pkg ->
        apps.firstOrNull { it.packageName == pkg }
    }
    val otherApps = apps.filter { it.packageName !in config.packages }

    fun addPackage(packageName: String) {
        if (packageName !in config.packages) onPackages(config.packages + packageName)
    }

    fun removePackage(packageName: String) {
        onPackages(config.packages - packageName)
    }

    fun movePackage(visibleIndex: Int, delta: Int) {
        val visible = config.packages.filter { pkg -> apps.any { it.packageName == pkg } }
        val target = visibleIndex + delta
        if (visibleIndex !in visible.indices || target !in visible.indices) return
        val moved = visible.toMutableList().apply { add(target, removeAt(visibleIndex)) }
        val invisible = config.packages.filterNot { pkg -> apps.any { it.packageName == pkg } }
        onPackages(moved + invisible)
    }

    val contentPadding = rememberContentPadding(720, 0)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = contentPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.senior_settings_back),
                    tint = palette.text
                )
            }
            Text(
                text = stringResource(R.string.senior_settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SwitchRow(
                    title = stringResource(R.string.senior_settings_enable),
                    checked = config.enabled,
                    onChange = onEnabled,
                    palette = palette
                )
            }

            item { SectionTitle(stringResource(R.string.senior_settings_section_size), palette) }
            item {
                OptionRow(stringResource(R.string.senior_settings_size_large), config.size == SeniorSize.LARGE, palette) {
                    onSize(SeniorSize.LARGE)
                }
            }
            item {
                OptionRow(stringResource(R.string.senior_settings_size_extra_large), config.size == SeniorSize.EXTRA_LARGE, palette) {
                    onSize(SeniorSize.EXTRA_LARGE)
                }
            }
            item {
                OptionRow(stringResource(R.string.senior_settings_size_maximum), config.size == SeniorSize.MAXIMUM, palette) {
                    onSize(SeniorSize.MAXIMUM)
                }
            }

            item { SectionTitle(stringResource(R.string.senior_settings_section_scheme), palette) }
            item {
                OptionRow(stringResource(R.string.senior_settings_scheme_light), config.scheme == SeniorScheme.LIGHT, palette) {
                    onScheme(SeniorScheme.LIGHT)
                }
            }
            item {
                OptionRow(stringResource(R.string.senior_settings_scheme_dark), config.scheme == SeniorScheme.DARK, palette) {
                    onScheme(SeniorScheme.DARK)
                }
            }
            item {
                OptionRow(stringResource(R.string.senior_settings_scheme_system), config.scheme == SeniorScheme.SYSTEM, palette) {
                    onScheme(SeniorScheme.SYSTEM)
                }
            }

            item { SectionTitle(stringResource(R.string.senior_settings_section_apps), palette) }
            item {
                Text(
                    text = stringResource(R.string.senior_settings_apps_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 16.sp,
                    color = palette.text
                )
            }
            itemsIndexed(selectedApps, key = { _, it -> "sel:" + it.packageName }) { index, app ->
                SelectedAppRow(
                    app = app,
                    palette = palette,
                    canMoveUp = index > 0,
                    canMoveDown = index < selectedApps.size - 1,
                    onMoveUp = { movePackage(index, -1) },
                    onMoveDown = { movePackage(index, 1) },
                    onRemove = { removePackage(app.packageName) }
                )
            }
            items(otherApps, key = { "all:" + it.packageName }) { app ->
                AvailableAppRow(app = app, onAdd = { addPackage(app.packageName) }, palette = palette)
            }

            item { SectionTitle(stringResource(R.string.senior_settings_section_contact), palette) }
            items(config.contacts, key = { "contact:" + it.number }) { contact ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = listOfNotNull(contact.name?.takeIf { it.isNotBlank() }, contact.number)
                            .joinToString(" — "),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.text,
                        fontSize = 18.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            hint = null
                            onRemoveContact(contact.number)
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = palette.accent)
                    ) {
                        Text(stringResource(R.string.senior_settings_contact_remove))
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = contactNumber,
                    onValueChange = {
                        contactNumber = it
                        contactName = ""
                        hint = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.senior_settings_phone_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.READ_CONTACTS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                pickContact.launch(null)
                            } else {
                                contactPermission.launch(Manifest.permission.READ_CONTACTS)
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = palette.accent)
                    ) {
                        Text(stringResource(R.string.senior_settings_pick_contact))
                    }
                    TextButton(
                        onClick = {
                            val normalized = SeniorModeConfig.normalizeContactNumber(contactNumber)
                            if (normalized.length < 5) {
                                hint = invalidNumberHint
                            } else {
                                val exists = config.contacts.any {
                                    SeniorModeConfig.normalizeContactNumber(it.number) == normalized
                                }
                                if (!exists && config.contacts.size >= SeniorModeConfig.MAX_CONTACTS) {
                                    hint = limitHint
                                } else {
                                    onAddContact(contactName.trim(), normalized)
                                    contactName = ""
                                    contactNumber = ""
                                    hint = addedHint
                                }
                            }
                        },
                        enabled = contactNumber.trim().isNotEmpty(),
                        colors = ButtonDefaults.textButtonColors(contentColor = palette.accent)
                    ) {
                        Text(
                            stringResource(
                                if (config.contacts.isEmpty()) R.string.senior_settings_save
                                else R.string.senior_settings_contact_add
                            )
                        )
                    }
                }
            }
            hint?.let { text ->
                item {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 16.sp,
                        color = palette.accent
                    )
                }
            }

            item { SectionTitle(stringResource(R.string.senior_settings_section_protection), palette) }
            item {
                SwitchRow(
                    title = stringResource(R.string.senior_settings_lock_editing),
                    checked = config.lockEditing,
                    onChange = onLockEditing,
                    palette = palette
                )
            }
            item {
                SwitchRow(
                    title = stringResource(R.string.senior_settings_hide_others),
                    checked = config.hideOtherApps,
                    onChange = onHideOtherApps,
                    palette = palette
                )
            }
            item {
                SwitchRow(
                    title = stringResource(R.string.senior_settings_sos),
                    checked = config.sosEnabled,
                    onChange = onSosEnabled,
                    palette = palette
                )
            }
            item {
                Text(
                    text = stringResource(R.string.senior_settings_pin_title),
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.text
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            pinHint = null
                            pinDialogOpen = true
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = palette.accent)
                    ) {
                        Text(
                            stringResource(
                                if (config.settingsPinRequired) R.string.senior_settings_pin_change
                                else R.string.senior_settings_pin_set
                            )
                        )
                    }
                    if (config.settingsPinRequired) {
                        TextButton(
                            onClick = {
                                onClearPin()
                                pinHint = pinClearedHint
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = palette.accent)
                        ) {
                            Text(stringResource(R.string.senior_settings_pin_remove))
                        }
                    }
                }
            }
            pinHint?.let { text ->
                item {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 16.sp,
                        color = palette.accent
                    )
                }
            }

            item {
                Text(
                    text = stringResource(R.string.senior_settings_access_hint),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 16.sp,
                    color = palette.text
                )
            }
        }
    }

    if (pinDialogOpen) {
        PinDialog(
            title = stringResource(R.string.senior_settings_pin_set_title),
            confirmLabel = stringResource(R.string.settings_save),
            message = stringResource(R.string.senior_settings_pin_message),
            onDismiss = { pinDialogOpen = false },
            onConfirm = { pin ->
                onSetPin(pin)
                pinDialogOpen = false
                pinHint = pinSavedHint
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String, palette: SeniorPalette) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = palette.text,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    palette: SeniorPalette
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.border, shape)
            .clickable { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.text
        )
        Spacer(Modifier.width(12.dp))
        GlassSwitch(
            checked = checked,
            onCheckedChange = onChange,
            accent = palette.accent,
            knobColor = palette.accentText,
            trackOff = palette.border.copy(alpha = 0.30f)
        )
    }
}

@Composable
private fun OptionRow(
    title: String,
    selected: Boolean,
    palette: SeniorPalette,
    onSelect: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.border, shape)
            .clickable(onClickLabel = stringResource(R.string.action_select), onClick = onSelect)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(
                selectedColor = palette.accent,
                unselectedColor = palette.border
            )
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.text
        )
    }
}

@Composable
private fun SelectedAppRow(
    app: AppInfo,
    palette: SeniorPalette,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.border, shape)
            .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = true,
            onCheckedChange = { if (!it) onRemove() },
            colors = CheckboxDefaults.colors(checkedColor = palette.accent)
        )
        Text(
            text = app.label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.text,
            maxLines = 2
        )
        IconButton(onClick = onMoveUp, enabled = canMoveUp) {
            Icon(
                imageVector = Icons.Filled.ArrowUpward,
                contentDescription = stringResource(R.string.senior_settings_move_up),
                tint = if (canMoveUp) {
                    palette.text
                } else {
                    palette.text.copy(alpha = 0.3f)
                }
            )
        }
        IconButton(onClick = onMoveDown, enabled = canMoveDown) {
            Icon(
                imageVector = Icons.Filled.ArrowDownward,
                contentDescription = stringResource(R.string.senior_settings_move_down),
                tint = if (canMoveDown) {
                    palette.text
                } else {
                    palette.text.copy(alpha = 0.3f)
                }
            )
        }
    }
}

@Composable
private fun AvailableAppRow(app: AppInfo, onAdd: () -> Unit, palette: SeniorPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClickLabel = stringResource(R.string.action_add), onClick = onAdd)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = false,
            onCheckedChange = { if (it) onAdd() },
            colors = CheckboxDefaults.colors(checkedColor = palette.accent)
        )
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.text,
            maxLines = 2
        )
    }
}

private fun readContact(context: Context, uri: Uri): Pair<String, String>? {
    val contactId = runCatching { ContentUris.parseId(uri) }.getOrNull() ?: return null
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER
    )
    val selection = ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?"
    return runCatching {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            selection,
            arrayOf(contactId.toString()),
            "${ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY} DESC, " +
                "${ContactsContract.CommonDataKinds.Phone.IS_PRIMARY} DESC"
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val name = cursor.getString(0) ?: ""
                val number = cursor.getString(1) ?: ""
                if (number.isNotBlank()) name to number else null
            } else {
                null
            }
        }
    }.getOrNull()
}
