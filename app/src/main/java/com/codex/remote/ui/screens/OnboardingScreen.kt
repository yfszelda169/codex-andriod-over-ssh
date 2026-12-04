package com.codex.remote.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.AuthType
import com.codex.remote.domain.ConnectionDraft
import com.codex.remote.domain.ConnectionDraftIssue
import com.codex.remote.domain.CustomDataSaverSettings
import com.codex.remote.domain.DataSaverMode
import com.codex.remote.domain.OnboardingStep
import com.codex.remote.domain.RemotePlatform
import com.codex.remote.domain.dataSaverHistoryTurns
import com.codex.remote.domain.dataSaverThreadPageSize
import com.codex.remote.domain.validationIssues
import com.codex.remote.ui.theme.CodexRadius
import com.codex.remote.ui.theme.CodexSpacing
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    state: AppUiState,
    onDraftChange: (ConnectionDraft) -> Unit,
    onStepChange: (OnboardingStep) -> Unit,
    onSubmitConnection: () -> Unit,
    onRetryConnection: () -> Unit,
    onEditConnection: () -> Unit,
    onComplete: () -> Unit,
    onSetDataSaverMode: (DataSaverMode) -> Unit,
    onSaveCustomDataSaver: (CustomDataSaverSettings) -> Unit,
    onNavigateRoot: (String) -> Unit,
    onChooseRoot: (String) -> Unit,
    onTrustHostKey: () -> Unit,
    onRejectHostKey: () -> Unit,
) {
    val previousStep = state.onboardingStep.previousStep()
    BackHandler(enabled = previousStep != null) {
        previousStep?.let(onStepChange)
    }

    when (state.onboardingStep) {
        OnboardingStep.WELCOME -> WelcomePage(
            onNext = { onStepChange(OnboardingStep.CONNECTION) },
        )
        OnboardingStep.CONNECTION -> ConnectionPage(
            draft = state.onboardingDraft,
            error = state.onboardingError,
            onDraftChange = onDraftChange,
            onBack = { onStepChange(OnboardingStep.WELCOME) },
            onNext = { onStepChange(OnboardingStep.PREFERENCES) },
        )
        OnboardingStep.PREFERENCES -> PreferencesPage(
            state = state,
            onBack = { onStepChange(OnboardingStep.CONNECTION) },
            onSelectMode = onSetDataSaverMode,
            onOpenCustom = {
                onSetDataSaverMode(DataSaverMode.CUSTOM)
                onStepChange(OnboardingStep.CUSTOM_DATA_SAVER)
            },
            onNext = { onStepChange(OnboardingStep.REVIEW) },
        )
        OnboardingStep.CUSTOM_DATA_SAVER -> CustomDataSaverPage(
            settings = state.customDataSaverSettings,
            onBack = { onStepChange(OnboardingStep.PREFERENCES) },
            onSave = {
                onSaveCustomDataSaver(it)
                onStepChange(OnboardingStep.PREFERENCES)
            },
        )
        OnboardingStep.REVIEW -> ReviewPage(
            state = state,
            onBack = { onStepChange(OnboardingStep.PREFERENCES) },
            onConnect = onSubmitConnection,
        )
        OnboardingStep.CONNECTING -> ConnectingPage(
            host = state.onboardingDraft.host,
        )
        OnboardingStep.FAILURE -> FailurePage(
            state = state,
            onEdit = onEditConnection,
            onRetry = onRetryConnection,
        )
        OnboardingStep.ROOT -> RootPage(
            state = state,
            onNavigate = onNavigateRoot,
            onChoose = onChooseRoot,
        )
        OnboardingStep.COMPLETE -> CompletePage(
            state = state,
            onEnter = onComplete,
        )
    }

    state.pendingHostKeyFingerprint?.let { fingerprint ->
        HostKeyConfirmationDialog(
            host = state.activeConnection?.host ?: state.onboardingDraft.host,
            fingerprint = fingerprint,
            onTrust = onTrustHostKey,
            onReject = onRejectHostKey,
        )
    }
}

