package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.StudioThemeCatalog
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.ensureWcagContrastOver
import com.example.ui.theme.generateColorSchemeForStudioTheme
import com.example.ui.theme.toArgbLong
import com.example.util.PaletteAppearanceColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastEngineTest {

    @Test
    fun colorToArgbLong_extractsExact32BitArgbRatherThanShiftedValue() {
        val mint = Color(0xFF00B894)
        assertEquals(0xFF00B894L, mint.toArgbLong())

        val cyan = Color(0xFF38BDF8)
        assertEquals(0xFF38BDF8L, cyan.toArgbLong())

        val translucent = Color(0x80FFFFFF)
        assertEquals(0x80FFFFFFL, translucent.toArgbLong())
    }

    @Test
    fun wcagContrast_detectsLightMintAndDarkNavyLuminanceAccurately() {
        // Light mint pastel cyan background should never stay paired with white ink
        val mintPastelBg = 0xFFDFFAF3L
        val white = 0xFFFFFFFFL
        val darkInk = 0xFF090D16L

        assertTrue(ContrastEngine.isLightSurfaceArgb(mintPastelBg))
        val whiteOnMint = ContrastEngine.wcagContrastRatio(white, mintPastelBg)
        val darkOnMint = ContrastEngine.wcagContrastRatio(darkInk, mintPastelBg)
        assertTrue("White on pastel mint contrast ($whiteOnMint) is unreadable", whiteOnMint < 1.5f)
        assertTrue("Dark ink on pastel mint contrast ($darkOnMint) must exceed 4.5:1", darkOnMint >= 4.5f)

        // Deep obsidian navy surface should pick light ink
        val navySurface = 0xFF0B1324L
        assertFalse(ContrastEngine.isLightSurfaceArgb(navySurface))
        val pickedOnMint = Color(mintPastelBg).bestContrastingForeground()
        assertTrue(pickedOnMint.wcagContrastRatioSafe(Color(mintPastelBg)) >= 4.5f)
        assertTrue(
            "Picked ink on pastel mint should be dark",
            ContrastEngine.wcagRelativeLuminance(pickedOnMint.toArgbLong()) < 0.25f
        )

        val pickedOnNavy = Color(navySurface).bestContrastingForeground()
        assertTrue(pickedOnNavy.wcagContrastRatioSafe(Color(navySurface)) >= 4.5f)
        assertTrue(
            "Picked ink on navy should be bright",
            ContrastEngine.wcagRelativeLuminance(pickedOnNavy.toArgbLong()) > 0.65f
        )
    }

    @Test
    fun adaptColorForContrastArgb_preservesHueAndClearsWcagMinimums() {
        // White text on light sky blue must adapt cleanly to >= 4.5:1
        val lightSky = 0xFFE0F2FEL
        val adaptedWhite = ContrastEngine.adaptColorForContrastArgb(
            fgArgb = 0xFFFFFFFFL,
            bgArgb = lightSky,
            minRatio = ContrastEngine.WCAG_NORMAL_TEXT_AA
        )
        assertTrue(ContrastEngine.wcagContrastRatio(adaptedWhite, lightSky) >= 4.5f)

        // Pale cyan accent on pure white card must darken to >= 3.0:1 (and >= 4.5:1 when requested)
        val paleCyan = 0xFF7DD3FCL
        val cardWhite = 0xFFFFFFFFL
        val adaptedIcon = Color(paleCyan).ensureWcagContrastOver(Color(cardWhite), ContrastEngine.WCAG_UI_COMPONENT_AA)
        val adaptedText = Color(paleCyan).ensureWcagContrastOver(Color(cardWhite), ContrastEngine.WCAG_NORMAL_TEXT_AA)
        assertTrue(ContrastEngine.wcagContrastRatio(adaptedIcon.toArgbLong(), cardWhite) >= 3.0f)
        assertTrue(ContrastEngine.wcagContrastRatio(adaptedText.toArgbLong(), cardWhite) >= 4.5f)
    }

    @Test
    fun auditPaletteAppearance_flagsBrokenWhiteOnPastelAndFixesToFullWcagAA() {
        val broken = PaletteAppearanceColors(
            primary = 0xFF93C5FDL, // pale blue on white
            secondary = 0xFFA7F3D0L, // pale mint
            tertiary = 0xFFFDE68AL,
            iconAccent = 0xFFBAE6FDL,
            background = 0xFFE6FFFA, // pastel mint background
            surface = 0xFFFFFFFFL,
            surfaceVariant = 0xFFCCFBF1L,
            cardContainer = 0xFFF0FDFAL,
            buttonContainer = 0xFFFFFFFFL,
            textPrimary = 0xFFFFFFFFL, // broken white text on pastel mint!
            textSecondary = 0xFFE2E8F0L, // broken faint grey text!
            borderOutline = 0xFFF1F5F9L,
            borderSubtle = 0xFFF8FAFCL
        )

        val preAudit = ContrastEngine.auditPaletteAppearance(
            bgArgb = broken.background,
            surfaceArgb = broken.surface,
            cardArgb = broken.cardContainer,
            buttonArgb = broken.buttonContainer,
            primaryArgb = broken.primary,
            iconArgb = broken.iconAccent,
            textPrimaryArgb = broken.textPrimary,
            textSecondaryArgb = broken.textSecondary
        )
        assertFalse("Broken white-on-mint palette must fail audit", preAudit.passesAllAA)
        assertTrue(preAudit.issues.isNotEmpty())

        val fixed = broken.withWcagAutoFixed(isDark = false)
        val postAudit = ContrastEngine.auditPaletteAppearance(
            bgArgb = fixed.background,
            surfaceArgb = fixed.surface,
            cardArgb = fixed.cardContainer,
            buttonArgb = fixed.buttonContainer,
            primaryArgb = fixed.primary,
            iconArgb = fixed.iconAccent,
            textPrimaryArgb = fixed.textPrimary,
            textSecondaryArgb = fixed.textSecondary
        )
        assertTrue("Auto-fixed palette must pass all WCAG AA checks: ${postAudit.issues}", postAudit.passesAllAA)
    }

    @Test
    fun allBuiltInCatalogThemes_clearWcagAaInBothLightAndDarkModes() {
        for (theme in StudioThemeCatalog.THEMES) {
            for (isDark in listOf(false, true)) {
                val scheme = generateColorSchemeForStudioTheme(theme, darkTheme = isDark)
                val textOnBg = ContrastEngine.wcagContrastRatio(scheme.onBackground.toArgbLong(), scheme.background.toArgbLong())
                val textOnSurf = ContrastEngine.wcagContrastRatio(scheme.onSurface.toArgbLong(), scheme.surface.toArgbLong())
                val primaryOnBtn = ContrastEngine.wcagContrastRatio(scheme.onPrimary.toArgbLong(), scheme.primary.toArgbLong())
                val onContainerRatio = ContrastEngine.wcagContrastRatio(
                    scheme.onPrimaryContainer.toArgbLong(),
                    scheme.primaryContainer.toArgbLong()
                )
                assertTrue(
                    "Theme ${theme.id} (dark=$isDark) onBackground contrast $textOnBg < 4.5",
                    textOnBg >= 4.5f
                )
                assertTrue(
                    "Theme ${theme.id} (dark=$isDark) onSurface contrast $textOnSurf < 4.5",
                    textOnSurf >= 4.5f
                )
                assertTrue(
                    "Theme ${theme.id} (dark=$isDark) onPrimary contrast $primaryOnBtn < 4.5",
                    primaryOnBtn >= 4.5f
                )
                assertTrue(
                    "Theme ${theme.id} (dark=$isDark) onPrimaryContainer contrast $onContainerRatio < 4.5",
                    onContainerRatio >= 4.5f
                )
            }
        }
    }

    private fun Color.wcagContrastRatioSafe(bg: Color): Float =
        ContrastEngine.wcagContrastRatio(toArgbLong(), bg.toArgbLong())
}
