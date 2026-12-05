package com.codex.remote.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import com.codex.remote.i18n.Text
import com.codex.remote.i18n.LocalLanguageTranslator
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.AuthType
import com.codex.remote.domain.ConnectionDraft
import com.codex.remote.domain.ConnectionDraftIssue
import com.codex.remote.domain.ConnectionStatus
import com.codex.remote.domain.RemotePlatform
import com.codex.remote.domain.SavedConnection
import com.codex.remote.domain.validationIssues
import com.codex.remote.ui.theme.CodexRadius
import com.codex.remote.ui.theme.CodexSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionsScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (SavedConnection?) -> Unit,
    onDelete: (SavedConnection) -> Unit,
    onConnect: (SavedConnection) -> Unit,
    onSave: (ConnectionDraft, Boolean) -> Unit,
    onCloseEditor: () -> Unit,
    onDismissNotice: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val translator = LocalLanguageTranslator.current
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val pendingDelete = pendingDeleteId?.let { id ->
        state.savedConnections.firstOrNull { it.id == id }
    }
    BackHandler(enabled = !state.showConnectionEditor, onBack = onBack)
    LaunchedEffect(state.notice) {
        state.notice?.let {
            snackbarHostState.showSnackbar(translator.translate(it))
            onDismissNotice()
        }
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("远程主机") },
                navigationIcon = {
                    if (state.activeConnection != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回工作区")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onAdd) {
                        Icon(Icons.Outlined.Add, contentDescription = "添加连接")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (state.savedConnections.isEmpty()) {
                EmptyConnections(onAdd)
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp)
                        .padding(horizontal = CodexSpacing.pageGutter, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("SSH 主机", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    state.savedConnections.forEach { connection ->
                        ConnectionRow(
                            connection = connection,
                            isActive = state.activeConnection?.id == connection.id,
                            isConnecting = state.activeConnection?.id == connection.id && state.connectionStatus == ConnectionStatus.CONNECTING,
                            onConnect = { onConnect(connection) },
                            onEdit = { onEdit(connection) },
                            onDelete = { pendingDeleteId = connection.id },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(CodexRadius.card),
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "凭据由 Android Keystore 加密。首次连接保存主机指纹，密钥变化时会阻止连接。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showConnectionEditor) {
        ConnectionEditor(
            original = state.editingConnection,
            busy = state.isBusy,
            onDismiss = onCloseEditor,
            onSave = onSave,
        )
    }
    }

    pendingDelete?.let { connection ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("删除 ${connection.name}？") },
            text = { Text("保存的主机和加密凭据将从此设备移除。") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteId = null
                    onDelete(connection)
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteId = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun EmptyConnections(onAdd: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxHeight().widthIn(max = 420.dp)
            .padding(horizontal = CodexSpacing.pageGutter, vertical = CodexSpacing.xLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(64.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(CodexRadius.panel),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Terminal, contentDescription = null, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("连接远程主机", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "Codex 在远程主机上运行。\n连接后自动导入项目和会话。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Button(onClick = onAdd) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("添加 SSH 主机")
        }
    }
}

@Composable
private fun ConnectionRow(
    connection: SavedConnection,
    isActive: Boolean,
    isConnecting: Boolean,
    onConnect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(CodexRadius.small),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Router, contentDescription = null, modifier = Modifier.size(21.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(connection.name, style = MaterialTheme.typography.titleMedium)
                    if (isActive) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = "当前主机",
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                Text(
                    "${connection.username}@${connection.host}:${connection.port}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "全部 Codex 项目与会话",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (isConnecting) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                TextButton(onClick = onConnect) { Text(if (isActive) "重连" else "连接") }
            }
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "编辑") }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除") }
        }
    }
}

@Composable
private fun ConnectionEditor(
    original: SavedConnection?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (ConnectionDraft, Boolean) -> Unit,
) {
    BackHandler(enabled = !busy, onBack = onDismiss)
    var draft by remember(original?.id) { mutableStateOf(original.toDraft()) }
    var attemptedSave by remember(original?.id) { mutableStateOf(false) }
    var privateKeyFileName by remember(original?.id) { mutableStateOf<String?>(null) }
    var privateKeyFileError by remember(original?.id) { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { readPrivateKeyFile(context, uri) }
                .onSuccess { file ->
                    draft = draft.copy(privateKey = file.text)
                    privateKeyFileName = file.displayName
                    privateKeyFileError = null
                }
                .onFailure { error ->
                    privateKeyFileError = error.message ?: "无法读取私钥文件"
                }
        }
    }
    val validationIssues = draft.validationIssues(original)
    val validationIssue = validationIssues.firstOrNull()
    val submit: (Boolean) -> Unit = { connectAfterSave ->
        attemptedSave = true
        if (validationIssues.isEmpty()) onSave(draft, connectAfterSave)
    }
    Surface(
        modifier = Modifier.fillMaxSize().imePadding(),
        color = MaterialTheme.colorScheme.background,
    ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding()
                        .padding(start = 8.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss, enabled = !busy) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "关闭")
                    }
                    Text(
                        if (original == null) "添加 SSH 主机" else "编辑 SSH 主机",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                }
                HorizontalDivider()
                val formScroll = rememberScrollState()
                var formViewportPx by remember { mutableStateOf(0) }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(formScroll)
                            .onSizeChanged { formViewportPx = it.height }
                            .widthIn(max = 720.dp)
                            .align(Alignment.TopCenter)
                            .padding(
                                start = CodexSpacing.pageGutter,
                                top = CodexSpacing.large,
                                end = CodexSpacing.pageGutter,
                                bottom = CodexSpacing.large,
                            ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                    SectionLabel("连接")
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = { draft = draft.copy(name = it) },
                        label = { Text("显示名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        isError = attemptedSave && ConnectionDraftIssue.CONNECTION_NAME in validationIssues,
                        supportingText = if (attemptedSave && ConnectionDraftIssue.CONNECTION_NAME in validationIssues) {
                            { Text("必填") }
                        } else null,
                    )
                    Text(
                        "项目和会话将从远程 Codex 历史中自动发现。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SectionLabel("SSH 主机")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = draft.host,
                            onValueChange = { draft = draft.copy(host = it) },
                            label = { Text("主机地址") },
                            placeholder = { Text("devbox.example.com") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            isError = attemptedSave && ConnectionDraftIssue.HOST in validationIssues,
                            supportingText = if (attemptedSave && ConnectionDraftIssue.HOST in validationIssues) {
                                { Text("必填") }
                            } else null,
                        )
                        OutlinedTextField(
                            value = draft.port,
                            onValueChange = { draft = draft.copy(port = it.filter(Char::isDigit)) },
                            label = { Text("端口") },
                            singleLine = true,
                            modifier = Modifier.width(104.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = attemptedSave && ConnectionDraftIssue.PORT in validationIssues,
                            supportingText = if (attemptedSave && ConnectionDraftIssue.PORT in validationIssues) {
                                { Text("1-65535") }
                            } else null,
                        )
                    }
                    OutlinedTextField(
                        value = draft.username,
                        onValueChange = { draft = draft.copy(username = it) },
                        label = { Text("用户名") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        isError = attemptedSave && ConnectionDraftIssue.USERNAME in validationIssues,
                        supportingText = if (attemptedSave && ConnectionDraftIssue.USERNAME in validationIssues) {
                            { Text("必填") }
                        } else null,
                    )
                    SectionLabel("认证方式")
                    val chipColors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = draft.authType == AuthType.PASSWORD,
                            onClick = { draft = draft.copy(authType = AuthType.PASSWORD) },
                            label = { Text("密码") },
                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = chipColors,
                        )
                        FilterChip(
                            selected = draft.authType == AuthType.PRIVATE_KEY,
                            onClick = { draft = draft.copy(authType = AuthType.PRIVATE_KEY) },
                            label = { Text("私钥") },
                            leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = chipColors,
                        )
                    }
                    if (draft.authType == AuthType.PASSWORD) {
                        OutlinedTextField(
                            value = draft.password,
                            onValueChange = { draft = draft.copy(password = it) },
                            label = { Text(if (original == null) "密码" else "密码（留空保持不变）") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            isError = attemptedSave && ConnectionDraftIssue.PASSWORD in validationIssues,
                            supportingText = if (attemptedSave && ConnectionDraftIssue.PASSWORD in validationIssues) {
                                { Text("必填") }
                            } else null,
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "私钥来源",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.weight(1f))
                            OutlinedButton(
                                onClick = { keyFilePicker.launch(arrayOf("*/*")) },
                                modifier = Modifier.height(36.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("从密钥文件读取")
                            }
                        }
                        OutlinedTextField(
                            value = draft.privateKey,
                            onValueChange = { draft = draft.copy(privateKey = it) },
                            label = { Text(if (original == null) "OpenSSH / PEM 私钥" else "私钥（留空保持不变）") },
                            minLines = 5,
                            maxLines = 9,
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            isError = attemptedSave && ConnectionDraftIssue.PRIVATE_KEY in validationIssues,
                            supportingText = if (attemptedSave && ConnectionDraftIssue.PRIVATE_KEY in validationIssues) {
                                { Text("必填") }
                            } else null,
                        )
                        privateKeyFileName?.let { name ->
                            Text(
                                "已读取：$name",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        privateKeyFileError?.let { message ->
                            Text(
                                message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        OutlinedTextField(
                            value = draft.passphrase,
                            onValueChange = { draft = draft.copy(passphrase = it) },
                            label = { Text("私钥口令（可选）") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SectionLabel("远程平台")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RemotePlatform.entries.forEach { platform ->
                            FilterChip(
                                selected = draft.platform == platform,
                                onClick = { draft = draft.copy(platform = platform) },
                                label = { Text(platform.displayName) },
                                colors = chipColors,
                            )
                        }
                    }
                    if (draft.hostKeyFingerprint.isNotBlank()) {
                        SectionLabel("主机密钥")
                        OutlinedTextField(
                            value = draft.hostKeyFingerprint,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("已固定的指纹") },
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                TextButton(onClick = {
                                    draft = draft.copy(hostKeyFingerprint = "", clearHostKeyFingerprint = true)
                                }) { Text("清除") }
                            },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    }
                    if (formScroll.canScrollForward) {
                        Surface(
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
                                .size(44.dp)
                                .clickable {
                                    scope.launch {
                                        formScroll.animateScrollTo(
                                            (formScroll.value + formViewportPx * 0.8f).toInt()
                                                .coerceAtMost(formScroll.maxValue),
                                        )
                                    }
                                },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shadowElevation = 6.dp,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = "向下滚动",
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }
                HorizontalDivider()
                if (attemptedSave && validationIssue != null) {
                    Text(
                        validationIssue.message,
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = CodexSpacing.pageGutter, vertical = 8.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onDismiss, enabled = !busy, modifier = Modifier.height(52.dp)) { Text("取消") }
                        Spacer(Modifier.weight(1f))
                        OutlinedButton(onClick = { submit(false) }, enabled = !busy, modifier = Modifier.height(52.dp)) { Text("保存") }
                        Button(onClick = { submit(true) }, enabled = !busy, modifier = Modifier.height(52.dp)) { Text("保存并连接") }
                    }
                }
    }
}
}

private val ConnectionDraftIssue.message: String
    get() = when (this) {
        ConnectionDraftIssue.CONNECTION_NAME -> "请填写显示名称。"
        ConnectionDraftIssue.HOST -> "请填写 SSH 主机地址。"
        ConnectionDraftIssue.PORT -> "端口必须在 1 到 65535 之间。"
        ConnectionDraftIssue.USERNAME -> "请填写用户名。"
        ConnectionDraftIssue.PASSWORD -> "请填写密码。"
        ConnectionDraftIssue.PRIVATE_KEY -> "请粘贴 OpenSSH 或 PEM 私钥。"
    }

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun SavedConnection?.toDraft(): ConnectionDraft = if (this == null) ConnectionDraft() else ConnectionDraft(
    id = id,
    name = name,
    host = host,
    port = port.toString(),
    username = username,
    authType = authType,
    hostKeyFingerprint = hostKeyFingerprint,
    platform = platform,
)

private val RemotePlatform.displayName: String
    get() = when (this) {
        RemotePlatform.AUTO -> "自动"
        RemotePlatform.POSIX -> "Linux / macOS"
        RemotePlatform.WINDOWS -> "Windows"
    }
