package com.codex.remote.i18n

import android.content.Context
import java.util.Locale

enum class AppLanguage(
    val wireValue: String,
    val localeTag: String?,
    val endonym: String,
    val assetFile: String?,
) {
    SYSTEM("system", null, "", null),
    ZH_HANS("zh-Hans", "zh-Hans", "简体中文", "zh-Hans.json"),
    ZH_HANT("zh-Hant", "zh-Hant", "繁體中文", "zh-Hant.json"),
    ENGLISH("en", "en", "English", "en.json"),
    FRENCH("fr", "fr", "Français", "fr.json"),
    RUSSIAN("ru", "ru", "Русский", "ru.json"),
    GERMAN("de", "de", "Deutsch", "de.json"),
    SPANISH("es", "es", "Español", "es.json"),
    JAPANESE("ja", "ja", "日本語", "ja.json"),
    ;

    companion object {
        val selectable: List<AppLanguage> = listOf(
            SYSTEM,
            ZH_HANS,
            ZH_HANT,
            ENGLISH,
            FRENCH,
            RUSSIAN,
            GERMAN,
            SPANISH,
            JAPANESE,
        )

        fun fromWire(value: String?): AppLanguage =
            entries.firstOrNull { it.wireValue == value } ?: SYSTEM
    }
}

fun resolveAppLanguage(selection: AppLanguage, locales: List<Locale>): AppLanguage {
    if (selection != AppLanguage.SYSTEM) return selection
    locales.forEach { locale ->
        supportedLanguage(locale)?.let { return it }
    }
    return AppLanguage.ENGLISH
}

fun resolveAppLanguage(context: Context, selection: AppLanguage): AppLanguage =
    resolveAppLanguage(selection, context.resources.configuration.locales.toLocaleList())

object AppLanguageRuntime {
    @Volatile
    var selection: AppLanguage = AppLanguage.SYSTEM

    fun translate(context: Context, text: String): String =
        translateForLanguage(context, selection, text)
}

fun android.os.LocaleList.toLocaleList(): List<Locale> =
    (0 until size()).map(::get)

private fun supportedLanguage(locale: Locale): AppLanguage? =
    when (locale.language.lowercase(Locale.ROOT)) {
        "zh" -> {
            val traditional = when {
                locale.script.equals("Hant", ignoreCase = true) -> true
                locale.script.equals("Hans", ignoreCase = true) -> false
                else -> locale.country.equals("TW", ignoreCase = true) ||
                    locale.country.equals("HK", ignoreCase = true) ||
                    locale.country.equals("MO", ignoreCase = true)
            }
            if (traditional) AppLanguage.ZH_HANT else AppLanguage.ZH_HANS
        }
        "en" -> AppLanguage.ENGLISH
        "fr" -> AppLanguage.FRENCH
        "ru" -> AppLanguage.RUSSIAN
        "de" -> AppLanguage.GERMAN
        "es" -> AppLanguage.SPANISH
        "ja" -> AppLanguage.JAPANESE
        else -> null
    }
