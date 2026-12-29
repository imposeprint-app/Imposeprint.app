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

private fun isLuminanceBright(color: Color): Boolean = isColorLuminanceBright(color)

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

// 5. Liquid OS (Sleek OLED Dark Glass Aesthetic with Crystal-Clear Contrast)
private val LiquidOSDarkColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8), // Electric Sky 400 (Contrast ratio >10.5:1 against black)
    onPrimary = Color(0xFF070D18),
    primaryContainer = Color(0x3338BDF8),
    onPrimaryContainer = Color(0xFF7DD3FC),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF070D18),
    secondaryContainer = Color(0x3338BDF8),
    onSecondaryContainer = Color(0xFF7DD3FC),
    tertiary = Color(0xFFA78BFA),
    onTertiary = Color(0xFF070D18),
    tertiaryContainer = Color(0x33818CF8),
    onTertiaryContainer = Color(0xFFDDD6FE),
    error = ErrorDark,
    onError = OnErrorDark,
    background = Color(0xFF030712),
    onBackground = Color.White,
    surface = Color(0xEE080E1A), // Smoked crystal glass base for maximum legibility
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xF20F172A),
    onSurfaceVariant = Color(0xFFCBD5E1), // High-legibility Slate 200
    surfaceContainerLowest = Color(0xFF03060E),
    surfaceContainerLow = Color(0xEB060B16),
    surfaceContainer = Color(0xEE080E1A), // Smoked dark glass for menus and dialogs
    surfaceContainerHigh = Color(0xF20F172A),
    surfaceContainerHighest = Color(0xF51E293B),
    outline = Color(0x6038BDF8),
    outlineVariant = Color(0x38FFFFFF)
)

private val LiquidOSLightColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7), // High-contrast Vivid Sky
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0369A1),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0369A1),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF6D28D9),
    error = ErrorLight,
    onError = OnErrorLight,
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xF2FFFFFF), // Frosted Ice Glass
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF334155),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xF0F1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFCBD5E1)
)

// ============================================================================
// TONAL GLOW COMPOSITION LOCALS & COLOR SCHEME ENGINE
// ============================================================================

typealias TonalMeshPhases = LiquidMeshPhases

@androidx.compose.runtime.Immutable
data class LiquidMeshPhases(
    val phase1: Float = 0f,
    val phase2: Float = 0f,
    val breathScale: Float = 1.0f,
    val intensity: Float = 0.75f,
    val tiltOffset: androidx.compose.ui.geometry.Offset = androidx.compose.ui.geometry.Offset.Zero
)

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

val LocalIsLiquidTheme = staticCompositionLocalOf { false }
val LocalLiquidGlowPreset = staticCompositionLocalOf { "liquid_glass" }
val LocalLiquidGlowIntensity = compositionLocalOf { 0.75f }
val LocalLiquidGlowIsDynamic = compositionLocalOf { true }
val LocalLiquidTiltOffset = compositionLocalOf { androidx.compose.ui.geometry.Offset.Zero }
val LocalLiquidParallaxMultiplier = compositionLocalOf { 1.0f }
val LocalLiquidBlurRadius = compositionLocalOf { 75f }
val LocalLiquidGlassOpacity = compositionLocalOf { 0.32f }
val LocalLiquidMeshPhases = compositionLocalOf { LiquidMeshPhases() }
val LocalIsLiquidLightTone = compositionLocalOf { false }

val LocalIsTonalGlowTheme get() = LocalIsLiquidTheme
val LocalTonalGlowPreset get() = LocalLiquidGlowPreset
val LocalTonalGlowIntensity get() = LocalLiquidGlowIntensity
val LocalTonalGlowIsDynamic get() = LocalLiquidGlowIsDynamic
val LocalTonalBlurRadius get() = LocalLiquidBlurRadius
val LocalTonalGlassOpacity get() = LocalLiquidGlassOpacity
val LocalIsTonalLightTone get() = LocalIsLiquidLightTone

