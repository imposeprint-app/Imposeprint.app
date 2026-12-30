package com.example.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import android.provider.Settings
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.util.AppThemeMode
import dev.chrisbanes.haze.HazeState

fun wcagRelativeLuminance(color: Color): Float =
    ContrastEngine.wcagRelativeLuminance(color.toArgbLong())

fun isColorLuminanceBright(color: Color): Boolean = wcagRelativeLuminance(color) > 0.179f

private val colorSchemeCache = java.util.concurrent.ConcurrentHashMap<Pair<String, Boolean>, ColorScheme>()
private val appearanceColorSchemeCache = java.util.concurrent.ConcurrentHashMap<Pair<com.example.util.PaletteAppearanceColors, Boolean>, ColorScheme>()

fun getOrCreateColorSchemeForStudioTheme(theme: StudioTheme, darkTheme: Boolean): ColorScheme {
    val key = Pair(theme.id, darkTheme)
    return colorSchemeCache.computeIfAbsent(key) {
        generateColorSchemeForStudioTheme(theme, darkTheme)
    }
}

fun generateColorSchemeFromAppearance(
    rawAppearance: com.example.util.PaletteAppearanceColors,
    isDark: Boolean
): ColorScheme {
    val key = Pair(rawAppearance, isDark)
    appearanceColorSchemeCache[key]?.let { return it }
    if (appearanceColorSchemeCache.size > 256) {
        appearanceColorSchemeCache.clear()
    }
    val fixed = rawAppearance.withWcagAutoFixed(isDark)
    val p = Color(fixed.primary)
    val s = Color(fixed.secondary)
    val t = Color(fixed.tertiary)
    val bg = Color(fixed.background)
    val surf = Color(fixed.surface)
    val surfVar = Color(fixed.surfaceVariant)
    val cardBg = Color(fixed.cardContainer)
    val btnBg = Color(fixed.buttonContainer)
    val onBg = Color(ContrastEngine.bestContrastingInkArgb(fixed.background, fixed.textPrimary, ContrastEngine.WCAG_NORMAL_TEXT_AA))
    val onSurf = Color(ContrastEngine.bestContrastingInkArgb(fixed.surface, fixed.textPrimary, ContrastEngine.WCAG_NORMAL_TEXT_AA))
    val onSurfVar = Color(ContrastEngine.resolveSecondaryTextArgb(fixed.surfaceVariant, fixed.textPrimary, fixed.textSecondary, ContrastEngine.WCAG_NORMAL_TEXT_AA))
    val outlineCol = Color(fixed.borderOutline)
    val outlineVarCol = Color(fixed.borderSubtle)

    val (pContArgb, onPContArgb) = ContrastEngine.deriveTonalContainerPair(fixed.surface, fixed.primary, isDark)
    val (sContArgb, onSContArgb) = ContrastEngine.deriveTonalContainerPair(fixed.surface, fixed.secondary, isDark)
    val (tContArgb, onTContArgb) = ContrastEngine.deriveTonalContainerPair(fixed.surface, fixed.tertiary, isDark)

    val onP = Color(ContrastEngine.bestContrastingInkArgb(fixed.primary, null, ContrastEngine.WCAG_NORMAL_TEXT_AA))
    val onS = Color(ContrastEngine.bestContrastingInkArgb(fixed.secondary, null, ContrastEngine.WCAG_NORMAL_TEXT_AA))
    val onT = Color(ContrastEngine.bestContrastingInkArgb(fixed.tertiary, null, ContrastEngine.WCAG_NORMAL_TEXT_AA))

    return if (isDark) {
        darkColorScheme(
            primary = p,
            onPrimary = onP,
            primaryContainer = Color(pContArgb),
            onPrimaryContainer = Color(onPContArgb),
            secondary = s,
            onSecondary = onS,
            secondaryContainer = Color(sContArgb),
            onSecondaryContainer = Color(onSContArgb),
            tertiary = t,
            onTertiary = onT,
            tertiaryContainer = Color(tContArgb),
            onTertiaryContainer = Color(onTContArgb),
            error = ErrorDark,
            onError = OnErrorDark,
            background = bg,
            onBackground = onBg,
            surface = surf,
            onSurface = onSurf,
            surfaceVariant = surfVar,
            onSurfaceVariant = onSurfVar,
            surfaceContainerLowest = bg,
            surfaceContainerLow = Color(ContrastEngine.blendArgb(fixed.background, fixed.surface, 0.55f)),
            surfaceContainer = surf,
            surfaceContainerHigh = cardBg,
            surfaceContainerHighest = btnBg,
            outline = outlineCol,
            outlineVariant = outlineVarCol
        )
    } else {
        lightColorScheme(
            primary = p,
            onPrimary = onP,
            primaryContainer = Color(pContArgb),
            onPrimaryContainer = Color(onPContArgb),
            secondary = s,
            onSecondary = onS,
            secondaryContainer = Color(sContArgb),
            onSecondaryContainer = Color(onSContArgb),
            tertiary = t,
            onTertiary = onT,
            tertiaryContainer = Color(tContArgb),
            onTertiaryContainer = Color(onTContArgb),
            error = ErrorLight,
            onError = OnErrorLight,
            background = bg,
            onBackground = onBg,
            surface = surf,
            onSurface = onSurf,
            surfaceVariant = surfVar,
            onSurfaceVariant = onSurfVar,
            surfaceContainerLowest = Color(0xFFFFFFFFL),
            surfaceContainerLow = bg,
            surfaceContainer = surf,
            surfaceContainerHigh = cardBg,
            surfaceContainerHighest = btnBg,
            outline = outlineCol,
            outlineVariant = outlineVarCol
        )
    }.also { computed ->
        appearanceColorSchemeCache[key] = computed
    }
}

