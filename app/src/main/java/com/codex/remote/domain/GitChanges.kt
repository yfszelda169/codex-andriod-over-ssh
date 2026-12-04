package com.codex.remote.domain

data class RemoteFileMatch(
    val path: String,
    val fileName: String,
    val matchType: String,
    val score: Int,
    val indices: List<Int> = emptyList(),
)

data class RemoteChangedFile(
    val path: String,
    val status: String,
    val diff: String,
) {
    val isUntracked: Boolean get() = status == "??"
    val isStaged: Boolean get() = !isUntracked && status.getOrNull(0)?.let { it != ' ' } == true
    val hasUnstaged: Boolean get() = isUntracked || status.getOrNull(1)?.let { it != ' ' } == true
}

data class RemoteChanges(
    val cwd: String,
    val branch: String,
    val files: List<RemoteChangedFile>,
    val branches: List<String> = emptyList(),
    val defaultBaseBranch: String? = null,
)

enum class DiffLineKind {
    HUNK,
    CONTEXT,
    ADDED,
    REMOVED,
    META,
}

data class ParsedDiffLine(
    val kind: DiffLineKind,
    val text: String,
    val oldLine: Int?,
    val newLine: Int?,
)

internal data class GitStatusEntry(
    val path: String,
    val status: String,
)

internal data class ParsedGitStatus(
    val branch: String,
    val entries: List<GitStatusEntry>,
)

internal fun parseGitStatus(output: String): ParsedGitStatus {
    var branch = ""
    val entries = linkedMapOf<String, GitStatusEntry>()
    output.lineSequence().forEach { rawLine ->
        val line = rawLine.trimEnd()
        when {
            line.startsWith("## ") -> {
                branch = line.removePrefix("## ")
                    .substringBefore("...")
                    .substringBefore(" [")
                    .removePrefix("No commits yet on ")
                    .trim()
            }

            line.length >= 4 && line[2] == ' ' -> {
                val status = line.take(2)
                var path = line.substring(3).trim()
                if ('R' in status || 'C' in status) {
                    path = path.substringAfter(" -> ", path)
                }
                path = unquoteGitPath(path)
                if (path.isNotBlank()) {
                    entries[path] = GitStatusEntry(path, status)
                }
            }
        }
    }
    return ParsedGitStatus(branch = branch, entries = entries.values.toList())
}

internal fun parseGitDiffFiles(diff: String): Map<String, String> {
    if (diff.isBlank()) return emptyMap()
    val files = linkedMapOf<String, StringBuilder>()
    var currentPath: String? = null
    diff.lineSequence().forEach { line ->
        if (line.startsWith("diff --git ")) {
            currentPath = parseGitDiffPath(line)
            if (currentPath != null) files.getOrPut(currentPath!!) { StringBuilder() }
            return@forEach
        }
        currentPath?.let { path -> files[path]?.append(line)?.append('\n') }
    }
    return files.mapValues { (_, body) -> body.toString().trimEnd() }
}

internal fun buildRemoteChanges(
    cwd: String,
    statusOutput: String,
    worktreeDiff: String,
    stagedDiff: String,
): RemoteChanges {
    val parsedStatus = parseGitStatus(statusOutput)
    val diffs = linkedMapOf<String, String>()
    parseGitDiffFiles(worktreeDiff).forEach { (path, diff) -> diffs[path] = diff }
    parseGitDiffFiles(stagedDiff).forEach { (path, diff) ->
        diffs[path] = listOf(diffs[path].orEmpty(), diff)
            .filter(String::isNotBlank)
            .joinToString("\n\n")
    }
    val files = linkedMapOf<String, RemoteChangedFile>()
    parsedStatus.entries.forEach { entry ->
        files[entry.path] = RemoteChangedFile(
            path = entry.path,
            status = entry.status,
            diff = diffs.remove(entry.path).orEmpty(),
        )
    }
    diffs.forEach { (path, diff) ->
        files[path] = RemoteChangedFile(path = path, status = "M ", diff = diff)
    }
    return RemoteChanges(
        cwd = cwd,
        branch = parsedStatus.branch,
        files = files.values.toList(),
    )
}

internal fun parseUnifiedDiffLines(diff: String, maxLines: Int = 800): List<ParsedDiffLine> {
    if (diff.isBlank()) return emptyList()
    val result = mutableListOf<ParsedDiffLine>()
    var oldLine = 0
    var newLine = 0
    diff.lineSequence().forEach { line ->
        if (result.size >= maxLines) return@forEach
        when {
            line.startsWith("@@ ") -> {
                val match = HUNK_HEADER.find(line)
                oldLine = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                newLine = match?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
                result += ParsedDiffLine(DiffLineKind.HUNK, line, null, null)
            }

            line.startsWith("+++ ") ||
                line.startsWith("--- ") ||
                line.startsWith("diff --git ") ||
                line.startsWith("index ") -> Unit

            line.startsWith("+") -> {
                result += ParsedDiffLine(DiffLineKind.ADDED, line.drop(1), null, newLine)
                newLine++
            }

            line.startsWith("-") -> {
                result += ParsedDiffLine(DiffLineKind.REMOVED, line.drop(1), oldLine, null)
                oldLine++
            }

            line.startsWith(" ") -> {
                result += ParsedDiffLine(DiffLineKind.CONTEXT, line.drop(1), oldLine, newLine)
                oldLine++
                newLine++
            }

            line.startsWith("\\") || line.startsWith("Binary files ") ||
                line.startsWith("GIT binary patch") -> {
                result += ParsedDiffLine(DiffLineKind.META, line, null, null)
            }
        }
    }
    if (result.size == maxLines && diff.lineSequence().count() > maxLines) {
        result += ParsedDiffLine(DiffLineKind.META, "… diff 已截断", null, null)
    }
    return result
}

private fun parseGitDiffPath(line: String): String? {
    val rest = line.removePrefix("diff --git ")
    val separator = rest.lastIndexOf(" b/")
    if (separator < 0) return null
    return unquoteGitPath(rest.substring(separator + 3))
}

private fun unquoteGitPath(path: String): String {
    val trimmed = path.trim()
    if (trimmed.length < 2 || !trimmed.startsWith('"') || !trimmed.endsWith('"')) return trimmed
    return trimmed.substring(1, trimmed.length - 1)
        .replace("\\\"", "\"")
        .replace("\\\\", "\\")
        .replace("\\t", "\t")
        .replace("\\n", "\n")
}

private val HUNK_HEADER = Regex("""^@@ -(\d+)(?:,\d+)? \+(\d+)(?:,\d+)? @@.*$""")