fun getTonalGlowColorScheme(
    preset: String,
    darkTheme: Boolean,
    context: Context? = null,
    dynamicColor: Boolean = false,
    glassOpacity: Float = 0.32f,
    forceLightOverride: Boolean? = null
): ColorScheme {
    val clampedOpacity = glassOpacity.coerceIn(0.10f, 0.85f)
    val palette = getMeshGlowPalette(preset)
    val useLightTone = forceLightOverride ?: !darkTheme

    return if (useLightTone) {
        val bg = if (palette.isLightTone) palette.baseBackground else Color(0xFFF0F7FF)
        val midAlpha = (clampedOpacity * 0.58f).coerceIn(0.14f, 0.55f)
        val btnAlpha = (clampedOpacity * 0.88f).coerceIn(0.38f, 0.88f)
        val surfaceTint = Color(0xFFDCE5F2).copy(alpha = midAlpha).compositeOver(bg)
        val p = palette.primary.ensureWcagContrastOver(surfaceTint, ContrastEngine.WCAG_UI_COMPONENT_AA)
        val s = palette.secondary.ensureWcagContrastOver(surfaceTint, ContrastEngine.WCAG_UI_COMPONENT_AA)
        val t = palette.accent.ensureWcagContrastOver(surfaceTint, ContrastEngine.WCAG_UI_COMPONENT_AA)
        val pContainer = p.copy(alpha = (clampedOpacity * 0.28f).coerceIn(0.14f, 0.34f)).compositeOver(Color.White.copy(alpha = 0.86f))
        val sContainer = s.copy(alpha = (clampedOpacity * 0.24f).coerceIn(0.12f, 0.30f)).compositeOver(Color.White.copy(alpha = 0.84f))
        val tContainer = t.copy(alpha = (clampedOpacity * 0.24f).coerceIn(0.12f, 0.30f)).compositeOver(Color.White.copy(alpha = 0.84f))
        val deepInk = Color(0xFF090D16)
        val deepSlate = Color(0xFF1E293B)
        lightColorScheme(
            primary = p,
            onPrimary = if (isLuminanceBright(p)) deepInk else Color.White,
            primaryContainer = pContainer,
            onPrimaryContainer = deepInk,
            secondary = s,
            onSecondary = if (isLuminanceBright(s)) deepInk else Color.White,
            secondaryContainer = sContainer,
            onSecondaryContainer = deepInk,
            tertiary = t,
            onTertiary = if (isLuminanceBright(t)) deepInk else Color.White,
            tertiaryContainer = tContainer,
            onTertiaryContainer = deepInk,
            error = ErrorLight,
            onError = OnErrorLight,
            background = bg,
            onBackground = deepInk,
            surface = Color(0xFFDCE5F2).copy(alpha = midAlpha),
            onSurface = deepInk,
            surfaceVariant = Color(0xFFCBD5E1).copy(alpha = (midAlpha * 1.12f).coerceIn(0.18f, 0.65f)),
            onSurfaceVariant = deepSlate,
            surfaceContainerLowest = Color.White.copy(alpha = (btnAlpha * 0.78f).coerceIn(0.32f, 0.80f)),
            surfaceContainerLow = Color(0xFFE2E8F0).copy(alpha = (midAlpha * 0.95f).coerceIn(0.16f, 0.54f)),
            surfaceContainer = Color(0xFFDCE5F2).copy(alpha = midAlpha),
            surfaceContainerHigh = Color(0xFFCBD5E1).copy(alpha = (midAlpha * 1.15f).coerceIn(0.20f, 0.68f)),
            surfaceContainerHighest = Color.White.copy(alpha = btnAlpha),
            outline = p.copy(alpha = 0.62f),
            outlineVariant = Color(0xFF0F172A).copy(alpha = 0.24f)
        )
    } else {
        val bg = if (!palette.isLightTone) palette.baseBackground else Color(0xFF070D18)
        val midAlpha = (clampedOpacity * 0.80f).coerceIn(0.22f, 0.74f)
        val btnAlpha = (clampedOpacity * 0.82f).coerceIn(0.32f, 0.76f)
        val surfaceTint = Color(0xFF070C18).copy(alpha = midAlpha).compositeOver(bg)
        val p = palette.primary.ensureWcagContrastOver(surfaceTint, ContrastEngine.WCAG_UI_COMPONENT_AA)
        val s = palette.secondary.ensureWcagContrastOver(surfaceTint, ContrastEngine.WCAG_UI_COMPONENT_AA)
        val t = palette.accent.ensureWcagContrastOver(surfaceTint, ContrastEngine.WCAG_UI_COMPONENT_AA)
        val pContainer = p.copy(alpha = (clampedOpacity * 0.48f).coerceIn(0.22f, 0.48f)).compositeOver(Color(0xFF0F172A).copy(alpha = 0.84f))
        val sContainer = s.copy(alpha = (clampedOpacity * 0.42f).coerceIn(0.18f, 0.44f)).compositeOver(Color(0xFF0F172A).copy(alpha = 0.82f))
        val tContainer = t.copy(alpha = (clampedOpacity * 0.42f).coerceIn(0.18f, 0.44f)).compositeOver(Color(0xFF0F172A).copy(alpha = 0.82f))
        val surfaceBase = Color(0xFF070C18).copy(alpha = midAlpha)
        val crispWhite = Color(0xFFF8FAFC)
        val brightSilver = Color(0xFFE2E8F0)
        darkColorScheme(
            primary = p,
            onPrimary = if (isLuminanceBright(p)) Color(0xFF070D18) else Color.White,
            primaryContainer = pContainer,
            onPrimaryContainer = crispWhite,
            secondary = s,
            onSecondary = if (isLuminanceBright(s)) Color(0xFF070D18) else Color.White,
            secondaryContainer = sContainer,
            onSecondaryContainer = crispWhite,
            tertiary = t,
            onTertiary = if (isLuminanceBright(t)) Color(0xFF070D18) else Color.White,
            tertiaryContainer = tContainer,
            onTertiaryContainer = crispWhite,
            error = ErrorDark,
            onError = OnErrorDark,
            background = bg,
            onBackground = crispWhite,
            surface = surfaceBase,
            onSurface = crispWhite,
            surfaceVariant = Color(0xFF0F172A).copy(alpha = (midAlpha * 1.08f).coerceIn(0.26f, 0.80f)),
            onSurfaceVariant = brightSilver,
            surfaceContainerLowest = Color(0xFF040812).copy(alpha = (midAlpha * 0.80f).coerceIn(0.18f, 0.60f)),
            surfaceContainerLow = Color(0xFF060B16).copy(alpha = (midAlpha * 0.92f).coerceIn(0.20f, 0.68f)),
            surfaceContainer = surfaceBase,
            surfaceContainerHigh = Color(0xFF111C33).copy(alpha = (midAlpha * 1.08f).coerceIn(0.26f, 0.78f)),
            surfaceContainerHighest = Color(0xFF1E293B).copy(alpha = btnAlpha),
            outline = p.copy(alpha = 0.65f),
            outlineVariant = Color.White.copy(alpha = 0.26f)
        )
    }
}

