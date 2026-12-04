package com.codex.remote

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.AuthType
import com.codex.remote.domain.ConnectionDraft
import com.codex.remote.domain.CustomDataSaverSettings
import com.codex.remote.domain.DataSaverMode
import com.codex.remote.domain.OnboardingStep
import com.codex.remote.domain.RemotePathEntry
import com.codex.remote.domain.SavedConnection
import com.codex.remote.ui.screens.OnboardingScreen
import com.codex.remote.ui.theme.CodexRemoteTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class OnboardingDeviceTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun captureReadmeOnboardingScreens() {
        val state = mutableStateOf(
            AppUiState(
                showOnboarding = true,
                initialStateLoaded = true,
                onboardingStep = OnboardingStep.WELCOME,
                onboardingDraft = ConnectionDraft(
                    name = "工作室 Mac",
                    host = "192.168.1.20",
                    port = "22",
                    username = "developer",
                    authType = AuthType.PASSWORD,
                    password = "not-a-real-password",
                ),
            ),
        )
        composeRule.setContent {
            CodexRemoteTheme(themeMode = com.codex.remote.domain.AppThemeMode.LIGHT) {
                OnboardingScreen(
                    state = state.value,
                    onDraftChange = { state.value = state.value.copy(onboardingDraft = it) },
                    onStepChange = { state.value = state.value.copy(onboardingStep = it) },
                    onSubmitConnection = {},
                    onRetryConnection = {},
                    onEditConnection = {},
                    onComplete = {},
                    onSetDataSaverMode = {},
                    onSaveCustomDataSaver = {},
                    onNavigateRoot = {},
                    onChooseRoot = {},
                    onTrustHostKey = {},
                    onRejectHostKey = {},
                )
            }
        }

        captureScreenshot("01-onboarding-welcome.png")
        composeRule.runOnIdle {
            state.value = state.value.copy(onboardingStep = OnboardingStep.CONNECTION)
        }
        captureScreenshot("02-onboarding-connection.png")
        composeRule.runOnIdle {
            state.value = state.value.copy(onboardingStep = OnboardingStep.PREFERENCES)
        }
        captureScreenshot("03-onboarding-preferences.png")
    }

    @Test
    fun firstRunWizardReachesReviewAndSavesCustomTrafficRules() {
        val draft = ConnectionDraft(
            name = "家里的 Mac",
            host = "192.168.1.174",
            port = "22",
            username = "ericsun",
            authType = AuthType.PRIVATE_KEY,
            privateKey = "test-private-key",
        )
        val state = mutableStateOf(
            AppUiState(
                showOnboarding = true,
                initialStateLoaded = true,
                onboardingDraft = draft,
            ),
        )
        var submitted = 0
        var savedCustom: CustomDataSaverSettings? = null
        composeRule.setContent {
            CodexRemoteTheme(themeMode = com.codex.remote.domain.AppThemeMode.LIGHT) {
                OnboardingScreen(
                    state = state.value,
                    onDraftChange = { state.value = state.value.copy(onboardingDraft = it) },
                    onStepChange = { state.value = state.value.copy(onboardingStep = it) },
                    onSubmitConnection = { submitted++ },
                    onRetryConnection = {},
                    onEditConnection = {},
                    onComplete = {},
                    onSetDataSaverMode = {
                        state.value = state.value.copy(dataSaverMode = it)
                    },
                    onSaveCustomDataSaver = {
                        savedCustom = it
                        state.value = state.value.copy(
                            customDataSaverSettings = it,
                            dataSaverMode = DataSaverMode.CUSTOM,
                        )
                    },
                    onNavigateRoot = {},
                    onChooseRoot = {},
                    onTrustHostKey = {},
                    onRejectHostKey = {},
                )
            }
        }

        composeRule.onNodeWithTag("onboarding-start").performClick()
        composeRule.onNodeWithText("你的 Codex 在哪台电脑？").assertIsDisplayed()

        composeRule.onNodeWithTag("onboarding-connection-next").performClick()
        composeRule.onNodeWithText("流量怎么省？").assertIsDisplayed()

        composeRule.onNodeWithTag("onboarding-preferences-custom")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("控制传输什么").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding-custom-save").performClick()

        composeRule.runOnIdle {
            assertEquals(DataSaverMode.CUSTOM, state.value.dataSaverMode)
            assertNotNull(savedCustom)
        }
        composeRule.onNodeWithTag("onboarding-preferences-next").performClick()
        composeRule.onNodeWithText("准备连接").assertIsDisplayed()

        composeRule.onNodeWithTag("onboarding-connect").performClick()
        composeRule.runOnIdle {
            assertEquals(1, submitted)
            assertEquals(OnboardingStep.REVIEW, state.value.onboardingStep)
        }
    }

    @Test
    fun failureRootAndCompletionPagesExposeTheirPrimaryActions() {
        val connection = SavedConnection(
            id = "onboarding-host",
            name = "家里的 Mac",
            host = "192.168.1.174",
            username = "ericsun",
            authType = AuthType.PASSWORD,
            encryptedPassword = "encrypted",
        )
        val state = mutableStateOf(
            AppUiState(
                showOnboarding = true,
                initialStateLoaded = true,
                activeConnection = connection,
                onboardingStep = OnboardingStep.FAILURE,
                onboardingError = "连接超时，请检查 WireGuard。",
            ),
        )
        var retried = 0
        var chosenRoot: String? = null
        var completed = 0
        composeRule.setContent {
            CodexRemoteTheme(themeMode = com.codex.remote.domain.AppThemeMode.LIGHT) {
                OnboardingScreen(
                    state = state.value,
                    onDraftChange = {},
                    onStepChange = { state.value = state.value.copy(onboardingStep = it) },
                    onSubmitConnection = {},
                    onRetryConnection = { retried++ },
                    onEditConnection = {},
                    onComplete = { completed++ },
                    onSetDataSaverMode = {},
                    onSaveCustomDataSaver = {},
                    onNavigateRoot = {},
                    onChooseRoot = { chosenRoot = it },
                    onTrustHostKey = {},
                    onRejectHostKey = {},
                )
            }
        }

        composeRule.onNodeWithText("无法连接到这台电脑").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding-failure-retry").performClick()
        composeRule.runOnIdle { assertEquals(1, retried) }

        composeRule.runOnIdle {
            state.value = state.value.copy(
                onboardingStep = OnboardingStep.ROOT,
                onboardingError = null,
                projectRoot = "/Volumes/codexhub",
                rootPickerPath = "/Volumes",
                rootPickerEntries = listOf(RemotePathEntry("codexhub", isDirectory = true, isFile = false)),
            )
        }
        composeRule.onNodeWithText("项目放在哪里？").assertIsDisplayed()
        composeRule.onNodeWithText("codexhub").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding-root-use").performClick()
        composeRule.runOnIdle { assertEquals("/Volumes", chosenRoot) }

        composeRule.runOnIdle {
            state.value = state.value.copy(onboardingStep = OnboardingStep.COMPLETE)
        }
        composeRule.onNodeWithText("一切就绪").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding-enter").performClick()
        composeRule.runOnIdle { assertEquals(1, completed) }
    }

    private fun captureScreenshot(name: String) {
        composeRule.waitForIdle()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.getExternalFilesDir(null), "readme-screenshots").apply {
            mkdirs()
        }
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        Thread.sleep(400)
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
            ?: composeRule.onRoot().captureToImage().asAndroidBitmap()
        try {
            File(directory, name).outputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
        } finally {
            bitmap.recycle()
        }
    }
}
