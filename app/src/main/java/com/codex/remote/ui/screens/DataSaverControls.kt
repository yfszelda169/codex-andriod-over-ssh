package com.codex.remote.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.codex.remote.domain.CustomDataSaverSettings
import com.codex.remote.domain.DataSaverBackgroundPolicy
import com.codex.remote.domain.DataSaverImagePolicy
import com.codex.remote.ui.theme.CodexRadius

@Composable
internal fun CustomDataSaverSettingsForm(
    settings: CustomDataSaverSettings,
    onSettingsChange: (CustomDataSaverSettings) -> Unit,
    onInputValidityChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val normalized = settings.normalized()
    var threadPageSizeValid by remember { mutableStateOf(true) }
    var uploadFileLimitValid by remember { mutableStateOf(true) }
    LaunchedEffect(threadPageSizeValid, uploadFileLimitValid) {
        onInputValidityChange(threadPageSizeValid && uploadFileLimitValid)
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DataSaverSettingsGroup("会话与同步") {
            DataSaverChoiceRow(
                title = "首屏会话数",
                subtitle = "进入应用时最多加载多少条",
                value = if (normalized.threadPageSize == 0) {
                    "全部"
                } else {
                    "${normalized.threadPageSize} 条"
                },
                choices = listOf(10, 15, 20, 50, 100, 0),
                label = { if (it == 0) "全部" else "$it 条" },
                onSelect = { onSettingsChange(normalized.copy(threadPageSize = it)) },
            )
            if (normalized.threadPageSize != 0) {
                DataSaverNumberRow(
                    title = "手动填写会话数",
                    subtitle = "10–100 条；需要全部请选择上方“全部”",
                    value = normalized.threadPageSize,
                    range = 10..100,
                    suffix = "条",
                    onValueChange = {
                        onSettingsChange(normalized.copy(threadPageSize = it))
                    },
                    onValidityChange = { threadPageSizeValid = it },
                )
            }
            DataSaverChoiceRow(
                title = "初始对话历史",
                subtitle = "打开会话时预取最近几轮",
                value = "${normalized.historyTurns} 轮",
                choices = listOf(1, 2, 3, 5),
                label = { "$it 轮" },
                onSelect = { onSettingsChange(normalized.copy(historyTurns = it)) },
            )
        }

        DataSaverSettingsGroup("图片与文件") {
            DataSaverChoiceRow(
                title = "自动加载图片",
                subtitle = "超出限制时显示手动下载按钮",
                value = normalized.imagePolicy.label(),
                choices = DataSaverImagePolicy.entries,
                label = { it.label() },
                onSelect = { onSettingsChange(normalized.copy(imagePolicy = it)) },
            )
            DataSaverSwitchRow(
                title = "大文件下载确认",
                subtitle = "传输前先显示远端文件大小",
                checked = normalized.confirmLargeFiles,
                onCheckedChange = {
                    onSettingsChange(normalized.copy(confirmLargeFiles = it))
                },
            )
            DataSaverNumberRow(
                title = "文件上传大小上限",
                subtitle = "单个文件从手机上传到远端的最大值",
                value = normalized.uploadFileLimitMb,
                range = 1..200,
                suffix = "MB",
                onValueChange = {
                    onSettingsChange(normalized.copy(uploadFileLimitMb = it))
                },
                onValidityChange = { uploadFileLimitValid = it },
            )
        }

        DataSaverSettingsGroup("后台与缓存") {
            DataSaverChoiceRow(
                title = "后台自动刷新",
                subtitle = "在省电与实时性之间取舍",
                value = normalized.backgroundPolicy.label(),
                choices = DataSaverBackgroundPolicy.entries,
                label = { it.label() },
                onSelect = { onSettingsChange(normalized.copy(backgroundPolicy = it)) },
            )
            DataSaverChoiceRow(
                title = "元数据缓存",
                subtitle = "过期后重新拉取会话列表",
                value = "${normalized.metadataCacheDays} 天",
                choices = listOf(1, 7, 30),
                label = { "$it 天" },
                onSelect = { onSettingsChange(normalized.copy(metadataCacheDays = it)) },
            )
        }
    }
}

@Composable
private fun DataSaverSettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
        Column {
            Text(
                title,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            content()
        }
    }
}

@Composable
private fun <T> DataSaverChoiceRow(
    title: String,
    subtitle: String,
    value: String,
    choices: List<T>,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(3.dp))
            Icon(
                Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            choices.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(label(choice)) },
                    onClick = {
                        onSelect(choice)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun DataSaverSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DataSaverNumberRow(
    title: String,
    subtitle: String,
    value: Int,
    range: IntRange,
    suffix: String,
    onValueChange: (Int) -> Unit,
    onValidityChange: (Boolean) -> Unit = {},
) {
    var textValue by remember { mutableStateOf(value.toString()) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(value) {
        if (!focused && textValue.toIntOrNull() != value) {
            textValue = value.toString()
            onValidityChange(true)
        }
    }
    val parsedText = textValue.toIntOrNull()
    val invalid = textValue.isNotEmpty() && (parsedText == null || parsedText !in range)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        OutlinedTextField(
            value = textValue,
            onValueChange = { raw ->
                val digits = raw.filter(Char::isDigit).take(4)
                val parsed = digits.toIntOrNull()
                textValue = digits
                if (parsed != null && parsed in range) {
                    onValidityChange(true)
                    onValueChange(parsed)
                } else {
                    onValidityChange(false)
                }
            },
            modifier = Modifier.width(112.dp).onFocusChanged { focusState ->
                focused = focusState.isFocused
                if (!focusState.isFocused) {
                    val parsed = textValue.toIntOrNull()
                    if (parsed == null || parsed !in range) {
                        textValue = value.toString()
                        onValidityChange(true)
                    } else if (parsed != value) {
                        onValueChange(parsed)
                        onValidityChange(true)
                    } else {
                        onValidityChange(true)
                    }
                }
            },
            singleLine = true,
            isError = invalid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            suffix = { Text(suffix) },
        )
    }
}

internal fun DataSaverImagePolicy.label(): String = when (this) {
    DataSaverImagePolicy.NEVER -> "手动"
    DataSaverImagePolicy.WIFI_ONLY -> "仅 Wi‑Fi"
    DataSaverImagePolicy.ALWAYS -> "始终"
}

internal fun DataSaverBackgroundPolicy.label(): String = when (this) {
    DataSaverBackgroundPolicy.NEVER -> "从不"
    DataSaverBackgroundPolicy.WIFI_ONLY -> "仅 Wi‑Fi"
    DataSaverBackgroundPolicy.ALWAYS -> "始终"
}
