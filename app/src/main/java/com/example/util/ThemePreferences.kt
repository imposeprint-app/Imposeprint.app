package com.example.util

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import com.example.model.BackgroundInfographicConfig
import com.example.model.BackgroundInfographicImageFit
import com.example.model.BackgroundInfographicScope
import com.example.model.BackgroundInfographicStyle
import com.example.ui.theme.ContrastEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Full 13-token semantic appearance for a single polarity (Light OR Dark) of any built-in or custom palette.
 */
@Immutable
data class PaletteAppearanceColors(
    val primary: Long = 0xFF0369A1,
    val secondary: Long = 0xFF0D9488,
    val tertiary: Long = 0xFF6366F1,
    val iconAccent: Long = 0xFF0284C7,
    val background: Long = 0xFFF0F7FF,
    val surface: Long = 0xFFFFFFFF,
    val surfaceVariant: Long = 0xFFE0F2FE,
    val cardContainer: Long = 0xFFF8FAFC,
    val buttonContainer: Long = 0xFFFFFFFF,
    val textPrimary: Long = 0xFF090D16,
    val textSecondary: Long = 0xFF334155,
    val borderOutline: Long = 0xFF64748B,
    val borderSubtle: Long = 0xFFCBD5E1
) {
    fun toCustomThemeConfig(isDark: Boolean): CustomThemeConfig = CustomThemeConfig(
        primary = primary,
        secondary = secondary,
        tertiary = tertiary,
        background = background,
        surface = surface,
        surfaceVariant = surfaceVariant,
        buttonContainer = buttonContainer,
        cardContainer = cardContainer,
        iconAccent = iconAccent,
        isDark = isDark
    )

    fun withWcagAutoFixed(isDark: Boolean): PaletteAppearanceColors {
        val safePrimary = ContrastEngine.adaptColorForContrastArgb(
            primary,
            surface,
            ContrastEngine.WCAG_UI_COMPONENT_AA
        )
        val safeSecondary = ContrastEngine.adaptColorForContrastArgb(
            secondary,
            surface,
            ContrastEngine.WCAG_UI_COMPONENT_AA
        )
        val safeTertiary = ContrastEngine.adaptColorForContrastArgb(
            tertiary,
            surface,
            ContrastEngine.WCAG_UI_COMPONENT_AA
        )
        val safeIcon = ContrastEngine.adaptColorForContrastArgb(
            iconAccent,
            surface,
            ContrastEngine.WCAG_UI_COMPONENT_AA
        )
        // Text primary must clear >= 4.5:1 against BOTH background and cardContainer
        var fixedTextPrimary = ContrastEngine.bestContrastingInkArgb(
            bgArgb = background,
            preferredArgb = textPrimary,
            minRatio = ContrastEngine.WCAG_NORMAL_TEXT_AA
        )
        if (ContrastEngine.wcagContrastRatio(fixedTextPrimary, cardContainer) < ContrastEngine.WCAG_NORMAL_TEXT_AA) {
            fixedTextPrimary = ContrastEngine.bestContrastingInkArgb(
                bgArgb = cardContainer,
                preferredArgb = fixedTextPrimary,
                minRatio = ContrastEngine.WCAG_NORMAL_TEXT_AA
            )
            // If bg and card have opposite extremes, use pure high-contrast ink or nudge card toward bg
            if (ContrastEngine.wcagContrastRatio(fixedTextPrimary, background) < ContrastEngine.WCAG_NORMAL_TEXT_AA) {
                fixedTextPrimary = if (ContrastEngine.isLightSurfaceArgb(background)) {
                    ContrastEngine.DEFAULT_DARK_INK
                } else {
                    ContrastEngine.DEFAULT_LIGHT_INK
                }
            }
        }
        var fixedTextSecondary = ContrastEngine.resolveSecondaryTextArgb(
            bgArgb = background,
            primaryInkArgb = fixedTextPrimary,
            preferredSecondaryArgb = textSecondary,
            minRatio = ContrastEngine.WCAG_NORMAL_TEXT_AA
        )
        if (ContrastEngine.wcagContrastRatio(fixedTextSecondary, cardContainer) < ContrastEngine.WCAG_NORMAL_TEXT_AA) {
            fixedTextSecondary = ContrastEngine.resolveSecondaryTextArgb(
                bgArgb = cardContainer,
                primaryInkArgb = fixedTextPrimary,
                preferredSecondaryArgb = fixedTextSecondary,
                minRatio = ContrastEngine.WCAG_NORMAL_TEXT_AA
            )
        }
        val fixedOutline = ContrastEngine.resolveBorderOutlineArgb(surface, safePrimary, strong = true)
        val fixedSubtleBorder = ContrastEngine.resolveBorderOutlineArgb(surface, safePrimary, strong = false)
        return copy(
            primary = safePrimary,
            secondary = safeSecondary,
            tertiary = safeTertiary,
            iconAccent = safeIcon,
            textPrimary = fixedTextPrimary,
            textSecondary = fixedTextSecondary,
            borderOutline = fixedOutline,
            borderSubtle = fixedSubtleBorder
        )
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("primary", primary)
        put("secondary", secondary)
        put("tertiary", tertiary)
        put("iconAccent", iconAccent)
        put("background", background)
        put("surface", surface)
        put("surfaceVariant", surfaceVariant)
        put("cardContainer", cardContainer)
        put("buttonContainer", buttonContainer)
        put("textPrimary", textPrimary)
        put("textSecondary", textSecondary)
        put("borderOutline", borderOutline)
        put("borderSubtle", borderSubtle)
    }

    companion object {
        val DEFAULT_LIGHT = PaletteAppearanceColors()
        val DEFAULT_DARK = PaletteAppearanceColors(
            primary = 0xFF38BDF8,
            secondary = 0xFF2DD4BF,
            tertiary = 0xFFA78BFA,
            iconAccent = 0xFF38BDF8,
            background = 0xFF070D18,
            surface = 0xFF0E1726,
            surfaceVariant = 0xFF1E293B,
            cardContainer = 0xFF111C2F,
            buttonContainer = 0xFF18243A,
            textPrimary = 0xFFF8FAFC,
            textSecondary = 0xFFCBD5E1,
            borderOutline = 0xFF38BDF8,
            borderSubtle = 0xFF334155
        )

        fun fromJson(obj: JSONObject?, fallback: PaletteAppearanceColors = DEFAULT_LIGHT): PaletteAppearanceColors {
            if (obj == null) return fallback
            return PaletteAppearanceColors(
                primary = obj.optLong("primary", fallback.primary),
                secondary = obj.optLong("secondary", fallback.secondary),
                tertiary = obj.optLong("tertiary", fallback.tertiary),
                iconAccent = obj.optLong("iconAccent", fallback.iconAccent),
                background = obj.optLong("background", fallback.background),
                surface = obj.optLong("surface", fallback.surface),
                surfaceVariant = obj.optLong("surfaceVariant", fallback.surfaceVariant),
                cardContainer = obj.optLong("cardContainer", fallback.cardContainer),
                buttonContainer = obj.optLong("buttonContainer", fallback.buttonContainer),
                textPrimary = obj.optLong("textPrimary", fallback.textPrimary),
                textSecondary = obj.optLong("textSecondary", fallback.textSecondary),
                borderOutline = obj.optLong("borderOutline", fallback.borderOutline),
                borderSubtle = obj.optLong("borderSubtle", fallback.borderSubtle)
            )
        }
    }
}