fun generateColorSchemeForStudioTheme(theme: StudioTheme, darkTheme: Boolean): ColorScheme {
    if (theme.id.equals("pure_white_light", ignoreCase = true) && !darkTheme) {
        return PureWhiteLightColorScheme
    }
    if (theme.id.equals("studio_pro_dark", ignoreCase = true) && darkTheme) {
        return ObsidianDarkColorScheme
    }
    val appearance = StudioThemeCatalog.defaultAppearanceFor(theme, isDark = darkTheme)
    return generateColorSchemeFromAppearance(appearance, isDark = darkTheme)
}

fun generateColorSchemeForCustomConfig(config: com.example.util.CustomThemeConfig): ColorScheme {
    val isDark = config.isDark
    val appearance = com.example.util.PaletteAppearanceColors(
        primary = config.primary,
        secondary = config.secondary,
        tertiary = config.tertiary,
        iconAccent = config.iconAccent,
        background = config.background,
        surface = config.surface,
        surfaceVariant = config.surfaceVariant,
        cardContainer = config.cardContainer,
        buttonContainer = config.buttonContainer,
        textPrimary = if (ContrastEngine.isLightSurfaceArgb(config.background)) ContrastEngine.DEFAULT_DARK_INK else ContrastEngine.DEFAULT_LIGHT_INK,
        textSecondary = if (ContrastEngine.isLightSurfaceArgb(config.background)) ContrastEngine.DEFAULT_SECONDARY_DARK_INK else ContrastEngine.DEFAULT_SECONDARY_LIGHT_INK,
        borderOutline = ContrastEngine.resolveBorderOutlineArgb(config.surface, config.primary, strong = true),
        borderSubtle = ContrastEngine.resolveBorderOutlineArgb(config.surface, config.primary, strong = false)
    )
    return generateColorSchemeFromAppearance(appearance, isDark = isDark)
}

// 0b. Full Light Mode (Crisp Pure White #FFFFFF background + WCAG AA high-contrast colourful icons and UI)
val PureWhiteLightColorScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0ECFF),
    onPrimaryContainer = Color(0xFF1D4ED8),
    secondary = Color(0xFF047857),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = Color(0xFFBE185D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFCE7F3),
    onTertiaryContainer = Color(0xFF9D174D),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFFB91C1C),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF090D16),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF090D16),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF334155),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF1F5F9),
    surfaceContainerHighest = Color(0xFFFFFFFF),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFCBD5E1)
)

// 1. Tactile Paper Craft (Warm, organic print studio)
private val PaperCraftDarkColorScheme = darkColorScheme(
    primary = PaperCraftPrimaryDark,
    onPrimary = PaperCraftOnPrimaryDark,
    primaryContainer = PaperCraftPrimaryContainerDark,
    onPrimaryContainer = PaperCraftOnPrimaryContainerDark,
    secondary = PaperCraftSecondaryDark,
    onSecondary = PaperCraftOnSecondaryDark,
    secondaryContainer = PaperCraftSecondaryContainerDark,
    onSecondaryContainer = PaperCraftOnSecondaryContainerDark,
    tertiary = PaperCraftTertiaryDark,
    onTertiary = PaperCraftOnTertiaryDark,
    tertiaryContainer = PaperCraftTertiaryContainerDark,
    onTertiaryContainer = PaperCraftOnTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    background = PaperCraftBackgroundDark,
    onBackground = PaperCraftOnBackgroundDark,
    surface = PaperCraftSurfaceDark,
    onSurface = PaperCraftOnSurfaceDark,
    surfaceVariant = PaperCraftSurfaceVariantDark,
    onSurfaceVariant = PaperCraftOnSurfaceVariantDark,
    surfaceContainerLowest = Color(0xFF13100E),
    surfaceContainerLow = Color(0xFF1B1714),
    surfaceContainer = PaperCraftContainerDark,
    surfaceContainerHigh = PaperCraftContainerHighDark,
    surfaceContainerHighest = Color(0xFF403932),
    outline = PaperCraftOutlineDark,
    outlineVariant = Color(0xFF5A5047)
)

