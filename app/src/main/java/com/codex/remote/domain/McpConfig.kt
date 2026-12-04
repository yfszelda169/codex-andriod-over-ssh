package com.codex.remote.domain

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

enum class RemoteMcpTransport {
    STDIO,
    HTTP,
}

data class RemoteMcpServerConfig(
    val name: String = "",
    val enabled: Boolean = true,
    val transport: RemoteMcpTransport = RemoteMcpTransport.STDIO,
    val command: String = "",
    val args: List<String> = emptyList(),
    val env: Map<String, String> = emptyMap(),
    val cwd: String? = null,
    val url: String = "",
    val bearerTokenEnvVar: String? = null,
    val httpHeaders: Map<String, String> = emptyMap(),
    val envHttpHeaders: Map<String, String> = emptyMap(),
    val raw: JsonObject = JsonObject(emptyMap()),
) {
    fun toJson(): JsonObject {
        val values = raw.toMutableMap()
        values["enabled"] = JsonPrimitive(enabled)
        when (transport) {
            RemoteMcpTransport.STDIO -> {
                values["command"] = JsonPrimitive(command.trim())
                values.remove("args")
                if (args.isNotEmpty()) {
                    values["args"] = JsonArray(args.map(::JsonPrimitive))
                }
                values.remove("env")
                if (env.isNotEmpty()) {
                    values["env"] = JsonObject(env.mapValues { JsonPrimitive(it.value) })
                }
                cwd?.trim()?.takeIf(String::isNotBlank)?.let {
                    values["cwd"] = JsonPrimitive(it)
                } ?: values.remove("cwd")
                values.remove("url")
                values.remove("bearer_token_env_var")
                values.remove("http_headers")
                values.remove("env_http_headers")
                values.remove("http_headers_helper")
            }

            RemoteMcpTransport.HTTP -> {
                values["url"] = JsonPrimitive(url.trim())
                bearerTokenEnvVar?.trim()?.takeIf(String::isNotBlank)?.let {
                    values["bearer_token_env_var"] = JsonPrimitive(it)
                } ?: values.remove("bearer_token_env_var")
                values.remove("http_headers")
                if (httpHeaders.isNotEmpty()) {
                    values["http_headers"] = JsonObject(httpHeaders.mapValues { JsonPrimitive(it.value) })
                }
                values.remove("env_http_headers")
                if (envHttpHeaders.isNotEmpty()) {
                    values["env_http_headers"] = JsonObject(envHttpHeaders.mapValues { JsonPrimitive(it.value) })
                }
                values.remove("command")
                values.remove("args")
                values.remove("env")
                values.remove("env_vars")
                values.remove("cwd")
            }
        }
        return JsonObject(values)
    }

    companion object {
        fun fromJson(name: String, value: JsonObject): RemoteMcpServerConfig {
            val url = value.string("url").orEmpty()
            val command = value.string("command").orEmpty()
            val transport = if (url.isNotBlank()) RemoteMcpTransport.HTTP else RemoteMcpTransport.STDIO
            return RemoteMcpServerConfig(
                name = name,
                enabled = value.boolean("enabled", default = true),
                transport = transport,
                command = command,
                args = value.stringList("args"),
                env = value.stringMap("env"),
                cwd = value.string("cwd"),
                url = url,
                bearerTokenEnvVar = value.string("bearer_token_env_var"),
                httpHeaders = value.stringMap("http_headers"),
                envHttpHeaders = value.stringMap("env_http_headers"),
                raw = value,
            )
        }
    }
}

private fun JsonObject.string(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull

private fun JsonObject.boolean(key: String, default: Boolean): Boolean =
    (this[key] as? JsonPrimitive)?.contentOrNull?.toBooleanStrictOrNull() ?: default

private fun JsonObject.stringList(key: String): List<String> =
    (this[key] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()

private fun JsonObject.stringMap(key: String): Map<String, String> =
    (this[key] as? JsonObject)?.mapNotNull { (name, item) ->
        (item as? JsonPrimitive)?.contentOrNull?.let { name to it }
    }?.toMap().orEmpty()