@Immutable
data class BuiltInPaletteOverride(
    val themeId: String,
    val light: PaletteAppearanceColors? = null,
    val dark: PaletteAppearanceColors? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("themeId", themeId)
        light?.let { put("light", it.toJson()) }
        dark?.let { put("dark", it.toJson()) }
    }

    companion object {
        fun fromJson(obj: JSONObject?): BuiltInPaletteOverride? {
            if (obj == null) return null
            val themeId = obj.optString("themeId", "").trim()
            if (themeId.isBlank()) return null
            val light = obj.optJSONObject("light")?.let { PaletteAppearanceColors.fromJson(it, PaletteAppearanceColors.DEFAULT_LIGHT) }
            val dark = obj.optJSONObject("dark")?.let { PaletteAppearanceColors.fromJson(it, PaletteAppearanceColors.DEFAULT_DARK) }
            if (light == null && dark == null) return null
            return BuiltInPaletteOverride(themeId = themeId, light = light, dark = dark)
        }
    }
}

@Immutable
data class CustomPalettePreset(
    val id: String,
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val light: PaletteAppearanceColors = PaletteAppearanceColors.DEFAULT_LIGHT,
    val dark: PaletteAppearanceColors = PaletteAppearanceColors.DEFAULT_DARK
) {
    fun appearanceFor(isDark: Boolean): PaletteAppearanceColors = if (isDark) dark else light

    fun withAppearance(isDark: Boolean, appearance: PaletteAppearanceColors): CustomPalettePreset =
        if (isDark) copy(dark = appearance) else copy(light = appearance)

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("createdAtMs", createdAtMs)
        put("light", light.toJson())
        put("dark", dark.toJson())
    }

    companion object {
        fun fromJson(obj: JSONObject?): CustomPalettePreset? {
            if (obj == null) return null
            val id = obj.optString("id", "").trim().ifBlank { return null }
            val name = obj.optString("name", "").trim().ifBlank { "Custom Palette" }
            val createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis())
            val light = PaletteAppearanceColors.fromJson(obj.optJSONObject("light"), PaletteAppearanceColors.DEFAULT_LIGHT)
            val dark = PaletteAppearanceColors.fromJson(obj.optJSONObject("dark"), PaletteAppearanceColors.DEFAULT_DARK)
            return CustomPalettePreset(id = id, name = name, createdAtMs = createdAtMs, light = light, dark = dark)
        }
    }
}

@Immutable
data class CustomThemeConfig(
    val primary: Long = 0xFF0369A1,
    val secondary: Long = 0xFF0D9488,
    val tertiary: Long = 0xFF6366F1,
    val background: Long = 0xFFF0F7FF,
    val surface: Long = 0xFFFFFFFF,
    val surfaceVariant: Long = 0xFFE0F2FE,
    val buttonContainer: Long = 0xFFFFFFFF,
    val cardContainer: Long = 0xFFF8FAFC,
    val iconAccent: Long = 0xFF0284C7,
    val isDark: Boolean = false
)

enum class AppThemeMode(val title: String, val subtitle: String, val themeId: String) {
    PURE_WHITE_LIGHT("Full Light (White)", "Crisp #FFFFFF white canvas & vivid icons", "pure_white_light"),
    TONAL_GLOW("Tonal Glow", "Luminous frosted depth & color harmony", "tonal_glow"),
    NORDIC_SLATE("Nordic Slate & Amber", "Scandinavian charcoal, warm amber & frost blue", "nordic_slate"),
    CYBERPUNK_NEON("Cyberpunk Neon 2077", "Electric magenta & acid yellow", "cyberpunk_neon"),
    TOKYO_MIDNIGHT("Tokyo Midnight Rain", "Electric violet & neon cyan", "tokyo_midnight"),
    ARTISAN_RISO("Artisan Risograph", "Coral pink, mint teal & gold", "artisan_riso"),
    SWISS_EDITORIAL("Swiss Editorial", "High-contrast monochrome & orange", "swiss_editorial"),
    EMERALD_FOREST("Emerald Forest", "Deep pine green & golden sage", "emerald_forest"),
    SUNSET_CANYON("Sunset Canyon", "Warm terracotta, gold & crimson", "sunset_canyon"),
    COSMIC_NEBULA("Cosmic Astral Nebula", "Celestial purple & starlight cyan", "cosmic_nebula"),
    TACTILE_PAPER_CRAFT("Tactile Paper Craft", "Warm kraft paper & terracotta tones", "tactile_paper_craft"),
    MONOCHROME_PREPRESS("Prepress Monochrome", "Precision black & white with safety yellow", "monochrome_prepress"),
    CUSTOM("Custom Theme Studio", "Custom colors for every area of the app", "custom");

    companion object {
        val LIQUID_OS: AppThemeMode get() = TONAL_GLOW
    }
}