private val PaperCraftLightColorScheme = lightColorScheme(
    primary = PaperCraftPrimaryLight,
    onPrimary = PaperCraftOnPrimaryLight,
    primaryContainer = PaperCraftPrimaryContainerLight,
    onPrimaryContainer = PaperCraftOnPrimaryContainerLight,
    secondary = PaperCraftSecondaryLight,
    onSecondary = PaperCraftOnSecondaryLight,
    secondaryContainer = PaperCraftSecondaryContainerLight,
    onSecondaryContainer = PaperCraftOnSecondaryContainerLight,
    tertiary = PaperCraftTertiaryLight,
    onTertiary = PaperCraftOnTertiaryLight,
    tertiaryContainer = PaperCraftTertiaryContainerLight,
    onTertiaryContainer = PaperCraftOnTertiaryContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    background = PaperCraftBackgroundLight,
    onBackground = PaperCraftOnBackgroundLight,
    surface = PaperCraftSurfaceLight,
    onSurface = PaperCraftOnSurfaceLight,
    surfaceVariant = PaperCraftSurfaceVariantLight,
    onSurfaceVariant = PaperCraftOnSurfaceVariantLight,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F0E6),
    surfaceContainer = PaperCraftContainerLight,
    surfaceContainerHigh = Color(0xFFEBE2D7),
    surfaceContainerHighest = Color(0xFFE2D7CB),
    outline = PaperCraftOutlineLight,
    outlineVariant = Color(0xFFC7BCB1)
)

// 2. Obsidian Studio Pro
private val ObsidianDarkColorScheme = darkColorScheme(
    primary = ObsidianPrimary,
    onPrimary = ObsidianOnPrimary,
    primaryContainer = ObsidianPrimaryContainer,
    onPrimaryContainer = ObsidianOnPrimaryContainer,
    secondary = ObsidianSecondary,
    onSecondary = ObsidianOnSecondary,
    secondaryContainer = ObsidianSecondaryContainer,
    onSecondaryContainer = ObsidianOnSecondaryContainer,
    tertiary = Color(0xFFBB86FC),
    onTertiary = Color(0xFF23004B),
    background = ObsidianBackground,
    onBackground = ObsidianOnBackground,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = Color(0xFF262E3E),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF06080D),
    surfaceContainerLow = Color(0xFF0C1018),
    surfaceContainer = ObsidianContainer,
    surfaceContainerHigh = ObsidianContainerHigh,
    surfaceContainerHighest = Color(0xFF2D374D),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF334155)
)

// 3. Swiss Editorial
private val SwissDarkColorScheme = darkColorScheme(
    primary = SwissPrimary,
    onPrimary = SwissOnPrimary,
    primaryContainer = Color(0xFF5C1800),
    onPrimaryContainer = Color(0xFFFFDACF),
    secondary = Color(0xFFECEFF1),
    onSecondary = Color(0xFF263238),
    secondaryContainer = Color(0xFF37474F),
    onSecondaryContainer = Color(0xFFECEFF1),
    tertiary = Color(0xFFE0E0E0),
    onTertiary = Color(0xFF1E1E1E),
    tertiaryContainer = Color(0xFF424242),
    onTertiaryContainer = Color(0xFFEEEEEE),
    background = SwissBackgroundDark,
    onBackground = Color(0xFFF5F5F5),
    surface = SwissSurfaceDark,
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF333333),
    onSurfaceVariant = Color(0xFFBDBDBD),
    surfaceContainerLowest = Color(0xFF0A0A0A),
    surfaceContainerLow = Color(0xFF141414),
    surfaceContainer = SwissContainerDark,
    surfaceContainerHigh = Color(0xFF383838),
    surfaceContainerHighest = Color(0xFF484848),
    outline = Color(0xFF757575),
    outlineVariant = Color(0xFF424242)
)

private val SwissLightColorScheme = lightColorScheme(
    primary = SwissPrimary,
    onPrimary = SwissOnPrimary,
    primaryContainer = SwissPrimaryContainer,
    onPrimaryContainer = SwissOnPrimaryContainer,
    secondary = Color(0xFF263238),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFD8DC),
    onSecondaryContainer = Color(0xFF102027),
    tertiary = Color(0xFF455A64),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFECEFF1),
    onTertiaryContainer = Color(0xFF263238),
    background = SwissBackgroundLight,
    onBackground = Color(0xFF111111),
    surface = SwissSurfaceLight,
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFE0E0E0),
    onSurfaceVariant = Color(0xFF424242),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F5F5),
    surfaceContainer = SwissContainerLight,
    surfaceContainerHigh = Color(0xFFE0E0E0),
    surfaceContainerHighest = Color(0xFFD6D6D6),
    outline = Color(0xFF616161),
    outlineVariant = Color(0xFF9E9E9E)
)

