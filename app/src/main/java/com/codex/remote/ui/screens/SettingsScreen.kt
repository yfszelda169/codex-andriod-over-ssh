package com.codex.remote.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.DataSaverOn
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.codex.remote.BuildConfig
import com.codex.remote.domain.AppFontSettings
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.ConnectionStatus
import com.codex.remote.domain.DataSaverMode
import com.codex.remote.domain.allowsFullAccessPermission
import com.codex.remote.domain.isDataSaverActive
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onOpenConnections: () -> Unit,
    onOpenRootPicker: () -> Unit,
    onNavigateRootPicker: (String) -> Unit,
    onChooseRoot: (String) -> Unit,
    onCloseRootPicker: () -> Unit,
    onOpenRemoteSettings: () -> Unit,
    onSaveFontSettings: (AppFontSettings) -> Unit,
    onSetDataSaverMode: (DataSaverMode) -> Unit,
) {
    var showFontSettings by remember { mutableStateOf(false) }
    var showDataSaverSettings by remember { mutableStateOf(false) }
    val fullAccessAllowed = when {
        state.connectionStatus != ConnectionStatus.CONNECTED -> null
        else -> state.permissionProfiles.allowsFullAccessPermission()
    }
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            SettingsSectionLabel("连接")
            SettingsRow(
                icon = { Icon(Icons.Outlined.Computer, contentDescription = null, modifier = Modifier.size(22.dp)) },
                title = "远程主机",
                subtitle = state.activeConnection
                    ?.let { "${it.name} · ${it.username}@${it.host}" }
                    ?: "管理 SSH 主机与凭据",
                onClick = onOpenConnections,
            )
            HorizontalDivider(Modifier.padding(start = 56.dp))
            SettingsSectionLabel("本地设置")
            SettingsRow(
                icon = { Icon(Icons.Outlined.TextFields, contentDescription = null, modifier = Modifier.size(22.dp)) },
                title = "字号",
                subtitle = fontSettingsSummary(state.fontSettings),
                onClick = { showFontSettings = true },
            )
            HorizontalDivider(Modifier.padding(start = 56.dp))
            SettingsRow(
                icon = { Icon(Icons.Outlined.DataSaverOn, contentDescription = null, modifier = Modifier.size(22.dp)) },
                title = "省流模式",
                subtitle = dataSaverSummary(state),
                onClick = { showDataSaverSettings = true },
            )
            HorizontalDivider(Modifier.padding(start = 56.dp))
            SettingsSwitchRow(
                icon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(22.dp)) },
                title = "完全访问权限",
                subtitle = when (fullAccessAllowed) {
                    null -> "连接后读取远端 Codex 主机设置"
                    true -> "跟随远端主机 · 已开启，输入区会显示“完全访问”"
                    false -> "跟随远端主机 · 已关闭，输入区已隐藏“完全访问”"
                },
                checked = fullAccessAllowed == true,
            )
            HorizontalDivider(Modifier.padding(start = 56.dp))
            SettingsSectionLabel("远端设置")
            SettingsRow(
                icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(22.dp)) },
                title = "根目录",
                subtitle = state.projectRoot,
                onClick = onOpenRootPicker,
            )
            HorizontalDivider(Modifier.padding(start = 56.dp))
            SettingsRow(
                icon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(22.dp)) },
                title = "远端设置",
                subtitle = state.remoteConfig
                    ?.let { "${it.model.ifBlank { "默认模型" }} · ${it.approvalPolicy}" }
                    ?: "模型、审批、功能开关（远端全局）",
                onClick = onOpenRemoteSettings,
            )
            HorizontalDivider(Modifier.padding(start = 56.dp))
            SettingsSectionLabel("关于")
            SettingsRow(
                icon = { Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(22.dp)) },
                title = "客户端版本",
                subtitle = "${BuildConfig.VERSION_NAME} 汉化版",
                onClick = null,
            )
            SettingsRow(
                icon = { Spacer(Modifier.width(22.dp)) },
                title = "远端 Codex",
                subtitle = state.remoteServer?.codexVersion?.takeIf { it.isNotBlank() }
                    ?.let { "Codex $it" }
                    ?: "未连接",
                onClick = null,
            )
        }
    }

    if (state.isRootPickerOpen) {
        RootPickerDialog(
            state = state,
            onNavigate = onNavigateRootPicker,
            onChoose = onChooseRoot,
            onDismiss = onCloseRootPicker,
        )
    }
    if (showFontSettings) {
        FontSettingsDialog(
            settings = state.fontSettings,
            onDismiss = { showFontSettings = false },
            onSave = {
                onSaveFontSettings(it)
                showFontSettings = false
            },
        )
    }
    if (showDataSaverSettings) {
        DataSaverSettingsDialog(
            mode = state.dataSaverMode,
            isActive = state.isDataSaverActive,
            onDismiss = { showDataSaverSettings = false },
            onSelect = {
                onSetDataSaverMode(it)
                showDataSaverSettings = false
            },
        )
    }
}

