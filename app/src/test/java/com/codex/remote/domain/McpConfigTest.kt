package com.codex.remote.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class McpConfigTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesStdioConfigAndPreservesAdvancedFields() {
        val raw = json.parseToJsonElement(
            """
                {
                  "command": "node",
                  "args": ["server.js"],
                  "env": {"TOKEN": "secret"},
                  "cwd": "/tmp",
                  "enabled": false,
                  "auth": "oauth",
                  "oauth": {"callback_port": 43123},
                  "startup_timeout_sec": 12
                }
            """.trimIndent(),
        ).jsonObject
        val config = RemoteMcpServerConfig.fromJson("demo", raw)

        assertEquals(RemoteMcpTransport.STDIO, config.transport)
        assertEquals("node", config.command)
        assertEquals(listOf("server.js"), config.args)
        assertEquals("secret", config.env["TOKEN"])
        assertEquals("/tmp", config.cwd)
        assertEquals(false, config.enabled)

        val written = config.toJson()
        assertEquals("oauth", written["auth"]?.jsonPrimitive?.content)
        assertEquals("12", written["startup_timeout_sec"]?.jsonPrimitive?.content)
    }

    @Test
    fun switchingToHttpRemovesStdioFields() {
        val raw = json.parseToJsonElement(
            """{"command":"node","args":["server.js"],"env":{"A":"B"},"enabled":true}""",
        ).jsonObject
        val config = RemoteMcpServerConfig.fromJson("demo", raw).copy(
            transport = RemoteMcpTransport.HTTP,
            url = "https://example.com/mcp",
            bearerTokenEnvVar = "MCP_TOKEN",
        )

        val written = config.toJson()
        assertTrue("command" !in written)
        assertTrue("args" !in written)
        assertTrue("env" !in written)
        assertEquals("https://example.com/mcp", written["url"]?.jsonPrimitive?.content)
        assertEquals("MCP_TOKEN", written["bearer_token_env_var"]?.jsonPrimitive?.content)
    }
}