class ThemePreferences(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences("app_theme_prefs", Context.MODE_PRIVATE)

    private val _dynamicThemeEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_DYNAMIC_THEME, true)
    )
    val dynamicThemeEnabled: StateFlow<Boolean> = _dynamicThemeEnabled

    private val _themeMode = MutableStateFlow(
        loadThemeMode()
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode

    private val _selectedThemeId = MutableStateFlow(
        loadSelectedThemeId()
    )
    val selectedThemeId: StateFlow<String> = _selectedThemeId

    private val _brightnessOverride = MutableStateFlow(
        prefs.getString(KEY_BRIGHTNESS_OVERRIDE, "system") ?: "system"
    )
    val brightnessOverride: StateFlow<String> = _brightnessOverride

    private val _materialBlurEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_MATERIAL_BLUR_ENABLED, true)
    )
    val materialBlurEnabled: StateFlow<Boolean> = _materialBlurEnabled

    private val _materialBlurRadius = MutableStateFlow(
        UserPreferencesManager.sanitizeFiniteFloat(
            prefs.getFloat(KEY_MATERIAL_BLUR_RADIUS, 28f).toDouble(),
            28f,
            8f,
            48f
        )
    )
    val materialBlurRadius: StateFlow<Float> = _materialBlurRadius

    private val _materialBlurTintAlpha = MutableStateFlow(
        UserPreferencesManager.sanitizeFiniteFloat(
            prefs.getFloat(KEY_MATERIAL_BLUR_TINT_ALPHA, 0.58f).toDouble(),
            0.58f,
            0.20f,
            0.90f
        )
    )
    val materialBlurTintAlpha: StateFlow<Float> = _materialBlurTintAlpha

    private val _customThemeConfig = MutableStateFlow(
        loadCustomThemeConfig()
    )
    val customThemeConfig: StateFlow<CustomThemeConfig> = _customThemeConfig

    private val _builtInPaletteOverrides = MutableStateFlow(
        loadBuiltInPaletteOverrides()
    )
    val builtInPaletteOverrides: StateFlow<Map<String, BuiltInPaletteOverride>> = _builtInPaletteOverrides

    private val _customPalettes = MutableStateFlow(
        loadCustomPalettes()
    )
    val customPalettes: StateFlow<List<CustomPalettePreset>> = _customPalettes

    private val _activeCustomPaletteId = MutableStateFlow(
        loadActiveCustomPaletteId()
    )
    val activeCustomPaletteId: StateFlow<String?> = _activeCustomPaletteId

    private val _themeRevision = MutableStateFlow(1)
    val themeRevision: StateFlow<Int> = _themeRevision

    init {
        if (!prefs.getBoolean(KEY_V005_DYNAMIC_DEFAULT, false)) {
            prefs.edit()
                .putBoolean(KEY_DYNAMIC_THEME, true)
                .putBoolean(KEY_V005_DYNAMIC_DEFAULT, true)
                .apply()
            _dynamicThemeEnabled.value = true
        }
        // Migrate legacy single CustomThemeConfig into customPalettes if none saved yet
        if (_customPalettes.value.isEmpty() && prefs.contains(KEY_CUSTOM_PRIMARY)) {
            val legacy = _customThemeConfig.value
            val legacyAppearance = PaletteAppearanceColors(
                primary = legacy.primary,
                secondary = legacy.secondary,
                tertiary = legacy.tertiary,
                iconAccent = legacy.iconAccent,
                background = legacy.background,
                surface = legacy.surface,
                surfaceVariant = legacy.surfaceVariant,
                cardContainer = legacy.cardContainer,
                buttonContainer = legacy.buttonContainer,
                textPrimary = if (ContrastEngine.isLightSurfaceArgb(legacy.background)) ContrastEngine.DEFAULT_DARK_INK else ContrastEngine.DEFAULT_LIGHT_INK,
                textSecondary = if (ContrastEngine.isLightSurfaceArgb(legacy.background)) ContrastEngine.DEFAULT_SECONDARY_DARK_INK else ContrastEngine.DEFAULT_SECONDARY_LIGHT_INK,
                borderOutline = ContrastEngine.resolveBorderOutlineArgb(legacy.surface, legacy.primary, strong = true),
                borderSubtle = ContrastEngine.resolveBorderOutlineArgb(legacy.surface, legacy.primary, strong = false)
            )
            val initialPreset = CustomPalettePreset(
                id = "custom_migrated_1",
                name = "My Studio Palette",
                light = if (!legacy.isDark) legacyAppearance else PaletteAppearanceColors.DEFAULT_LIGHT,
                dark = if (legacy.isDark) legacyAppearance else PaletteAppearanceColors.DEFAULT_DARK
            )
            persistCustomPalettes(listOf(initialPreset), initialPreset.id)
        }

        // Migrate removed static Full Dark (Black) preset cleanly to Studio Pro Dark
        val currentMode = prefs.getString(KEY_THEME_MODE, null)
        val currentId = prefs.getString(KEY_THEME_ID, null)
        if (currentMode == "PURE_BLACK_DARK" || currentId.equals("pure_black_dark", ignoreCase = true)) {
            prefs.edit()
                .putString(KEY_THEME_MODE, AppThemeMode.NORDIC_SLATE.name)
                .putString(KEY_THEME_ID, "studio_pro_dark")
                .putString(KEY_BRIGHTNESS_OVERRIDE, "dark")
                .apply()
            _themeMode.value = AppThemeMode.NORDIC_SLATE
            _selectedThemeId.value = "studio_pro_dark"
            _brightnessOverride.value = "dark"
        } else if (!prefs.getBoolean(KEY_USER_EXPLICITLY_CHOSE_THEME, false)) {
            if (currentMode == null || currentMode == "TACTILE_PAPER_CRAFT" || currentId == "tactile_paper_craft" || currentMode == "LIQUID_OS") {
                prefs.edit()
                    .putString(KEY_THEME_MODE, AppThemeMode.TONAL_GLOW.name)
                    .putString(KEY_THEME_ID, AppThemeMode.TONAL_GLOW.themeId)
                    .apply()
                _themeMode.value = AppThemeMode.TONAL_GLOW
                _selectedThemeId.value = AppThemeMode.TONAL_GLOW.themeId
            }
        }
    }

    private fun loadThemeMode(): AppThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, AppThemeMode.TONAL_GLOW.name)
        val mode = when (saved) {
            "LIQUID_OS", "TONAL_GLOW" -> AppThemeMode.TONAL_GLOW
            "PURE_BLACK_DARK" -> AppThemeMode.NORDIC_SLATE
            else -> try {
                AppThemeMode.valueOf(saved ?: AppThemeMode.TONAL_GLOW.name)
            } catch (_: Exception) {
                AppThemeMode.TONAL_GLOW
            }
        }
        val hasExplicitChoice = prefs.getBoolean(KEY_USER_EXPLICITLY_CHOSE_THEME, false)
        return if (!hasExplicitChoice && mode == AppThemeMode.TACTILE_PAPER_CRAFT) {
            AppThemeMode.TONAL_GLOW
        } else {
            mode
        }
    }

    private fun loadSelectedThemeId(): String {
        val saved = prefs.getString(KEY_THEME_ID, AppThemeMode.TONAL_GLOW.themeId)
        if (saved == "liquid_os") return AppThemeMode.TONAL_GLOW.themeId
        if (saved.equals("pure_black_dark", ignoreCase = true)) return "studio_pro_dark"
        val hasExplicitChoice = prefs.getBoolean(KEY_USER_EXPLICITLY_CHOSE_THEME, false)
        return if (!hasExplicitChoice && (saved == null || saved == "tactile_paper_craft")) {
            AppThemeMode.TONAL_GLOW.themeId
        } else {
            saved ?: AppThemeMode.TONAL_GLOW.themeId
        }
    }

    private fun loadCustomThemeConfig(): CustomThemeConfig {
        val isDark = prefs.getBoolean(KEY_CUSTOM_IS_DARK, false)
        val defaultBg = if (isDark) 0xFF070D18 else 0xFFF0F7FF
        val defaultSurf = if (isDark) 0xFF0E1726 else 0xFFFFFFFF
        val defaultSurfVar = if (isDark) 0xFF1E293B else 0xFFE0F2FE
        val defaultBtn = if (isDark) 0xFF0F172A else 0xFFFFFFFF
        val defaultCard = if (isDark) 0xFF0E1726 else 0xFFF8FAFC
        val primary = prefs.getLong(KEY_CUSTOM_PRIMARY, 0xFF0369A1)
        return CustomThemeConfig(
            primary = primary,
            secondary = prefs.getLong(KEY_CUSTOM_SECONDARY, 0xFF0D9488),
            tertiary = prefs.getLong(KEY_CUSTOM_TERTIARY, 0xFF6366F1),
            background = prefs.getLong(KEY_CUSTOM_BACKGROUND, defaultBg),
            surface = prefs.getLong(KEY_CUSTOM_SURFACE, defaultSurf),
            surfaceVariant = prefs.getLong(KEY_CUSTOM_SURFACE_VARIANT, defaultSurfVar),
            buttonContainer = prefs.getLong(KEY_CUSTOM_BUTTON_CONTAINER, defaultBtn),
            cardContainer = prefs.getLong(KEY_CUSTOM_CARD_CONTAINER, defaultCard),
            iconAccent = prefs.getLong(KEY_CUSTOM_ICON_ACCENT, primary),
            isDark = isDark
        )
    }

    private fun loadBuiltInPaletteOverrides(): Map<String, BuiltInPaletteOverride> {
        val raw = prefs.getString(KEY_BUILT_IN_PALETTE_OVERRIDES_JSON, null) ?: return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val result = LinkedHashMap<String, BuiltInPaletteOverride>()
            for (i in 0 until arr.length()) {
                val item = BuiltInPaletteOverride.fromJson(arr.optJSONObject(i)) ?: continue
                result[item.themeId] = item
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun loadCustomPalettes(): List<CustomPalettePreset> {
        val raw = prefs.getString(KEY_CUSTOM_PALETTES_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = mutableListOf<CustomPalettePreset>()
            for (i in 0 until arr.length()) {
                CustomPalettePreset.fromJson(arr.optJSONObject(i))?.let { result.add(it) }
            }
            result
        }.getOrDefault(emptyList())
    }

    private fun loadActiveCustomPaletteId(): String? {
        val saved = prefs.getString(KEY_ACTIVE_CUSTOM_PALETTE_ID, null)?.takeIf { it.isNotBlank() }
        val list = _customPalettes.value
        return when {
            saved != null && list.any { it.id == saved } -> saved
            list.isNotEmpty() -> list.first().id
            else -> null
        }
    }

    private fun persistBuiltInPaletteOverrides(map: Map<String, BuiltInPaletteOverride>) {
        val arr = JSONArray()
        map.values.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_BUILT_IN_PALETTE_OVERRIDES_JSON, arr.toString()).apply()
        _builtInPaletteOverrides.value = map
        _themeRevision.value = _themeRevision.value + 1
    }

    private fun persistCustomPalettes(list: List<CustomPalettePreset>, activeId: String?) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        val resolvedActive = activeId?.takeIf { id -> list.any { it.id == id } } ?: list.firstOrNull()?.id
        prefs.edit()
            .putString(KEY_CUSTOM_PALETTES_JSON, arr.toString())
            .putString(KEY_ACTIVE_CUSTOM_PALETTE_ID, resolvedActive ?: "")
            .apply()
        _customPalettes.value = list
        _activeCustomPaletteId.value = resolvedActive
        _themeRevision.value = _themeRevision.value + 1
    }

    fun updateBuiltInPaletteAppearance(
        themeId: String,
        isDark: Boolean,
        appearance: PaletteAppearanceColors
    ) {
        val normalizedId = themeId.lowercase()
        val currentMap = _builtInPaletteOverrides.value.toMutableMap()
        val existing = currentMap[normalizedId] ?: BuiltInPaletteOverride(themeId = normalizedId)
        val updated = if (isDark) existing.copy(dark = appearance) else existing.copy(light = appearance)
        currentMap[normalizedId] = updated
        persistBuiltInPaletteOverrides(currentMap)
    }

    fun resetBuiltInPaletteAppearance(themeId: String, isDark: Boolean? = null) {
        val normalizedId = themeId.lowercase()
        val currentMap = _builtInPaletteOverrides.value.toMutableMap()
        val existing = currentMap[normalizedId] ?: return
        if (isDark == null) {
            currentMap.remove(normalizedId)
        } else {
            val next = if (isDark) existing.copy(dark = null) else existing.copy(light = null)
            if (next.light == null && next.dark == null) {
                currentMap.remove(normalizedId)
            } else {
                currentMap[normalizedId] = next
            }
        }
        persistBuiltInPaletteOverrides(currentMap)
    }

    fun createCustomPalette(
        name: String,
        light: PaletteAppearanceColors = PaletteAppearanceColors.DEFAULT_LIGHT,
        dark: PaletteAppearanceColors = PaletteAppearanceColors.DEFAULT_DARK,
        selectImmediately: Boolean = true
    ): CustomPalettePreset {
        val preset = CustomPalettePreset(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "Custom Palette ${_customPalettes.value.size + 1}" },
            createdAtMs = System.currentTimeMillis(),
            light = light,
            dark = dark
        )
        val nextList = _customPalettes.value + preset
        persistCustomPalettes(nextList, if (selectImmediately) preset.id else _activeCustomPaletteId.value)
        if (selectImmediately) {
            selectCustomPalette(preset.id)
        }
        return preset
    }

    fun updateCustomPaletteAppearance(
        id: String,
        isDark: Boolean,
        appearance: PaletteAppearanceColors
    ) {
        val nextList = _customPalettes.value.map { preset ->
            if (preset.id == id) preset.withAppearance(isDark, appearance) else preset
        }
        persistCustomPalettes(nextList, _activeCustomPaletteId.value)
        if (_activeCustomPaletteId.value == id) {
            val nextLegacy = appearance.toCustomThemeConfig(isDark)
            _customThemeConfig.value = nextLegacy
            prefs.edit()
                .putLong(KEY_CUSTOM_PRIMARY, nextLegacy.primary)
                .putLong(KEY_CUSTOM_SECONDARY, nextLegacy.secondary)
                .putLong(KEY_CUSTOM_TERTIARY, nextLegacy.tertiary)
                .putLong(KEY_CUSTOM_BACKGROUND, nextLegacy.background)
                .putLong(KEY_CUSTOM_SURFACE, nextLegacy.surface)
                .putLong(KEY_CUSTOM_SURFACE_VARIANT, nextLegacy.surfaceVariant)
                .putLong(KEY_CUSTOM_BUTTON_CONTAINER, nextLegacy.buttonContainer)
                .putLong(KEY_CUSTOM_CARD_CONTAINER, nextLegacy.cardContainer)
                .putLong(KEY_CUSTOM_ICON_ACCENT, nextLegacy.iconAccent)
                .putBoolean(KEY_CUSTOM_IS_DARK, nextLegacy.isDark)
                .apply()
        }
    }

    fun renameCustomPalette(id: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        val nextList = _customPalettes.value.map { preset ->
            if (preset.id == id) preset.copy(name = trimmed) else preset
        }
        persistCustomPalettes(nextList, _activeCustomPaletteId.value)
    }

    fun duplicateCustomPalette(id: String): CustomPalettePreset? {
        val src = _customPalettes.value.find { it.id == id } ?: return null
        return createCustomPalette(
            name = "${src.name} Copy",
            light = src.light,
            dark = src.dark,
            selectImmediately = true
        )
    }

    fun deleteCustomPalette(id: String) {
        val remaining = _customPalettes.value.filterNot { it.id == id }
        val nextActive = if (_activeCustomPaletteId.value == id) remaining.firstOrNull()?.id else _activeCustomPaletteId.value
        persistCustomPalettes(remaining, nextActive)
        if (remaining.isEmpty() && _selectedThemeId.value.startsWith("custom", ignoreCase = true)) {
            setThemeId(AppThemeMode.TONAL_GLOW.themeId)
        }
    }

    fun selectCustomPalette(id: String) {
        val found = _customPalettes.value.find { it.id == id } ?: return
        val useDark = _brightnessOverride.value.equals("dark", ignoreCase = true)
        val appearance = found.appearanceFor(useDark)
        val legacy = appearance.toCustomThemeConfig(useDark)
        prefs.edit()
            .putString(KEY_ACTIVE_CUSTOM_PALETTE_ID, found.id)
            .putString(KEY_THEME_MODE, AppThemeMode.CUSTOM.name)
            .putString(KEY_THEME_ID, "custom:${found.id}")
            .putBoolean(KEY_DYNAMIC_THEME, false)
            .putBoolean(KEY_USER_EXPLICITLY_CHOSE_THEME, true)
            .apply()
        _activeCustomPaletteId.value = found.id
        _customThemeConfig.value = legacy
        _themeMode.value = AppThemeMode.CUSTOM
        _selectedThemeId.value = "custom:${found.id}"
        _dynamicThemeEnabled.value = false
        _themeRevision.value = _themeRevision.value + 1
    }

    fun setBrightnessOverride(mode: String) {
        val normalized = when (mode.lowercase()) {
            "dark" -> "dark"
            "light" -> "light"
            else -> "system"
        }
        prefs.edit().putString(KEY_BRIGHTNESS_OVERRIDE, normalized).apply()
        _brightnessOverride.value = normalized
        _themeRevision.value = _themeRevision.value + 1
    }

    fun setMaterialBlurEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MATERIAL_BLUR_ENABLED, enabled).apply()
        _materialBlurEnabled.value = enabled
    }

    fun setMaterialBlurRadius(radiusDp: Float) {
        val clamped = UserPreferencesManager.sanitizeFiniteFloat(radiusDp.toDouble(), 28f, 8f, 48f)
        prefs.edit().putFloat(KEY_MATERIAL_BLUR_RADIUS, clamped).apply()
        _materialBlurRadius.value = clamped
    }

    fun setMaterialBlurTintAlpha(alpha: Float) {
        val clamped = UserPreferencesManager.sanitizeFiniteFloat(alpha.toDouble(), 0.58f, 0.20f, 0.90f)
        prefs.edit().putFloat(KEY_MATERIAL_BLUR_TINT_ALPHA, clamped).apply()
        _materialBlurTintAlpha.value = clamped
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit()
            .putString(KEY_THEME_MODE, mode.name)
            .putString(KEY_THEME_ID, mode.themeId)
            .putBoolean(KEY_DYNAMIC_THEME, false)
            .putBoolean(KEY_USER_EXPLICITLY_CHOSE_THEME, true)
            .apply()
        _themeMode.value = mode
        _selectedThemeId.value = mode.themeId
        _dynamicThemeEnabled.value = false
        _themeRevision.value = _themeRevision.value + 1
    }

    fun setThemeId(themeId: String) {
        if (themeId.startsWith("custom:", ignoreCase = true)) {
            val targetId = themeId.substringAfter("custom:")
            if (_customPalettes.value.any { it.id == targetId }) {
                selectCustomPalette(targetId)
                return
            }
        }
        val normalizedId = when {
            themeId.equals("liquid_os", ignoreCase = true) -> AppThemeMode.TONAL_GLOW.themeId
            themeId.equals("pure_black_dark", ignoreCase = true) -> "studio_pro_dark"
            else -> themeId
        }
        val isMaterialExpressive = normalizedId.equals("material_expressive", ignoreCase = true)
        val matchingMode = AppThemeMode.entries.find { it.themeId.equals(normalizedId, ignoreCase = true) }
        val editor = prefs.edit()
            .putString(KEY_THEME_ID, normalizedId)
            .putBoolean(KEY_DYNAMIC_THEME, isMaterialExpressive)
            .putBoolean(KEY_USER_EXPLICITLY_CHOSE_THEME, true)
        if (matchingMode != null) {
            editor.putString(KEY_THEME_MODE, matchingMode.name)
            _themeMode.value = matchingMode
        }
        editor.apply()
        _selectedThemeId.value = normalizedId
        _dynamicThemeEnabled.value = isMaterialExpressive
        _themeRevision.value = _themeRevision.value + 1
    }

    fun setCustomThemeConfig(config: CustomThemeConfig) {
        prefs.edit()
            .putLong(KEY_CUSTOM_PRIMARY, config.primary)
            .putLong(KEY_CUSTOM_SECONDARY, config.secondary)
            .putLong(KEY_CUSTOM_TERTIARY, config.tertiary)
            .putLong(KEY_CUSTOM_BACKGROUND, config.background)
            .putLong(KEY_CUSTOM_SURFACE, config.surface)
            .putLong(KEY_CUSTOM_SURFACE_VARIANT, config.surfaceVariant)
            .putLong(KEY_CUSTOM_BUTTON_CONTAINER, config.buttonContainer)
            .putLong(KEY_CUSTOM_CARD_CONTAINER, config.cardContainer)
            .putLong(KEY_CUSTOM_ICON_ACCENT, config.iconAccent)
            .putBoolean(KEY_CUSTOM_IS_DARK, config.isDark)
            .putString(KEY_THEME_MODE, AppThemeMode.CUSTOM.name)
            .putString(KEY_THEME_ID, AppThemeMode.CUSTOM.themeId)
            .putBoolean(KEY_DYNAMIC_THEME, false)
            .putBoolean(KEY_USER_EXPLICITLY_CHOSE_THEME, true)
            .apply()
        _customThemeConfig.value = config
        _themeMode.value = AppThemeMode.CUSTOM
        _selectedThemeId.value = AppThemeMode.CUSTOM.themeId
        _dynamicThemeEnabled.value = false
        _themeRevision.value = _themeRevision.value + 1
    }

    fun setDynamicThemeEnabled(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_DYNAMIC_THEME, enabled)
            .putBoolean(KEY_V005_DYNAMIC_DEFAULT, true)
            .apply()
        _dynamicThemeEnabled.value = enabled
        _themeRevision.value = _themeRevision.value + 1
    }

    private val _liquidGlowPreset = MutableStateFlow(
        prefs.getString(KEY_LIQUID_GLOW_PRESET, "liquid_glass") ?: "liquid_glass"
    )
    val liquidGlowPreset: StateFlow<String> = _liquidGlowPreset

    fun setLiquidGlowPreset(preset: String) {
        prefs.edit().putString(KEY_LIQUID_GLOW_PRESET, preset).apply()
        _liquidGlowPreset.value = preset
    }

    private val _liquidGlowIntensity = MutableStateFlow(
        UserPreferencesManager.sanitizeFiniteFloat(prefs.getFloat(KEY_LIQUID_GLOW_INTENSITY, 0.75f).toDouble(), 0.75f, 0.1f, 1.0f)
    )
    val liquidGlowIntensity: StateFlow<Float> = _liquidGlowIntensity

    fun setLiquidGlowIntensity(intensity: Float) {
        val clamped = UserPreferencesManager.sanitizeFiniteFloat(intensity.toDouble(), 0.75f, 0.1f, 1.0f)
        prefs.edit().putFloat(KEY_LIQUID_GLOW_INTENSITY, clamped).apply()
        _liquidGlowIntensity.value = clamped
    }

    private val _liquidParallaxIntensity = MutableStateFlow(
        UserPreferencesManager.sanitizeFiniteFloat(prefs.getFloat(KEY_LIQUID_PARALLAX_INTENSITY, 1.0f).toDouble(), 1.0f, 0.0f, 1.5f)
    )
    val liquidParallaxIntensity: StateFlow<Float> = _liquidParallaxIntensity

    fun setLiquidParallaxIntensity(intensity: Float) {
        val clamped = UserPreferencesManager.sanitizeFiniteFloat(intensity.toDouble(), 1.0f, 0.0f, 1.5f)
        prefs.edit().putFloat(KEY_LIQUID_PARALLAX_INTENSITY, clamped).apply()
        _liquidParallaxIntensity.value = clamped
    }

    private val _liquidBlurRadius = MutableStateFlow(
        UserPreferencesManager.sanitizeFiniteFloat(prefs.getFloat(KEY_LIQUID_BLUR_RADIUS, 75f).toDouble(), 75f, 15f, 150f)
    )
    val liquidBlurRadius: StateFlow<Float> = _liquidBlurRadius

    fun setLiquidBlurRadius(radius: Float) {
        val clamped = UserPreferencesManager.sanitizeFiniteFloat(radius.toDouble(), 75f, 15f, 150f)
        prefs.edit().putFloat(KEY_LIQUID_BLUR_RADIUS, clamped).apply()
        _liquidBlurRadius.value = clamped
    }

    private val _liquidGlassOpacity = MutableStateFlow(
        UserPreferencesManager.sanitizeFiniteFloat(prefs.getFloat(KEY_LIQUID_GLASS_OPACITY, 0.32f).toDouble(), 0.32f, 0.08f, 0.85f)
    )
    val liquidGlassOpacity: StateFlow<Float> = _liquidGlassOpacity

    fun setLiquidGlassOpacity(opacity: Float) {
        val clamped = UserPreferencesManager.sanitizeFiniteFloat(opacity.toDouble(), 0.32f, 0.08f, 0.85f)
        prefs.edit().putFloat(KEY_LIQUID_GLASS_OPACITY, clamped).apply()
        _liquidGlassOpacity.value = clamped
    }

    private val _liquidGlowIsDynamic = MutableStateFlow(
        prefs.getBoolean(KEY_LIQUID_GLOW_IS_DYNAMIC, true)
    )
    val liquidGlowIsDynamic: StateFlow<Boolean> = _liquidGlowIsDynamic

    fun setLiquidGlowIsDynamic(isDynamic: Boolean) {
        prefs.edit().putBoolean(KEY_LIQUID_GLOW_IS_DYNAMIC, isDynamic).apply()
        _liquidGlowIsDynamic.value = isDynamic
    }

    private val _backgroundInfographicConfig = MutableStateFlow(
        loadBackgroundInfographicConfig()
    )
    val backgroundInfographicConfig: StateFlow<BackgroundInfographicConfig> = _backgroundInfographicConfig

    private fun loadBackgroundInfographicConfig(): BackgroundInfographicConfig {
        val rawBg = prefs.getLong(KEY_BG_INFOGRAPHIC_TONAL_GLOW_BG_COLOR, -1L)
        return BackgroundInfographicConfig(
            style = BackgroundInfographicStyle.fromId(
                prefs.getString(KEY_BG_INFOGRAPHIC_STYLE, BackgroundInfographicStyle.NONE.id)
            ),
            scope = BackgroundInfographicScope.fromId(
                prefs.getString(KEY_BG_INFOGRAPHIC_SCOPE, BackgroundInfographicScope.BOTH.id)
            ),
            opacity = UserPreferencesManager.sanitizeFiniteFloat(
                prefs.getFloat(KEY_BG_INFOGRAPHIC_OPACITY, BackgroundInfographicConfig.DEFAULT_OPACITY).toDouble(),
                BackgroundInfographicConfig.DEFAULT_OPACITY,
                BackgroundInfographicConfig.MIN_OPACITY,
                BackgroundInfographicConfig.MAX_OPACITY
            ),
            scale = UserPreferencesManager.sanitizeFiniteFloat(
                prefs.getFloat(KEY_BG_INFOGRAPHIC_SCALE, BackgroundInfographicConfig.DEFAULT_SCALE).toDouble(),
                BackgroundInfographicConfig.DEFAULT_SCALE,
                BackgroundInfographicConfig.MIN_SCALE,
                BackgroundInfographicConfig.MAX_SCALE
            ),
            tintWithTheme = prefs.getBoolean(KEY_BG_INFOGRAPHIC_TINT, true),
            customImagePath = prefs.getString(KEY_BG_INFOGRAPHIC_CUSTOM_PATH, null)?.takeIf { it.isNotBlank() },
            imageFit = BackgroundInfographicImageFit.fromId(
                prefs.getString(KEY_BG_INFOGRAPHIC_IMAGE_FIT, BackgroundInfographicImageFit.COVER.id)
            ),
            animateMotion = prefs.getBoolean(KEY_BG_INFOGRAPHIC_ANIMATE_MOTION, true),
            tonalGlowEnabled = prefs.getBoolean(KEY_BG_INFOGRAPHIC_TONAL_GLOW_ENABLED, false),
            tonalGlowBackgroundColor = if (rawBg == -1L) null else rawBg,
            tonalGlowColor = prefs.getLong(
                KEY_BG_INFOGRAPHIC_TONAL_GLOW_COLOR,
                BackgroundInfographicConfig.DEFAULT_TONAL_GLOW_COLOR
            ),
            tonalGlowIntensity = UserPreferencesManager.sanitizeFiniteFloat(
                prefs.getFloat(
                    KEY_BG_INFOGRAPHIC_TONAL_GLOW_INTENSITY,
                    BackgroundInfographicConfig.DEFAULT_TONAL_GLOW_INTENSITY
                ).toDouble(),
                BackgroundInfographicConfig.DEFAULT_TONAL_GLOW_INTENSITY,
                BackgroundInfographicConfig.MIN_TONAL_GLOW_INTENSITY,
                BackgroundInfographicConfig.MAX_TONAL_GLOW_INTENSITY
            )
        ).sanitized()
    }

    fun setBackgroundInfographicConfig(config: BackgroundInfographicConfig) {
        val clean = config.sanitized()
        prefs.edit()
            .putString(KEY_BG_INFOGRAPHIC_STYLE, clean.style.id)
            .putString(KEY_BG_INFOGRAPHIC_SCOPE, clean.scope.id)
            .putFloat(KEY_BG_INFOGRAPHIC_OPACITY, clean.opacity)
            .putFloat(KEY_BG_INFOGRAPHIC_SCALE, clean.scale)
            .putBoolean(KEY_BG_INFOGRAPHIC_TINT, clean.tintWithTheme)
            .putString(KEY_BG_INFOGRAPHIC_CUSTOM_PATH, clean.customImagePath ?: "")
            .putString(KEY_BG_INFOGRAPHIC_IMAGE_FIT, clean.imageFit.id)
            .putBoolean(KEY_BG_INFOGRAPHIC_ANIMATE_MOTION, clean.animateMotion)
            .putBoolean(KEY_BG_INFOGRAPHIC_TONAL_GLOW_ENABLED, clean.tonalGlowEnabled)
            .putLong(KEY_BG_INFOGRAPHIC_TONAL_GLOW_BG_COLOR, clean.tonalGlowBackgroundColor ?: -1L)
            .putLong(KEY_BG_INFOGRAPHIC_TONAL_GLOW_COLOR, clean.tonalGlowColor)
            .putFloat(KEY_BG_INFOGRAPHIC_TONAL_GLOW_INTENSITY, clean.tonalGlowIntensity)
            .apply()
        _backgroundInfographicConfig.value = clean
        _themeRevision.value = _themeRevision.value + 1
    }

    fun exportToJson(): JSONObject {
        val overridesArr = JSONArray().apply {
            _builtInPaletteOverrides.value.values.forEach { put(it.toJson()) }
        }
        val customPalettesArr = JSONArray().apply {
            _customPalettes.value.forEach { put(it.toJson()) }
        }
        return JSONObject().apply {
            put("dynamicThemeEnabled", _dynamicThemeEnabled.value)
            put("themeMode", _themeMode.value.name)
            put("selectedThemeId", _selectedThemeId.value)
            put("brightnessOverride", _brightnessOverride.value)
            put("materialBlurEnabled", _materialBlurEnabled.value)
            put("materialBlurRadius", _materialBlurRadius.value.toDouble())
            put("materialBlurTintAlpha", _materialBlurTintAlpha.value.toDouble())
            put("liquidGlowPreset", _liquidGlowPreset.value)
            put("liquidGlowIntensity", _liquidGlowIntensity.value.toDouble())
            put("liquidParallaxIntensity", _liquidParallaxIntensity.value.toDouble())
            put("liquidBlurRadius", _liquidBlurRadius.value.toDouble())
            put("liquidGlassOpacity", _liquidGlassOpacity.value.toDouble())
            put("liquidGlowIsDynamic", _liquidGlowIsDynamic.value)
            put("customPrimary", _customThemeConfig.value.primary)
            put("customSecondary", _customThemeConfig.value.secondary)
            put("customTertiary", _customThemeConfig.value.tertiary)
            put("customBackground", _customThemeConfig.value.background)
            put("customSurface", _customThemeConfig.value.surface)
            put("customSurfaceVariant", _customThemeConfig.value.surfaceVariant)
            put("customButtonContainer", _customThemeConfig.value.buttonContainer)
            put("customCardContainer", _customThemeConfig.value.cardContainer)
            put("customIconAccent", _customThemeConfig.value.iconAccent)
            put("customIsDark", _customThemeConfig.value.isDark)
            put("builtInPaletteOverrides", overridesArr)
            put("customPalettes", customPalettesArr)
            put("activeCustomPaletteId", _activeCustomPaletteId.value ?: "")
            put("backgroundInfographic", _backgroundInfographicConfig.value.toJson())
        }
    }

    fun importFromJson(obj: JSONObject) {
        val dyn = obj.optBoolean("dynamicThemeEnabled", _dynamicThemeEnabled.value)
        val rawSelId = obj.optString("selectedThemeId", _selectedThemeId.value)
        val selId = when {
            rawSelId.equals("liquid_os", ignoreCase = true) -> AppThemeMode.TONAL_GLOW.themeId
            rawSelId.equals("pure_black_dark", ignoreCase = true) -> "studio_pro_dark"
            else -> rawSelId.ifBlank { _selectedThemeId.value }
        }
        val modeStr = obj.optString("themeMode", "")
        val mode = when {
            modeStr.equals("LIQUID_OS", ignoreCase = true) -> AppThemeMode.TONAL_GLOW
            modeStr.equals("PURE_BLACK_DARK", ignoreCase = true) -> AppThemeMode.NORDIC_SLATE
            modeStr.isNotBlank() -> try {
                AppThemeMode.valueOf(modeStr)
            } catch (_: Exception) {
                AppThemeMode.entries.find { it.themeId.equals(selId, ignoreCase = true) } ?: _themeMode.value
            }
            else -> AppThemeMode.entries.find { it.themeId.equals(selId, ignoreCase = true) } ?: _themeMode.value
        }
        val rawBright = obj.optString("brightnessOverride", _brightnessOverride.value)
        val bright = when (rawBright.lowercase()) {
            "dark" -> "dark"
            "light" -> "light"
            else -> "system"
        }
        val matBlur = obj.optBoolean("materialBlurEnabled", _materialBlurEnabled.value)
        val matBlurRadius = UserPreferencesManager.sanitizeFiniteFloat(
            obj.optDouble("materialBlurRadius", _materialBlurRadius.value.toDouble()),
            _materialBlurRadius.value,
            8f,
            48f
        )
        val matBlurTintAlpha = UserPreferencesManager.sanitizeFiniteFloat(
            obj.optDouble("materialBlurTintAlpha", _materialBlurTintAlpha.value.toDouble()),
            _materialBlurTintAlpha.value,
            0.20f,
            0.90f
        )
        val preset = obj.optString("liquidGlowPreset", _liquidGlowPreset.value).ifBlank { _liquidGlowPreset.value }
        val intensity = UserPreferencesManager.sanitizeFiniteFloat(
            obj.optDouble("liquidGlowIntensity", _liquidGlowIntensity.value.toDouble()),
            _liquidGlowIntensity.value,
            0.1f,
            1.0f
        )
        val parallax = UserPreferencesManager.sanitizeFiniteFloat(
            obj.optDouble("liquidParallaxIntensity", _liquidParallaxIntensity.value.toDouble()),
            _liquidParallaxIntensity.value,
            0.0f,
            1.5f
        )
        val blur = UserPreferencesManager.sanitizeFiniteFloat(
            obj.optDouble("liquidBlurRadius", _liquidBlurRadius.value.toDouble()),
            _liquidBlurRadius.value,
            15f,
            150f
        )
        val opacity = UserPreferencesManager.sanitizeFiniteFloat(
            obj.optDouble("liquidGlassOpacity", _liquidGlassOpacity.value.toDouble()),
            _liquidGlassOpacity.value,
            0.08f,
            0.85f
        )
        val isDynGlow = obj.optBoolean("liquidGlowIsDynamic", _liquidGlowIsDynamic.value)
        val customCfg = CustomThemeConfig(
            primary = obj.optLong("customPrimary", _customThemeConfig.value.primary),
            secondary = obj.optLong("customSecondary", _customThemeConfig.value.secondary),
            tertiary = obj.optLong("customTertiary", _customThemeConfig.value.tertiary),
            background = obj.optLong("customBackground", _customThemeConfig.value.background),
            surface = obj.optLong("customSurface", _customThemeConfig.value.surface),
            surfaceVariant = obj.optLong("customSurfaceVariant", _customThemeConfig.value.surfaceVariant),
            buttonContainer = obj.optLong("customButtonContainer", _customThemeConfig.value.buttonContainer),
            cardContainer = obj.optLong("customCardContainer", _customThemeConfig.value.cardContainer),
            iconAccent = obj.optLong("customIconAccent", _customThemeConfig.value.iconAccent),
            isDark = obj.optBoolean("customIsDark", _customThemeConfig.value.isDark)
        )

        val importedOverrides = obj.optJSONArray("builtInPaletteOverrides")?.let { arr ->
            val m = LinkedHashMap<String, BuiltInPaletteOverride>()
            for (i in 0 until arr.length()) {
                BuiltInPaletteOverride.fromJson(arr.optJSONObject(i))?.let { m[it.themeId] = it }
            }
            m
        } ?: _builtInPaletteOverrides.value

        val importedCustomPalettes = obj.optJSONArray("customPalettes")?.let { arr ->
            val list = mutableListOf<CustomPalettePreset>()
            for (i in 0 until arr.length()) {
                CustomPalettePreset.fromJson(arr.optJSONObject(i))?.let { list.add(it) }
            }
            list
        } ?: _customPalettes.value

        val importedActiveCustomId = obj.optString("activeCustomPaletteId", "")
            .takeIf { it.isNotBlank() } ?: _activeCustomPaletteId.value

        val bgInfographic = BackgroundInfographicConfig.fromJson(
            obj.optJSONObject("backgroundInfographic"),
            _backgroundInfographicConfig.value
        )

        val overridesJsonArr = JSONArray().apply { importedOverrides.values.forEach { put(it.toJson()) } }
        val customPalettesJsonArr = JSONArray().apply { importedCustomPalettes.forEach { put(it.toJson()) } }

        prefs.edit()
            .putBoolean(KEY_DYNAMIC_THEME, dyn)
            .putString(KEY_THEME_MODE, mode.name)
            .putString(KEY_THEME_ID, selId)
            .putString(KEY_BRIGHTNESS_OVERRIDE, bright)
            .putBoolean(KEY_MATERIAL_BLUR_ENABLED, matBlur)
            .putFloat(KEY_MATERIAL_BLUR_RADIUS, matBlurRadius)
            .putFloat(KEY_MATERIAL_BLUR_TINT_ALPHA, matBlurTintAlpha)
            .putString(KEY_LIQUID_GLOW_PRESET, preset)
            .putFloat(KEY_LIQUID_GLOW_INTENSITY, intensity)
            .putFloat(KEY_LIQUID_PARALLAX_INTENSITY, parallax)
            .putFloat(KEY_LIQUID_BLUR_RADIUS, blur)
            .putFloat(KEY_LIQUID_GLASS_OPACITY, opacity)
            .putBoolean(KEY_LIQUID_GLOW_IS_DYNAMIC, isDynGlow)
            .putLong(KEY_CUSTOM_PRIMARY, customCfg.primary)
            .putLong(KEY_CUSTOM_SECONDARY, customCfg.secondary)
            .putLong(KEY_CUSTOM_TERTIARY, customCfg.tertiary)
            .putLong(KEY_CUSTOM_BACKGROUND, customCfg.background)
            .putLong(KEY_CUSTOM_SURFACE, customCfg.surface)
            .putLong(KEY_CUSTOM_SURFACE_VARIANT, customCfg.surfaceVariant)
            .putLong(KEY_CUSTOM_BUTTON_CONTAINER, customCfg.buttonContainer)
            .putLong(KEY_CUSTOM_CARD_CONTAINER, customCfg.cardContainer)
            .putLong(KEY_CUSTOM_ICON_ACCENT, customCfg.iconAccent)
            .putBoolean(KEY_CUSTOM_IS_DARK, customCfg.isDark)
            .putString(KEY_BUILT_IN_PALETTE_OVERRIDES_JSON, overridesJsonArr.toString())
            .putString(KEY_CUSTOM_PALETTES_JSON, customPalettesJsonArr.toString())
            .putString(KEY_ACTIVE_CUSTOM_PALETTE_ID, importedActiveCustomId ?: "")
            .putString(KEY_BG_INFOGRAPHIC_STYLE, bgInfographic.style.id)
            .putString(KEY_BG_INFOGRAPHIC_SCOPE, bgInfographic.scope.id)
            .putFloat(KEY_BG_INFOGRAPHIC_OPACITY, bgInfographic.opacity)
            .putFloat(KEY_BG_INFOGRAPHIC_SCALE, bgInfographic.scale)
            .putBoolean(KEY_BG_INFOGRAPHIC_TINT, bgInfographic.tintWithTheme)
            .putString(KEY_BG_INFOGRAPHIC_CUSTOM_PATH, bgInfographic.customImagePath ?: "")
            .putString(KEY_BG_INFOGRAPHIC_IMAGE_FIT, bgInfographic.imageFit.id)
            .putBoolean(KEY_BG_INFOGRAPHIC_ANIMATE_MOTION, bgInfographic.animateMotion)
            .putBoolean(KEY_BG_INFOGRAPHIC_TONAL_GLOW_ENABLED, bgInfographic.tonalGlowEnabled)
            .putLong(KEY_BG_INFOGRAPHIC_TONAL_GLOW_BG_COLOR, bgInfographic.tonalGlowBackgroundColor ?: -1L)
            .putLong(KEY_BG_INFOGRAPHIC_TONAL_GLOW_COLOR, bgInfographic.tonalGlowColor)
            .putFloat(KEY_BG_INFOGRAPHIC_TONAL_GLOW_INTENSITY, bgInfographic.tonalGlowIntensity)
            .putBoolean(KEY_USER_EXPLICITLY_CHOSE_THEME, true)
            .putBoolean(KEY_V005_DYNAMIC_DEFAULT, true)
            .apply()

        _dynamicThemeEnabled.value = dyn
        _themeMode.value = mode
        _selectedThemeId.value = selId
        _brightnessOverride.value = bright
        _materialBlurEnabled.value = matBlur
        _materialBlurRadius.value = matBlurRadius
        _materialBlurTintAlpha.value = matBlurTintAlpha
        _liquidGlowPreset.value = preset
        _liquidGlowIntensity.value = intensity
        _liquidParallaxIntensity.value = parallax
        _liquidBlurRadius.value = blur
        _liquidGlassOpacity.value = opacity
        _liquidGlowIsDynamic.value = isDynGlow
        _customThemeConfig.value = customCfg
        _builtInPaletteOverrides.value = importedOverrides
        _customPalettes.value = importedCustomPalettes
        _activeCustomPaletteId.value = importedActiveCustomId
        _backgroundInfographicConfig.value = bgInfographic
        _themeRevision.value = _themeRevision.value + 1
    }

    companion object {
        private const val KEY_DYNAMIC_THEME = "key_dynamic_theme"
        private const val KEY_V005_DYNAMIC_DEFAULT = "key_v005_dynamic_default"
        private const val KEY_THEME_MODE = "key_theme_mode"
        private const val KEY_THEME_ID = "key_theme_id"
        private const val KEY_BRIGHTNESS_OVERRIDE = "key_brightness_override"
        private const val KEY_MATERIAL_BLUR_ENABLED = "key_material_blur_enabled"
        private const val KEY_MATERIAL_BLUR_RADIUS = "key_material_blur_radius"
        private const val KEY_MATERIAL_BLUR_TINT_ALPHA = "key_material_blur_tint_alpha"
        private const val KEY_USER_EXPLICITLY_CHOSE_THEME = "key_user_explicitly_chose_theme"
        private const val KEY_LIQUID_GLOW_PRESET = "key_liquid_glow_preset"
        private const val KEY_LIQUID_GLOW_INTENSITY = "key_liquid_glow_intensity"
        private const val KEY_LIQUID_PARALLAX_INTENSITY = "key_liquid_parallax_intensity"
        private const val KEY_LIQUID_BLUR_RADIUS = "key_liquid_blur_radius"
        private const val KEY_LIQUID_GLASS_OPACITY = "key_liquid_glass_opacity"
        private const val KEY_LIQUID_GLOW_IS_DYNAMIC = "key_liquid_glow_is_dynamic"

        private const val KEY_CUSTOM_PRIMARY = "key_custom_primary"
        private const val KEY_CUSTOM_SECONDARY = "key_custom_secondary"
        private const val KEY_CUSTOM_TERTIARY = "key_custom_tertiary"
        private const val KEY_CUSTOM_BACKGROUND = "key_custom_background"
        private const val KEY_CUSTOM_SURFACE = "key_custom_surface"
        private const val KEY_CUSTOM_SURFACE_VARIANT = "key_custom_surface_variant"
        private const val KEY_CUSTOM_BUTTON_CONTAINER = "key_custom_button_container"
        private const val KEY_CUSTOM_CARD_CONTAINER = "key_custom_card_container"
        private const val KEY_CUSTOM_ICON_ACCENT = "key_custom_icon_accent"
        private const val KEY_CUSTOM_IS_DARK = "key_custom_is_dark"

        private const val KEY_BUILT_IN_PALETTE_OVERRIDES_JSON = "key_built_in_palette_overrides_json"
        private const val KEY_CUSTOM_PALETTES_JSON = "key_custom_palettes_json"
        private const val KEY_ACTIVE_CUSTOM_PALETTE_ID = "key_active_custom_palette_id"

        private const val KEY_BG_INFOGRAPHIC_STYLE = "key_bg_infographic_style"
        private const val KEY_BG_INFOGRAPHIC_SCOPE = "key_bg_infographic_scope"
        private const val KEY_BG_INFOGRAPHIC_OPACITY = "key_bg_infographic_opacity"
        private const val KEY_BG_INFOGRAPHIC_SCALE = "key_bg_infographic_scale"
        private const val KEY_BG_INFOGRAPHIC_TINT = "key_bg_infographic_tint"
        private const val KEY_BG_INFOGRAPHIC_CUSTOM_PATH = "key_bg_infographic_custom_path"
        private const val KEY_BG_INFOGRAPHIC_IMAGE_FIT = "key_bg_infographic_image_fit"
        private const val KEY_BG_INFOGRAPHIC_ANIMATE_MOTION = "key_bg_infographic_animate_motion"
        private const val KEY_BG_INFOGRAPHIC_TONAL_GLOW_ENABLED = "key_bg_infographic_tonal_glow_enabled"
        private const val KEY_BG_INFOGRAPHIC_TONAL_GLOW_BG_COLOR = "key_bg_infographic_tonal_glow_bg_color"
        private const val KEY_BG_INFOGRAPHIC_TONAL_GLOW_COLOR = "key_bg_infographic_tonal_glow_color"
        private const val KEY_BG_INFOGRAPHIC_TONAL_GLOW_INTENSITY = "key_bg_infographic_tonal_glow_intensity"

        @Volatile
        private var instance: ThemePreferences? = null

        fun getInstance(context: Context): ThemePreferences {
            return instance ?: synchronized(this) {
                instance ?: ThemePreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}
