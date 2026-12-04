package com.codex.remote.domain

import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class RemoteAsset(
    val remotePath: String,
    val localPath: String,
    val displayName: String,
    val mimeType: String,
)

data class RemoteAssetState(
    val asset: RemoteAsset? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

data class RemoteFileMetadata(
    val size: Long,
    val modifiedAtMs: Long,
    val isFile: Boolean = true,
)

data class RemoteFileReference(
    val remotePath: String,
    val label: String,
)

data class RemoteImageReference(
    val remotePath: String,
    val label: String,
)

private val markdownImagePattern = Regex(
    """!\[([^\]\n]*)]\(\s*(<[^>\n]+>|[^)\s]+)(?:\s+(?:"[^"\n]*"|'[^'\n]*'|\([^)\n]*\)))?\s*\)""",
)
private val markdownLinkPattern = Regex(
    """(?<!!)\[([^\]\n]*)]\(\s*(<[^>\n]+>|[^)\s]+)(?:\s+(?:"[^"\n]*"|'[^'\n]*'|\([^)\n]*\)))?\s*\)""",
)
private val schemePattern = Regex("""^[A-Za-z][A-Za-z0-9+.-]*:""")
private val windowsAbsolutePattern = Regex("""^[A-Za-z]:[\\/].*""")

internal fun resolveRemoteFilePath(
    destination: String,
    basePath: String,
    homePath: String?,
    platform: RemotePlatform,
): String? {
    var path = destination.trim()
    if (path.length >= 2 && path.startsWith('<') && path.endsWith('>')) {
        path = path.substring(1, path.length - 1).trim()
    }
    if (path.isBlank() || path.startsWith('#') || path.startsWith('?')) return null

    path = decodeMarkdownPath(path)
    val lower = path.lowercase()
    if (lower.startsWith("sandbox:")) {
        path = path.substringAfter(':').trim()
        if (path.isNotBlank() && !path.startsWith('/') && !windowsAbsolutePattern.matches(path)) {
            path = "/$path"
        }
    } else if (lower.startsWith("file:")) {
        path = runCatching {
            java.net.URI(path).path
        }.getOrNull()?.takeIf(String::isNotBlank) ?: path.substringAfter("file://", path.substringAfter("file:"))
    } else if (schemePattern.containsMatchIn(path) && !windowsAbsolutePattern.matches(path)) {
        return null
    }

    path = path.trim()
    if (path.isBlank() || path.startsWith('#') || path.startsWith('?')) return null
    if (path.startsWith("~/") || path == "~") {
        val home = homePath?.trimEnd('/', '\\').orEmpty()
        if (home.isBlank()) return null
        return if (path == "~") home else normalizeRemotePath("$home/${path.drop(2)}")
    }
    if (path.startsWith("\\\\") || windowsAbsolutePattern.matches(path)) {
        return normalizeRemotePath(path)
    }
    if (path.startsWith('/') || path.startsWith("//")) {
        return normalizeRemotePath(path)
    }

    val base = basePath.trim()
    if (base.isBlank()) return null
    val separator = when {
        platform == RemotePlatform.WINDOWS -> "/"
        base.contains('\\') && !base.contains('/') -> "\\"
        else -> "/"
    }
    return normalizeRemotePath("${base.trimEnd('/', '\\')}$separator$path")
}

internal fun remoteImageReferences(
    markdown: String,
    basePath: String,
    homePath: String?,
    platform: RemotePlatform,
): List<RemoteImageReference> {
    val codeRanges = markdownCodeRanges(markdown)
    return markdownImagePattern.findAll(markdown)
        .filterNot { match -> codeRanges.any { match.range.first in it } }
        .mapNotNull { match ->
            val path = resolveRemoteFilePath(match.groupValues[2], basePath, homePath, platform)
                ?: return@mapNotNull null
            RemoteImageReference(
                remotePath = path,
                label = match.groupValues[1].trim().ifBlank { remoteFileDisplayName(path) },
            )
        }
        .distinctBy(RemoteImageReference::remotePath)
        .toList()
}

internal fun remoteFileReferences(
    markdown: String,
    basePath: String,
    homePath: String?,
    platform: RemotePlatform,
): List<RemoteFileReference> {
    val codeRanges = markdownCodeRanges(markdown)
    val images = markdownImagePattern.findAll(markdown)
        .filterNot { match -> codeRanges.any { match.range.first in it } }
        .map { it.range.first }
        .toSet()
    return buildList {
        val seen = mutableSetOf<String>()
        markdownLinkPattern.findAll(markdown).forEach { match ->
            if (match.range.first in images || codeRanges.any { match.range.first in it }) return@forEach
            val path = resolveRemoteFilePath(match.groupValues[2], basePath, homePath, platform) ?: return@forEach
            if (!seen.add(path)) return@forEach
            val label = match.groupValues[1].trim().ifBlank { remoteFileDisplayName(path) }
            add(RemoteFileReference(path, label))
        }
    }
}

internal fun rewriteRemoteImageSources(
    markdown: String,
    basePath: String,
    homePath: String?,
    platform: RemotePlatform,
): String {
    val codeRanges = markdownCodeRanges(markdown)
    return markdownImagePattern.replace(markdown) { match ->
        if (codeRanges.any { match.range.first in it }) {
            return@replace match.value
        }
        val path = resolveRemoteFilePath(match.groupValues[2], basePath, homePath, platform)
            ?: return@replace match.value
        // Remote images are rendered as native attachments below the Markdown body.
        ""
    }
}

internal fun remoteFileDisplayName(path: String): String {
    val name = path.trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\')
    return name.ifBlank { "远端文件" }
}

internal fun remoteAssetMimeType(path: String): String {
    val extension = path.substringAfterLast('.', "").lowercase()
    return mimeTypesByExtension[extension] ?: when (extension) {
        "heic", "heif", "avif" -> "image/$extension"
        else -> "application/octet-stream"
    }
}

internal fun remoteHomePath(codexHome: String?): String? {
    val home = codexHome?.trim()?.takeIf(String::isNotBlank) ?: return null
    val normalized = home.replace('\\', '/').trimEnd('/')
    if (normalized.endsWith("/.codex")) {
        return normalized.dropLast("/.codex".length).ifBlank { "/" }
    }
    return null
}

private fun decodeMarkdownPath(path: String): String = runCatching {
    URLDecoder.decode(path.replace("+", "%2B"), StandardCharsets.UTF_8.name())
}.getOrDefault(path)

private fun normalizeRemotePath(path: String): String {
    val source = path.replace('\\', '/')
    val prefix = when {
        source.length >= 2 && source[1] == ':' -> source.take(2)
        source.startsWith("//") -> "//"
        source.startsWith('/') -> "/"
        else -> ""
    }
    val relative = when (prefix) {
        "/" -> source.drop(1)
        "//" -> source.drop(2)
        else -> source.drop(prefix.length)
    }
    val segments = ArrayDeque<String>()
    relative.split('/').forEach { segment ->
        when (segment) {
            "", "." -> Unit
            ".." -> if (segments.isNotEmpty()) segments.removeLast()
            else -> segments.addLast(segment)
        }
    }
    val joined = segments.joinToString("/")
    val normalized = when (prefix) {
        "/" -> "/$joined"
        "//" -> "//$joined"
        else -> if (joined.isBlank()) prefix else "$prefix/$joined"
    }
    return normalized
}

private fun markdownCodeRanges(markdown: String): List<IntRange> {
    val ranges = mutableListOf<IntRange>()
    var index = 0
    var fenceCharacter: Char? = null
    var fenceStart = -1
    var fenceLength = 0
    while (index < markdown.length) {
        val character = markdown[index]
        if (character == '`' || character == '~') {
            var end = index + 1
            while (end < markdown.length && markdown[end] == character) end++
            val runLength = end - index
            if (fenceCharacter != null) {
                if (character == fenceCharacter && runLength >= fenceLength) {
                    ranges += fenceStart..<end
                    fenceCharacter = null
                    fenceStart = -1
                    fenceLength = 0
                }
            } else if (runLength >= 3) {
                fenceCharacter = character
                fenceStart = index
                fenceLength = runLength
            } else if (character == '`') {
                val close = findInlineCodeClose(markdown, end, runLength)
                if (close >= 0) {
                    val closeEnd = close + runLength
                    ranges += index..<closeEnd
                    index = closeEnd
                    continue
                }
            }
            index = end
            continue
        }
        index++
    }
    if (fenceCharacter != null && fenceStart >= 0) ranges += fenceStart..<markdown.length
    return ranges
}

private fun findInlineCodeClose(markdown: String, start: Int, tickCount: Int): Int {
    var index = start
    while (index < markdown.length) {
        if (markdown[index] == '\n') return -1
        if (markdown[index] != '`') {
            index++
            continue
        }
        var end = index + 1
        while (end < markdown.length && markdown[end] == '`') end++
        if (end - index == tickCount) return index
        index = end
    }
    return -1
}

private val mimeTypesByExtension = mapOf(
    "png" to "image/png",
    "jpg" to "image/jpeg",
    "jpeg" to "image/jpeg",
    "gif" to "image/gif",
    "webp" to "image/webp",
    "bmp" to "image/bmp",
    "svg" to "image/svg+xml",
    "pdf" to "application/pdf",
    "txt" to "text/plain",
    "md" to "text/markdown",
    "json" to "application/json",
    "csv" to "text/csv",
    "html" to "text/html",
    "xml" to "application/xml",
    "zip" to "application/zip",
    "gz" to "application/gzip",
    "tar" to "application/x-tar",
    "doc" to "application/msword",
    "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "xls" to "application/vnd.ms-excel",
    "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "ppt" to "application/vnd.ms-powerpoint",
    "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "mp3" to "audio/mpeg",
    "aac" to "audio/aac",
    "aif" to "audio/aiff",
    "aiff" to "audio/aiff",
    "flac" to "audio/flac",
    "m4a" to "audio/mp4",
    "ogg" to "audio/ogg",
    "opus" to "audio/opus",
    "wav" to "audio/wav",
    "3gp" to "video/3gpp",
    "avi" to "video/x-msvideo",
    "mkv" to "video/x-matroska",
    "mp4" to "video/mp4",
    "m4v" to "video/x-m4v",
    "mov" to "video/quicktime",
    "webm" to "video/webm",
)
