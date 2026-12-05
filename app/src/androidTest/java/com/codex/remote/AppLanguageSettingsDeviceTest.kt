package com.codex.remote

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.codex.remote.data.store.ConnectionStore
import com.codex.remote.domain.AppThemeMode
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.RemoteConfigSnapshot
import com.codex.remote.i18n.AppLanguage
import com.codex.remote.i18n.ProvideAppLanguage
import com.codex.remote.ui.screens.SettingsScreen
import com.codex.remote.ui.screens.RemoteSettingsScreen
import com.codex.remote.ui.theme.CodexRemoteTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppLanguageSettingsDeviceTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun languageSelectionUpdatesTheUiImmediately() {
        val selected = mutableStateOf(AppLanguage.ENGLISH)
        composeRule.setContent {
            CodexRemoteTheme(themeMode = AppThemeMode.LIGHT) {
                ProvideAppLanguage(selected.value) {
                    SettingsScreen(
                        state = AppUiState(),
                        onBack = {},
                        onOpenConnections = {},
                        onOpenRootPicker = {},
                        onNavigateRootPicker = {},
                        onChooseRoot = {},
                        onCloseRootPicker = {},
                        onOpenRemoteSettings = {},
                        onSaveFontSettings = {},
                        onSetThemeMode = {},
                        onSetDataSaverMode = {},
                        onSetSshKeepAliveSeconds = {},
                        onSetNotificationsEnabled = {},
                        onSaveCustomDataSaverSettings = {},
                        onSetPermissionMode = {},
                        onSetAppLanguage = { selected.value = it },
                    )
                }
            }
        }

        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        assertNoChineseVisibleText()
        composeRule.onNodeWithText("Language").performClick()
        composeRule.onNodeWithText("Français").performClick()
        composeRule.onNodeWithText("Paramètres").assertIsDisplayed()
        composeRule.onNodeWithText("Langue").assertIsDisplayed()
        assertNoChineseVisibleText()
    }

    @Test
    fun selectedLanguagePersistsInDataStore() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = ConnectionStore(context)
        val original = store.appLanguage.first()
        try {
            store.saveAppLanguage(AppLanguage.JAPANESE)
            assertEquals(AppLanguage.JAPANESE, store.appLanguage.first())
        } finally {
            store.saveAppLanguage(original)
        }
    }

    @Test
    fun remoteSettingsRenderWithoutChineseUiLabelsInEnglish() {
        composeRule.setContent {
            CodexRemoteTheme(themeMode = AppThemeMode.LIGHT) {
                ProvideAppLanguage(AppLanguage.ENGLISH) {
                    RemoteSettingsScreen(
                        state = AppUiState(
                            remoteConfig = RemoteConfigSnapshot(),
                            isRemoteConfigLoading = false,
                        ),
                        onBack = {},
                        onReload = {},
                        onSave = {},
                        onReloadMcp = {},
                        onSaveMcpConfigs = { _, _ -> },
                        onClearMcpConfigError = {},
                        onDismissNotice = {},
                    )
                }
            }
        }

        assertNoChineseVisibleText()
    }

    private fun assertNoChineseVisibleText() {
        composeRule.waitForIdle()
        val chineseText = collectSemanticsText(composeRule.onRoot().fetchSemanticsNode())
            .filter { text -> text.any { it in '\u3400'..'\u9fff' } }
        assertTrue("Untranslated UI text: $chineseText", chineseText.isEmpty())
    }
}
