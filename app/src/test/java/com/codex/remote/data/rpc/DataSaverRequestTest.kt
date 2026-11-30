package com.codex.remote.data.rpc

import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class DataSaverRequestTest {
    @Test
    fun dataSaverHistoryLimitIsSentToTheServer() {
        val resume = CodexRpcClient.threadResumeParams(
            threadId = "thread-1",
            cwd = "/Volumes/codexhub/project",
            paginated = true,
            historyPageSize = 2,
            itemsView = "summary",
        )
        val older = CodexRpcClient.threadTurnsListParams(
            threadId = "thread-1",
            cursor = "cursor-1",
            historyPageSize = 2,
            itemsView = "summary",
        )

        assertEquals(
            "2",
            resume.getValue("initialTurnsPage").jsonObject.getValue("limit").jsonPrimitive.content,
        )
        assertEquals("2", older.getValue("limit").jsonPrimitive.content)
        assertEquals(
            "summary",
            resume.getValue("initialTurnsPage").jsonObject.getValue("itemsView").jsonPrimitive.content,
        )
        assertEquals("summary", older.getValue("itemsView").jsonPrimitive.content)
    }

    @Test
    fun fullHistoryViewRemainsTheDefaultWhenDataSaverIsOff() {
        val resume = CodexRpcClient.threadResumeParams(
            threadId = "thread-1",
            cwd = "/Volumes/codexhub/project",
            paginated = true,
        )
        val older = CodexRpcClient.threadTurnsListParams("thread-1", "cursor-1")

        assertEquals(
            "full",
            resume.getValue("initialTurnsPage").jsonObject.getValue("itemsView").jsonPrimitive.content,
        )
        assertEquals("full", older.getValue("itemsView").jsonPrimitive.content)
    }
}
