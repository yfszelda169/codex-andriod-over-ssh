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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import com.codex.remote.i18n.Text
import androidx.compose.material3.Text as MaterialText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.DiffLineKind
import com.codex.remote.domain.ParsedDiffLine
import com.codex.remote.domain.RemoteChangedFile
import com.codex.remote.domain.ReviewTargetKind
import com.codex.remote.domain.CodeTokenKind
import com.codex.remote.domain.parseUnifiedDiffLines
import com.codex.remote.domain.tokenizeCodeLine
import com.codex.remote.ui.theme.CodexRadius
import com.codex.remote.ui.theme.CodexSpacing
import com.codex.remote.ui.theme.MonoText

internal data class ReviewLineComment(
    val path: String,
    val lineLabel: String,
    val comment: String,
) {
    val key: String get() = "$path\u0000$lineLabel"
}

private data class CommentTarget(
    val path: String,
    val lineLabel: String,
)

@Composable
internal fun ChangesDialog(
    state: AppUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onStartReview: (ReviewTargetKind, String) -> Unit,
    onStage: (String) -> Unit,
    onUnstage: (String) -> Unit,
    onStageAll: () -> Unit,
    onRevert: (String, Boolean) -> Unit,
    onCommit: (String) -> Unit,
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
            ChangesPanel(
                state = state,
                onDismiss = onDismiss,
                onRefresh = onRefresh,
                onStartReview = onStartReview,
                onStage = onStage,
                onUnstage = onUnstage,
                onStageAll = onStageAll,
                onRevert = onRevert,
                onCommit = onCommit,
                modifier = Modifier.fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                onClose = onDismiss,
            )
        }
    }
}

