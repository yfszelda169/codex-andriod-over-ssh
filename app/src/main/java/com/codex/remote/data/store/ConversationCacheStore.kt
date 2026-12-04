package com.codex.remote.data.store

import android.content.Context
import com.codex.remote.domain.RemoteThread
import com.codex.remote.domain.TimelineItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest

@Serializable
data class CachedConversation(
    val connectionId: String,
    val threadId: String,
    val thread: RemoteThread,
    val projectPath: String? = null,
    val timeline: List<TimelineItem> = emptyList(),
    val olderHistoryCursor: String? = null,
    val hasOlderHistory: Boolean = false,
    val savedAtMs: Long = 0L,
)

@Serializable
data class ConversationSelection(
    val connectionId: String,
    val threadId: String? = null,
    val projectPath: String? = null,
    val updatedAtMs: Long = 0L,
)

class ConversationCacheStore(context: Context) {
    private val root = File(context.filesDir, "conversation-cache")
    private val writeMutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun save(snapshot: CachedConversation) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            val normalized = normalizeSize(snapshot)
            writeAtomically(
                target = conversationFile(snapshot.connectionId, snapshot.threadId),
                content = json.encodeToString(CachedConversation.serializer(), normalized),
            )
        }
    }

    suspend fun load(connectionId: String, threadId: String): CachedConversation? =
        withContext(Dispatchers.IO) {
            val file = conversationFile(connectionId, threadId)
            if (!file.isFile) return@withContext null
            runCatching {
                json.decodeFromString(CachedConversation.serializer(), file.readText())
            }.getOrNull()?.takeIf {
                it.connectionId == connectionId && it.threadId == threadId
            }
        }

    suspend fun saveSelection(
        connectionId: String,
        threadId: String?,
        projectPath: String?,
    ) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            val selection = ConversationSelection(
                connectionId = connectionId,
                threadId = threadId,
                projectPath = projectPath,
                updatedAtMs = System.currentTimeMillis(),
            )
            writeAtomically(
                target = File(root, SELECTION_FILE),
                content = json.encodeToString(ConversationSelection.serializer(), selection),
            )
        }
    }

    suspend fun loadSelection(): ConversationSelection? = withContext(Dispatchers.IO) {
        val file = File(root, SELECTION_FILE)
        if (!file.isFile) return@withContext null
        runCatching {
            json.decodeFromString(ConversationSelection.serializer(), file.readText())
        }.getOrNull()
    }

    suspend fun delete(connectionId: String, threadId: String) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            runCatching { conversationFile(connectionId, threadId).delete() }
        }
    }

    suspend fun prune() = withContext(Dispatchers.IO) {
        val files = root.listFiles { file -> file.isFile && file.extension == "json" }
            ?.filterNot { it.name == SELECTION_FILE }
            .orEmpty()
            .sortedByDescending(File::lastModified)
        val cutoff = System.currentTimeMillis() - CACHE_RETENTION_DAYS * DAY_MILLIS
        files.forEachIndexed { index, file ->
            if (index >= MAX_CACHED_CONVERSATIONS || file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }
    }

    private fun normalizeSize(snapshot: CachedConversation): CachedConversation {
        if (json.encodeToString(CachedConversation.serializer(), snapshot).length <= MAX_JSON_CHARS) {
            return snapshot
        }
        val shortened = snapshot.copy(timeline = snapshot.timeline.takeLast(400))
        if (json.encodeToString(CachedConversation.serializer(), shortened).length <= MAX_JSON_CHARS) {
            return shortened
        }
        return shortened.copy(timeline = shortened.timeline.takeLast(100))
    }

    private fun conversationFile(connectionId: String, threadId: String): File =
        File(root, "${sha256("$connectionId\u0000$threadId")}.json")

    private fun writeAtomically(target: File, content: String) {
        root.mkdirs()
        val temporary = File(target.parentFile, "${target.name}.tmp")
        temporary.writeText(content)
        if (!temporary.renameTo(target)) {
            temporary.copyTo(target, overwrite = true)
            temporary.delete()
        }
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte) }

    private companion object {
        const val SELECTION_FILE = "selection.json"
        const val MAX_CACHED_CONVERSATIONS = 40
        const val CACHE_RETENTION_DAYS = 14L
        const val DAY_MILLIS = 24L * 60L * 60L * 1000L
        const val MAX_JSON_CHARS = 4 * 1024 * 1024
    }
}
