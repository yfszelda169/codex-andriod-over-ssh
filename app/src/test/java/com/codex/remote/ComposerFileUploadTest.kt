package com.codex.remote

import com.codex.remote.domain.ComposerFileAttachment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposerFileUploadTest {
    @Test
    fun remoteUploadNamesAreNumberedAndPathSafe() {
        assertEquals("01-report_final.pdf", safeRemoteUploadName(0, "report/final.pdf"))
        assertEquals("02-notes_2026.md", safeRemoteUploadName(1, "notes:2026.md"))
    }

    @Test
    fun uploadedFilesAreAddedToTheTurnPrompt() {
        val attachment = ComposerFileAttachment(
            displayName = "report.pdf",
            mimeType = "application/pdf",
            localPath = "/cache/report.pdf",
            sizeBytes = 123,
        )

        val prompt = promptWithUploadedFiles(
            "请总结附件",
            listOf(attachment to "/Users/me/.codex/remote-uploads/id/report.pdf"),
        )

        assertTrue(prompt.startsWith("请总结附件"))
        assertTrue(prompt.contains("report.pdf"))
        assertTrue(prompt.contains("/Users/me/.codex/remote-uploads/id/report.pdf"))
    }

    @Test
    fun remoteUploadDirectoryUsesCodexHome() {
        val directory = remoteUploadDirectory("/Users/me/.codex")

        assertTrue(directory.startsWith("/Users/me/.codex/remote-uploads/"))
    }

    @Test
    fun identicalUploadsReuseTheSameRemoteDirectory() {
        val hash = "0123456789abcdef0123456789abcdef"

        assertEquals(
            remoteUploadDirectory("/Users/me/.codex", hash),
            remoteUploadDirectory("/Users/me/.codex", hash),
        )
        assertTrue(remoteUploadDirectory("/Users/me/.codex", hash).endsWith(hash))
    }
}