@Composable
internal fun ChangesPanel(
    state: AppUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onStartReview: (ReviewTargetKind, String) -> Unit,
    onStage: (String) -> Unit,
    onUnstage: (String) -> Unit,
    onStageAll: () -> Unit,
    onRevert: (String, Boolean) -> Unit,
    onCommit: (String) -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
) {
    var expandedPath by remember { mutableStateOf<String?>(null) }
    var comments by remember { mutableStateOf(emptyList<ReviewLineComment>()) }
    var commentTarget by remember { mutableStateOf<CommentTarget?>(null) }
    var revertTarget by remember { mutableStateOf<RemoteChangedFile?>(null) }
    var commitOpen by remember { mutableStateOf(false) }
    var baseBranchMenuOpen by remember { mutableStateOf(false) }
    val changes = state.changes

    Column(modifier) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(60.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onClose != null) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Outlined.Close, contentDescription = "关闭变更页面")
                        }
                    }
                    Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Changes", style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOfNotNull(
                                changes?.branch?.takeIf(String::isNotBlank),
                                changes?.files?.size?.let { "$it 个文件" },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onRefresh, enabled = !state.isChangesLoading) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "刷新变更")
                    }
                }
                HorizontalDivider()
                when {
                    state.isChangesLoading -> Box(
                        Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.height(10.dp))
                            Text("正在读取远端 Git 变更…")
                        }
                    }

                    state.changesError != null -> Box(
                        Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(state.changesError, color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = onRefresh) { Text("重试") }
                        }
                    }

                    changes == null || changes.files.isEmpty() -> Box(
                        Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "当前工作区没有未提交变更",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    else -> LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            start = CodexSpacing.pageGutter,
                            end = CodexSpacing.pageGutter,
                            top = 10.dp,
                            bottom = 18.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(changes.files, key = { it.path }) { file ->
                            ChangedFileCard(
                                file = file,
                                expanded = expandedPath == file.path,
                                comments = comments,
                                gitActionRunning = state.isGitActionRunning,
                                onToggle = {
                                    expandedPath = file.path.takeUnless { expandedPath == file.path }
                                },
                                onAddComment = { lineLabel ->
                                    commentTarget = CommentTarget(file.path, lineLabel)
                                },
                                onStage = { onStage(file.path) },
                                onUnstage = { onUnstage(file.path) },
                                onRevert = { revertTarget = file },
                            )
                        }
                    }
                }
                if (!state.isChangesLoading && changes != null) {
                    HorizontalDivider()
                    state.gitActionError?.let { error ->
                        Text(
                            error,
                            modifier = Modifier.fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (state.isGitActionRunning) "正在执行 Git 操作…" else "Git 操作",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            enabled = !state.isGitActionRunning &&
                                changes.files.any { it.hasUnstaged },
                            onClick = onStageAll,
                        ) {
                            Text("全部暂存")
                        }
                        Button(
                            enabled = !state.isGitActionRunning && changes.files.any { it.isStaged },
                            onClick = { commitOpen = true },
                        ) {
                            Text("提交")
                        }
                    }
                    HorizontalDivider()
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            if (comments.isEmpty()) {
                                "点 diff 行号旁的评论按钮添加行内意见"
                            } else {
                                "已添加 ${comments.size} 条行内意见"
                            },
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onStartReview(ReviewTargetKind.UNCOMMITTED_CHANGES, "")
                                    onDismiss()
                                },
                            ) {
                                Text("审查全部")
                            }
                            Box {
                                OutlinedButton(
                                    enabled = changes.branches.isNotEmpty(),
                                    onClick = { baseBranchMenuOpen = true },
                                ) {
                                    Text("基线审查")
                                }
                                DropdownMenu(
                                    expanded = baseBranchMenuOpen,
                                    onDismissRequest = { baseBranchMenuOpen = false },
                                ) {
                                    changes.branches.forEach { branch ->
                                        DropdownMenuItem(
                                            text = { Text(branch) },
                                            onClick = {
                                                baseBranchMenuOpen = false
                                                onStartReview(ReviewTargetKind.BASE_BRANCH, branch)
                                                onDismiss()
                                            },
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    val instructions = if (comments.isEmpty()) {
                                        "请审查当前工作区的未提交变更。"
                                    } else {
                                        buildReviewCommentsPrompt(comments)
                                    }
                                    onStartReview(ReviewTargetKind.CUSTOM, instructions)
                                    onDismiss()
                                },
                            ) {
                                Text(if (comments.isEmpty()) "开始审查" else "提交 review")
                            }
                        }
                    }
                }
    }

    commentTarget?.let { target ->
        val existing = comments.firstOrNull { it.path == target.path && it.lineLabel == target.lineLabel }
        var body by remember(target) { mutableStateOf(existing?.comment.orEmpty()) }
        AlertDialog(
            onDismissRequest = { commentTarget = null },
            title = { Text("行内评论") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${target.path} · ${target.lineLabel}",
                        style = MonoText,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("评论内容") },
                        minLines = 3,
                        maxLines = 7,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val next = ReviewLineComment(target.path, target.lineLabel, body.trim())
                        comments = comments.filterNot { it.key == next.key } +
                            listOfNotNull(next.takeIf { it.comment.isNotBlank() })
                        commentTarget = null
                    },
                ) {
                    Text("保存")
                }
            },
            dismissButton = {
                Row {
                    if (existing != null) {
                        TextButton(
                            onClick = {
                                comments = comments.filterNot {
                                    it.path == target.path && it.lineLabel == target.lineLabel
                                }
                                commentTarget = null
                            },
                        ) {
                            Text("删除")
                        }
                    }
                    TextButton(onClick = { commentTarget = null }) { Text("取消") }
                }
            },
        )
    }

    if (commitOpen) {
        var commitMessage by remember(commitOpen) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { commitOpen = false },
            title = { Text("提交 Git 变更") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("只会提交已经暂存的文件。")
                    OutlinedTextField(
                        value = commitMessage,
                        onValueChange = { commitMessage = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("提交说明") },
                        minLines = 2,
                        maxLines = 5,
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !state.isGitActionRunning && commitMessage.isNotBlank(),
                    onClick = {
                        onCommit(commitMessage)
                        commitOpen = false
                    },
                ) {
                    Text("提交")
                }
            },
            dismissButton = {
                TextButton(onClick = { commitOpen = false }) { Text("取消") }
            },
        )
    }

    revertTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { revertTarget = null },
            title = { Text("撤销文件变更？") },
            text = {
                Text(
                    if (target.isUntracked) {
                        "将删除未跟踪文件 ${target.path}，此操作无法从 Git 恢复。"
                    } else {
                        "将把 ${target.path} 恢复到 HEAD 状态，已暂存和未暂存的修改都会丢失。"
                    },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isGitActionRunning,
                    onClick = {
                        onRevert(target.path, target.isUntracked)
                        revertTarget = null
                    },
                ) {
                    Text("撤销", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { revertTarget = null }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun ChangedFileCard(
    file: RemoteChangedFile,
    expanded: Boolean,
    comments: List<ReviewLineComment>,
    gitActionRunning: Boolean,
    onToggle: () -> Unit,
    onAddComment: (String) -> Unit,
    onStage: () -> Unit,
    onUnstage: () -> Unit,
    onRevert: () -> Unit,
) {
    val counts = diffLineCounts(file.diff)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FileStatusBadge(file.status)
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        file.path,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (file.diff.isNotBlank()) {
                        Text(
                            "+${counts.first}  -${counts.second}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    if (expanded) "收起" else "展开",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (expanded) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (file.hasUnstaged) {
                        TextButton(
                            enabled = !gitActionRunning,
                            onClick = onStage,
                        ) {
                            Text("暂存")
                        }
                    }
                    if (file.isStaged) {
                        TextButton(
                            enabled = !gitActionRunning,
                            onClick = onUnstage,
                        ) {
                            Text("取消暂存")
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        enabled = !gitActionRunning,
                        onClick = onRevert,
                    ) {
                        Text("撤销", color = MaterialTheme.colorScheme.error)
                    }
                }
                HorizontalDivider()
                if (file.diff.isBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "未跟踪文件或没有可显示的文本 diff",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { onAddComment("文件") }) { Text("评论文件") }
                    }
                } else {
                    val lines = parseUnifiedDiffLines(file.diff)
                    lines.forEachIndexed { index, line ->
                        val lineLabel = diffCommentLineLabel(line, index)
                        val comment = comments.firstOrNull {
                            it.path == file.path && it.lineLabel == lineLabel
                        }
                        DiffLineRow(
                            path = file.path,
                            line = line,
                            comment = comment,
                            onComment = lineLabel.takeIf { line.kind != DiffLineKind.META }?.let {
                                { onAddComment(it) }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiffLineRow(
    path: String,
    line: ParsedDiffLine,
    comment: ReviewLineComment?,
    onComment: (() -> Unit)?,
) {
    val background = when (line.kind) {
        DiffLineKind.ADDED -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        DiffLineKind.REMOVED -> MaterialTheme.colorScheme.error.copy(alpha = 0.10f)
        DiffLineKind.HUNK -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        DiffLineKind.META -> MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
        DiffLineKind.CONTEXT -> Color.Transparent
    }
    val codeTokens = remember(path, line.text, line.kind) {
        if (line.kind == DiffLineKind.ADDED ||
            line.kind == DiffLineKind.REMOVED ||
            line.kind == DiffLineKind.CONTEXT
        ) {
            tokenizeCodeLine(path, line.text)
        } else {
            emptyList()
        }
    }
    val highlighted = buildAnnotatedString {
        append(line.text)
        codeTokens.forEach { token ->
            val color = when (token.kind) {
                CodeTokenKind.KEYWORD -> MaterialTheme.colorScheme.tertiary
                CodeTokenKind.STRING -> MaterialTheme.colorScheme.primary
                CodeTokenKind.NUMBER -> MaterialTheme.colorScheme.secondary
                CodeTokenKind.COMMENT -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            addStyle(SpanStyle(color = color), token.start, token.end)
        }
    }
    val displayedText = if (line.text.isEmpty()) buildAnnotatedString { append(" ") } else highlighted
    Column(Modifier.fillMaxWidth().background(background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 2.dp, top = 1.dp, bottom = 1.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                line.newLine?.toString() ?: line.oldLine?.toString().orEmpty(),
                modifier = Modifier.width(34.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SelectionContainer(Modifier.weight(1f)) {
                MaterialText(
                    displayedText,
                    style = MonoText,
                    color = when (line.kind) {
                        DiffLineKind.HUNK -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
            if (onComment != null) {
                IconButton(onClick = onComment, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Comment,
                        contentDescription = "添加行内评论",
                        modifier = Modifier.size(15.dp),
                        tint = if (comment == null) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
            } else {
                Spacer(Modifier.width(28.dp))
            }
        }
        comment?.let {
            Text(
                "评论：${it.comment}",
                modifier = Modifier.fillMaxWidth().padding(start = 42.dp, end = 12.dp, bottom = 5.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun FileStatusBadge(status: String) {
    val label = when {
        status == "??" -> "未跟踪"
        'A' in status -> "新增"
        'D' in status -> "删除"
        'R' in status -> "重命名"
        'M' in status -> "修改"
        else -> status.trim().ifBlank { "变更" }
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

internal fun diffCommentLineLabel(line: ParsedDiffLine, index: Int): String = when {
    line.newLine != null -> "新第 ${line.newLine} 行"
    line.oldLine != null -> "旧第 ${line.oldLine} 行"
    else -> "位置 $index"
}

internal fun buildReviewCommentsPrompt(comments: List<ReviewLineComment>): String = buildString {
    appendLine("请审查当前工作区的未提交变更，并处理下面的行内评论。")
    appendLine("不要把评论当成已经确认的正确修改；请先结合代码上下文判断。")
    comments.forEachIndexed { index, item ->
        appendLine()
        append(index + 1)
        append(". ")
        append(item.path)
        append("（")
        append(item.lineLabel)
        append("）")
        appendLine()
        appendLine(item.comment)
    }
}.trimEnd()
