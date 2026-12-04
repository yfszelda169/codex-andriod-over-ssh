package com.codex.remote.ui.screens

import org.junit.Assert.assertTrue
import org.junit.Test

class ChangesReviewTest {
    @Test
    fun reviewPromptIncludesFileAndLineContext() {
        val prompt = buildReviewCommentsPrompt(
            listOf(
                ReviewLineComment(
                    path = "server/src/main.rs",
                    lineLabel = "新第 42 行",
                    comment = "这里需要处理空值。",
                ),
            ),
        )

        assertTrue(prompt.contains("server/src/main.rs"))
        assertTrue(prompt.contains("新第 42 行"))
        assertTrue(prompt.contains("这里需要处理空值。"))
    }
}
