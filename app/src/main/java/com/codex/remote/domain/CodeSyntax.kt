package com.codex.remote.domain

enum class CodeTokenKind {
    KEYWORD,
    STRING,
    NUMBER,
    COMMENT,
}

data class CodeToken(
    val start: Int,
    val end: Int,
    val kind: CodeTokenKind,
)

internal fun tokenizeCodeLine(path: String, line: String): List<CodeToken> {
    if (line.isBlank()) return emptyList()
    val commentMarker = commentMarkerFor(path)
    val tokens = mutableListOf<CodeToken>()
    var index = 0
    while (index < line.length) {
        if (commentMarker != null && line.startsWith(commentMarker, index)) {
            tokens += CodeToken(index, line.length, CodeTokenKind.COMMENT)
            break
        }
        val character = line[index]
        when {
            character == '"' || character == '\'' || character == '`' -> {
                val end = stringEnd(line, index, character)
                tokens += CodeToken(index, end, CodeTokenKind.STRING)
                index = end
            }

            character.isDigit() -> {
                var end = index + 1
                while (end < line.length && (line[end].isLetterOrDigit() || line[end] in "._")) {
                    end++
                }
                tokens += CodeToken(index, end, CodeTokenKind.NUMBER)
                index = end
            }

            character.isLetter() || character == '_' -> {
                var end = index + 1
                while (end < line.length && (line[end].isLetterOrDigit() || line[end] == '_')) {
                    end++
                }
                if (line.substring(index, end) in KEYWORDS) {
                    tokens += CodeToken(index, end, CodeTokenKind.KEYWORD)
                }
                index = end
            }

            else -> index++
        }
    }
    return tokens
}

private fun stringEnd(line: String, start: Int, quote: Char): Int {
    var index = start + 1
    while (index < line.length) {
        if (line[index] == '\\') {
            index = (index + 2).coerceAtMost(line.length)
            continue
        }
        if (line[index] == quote) return index + 1
        index++
    }
    return line.length
}

private fun commentMarkerFor(path: String): String? {
    val extension = path.substringAfterLast('.', "").lowercase()
    val name = path.substringAfterLast('/').substringAfterLast('\\').lowercase()
    return when (extension) {
        "py", "sh", "bash", "zsh", "yaml", "yml", "toml", "rb", "pl", "r", "ps1" -> "#"
        "sql", "lua" -> "--"
        "html", "htm", "xml", "svg" -> "<!--"
        "kt", "kts", "java", "js", "jsx", "ts", "tsx", "c", "h", "cc", "cpp", "hpp",
        "cs", "go", "rs", "swift", "scala", "dart" -> "//"
        else -> if (name == "makefile" || name == "dockerfile") "#" else null
    }
}

private val KEYWORDS = setOf(
    "abstract", "as", "async", "await", "break", "case", "catch", "class", "companion",
    "const", "continue", "data", "default", "do", "else", "enum", "export", "extends",
    "false", "final", "finally", "for", "fun", "if", "implements", "import", "in",
    "interface", "internal", "is", "let", "match", "new", "null", "object", "override",
    "package", "private", "protected", "public", "return", "sealed", "static", "struct",
    "super", "switch", "this", "throw", "true", "try", "typealias", "val", "var", "void",
    "when", "where", "while", "with", "yield",
)
