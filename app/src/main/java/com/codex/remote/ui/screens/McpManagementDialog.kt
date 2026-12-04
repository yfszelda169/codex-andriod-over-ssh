package com.codex.remote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.codex.remote.domain.RemoteMcpServerConfig
import com.codex.remote.domain.RemoteMcpServerStatus
import com.codex.remote.domain.RemoteMcpTransport
import com.codex.remote.ui.theme.CodexRadius
import com.codex.remote.ui.theme.CodexSpacing
import com.codex.remote.ui.theme.MonoText

@Composable
internal fun McpManagementDialog(
    configs: Map<String, RemoteMcpServerConfig>,
    runtimeServers: List<RemoteMcpServerStatus>,
    isSaving: Boolean,
    saveError: String?,
    onClearSaveError: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Map<String, RemoteMcpServerConfig>, () -> Unit) -> Unit,
) {
    var draftConfigs by remember(configs) { mutableStateOf(configs) }
    var editorTarget by remember { mutableStateOf<RemoteMcpServerConfig?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<RemoteMcpServerConfig?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "关闭 MCP 管理")
                    }
                    Icon(Icons.Outlined.Hub, contentDescription = null, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text("MCP 管理", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${draftConfigs.size} 个已配置服务器 · 修改会写入远端 config.toml",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            onClearSaveError()
                            adding = true
                        },
                        enabled = !isSaving,
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "添加 MCP 服务器")
                    }
                }
                HorizontalDivider()
                if (isSaving) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                saveError?.let { error ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(CodexRadius.card),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            error,
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                if (draftConfigs.isEmpty()) {
                    Box(
                        Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "还没有配置 MCP 服务器，点右上角 + 添加",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(CodexSpacing.pageGutter),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            draftConfigs.values.sortedBy { it.name.lowercase() },
                            key = { it.name },
                        ) { config ->
                            val runtime = runtimeServers.firstOrNull { it.name == config.name }
                            McpManagedServerCard(
                                config = config,
                                runtime = runtime,
                                enabled = !isSaving,
                                onEdit = {
                                    onClearSaveError()
                                    editorTarget = config
                                },
                                onDelete = {
                                    onClearSaveError()
                                    deleteTarget = config
                                },
                                onToggle = { enabled ->
                                    val updated = draftConfigs +
                                        (config.name to config.copy(enabled = enabled))
                                    onSave(updated) { draftConfigs = updated }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (adding || editorTarget != null) {
        McpConfigEditorDialog(
            initial = editorTarget,
            existingNames = draftConfigs.keys,
            isSaving = isSaving,
            saveError = saveError,
            onDismiss = {
                adding = false
                editorTarget = null
            },
            onSave = { config ->
                val oldName = editorTarget?.name
                val updated = draftConfigs.toMutableMap()
                if (oldName != null) updated.remove(oldName)
                updated[config.name] = config
                onSave(updated) {
                    draftConfigs = updated
                    adding = false
                    editorTarget = null
                }
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除 MCP 服务器？") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("将从远端 config.toml 删除 ${target.name} 的配置，不会删除服务器程序本身。")
                    saveError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        val updated = draftConfigs - target.name
                        onSave(updated) {
                            draftConfigs = updated
                            deleteTarget = null
                        }
                    },
                ) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun McpManagedServerCard(
    config: RemoteMcpServerConfig,
    runtime: RemoteMcpServerStatus?,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(config.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        when (config.transport) {
                            RemoteMcpTransport.STDIO -> "stdio · ${config.command}"
                            RemoteMcpTransport.HTTP -> "HTTP · ${config.url}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    runtime?.let {
                        Text(
                            "${it.toolCount} 工具 · ${it.resourceCount} 资源 · ${it.authStatus}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(checked = config.enabled, onCheckedChange = onToggle, enabled = enabled)
                IconButton(onClick = onEdit, enabled = enabled) {
                    Icon(Icons.Outlined.Edit, contentDescription = "编辑 ${config.name}")
                }
                IconButton(onClick = onDelete, enabled = enabled) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除 ${config.name}")
                }
            }
        }
    }
}

@Composable
private fun McpConfigEditorDialog(
    initial: RemoteMcpServerConfig?,
    existingNames: Set<String>,
    isSaving: Boolean,
    saveError: String?,
    onDismiss: () -> Unit,
    onSave: (RemoteMcpServerConfig) -> Unit,
) {
    val base = initial ?: RemoteMcpServerConfig()
    var name by remember(initial?.name) { mutableStateOf(base.name) }
    var enabled by remember(initial?.name) { mutableStateOf(base.enabled) }
    var transport by remember(initial?.name) { mutableStateOf(base.transport) }
    var command by remember(initial?.name) { mutableStateOf(base.command) }
    var args by remember(initial?.name) { mutableStateOf(base.args.joinToString("\n")) }
    var env by remember(initial?.name) { mutableStateOf(joinKeyValues(base.env)) }
    var cwd by remember(initial?.name) { mutableStateOf(base.cwd.orEmpty()) }
    var url by remember(initial?.name) { mutableStateOf(base.url) }
    var bearerEnv by remember(initial?.name) { mutableStateOf(base.bearerTokenEnvVar.orEmpty()) }
    var headers by remember(initial?.name) { mutableStateOf(joinKeyValues(base.httpHeaders)) }
    var envHeaders by remember(initial?.name) { mutableStateOf(joinKeyValues(base.envHttpHeaders)) }
    var attempted by remember(initial?.name) { mutableStateOf(false) }

    val normalizedName = name.trim()
    val duplicate = normalizedName in existingNames && normalizedName != initial?.name
    val nameIssue = normalizedName.isBlank() || !normalizedName.matches(Regex("[A-Za-z0-9_-]+")) || duplicate
    val endpointIssue = if (transport == RemoteMcpTransport.STDIO) {
        command.isBlank()
    } else {
        url.isBlank() || !url.startsWith("http://") && !url.startsWith("https://")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "取消")
                    }
                    Text(
                        if (initial == null) "添加 MCP 服务器" else "编辑 MCP 服务器",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        enabled = !isSaving,
                        onClick = {
                            attempted = true
                            if (!nameIssue && !endpointIssue) {
                                onSave(
                                    base.copy(
                                        name = normalizedName,
                                        enabled = enabled,
                                        transport = transport,
                                        command = command.trim(),
                                        args = args.lineSequence().map(String::trim).filter(String::isNotBlank).toList(),
                                        env = parseKeyValues(env),
                                        cwd = cwd.trim().takeIf(String::isNotBlank),
                                        url = url.trim(),
                                        bearerTokenEnvVar = bearerEnv.trim().takeIf(String::isNotBlank),
                                        httpHeaders = parseKeyValues(headers),
                                        envHttpHeaders = parseKeyValues(envHeaders),
                                    ),
                                )
                            }
                        },
                    ) { Text(if (isSaving) "保存中…" else "保存") }
                }
                HorizontalDivider()
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(CodexSpacing.pageGutter),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("服务器名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        isError = attempted && nameIssue,
                        supportingText = if (attempted && duplicate) {
                            { Text("名称已存在") }
                        } else if (attempted && nameIssue) {
                            { Text("只能使用字母、数字、下划线或短横线") }
                        } else null,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("启用", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Text("传输方式", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = transport == RemoteMcpTransport.STDIO,
                            onClick = { transport = RemoteMcpTransport.STDIO },
                            label = { Text("本地进程 stdio") },
                        )
                        FilterChip(
                            selected = transport == RemoteMcpTransport.HTTP,
                            onClick = { transport = RemoteMcpTransport.HTTP },
                            label = { Text("HTTP") },
                        )
                    }
                    if (transport == RemoteMcpTransport.STDIO) {
                        OutlinedTextField(
                            value = command,
                            onValueChange = { command = it },
                            label = { Text("启动命令") },
                            placeholder = { Text("例如：npx") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            isError = attempted && endpointIssue,
                        )
                        OutlinedTextField(
                            value = args,
                            onValueChange = { args = it },
                            label = { Text("参数（每行一个）") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            maxLines = 8,
                            textStyle = MonoText.copy(fontFamily = FontFamily.Monospace),
                        )
                        OutlinedTextField(
                            value = env,
                            onValueChange = { env = it },
                            label = { Text("环境变量（每行 KEY=VALUE）") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 6,
                            textStyle = MonoText.copy(fontFamily = FontFamily.Monospace),
                        )
                        OutlinedTextField(
                            value = cwd,
                            onValueChange = { cwd = it },
                            label = { Text("工作目录（可选）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        OutlinedTextField(
                            value = url,
                            onValueChange = { url = it },
                            label = { Text("服务器 URL") },
                            placeholder = { Text("https://example.com/mcp") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            isError = attempted && endpointIssue,
                        )
                        OutlinedTextField(
                            value = bearerEnv,
                            onValueChange = { bearerEnv = it },
                            label = { Text("Bearer Token 环境变量（可选）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MonoText.copy(fontFamily = FontFamily.Monospace),
                        )
                        OutlinedTextField(
                            value = headers,
                            onValueChange = { headers = it },
                            label = { Text("HTTP 请求头（每行 KEY=VALUE 或 Header: value）") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 6,
                            textStyle = MonoText.copy(fontFamily = FontFamily.Monospace),
                        )
                        OutlinedTextField(
                            value = envHeaders,
                            onValueChange = { envHeaders = it },
                            label = { Text("从环境变量读取的请求头（每行 Header: ENV_NAME）") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 6,
                            textStyle = MonoText.copy(fontFamily = FontFamily.Monospace),
                        )
                    }
                    Text(
                        "认证、OAuth、超时、工具白名单等高级字段会在编辑时保留。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    saveError?.let { error ->
                        Text(
                            error,
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

private fun joinKeyValues(values: Map<String, String>): String =
    values.entries.joinToString("\n") { (key, value) -> "$key=$value" }

private fun parseKeyValues(text: String): Map<String, String> =
    text.lineSequence().mapNotNull { line ->
        val trimmed = line.trim()
        if (trimmed.isBlank() || trimmed.startsWith("#")) return@mapNotNull null
        val equals = trimmed.indexOf('=')
        val colon = trimmed.indexOf(':')
        val separator = when {
            equals > 0 -> equals
            colon > 0 -> colon
            else -> -1
        }
        if (separator <= 0) return@mapNotNull null
        trimmed.substring(0, separator).trim() to trimmed.substring(separator + 1).trim()
    }.toMap()
