package com.codex.remote

private val containsChinese = Regex("[\\u4e00-\\u9fff]")
private val threadLockWordPattern = Regex("""\block(ed|s|ing)?\b""")

internal fun isThreadLockConflictMessage(raw: String): Boolean {
    val lower = raw.lowercase()
    if (lower.isBlank()) return false
    if (lower.contains("thread-writer-lock") ||
        lower.contains("thread writer lock") ||
        lower.contains("writer lock")
    ) {
        return true
    }
    val mentionsThread = lower.contains("thread") ||
        lower.contains("session") ||
        lower.contains("会话")
    return mentionsThread && (
        threadLockWordPattern.containsMatchIn(lower) ||
            listOf("already open", "already active", "in use", "被占用", "已在其他", "另一个客户端")
                .any(lower::contains)
        )
}

internal fun localizedErrorMessage(raw: String?): String {
    val message = raw?.trim().orEmpty()
    if (message.isEmpty()) return "操作失败，请稍后重试。"
    if (containsChinese.containsMatchIn(message)) return message

    val lower = message.lowercase()
    return when {
        listOf("not logged in", "openai authentication", "login required", "unauthorized", "401")
            .any(lower::contains) ->
            "远端 Codex 尚未登录，请先登录后重试。"
        listOf("host key verification failed", "host key changed", "host key mismatch", "host key")
            .any(lower::contains) ->
            "SSH 主机密钥校验失败，请确认主机指纹是否发生变化。"
        listOf("unknownhost", "unable to resolve host", "name or service not known")
            .any(lower::contains) ->
            "找不到远端主机，请检查地址和网络。"
        listOf("permission denied (publickey", "no more authentication methods available")
            .any(lower::contains) ->
            "SSH 认证失败，请检查用户名、密码或私钥。"
        listOf("auth fail", "authentication failed", "unable to authenticate", "auth cancel")
            .any(lower::contains) ->
            "SSH 认证失败，请检查用户名和凭据。"
        listOf("permission denied", "access denied", "forbidden", "403").any(lower::contains) ->
            "没有权限执行此操作，请检查账号或文件权限。"
        lower.contains("codex") && listOf("not found", "not recognized", "command not found").any(lower::contains) ->
            "未找到可用的 Codex 命令，请先安装并在登录 shell 中验证。"
        listOf("command not found", "not recognized", "no such file or directory", "no such file")
            .any(lower::contains) ->
            "缺少所需命令或文件，请检查 Codex 安装和项目路径。"
        listOf("rate limit", "too many requests", "quota", "429").any(lower::contains) ->
            "请求过于频繁或额度不足，请稍后重试。"
        isThreadLockConflictMessage(message) ->
            "该会话正被另一个客户端占用，请关闭另一端的会话后再试。"
        listOf("unsupported method", "method not found", "unknown method", "not implemented")
            .any(lower::contains) ->
            "当前 Codex 版本不支持该操作，请先更新。"
        listOf("timed out", "timeout").any(lower::contains) ->
            "操作超时，请检查网络和 Codex 状态后重试。"
        listOf("connection reset", "connection abort", "broken pipe", "connection closed", "connection lost", "stream closed", "eof")
            .any(lower::contains) ->
            "连接已中断，请重新连接后再试。"
        listOf("connection refused", "failed to connect", "connect failed", "no route to host", "network is unreachable")
            .any(lower::contains) ->
            "无法连接主机，请检查地址、端口和网络。"
        listOf("approval denied", "approval rejected", "request rejected", "permission rejected")
            .any(lower::contains) ->
            "操作未获批准。"
        listOf("internal error", "server error", "http 500", "http 502", "http 503", " 500", " 502", " 503")
            .any(lower::contains) ->
            "Codex 发生内部错误，请稍后重试。"
        lower.contains("cancelled") || lower.contains("canceled") || lower.contains("aborted") ->
            "操作已取消。"
        lower.contains("invalid") ->
            "请求参数无效，或返回了无法识别的数据。"
        else -> "操作失败，请检查网络和 Codex 后重试。"
    }
}
