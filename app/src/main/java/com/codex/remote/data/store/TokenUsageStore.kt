package com.codex.remote.data.store

import android.content.Context
import com.codex.remote.domain.DailyTokenUsage
import com.codex.remote.domain.DailyTokenUsageTracker
import com.codex.remote.domain.RemoteThreadTokenUsage
import com.codex.remote.domain.TokenUsageLedger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.time.ZoneId

class TokenUsageStore(context: Context) {
    private val target = File(context.filesDir, "daily-token-usage.json")
    private val mutex = Mutex()
    private var ledger: TokenUsageLedger? = null
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun today(
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): DailyTokenUsage = withContext(Dispatchers.IO) {
        mutex.withLock {
            DailyTokenUsageTracker.today(loadLocked(), nowMs, zoneId)
        }
    }

    suspend fun record(
        connectionId: String,
        threadId: String,
        usage: RemoteThreadTokenUsage,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): DailyTokenUsage = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = loadLocked()
            val next = DailyTokenUsageTracker.record(
                ledger = current,
                connectionId = connectionId,
                threadId = threadId,
                usage = usage,
                nowMs = nowMs,
                zoneId = zoneId,
            )
            if (next != current) {
                writeLocked(next)
                ledger = next
            }
            DailyTokenUsageTracker.today(next, nowMs, zoneId)
        }
    }

    suspend fun registerThread(
        connectionId: String,
        threadId: String,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = loadLocked()
            val next = DailyTokenUsageTracker.ensureThreadBaseline(
                ledger = current,
                connectionId = connectionId,
                threadId = threadId,
                nowMs = nowMs,
                zoneId = zoneId,
            )
            if (next != current) {
                writeLocked(next)
                ledger = next
            }
        }
    }

    private fun loadLocked(): TokenUsageLedger {
        ledger?.let { return it }
        val loaded = if (target.isFile) {
            runCatching {
                json.decodeFromString(TokenUsageLedger.serializer(), target.readText())
            }.getOrNull()
        } else {
            null
        } ?: TokenUsageLedger()
        ledger = loaded
        return loaded
    }

    private fun writeLocked(value: TokenUsageLedger) {
        target.parentFile?.mkdirs()
        val temporary = File(target.parentFile, "${target.name}.tmp")
        temporary.writeText(json.encodeToString(TokenUsageLedger.serializer(), value))
        if (!temporary.renameTo(target)) {
            temporary.copyTo(target, overwrite = true)
            temporary.delete()
        }
    }
}
