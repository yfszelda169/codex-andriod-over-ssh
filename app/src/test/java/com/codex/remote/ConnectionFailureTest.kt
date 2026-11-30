package com.codex.remote

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.EOFException

class ConnectionFailureTest {
    @Test
    fun transportLossIsDistinguishedFromRequestErrors() {
        assertTrue(IllegalStateException("Not connected").isConnectionFailure())
        assertTrue(IllegalStateException("Broken pipe").isConnectionFailure())
        assertTrue(IllegalStateException("Software caused connection abort").isConnectionFailure())
        assertTrue(IllegalStateException("SSH channel is closed").isConnectionFailure())
        assertTrue(EOFException().isConnectionFailure())
        assertTrue(
            IllegalStateException(
                "wrapped",
                IllegalStateException("connection reset by peer"),
            ).isConnectionFailure(),
        )
        assertFalse(IllegalStateException("SSH authentication failed").isConnectionFailure())
        assertFalse(IllegalStateException("thread not found").isConnectionFailure())
    }
}
