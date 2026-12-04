package com.codex.remote.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

internal data class PrivateKeyFileContent(
    val displayName: String,
    val text: String,
)

internal suspend fun readPrivateKeyFile(
    context: Context,
    uri: Uri,
): PrivateKeyFileContent = withContext(Dispatchers.IO) {
    val displayName = context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null,
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
        } else {
            null
        }
    } ?: uri.lastPathSegment ?: "私钥文件"

    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_PRIVATE_KEY_BYTES) {
                throw IllegalArgumentException("私钥文件超过 2 MB 上限")
            }
            output.write(buffer, 0, read)
        }
        output.toByteArray()
    } ?: throw IllegalArgumentException("无法打开所选私钥文件")

    val text = bytes.toString(Charsets.UTF_8).trim()
    if (text.isBlank()) throw IllegalArgumentException("所选私钥文件为空")
    if (!looksLikePrivateKey(text)) {
        throw IllegalArgumentException("所选文件不像 OpenSSH 或 PEM 私钥")
    }
    PrivateKeyFileContent(displayName = displayName, text = text)
}

internal fun looksLikePrivateKey(text: String): Boolean {
    val normalized = text.trim()
    return normalized.startsWith("-----BEGIN ") &&
        normalized.contains("PRIVATE KEY-----") &&
        normalized.endsWith("PRIVATE KEY-----")
}

private const val MAX_PRIVATE_KEY_BYTES = 2 * 1024 * 1024
