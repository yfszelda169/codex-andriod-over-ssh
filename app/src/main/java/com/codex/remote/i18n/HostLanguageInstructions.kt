package com.codex.remote.i18n

private const val HOST_LANGUAGE_START = "<!-- codex-mobile:language:start -->"
private const val HOST_LANGUAGE_END = "<!-- codex-mobile:language:end -->"
private const val HOST_LANGUAGE_PREFIX = "language="

private val managedHostLanguageBlock = Regex(
    """\n?${Regex.escape(HOST_LANGUAGE_START)}.*?${Regex.escape(HOST_LANGUAGE_END)}\n?""",
    setOf(RegexOption.DOT_MATCHES_ALL),
)

internal fun hostLanguageInstruction(language: AppLanguage): String? {
    val languageName = when (language) {
        AppLanguage.SYSTEM -> return null
        AppLanguage.ZH_HANS -> "Simplified Chinese (简体中文)"
        AppLanguage.ZH_HANT -> "Traditional Chinese (繁體中文)"
        AppLanguage.ENGLISH -> "English"
        AppLanguage.FRENCH -> "French (Français)"
        AppLanguage.RUSSIAN -> "Russian (Русский)"
        AppLanguage.GERMAN -> "German (Deutsch)"
        AppLanguage.SPANISH -> "Spanish (Español)"
        AppLanguage.JAPANESE -> "Japanese (日本語)"
    }
    return """
        Always answer the user in $languageName, even when the user writes in another language.
        Keep code, commands, paths, logs, tool output, and technical identifiers unchanged.
    """.trimIndent()
}

internal fun mergeHostLanguageInstructions(
    current: String?,
    language: AppLanguage,
): String? {
    val withoutManagedBlock = current.orEmpty()
        .replace(managedHostLanguageBlock, "")
        .trim()
    if (language == AppLanguage.SYSTEM) {
        return withoutManagedBlock.takeIf(String::isNotBlank)
    }
    val instruction = hostLanguageInstruction(language) ?: return withoutManagedBlock.takeIf(String::isNotBlank)
    val block = buildString {
        append(HOST_LANGUAGE_START)
        append('\n')
        append(HOST_LANGUAGE_PREFIX)
        append(language.wireValue)
        append('\n')
        append(instruction)
        append('\n')
        append(HOST_LANGUAGE_END)
    }
    return listOf(withoutManagedBlock, block)
        .filter(String::isNotBlank)
        .joinToString("\n\n")
}

internal fun extractHostLanguage(instructions: String?): AppLanguage {
    val block = managedHostLanguageBlock.find(instructions.orEmpty())?.value ?: return AppLanguage.SYSTEM
    val wire = block.lineSequence()
        .map(String::trim)
        .firstOrNull { it.startsWith(HOST_LANGUAGE_PREFIX) }
        ?.removePrefix(HOST_LANGUAGE_PREFIX)
    return AppLanguage.fromWire(wire)
}
