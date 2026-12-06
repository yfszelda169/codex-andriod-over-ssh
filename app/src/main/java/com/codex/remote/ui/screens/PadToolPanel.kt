package com.codex.remote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.codex.remote.i18n.Text
import com.codex.remote.i18n.LocalLanguageTranslator
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.ReviewTargetKind
import com.codex.remote.domain.TimelineItem
import com.codex.remote.domain.TimelineKind
import com.codex.remote.ui.layout.PadToolPanelWidth
import com.codex.remote.ui.layout.PadToolRailWidth
import com.codex.remote.ui.theme.CodexRadius

internal enum class PadTool(
    val label: String,
    val icon: ImageVector,
) {
    SIDE_CHAT("侧聊", Icons.Outlined.Forum),
    TERMINAL("终端", Icons.Outlined.Terminal),
    CHANGES("Changes", Icons.Outlined.Code),
    MCP("MCP", Icons.Outlined.Hub),
}

@Composable
internal fun PadToolPanel(
    state: AppUiState,
    selectedTool: PadTool,
    collapsed: Boolean,
    onSelectTool: (PadTool) -> Unit,
    onToggleCollapsed: () -> Unit,
    onOpenChanges: () -> Unit,
    onClearChanges: () -> Unit,
    onStageChangedFile: (String) -> Unit,
    onUnstageChangedFile: (String) -> Unit,
    onStageAllChanges: () -> Unit,
    onRevertChangedFile: (String, Boolean) -> Unit,
    onCommitChanges: (String) -> Unit,
    onStartReview: (ReviewTargetKind, String) -> Unit,
    onStartTerminal: () -> Unit,
    onStopTerminal: () -> Unit,
    onClearTerminal: () -> Unit,
    onSendTerminalInput: (String) -> Unit,
    onResizeTerminal: (Int, Int) -> Unit,
    onReloadMcpServers: () -> Unit,
    onStartMcpLogin: (String) -> Unit,
    onReadMcpResource: (String, String) -> Unit,
    onCallMcpTool: (String, String, String) -> Unit,
    onClearMcpResult: () -> Unit,
    onOpenPadSideChat: () -> Unit,
    onNewPadSideChat: () -> Unit,
    onSendPadSideChat: (String) -> Unit,
    onStopPadSideChat: () -> Unit,
) {
    val translator = LocalLanguageTranslator.current
    if (collapsed) {
        Surface(
            modifier = Modifier.width(PadToolRailWidth).fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("pad-tool-rail"),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(onClick = onToggleCollapsed) {
                    Icon(
                        Icons.Outlined.ChevronLeft,
                        contentDescription = translator.translate("展开工具台"),
                    )
                }
                HorizontalDivider(Modifier.padding(horizontal = 10.dp))
                PadTool.entries.forEach { tool ->
                    IconButton(
                        onClick = {
                            onSelectTool(tool)
                            onToggleCollapsed()
                        },
                        modifier = Modifier.testTag("pad-rail-${tool.name.lowercase()}"),
                    ) {
                        Icon(
                            tool.icon,
                            contentDescription = translator.translate(tool.label),
                            tint = if (tool == selectedTool) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
        return
    }

    Surface(
        modifier = Modifier.width(PadToolPanelWidth).fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("pad-tool-panel"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(58.dp).padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("工具台", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "终端、变更、MCP 与临时侧聊",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onToggleCollapsed) {
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = translator.translate("收起工具台"),
                    )
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PadTool.entries.forEach { tool ->
                    PadToolTab(
                        tool = tool,
                        selected = tool == selectedTool,
                        onClick = { onSelectTool(tool) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            HorizontalDivider()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTool) {
                    PadTool.SIDE_CHAT -> PadSideChatPanel(
                        state = state,
                        onOpen = onOpenPadSideChat,
                        onNew = onNewPadSideChat,
                        onSend = onSendPadSideChat,
                        onStop = onStopPadSideChat,
                    )
                    PadTool.TERMINAL -> TerminalPanel(
                        state = state,
                        onStart = onStartTerminal,
                        onStop = onStopTerminal,
                        onClear = onClearTerminal,
                        onSend = onSendTerminalInput,
                        onResize = onResizeTerminal,
                        modifier = Modifier.fillMaxSize(),
                    )
                    PadTool.CHANGES -> ChangesPanel(
                        state = state,
                        onDismiss = onClearChanges,
                        onRefresh = onOpenChanges,
                        onStartReview = onStartReview,
                        onStage = onStageChangedFile,
                        onUnstage = onUnstageChangedFile,
                        onStageAll = onStageAllChanges,
                        onRevert = onRevertChangedFile,
                        onCommit = onCommitChanges,
                        modifier = Modifier.fillMaxSize(),
                    )
                    PadTool.MCP -> McpPanel(
                        state = state,
                        onDismiss = onClearMcpResult,
                        onRefresh = onReloadMcpServers,
                        onLogin = onStartMcpLogin,
                        onReadResource = onReadMcpResource,
                        onCallTool = onCallMcpTool,
                        onClearResult = onClearMcpResult,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PadToolTab(
    tool: PadTool,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val translator = LocalLanguageTranslator.current
    Surface(
        modifier = modifier.height(48.dp).clickable(onClick = onClick)
            .testTag("pad-tool-${tool.name.lowercase()}"),
        shape = RoundedCornerShape(CodexRadius.card),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                tool.icon,
                contentDescription = translator.translate(tool.label),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun PadSideChatPanel(
    state: AppUiState,
    onOpen: () -> Unit,
    onNew: () -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
) {
    val translator = LocalLanguageTranslator.current
    val timeline = state.padSideChatTimeline
    val presentation = remember(timeline, state.padSideChatRunning) {
        buildConversationPresentation(timeline, state.padSideChatRunning)
    }
    val listState = rememberLazyListState()
    var draft by rememberSaveable(state.padSideChatThreadId) { mutableStateOf("") }

    LaunchedEffect(
        presentation.size,
        presentation.lastOrNull()?.item?.body?.length,
        state.padSideChatRunning,
    ) {
        if (presentation.isNotEmpty()) {
            listState.animateScrollToItem(
                if (state.padSideChatRunning &&
                    presentation.lastOrNull()?.item?.kind != TimelineKind.AGENT
                ) {
                    presentation.size
                } else {
                    presentation.lastIndex
                },
            )
        }
    }

    Column(Modifier.fillMaxSize().testTag("pad-side-chat-panel")) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    state.padSideChatSourceTitle.ifBlank { "临时侧聊" },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "临时会话，不写入主会话历史",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onNew,
                enabled = state.selectedThreadId != null &&
                    !state.padSideChatLoading &&
                    !state.padSideChatRunning,
            ) {
                Icon(
                    Icons.Outlined.Refresh,
                    contentDescription = translator.translate("新建侧聊"),
                )
            }
        }
        HorizontalDivider(Modifier.padding(top = 8.dp))

        when {
            state.padSideChatLoading -> Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.height(10.dp))
                    Text("正在创建临时侧聊…", style = MaterialTheme.typography.bodySmall)
                }
            }

            state.padSideChatThreadId == null -> Box(
                Modifier.weight(1f).fillMaxWidth().padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.AddComment,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (state.padSideChatError != null) {
                            state.padSideChatError
                        } else if (state.selectedThreadId == null) {
                            "先打开一个主会话，再从它的上下文创建侧聊"
                        } else {
                            "在右侧临时追问，不打断主会话，也不写入历史"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.padSideChatError != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onOpen,
                        enabled = state.selectedThreadId != null && !state.padSideChatLoading,
                    ) {
                        Text("开始侧聊")
                    }
                }
            }

            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(presentation, key = { it.item.id }) { item ->
                    Box(
                        Modifier.fillMaxWidth()
                            .testTag("pad-side-chat-item-${item.item.id}"),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        if (item.processItems.isNotEmpty()) {
                            TurnProcessSummary(item, Modifier.fillMaxWidth())
                        } else {
                            TimelineRow(item.item, Modifier.fillMaxWidth())
                        }
                    }
                }
                if (state.padSideChatRunning &&
                    presentation.lastOrNull()?.item?.kind != TimelineKind.AGENT
                ) {
                    item(key = "pad-side-chat-working") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "侧聊运行中",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        state.padSideChatError?.takeIf { state.padSideChatThreadId != null }?.let { error ->
            Text(
                error,
                modifier = Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }

        if (state.padSideChatThreadId != null) {
            HorizontalDivider()
            Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                if (state.padSideChatRunning) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "运行中",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = onStop,
                            enabled = state.padSideChatTurnId != null,
                        ) {
                            Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("停止")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.weight(1f).testTag("pad-side-chat-input"),
                        placeholder = { Text("继续追问…") },
                        maxLines = 5,
                        enabled = !state.padSideChatRunning,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (draft.isNotBlank() && !state.padSideChatRunning) {
                                    onSend(draft)
                                    draft = ""
                                }
                            },
                        ),
                    )
                    IconButton(
                        onClick = {
                            onSend(draft)
                            draft = ""
                        },
                        modifier = Modifier.testTag("pad-side-chat-send"),
                        enabled = draft.isNotBlank() && !state.padSideChatRunning,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Send,
                            contentDescription = translator.translate("发送侧聊消息"),
                        )
                    }
                }
            }
        }
    }
}
