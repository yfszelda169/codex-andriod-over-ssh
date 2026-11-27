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
        )
        val older = CodexRpcClient.threadTurnsListParams(
            threadId = "thread-1",
            cursor = "cursor-1",
            historyPageSize = 2,
        )

        assertEquals(
            "2",
            resume.getValue("initialTurnsPage").jsonObject.getValue("limit").jsonPrimitive.content,
        )
        assertEquals("2", older.getValue("limit").jsonPrimitive.content)
    }
}
