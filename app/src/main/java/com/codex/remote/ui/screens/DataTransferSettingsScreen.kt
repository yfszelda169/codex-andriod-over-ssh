package com.codex.remote.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DataSaverOn
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.codex.remote.domain.CustomDataSaverSettings
import com.codex.remote.domain.DataSaverMode
import com.codex.remote.ui.theme.CodexRadius
import com.codex.remote.ui.theme.CodexSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DataTransferSettingsScreen(
    mode: DataSaverMode,
    isActive: Boolean,
    isMeteredNetwork: Boolean,
    customSettings: CustomDataSaverSettings,
    sshKeepAliveSeconds: Int,
    onBack: () -> Unit,
    onSelectMode: (DataSaverMode) -> Unit,
    onSetSshKeepAliveSeconds: (Int) -> Unit,
    onSaveCustomSettings: (CustomDataSaverSettings) -> Unit,
) {
    BackHandler(onBack = onBack)
    var showCustomSettings by remember { mutableStateOf(false) }
    var keepAliveMenuOpen by remember { mutableStateOf(false) }
    if (showCustomSettings) {
        CustomDataTransferSettingsScreen(
            settings = customSettings,
            onBack = { showCustomSettings = false },
            onSave = {
                onSaveCustomSettings(it)
                showCustomSettings = false
            },
        )
        return
    }
    Scaffold(
        modifier = Modifier.testTag("data-transfer-screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("数据传输") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回设置")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = CodexSpacing.pageGutter,
                    top = 8.dp,
                    end = CodexSpacing.pageGutter,
                    bottom = 28.dp,
                )
                .widthIn(max = 840.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = RoundedCornerShape(CodexRadius.small),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Icon(
                        Icons.Outlined.DataSaverOn,
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (isActive) "当前已启用" else "当前未启用",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        transferStatusText(mode, isActive, isMeteredNetwork),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isActive) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "控制手机通过 SSH 拉取的会话、历史、图片和文件。只影响手机侧，不会限制远端 Codex 执行任务。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TransferSectionLabel("传输策略")
            TransferModeCard(
                title = "仅移动数据",
                subtitle = "Wi‑Fi 保持完整体验，使用手机流量时自动限制传输。",
                badge = "推荐",
                selected = mode == DataSaverMode.CELLULAR,
                onClick = { onSelectMode(DataSaverMode.CELLULAR) },
            )
            Spacer(Modifier.height(8.dp))
            TransferModeCard(
                title = "始终开启",
                subtitle = "Wi‑Fi 和移动数据都使用限制后的传输规则。",
                selected = mode == DataSaverMode.ALWAYS,
                onClick = { onSelectMode(DataSaverMode.ALWAYS) },
            )
            Spacer(Modifier.height(8.dp))
            TransferModeCard(
                title = "关闭",
                subtitle = "加载完整会话、历史和自动图片。",
                selected = mode == DataSaverMode.OFF,
                onClick = { onSelectMode(DataSaverMode.OFF) },
            )
            Spacer(Modifier.height(8.dp))
            TransferModeCard(
                title = "自定义",
                subtitle = "分别设置首屏会话、历史、图片、后台刷新和缓存。",
                selected = mode == DataSaverMode.CUSTOM,
                showArrow = true,
                onClick = {
                    onSelectMode(DataSaverMode.CUSTOM)
                    showCustomSettings = true
                },
            )
            Spacer(Modifier.height(18.dp))
            TransferSectionLabel("传输层")
            Surface(
                shape = RoundedCornerShape(CodexRadius.card),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Column {
                        Text("SSH 压缩", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "优先使用 zlib@openssh.com，远端不支持时自动回退。会话文本、代码和日志收益最大；图片、压缩包通常不会再次缩小。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { keepAliveMenuOpen = true },
                shape = RoundedCornerShape(CodexRadius.card),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            ) {
                Box {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("SSH keepalive", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "${keepAliveDescription(sshKeepAliveSeconds)} · ${sshKeepAliveSeconds} 秒",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.Outlined.ArrowDropDown,
                            contentDescription = "选择 keepalive 间隔",
                        )
                    }
                    DropdownMenu(
                        expanded = keepAliveMenuOpen,
                        onDismissRequest = { keepAliveMenuOpen = false },
                    ) {
                        listOf(15, 30, 60, 120).forEach { seconds ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            "$seconds 秒",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                        Text(
                                            keepAliveDescription(seconds),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                                onClick = {
                                    onSetSshKeepAliveSeconds(seconds)
                                    keepAliveMenuOpen = false
                                },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            TransferSectionLabel("缓存与去重")
            Surface(
                shape = RoundedCornerShape(CodexRadius.card),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column {
                        Text("远端文件缓存", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "远端文件大小和修改时间未变时，直接复用手机缓存，不重复下载。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column {
                        Text("重复上传去重", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "相同内容的文件已在远端存在时，跳过再次上传。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(CodexRadius.card),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Text(
                    "当前策略会减少会话、历史和图片传输；切换策略后立即生效，无需重启应用。",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TransferModeCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    badge: String? = null,
    showArrow: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                    badge?.let {
                        Spacer(Modifier.width(7.dp))
                        Surface(
                            shape = RoundedCornerShape(CodexRadius.small),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                it,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (showArrow) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = "设置自定义规则",
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomDataTransferSettingsScreen(
    settings: CustomDataSaverSettings,
    onBack: () -> Unit,
    onSave: (CustomDataSaverSettings) -> Unit,
) {
    BackHandler(onBack = onBack)
    var draft by remember(settings) { mutableStateOf(settings.normalized()) }
    var inputValid by remember { mutableStateOf(true) }
    Scaffold(
        modifier = Modifier.testTag("custom-data-transfer-screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("自定义规则") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回数据传输")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = CodexSpacing.pageGutter,
                        top = 8.dp,
                        end = CodexSpacing.pageGutter,
                        bottom = CodexSpacing.large,
                    )
                    .widthIn(max = 840.dp),
            ) {
                Text(
                    "分别控制手机拉取的内容。自定义模式默认只在移动网络生效，不会限制远端 Codex 执行任务。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                CustomDataSaverSettingsForm(
                    settings = draft,
                    onSettingsChange = { draft = it },
                    onInputValidityChange = { inputValid = it },
                )
            }
            Surface(shadowElevation = 8.dp) {
                Button(
                    onClick = { onSave(draft.normalized()) },
                    enabled = inputValid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .height(50.dp)
                        .testTag("data-transfer-custom-save"),
                    shape = RoundedCornerShape(CodexRadius.card),
                ) {
                    Text("保存自定义规则")
                }
            }
        }
    }
}

@Composable
private fun TransferSectionLabel(text: String) {
    Text(
        text,
        modifier = Modifier.padding(top = 24.dp, bottom = 9.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun transferStatusText(
    mode: DataSaverMode,
    isActive: Boolean,
    isMeteredNetwork: Boolean,
): String = when {
    mode == DataSaverMode.OFF -> "关闭，使用完整会话、历史和图片"
    isActive -> if (isMeteredNetwork) "当前移动网络正在应用传输限制" else "当前网络正在应用传输限制"
    mode == DataSaverMode.CELLULAR -> "当前 Wi‑Fi 使用完整模式"
    mode == DataSaverMode.CUSTOM -> "当前网络使用完整模式，自定义规则将在移动网络生效"
    else -> "当前网络未应用传输限制"
}

private fun keepAliveDescription(seconds: Int): String = when (seconds) {
    15 -> "最稳定，后台流量略高"
    30 -> "推荐"
    60 -> "省流量"
    120 -> "极省流量，严格 NAT 环境可能断线"
    else -> "自定义间隔"
}
