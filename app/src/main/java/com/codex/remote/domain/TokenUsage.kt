package com.codex.remote.domain

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Serializable
data class DailyTokenUsage(
    val date: String = "",
    val inputTokens: Long = 0,
    val outputTokens: Long = 0,
    val totalTokens: Long = 0,
)

@Serializable
data class ThreadTokenUsageBaseline(
    val inputTokens: Long,
    val outputTokens: Long,
    val totalTokens: Long,
    val observedAtMs: Long,
)

@Serializable
data class TokenUsageLedger(
    val days: Map<String, DailyTokenUsage> = emptyMap(),
    val threads: Map<String, ThreadTokenUsageBaseline> = emptyMap(),
)

object DailyTokenUsageTracker {
    fun today(
        ledger: TokenUsageLedger,
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): DailyTokenUsage {
        val date = localDate(nowMs, zoneId)
        return ledger.days[date] ?: DailyTokenUsage(date = date)
    }

    fun record(
        ledger: TokenUsageLedger,
        connectionId: String,
        threadId: String,
        usage: RemoteThreadTokenUsage,
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): TokenUsageLedger {
        val date = localDate(nowMs, zoneId)
        val baselineKey = threadKey(connectionId, threadId)
        val current = usage.normalized()
        val previous = ledger.threads[baselineKey]
        val currentDay = ledger.days[date] ?: DailyTokenUsage(date = date)
        val continued = previous != null &&
            current.inputTokens >= previous.inputTokens &&
            current.outputTokens >= previous.outputTokens &&
            current.totalTokens >= previous.totalTokens
        val inputDelta = if (continued) current.inputTokens - previous.inputTokens else 0L
        val outputDelta = if (continued) current.outputTokens - previous.outputTokens else 0L
        val totalDelta = if (continued) current.totalTokens - previous.totalTokens else 0L
        val countedTotal = maxOf(totalDelta, inputDelta + outputDelta)
        val nextDay = if (inputDelta > 0 || outputDelta > 0 || countedTotal > 0) {
            currentDay.copy(
                inputTokens = currentDay.inputTokens + inputDelta,
                outputTokens = currentDay.outputTokens + outputDelta,
                totalTokens = currentDay.totalTokens + countedTotal,
            )
        } else {
            currentDay
        }
        val nextLedger = ledger.copy(
            days = ledger.days + (date to nextDay),
            threads = ledger.threads + (
                baselineKey to ThreadTokenUsageBaseline(
                    inputTokens = current.inputTokens,
                    outputTokens = current.outputTokens,
                    totalTokens = current.totalTokens,
                    observedAtMs = nowMs,
                )
                ),
        )
        return prune(nextLedger, nowMs, zoneId)
    }

    fun ensureThreadBaseline(
        ledger: TokenUsageLedger,
        connectionId: String,
        threadId: String,
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): TokenUsageLedger {
        val baselineKey = threadKey(connectionId, threadId)
        if (ledger.threads.containsKey(baselineKey)) return ledger
        return prune(
            ledger.copy(
                threads = ledger.threads + (
                    baselineKey to ThreadTokenUsageBaseline(
                        inputTokens = 0,
                        outputTokens = 0,
                        totalTokens = 0,
                        observedAtMs = nowMs,
                    )
                    ),
            ),
            nowMs,
            zoneId,
        )
    }

    private fun prune(
        ledger: TokenUsageLedger,
        nowMs: Long,
        zoneId: ZoneId,
    ): TokenUsageLedger {
        val oldestDay = Instant.ofEpochMilli(nowMs)
            .atZone(zoneId)
            .toLocalDate()
            .minusDays(DAY_RETENTION_DAYS - 1)
        val oldestInstant = nowMs - DAY_RETENTION_DAYS * DAY_MILLIS
        return ledger.copy(
            days = ledger.days.filterKeys { date ->
                runCatching { LocalDate.parse(date) }
                    .getOrNull()
                    ?.isBefore(oldestDay) != true
            },
            threads = ledger.threads.filterValues { baseline ->
                baseline.observedAtMs >= oldestInstant
            },
        )
    }

    private fun RemoteThreadTokenUsage.normalized(): RemoteThreadTokenUsage = copy(
        inputTokens = inputTokens.coerceAtLeast(0),
        outputTokens = outputTokens.coerceAtLeast(0),
        totalTokens = totalTokens.coerceAtLeast(0),
    )

    private fun localDate(nowMs: Long, zoneId: ZoneId): String =
        Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate().toString()

    private fun threadKey(connectionId: String, threadId: String): String =
        "$connectionId|$threadId"

    private const val DAY_RETENTION_DAYS = 90L
    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
}
