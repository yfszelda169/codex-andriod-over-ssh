package com.codex.remote

import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.CustomDataSaverSettings
import com.codex.remote.domain.DataSaverImagePolicy
import com.codex.remote.domain.DataSaverMode
import com.codex.remote.domain.dataSaverLoadAllThreads
import com.codex.remote.domain.dataSaverHistoryTurns
import com.codex.remote.domain.dataSaverThreadPageSize
import com.codex.remote.domain.isDataSaverActive
import com.codex.remote.domain.shouldAutoFetchRemoteImages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingFlowTest {
    @Test
    fun rootPickerStartsAtTheParentOfThePreferredMount() {
        assertEquals("/Volumes", onboardingRootStartPath("/Volumes/codexhub"))
        assertEquals("/", onboardingRootStartPath("/Volumes"))
        assertEquals("/", onboardingRootStartPath("/"))
    }

    @Test
    fun customDataSaverSettingsAreClampedToSupportedValues() {
        val normalized = CustomDataSaverSettings(
            threadPageSize = 5,
            historyTurns = 9,
            metadataCacheDays = 90,
            uploadFileLimitMb = 500,
        ).normalized()

        assertEquals(10, normalized.threadPageSize)
        assertEquals(5, normalized.historyTurns)
        assertEquals(30, normalized.metadataCacheDays)
        assertEquals(200, normalized.uploadFileLimitMb)
        assertEquals(0, CustomDataSaverSettings(threadPageSize = 0).normalized().threadPageSize)
        assertEquals(15, CustomDataSaverSettings(threadPageSize = 15).normalized().threadPageSize)
    }

    @Test
    fun customModeUsesItsOwnLimitsOnMeteredNetworks() {
        val state = AppUiState(
            dataSaverMode = DataSaverMode.CUSTOM,
            isMeteredNetwork = true,
            customDataSaverSettings = CustomDataSaverSettings(
                threadPageSize = 50,
                historyTurns = 2,
                imagePolicy = DataSaverImagePolicy.WIFI_ONLY,
            ),
        )

        assertTrue(state.isDataSaverActive)
        assertEquals(50, state.dataSaverThreadPageSize)
        assertEquals(2, state.dataSaverHistoryTurns)
        assertFalse(state.shouldAutoFetchRemoteImages)
    }

    @Test
    fun customAllThreadsLoadsEveryPageAndStandardSaverUsesTen() {
        val allThreads = AppUiState(
            dataSaverMode = DataSaverMode.CUSTOM,
            isMeteredNetwork = true,
            customDataSaverSettings = CustomDataSaverSettings(threadPageSize = 0),
        )
        val standard = AppUiState(
            dataSaverMode = DataSaverMode.CELLULAR,
            isMeteredNetwork = true,
        )

        assertTrue(allThreads.dataSaverLoadAllThreads)
        assertEquals(100, allThreads.dataSaverThreadPageSize)
        assertFalse(standard.dataSaverLoadAllThreads)
        assertEquals(10, standard.dataSaverThreadPageSize)
    }

    @Test
    fun customImagePolicyCanAllowWifiOrAlways() {
        val wifiOnly = AppUiState(
            dataSaverMode = DataSaverMode.CUSTOM,
            isMeteredNetwork = false,
            customDataSaverSettings = CustomDataSaverSettings(
                imagePolicy = DataSaverImagePolicy.WIFI_ONLY,
            ),
        )
        val neverOnWifi = wifiOnly.copy(
            customDataSaverSettings = CustomDataSaverSettings(
                imagePolicy = DataSaverImagePolicy.NEVER,
            ),
        )
        val neverOnMetered = neverOnWifi.copy(isMeteredNetwork = true)
        val always = wifiOnly.copy(
            isMeteredNetwork = true,
            customDataSaverSettings = CustomDataSaverSettings(
                imagePolicy = DataSaverImagePolicy.ALWAYS,
            ),
        )

        assertTrue(wifiOnly.shouldAutoFetchRemoteImages)
        assertTrue(neverOnWifi.shouldAutoFetchRemoteImages)
        assertFalse(neverOnMetered.shouldAutoFetchRemoteImages)
        assertTrue(always.shouldAutoFetchRemoteImages)
    }
}
