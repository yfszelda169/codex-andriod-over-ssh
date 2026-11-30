package com.codex.remote

private val ansiEscape = Regex("\\u001B\\[[0-9;?]*[ -/]*[@-~]")
private val versionPattern = Regex(
    """(?i)\b(?:codex(?:-cli)?|openai\s+codex|codex_cli_rs)(?:\s+version)?[\s/]+v?(\d+\.\d+\.\d+(?:[-+][0-9A-Za-z.-]+)?)""",
)
private val bareVersionPattern = Regex(
    """(?m)^\s*v?(\d+\.\d+\.\d+(?:[-+][0-9A-Za-z.-]+)?)\s*$""",
)

internal fun parseCodexVersion(text: String): String? {
    val clean = text.replace(ansiEscape, "")
    return versionPattern.find(clean)?.groupValues?.get(1)
        ?: bareVersionPattern.find(clean)?.groupValues?.get(1)
}
