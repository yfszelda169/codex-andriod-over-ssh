package com.codex.remote.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HostLanguageInstructionsTest {
    @Test
    fun writingLanguagePreservesExistingInstructions() {
        val existing = "Keep the repository private."
        val merged = mergeHostLanguageInstructions(existing, AppLanguage.JAPANESE).orEmpty()

        assertTrue(merged.startsWith(existing))
        assertTrue(merged.contains("Japanese (日本語)"))
        assertEquals(AppLanguage.JAPANESE, extractHostLanguage(merged))
    }

    @Test
    fun changingLanguageReplacesOnlyManagedBlock() {
        val first = mergeHostLanguageInstructions("Use tabs.", AppLanguage.FRENCH).orEmpty()
        val second = mergeHostLanguageInstructions(first, AppLanguage.GERMAN).orEmpty()

        assertTrue(second.startsWith("Use tabs."))
        assertFalse(second.contains("French (Français)"))
        assertTrue(second.contains("German (Deutsch)"))
        assertEquals(AppLanguage.GERMAN, extractHostLanguage(second))
    }

    @Test
    fun hostDefaultRemovesManagedBlockButKeepsUserInstructions() {
        val first = mergeHostLanguageInstructions("Run tests before committing.", AppLanguage.SPANISH)
        val restored = mergeHostLanguageInstructions(first, AppLanguage.SYSTEM)

        assertEquals("Run tests before committing.", restored)
        assertEquals(AppLanguage.SYSTEM, extractHostLanguage(restored))
    }

    @Test
    fun hostDefaultCanClearInstructionsEntirely() {
        val managedOnly = mergeHostLanguageInstructions(null, AppLanguage.ENGLISH)
        assertEquals(null, mergeHostLanguageInstructions(managedOnly, AppLanguage.SYSTEM))
    }
}