fun getLiquidOSColorScheme(preset: String, darkTheme: Boolean, glassOpacity: Float = 0.32f): ColorScheme =
    getTonalGlowColorScheme(preset = preset, darkTheme = darkTheme, glassOpacity = glassOpacity)

fun getLiquidGlowColors(preset: String, intensity: Float = 0.75f): List<Color> {
    val alphaFactor = intensity.coerceIn(0.1f, 1.0f)
    val baseColors = when (preset.lowercase()) {
        "opal", "pearl", "frosted_pearl" -> listOf(
            Color(0xFF0284C7),
            Color(0xFF0D9488),
            Color(0xFF8B5CF6),
            Color(0xFFBAE6FD),
            Color(0xFFCCFBF1)
        )
        "celestial_dawn", "dawn", "amber_dawn" -> listOf(
            Color(0xFFD97706),
            Color(0xFFE11D48),
            Color(0xFF0284C7),
            Color(0xFFFEF3C7),
            Color(0xFFFFE4E6)
        )
        "rose_quartz", "blush", "quartz" -> listOf(
            Color(0xFFE11D48),
            Color(0xFFDB2777),
            Color(0xFF9333EA),
            Color(0xFFFFE4E6),
            Color(0xFFFCE7F3)
        )
        "mint_frost", "sage", "arctic_mint" -> listOf(
            Color(0xFF059669),
            Color(0xFF0D9488),
            Color(0xFF0284C7),
            Color(0xFFD1FAE5),
            Color(0xFFCCFBF1)
        )
        "lavender_mist", "lilac", "lavender" -> listOf(
            Color(0xFF7C3AED),
            Color(0xFF4F46E5),
            Color(0xFF0284C7),
            Color(0xFFEDE9FE),
            Color(0xFFE0E7FF)
        )
        "emerald", "forest" -> listOf(
            Color(0xFF10B981),
            Color(0xFF047857),
            Color(0xFF024E38),
            Color(0xFF01281D),
            Color(0xFF000F0B)
        )
        "liquid_glass", "glass" -> listOf(
            Color(0xFF60A5FA),
            Color(0xFF4F6DF5),
            Color(0xFF14B8A6),
            Color(0xFF1D4ED8),
            Color(0xFF0A1633)
        )
        "indigo", "nebula" -> listOf(
            Color(0xFF818CF8),
            Color(0xFF4F46E5),
            Color(0xFF312E81),
            Color(0xFF1A184B),
            Color(0xFF0A0923)
        )
        "sapphire", "oceanic" -> listOf(
            Color(0xFF38BDF8),
            Color(0xFF0284C7),
            Color(0xFF0369A1),
            Color(0xFF073A57),
            Color(0xFF021724)
        )
        "ruby", "crimson" -> listOf(
            Color(0xFFFB7185),
            Color(0xFFE11D48),
            Color(0xFF9F1239),
            Color(0xFF4C0519),
            Color(0xFF1C0109)
        )
        "amethyst", "violet" -> listOf(
            Color(0xFFC084FC),
            Color(0xFF9333EA),
            Color(0xFF6B21A8),
            Color(0xFF3B0764),
            Color(0xFF170129)
        )
        else -> listOf( // "obsidian", "midnight"
            Color(0xFF94A3B8),
            Color(0xFF475569),
            Color(0xFF1E293B),
            Color(0xFF0F172A),
            Color(0xFF050B14)
        )
    }

    return baseColors.mapIndexed { idx, color ->
        val posRatio = 1f - (idx.toFloat() / (baseColors.size - 1))
        val scaledAlpha = (posRatio * alphaFactor * 0.85f + 0.15f * alphaFactor).coerceIn(0f, 1f)
        color.copy(alpha = scaledAlpha)
    }
}