// 4. Modern Expressive
private val ModernDarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark
)

private val ModernLightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight
)

// ============================================================================
// THEME COMPOSITION LOCALS & COLORFUL PALETTE
// ============================================================================

@androidx.compose.runtime.Immutable
data class ThemeColorfulPalette(
    val primary: Color = Color(0xFF00E5FF),
    val secondary: Color = Color(0xFF00E676),
    val tertiary: Color = Color(0xFFFF4081),
    val amber: Color = Color(0xFFFFB300),
    val violet: Color = Color(0xFFB388FF),
    val coral: Color = Color(0xFFFF5252),
    val emerald: Color = Color(0xFF10B981),
    val cyan: Color = Color(0xFF06B6D4),
    val indigo: Color = Color(0xFF818CF8),
    val sky: Color = Color(0xFF38BDF8),
    val teal: Color = Color(0xFF2DD4BF),
    val rose: Color = Color(0xFFFB7185),
    val magenta: Color = Color(0xFFE879F9)
)

val LocalIsPureWhiteTheme = staticCompositionLocalOf { false }
val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalIsCustomTheme = staticCompositionLocalOf { false }
val LocalMaterialBlurEnabled = staticCompositionLocalOf { true }
val LocalMaterialBlurRadius = compositionLocalOf { 28f }
val LocalMaterialBlurTintAlpha = compositionLocalOf { 0.58f }
val LocalWindowBlurReady = compositionLocalOf { true }
val LocalDisableHeavyShaders = staticCompositionLocalOf { false }
val LocalBackgroundHazeState = compositionLocalOf<HazeState?> { null }
val LocalBackdropHazeState = compositionLocalOf<HazeState?> { null }
val LocalThemeButtonContainer = staticCompositionLocalOf { Color.Unspecified }
val LocalThemeCardContainer = staticCompositionLocalOf { Color.Unspecified }
val LocalThemeIconAccent = staticCompositionLocalOf { Color.Unspecified }
val LocalThemeTextPrimary = staticCompositionLocalOf { Color.Unspecified }
val LocalThemeTextSecondary = staticCompositionLocalOf { Color.Unspecified }
val LocalThemeBorderOutline = staticCompositionLocalOf { Color.Unspecified }
val LocalThemeBorderSubtle = staticCompositionLocalOf { Color.Unspecified }
val LocalEffectiveCanvasColor = compositionLocalOf { Color.Unspecified }
val LocalIsLightSystemBars = compositionLocalOf { false }
val LocalThemeColorfulPalette = staticCompositionLocalOf { ThemeColorfulPalette() }
val LocalAppAnimationsEnabled = staticCompositionLocalOf { true }
val LocalAppAnimationScale = staticCompositionLocalOf { 1.0f }
val LocalSystemReducedMotion = staticCompositionLocalOf { false }

val LocalIsLightCanvasTone = compositionLocalOf { false }

