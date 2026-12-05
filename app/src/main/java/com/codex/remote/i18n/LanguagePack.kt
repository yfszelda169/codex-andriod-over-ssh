package com.codex.remote.i18n

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

internal data class CompiledTemplate(
    val regex: Regex,
    val translation: String,
    val placeholderGroups: Map<Int, Int>,
)

internal data class LanguagePack(
    val strings: Map<String, String> = emptyMap(),
    val templates: List<CompiledTemplate> = emptyList(),
) {
    companion object {
        val Empty = LanguagePack()
    }
}

class LanguageTranslator internal constructor(
    val language: AppLanguage,
    internal val target: LanguagePack,
    internal val english: LanguagePack,
) {
    fun translate(text: String): String {
        if (text.isEmpty() || language == AppLanguage.ZH_HANS) return text
        target.strings[text]?.let { return it }
        english.strings[text]?.let { return it }
        if (text.length > 800 || text.none { it in '\u3400'..'\u9fff' }) return text
        target.templates.firstNotNullOfOrNull { it.apply(text) }?.let { return it }
        english.templates.firstNotNullOfOrNull { it.apply(text) }?.let { return it }
        return text
    }

    private fun CompiledTemplate.apply(text: String): String? {
        val match = regex.matchEntire(text) ?: return null
        return placeholderGroups.entries.fold(translation) { result, (placeholder, group) ->
            result.replace("{$placeholder}", match.groupValues[group])
        }
    }

    companion object {
        val Identity = LanguageTranslator(AppLanguage.ZH_HANS, LanguagePack.Empty, LanguagePack.Empty)
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }
val LocalLanguageTranslator = staticCompositionLocalOf { LanguageTranslator.Identity }

@Composable
fun ProvideAppLanguage(
    selection: AppLanguage,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val locales = LocalConfiguration.current.locales
    val resolved = remember(selection, locales) {
        resolveAppLanguage(selection, locales.toLocaleList())
    }
    val translator = remember(context, resolved) {
        LanguagePacks.translator(context, resolved)
    }
    CompositionLocalProvider(
        LocalAppLanguage provides resolved,
        LocalLanguageTranslator provides translator,
        content = content,
    )
}

fun translateForLanguage(context: Context, selection: AppLanguage, text: String): String {
    val resolved = resolveAppLanguage(context, selection)
    return LanguagePacks.translator(context, resolved).translate(text)
}

private object LanguagePacks {
    private val cache = ConcurrentHashMap<AppLanguage, LanguagePack>()

    fun translator(context: Context, language: AppLanguage): LanguageTranslator {
        if (language == AppLanguage.ZH_HANS) return LanguageTranslator.Identity
        val target = load(context, language)
        val english = if (language == AppLanguage.ENGLISH) target else load(context, AppLanguage.ENGLISH)
        return LanguageTranslator(language, target, english)
    }

    private fun load(context: Context, language: AppLanguage): LanguagePack {
        cache[language]?.let { return it }
        val file = language.assetFile ?: return LanguagePack.Empty
        val loaded = try {
            context.assets.open("i18n/$file").bufferedReader(Charsets.UTF_8).use(::parseLanguagePack)
        } catch (error: Throwable) {
            Log.e("LanguagePacks", "Failed to load i18n/$file", error)
            LanguagePack.Empty
        }
        cache[language] = loaded
        return loaded
    }

    private fun parseLanguagePack(reader: java.io.Reader): LanguagePack {
        val root = JSONObject(reader.readText())
        val stringsObject = root.optJSONObject("strings") ?: JSONObject()
        val strings = buildMap {
            stringsObject.keys().forEach { key ->
                put(key, stringsObject.optString(key, key))
            }
        }
        val templatesArray = root.optJSONArray("templates") ?: JSONArray()
        val templates = buildList {
            for (index in 0 until templatesArray.length()) {
                val item = templatesArray.optJSONObject(index) ?: continue
                val source = item.optString("source")
                val translation = item.optString("translation")
                if (source.isBlank() || translation.isBlank()) continue
                compileTemplate(source, translation)?.let(::add)
            }
        }.sortedByDescending { it.regex.pattern.length }
        return LanguagePack(strings = strings, templates = templates)
    }

    private fun compileTemplate(source: String, translation: String): CompiledTemplate? {
        val placeholder = Regex("""\{(\d+)\}""")
        val matches = placeholder.findAll(source).toList()
        if (matches.isEmpty()) return null
        val regex = StringBuilder("^")
        val groups = linkedMapOf<Int, Int>()
        var last = 0
        matches.forEachIndexed { index, match ->
            regex.append(Regex.escape(source.substring(last, match.range.first)))
            regex.append("([\\s\\S]*?)")
            val placeholderIndex = match.groupValues[1].toIntOrNull() ?: return null
            groups.putIfAbsent(placeholderIndex, index + 1)
            last = match.range.last + 1
        }
        regex.append(Regex.escape(source.substring(last)))
        regex.append("$")
        return CompiledTemplate(
            regex = Regex(regex.toString()),
            translation = translation,
            placeholderGroups = groups,
        )
    }
}
