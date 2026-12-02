package com.codex.remote

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.codex.remote.data.store.CachedConversation
import com.codex.remote.data.store.ConversationCacheStore
import com.codex.remote.domain.RemoteThread
import com.codex.remote.domain.TimelineItem
import com.codex.remote.domain.TimelineKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ConversationCacheDeviceTest {
    @Test
    fun savesAndRestoresConversationAndSelection() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val store = ConversationCacheStore(context)
        val connectionId = "test-${UUID.randomUUID()}"
        val threadId = "thread-${UUID.randomUUID()}"
        val thread = RemoteThread(
            id = threadId,
            title = "锁屏恢复测试",
            cwd = "/workspace/demo",
            updatedAt = 1,
            status = "idle",
        )
        val timeline = listOf(
            TimelineItem("user-1", TimelineKind.USER, body = "lock-screen-test"),
            TimelineItem("agent-1", TimelineKind.AGENT, body = "收到：lock-screen-test"),
        )
        val snapshot = CachedConversation(
            connectionId = connectionId,
            threadId = threadId,
            thread = thread,
            projectPath = "/workspace/demo",
            timeline = timeline,
            savedAtMs = 1,
        )

        store.save(snapshot)
        store.saveSelection(connectionId, threadId, "/workspace/demo")

        val loaded = store.load(connectionId, threadId)
        assertNotNull(loaded)
        assertEquals(timeline, loaded?.timeline)
        assertEquals(thread, loaded?.thread)

        val selection = store.loadSelection()
        assertEquals(connectionId, selection?.connectionId)
        assertEquals(threadId, selection?.threadId)
        assertEquals("/workspace/demo", selection?.projectPath)
    }
}
