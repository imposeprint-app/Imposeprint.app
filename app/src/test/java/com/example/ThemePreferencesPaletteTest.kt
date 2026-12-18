package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.example.model.BackgroundInfographicConfig
import com.example.model.BackgroundInfographicStyle
import com.example.ui.components.PaletteColorToken
import com.example.ui.theme.ContrastEngine
import com.example.util.AppThemeMode
import com.example.util.BuiltInPaletteOverride
import com.example.util.CustomPalettePreset
import com.example.util.PaletteAppearanceColors
import com.example.util.ThemePreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePreferencesPaletteTest {

    private fun createTestContext(): Context {
        val backingPrefs = InMemorySharedPreferences()
        return object : ContextWrapper(null) {
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = backingPrefs
        }
    }

    @Test
    fun builtInPaletteOverrides_storeIndependentLightAndDarkAppearancesAndResetCleanly() {
        val prefs = ThemePreferences(createTestContext())

        val lightCustom = PaletteAppearanceColors.DEFAULT_LIGHT.copy(
            primary = 0xFF0F766E,
            background = 0xFFECFDF5,
            surface = 0xFFFFFFFF
        )
        val darkCustom = PaletteAppearanceColors.DEFAULT_DARK.copy(
            primary = 0xFF2DD4BF,
            background = 0xFF042F2E,
            surface = 0xFF0D3B38
        )

        prefs.updateBuiltInPaletteAppearance("nordic_slate", isDark = false, appearance = lightCustom)
        prefs.updateBuiltInPaletteAppearance("nordic_slate", isDark = true, appearance = darkCustom)

        val override = prefs.builtInPaletteOverrides.value["nordic_slate"]
        assertNotNull(override)
        assertEquals(0xFF0F766EL, override?.light?.primary)
        assertEquals(0xFF2DD4BFL, override?.dark?.primary)

        // Resetting only light keeps dark intact
        prefs.resetBuiltInPaletteAppearance("nordic_slate", isDark = false)
        val afterLightReset = prefs.builtInPaletteOverrides.value["nordic_slate"]
        assertNull(afterLightReset?.light)
        assertNotNull(afterLightReset?.dark)
        assertEquals(0xFF042F2EL, afterLightReset?.dark?.background)

        // Resetting remaining dark removes the override entry completely
        prefs.resetBuiltInPaletteAppearance("nordic_slate", isDark = true)
        assertNull(prefs.builtInPaletteOverrides.value["nordic_slate"])
    }

    @Test
    fun customPaletteCreator_supportsMultiplePalettesIndependentLightDarkRenameDuplicateAndDelete() {
        val prefs = ThemePreferences(createTestContext())

        val mintLight = PaletteAppearanceColors.DEFAULT_LIGHT.copy(
            primary = 0xFF047857,
            background = 0xFFECFDF5
        )
        val mintDark = PaletteAppearanceColors.DEFAULT_DARK.copy(
            primary = 0xFF34D399,
            background = 0xFF052E16
        )

        val first = prefs.createCustomPalette(
            name = "Ocean Mint",
            light = mintLight,
            dark = mintDark,
            selectImmediately = true
        )
        assertEquals(1, prefs.customPalettes.value.size)
        assertEquals(first.id, prefs.activeCustomPaletteId.value)
        assertEquals("custom:${first.id}", prefs.selectedThemeId.value)

        val second = prefs.createCustomPalette(
            name = "Crimson Editorial",
            light = PaletteAppearanceColors.DEFAULT_LIGHT.copy(primary = 0xFFBE123C),
            dark = PaletteAppearanceColors.DEFAULT_DARK.copy(primary = 0xFFFB7185),
            selectImmediately = false
        )
        assertEquals(2, prefs.customPalettes.value.size)

        prefs.renameCustomPalette(second.id, "Ruby Studio")
        assertEquals("Ruby Studio", prefs.customPalettes.value.first { it.id == second.id }.name)

        // Modify only Light appearance of Ruby Studio without mutating Dark
        val updatedRubyLight = PaletteAppearanceColors.DEFAULT_LIGHT.copy(primary = 0xFF9F1239)
        prefs.updateCustomPaletteAppearance(second.id, isDark = false, appearance = updatedRubyLight)
        val rubyPreset = prefs.customPalettes.value.first { it.id == second.id }
        assertEquals(0xFF9F1239L, rubyPreset.light.primary)
        assertEquals(0xFFFB7185L, rubyPreset.dark.primary)

        val copyPreset = prefs.duplicateCustomPalette(second.id)
        assertNotNull(copyPreset)
        assertEquals(3, prefs.customPalettes.value.size)
        assertTrue(copyPreset!!.name.contains("Ruby Studio"))

        // Deleting all custom palettes resets custom theme cleanly to Tonal Glow
        prefs.deleteCustomPalette(copyPreset.id)
        prefs.deleteCustomPalette(second.id)
        prefs.deleteCustomPalette(first.id)
        assertTrue(prefs.customPalettes.value.isEmpty())
        assertEquals(AppThemeMode.TONAL_GLOW.themeId, prefs.selectedThemeId.value)
    }

    @Test
    fun materialBlurAndTonalGlowCustomization_updateAndClampCleanly() {
        val prefs = ThemePreferences(createTestContext())
        assertTrue(prefs.materialBlurEnabled.value)

        prefs.setMaterialBlurEnabled(false)
        assertFalse(prefs.materialBlurEnabled.value)

        prefs.setMaterialBlurRadius(200f)
        assertEquals(48f, prefs.materialBlurRadius.value, 0.01f)

        prefs.setMaterialBlurTintAlpha(0.05f)
        assertEquals(0.20f, prefs.materialBlurTintAlpha.value, 0.01f)

        val glowCfg = BackgroundInfographicConfig(
            style = BackgroundInfographicStyle.RINGS,
            tonalGlowEnabled = true,
            tonalGlowBackgroundColor = 0xFF0A192FL,
            tonalGlowColor = 0xFF2DD4BFL,
            tonalGlowIntensity = 0.72f
        )
        prefs.setBackgroundInfographicConfig(glowCfg)
        val savedGlow = prefs.backgroundInfographicConfig.value
        assertTrue(savedGlow.tonalGlowEnabled)
        assertEquals(0xFF0A192FL, savedGlow.tonalGlowBackgroundColor)
        assertEquals(0xFF2DD4BFL, savedGlow.tonalGlowColor)
        assertEquals(0.72f, savedGlow.tonalGlowIntensity, 0.001f)
    }

    @Test
    fun paletteColorTokens_roundTripAllTwelveTokensAndJsonModels() {
        var appearance = PaletteAppearanceColors.DEFAULT_LIGHT
        for ((idx, token) in PaletteColorToken.entries.withIndex()) {
            val testColor = ContrastEngine.packArgb(255, 20 + idx * 15, 40 + idx * 10, 90 + idx * 8)
            appearance = token.withColor(appearance, testColor)
            assertEquals(testColor, token.getColor(appearance))
            assertTrue(token.referenceBackdrop(appearance) != 0L)
        }

        val preset = CustomPalettePreset(
            id = "preset_1",
            name = "Studio Test",
            light = appearance,
            dark = PaletteAppearanceColors.DEFAULT_DARK
        )
        val override = BuiltInPaletteOverride(themeId = "swiss_editorial", light = appearance, dark = null)

        assertEquals(appearance.primary, preset.appearanceFor(isDark = false).primary)
        assertEquals(PaletteAppearanceColors.DEFAULT_DARK.primary, preset.appearanceFor(isDark = true).primary)
        assertEquals("swiss_editorial", override.themeId)
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val store = LinkedHashMap<String, Any?>()

        override fun getAll(): MutableMap<String, *> = HashMap(store)
        override fun getString(key: String?, defValue: String?): String? = (store[key] as? String) ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? {
            @Suppress("UNCHECKED_CAST")
            return (store[key] as? Set<String>)?.toMutableSet() ?: defValues
        }
        override fun getInt(key: String?, defValue: Int): Int = (store[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (store[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (store[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (store[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = store.containsKey(key)

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = LinkedHashMap<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {
                if (key != null) pending[key] = values?.toSet()
            }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
            override fun clear() = apply { clearAll = true }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                if (clearAll) store.clear()
                for ((k, v) in pending) {
                    if (v == null) store.remove(k) else store[k] = v
                }
            }
        }

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    }
}
