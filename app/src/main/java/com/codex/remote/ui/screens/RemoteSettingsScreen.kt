package com.codex.remote.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.RemoteConfigSnapshot
import com.codex.remote.domain.RemoteMcpServerConfig
import com.codex.remote.i18n.AppLanguage
import com.codex.remote.i18n.LocalLanguageTranslator
import com.codex.remote.i18n.Text
import com.codex.remote.ui.theme.CodexRadius
import com.codex.remote.ui.theme.CodexSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteSettingsScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onReload: () -> Unit,
    onSave: (RemoteConfigSnapshot) -> Unit,
    onReloadMcp: () -> Unit,
    onSaveMcpConfigs: (Map<String, RemoteMcpServerConfig>, () -> Unit) -> Unit,
    onClearMcpConfigError: () -> Unit,
    onDismissNotice: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarTranslator = LocalLanguageTranslator.current
    LaunchedEffect(state.notice) {
        state.notice?.let {
            snackbarHostState.showSnackbar(snackbarTranslator.translate(it))
            onDismissNotice()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("远端设置") },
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
        val snapshot = state.remoteConfig
        when {
            snapshot == null && state.isRemoteConfigLoading -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp) }

            snapshot == null -> Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(state.remoteConfigError ?: "无法读取远端配置", color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onReload) { Text("重试") }
            }

            else -> RemoteSettingsForm(
                state = state,
                snapshot = snapshot,
                onSave = onSave,
                onReloadMcp = onReloadMcp,
                onSaveMcpConfigs = onSaveMcpConfigs,
                onClearMcpConfigError = onClearMcpConfigError,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Composable
private fun RemoteSettingsForm(
    state: AppUiState,
    snapshot: RemoteConfigSnapshot,
    onSave: (RemoteConfigSnapshot) -> Unit,
    onReloadMcp: () -> Unit,
    onSaveMcpConfigs: (Map<String, RemoteMcpServerConfig>, () -> Unit) -> Unit,
    onClearMcpConfigError: () -> Unit,
    modifier: Modifier,
) {
    var showMcpManagement by remember { mutableStateOf(false) }
    var model by remember(snapshot.model) { mutableStateOf(snapshot.model) }
    var reasoning by remember(snapshot.reasoningEffort) { mutableStateOf(snapshot.reasoningEffort.orEmpty()) }
    var approval by remember(snapshot.approvalPolicy) { mutableStateOf(snapshot.approvalPolicy) }
    var sandbox by remember(snapshot.sandboxMode) { mutableStateOf(snapshot.sandboxMode) }
    var webSearch by remember(snapshot.webSearch) { mutableStateOf(snapshot.webSearch ?: false) }
    var webSearchTouched by remember(snapshot.webSearch) { mutableStateOf(false) }
    var memories by remember(snapshot.memories) { mutableStateOf(snapshot.memories) }
    var replyLanguage by remember(snapshot.replyLanguage) { mutableStateOf(snapshot.replyLanguage) }
    val translator = LocalLanguageTranslator.current
    val mcpState = remember(snapshot) {
        mutableStateMapOf<String, Boolean>().also { it.putAll(snapshot.mcpServers) }
    }
    val pluginState = remember(snapshot) {
        mutableStateMapOf<String, Boolean>().also { it.putAll(snapshot.plugins) }
    }

    val edited = RemoteConfigSnapshot(
        model = model.trim(),
        reasoningEffort = reasoning.ifBlank { null },
        approvalPolicy = approval,
        sandboxMode = sandbox,
        webSearch = if (webSearchTouched) webSearch else snapshot.webSearch,
        memories = memories,
        mcpServers = mcpState.toMap(),
        mcpServerConfigs = snapshot.mcpServerConfigs,
        plugins = pluginState.toMap(),
        projectCount = snapshot.projectCount,
        replyLanguage = replyLanguage,
        hostInstructions = snapshot.hostInstructions,
    )
    val changed = edited != snapshot

    Column(modifier.verticalScroll(rememberScrollState())) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Cloud, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "保存在远端主机的 config.toml，影响之后的新会话；当前会话不自动切换。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SettingsSectionLabel("会话默认")
        DropdownSetting(
            title = "默认模型",
            value = model.ifBlank { "未设置" },
            options = (state.models.map { it.id } + model).filter { it.isNotBlank() }.distinct(),
            onSelect = { model = it },
        )
        HorizontalDivider(Modifier.padding(start = CodexSpacing.pageGutter))
        DropdownSetting(
            title = "推理强度",
            value = reasoningLabel(reasoning),
            options = listOf("", "low", "medium", "high", "xhigh"),
            optionLabel = ::reasoningLabel,
            onSelect = { reasoning = it },
        )
        HorizontalDivider(Modifier.padding(start = CodexSpacing.pageGutter))
        DropdownSetting(
            title = "审批策略",
            value = approvalLabel(approval),
            options = listOf("on-request", "never", "on-failure", "untrusted"),
            optionLabel = ::approvalLabel,
            onSelect = { approval = it },
        )
        HorizontalDivider(Modifier.padding(start = CodexSpacing.pageGutter))
        DropdownSetting(
            title = "沙箱模式",
            value = sandboxLabel(sandbox),
            options = listOf("read-only", "workspace-write", "danger-full-access"),
            optionLabel = ::sandboxLabel,
            onSelect = { sandbox = it },
        )
        HorizontalDivider(Modifier.padding(start = CodexSpacing.pageGutter))
        DropdownSetting(
            title = "回复语言",
            value = hostLanguageLabel(replyLanguage, translator),
            options = AppLanguage.selectable.map { it.wireValue },
            optionLabel = { wire -> hostLanguageLabel(AppLanguage.fromWire(wire), translator) },
            onSelect = { wire -> replyLanguage = AppLanguage.fromWire(wire) },
        )
        Text(
            "通过远端 Codex 的全局 instructions 设置，保留原有指令；仅影响新会话。",
            modifier = Modifier.padding(horizontal = CodexSpacing.pageGutter, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SettingsSectionLabel("功能")
        SwitchSetting(
            title = "联网搜索",
            subtitle = if (snapshot.webSearch == null) "远端当前为默认（未显式设置）" else null,
            checked = webSearch,
            onCheckedChange = {
                webSearchTouched = true
                webSearch = it
            },
        )
        HorizontalDivider(Modifier.padding(start = CodexSpacing.pageGutter))
        SwitchSetting(
            title = "记忆（features.memories）",
            subtitle = null,
            checked = memories,
            onCheckedChange = { memories = it },
        )

        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(start = CodexSpacing.pageGutter, top = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "MCP 服务",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = {
                    onClearMcpConfigError()
                    showMcpManagement = true
                },
            ) { Text("管理") }
            TextButton(onClick = onReloadMcp) { Text("重载") }
        }
        if (mcpState.isEmpty()) {
            Text(
                "远端未配置 MCP 服务",
                modifier = Modifier.padding(horizontal = CodexSpacing.pageGutter, vertical = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            mcpState.keys.sorted().forEach { name ->
                SwitchSetting(
                    title = name,
                    subtitle = if ('.' in name) "名称含特殊字符，暂不支持在此设备修改" else null,
                    checked = mcpState[name] ?: true,
                    enabled = '.' !in name,
                    onCheckedChange = { mcpState[name] = it },
                )
            }
        }

        SettingsSectionLabel("插件")
        if (pluginState.isEmpty()) {
            Text(
                "远端未安装插件",
                modifier = Modifier.padding(horizontal = CodexSpacing.pageGutter, vertical = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            pluginState.keys.sorted().forEach { id ->
                SwitchSetting(
                    title = id,
                    subtitle = if ('.' in id) "名称含特殊字符，暂不支持在此设备修改" else null,
                    checked = pluginState[id] ?: true,
                    enabled = '.' !in id,
                    onCheckedChange = { pluginState[id] = it },
                )
            }
        }

        SettingsSectionLabel("项目信任")
        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = CodexSpacing.pageGutter, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("已信任项目", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                "${snapshot.projectCount} 个",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        state.remoteConfigError?.let {
            Text(
                it,
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = CodexSpacing.pageGutter, vertical = 8.dp),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Button(
            onClick = { onSave(edited) },
            enabled = changed && !state.isRemoteConfigSaving,
            modifier = Modifier.fillMaxWidth().padding(CodexSpacing.pageGutter),
        ) {
            if (state.isRemoteConfigSaving) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Text(if (changed) "保存远端设置" else "没有修改")
            }
        }
    }

    if (showMcpManagement) {
        McpManagementDialog(
            configs = snapshot.mcpServerConfigs,
            runtimeServers = state.mcpServers,
            isSaving = state.isMcpConfigSaving,
            saveError = state.mcpConfigError,
            onClearSaveError = onClearMcpConfigError,
            onDismiss = { showMcpManagement = false },
            onSave = onSaveMcpConfigs,
        )
    }
}

@Composable
private fun DropdownSetting(
    title: String,
    value: String,
    options: List<String>,
    optionLabel: (String) -> String = { it },
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { expanded = true }
                .padding(horizontal = CodexSpacing.pageGutter, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                optionLabel(value),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun SwitchSetting(
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = CodexSpacing.pageGutter, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

private fun reasoningLabel(value: String): String = when (value) {
    "" -> "默认"
    "low" -> "低"
    "medium" -> "中"
    "high" -> "高"
    "xhigh" -> "极高"
    else -> value
}

private fun approvalLabel(value: String): String = when (value) {
    "on-request" -> "按需询问"
    "never" -> "从不询问"
    "on-failure" -> "失败时询问"
    "untrusted" -> "不受信任时询问"
    else -> value
}

private fun sandboxLabel(value: String): String = when (value) {
    "read-only" -> "只读"
    "workspace-write" -> "工作区可写"
    "danger-full-access" -> "完全访问"
    else -> value
}

private fun hostLanguageLabel(
    language: AppLanguage,
    translator: com.codex.remote.i18n.LanguageTranslator,
): String =
    if (language == AppLanguage.SYSTEM) translator.translate("跟随主机") else language.endonym
