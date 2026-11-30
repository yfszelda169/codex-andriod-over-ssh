package com.codex.remote

import com.codex.remote.domain.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test
    fun storedThemeModeFallsBackToSystem() {
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStoredValue(null))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStoredValue("unknown"))
    }

    @Test
    fun storedThemeModeReadsKnownValues() {
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStoredValue("SYSTEM"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStoredValue("LIGHT"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromStoredValue("DARK"))
    }
}
