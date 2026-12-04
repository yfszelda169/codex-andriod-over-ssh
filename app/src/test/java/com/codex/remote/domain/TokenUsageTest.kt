package com.codex.remote.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class TokenUsageTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun firstObservationEstablishesBaselineWithoutCountingHistoricalUsage() {
        val ledger = record(
            ledger = TokenUsageLedger(),
            connectionId = "connection-a",
            threadId = "thread-a",
            usage = usage(input = 120_000, output = 8_000),
            at = "2026-12-04T10:00:00",
        )

        val today = DailyTokenUsageTracker.today(ledger, timestamp("2026-12-04T10:00:00"), zone)

        assertEquals(0L, today.inputTokens)
        assertEquals(0L, today.outputTokens)
        assertEquals(0L, today.totalTokens)
        assertEquals("2026-12-04", today.date)
    }

    @Test
    fun preregisteredThreadCountsItsFirstTurn() {
        var ledger = DailyTokenUsageTracker.ensureThreadBaseline(
            ledger = TokenUsageLedger(),
            connectionId = "connection-a",
            threadId = "thread-a",
            nowMs = timestamp("2026-12-04T09:59:00"),
            zoneId = zone,
        )
        ledger = record(
            ledger = ledger,
            connectionId = "connection-a",
            threadId = "thread-a",
            usage = usage(input = 100, output = 20),
            at = "2026-12-04T10:00:00",
        )

        val today = DailyTokenUsageTracker.today(ledger, timestamp("2026-12-04T10:00:00"), zone)

        assertEquals(100L, today.inputTokens)
        assertEquals(20L, today.outputTokens)
        assertEquals(120L, today.totalTokens)
    }

    @Test
    fun preregisteringThreadDoesNotOverwriteExistingBaseline() {
        var ledger = record(
            TokenUsageLedger(),
            "connection-a",
            "thread-a",
            usage(input = 100, output = 10),
            "2026-12-04T10:00:00",
        )
        ledger = DailyTokenUsageTracker.ensureThreadBaseline(
            ledger = ledger,
            connectionId = "connection-a",
            threadId = "thread-a",
            nowMs = timestamp("2026-12-04T10:01:00"),
            zoneId = zone,
        )
        ledger = record(
            ledger,
            "connection-a",
            "thread-a",
            usage(input = 150, output = 20),
            "2026-12-04T10:02:00",
        )

        val today = DailyTokenUsageTracker.today(ledger, timestamp("2026-12-04T10:02:00"), zone)

        assertEquals(50L, today.inputTokens)
        assertEquals(10L, today.outputTokens)
        assertEquals(60L, today.totalTokens)
    }

    @Test
    fun countsOnlyPositiveDeltasAndIgnoresDuplicateEvents() {
        var ledger = record(
            TokenUsageLedger(),
            "connection-a",
            "thread-a",
            usage(input = 120_000, output = 8_000),
            "2026-12-04T10:00:00",
        )
        ledger = record(
            ledger,
            "connection-a",
            "thread-a",
            usage(input = 120_000, output = 8_000),
            "2026-12-04T10:01:00",
        )
        ledger = record(
            ledger,
            "connection-a",
            "thread-a",
            usage(input = 130_000, output = 12_000),
            "2026-12-04T10:02:00",
        )
        ledger = record(
            ledger,
            "connection-a",
            "thread-a",
            usage(input = 133_000, output = 15_000),
            "2026-12-04T10:03:00",
        )

        val today = DailyTokenUsageTracker.today(ledger, timestamp("2026-12-04T10:03:00"), zone)

        assertEquals(13_000L, today.inputTokens)
        assertEquals(7_000L, today.outputTokens)
        assertEquals(20_000L, today.totalTokens)
    }

    @Test
    fun resetsBaselineWhenThreadUsageMovesBackwards() {
        var ledger = record(
            TokenUsageLedger(),
            "connection-a",
            "thread-a",
            usage(input = 120_000, output = 8_000),
            "2026-12-04T10:00:00",
        )
        ledger = record(
            ledger,
            "connection-a",
            "thread-a",
            usage(input = 125_000, output = 9_000),
            "2026-12-04T10:01:00",
        )
        ledger = record(
            ledger,
            "connection-a",
            "thread-a",
            usage(input = 5_000, output = 1_000),
            "2026-12-04T10:02:00",
        )
        ledger = record(
            ledger,
            "connection-a",
            "thread-a",
            usage(input = 9_000, output = 2_000),
            "2026-12-04T10:03:00",
        )

        val today = DailyTokenUsageTracker.today(ledger, timestamp("2026-12-04T10:03:00"), zone)

        assertEquals(9_000L, today.inputTokens)
        assertEquals(2_000L, today.outputTokens)
        assertEquals(11_000L, today.totalTokens)
    }

    @Test
    fun keepsConnectionsAndThreadsIndependent() {
        var ledger = record(
            TokenUsageLedger(),
            "connection-a",
            "thread-a",
            usage(input = 100, output = 10),
            "2026-12-04T10:00:00",
        )
        ledger = record(
            ledger,
            "connection-b",
            "thread-a",
            usage(input = 200, output = 20),
            "2026-12-04T10:00:00",
        )
        ledger = record(
            ledger,
            "connection-a",
            "thread-b",
            usage(input = 300, output = 30),
            "2026-12-04T10:00:00",
        )
        ledger = record(
            ledger,
            "connection-a",
            "thread-a",
            usage(input = 140, output = 20),
            "2026-12-04T10:01:00",
        )

        val today = DailyTokenUsageTracker.today(ledger, timestamp("2026-12-04T10:01:00"), zone)

        assertEquals(40L, today.inputTokens)
        assertEquals(10L, today.outputTokens)
        assertEquals(50L, today.totalTokens)
    }

    @Test
    fun separatesUsageAcrossLocalCalendarDays() {
        var ledger = record(
            TokenUsageLedger(),
            "connection-a",
            "thread-a",
            usage(input = 100, output = 10),
            "2026-12-04T23:59:00",
        )
        ledger = record(
            ledger,
            "connection-a",
            "thread-a",
            usage(input = 150, output = 20),
            "2026-12-04T23:59:30",
        )
        ledger = record(
            ledger,
            "connection-a",
            "thread-a",
            usage(input = 180, output = 25),
            "2026-12-05T00:00:01",
        )

        val firstDay = DailyTokenUsageTracker.today(ledger, timestamp("2026-12-04T23:59:30"), zone)
        val secondDay = DailyTokenUsageTracker.today(ledger, timestamp("2026-12-05T00:00:01"), zone)

        assertEquals(50L, firstDay.inputTokens)
        assertEquals(10L, firstDay.outputTokens)
        assertEquals(60L, firstDay.totalTokens)
        assertEquals(30L, secondDay.inputTokens)
        assertEquals(5L, secondDay.outputTokens)
        assertEquals(35L, secondDay.totalTokens)
    }

    @Test
    fun derivesTotalFromInputAndOutputWhenTotalDeltaIsMissing() {
        var ledger = record(
            TokenUsageLedger(),
            "connection-a",
            "thread-a",
            usage(input = 100, output = 10),
            "2026-12-04T10:00:00",
        )
        ledger = record(
            ledger,
            "connection-a",
            "thread-a",
            RemoteThreadTokenUsage(
                totalTokens = 110,
                inputTokens = 200,
                outputTokens = 30,
                modelContextWindow = 200_000,
            ),
            "2026-12-04T10:01:00",
        )

        val today = DailyTokenUsageTracker.today(ledger, timestamp("2026-12-04T10:01:00"), zone)

        assertEquals(100L, today.inputTokens)
        assertEquals(20L, today.outputTokens)
        assertEquals(120L, today.totalTokens)
    }

    private fun record(
        ledger: TokenUsageLedger,
        connectionId: String,
        threadId: String,
        usage: RemoteThreadTokenUsage,
        at: String,
    ): TokenUsageLedger = DailyTokenUsageTracker.record(
        ledger = ledger,
        connectionId = connectionId,
        threadId = threadId,
        usage = usage,
        nowMs = timestamp(at),
        zoneId = zone,
    )

    private fun usage(input: Long, output: Long): RemoteThreadTokenUsage =
        RemoteThreadTokenUsage(
            totalTokens = input + output,
            inputTokens = input,
            outputTokens = output,
            modelContextWindow = 200_000,
        )

    private fun timestamp(value: String): Long = LocalDateTime.parse(value)
        .atZone(zone)
        .toInstant()
        .toEpochMilli()
}
