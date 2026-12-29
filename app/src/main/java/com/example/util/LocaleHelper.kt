package com.example.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class SupportedAppLocale(
    val tag: String,
    val nativeName: String,
    val englishName: String,
    val regionBadge: String
)

val LocalAppLanguageTag = staticCompositionLocalOf { "en" }

/**
 * Composable shorthand for inbuilt, real-time in-app translation without touching system-wide settings.
 */
@Composable
fun tr(englishText: String): String {
    val lang = LocalAppLanguageTag.current
    return LocaleHelper.translate(englishText, lang)
}

/**
 * Purely In-Built In-App Language & Localization Engine.
 *
 * - Never modifies Android OS system-wide language settings (`LocaleManager` or `Locale.setDefault()`).
 * - Updates all UI strings reactively in-place inside Jetpack Compose via `LocalAppLanguageTag`
 *   and an isolated in-app `createConfigurationContext` wrapper.
 */
object LocaleHelper {
    private const val PREFS_NAME = "page_weaver_locale_prefs"
    private const val KEY_APP_LOCALE = "selected_app_locale"

    val SUPPORTED_LOCALES = listOf(
        SupportedAppLocale("en", "English", "English", "EN"),
        SupportedAppLocale("es", "Español", "Spanish", "ES"),
        SupportedAppLocale("fr", "Français", "French", "FR"),
        SupportedAppLocale("de", "Deutsch", "German", "DE"),
        SupportedAppLocale("hi", "हिन्दी", "Hindi", "HI"),
        SupportedAppLocale("ja", "日本語", "Japanese", "JA"),
        SupportedAppLocale("pt", "Português", "Portuguese", "PT"),
        SupportedAppLocale("ru", "Русский", "Russian", "RU"),
        SupportedAppLocale("zh", "中文", "Chinese", "ZH"),
        SupportedAppLocale("ar", "العربية", "Arabic", "AR")
    )

    private val _selectedLocaleTag = MutableStateFlow("en")
    val selectedLocaleTag: StateFlow<String> = _selectedLocaleTag.asStateFlow()

    internal fun normalizeSupportedLocaleTag(raw: String, allowSystemFallback: Boolean = false): String {
        val trimmed = raw.trim()
        val candidate = if (trimmed.isEmpty() || trimmed.equals("system", ignoreCase = true)) {
            if (allowSystemFallback) {
                runCatching {
                    Resources.getSystem().configuration.locales.get(0)?.language ?: "en"
                }.onFailure { com.example.util.AppLogger.d("LocaleHelper", "Operation failed", it) }.getOrDefault("en")
            } else {
                "en"
            }
        } else {
            trimmed
        }
        val baseLang = candidate
            .replace('_', '-')
            .substringBefore('-')
            .lowercase(Locale.ROOT)
        return SUPPORTED_LOCALES.firstOrNull { it.tag.equals(baseLang, ignoreCase = true) }?.tag ?: "en"
    }

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_APP_LOCALE, "en") ?: "en"
        _selectedLocaleTag.value = normalizeSupportedLocaleTag(saved, allowSystemFallback = true)
    }

    /**
     * Switches the language purely inside the app without altering system-wide OS language settings
     * and without restarting the Activity.
     */
    fun setAppLocale(context: Context, localeTag: String) {
        val normalized = normalizeSupportedLocaleTag(localeTag, allowSystemFallback = false)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APP_LOCALE, normalized)
            .apply()
        _selectedLocaleTag.value = normalized
    }

    /**
     * Creates an isolated, in-app configuration ContextWrapper for resource lookups
     * while preserving the outer Activity / ActivityResultRegistryOwner ContextWrapper chain.
     */
    fun createInAppLocalizedContext(baseContext: Context, localeTag: String): Context {
        val normalized = normalizeSupportedLocaleTag(localeTag, allowSystemFallback = false)
        val targetLocale = Locale.forLanguageTag(normalized)
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(targetLocale)
        config.setLayoutDirection(targetLocale)
        val configContext = baseContext.createConfigurationContext(config)
        return object : android.content.ContextWrapper(baseContext) {
            override fun getResources(): Resources = configContext.resources
        }
    }

    private val compoundCache = ConcurrentHashMap<String, ConcurrentHashMap<String, String>>()

    fun translate(englishText: String, localeTag: String = _selectedLocaleTag.value): String {
        val lang = normalizeSupportedLocaleTag(localeTag, allowSystemFallback = false)
        if (lang == "en") return englishText
        val map = mapFor(lang) ?: return englishText

        map[englishText]?.let { return it }

        val langCache = compoundCache.computeIfAbsent(lang) { ConcurrentHashMap() }
        langCache[englishText]?.let { return it }

        val resolved = when {
            englishText.endsWith(":") -> {
                val prefix = englishText.dropLast(1)
                map[prefix]?.let { "$it:" }
            }
            englishText.contains(" • ") -> {
                val parts = englishText.split(" • ")
                val translatedParts = parts.map { part -> translate(part, lang) }
                if (translatedParts != parts) translatedParts.joinToString(" • ") else null
            }
            else -> null
        } ?: run {
            var compositeHit: String? = null
            for (suffix in COMPOSITE_ORDER_SUFFIXES) {
                val token = " $suffix"
                if (englishText.endsWith(token) && englishText.length > token.length) {
                    val prefix = englishText.dropLast(token.length)
                    val tPrefix = map[prefix] ?: prefix
                    val tSuffix = map[suffix] ?: suffix
                    compositeHit = "$tPrefix $tSuffix"
                    break
                }
            }
            compositeHit ?: englishText
        }

        if (langCache.size < 1024) {
            langCache[englishText] = resolved
        }
        return resolved
    }

    internal fun supportedTranslationMaps(): Map<String, Map<String, String>> = mapOf(
        "es" to LocaleMapEs.map,
        "fr" to LocaleMapFr.map,
        "de" to LocaleMapDe.map,
        "hi" to LocaleMapHi.map,
        "ja" to LocaleMapJa.map,
        "pt" to LocaleMapPt.map,
        "ru" to LocaleMapRu.map,
        "zh" to LocaleMapZh.map,
        "ar" to LocaleMapAr.map
    )

    private fun mapFor(lang: String): Map<String, String>? = when (lang) {
        "es" -> LocaleMapEs.map
        "fr" -> LocaleMapFr.map
        "de" -> LocaleMapDe.map
        "hi" -> LocaleMapHi.map
        "ja" -> LocaleMapJa.map
        "pt" -> LocaleMapPt.map
        "ru" -> LocaleMapRu.map
        "zh" -> LocaleMapZh.map
        "ar" -> LocaleMapAr.map
        else -> null
    }

    private val COMPOSITE_ORDER_SUFFIXES = listOf(
        "1-Sheet Fold & Slit Mini-Zine",
        "Booklet (Saddle-Stitch)",
        "Saddle-Stitch",
        "Step & Repeat",
        "Cut & Stack",
        "Sequential"
    )
}
