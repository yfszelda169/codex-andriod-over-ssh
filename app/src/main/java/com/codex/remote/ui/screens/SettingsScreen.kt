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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.codex.remote.domain.AppUiState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow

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
) {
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
            SettingsRow(
                icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(22.dp)) },
                title = "根目录",
                subtitle = state.projectRoot,
                onClick = onOpenRootPicker,
            )
            HorizontalDivider(Modifier.padding(start = 56.dp))
            SettingsSectionLabel("关于")
            SettingsRow(
                icon = { Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(22.dp)) },
                title = "客户端版本",
                subtitle = "0.1.2 汉化版",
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
private fun SettingsSectionLabel(text: String) {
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
                maxLines = 1,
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
