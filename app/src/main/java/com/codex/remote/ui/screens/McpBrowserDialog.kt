package com.codex.remote.ui.screens

import android.util.Base64
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import com.codex.remote.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.RemoteMcpResource
import com.codex.remote.domain.RemoteMcpServerStatus
import com.codex.remote.domain.RemoteMcpTool
import com.codex.remote.ui.theme.CodexRadius
import com.codex.remote.ui.theme.CodexSpacing
import com.codex.remote.ui.theme.MonoText

@Composable
internal fun McpBrowserDialog(
    state: AppUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onLogin: (String) -> Unit,
    onReadResource: (String, String) -> Unit,
    onCallTool: (String, String, String) -> Unit,
    onClearResult: () -> Unit,
) {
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
            McpPanel(
                state = state,
                onDismiss = onDismiss,
                onRefresh = onRefresh,
                onLogin = onLogin,
                onReadResource = onReadResource,
                onCallTool = onCallTool,
                onClearResult = onClearResult,
                modifier = Modifier.fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                onClose = onDismiss,
            )
        }
    }
}

@Composable
internal fun McpPanel(
    state: AppUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onLogin: (String) -> Unit,
    onReadResource: (String, String) -> Unit,
    onCallTool: (String, String, String) -> Unit,
    onClearResult: () -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
) {
    var selectedServerName by remember { mutableStateOf<String?>(null) }
    var selectedTool by remember { mutableStateOf<RemoteMcpTool?>(null) }
    var selectedResource by remember { mutableStateOf<RemoteMcpResource?>(null) }
    LaunchedEffect(state.mcpServers) {
        if (state.mcpServers.none { it.name == selectedServerName }) {
            selectedServerName = state.mcpServers.firstOrNull()?.name
        }
    }
    val selectedServer = state.mcpServers.firstOrNull { it.name == selectedServerName }

    Column(modifier) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onClose != null) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Outlined.Hub, contentDescription = "关闭 MCP")
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text("MCP", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${state.mcpServers.size} 个服务器 · 工具与资源可直接调用",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onRefresh, enabled = !state.isMcpStatusLoading) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "刷新 MCP")
                    }
                }
                HorizontalDivider()
                when {
                    state.isMcpStatusLoading && state.mcpServers.isEmpty() -> Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.height(10.dp))
                            Text("正在读取 MCP 工具与资源…")
                        }
                    }

                    !state.mcpStatusError.isNullOrBlank() && state.mcpServers.isEmpty() -> Box(
                        Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(state.mcpStatusError, color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = onRefresh) { Text("重试") }
                        }
                    }

                    state.mcpServers.isEmpty() -> Box(
                        Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("当前远端没有配置 MCP 服务器")
                    }

                    else -> BoxWithConstraints(Modifier.fillMaxSize()) {
                        if (maxWidth < 720.dp) {
                            Column(Modifier.fillMaxSize()) {
                                McpServerChips(
                                    servers = state.mcpServers,
                                    selectedName = selectedServer?.name,
                                    onSelect = { selectedServerName = it },
                                )
                                ServerDetail(
                                    state = state,
                                    server = selectedServer,
                                    onLogin = onLogin,
                                    onTool = { selectedTool = it },
                                    onResource = {
                                        selectedResource = it
                                        onClearResult()
                                        onReadResource(selectedServer?.name.orEmpty(), it.uri)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            Row(Modifier.fillMaxSize()) {
                                McpServerList(
                                    servers = state.mcpServers,
                                    selectedName = selectedServer?.name,
                                    onSelect = { selectedServerName = it },
                                    modifier = Modifier.width(286.dp).fillMaxHeight(),
                                )
                                Box(
                                    Modifier.fillMaxHeight().width(1.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant),
                                )
                                ServerDetail(
                                    state = state,
                                    server = selectedServer,
                                    onLogin = onLogin,
                                    onTool = { selectedTool = it },
                                    onResource = {
                                        selectedResource = it
                                        onClearResult()
                                        onReadResource(selectedServer?.name.orEmpty(), it.uri)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
    }

    selectedTool?.let { tool ->
        McpToolCallDialog(
            state = state,
            server = selectedServer ?: return@let,
            tool = tool,
            onDismiss = {
                selectedTool = null
                onClearResult()
            },
            onCall = { arguments -> onCallTool(selectedServer.name, tool.name, arguments) },
        )
    }
    selectedResource?.let { resource ->
        McpResourceDialog(
            state = state,
            resource = resource,
            onDismiss = {
                selectedResource = null
                onClearResult()
            },
        )
    }
}

@Composable
private fun McpServerList(
    servers: List<RemoteMcpServerStatus>,
    selectedName: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        item {
            Text(
                "服务器",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(servers, key = { it.name }) { server ->
            McpServerRow(
                server = server,
                selected = server.name == selectedName,
                onClick = { onSelect(server.name) },
            )
        }
    }
}

@Composable
private fun McpServerChips(
    servers: List<RemoteMcpServerStatus>,
    selectedName: String?,
    onSelect: (String) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        servers.forEach { server ->
            FilterChip(
                selected = server.name == selectedName,
                onClick = { onSelect(server.name) },
                label = { Text(server.name) },
            )
        }
    }
}

@Composable
private fun McpServerRow(
    server: RemoteMcpServerStatus,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Hub, contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(server.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${server.toolCount} 工具 · ${server.resourceCount} 资源 · ${server.authStatus.mcpAuthLabel()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ServerDetail(
    state: AppUiState,
    server: RemoteMcpServerStatus?,
    onLogin: (String) -> Unit,
    onTool: (RemoteMcpTool) -> Unit,
    onResource: (RemoteMcpResource) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (server == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("选择一个 MCP 服务器")
        }
        return
    }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = CodexSpacing.pageGutter, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    server.serverTitle.ifBlank { server.name },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    listOfNotNull(
                        server.serverVersion.takeIf(String::isNotBlank)?.let { "v$it" },
                        server.authStatus.mcpAuthLabel(),
                        "${server.tools.size} 工具",
                        "${server.resources.size} 资源",
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (server.authStatus == "notLoggedIn") {
                TextButton(onClick = { onLogin(server.name) }, enabled = !state.isMcpLoginStarting) {
                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("登录")
                }
            }
        }
        if (server.tools.isNotEmpty()) {
            McpSectionTitle("工具")
            server.tools.forEach { tool ->
                McpDetailRow(
                    icon = Icons.Outlined.Code,
                    title = tool.title.ifBlank { tool.name },
                    subtitle = tool.description.ifBlank { tool.name },
                    onClick = { onTool(tool) },
                )
            }
        }
        if (server.resources.isNotEmpty()) {
            McpSectionTitle("资源")
            server.resources.forEach { resource ->
                McpDetailRow(
                    icon = Icons.Outlined.Description,
                    title = resource.title.ifBlank { resource.name },
                    subtitle = resource.uri,
                    onClick = { onResource(resource) },
                )
            }
        }
        if (server.resourceTemplates.isNotEmpty()) {
            McpSectionTitle("资源模板")
            server.resourceTemplates.forEach { template ->
                McpDetailRow(
                    icon = Icons.Outlined.Description,
                    title = template.title.ifBlank { template.name },
                    subtitle = template.uriTemplate,
                    onClick = null,
                )
            }
        }
        if (server.tools.isEmpty() && server.resources.isEmpty() && server.resourceTemplates.isEmpty()) {
            Text(
                "这个服务器没有公开工具或资源。",
                modifier = Modifier.padding(vertical = 18.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun McpSectionTitle(text: String) {
    Text(
        text,
        modifier = Modifier.padding(top = 20.dp, bottom = 6.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun McpDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(34.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(CodexRadius.small),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun McpToolCallDialog(
    state: AppUiState,
    server: RemoteMcpServerStatus,
    tool: RemoteMcpTool,
    onDismiss: () -> Unit,
    onCall: (String) -> Unit,
) {
    var arguments by remember(tool.name) { mutableStateOf("{}") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(max = 680.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(CodexRadius.panel),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(tool.title.ifBlank { tool.name }, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${server.name} / ${tool.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (tool.description.isNotBlank()) {
                    Text(
                        tool.description,
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                OutlinedTextField(
                    value = arguments,
                    onValueChange = { arguments = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    label = { Text("JSON 参数") },
                    textStyle = MonoText.copy(fontFamily = FontFamily.Monospace),
                    minLines = 5,
                    maxLines = 10,
                )
                if (state.isMcpToolCalling) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("正在调用工具…")
                    }
                }
                state.mcpToolError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 10.dp))
                }
                state.mcpToolResult?.let {
                    Text("结果", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 12.dp))
                    SelectionContainer {
                        Text(
                            it.take(200_000),
                            style = MonoText.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState()),
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 14.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("关闭") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onCall(arguments) }, enabled = !state.isMcpToolCalling) {
                        Text("调用")
                    }
                }
            }
        }
    }
}

@Composable
private fun McpResourceDialog(
    state: AppUiState,
    resource: RemoteMcpResource,
    onDismiss: () -> Unit,
) {
    val content = state.mcpResourceContent
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(max = 760.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(CodexRadius.panel),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(resource.title.ifBlank { resource.name }, style = MaterialTheme.typography.titleMedium)
                Text(
                    resource.uri,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                when {
                    state.isMcpResourceLoading -> Row(
                        Modifier.fillMaxWidth().padding(vertical = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("正在读取资源…")
                    }

                    state.mcpResourceError != null -> Text(
                        state.mcpResourceError,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = 14.dp),
                    )

                    content != null -> McpResourceContentBody(content, Modifier.padding(top = 14.dp))
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 14.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("关闭") }
                }
            }
        }
    }
}

@Composable
private fun McpResourceContentBody(
    content: com.codex.remote.domain.RemoteMcpResourceContent,
    modifier: Modifier = Modifier,
) {
    val mime = content.mimeType.orEmpty().lowercase()
    val text = content.text ?: content.blobBase64
        ?.let { runCatching { Base64.decode(it, Base64.DEFAULT).toString(Charsets.UTF_8) }.getOrNull() }
    when {
        text.isNullOrBlank() -> Text("资源没有文本内容", modifier = modifier)
        mime.contains("html") -> AndroidView(
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    setBackgroundColor(android.graphics.Color.WHITE)
                }
            },
            update = { webView ->
                webView.loadDataWithBaseURL(null, text, "text/html", "UTF-8", null)
            },
            modifier = modifier.fillMaxWidth().heightIn(min = 220.dp, max = 480.dp),
        )
        else -> SelectionContainer {
            Text(
                text.take(200_000),
                modifier = modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                style = MonoText.copy(fontFamily = FontFamily.Monospace),
            )
        }
    }
}

private fun String.mcpAuthLabel(): String = when (this) {
    "loggedIn", "authenticated" -> "已登录"
    "notLoggedIn", "unauthenticated" -> "未登录"
    "notRequired" -> "无需登录"
    else -> ifBlank { "未知" }
}
