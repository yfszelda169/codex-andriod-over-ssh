package com.codex.remote

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadLockTest {
    @Test
    fun detectsWriterLockErrors() {
        assertTrue(
            IllegalStateException("failed to acquire thread writer lock")
                .isThreadWriterLockConflict(),
        )
        assertTrue(
            IllegalStateException("thread is already open in another client")
                .isThreadWriterLockConflict(),
        )
        assertTrue(
            IllegalStateException("会话已被另一个客户端打开")
                .isThreadWriterLockConflict(),
        )
    }

    @Test
    fun doesNotTreatUnrelatedErrorsAsLockConflicts() {
        assertFalse(IllegalStateException("thread not found").isThreadWriterLockConflict())
        assertFalse(IllegalStateException("connection reset").isThreadWriterLockConflict())
        assertFalse(IllegalStateException("thread is blocked by policy").isThreadWriterLockConflict())
    }
}