private fun fontSettingsSummary(settings: AppFontSettings): String = listOf(
    "界面 ${fontPercent(settings.interfaceScale)}",
    "列表 ${fontPercent(settings.threadListScale)}",
    "对话 ${fontPercent(settings.conversationScale)}",
    "输入 ${fontPercent(settings.composerScale)}",
).joinToString(" · ")

private fun fontPercent(scale: Float): String = "${(scale * 100).roundToInt()}%"

private fun dataSaverSummary(state: AppUiState): String = when (state.dataSaverMode) {
    DataSaverMode.OFF -> "关闭 · 使用完整会话和历史"
    DataSaverMode.CELLULAR -> if (state.isDataSaverActive) {
        "移动数据已生效 · 首批会话 · 最近 2 轮 · 图片手动下载"
    } else {
        "仅移动数据 · 当前 Wi‑Fi 使用完整模式"
    }
    DataSaverMode.ALWAYS -> "始终生效 · 首批会话 · 最近 2 轮 · 图片手动下载"
}

@Composable
private fun DataSaverSettingsDialog(
    mode: DataSaverMode,
    isActive: Boolean,
    onDismiss: () -> Unit,
    onSelect: (DataSaverMode) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("省流模式") },
        text = {
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                Text(
                    if (isActive) {
                        "当前已生效：首批最多 100 个会话、最近 2 轮历史、归档不自动加载、远端图片需手动下载。"
                    } else {
                        "减少移动网络下的会话、历史和图片传输；Wi‑Fi 默认不启用。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DataSaverOption(
                    title = "关闭",
                    subtitle = "加载完整会话列表和自动图片",
                    selected = mode == DataSaverMode.OFF,
                    onClick = { onSelect(DataSaverMode.OFF) },
                )
                DataSaverOption(
                    title = "仅移动数据",
                    subtitle = "推荐；Wi‑Fi 下仍使用完整模式",
                    selected = mode == DataSaverMode.CELLULAR,
                    onClick = { onSelect(DataSaverMode.CELLULAR) },
                )
                DataSaverOption(
                    title = "始终开启",
                    subtitle = "Wi‑Fi 和移动数据都限制传输",
                    selected = mode == DataSaverMode.ALWAYS,
                    onClick = { onSelect(DataSaverMode.ALWAYS) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun DataSaverOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(6.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FontSettingsDialog(
    settings: AppFontSettings,
    onDismiss: () -> Unit,
    onSave: (AppFontSettings) -> Unit,
) {
    var interfaceScale by remember(settings) { mutableFloatStateOf(settings.interfaceScale) }
    var threadListScale by remember(settings) { mutableFloatStateOf(settings.threadListScale) }
    var conversationScale by remember(settings) { mutableFloatStateOf(settings.conversationScale) }
    var composerScale by remember(settings) { mutableFloatStateOf(settings.composerScale) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("字号") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "分别调整各区域的文字大小，保存后立即应用。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FontScaleSlider("界面文字", interfaceScale) { interfaceScale = it }
                FontScaleSlider("会话列表", threadListScale) { threadListScale = it }
                FontScaleSlider("对话内容", conversationScale) { conversationScale = it }
                FontScaleSlider("输入框", composerScale) { composerScale = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        AppFontSettings(
                            interfaceScale = interfaceScale,
                            threadListScale = threadListScale,
                            conversationScale = conversationScale,
                            composerScale = composerScale,
                        ),
                    )
                },
            ) { Text("保存") }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = {
                        interfaceScale = 1f
                        threadListScale = 1f
                        conversationScale = 1f
                        composerScale = 1f
                    },
                ) { Text("恢复默认") }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        },
    )
}

@Composable
private fun FontScaleSlider(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                fontPercent(value),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = { onValueChange((it * 20).roundToInt() / 20f) },
            valueRange = AppFontSettings.MIN_SCALE..AppFontSettings.MAX_SCALE,
        )
    }
}

@Composable
private fun RootPickerDialog(
    state: AppUiState,
    onNavigate: (String) -> Unit,
    onChoose: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val currentPath = state.rootPickerPath ?: state.projectRoot
    val parentPath = remoteParentPath(currentPath)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置根目录") },
        text = {
            Column {
                Text(
                    currentPath,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                when {
                    state.isRootPickerLoading -> Row(
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) { androidx.compose.material3.CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) }
                    state.rootPickerError != null -> Column(Modifier.fillMaxWidth().heightIn(min = 110.dp)) {
                        Text(state.rootPickerError, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { onNavigate(currentPath) }) { Text("重试") }
                    }
                    else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                        if (parentPath != null) {
                            item(key = "parent") {
                                RootPathRow("..") { onNavigate(parentPath) }
                            }
                        }
                        items(state.rootPickerEntries, key = { it.name }) { entry ->
                            RootPathRow(entry.name) { onNavigate(appendRemotePath(currentPath, entry.name)) }
                        }
                        if (state.rootPickerEntries.isEmpty() && parentPath == null) {
                            item { Text("该文件夹为空", Modifier.padding(vertical = 20.dp)) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onChoose(currentPath) }, enabled = !state.isRootPickerLoading) {
                Text("设为此根目录")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun RootPathRow(name: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(name, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun SettingsSectionLabel(text: String) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 18.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SettingsRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onClick != null) {
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    checked: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
        )
    }
}