@Composable
fun AppTheme(
    themeMode: AppThemeMode = AppThemeMode.NORDIC_SLATE,
    themeId: String? = null,
    customConfig: com.example.util.CustomThemeConfig? = null,
    builtInOverrides: Map<String, com.example.util.BuiltInPaletteOverride> = emptyMap(),
    customPalettes: List<com.example.util.CustomPalettePreset> = emptyList(),
    activeCustomPaletteId: String? = null,
    themeRevision: Int = 0,
    brightnessOverride: String = "system",
    materialBlurEnabled: Boolean = true,
    materialBlurRadius: Float = 28f,
    materialBlurTintAlpha: Float = 0.58f,
    backgroundInfographicConfig: com.example.model.BackgroundInfographicConfig = com.example.model.BackgroundInfographicConfig.DEFAULT,
    animationsEnabled: Boolean = true,
    animationSpeedScale: Float = 1.0f,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val systemReducedMotionState = remember(baseContext) {
        mutableStateOf(
            runCatching {
                Settings.Global.getFloat(
                    baseContext.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                ) == 0f
            }.onFailure { com.example.util.AppLogger.d("Theme", "Operation failed", it) }.getOrDefault(false)
        )
    }
    DisposableEffect(lifecycleOwner, baseContext) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                systemReducedMotionState.value = runCatching {
                    Settings.Global.getFloat(
                        baseContext.contentResolver,
                        Settings.Global.ANIMATOR_DURATION_SCALE,
                        1f
                    ) == 0f
                }.onFailure { com.example.util.AppLogger.d("Theme", "Operation failed", it) }.getOrDefault(false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val selectedLangTag by com.example.util.LocaleHelper.selectedLocaleTag.collectAsStateWithLifecycle()
    val rawThemeId = themeId ?: themeMode.themeId
    val effectiveThemeId = if (rawThemeId.equals("pure_black_dark", ignoreCase = true)) "studio_pro_dark" else rawThemeId
    val isCustomThemeId = effectiveThemeId.equals("custom", ignoreCase = true) ||
        effectiveThemeId.startsWith("custom:", ignoreCase = true)
    val isCustomTheme = !dynamicColor && isCustomThemeId
    val resolvedCustomPreset = remember(effectiveThemeId, customPalettes, activeCustomPaletteId) {
        if (!isCustomThemeId) null
        else {
            val targetCustomId = if (effectiveThemeId.startsWith("custom:", ignoreCase = true)) {
                effectiveThemeId.substringAfter("custom:")
            } else {
                activeCustomPaletteId
            }
            customPalettes.find { it.id == targetCustomId } ?: customPalettes.firstOrNull()
        }
    }

    // Independent Light & Dark polarity support across ALL built-in and custom palettes
    val effectiveDarkTheme = remember(
        effectiveThemeId,
        dynamicColor,
        darkTheme,
        brightnessOverride,
        customConfig,
        resolvedCustomPreset
    ) {
        when {
            brightnessOverride.equals("dark", ignoreCase = true) -> true
            brightnessOverride.equals("light", ignoreCase = true) -> false
            !dynamicColor && isCustomTheme -> customConfig?.isDark ?: darkTheme
            !dynamicColor && effectiveThemeId.equals("studio_pro_dark", ignoreCase = true) -> true
            !dynamicColor && effectiveThemeId.equals("pure_white_light", ignoreCase = true) -> false
            else -> darkTheme
        }
    }

    val activeBuiltInOverride = remember(effectiveThemeId, effectiveDarkTheme, builtInOverrides, themeRevision) {
        if (dynamicColor || isCustomTheme) null
        else builtInOverrides[effectiveThemeId.lowercase()]?.let { ov ->
            if (effectiveDarkTheme) ov.dark else ov.light
        }
    }

    val activeAppearance: com.example.util.PaletteAppearanceColors? = remember(
        isCustomTheme,
        resolvedCustomPreset,
        activeBuiltInOverride,
        effectiveDarkTheme,
        customConfig,
        themeRevision
    ) {
        when {
            isCustomTheme && resolvedCustomPreset != null -> resolvedCustomPreset.appearanceFor(effectiveDarkTheme)
            activeBuiltInOverride != null -> activeBuiltInOverride
            else -> null
        }
    }

    val isPureWhiteTheme = !dynamicColor && (
        (!effectiveDarkTheme && effectiveThemeId.equals("pure_white_light", ignoreCase = true) && activeBuiltInOverride == null) ||
            (isCustomTheme && activeAppearance?.let { !effectiveDarkTheme && it.background == 0xFFFFFFFFL } == true)
        )
    val baseColorScheme: ColorScheme = remember(
        effectiveThemeId,
        effectiveDarkTheme,
        dynamicColor,
        customConfig,
        activeAppearance,
        brightnessOverride,
        themeRevision
    ) {
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (effectiveDarkTheme) dynamicDarkColorScheme(baseContext) else dynamicLightColorScheme(baseContext)
            }
            dynamicColor -> {
                if (effectiveDarkTheme) ModernDarkColorScheme else ModernLightColorScheme
            }
            activeAppearance != null -> {
                generateColorSchemeFromAppearance(activeAppearance, isDark = effectiveDarkTheme)
            }
            isCustomTheme -> {
                val cfg = (customConfig ?: com.example.util.CustomThemeConfig()).copy(isDark = effectiveDarkTheme)
                generateColorSchemeForCustomConfig(cfg)
            }
            effectiveThemeId.equals("pure_white_light", ignoreCase = true) -> {
                if (effectiveDarkTheme) {
                    generateColorSchemeForStudioTheme(
                        StudioThemeCatalog.findThemeById("pure_white_light"),
                        darkTheme = true
                    )
                } else {
                    PureWhiteLightColorScheme
                }
            }
            effectiveThemeId == "tactile_paper_craft" -> {
                if (effectiveDarkTheme) PaperCraftDarkColorScheme else PaperCraftLightColorScheme
            }
            effectiveThemeId == "studio_pro_dark" -> {
                if (effectiveDarkTheme) {
                    ObsidianDarkColorScheme
                } else {
                    generateColorSchemeForStudioTheme(
                        StudioThemeCatalog.findThemeById("studio_pro_dark"),
                        darkTheme = false
                    )
                }
            }
            effectiveThemeId == "swiss_editorial" -> {
                if (effectiveDarkTheme) SwissDarkColorScheme else SwissLightColorScheme
            }
            effectiveThemeId == "modern_expressive" -> {
                if (effectiveDarkTheme) ModernDarkColorScheme else ModernLightColorScheme
            }
            else -> {
                val studioTheme = StudioThemeCatalog.findThemeById(effectiveThemeId, customConfig)
                getOrCreateColorSchemeForStudioTheme(studioTheme, effectiveDarkTheme)
            }
        }
    }

    val effectiveCanvasArgb = remember(baseColorScheme) {
        baseColorScheme.background.toArgbLong()
    }

    val canvasIsLight = remember(effectiveCanvasArgb) {
        ContrastEngine.isLightSurfaceArgb(effectiveCanvasArgb)
    }

    val isLightTone = remember(effectiveDarkTheme, canvasIsLight) {
        !effectiveDarkTheme || canvasIsLight
    }

    // Enforce WCAG AA on ColorScheme tokens by evaluating against composited visual surfaces
    // so light/mint/pastel/translucent cards NEVER produce faint or white-on-light text.
    val colorScheme = remember(baseColorScheme, effectiveCanvasArgb, canvasIsLight, isLightTone) {
        val bgArgb = effectiveCanvasArgb
        val compositedSurfArgb = ContrastEngine.alphaCompositeOver(baseColorScheme.surface.toArgbLong(), bgArgb)
        val compositedSurfVarArgb = ContrastEngine.alphaCompositeOver(baseColorScheme.surfaceVariant.toArgbLong(), bgArgb)
        val compositedPContArgb = ContrastEngine.alphaCompositeOver(baseColorScheme.primaryContainer.toArgbLong(), bgArgb)
        val compositedSContArgb = ContrastEngine.alphaCompositeOver(baseColorScheme.secondaryContainer.toArgbLong(), bgArgb)
        val compositedTContArgb = ContrastEngine.alphaCompositeOver(baseColorScheme.tertiaryContainer.toArgbLong(), bgArgb)

        val safePrimary = Color(ContrastEngine.adaptColorForContrastArgb(baseColorScheme.primary.toArgbLong(), compositedSurfArgb, ContrastEngine.WCAG_UI_COMPONENT_AA))
        val safeSecondary = Color(ContrastEngine.adaptColorForContrastArgb(baseColorScheme.secondary.toArgbLong(), compositedSurfArgb, ContrastEngine.WCAG_UI_COMPONENT_AA))
        val safeTertiary = Color(ContrastEngine.adaptColorForContrastArgb(baseColorScheme.tertiary.toArgbLong(), compositedSurfArgb, ContrastEngine.WCAG_UI_COMPONENT_AA))
        val safeOnPrimary = Color(ContrastEngine.bestContrastingInkArgb(safePrimary.toArgbLong(), baseColorScheme.onPrimary.toArgbLong(), ContrastEngine.WCAG_NORMAL_TEXT_AA))
        val safeOnSecondary = Color(ContrastEngine.bestContrastingInkArgb(safeSecondary.toArgbLong(), baseColorScheme.onSecondary.toArgbLong(), ContrastEngine.WCAG_NORMAL_TEXT_AA))
        val safeOnTertiary = Color(ContrastEngine.bestContrastingInkArgb(safeTertiary.toArgbLong(), baseColorScheme.onTertiary.toArgbLong(), ContrastEngine.WCAG_NORMAL_TEXT_AA))
        val safeOnBackground = Color(ContrastEngine.bestContrastingInkArgb(bgArgb, baseColorScheme.onBackground.toArgbLong(), ContrastEngine.WCAG_NORMAL_TEXT_AA))
        val safeOnSurface = Color(ContrastEngine.bestContrastingInkArgb(compositedSurfArgb, baseColorScheme.onSurface.toArgbLong(), ContrastEngine.WCAG_NORMAL_TEXT_AA))
        val safeOnSurfVar = Color(ContrastEngine.resolveSecondaryTextArgb(compositedSurfVarArgb, safeOnSurface.toArgbLong(), baseColorScheme.onSurfaceVariant.toArgbLong(), ContrastEngine.WCAG_NORMAL_TEXT_AA))
        val safeOnPContainer = Color(ContrastEngine.bestContrastingInkArgb(compositedPContArgb, baseColorScheme.onPrimaryContainer.toArgbLong(), ContrastEngine.WCAG_NORMAL_TEXT_AA))
        val safeOnSContainer = Color(ContrastEngine.bestContrastingInkArgb(compositedSContArgb, baseColorScheme.onSecondaryContainer.toArgbLong(), ContrastEngine.WCAG_NORMAL_TEXT_AA))
        val safeOnTContainer = Color(ContrastEngine.bestContrastingInkArgb(compositedTContArgb, baseColorScheme.onTertiaryContainer.toArgbLong(), ContrastEngine.WCAG_NORMAL_TEXT_AA))

        baseColorScheme.copy(
            primary = safePrimary,
            onPrimary = safeOnPrimary,
            onPrimaryContainer = safeOnPContainer,
            secondary = safeSecondary,
            onSecondary = safeOnSecondary,
            onSecondaryContainer = safeOnSContainer,
            tertiary = safeTertiary,
            onTertiary = safeOnTertiary,
            onTertiaryContainer = safeOnTContainer,
            onBackground = safeOnBackground,
            onSurface = safeOnSurface,
            onSurfaceVariant = safeOnSurfVar
        )
    }

    val colorfulPalette = remember(isPureWhiteTheme, effectiveDarkTheme, isLightTone, colorScheme, isCustomTheme, customConfig, activeAppearance) {
        val surfaceBg = colorScheme.surface.toArgbLong()
        fun adaptUiAccent(col: Color): Color =
            Color(ContrastEngine.adaptColorForContrastArgb(col.toArgbLong(), surfaceBg, 3.2f))

        val isLightUi = isLightTone || !effectiveDarkTheme
        when {
            activeAppearance != null -> ThemeColorfulPalette(
                primary = adaptUiAccent(Color(activeAppearance.iconAccent)),
                secondary = adaptUiAccent(Color(activeAppearance.secondary)),
                tertiary = adaptUiAccent(Color(activeAppearance.tertiary)),
                amber = adaptUiAccent(if (!isLightUi) Color(0xFFF59E0B) else Color(0xFFB45309)),
                violet = adaptUiAccent(if (!isLightUi) Color(0xFF8B5CF6) else Color(0xFF6D28D9)),
                coral = adaptUiAccent(if (!isLightUi) Color(0xFFF43F5E) else Color(0xFFBE123C)),
                emerald = adaptUiAccent(if (!isLightUi) Color(0xFF10B981) else Color(0xFF047857)),
                cyan = adaptUiAccent(if (!isLightUi) Color(0xFF06B6D4) else Color(0xFF0369A1)),
                indigo = adaptUiAccent(if (!isLightUi) Color(0xFF6366F1) else Color(0xFF4338CA)),
                sky = adaptUiAccent(if (!isLightUi) Color(0xFF38BDF8) else Color(0xFF0369A1)),
                teal = adaptUiAccent(if (!isLightUi) Color(0xFF14B8A6) else Color(0xFF0F766E)),
                rose = adaptUiAccent(if (!isLightUi) Color(0xFFFB7185) else Color(0xFFBE123C)),
                magenta = adaptUiAccent(if (!isLightUi) Color(0xFFD946EF) else Color(0xFFA21CAF))
            )
            isCustomTheme && customConfig != null -> ThemeColorfulPalette(
                primary = adaptUiAccent(Color(customConfig.iconAccent)),
                secondary = adaptUiAccent(Color(customConfig.secondary)),
                tertiary = adaptUiAccent(Color(customConfig.tertiary)),
                amber = adaptUiAccent(if (!isLightUi) Color(0xFFF59E0B) else Color(0xFFB45309)),
                violet = adaptUiAccent(if (!isLightUi) Color(0xFF8B5CF6) else Color(0xFF6D28D9)),
                coral = adaptUiAccent(if (!isLightUi) Color(0xFFF43F5E) else Color(0xFFBE123C)),
                emerald = adaptUiAccent(if (!isLightUi) Color(0xFF10B981) else Color(0xFF047857)),
                cyan = adaptUiAccent(if (!isLightUi) Color(0xFF06B6D4) else Color(0xFF0369A1)),
                indigo = adaptUiAccent(if (!isLightUi) Color(0xFF6366F1) else Color(0xFF4338CA)),
                sky = adaptUiAccent(if (!isLightUi) Color(0xFF38BDF8) else Color(0xFF0369A1)),
                teal = adaptUiAccent(if (!isLightUi) Color(0xFF14B8A6) else Color(0xFF0F766E)),
                rose = adaptUiAccent(if (!isLightUi) Color(0xFFFB7185) else Color(0xFFBE123C)),
                magenta = adaptUiAccent(if (!isLightUi) Color(0xFFD946EF) else Color(0xFFA21CAF))
            )
            !isLightUi -> ThemeColorfulPalette(
                primary = adaptUiAccent(colorScheme.primary),
                secondary = adaptUiAccent(colorScheme.secondary),
                tertiary = adaptUiAccent(colorScheme.tertiary),
                amber = adaptUiAccent(Color(0xFFFFC107)),
                violet = adaptUiAccent(Color(0xFFC084FC)),
                coral = adaptUiAccent(Color(0xFFFF5252)),
                emerald = adaptUiAccent(Color(0xFF00E676)),
                cyan = adaptUiAccent(Color(0xFF00E5FF)),
                indigo = adaptUiAccent(Color(0xFF818CF8)),
                sky = adaptUiAccent(Color(0xFF38BDF8)),
                teal = adaptUiAccent(Color(0xFF2DD4BF)),
                rose = adaptUiAccent(Color(0xFFFB7185)),
                magenta = adaptUiAccent(Color(0xFFE879F9))
            )
            else -> ThemeColorfulPalette(
                primary = adaptUiAccent(colorScheme.primary),
                secondary = adaptUiAccent(colorScheme.secondary),
                tertiary = adaptUiAccent(colorScheme.tertiary),
                amber = adaptUiAccent(Color(0xFFB45309)),
                violet = adaptUiAccent(Color(0xFF6D28D9)),
                coral = adaptUiAccent(Color(0xFFBE123C)),
                emerald = adaptUiAccent(Color(0xFF047857)),
                cyan = adaptUiAccent(Color(0xFF0369A1)),
                indigo = adaptUiAccent(Color(0xFF4338CA)),
                sky = adaptUiAccent(Color(0xFF0369A1)),
                teal = adaptUiAccent(Color(0xFF0F766E)),
                rose = adaptUiAccent(Color(0xFFBE123C)),
                magenta = adaptUiAccent(Color(0xFFA21CAF))
            )
        }
    }

    val resolvedBtnContainer = when {
        activeAppearance != null -> Color(activeAppearance.buttonContainer)
        isCustomTheme && customConfig != null -> Color(customConfig.buttonContainer)
        else -> Color.Unspecified
    }
    val resolvedCardContainer = when {
        activeAppearance != null -> Color(activeAppearance.cardContainer)
        isCustomTheme && customConfig != null -> Color(customConfig.cardContainer)
        else -> Color.Unspecified
    }
    val resolvedIconAccent = when {
        activeAppearance != null -> Color(
            ContrastEngine.adaptColorForContrastArgb(
                activeAppearance.iconAccent,
                colorScheme.surface.toArgbLong(),
                ContrastEngine.WCAG_UI_COMPONENT_AA
            )
        )
        isCustomTheme && customConfig != null -> Color(
            ContrastEngine.adaptColorForContrastArgb(
                customConfig.iconAccent,
                colorScheme.surface.toArgbLong(),
                ContrastEngine.WCAG_UI_COMPONENT_AA
            )
        )
        else -> Color.Unspecified
    }
    val resolvedTextPrimary = colorScheme.onSurface
    val resolvedTextSecondary = colorScheme.onSurfaceVariant
    val resolvedBorderOutline = colorScheme.outline
    val resolvedBorderSubtle = colorScheme.outlineVariant

    val disableHeavyShaders = com.example.util.PerformanceGovernor.currentProfileNonBlocking().disableHeavyShaders
    val windowBlurReadyState = androidx.compose.runtime.remember(disableHeavyShaders) {
        androidx.compose.runtime.mutableStateOf(false)
    }
    androidx.compose.runtime.LaunchedEffect(disableHeavyShaders) {
        if (disableHeavyShaders) {
            windowBlurReadyState.value = false
        } else if (!windowBlurReadyState.value) {
            // Let Frame #0 & initial SurfaceSyncGroup transactions commit cleanly before
            // compiling/activating multi-pass Haze backdrop blur and full-screen RenderEffects.
            androidx.compose.runtime.withFrameNanos { }
            androidx.compose.runtime.withFrameNanos { }
            kotlinx.coroutines.delay(150L)
            androidx.compose.runtime.withFrameNanos { }
            windowBlurReadyState.value = true
        }
    }

    val isRtlLocale = selectedLangTag.equals("ar", ignoreCase = true)
    CompositionLocalProvider(
        com.example.util.LocalAppLanguageTag provides selectedLangTag,
        LocalLayoutDirection provides if (isRtlLocale) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalIsPureWhiteTheme provides isPureWhiteTheme,
        LocalIsDarkTheme provides !isLightTone,
        LocalIsCustomTheme provides (isCustomTheme || activeAppearance != null),
        LocalMaterialBlurEnabled provides materialBlurEnabled,
        LocalMaterialBlurRadius provides materialBlurRadius.coerceIn(8f, 48f),
        LocalMaterialBlurTintAlpha provides materialBlurTintAlpha.coerceIn(0.20f, 0.90f),
        LocalWindowBlurReady provides windowBlurReadyState.value,
        LocalDisableHeavyShaders provides disableHeavyShaders,
        LocalThemeButtonContainer provides resolvedBtnContainer,
        LocalThemeCardContainer provides resolvedCardContainer,
        LocalThemeIconAccent provides resolvedIconAccent,
        LocalThemeTextPrimary provides resolvedTextPrimary,
        LocalThemeTextSecondary provides resolvedTextSecondary,
        LocalThemeBorderOutline provides resolvedBorderOutline,
        LocalThemeBorderSubtle provides resolvedBorderSubtle,
        LocalEffectiveCanvasColor provides Color(effectiveCanvasArgb),
        LocalIsLightSystemBars provides isLightTone,
        LocalThemeColorfulPalette provides colorfulPalette,
        LocalIsLightCanvasTone provides isLightTone,
        LocalBackgroundInfographicConfig provides backgroundInfographicConfig,
        LocalAppAnimationsEnabled provides animationsEnabled,
        LocalAppAnimationScale provides animationSpeedScale.coerceIn(0.5f, 1.5f),
        LocalSystemReducedMotion provides systemReducedMotionState.value,
        LocalOverscrollFactory provides null
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ExpressiveShapes,
            content = content
        )
    }
}
