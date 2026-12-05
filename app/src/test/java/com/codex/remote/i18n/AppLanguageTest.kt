package com.codex.remote.i18n

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppLanguageTest {
    @Test
    fun detectsSupportedSystemLanguages() {
        assertEquals(
            AppLanguage.ZH_HANS,
            resolveAppLanguage(AppLanguage.SYSTEM, listOf(Locale.SIMPLIFIED_CHINESE)),
        )
        assertEquals(
            AppLanguage.ZH_HANT,
            resolveAppLanguage(AppLanguage.SYSTEM, listOf(Locale.TRADITIONAL_CHINESE)),
        )
        assertEquals(
            AppLanguage.ENGLISH,
            resolveAppLanguage(AppLanguage.SYSTEM, listOf(Locale.US)),
        )
        assertEquals(
            AppLanguage.FRENCH,
            resolveAppLanguage(AppLanguage.SYSTEM, listOf(Locale.FRANCE)),
        )
        assertEquals(
            AppLanguage.RUSSIAN,
            resolveAppLanguage(AppLanguage.SYSTEM, listOf(Locale("ru", "RU"))),
        )
        assertEquals(
            AppLanguage.GERMAN,
            resolveAppLanguage(AppLanguage.SYSTEM, listOf(Locale.GERMANY)),
        )
        assertEquals(
            AppLanguage.SPANISH,
            resolveAppLanguage(AppLanguage.SYSTEM, listOf(Locale("es", "ES"))),
        )
        assertEquals(
            AppLanguage.JAPANESE,
            resolveAppLanguage(AppLanguage.SYSTEM, listOf(Locale.JAPAN)),
        )
    }

    @Test
    fun unsupportedSystemLanguageFallsBackToEnglish() {
        assertEquals(
            AppLanguage.ENGLISH,
            resolveAppLanguage(AppLanguage.SYSTEM, listOf(Locale("ca", "ES"))),
        )
    }

    @Test
    fun explicitSelectionOverridesSystemLanguage() {
        assertEquals(
            AppLanguage.SPANISH,
            resolveAppLanguage(AppLanguage.SPANISH, listOf(Locale.JAPAN)),
        )
    }

    @Test
    fun storedLanguageValuesRoundTrip() {
        AppLanguage.entries.forEach { language ->
            assertEquals(language, AppLanguage.fromWire(language.wireValue))
        }
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromWire("unsupported"))
    }
}
