package com.codex.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ErrorMessagesTest {
    @Test
    fun translatesCommonErrors() {
        assertEquals("远端 Codex 尚未登录，请先登录后重试。", localizedErrorMessage("not logged in"))
        assertEquals(
            "未找到可用的 Codex 命令，请先安装并在登录 shell 中验证。",
            localizedErrorMessage("command not found: codex"),
        )
        assertEquals(
            "连接已中断，请重新连接后再试。",
            localizedErrorMessage("java.io.IOException: broken pipe"),
        )
        assertEquals(
            "该会话正被另一个客户端占用，请关闭另一端的会话后再试。",
            localizedErrorMessage("thread is already open by another client"),
        )
    }

    @Test
    fun hidesUnknownEnglishDetails() {
        assertEquals("中文错误", localizedErrorMessage("中文错误"))
        val message = localizedErrorMessage("unexpected English failure")
        assertFalse(message.contains("English"))
    }
}