@Composable
private fun WelcomePage(onNext: () -> Unit) {
    OnboardingPage(
        title = "开始设置",
        step = 1,
        footer = {
            Button(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("onboarding-start"),
                shape = OnboardingButtonShape,
            ) {
                Text("开始设置")
            }
        },
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(CodexRadius.panel))
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Terminal,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Spacer(Modifier.height(22.dp))
        OnboardingKicker("手机变远程终端")
        OnboardingHeading("把 Codex 带到手机上")
        OnboardingLead("通过 SSH 连接家里的电脑。任务仍在电脑上执行，手机只负责查看、输入和审批。")
        Spacer(Modifier.height(22.dp))
        Text(
            "连接前确认",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
            Column(Modifier.padding(horizontal = 14.dp)) {
                OnboardingCheckRow("电脑保持在线", "睡眠时可以远程唤醒，但 SSH 必须可访问。")
                OnboardingCheckRow("SSH 已开启", "同一局域网 / WireGuard，或可路由的公网地址。")
                OnboardingCheckRow("Codex 已登录", "远端终端运行 codex --version 能返回版本。")
            }
        }
        Spacer(Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Row(Modifier.padding(13.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(17.dp))
                Text(
                    "凭据只加密保存在这台手机。首次连接会显示 SSH 主机指纹，确认后才发送认证信息。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ConnectionPage(
    draft: ConnectionDraft,
    error: String?,
    onDraftChange: (ConnectionDraft) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    var attempted by remember { mutableStateOf(false) }
    var privateKeyFileName by remember { mutableStateOf<String?>(null) }
    var privateKeyFileError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { readPrivateKeyFile(context, uri) }
                .onSuccess { file ->
                    onDraftChange(draft.copy(privateKey = file.text))
                    privateKeyFileName = file.displayName
                    privateKeyFileError = null
                }
                .onFailure { error ->
                    privateKeyFileError = error.message ?: "无法读取私钥文件"
                }
        }
    }
    val issues = draft.validationIssues()
    OnboardingPage(
        title = "连接电脑",
        step = 2,
        onBack = onBack,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.width(112.dp).height(50.dp),
                    shape = OnboardingButtonShape,
                ) {
                    Text("上一步")
                }
                Button(
                    onClick = {
                        attempted = true
                        if (issues.isEmpty()) onNext()
                    },
                    modifier = Modifier.weight(1f).height(50.dp).testTag("onboarding-connection-next"),
                    shape = OnboardingButtonShape,
                ) {
                    Text("下一步")
                }
            }
        },
    ) {
        OnboardingKicker("SSH 主机")
        OnboardingHeading("你的 Codex 在哪台电脑？")
        OnboardingLead("填写 SSH 地址。连接成功后，项目和会话会自动导入。")
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = draft.name,
                onValueChange = { onDraftChange(draft.copy(name = it)) },
                label = { Text("显示名称") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                isError = attempted && ConnectionDraftIssue.CONNECTION_NAME in issues,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(
                    value = draft.host,
                    onValueChange = { onDraftChange(draft.copy(host = it)) },
                    label = { Text("主机地址") },
                    placeholder = { Text("192.168.1.174") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    isError = attempted && ConnectionDraftIssue.HOST in issues,
                )
                OutlinedTextField(
                    value = draft.port,
                    onValueChange = {
                        onDraftChange(draft.copy(port = it.filter(Char::isDigit)))
                    },
                    label = { Text("端口") },
                    singleLine = true,
                    modifier = Modifier.width(104.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = attempted && ConnectionDraftIssue.PORT in issues,
                )
            }
            OutlinedTextField(
                value = draft.username,
                onValueChange = { onDraftChange(draft.copy(username = it)) },
                label = { Text("用户名") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                isError = attempted && ConnectionDraftIssue.USERNAME in issues,
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "认证方式",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = draft.authType == AuthType.PASSWORD,
                onClick = { onDraftChange(draft.copy(authType = AuthType.PASSWORD)) },
                label = { Text("密码") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                ),
                leadingIcon = {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                },
            )
            FilterChip(
                selected = draft.authType == AuthType.PRIVATE_KEY,
                onClick = { onDraftChange(draft.copy(authType = AuthType.PRIVATE_KEY)) },
                label = { Text("SSH 私钥") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                ),
                leadingIcon = {
                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                },
            )
        }
        Spacer(Modifier.height(9.dp))
        if (draft.authType == AuthType.PASSWORD) {
            OutlinedTextField(
                value = draft.password,
                onValueChange = { onDraftChange(draft.copy(password = it)) },
                label = { Text("SSH 密码") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                isError = attempted && ConnectionDraftIssue.PASSWORD in issues,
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
                onValueChange = { onDraftChange(draft.copy(privateKey = it)) },
                label = { Text("OpenSSH / PEM 私钥") },
                minLines = 5,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                isError = attempted && ConnectionDraftIssue.PRIVATE_KEY in issues,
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
            Spacer(Modifier.height(9.dp))
            OutlinedTextField(
                value = draft.passphrase,
                onValueChange = { onDraftChange(draft.copy(passphrase = it)) },
                label = { Text("私钥口令（可选）") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "远端平台默认自动检测，稍后可在连接设置中修改。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (attempted && issues.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                issues.first().onboardingMessage(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PreferencesPage(
    state: AppUiState,
    onBack: () -> Unit,
    onSelectMode: (DataSaverMode) -> Unit,
    onOpenCustom: () -> Unit,
    onNext: () -> Unit,
) {
    val customSettings = state.customDataSaverSettings.normalized()
    val pageSize = if (state.dataSaverMode == DataSaverMode.CUSTOM) {
        customSettings.threadPageSize
    } else {
        state.dataSaverThreadPageSize
    }
    val historyTurns = if (state.dataSaverMode == DataSaverMode.CUSTOM) {
        customSettings.historyTurns
    } else {
        state.dataSaverHistoryTurns
    }
    OnboardingPage(
        title = "首次偏好",
        step = 3,
        onBack = onBack,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.width(112.dp).height(50.dp),
                    shape = OnboardingButtonShape,
                ) {
                    Text("上一步")
                }
                Button(
                    onClick = onNext,
                    modifier = Modifier.weight(1f).height(50.dp).testTag("onboarding-preferences-next"),
                    shape = OnboardingButtonShape,
                ) {
                    Text("下一步")
                }
            }
        },
    ) {
        OnboardingKicker("移动网络")
        OnboardingHeading("流量怎么省？")
        OnboardingLead("SSH 连接会持续同步会话。移动数据下建议减少历史和自动图片。")
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DataSaverChoice(
                title = "仅移动数据",
                subtitle = "Wi‑Fi 保持完整体验，使用手机流量时自动省流。",
                selected = state.dataSaverMode == DataSaverMode.CELLULAR,
                badge = "推荐",
                onClick = { onSelectMode(DataSaverMode.CELLULAR) },
            )
            DataSaverChoice(
                title = "始终开启",
                subtitle = "WireGuard 被系统误判为不计费网络时使用。",
                selected = state.dataSaverMode == DataSaverMode.ALWAYS,
                onClick = { onSelectMode(DataSaverMode.ALWAYS) },
            )
            DataSaverChoice(
                title = "关闭",
                subtitle = "加载完整会话、历史和自动图片。",
                selected = state.dataSaverMode == DataSaverMode.OFF,
                onClick = { onSelectMode(DataSaverMode.OFF) },
            )
            DataSaverChoice(
                title = "自定义",
                subtitle = "分别控制会话、历史、图片和文件传输。",
                selected = state.dataSaverMode == DataSaverMode.CUSTOM,
                trailingArrow = true,
                testTag = "onboarding-preferences-custom",
                onClick = onOpenCustom,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OnboardingChip(if (pageSize == 0) "加载全部会话" else "首批最多 $pageSize 个会话")
            OnboardingChip("最近 $historyTurns 轮历史")
            OnboardingChip("图片按策略加载")
        }
        Spacer(Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    "省流只影响手机侧",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Text(
                    "会减少会话、历史和图片传输，不会限制远端 Codex 执行任务或修改代码。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun CustomDataSaverPage(
    settings: CustomDataSaverSettings,
    onBack: () -> Unit,
    onSave: (CustomDataSaverSettings) -> Unit,
) {
    var draft by remember(settings) { mutableStateOf(settings.normalized()) }
    OnboardingPage(
        title = "自定义流量控制",
        step = 3,
        onBack = onBack,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.width(112.dp).height(50.dp),
                    shape = OnboardingButtonShape,
                ) {
                    Text("上一步")
                }
                Button(
                    onClick = { onSave(draft.normalized()) },
                    modifier = Modifier.weight(1f).height(50.dp).testTag("onboarding-custom-save"),
                    shape = OnboardingButtonShape,
                ) {
                    Text("保存")
                }
            }
        },
    ) {
        OnboardingKicker("自定义")
        OnboardingHeading("控制传输什么")
        OnboardingLead("只影响手机拉取和显示，不会限制远端 Codex 执行任务或修改代码。")
        Spacer(Modifier.height(14.dp))
        CustomDataSaverSettingsForm(
            settings = draft,
            onSettingsChange = { draft = it },
        )
    }
}

@Composable
private fun ReviewPage(
    state: AppUiState,
    onBack: () -> Unit,
    onConnect: () -> Unit,
) {
    val draft = state.onboardingDraft
    OnboardingPage(
        title = "确认并连接",
        step = 4,
        onBack = onBack,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.width(112.dp).height(50.dp),
                    shape = OnboardingButtonShape,
                ) {
                    Text("上一步")
                }
                Button(
                    onClick = onConnect,
                    modifier = Modifier.weight(1f).height(50.dp).testTag("onboarding-connect"),
                    shape = OnboardingButtonShape,
                ) {
                    Text("连接")
                }
            }
        },
    ) {
        OnboardingKicker("最后一步")
        OnboardingHeading("准备连接")
        OnboardingLead("连接成功后再选择远端项目根目录。第一次连接需要确认 SSH 主机指纹。")
        Spacer(Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
            Column(Modifier.padding(horizontal = 14.dp)) {
                ReviewRow("SSH 主机", "${draft.name}\n${draft.username}@${draft.host}:${draft.port}")
                ReviewRow(
                    "认证方式",
                    if (draft.authType == AuthType.PRIVATE_KEY) "SSH 私钥 · 已加密保存" else "密码 · 已加密保存",
                )
                ReviewRow("数据传输", state.dataSaverMode.reviewLabel(state))
            }
        }
        state.onboardingError?.let {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(CodexRadius.card),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    it,
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                "安全提示\n本机第一次连接时，会显示远端 SSH 的 SHA‑256 指纹。确认与电脑终端显示的一致后再信任。",
                modifier = Modifier.padding(13.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun ConnectingPage(host: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center)
                .padding(horizontal = CodexSpacing.pageGutter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(RoundedCornerShape(CodexRadius.large))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Terminal,
                    contentDescription = null,
                    modifier = Modifier.size(42.dp),
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Spacer(Modifier.height(24.dp))
            CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                "正在连接 ${host.ifBlank { "远程电脑" }}…",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "正在验证 SSH、读取远端 Codex 和项目会话。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun FailurePage(
    state: AppUiState,
    onEdit: () -> Unit,
    onRetry: () -> Unit,
) {
    val message = state.onboardingError
        ?: state.connectionMessage.ifBlank { "无法建立 SSH 连接" }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(40.dp))
            Text(
                "连接结果",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.width(40.dp))
        }
        Column(
            modifier = Modifier.weight(1f)
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CodexSpacing.pageGutter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(28.dp))
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(38.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(18.dp))
            OnboardingKicker("连接未完成", error = true)
            OnboardingHeading("无法连接到这台电脑")
            OnboardingLead("连接没有建立，因此不会进入工作区。")
            Spacer(Modifier.height(20.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(CodexRadius.card),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "SSH 错误",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(CodexRadius.card),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Text(
                    "先检查电脑是否在线、网络是否可达、SSH 端口是否填写正确。",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Surface(shadowElevation = 8.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.width(128.dp).height(50.dp).testTag("onboarding-failure-edit"),
                    shape = OnboardingButtonShape,
                ) {
                    Text("返回修改")
                }
                Button(
                    onClick = onRetry,
                    modifier = Modifier.weight(1f).height(50.dp).testTag("onboarding-failure-retry"),
                    shape = OnboardingButtonShape,
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("重新连接")
                }
            }
        }
    }
}

@Composable
private fun RootPage(
    state: AppUiState,
    onNavigate: (String) -> Unit,
    onChoose: (String) -> Unit,
) {
    val currentPath = state.rootPickerPath ?: state.projectRoot
    val parentPath = remoteParentPath(currentPath)
    OnboardingPage(
        title = "项目根目录",
        step = 5,
        footer = {
            Button(
                onClick = { onChoose(currentPath) },
                enabled = !state.isRootPickerLoading,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("onboarding-root-use"),
                shape = OnboardingButtonShape,
            ) {
                Text("使用此目录")
            }
        },
    ) {
        Surface(
            shape = RoundedCornerShape(CodexRadius.capsule),
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                "已连接 · ${state.activeConnection?.name ?: "远程电脑"}",
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Spacer(Modifier.height(8.dp))
        OnboardingKicker("远端工作区")
        OnboardingHeading("项目放在哪里？")
        OnboardingLead("现在已读取远端磁盘。以后新建项目都会放在所选根目录下。")
        Spacer(Modifier.height(15.dp))
        Surface(
            shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
            Column(Modifier.padding(12.dp)) {
                Row {
                    Text(
                        "正在浏览",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "可读写",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    currentPath,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "远端目录",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (parentPath != null) {
                TextButton(onClick = { onNavigate(parentPath) }) {
                    Text("上一级")
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
            Column {
                when {
                    state.isRootPickerLoading -> Row(
                        modifier = Modifier.fillMaxWidth().height(112.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                    state.rootPickerError != null -> Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(
                            state.rootPickerError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(onClick = { onNavigate(currentPath) }) {
                            Text("重试")
                        }
                    }
                    state.rootPickerEntries.isEmpty() -> Text(
                        "该目录为空",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> state.rootPickerEntries.forEachIndexed { index, entry ->
                        val path = appendRemotePath(currentPath, entry.name)
                        val preferred = path.trimEnd('/') == state.projectRoot.trimEnd('/')
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { onNavigate(path) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = if (preferred) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                )
                                if (preferred) {
                                    Text(
                                        "推荐目录",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                            if (preferred) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = "推荐目录",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (index != state.rootPickerEntries.lastIndex) {
                            Box(
                                Modifier.fillMaxWidth().height(1.dp)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "项目根目录：$currentPath\n可稍后在“设置 → 远端设置”中修改。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CompletePage(
    state: AppUiState,
    onEnter: () -> Unit,
) {
    OnboardingPage(
        title = "设置完成",
        step = null,
        footer = {
            Button(
                onClick = onEnter,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("onboarding-enter"),
                shape = OnboardingButtonShape,
            ) {
                Text("进入")
            }
        },
    ) {
        Spacer(Modifier.height(48.dp))
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(43.dp),
                tint = MaterialTheme.colorScheme.secondary,
            )
        }
        Spacer(Modifier.height(22.dp))
        OnboardingKicker("SSH 已连接")
        OnboardingHeading("一切就绪", centered = true)
        OnboardingLead(
            "已从 ${state.activeConnection?.name ?: "远程电脑"} 导入项目与会话，根目录也已设置完成。",
            centered = true,
        )
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            CompletionStat("${state.projects.size}", "个项目", Modifier.weight(1f))
            CompletionStat("${state.threads.size}", "个会话", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompletionRow("根目录：${state.projectRoot}")
                CompletionRow("连接信息可在“设置 → 远程主机”中修改")
                CompletionRow("数据传输可在“设置 → 数据传输”中调整")
            }
        }
    }
}

@Composable
private fun OnboardingPage(
    title: String,
    step: Int?,
    onBack: (() -> Unit)? = null,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                }
            } else {
                Spacer(Modifier.width(48.dp))
            }
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                step?.let { "$it / 5" }.orEmpty(),
                modifier = Modifier.width(48.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
        if (step != null) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = CodexSpacing.pageGutter, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                repeat(5) { index ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (index < step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                            ),
                    )
                }
            }
        }
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = CodexSpacing.pageGutter,
                        top = CodexSpacing.medium,
                        end = CodexSpacing.pageGutter,
                        bottom = CodexSpacing.large,
                    ),
                content = content,
            )
        }
        Surface(shadowElevation = 8.dp) {
            Box(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = CodexSpacing.pageGutter, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                    footer()
                }
            }
        }
    }
}

@Composable
private fun OnboardingKicker(text: String, error: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun OnboardingHeading(text: String, centered: Boolean = false) {
    Text(
        text,
        modifier = if (centered) Modifier.fillMaxWidth() else Modifier,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
    )
}

@Composable
private fun OnboardingLead(
    text: String,
    centered: Boolean = false,
) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
    )
}

@Composable
private fun OnboardingCheckRow(title: String, copy: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            Icons.Outlined.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.secondary,
        )
        Spacer(Modifier.width(9.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
            Text(
                copy,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DataSaverChoice(
    title: String,
    subtitle: String,
    selected: Boolean,
    badge: String? = null,
    trailingArrow: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick),
            shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                if (!selected) {
                    Box(
                        Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                    )
                    Box(Modifier.size(15.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface))
                } else {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimary))
                }
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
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
                                color = MaterialTheme.colorScheme.secondary,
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
            if (trailingArrow) {
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun OnboardingChip(text: String) {
    Surface(
        shape = RoundedCornerShape(CodexRadius.capsule),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun CompletionStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CompletionRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Outlined.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
            tint = MaterialTheme.colorScheme.secondary,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun OnboardingStep.previousStep(): OnboardingStep? = when (this) {
    OnboardingStep.WELCOME -> null
    OnboardingStep.CONNECTION -> OnboardingStep.WELCOME
    OnboardingStep.PREFERENCES -> OnboardingStep.CONNECTION
    OnboardingStep.CUSTOM_DATA_SAVER -> OnboardingStep.PREFERENCES
    OnboardingStep.REVIEW -> OnboardingStep.PREFERENCES
    OnboardingStep.FAILURE -> OnboardingStep.CONNECTION
    OnboardingStep.CONNECTING,
    OnboardingStep.ROOT,
    OnboardingStep.COMPLETE,
    -> null
}

private fun ConnectionDraftIssue.onboardingMessage(): String = when (this) {
    ConnectionDraftIssue.CONNECTION_NAME -> "请填写显示名称。"
    ConnectionDraftIssue.HOST -> "请填写 SSH 主机地址。"
    ConnectionDraftIssue.PORT -> "端口必须在 1 到 65535 之间。"
    ConnectionDraftIssue.USERNAME -> "请填写用户名。"
    ConnectionDraftIssue.PASSWORD -> "请填写 SSH 密码。"
    ConnectionDraftIssue.PRIVATE_KEY -> "请粘贴 OpenSSH 或 PEM 私钥。"
}

private fun DataSaverMode.reviewLabel(state: AppUiState): String = when (this) {
    DataSaverMode.OFF -> "关闭"
    DataSaverMode.CELLULAR -> "仅移动数据 · 推荐"
    DataSaverMode.ALWAYS -> "始终开启"
    DataSaverMode.CUSTOM -> if (state.isMeteredNetwork) {
        val pageSize = state.customDataSaverSettings.threadPageSize
        val pageLabel = if (pageSize == 0) "全部会话" else "$pageSize 条会话"
        "自定义 · $pageLabel / ${state.customDataSaverSettings.historyTurns} 轮历史"
    } else {
        "自定义 · 当前 Wi‑Fi 使用完整模式"
    }
}

private val OnboardingButtonShape = RoundedCornerShape(CodexRadius.card)
