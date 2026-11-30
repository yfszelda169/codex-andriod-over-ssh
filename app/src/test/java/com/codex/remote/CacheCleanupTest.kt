package com.codex.remote

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class CacheCleanupTest {
    @Test
    fun oldCacheEntriesAreRemovedAndRecentEntriesStay() {
        val root = Files.createTempDirectory("codex-cache-test").toFile()
        try {
            val oldDirectory = File(root, "old-remote-file").apply { mkdirs() }
            val oldFile = File(oldDirectory, "old.bin").apply { writeText("old") }
            val recentDirectory = File(root, "recent-remote-file").apply { mkdirs() }
            val recentFile = File(recentDirectory, "recent.bin").apply { writeText("recent") }
            val cutoff = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
            oldDirectory.setLastModified(cutoff - 1_000)
            oldFile.setLastModified(cutoff - 1_000)

            pruneCacheDirectory(root, cutoff)

            assertFalse(oldDirectory.exists())
            assertTrue(recentDirectory.exists())
            assertTrue(recentFile.exists())
        } finally {
            root.deleteRecursively()
        }
    }
}
