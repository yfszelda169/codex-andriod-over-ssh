package com.codex.remote.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteAssetsTest {
    @Test
    fun resolvesSandboxAbsoluteRelativeAndHomePaths() {
        assertEquals(
            "/Volumes/codexhub/output/image.png",
            resolveRemoteFilePath(
                "sandbox:/Volumes/codexhub/output/image.png",
                "/Volumes/codexhub/project",
                "/Users/ericsun",
                RemotePlatform.POSIX,
            ),
        )
        assertEquals(
            "/Volumes/codexhub/project/artifacts/report.pdf",
            resolveRemoteFilePath(
                "artifacts/report.pdf",
                "/Volumes/codexhub/project",
                "/Users/ericsun",
                RemotePlatform.POSIX,
            ),
        )
        assertEquals(
            "/Users/ericsun/Desktop/shot one.png",
            resolveRemoteFilePath(
                "~/Desktop/shot%20one.png",
                "/Volumes/codexhub/project",
                "/Users/ericsun",
                RemotePlatform.POSIX,
            ),
        )
        assertEquals(
            "/Users/ericsun/Pictures/test.png",
            resolveRemoteFilePath(
                "file:///Users/ericsun/Pictures/test.png",
                "/Volumes/codexhub/project",
                "/Users/ericsun",
                RemotePlatform.POSIX,
            ),
        )
    }

    @Test
    fun leavesNetworkResourcesAndAnchorsAlone() {
        assertNull(resolveRemoteFilePath("https://example.com/a.png", "/work", null, RemotePlatform.POSIX))
        assertNull(resolveRemoteFilePath("data:image/png;base64,AAAA", "/work", null, RemotePlatform.POSIX))
        assertNull(resolveRemoteFilePath("#section", "/work", null, RemotePlatform.POSIX))
    }

    @Test
    fun extractsImagesAndFilesButIgnoresCodeBlocks() {
        val markdown = """
            ![网络图](https://example.com/a.png)
            ![本机图](sandbox:/Volumes/codexhub/out/a.png)
            [下载报告](artifacts/report.pdf)

            `![代码里](sandbox:/tmp/code.png)`

            ```
            [代码里的文件](/tmp/code.pdf)
            ```
        """.trimIndent()

        assertEquals(
            listOf(
                RemoteImageReference(
                    "/Volumes/codexhub/out/a.png",
                    "本机图",
                ),
            ),
            remoteImageReferences(
                markdown,
                "/Volumes/codexhub/project",
                "/Users/ericsun",
                RemotePlatform.POSIX,
            ),
        )
        assertEquals(
            listOf(
                RemoteFileReference(
                    "/Volumes/codexhub/project/artifacts/report.pdf",
                    "下载报告",
                ),
            ),
            remoteFileReferences(
                markdown,
                "/Volumes/codexhub/project",
                "/Users/ericsun",
                RemotePlatform.POSIX,
            ),
        )
    }

    @Test
    fun rewritesOnlyFetchedRemoteImages() {
        val markdown = """
            ![本机图](sandbox:/Volumes/codexhub/out/a.png)
            ![网络图](https://example.com/a.png)
        """.trimIndent()
        val rendered = rewriteRemoteImageSources(
            markdown,
            "/Volumes/codexhub/project",
            "/Users/ericsun",
            RemotePlatform.POSIX,
        )

        assertTrue(!rendered.contains("sandbox:/Volumes/codexhub/out/a.png"))
        assertTrue(rendered.contains("https://example.com/a.png"))
    }

    @Test
    fun derivesMimeTypeAndHomeDirectory() {
        assertEquals("image/png", remoteAssetMimeType("/tmp/shot.PNG"))
        assertEquals("application/pdf", remoteAssetMimeType("/tmp/report.pdf"))
        assertEquals("audio/wav", remoteAssetMimeType("/tmp/voice.wav"))
        assertEquals("audio/aiff", remoteAssetMimeType("/tmp/voice.aiff"))
        assertEquals("video/webm", remoteAssetMimeType("/tmp/demo.webm"))
        assertEquals("/Users/ericsun", remoteHomePath("/Users/ericsun/.codex"))
        assertNull(remoteHomePath("/custom/codex-home"))
    }
}
