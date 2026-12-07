package com.gathin.phonehome.ui.senior

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.SeniorModeConfig
import com.gathin.phonehome.data.model.SeniorScheme
import com.gathin.phonehome.data.model.SeniorSize

@Composable
fun SeniorSettingsScreen(
    config: SeniorModeConfig,
    apps: List<AppInfo>,
    onBack: () -> Unit,
    onEnabled: (Boolean) -> Unit,
    onSize: (SeniorSize) -> Unit,
    onScheme: (SeniorScheme) -> Unit,
    onPackages: (List<String>) -> Unit,
    onContact: (String, String) -> Unit,
    onClearContact: () -> Unit,
    onLockEditing: (Boolean) -> Unit,
    onHideOtherApps: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var contactName by remember(config.contactName) { mutableStateOf(config.contactName ?: "") }
    var contactNumber by remember(config.contactNumber) { mutableStateOf(config.contactNumber ?: "") }
    var hint by remember { mutableStateOf<String?>(null) }

    val pickContact = rememberLauncherForActivityResult(
        ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri != null) {
            val data = readContact(context, uri)
            if (data != null) {
                contactName = data.first
                contactNumber = data.second
                hint = null
                onContact(data.first, data.second)
            } else {
                hint = "Не удалось прочитать номер. Введите его вручную."
            }
        }
    }

    val contactPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pickContact.launch(null)
        } else {
            hint = "Нет доступа к контактам. Введите номер вручную."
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

    fun movePackage(index: Int, delta: Int) {
        val list = config.packages.toMutableList()
        val target = index + delta
        if (index in list.indices && target in list.indices) {
            val item = list.removeAt(index)
            list.add(target, item)
            onPackages(list)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
                    contentDescription = "Назад",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Режим для пожилых",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold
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
                    title = "Включить режим для пожилых",
                    checked = config.enabled,
                    onChange = onEnabled
                )
            }

            item { SectionTitle("Размер элементов") }
            item {
                OptionRow("Крупный", config.size == SeniorSize.LARGE) {
                    onSize(SeniorSize.LARGE)
                }
            }
            item {
                OptionRow("Очень крупный", config.size == SeniorSize.EXTRA_LARGE) {
                    onSize(SeniorSize.EXTRA_LARGE)
                }
            }
            item {
                OptionRow("Максимальный", config.size == SeniorSize.MAXIMUM) {
                    onSize(SeniorSize.MAXIMUM)
                }
            }

            item { SectionTitle("Цветовая схема") }
            item {
                OptionRow("Светлая контрастная", config.scheme == SeniorScheme.LIGHT) {
                    onScheme(SeniorScheme.LIGHT)
                }
            }
            item {
                OptionRow("Тёмная контрастная", config.scheme == SeniorScheme.DARK) {
                    onScheme(SeniorScheme.DARK)
                }
            }
            item {
                OptionRow("Как в системе", config.scheme == SeniorScheme.SYSTEM) {
                    onScheme(SeniorScheme.SYSTEM)
                }
            }

            item { SectionTitle("Приложения на главном") }
            item {
                Text(
                    text = "Отметьте нужные приложения. Стрелками задайте порядок. " +
                        "Если ничего не выбрано, показываются приложения с обычного главного экрана.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(selectedApps, key = { "sel:" + it.packageName }) { app ->
                val index = config.packages.indexOf(app.packageName)
                SelectedAppRow(
                    app = app,
                    canMoveUp = index > 0,
                    canMoveDown = index in 0 until config.packages.lastIndex,
                    onMoveUp = { movePackage(index, -1) },
                    onMoveDown = { movePackage(index, 1) },
                    onRemove = { removePackage(app.packageName) }
                )
            }
            items(otherApps, key = { "all:" + it.packageName }) { app ->
                AvailableAppRow(app = app, onAdd = { addPackage(app.packageName) })
            }

            item { SectionTitle("Быстрый контакт") }
            item {
                OutlinedTextField(
                    value = contactNumber,
                    onValueChange = {
                        contactNumber = it
                        hint = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Номер телефона") },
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
                        }
                    ) {
                        Text("Выбрать из контактов")
                    }
                    TextButton(
                        onClick = {
                            if (contactNumber.isNotBlank()) {
                                onContact(contactName, contactNumber)
                                hint = "Сохранено"
                            } else {
                                hint = "Введите номер телефона."
                            }
                        }
                    ) {
                        Text("Сохранить")
                    }
                }
            }
            if (config.hasContact) {
                item {
                    Text(
                        text = "Контакт: " + (config.contactName ?: config.contactNumber),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                item {
                    TextButton(
                        onClick = {
                            contactName = ""
                            contactNumber = ""
                            hint = null
                            onClearContact()
                        }
                    ) {
                        Text("Удалить быстрый контакт")
                    }
                }
            }
            hint?.let { text ->
                item {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            item { SectionTitle("Защита") }
            item {
                SwitchRow(
                    title = "Запретить редактирование и удаление приложений с рабочего стола",
                    checked = config.lockEditing,
                    onChange = onLockEditing
                )
            }
            item {
                SwitchRow(
                    title = "Скрывать все приложения, кроме выбранных",
                    checked = config.hideOtherApps,
                    onChange = onHideOtherApps
                )
            }

            item {
                Text(
                    text = "Вход в этот экран: удерживайте кнопку «Настройки» 3 секунды " +
                        "на главном экране режима для пожилых.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .clickable { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun OptionRow(title: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .clickable(onClick = onSelect)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SelectedAppRow(
    app: AppInfo,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = true, onCheckedChange = { if (!it) onRemove() })
        Text(
            text = app.label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2
        )
        IconButton(onClick = onMoveUp, enabled = canMoveUp) {
            Icon(
                imageVector = Icons.Filled.ArrowUpward,
                contentDescription = "Выше",
                tint = if (canMoveUp) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                }
            )
        }
        IconButton(onClick = onMoveDown, enabled = canMoveDown) {
            Icon(
                imageVector = Icons.Filled.ArrowDownward,
                contentDescription = "Ниже",
                tint = if (canMoveDown) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                }
            )
        }
    }
}

@Composable
private fun AvailableAppRow(app: AppInfo, onAdd: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onAdd)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = false, onCheckedChange = { if (it) onAdd() })
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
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
            null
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