fun getLiquidBackgroundBrush(preset: String = "indigo", intensity: Float = 0.75f): Brush {
    val palette = getMeshGlowPalette(preset)
    val alphaFactor = intensity.coerceIn(0.2f, 1.0f)
    if (palette.isLightTone) {
        return Brush.radialGradient(
            colors = listOf(
                palette.primary.copy(alpha = 0.25f * alphaFactor),
                palette.secondary.copy(alpha = 0.15f * alphaFactor),
                palette.deep.copy(alpha = 0.35f),
                palette.baseBackground
            ),
            radius = 1400f
        )
    }

    val (coreColor, midColor) = when (preset.lowercase()) {
        "liquid_glass", "glass" -> Color(0xFF3B6CF5) to Color(0xFF1E3A8A)
        "emerald", "forest" -> Color(0xFF064E3B) to Color(0xFF022C22)
        "sapphire", "oceanic" -> Color(0xFF0369A1) to Color(0xFF082F49)
        "ruby", "crimson" -> Color(0xFFBE123C) to Color(0xFF4C0519)
        "amethyst", "violet" -> Color(0xFF7E22CE) to Color(0xFF3B0764)
        "obsidian", "midnight" -> Color(0xFF334155) to Color(0xFF0F172A)
        else -> Color(0xFF4338CA) to Color(0xFF1E1B4B)
    }

    return Brush.radialGradient(
        colors = listOf(
            coreColor.copy(alpha = 0.38f * alphaFactor),
            midColor.copy(alpha = 0.22f * alphaFactor),
            Color(0xFF05070B),
            Color(0xFF04060A)
        ),
        radius = 1400f
    )
}

