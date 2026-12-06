package com.codex.remote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.codex.remote.domain.AppUiState
import com.codex.remote.ui.theme.CodexGreen
import com.codex.remote.ui.theme.MonoText

private val TerminalBackground = Color(0xFF101216)
private val TerminalForeground = Color(0xFFE7E9EE)
private val TerminalMuted = Color(0xFF8B929E)

@Composable
internal fun TerminalDialog(
    state: AppUiState,
    onClose: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onClear: () -> Unit,
    onSend: (String) -> Unit,
    onResize: (Int, Int) -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            TerminalPanel(
                state = state,
                onStart = onStart,
                onStop = onStop,
                onClear = onClear,
                onSend = onSend,
                onResize = onResize,
                modifier = Modifier.fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                onClose = onClose,
            )
        }
    }
}

@Composable
internal fun TerminalPanel(
    state: AppUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onClear: () -> Unit,
    onSend: (String) -> Unit,
    onResize: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
) {
    var input by remember { mutableStateOf("") }
    val terminal = state.terminal
    val output = remember(terminal.output) { stripTerminalControl(terminal.output) }
    val scrollState = rememberScrollState()

    LaunchedEffect(output) {
        if (scrollState.maxValue > 0) scrollState.scrollTo(scrollState.maxValue)
    }

    Column(modifier) {
            Row(
                modifier = Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onClose != null) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "关闭终端")
                    }
                } else {
                    Spacer(Modifier.width(6.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text("终端", style = MaterialTheme.typography.titleMedium)
                    Text(
                        terminal.cwd.ifBlank { state.selectedProjectPath.orEmpty() },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TerminalStatusLabel(terminal.isRunning, terminal.exitCode)
                IconButton(onClick = onClear, enabled = output.isNotEmpty()) {
                    Icon(Icons.Outlined.ClearAll, contentDescription = "清空终端")
                }
                if (terminal.isRunning) {
                    IconButton(onClick = onStop) {
                        Icon(Icons.Outlined.Stop, contentDescription = "停止终端")
                    }
                } else {
                    IconButton(onClick = onStart) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = "启动终端")
                    }
                }
            }
            HorizontalDivider()
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().background(TerminalBackground),
            ) {
                val cols = (maxWidth.value / 8f).toInt().coerceIn(40, 240)
                val rows = (maxHeight.value / 18f).toInt().coerceIn(10, 120)
                LaunchedEffect(cols, rows, terminal.processId, terminal.isRunning) {
                    if (terminal.isRunning) onResize(cols, rows)
                }
                if (output.isBlank()) {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            if (terminal.isRunning) "终端已启动，正在等待输出…" else "还没有运行中的终端",
                            color = TerminalMuted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "终端运行在远端 Codex 的工作目录，支持 PTY 和实时输入。",
                            color = TerminalMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        SelectionContainer {
                            Text(
                                output,
                                style = MonoText.copy(fontFamily = FontFamily.Monospace),
                                color = TerminalForeground,
                            )
                        }
                    }
                }
            }
            terminal.error?.let { error ->
                Text(
                    error,
                    modifier = Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            HorizontalDivider()
            Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TerminalKey("Ctrl+C") { onSend("\u0003") }
                    TerminalKey("Ctrl+D") { onSend("\u0004") }
                    TerminalKey("Tab") { onSend("\t") }
                    TerminalKey("Esc") { onSend("\u001b") }
                    TerminalKey("↑") { onSend("\u001b[A") }
                    TerminalKey("↓") { onSend("\u001b[B") }
                    TerminalKey("←") { onSend("\u001b[D") }
                    TerminalKey("→") { onSend("\u001b[C") }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("输入命令…") },
                        singleLine = true,
                        textStyle = MonoText.copy(fontFamily = FontFamily.Monospace),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (input.isNotEmpty()) {
                                    onSend("$input\r")
                                    input = ""
                                }
                            },
                        ),
                        enabled = terminal.isRunning,
                    )
                    Button(
                        onClick = {
                            onSend("$input\r")
                            input = ""
                        },
                        enabled = terminal.isRunning,
                    ) {
                        Text("发送")
                    }
                }
            }
    }
}

@Composable
private fun TerminalStatusLabel(running: Boolean, exitCode: Int?) {
    Row(
        modifier = Modifier.padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(7.dp)
                .height(7.dp)
                .background(
                    color = when {
                        running -> CodexGreen
                        exitCode == null -> MaterialTheme.colorScheme.outline
                        exitCode == 0 -> CodexGreen
                        else -> MaterialTheme.colorScheme.error
                    },
                    shape = CircleShape,
                ),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            when {
                running -> "运行中"
                exitCode == null -> "未启动"
                else -> "已退出 $exitCode"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TerminalKey(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

internal fun stripTerminalControl(input: String): String {
    if (input.isEmpty()) return input
    return input
        .replace(OSC_ESCAPE, "")
        .replace(CSI_ESCAPE, "")
        .replace(CHARSET_ESCAPE, "")
        .replace(SIMPLE_ESCAPE, "")
        .replace("\u0008", "")
        .replace("\r", "")
}

private val OSC_ESCAPE = Regex("\u001B\\][^\u0007]*(?:\u0007|\u001B\\\\)")
private val CSI_ESCAPE = Regex("\u001B\\[[0-?]*[ -/]*[@-~]")
private val CHARSET_ESCAPE = Regex("\u001B[()][0-9A-Za-z]")
private val SIMPLE_ESCAPE = Regex("\u001B[=>]")
