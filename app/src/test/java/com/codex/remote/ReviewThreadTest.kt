package com.codex.remote

import com.codex.remote.domain.AppUiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewThreadTest {
    @Test
    fun reviewThreadEventsAreAcceptedAlongsideTheSelectedThread() {
        val state = AppUiState(
            selectedThreadId = "thread-a",
            reviewThreadId = "review-a",
        )

        assertTrue(state.acceptsThreadEvent("thread-a"))
        assertTrue(state.acceptsThreadEvent("review-a"))
        assertFalse(state.acceptsThreadEvent("thread-b"))
        assertFalse(state.acceptsThreadEvent(null))
    }
}
