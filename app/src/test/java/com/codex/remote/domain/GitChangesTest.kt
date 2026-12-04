package com.codex.remote.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitChangesTest {
    @Test
    fun parsesStatusAndMergesWorktreeAndStagedDiffs() {
        val changes = buildRemoteChanges(
            cwd = "/workspace/demo",
            statusOutput = """
                ## feature/test...origin/feature/test
                 M app/src/Main.kt
                A  docs/notes.md
                ?? new file.txt
            """.trimIndent(),
            worktreeDiff = """
                diff --git a/app/src/Main.kt b/app/src/Main.kt
                index 1..2 100644
                --- a/app/src/Main.kt
                +++ b/app/src/Main.kt
                @@ -1,2 +1,2 @@
                -old
                +new
                 same
            """.trimIndent(),
            stagedDiff = """
                diff --git a/docs/notes.md b/docs/notes.md
                index 1..2 100644
                --- a/docs/notes.md
                +++ b/docs/notes.md
                @@ -0,0 +1 @@
                +notes
            """.trimIndent(),
        )

        assertEquals("feature/test", changes.branch)
        assertEquals(listOf("app/src/Main.kt", "docs/notes.md", "new file.txt"), changes.files.map { it.path })
        assertTrue(changes.files.first().diff.contains("+new"))
        assertTrue(changes.files[1].diff.contains("+notes"))
        assertEquals("??", changes.files[2].status)
        assertFalse(changes.files[0].isStaged)
        assertTrue(changes.files[0].hasUnstaged)
        assertTrue(changes.files[1].isStaged)
        assertFalse(changes.files[1].hasUnstaged)
        assertTrue(changes.files[2].isUntracked)
        assertTrue(changes.files[2].hasUnstaged)
    }

    @Test
    fun parsesLineNumbersAndKindsFromUnifiedDiff() {
        val lines = parseUnifiedDiffLines(
            """
                diff --git a/a.txt b/a.txt
                --- a/a.txt
                +++ b/a.txt
                @@ -10,2 +20,2 @@
                 keep
                -old
                +new
            """.trimIndent(),
        )

        assertEquals(DiffLineKind.HUNK, lines[0].kind)
        assertEquals(DiffLineKind.CONTEXT, lines[1].kind)
        assertEquals(10, lines[1].oldLine)
        assertEquals(20, lines[1].newLine)
        assertEquals(DiffLineKind.REMOVED, lines[2].kind)
        assertEquals(11, lines[2].oldLine)
        assertEquals(DiffLineKind.ADDED, lines[3].kind)
        assertEquals(21, lines[3].newLine)
    }

    @Test
    fun tokenizesCommonCodeWithoutOverlappingComments() {
        val kotlinLine = tokenizeCodeLine(
            "Main.kt",
            "val answer = compute(\"hello\") + 42 // 注释",
        )

        assertEquals(CodeTokenKind.KEYWORD, kotlinLine.first().kind)
        assertTrue(kotlinLine.any { it.kind == CodeTokenKind.STRING })
        assertTrue(kotlinLine.any { it.kind == CodeTokenKind.NUMBER })
        assertEquals(CodeTokenKind.COMMENT, kotlinLine.last().kind)
        assertTrue(kotlinLine.last().start > kotlinLine[kotlinLine.size - 2].end)

        val pythonLine = tokenizeCodeLine("demo.py", "if value == 10: # note")
        assertEquals(CodeTokenKind.KEYWORD, pythonLine.first().kind)
        assertEquals(CodeTokenKind.COMMENT, pythonLine.last().kind)
    }
}
