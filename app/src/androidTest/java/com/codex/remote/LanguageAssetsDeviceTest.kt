package com.codex.remote

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.codex.remote.i18n.AppLanguage
import com.codex.remote.i18n.translateForLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LanguageAssetsDeviceTest {
    @Test
    fun bundledLanguagePacksTranslateUiStrings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        assertEquals(
            "Start setting up",
            translateForLanguage(context, AppLanguage.ENGLISH, "开始设置"),
        )
        assertEquals(
            "Commencer la configuration",
            translateForLanguage(context, AppLanguage.FRENCH, "开始设置"),
        )
        assertEquals(
            "开始设置",
            translateForLanguage(context, AppLanguage.ZH_HANS, "开始设置"),
        )
        AppLanguage.entries
            .filterNot { it == AppLanguage.SYSTEM || it == AppLanguage.ZH_HANS }
            .forEach { language ->
                assertEquals(
                    language.wireValue,
                    false,
                    translateForLanguage(context, language, "设置") == "设置",
                )
            }
    }

    @Test
    fun runtimeValuesAreLocalizedThroughTemplates() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        assertEquals(
            "Connecting to 192.168.1.174…",
            translateForLanguage(context, AppLanguage.ENGLISH, "正在连接 192.168.1.174…"),
        )
        assertEquals(
            "Edited 2 files",
            translateForLanguage(context, AppLanguage.ENGLISH, "已编辑 2 个文件"),
        )
    }
}
