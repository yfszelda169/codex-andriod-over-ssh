package com.codex.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CodexVersionTest {
    @Test
    fun parsesCommonVersionFormats() {
        assertEquals("0.55.0", parseCodexVersion("codex-cli 0.55.0"))
        assertEquals("0.60.0", parseCodexVersion("\u001B[31mOpenAI Codex v0.60.0\u001B[0m"))
        assertEquals("1.2.3-beta.1", parseCodexVersion("codex_cli_rs/1.2.3-beta.1"))
        assertEquals("0.55.0", parseCodexVersion("0.55.0\n"))
        assertEquals("0.56.0", parseCodexVersion("codex version 0.56.0"))
    }

    @Test
    fun ignoresOutputWithoutVersion() {
        assertNull(parseCodexVersion("codex: command not found"))
    }
}