@Composable
fun AppTheme(
    themeMode: AppThemeMode = AppThemeMode.TONAL_GLOW,
    themeId: String? = null,
    customConfig: com.example.util.CustomThemeConfig? = null,
    builtInOverrides: Map<String, com.example.util.BuiltInPaletteOverride> = emptyMap(),
    customPalettes: List<com.example.util.CustomPalettePreset> = emptyList(),
    activeCustomPaletteId: String? = null,
    themeRevision: Int = 0,
    glowPreset: String? = null,
    glowIntensity: Float = 0.75f,
    isDynamicGlow: Boolean = true,
    parallaxIntensity: Float = 1.0f,
    blurRadius: Float = 75f,
    glassOpacity: Float = 0.32f,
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
            }.getOrDefault(false)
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
                }.getOrDefault(false)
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
    val isLiquidPresetTheme = !dynamicColor && (effectiveThemeId == "liquid_os" || effectiveThemeId == "tonal_glow")
    val effectiveGlowPreset = glowPreset ?: "indigo"
    val effectiveGlowIntensity = glowIntensity.coerceIn(0.1f, 1.0f)
    val effectiveParallaxMultiplier = parallaxIntensity.coerceIn(0.0f, 1.5f)
    val effectiveBlurRadius = blurRadius.coerceIn(15f, 150f)
    val effectiveGlassOpacity = glassOpacity.coerceIn(0.08f, 0.85f)

    val masterPhase1 = 0.85f
    val masterPhase2 = 1.65f
    val masterBreathScale = 1.0f
    val tiltOffset = androidx.compose.ui.geometry.Offset.Zero

    val effectivePalette = remember(effectiveGlowPreset) { getMeshGlowPalette(effectiveGlowPreset) }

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

    val tonalGlowCanvasIsLight = remember(backgroundInfographicConfig) {
        if (backgroundInfographicConfig.tonalGlowEnabled && backgroundInfographicConfig.tonalGlowBackgroundColor != null) {
            ContrastEngine.isLightSurfaceArgb(backgroundInfographicConfig.tonalGlowBackgroundColor)
        } else {
            null
        }
    }

    // Independent Light & Dark polarity support across ALL built-in and custom palettes
    val effectiveDarkTheme = remember(
        effectiveThemeId,
        dynamicColor,
        darkTheme,
        brightnessOverride,
        customConfig,
        effectivePalette,
        resolvedCustomPreset,
        tonalGlowCanvasIsLight
    ) {
        when {
            brightnessOverride.equals("dark", ignoreCase = true) -> true
            brightnessOverride.equals("light", ignoreCase = true) -> false
            tonalGlowCanvasIsLight != null -> !tonalGlowCanvasIsLight
            !dynamicColor && isCustomTheme -> customConfig?.isDark ?: darkTheme
            !dynamicColor && isLiquidPresetTheme -> !effectivePalette.isLightTone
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
    val isLiquid = isLiquidPresetTheme

    val baseColorScheme: ColorScheme = remember(
        effectiveThemeId,
        effectiveGlowPreset,
        effectiveDarkTheme,
        dynamicColor,
        effectiveGlassOpacity,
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
            effectiveThemeId == "tonal_glow" || effectiveThemeId == "liquid_os" -> {
                val explicitLight = when {
                    tonalGlowCanvasIsLight != null -> tonalGlowCanvasIsLight
                    brightnessOverride.equals("light", ignoreCase = true) -> true
                    brightnessOverride.equals("dark", ignoreCase = true) -> false
                    else -> effectivePalette.isLightTone
                }
                getTonalGlowColorScheme(
                    preset = effectiveGlowPreset,
                    darkTheme = effectiveDarkTheme,
                    context = baseContext,
                    dynamicColor = dynamicColor,
                    glassOpacity = effectiveGlassOpacity,
                    forceLightOverride = explicitLight
                )
            }
            else -> {
                val studioTheme = StudioThemeCatalog.findThemeById(effectiveThemeId, customConfig)
                getOrCreateColorSchemeForStudioTheme(studioTheme, effectiveDarkTheme)
            }
        }
    }

    // Reconcile Background Infographic + Live Tonal Glow custom background color so light/mint/pastel
    // canvases NEVER receive white text even when the underlying palette polarity is Dark!
    val effectiveCanvasArgb = remember(baseColorScheme, backgroundInfographicConfig, isLiquid, effectivePalette) {
        val rawBgArgb = if (isLiquid) {
            effectivePalette.baseBackground.toArgbLong()
        } else {
            baseColorScheme.background.toArgbLong()
        }
        val glowBgOverride = backgroundInfographicConfig.tonalGlowBackgroundColor
        if (backgroundInfographicConfig.tonalGlowEnabled && glowBgOverride != null) {
            glowBgOverride
        } else if (glowBgOverride != null && backgroundInfographicConfig.isEnabled) {
            glowBgOverride
        } else {
            rawBgArgb
        }
    }

    val canvasIsLight = remember(effectiveCanvasArgb) {
        ContrastEngine.isLightSurfaceArgb(effectiveCanvasArgb)
    }

    val isLightTone = remember(isLiquid, effectiveDarkTheme, canvasIsLight, backgroundInfographicConfig) {
        if (backgroundInfographicConfig.tonalGlowEnabled && backgroundInfographicConfig.tonalGlowBackgroundColor != null) {
            canvasIsLight
        } else if (isLiquid) {
            when {
                brightnessOverride.equals("light", ignoreCase = true) -> true
                brightnessOverride.equals("dark", ignoreCase = true) -> false
                else -> effectivePalette.isLightTone
            }
        } else {
            !effectiveDarkTheme || canvasIsLight
        }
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

    val meshPhases = remember(masterPhase1, masterPhase2, masterBreathScale, effectiveGlowIntensity, tiltOffset) {
        LiquidMeshPhases(
            phase1 = masterPhase1,
            phase2 = masterPhase2,
            breathScale = masterBreathScale,
            intensity = effectiveGlowIntensity,
            tiltOffset = tiltOffset
        )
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
            // Let Frame #0 & initial SurfaceSyncGroup commit cleanly before activating multi-pass backdrop blur.
            androidx.compose.runtime.withFrameNanos { }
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
        LocalIsLiquidTheme provides isLiquid,
        LocalLiquidGlowPreset provides effectiveGlowPreset,
        LocalLiquidGlowIntensity provides effectiveGlowIntensity,
        LocalLiquidGlowIsDynamic provides isDynamicGlow,
        LocalLiquidTiltOffset provides tiltOffset,
        LocalLiquidParallaxMultiplier provides effectiveParallaxMultiplier,
        LocalLiquidBlurRadius provides effectiveBlurRadius,
        LocalLiquidGlassOpacity provides effectiveGlassOpacity,
        LocalLiquidMeshPhases provides meshPhases,
        LocalIsLiquidLightTone provides isLightTone,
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
