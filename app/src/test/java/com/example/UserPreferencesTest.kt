package com.example

import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.model.UserPreferences
import com.example.ui.theme.StudioThemeCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserPreferencesTest {

    @Test
    fun testDefaultPreferencesInstantiation() {
        val prefs = UserPreferences.DEFAULT
        assertEquals(LayoutMode.TWO_IN_ONE, prefs.defaultLayoutMode)
        assertEquals(ImpositionOrder.SEQUENTIAL, prefs.defaultImpositionOrder)
        assertEquals(PaperSize.A4, prefs.defaultPaperSize)
        assertEquals(SheetOrientation.AUTO, prefs.defaultOrientation)
        assertFalse(prefs.defaultDrawMargins)
        assertEquals(0f, prefs.defaultMarginPt, 0.01f)
        assertEquals(0f, prefs.defaultSpacingPt, 0.01f)
        assertFalse(prefs.defaultShowCutLines)
        assertFalse(prefs.defaultShowBleedGuide)
        assertFalse(prefs.defaultShowSafeZoneGuide)
        assertTrue(prefs.defaultExpandOddFinalPage)
        assertTrue(prefs.defaultRotateExpandedOddPage)
    }

    @Test
    fun testPreferencesToSheetConfigConversion() {
        val customPrefs = UserPreferences(
            defaultLayoutMode = LayoutMode.FOUR_IN_ONE,
            defaultImpositionOrder = ImpositionOrder.BOOKLET,
            defaultPaperSize = PaperSize.LETTER,
            defaultOrientation = SheetOrientation.LANDSCAPE,
            defaultMarginPt = 36f,
            defaultSpacingPt = 18f,
            defaultShowPrinterSlug = true,
            defaultWatermarkText = "CONFIDENTIAL",
            defaultExpandOddFinalPage = true,
            defaultRotateExpandedOddPage = false
        )

        val config = customPrefs.toSheetConfig("Test Document")

        assertEquals(LayoutMode.FOUR_IN_ONE, config.layoutMode)
        assertEquals(ImpositionOrder.BOOKLET, config.impositionOrder)
        assertEquals(PaperSize.LETTER, config.paperSize)
        assertEquals(SheetOrientation.LANDSCAPE, config.orientation)
        assertEquals(36f, config.marginPt, 0.01f)
        assertEquals(18f, config.spacingPt, 0.01f)
        assertTrue(config.showPrinterSlug)
        assertEquals("CONFIDENTIAL", config.watermarkText)
        assertEquals("Test Document", config.documentTitle)
        assertTrue(config.expandOddFinalPage)
        assertFalse(config.rotateExpandedOddPage)
    }

    @Test
    fun testApplyPreferencesToExistingSheetConfig() {
        val existingConfig = SheetConfig(
            layoutMode = LayoutMode.ONE_IN_ONE,
            paperSize = PaperSize.A3,
            documentTitle = "Old Magazine Project"
        )

        val prefs = UserPreferences(
            defaultLayoutMode = LayoutMode.TWO_IN_ONE,
            defaultImpositionOrder = ImpositionOrder.BOOKLET,
            defaultPaperSize = PaperSize.A4,
            defaultMarginPt = 20f
        )

        val updated = prefs.applyToSheetConfig(existingConfig)

        assertEquals(LayoutMode.TWO_IN_ONE, updated.layoutMode)
        assertEquals(ImpositionOrder.BOOKLET, updated.impositionOrder)
        assertEquals(PaperSize.A4, updated.paperSize)
        assertEquals(20f, updated.marginPt, 0.01f)
        assertEquals("Old Magazine Project", updated.documentTitle)
    }

    @Test
    fun testStudioThemeCatalogHasOver100Themes() {
        val themes = StudioThemeCatalog.THEMES
        assertTrue("Theme catalog should contain at least 100 themes, got ${themes.size}", themes.size >= 100)

        // Verify ID uniqueness
        val uniqueIds = themes.map { it.id.lowercase() }.toSet()
        assertEquals("All theme IDs must be unique", themes.size, uniqueIds.size)

        // Verify all themes have valid names and categories
        for (theme in themes) {
            assertTrue("Theme ${theme.id} name should not be blank", theme.name.isNotBlank())
            assertTrue("Theme ${theme.id} category should not be blank", theme.category.isNotBlank())
            assertTrue("Theme ${theme.id} description should not be blank", theme.description.isNotBlank())
        }

        // Test theme lookup
        val tactile = StudioThemeCatalog.findThemeById("tactile_paper_craft")
        assertEquals("Tactile Paper Craft", tactile.name)

        val cyber = StudioThemeCatalog.findThemeById("cyberpunk_neon")
        assertEquals("Cyberpunk 2077", cyber.name)
        assertTrue(cyber.isDarkOnly)
    }

    @Test
    fun testInbuiltAppLocalizationDoesNotChangeSystemLocale() {
        val originalSystemLocale = java.util.Locale.getDefault()

        assertEquals("Studio Settings", com.example.util.LocaleHelper.translate("Studio Settings", "en"))
        assertEquals("Ajustes del Estudio", com.example.util.LocaleHelper.translate("Studio Settings", "es"))
        assertEquals("Paramètres du Studio", com.example.util.LocaleHelper.translate("Studio Settings", "fr"))
        assertEquals("Studio-Einstellungen", com.example.util.LocaleHelper.translate("Studio Settings", "de"))
        assertEquals("स्टूडियो सेटिंग्स", com.example.util.LocaleHelper.translate("Studio Settings", "hi"))
        assertEquals("スタジオ設定", com.example.util.LocaleHelper.translate("Studio Settings", "ja"))
        assertEquals("Configurações do Estúdio", com.example.util.LocaleHelper.translate("Studio Settings", "pt"))
        assertEquals("Настройки студии", com.example.util.LocaleHelper.translate("Studio Settings", "ru"))
        assertEquals("工作室设置", com.example.util.LocaleHelper.translate("Studio Settings", "zh"))
        assertEquals("إعدادات الاستوديو", com.example.util.LocaleHelper.translate("Studio Settings", "ar"))

        assertEquals(10, com.example.util.LocaleHelper.SUPPORTED_LOCALES.size)
        assertEquals("Brillo Tonal Dinámico", com.example.util.LocaleHelper.translate("Dynamic Tonal Glow", "es"))
        assertEquals("Brillo Tonal Estático", com.example.util.LocaleHelper.translate("Static Tonal Glow", "es"))

        // Verify system-wide default locale was never mutated
        assertEquals(originalSystemLocale, java.util.Locale.getDefault())
    }

    @Test
    fun testPrepressPresetProfilesAndSheetConfigExtensions() {
        val presets = com.example.model.PrepressPresetProfile.BUILTIN_PRESETS
        assertEquals(5, presets.size)

        val baseConfig = SheetConfig()
        val businessCards = presets.first { it.id == "business_cards_8up" }.applyTo(baseConfig)
        assertEquals(LayoutMode.EIGHT_IN_ONE, businessCards.layoutMode)
        assertEquals(ImpositionOrder.STEP_AND_REPEAT, businessCards.impositionOrder)
        assertTrue(businessCards.showCutLines)

        val calibratedConfig = businessCards.copy(
            duplexBackOffsetXMm = 1.5f,
            duplexBackOffsetYMm = -0.5f,
            qrStampText = "https://pageweaver.studio/doc",
            signatureStampText = "Approved • Prepress",
            sanitizeMetadata = true,
            pdfPassword = "secret"
        )
        assertEquals(1.5f, calibratedConfig.duplexBackOffsetXMm, 0.01f)
        assertEquals(-0.5f, calibratedConfig.duplexBackOffsetYMm, 0.01f)
        assertEquals("https://pageweaver.studio/doc", calibratedConfig.qrStampText)
        assertEquals("Approved • Prepress", calibratedConfig.signatureStampText)
        assertTrue(calibratedConfig.sanitizeMetadata)
        assertEquals("secret", calibratedConfig.pdfPassword)
    }

    @Test
    fun testCountryCurrencyWorkspaceBarsAndStorageMetricsV005() {
        assertEquals("₹", UserPreferences.currencyForCountry("IN"))
        assertEquals("£", UserPreferences.currencyForCountry("GB"))
        assertEquals("€", UserPreferences.currencyForCountry("DE"))
        assertEquals("¥", UserPreferences.currencyForCountry("JP"))
        assertEquals("$", UserPreferences.currencyForCountry("US"))

        assertEquals(
            listOf("settings", "focus_mode", "direct_print", "undo_redo", "export", "language"),
            com.example.model.WorkspaceBarItem.DEFAULT_TOP_BAR
        )
        assertEquals(null, com.example.model.WorkspaceBarItem.fromId("edit_pages"))

        val sheetDefaults = SheetConfig()
        assertFalse(sheetDefaults.drawMargins)
        assertEquals(0f, sheetDefaults.marginPt, 0.01f)
        assertEquals(0f, sheetDefaults.spacingPt, 0.01f)
        assertFalse(sheetDefaults.showCutLines)
        assertTrue(sheetDefaults.expandOddFinalPage)

        val metrics = com.example.util.StorageMetrics(apkSizeBytes = 12L * 1024L * 1024L, apkCount = 2)
        assertEquals("12.0 MB", metrics.apkFormatted)
    }

    @Test
    fun testPdfMetadataDefaultsAndPreferencesPropagation() {
        val defaultConfig = SheetConfig()
        assertEquals("ImposePrint", defaultConfig.pdfCreator)
        assertEquals("", defaultConfig.pdfAuthor)
        assertEquals("", defaultConfig.pdfKeywords)
        assertEquals("", defaultConfig.pdfSubject)

        val prefs = UserPreferences(
            defaultPdfAuthor = "Studio Press",
            defaultPdfKeywords = "prepress, booklet, cmky",
            defaultPdfSubject = "Annual Report Layout",
            defaultSanitizeMetadata = true
        )

        val fromPrefs = prefs.toSheetConfig("2026 Print Proof")
        assertEquals("2026 Print Proof", fromPrefs.documentTitle)
        assertEquals("Studio Press", fromPrefs.pdfAuthor)
        assertEquals("prepress, booklet, cmky", fromPrefs.pdfKeywords)
        assertEquals("Annual Report Layout", fromPrefs.pdfSubject)
        assertTrue(fromPrefs.sanitizeMetadata)
        assertEquals("ImposePrint", fromPrefs.pdfCreator)

        val existing = SheetConfig(documentTitle = "Custom Edition")
        val updated = prefs.applyToSheetConfig(existing)
        assertEquals("Custom Edition", updated.documentTitle)
        assertEquals("Studio Press", updated.pdfAuthor)
        assertEquals("prepress, booklet, cmky", updated.pdfKeywords)
        assertEquals("Annual Report Layout", updated.pdfSubject)
        assertTrue(updated.sanitizeMetadata)
    }

    @Test
    fun testLegacyPureBlackMigrationAndFullLightThemes() {
        val whiteBg = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
        val pureBlack = androidx.compose.ui.graphics.Color(0xFF000000)
        assertEquals(whiteBg, com.example.ui.theme.PureWhiteLightColorScheme.background)
        assertEquals(whiteBg, com.example.ui.theme.PureWhiteLightColorScheme.surface)
        assertEquals(whiteBg, com.example.ui.theme.PureWhiteLightColorScheme.surfaceContainer)

        // Legacy pure_black_dark theme cleanly migrates to studio_pro_dark with elevated dark surfaces
        assertEquals("studio_pro_dark", StudioThemeCatalog.findThemeById("pure_black_dark").id)
        assertEquals("pure_white_light", StudioThemeCatalog.findThemeById("pure_white_light").id)
        assertEquals("nordic_slate", StudioThemeCatalog.findThemeById("nordic_slate").id)
        assertEquals("custom", StudioThemeCatalog.findThemeById("custom").id)

        val migratedScheme = com.example.ui.theme.generateColorSchemeForStudioTheme(
            StudioThemeCatalog.findThemeById("pure_black_dark"),
            darkTheme = true
        )
        assertTrue(pureBlack != migratedScheme.background)
        assertTrue(pureBlack != migratedScheme.surface)
        assertTrue(migratedScheme.background != migratedScheme.surfaceContainerHighest)

        val whiteLight = com.example.ui.theme.generateColorSchemeForStudioTheme(
            StudioThemeCatalog.findThemeById("pure_white_light"),
            darkTheme = false
        )
        assertEquals(whiteBg, whiteLight.background)

        val whiteDark = com.example.ui.theme.generateColorSchemeForStudioTheme(
            StudioThemeCatalog.findThemeById("pure_white_light"),
            darkTheme = true
        )
        assertTrue(whiteDark.background != whiteBg)
        assertTrue(whiteDark.background != pureBlack)
    }

    @Test
    fun testCustomThemeConfigExpandedPaletteGeneration() {
        val customConfig = com.example.util.CustomThemeConfig(
            primary = 0xFF38BDF8,
            secondary = 0xFF34D399,
            tertiary = 0xFFF472B6,
            background = 0xFF0B1120,
            surface = 0xFF0F172A,
            surfaceVariant = 0xFF1E293B,
            buttonContainer = 0xFF1E293B,
            cardContainer = 0xFF111827,
            iconAccent = 0xFFFBBF24,
            isDark = true
        )
        val scheme = com.example.ui.theme.generateColorSchemeForCustomConfig(customConfig)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF0B1120), scheme.background)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF1E293B), scheme.surfaceContainerHighest)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF111827), scheme.surfaceContainerHigh)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF38BDF8), scheme.primary)
        assertTrue(scheme.primaryContainer != androidx.compose.ui.graphics.Color(0xFF000000))
    }

    @Test
    fun testCompleteLocalizationParityAcrossAll10Languages() {
        val maps = com.example.util.LocaleHelper.supportedTranslationMaps()
        assertEquals(9, maps.size)

        val expectedKeys = maps.getValue("de").keys
        assertTrue("Expected at least 2400 translation keys, found ${expectedKeys.size}", expectedKeys.size >= 2400)

        for ((lang, map) in maps) {
            assertEquals("Keyset mismatch for locale '$lang'", expectedKeys, map.keys)
        }

        for (lang in maps.keys) {
            val translatedDark = com.example.util.LocaleHelper.translate("Full Dark (Black)", lang)
            val translatedLight = com.example.util.LocaleHelper.translate("Full Light (White)", lang)
            val translatedColon = com.example.util.LocaleHelper.translate("Paper Size:", lang)
            val translatedComposite = com.example.util.LocaleHelper.translate("2-in-1 (Side-by-Side) Sequential", lang)

            assertTrue("Expected non-English Dark label for $lang", translatedDark != "Full Dark (Black)")
            assertTrue("Expected non-English Light label for $lang", translatedLight != "Full Light (White)")
            assertTrue("Expected trailing colon for $lang", translatedColon.endsWith(":"))
            assertTrue("Expected translated composite division method for $lang", translatedComposite != "2-in-1 (Side-by-Side) Sequential")
            assertTrue(
                "Expected translated Adaptive Dark label for $lang",
                com.example.util.LocaleHelper.translate("Adaptive Dark", lang) != "Adaptive Dark"
            )
            assertTrue(
                "Expected translated Material 3 App Blur label for $lang",
                com.example.util.LocaleHelper.translate("Material 3 App Blur", lang) != "Material 3 App Blur"
            )
            assertTrue(
                "Expected translated Code Extraction label for $lang",
                com.example.util.LocaleHelper.translate("Code Extraction", lang) != "Code Extraction"
            )
        }
    }

    @Test
    fun testWhiteThemeWcagContrastAndStudioDarkHierarchy() {
        fun contrastRatio(fg: androidx.compose.ui.graphics.Color, bg: androidx.compose.ui.graphics.Color): Float {
            val l1 = com.example.ui.theme.wcagRelativeLuminance(fg)
            val l2 = com.example.ui.theme.wcagRelativeLuminance(bg)
            val lighter = maxOf(l1, l2)
            val darker = minOf(l1, l2)
            return (lighter + 0.05f) / (darker + 0.05f)
        }

        val white = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
        val pureWhite = com.example.ui.theme.PureWhiteLightColorScheme
        assertTrue(
            "PureWhite primary contrast on #FFFFFF must be >= 4.5",
            contrastRatio(pureWhite.primary, white) >= 4.5f
        )
        assertTrue(
            "PureWhite secondary contrast on #FFFFFF must be >= 4.5",
            contrastRatio(pureWhite.secondary, white) >= 4.5f
        )
        assertTrue(
            "PureWhite tertiary contrast on #FFFFFF must be >= 4.5",
            contrastRatio(pureWhite.tertiary, white) >= 4.5f
        )
        assertTrue(
            "PureWhite outline contrast on #FFFFFF must be >= 4.5",
            contrastRatio(pureWhite.outline, white) >= 4.5f
        )
        assertTrue(
            "PureWhite onPrimaryContainer contrast must be >= 4.5",
            contrastRatio(pureWhite.onPrimaryContainer, pureWhite.primaryContainer) >= 4.5f
        )
        assertTrue(
            "PureWhite onSecondaryContainer contrast must be >= 4.5",
            contrastRatio(pureWhite.onSecondaryContainer, pureWhite.secondaryContainer) >= 4.5f
        )
        assertTrue(
            "PureWhite onTertiaryContainer contrast must be >= 4.5",
            contrastRatio(pureWhite.onTertiaryContainer, pureWhite.tertiaryContainer) >= 4.5f
        )

        val slateDark = com.example.ui.theme.generateColorSchemeForStudioTheme(
            StudioThemeCatalog.findThemeById("nordic_slate"),
            darkTheme = true
        )
        val pureBlack = androidx.compose.ui.graphics.Color(0xFF000000)
        assertTrue(pureBlack != slateDark.background)
        assertTrue(pureBlack != slateDark.surface)
        assertTrue(slateDark.surface != slateDark.surfaceContainerHighest)
    }

    @Test
    fun testAnimationPreferencesAndExpressiveMotionScaling() {
        val defaults = UserPreferences.DEFAULT
        assertTrue(defaults.animationsEnabled)
        assertEquals(1.0f, defaults.animationSpeedScale, 0.001f)

        // Short labels for Studio Settings summary rows
        assertEquals("Off", com.example.ui.components.formatAnimationSpeedShortLabel(false, 1.0f))
        assertTrue(com.example.ui.components.formatAnimationSpeedShortLabel(true, 0.65f).startsWith("On • Snappy"))
        assertTrue(com.example.ui.components.formatAnimationSpeedShortLabel(true, 1.0f).startsWith("On • Balanced"))
        assertTrue(com.example.ui.components.formatAnimationSpeedShortLabel(true, 1.35f).startsWith("On • Expressive"))

        // Duration scaling and reduced-motion zeroing
        assertEquals(0, com.example.ui.theme.ExpressiveMotion.scaledDuration(240, 1.0f, reducedMotion = true))
        assertEquals(0, com.example.ui.theme.ExpressiveMotion.scaledDuration(240, 0f, reducedMotion = false))
        assertEquals(240, com.example.ui.theme.ExpressiveMotion.scaledDuration(240, 1.0f, reducedMotion = false))
        val snappyDuration = com.example.ui.theme.ExpressiveMotion.scaledDuration(240, 0.65f, reducedMotion = false)
        val expressiveDuration = com.example.ui.theme.ExpressiveMotion.scaledDuration(240, 1.35f, reducedMotion = false)
        assertTrue("Snappy duration ($snappyDuration) should be shorter than 240ms", snappyDuration in 45 until 240)
        assertTrue("Expressive duration ($expressiveDuration) should be longer than 240ms", expressiveDuration > 240)

        // Tween and Spring specs snap instantaneously when reduced motion is enabled or speedScale <= 0
        val reducedTween = com.example.ui.theme.ExpressiveMotion.scaledTween<Float>(200, 1.0f, reducedMotion = true)
        assertTrue(reducedTween is androidx.compose.animation.core.SnapSpec)
        val zeroTween = com.example.ui.theme.ExpressiveMotion.scaledTween<Float>(200, 0f, reducedMotion = false)
        assertTrue(zeroTween is androidx.compose.animation.core.SnapSpec)

        val reducedSpring = com.example.ui.theme.ExpressiveMotion.scaledSpring<Float>(0.68f, 420f, 1.0f, reducedMotion = true)
        assertTrue(reducedSpring is androidx.compose.animation.core.SnapSpec)

        val snappySpring = com.example.ui.theme.ExpressiveMotion.scaledSpring<Float>(0.68f, 420f, 0.65f, reducedMotion = false)
                as androidx.compose.animation.core.SpringSpec
        val expressiveSpring = com.example.ui.theme.ExpressiveMotion.scaledSpring<Float>(0.68f, 420f, 1.35f, reducedMotion = false)
                as androidx.compose.animation.core.SpringSpec
        assertTrue(
            "Snappy spring stiffness (${snappySpring.stiffness}) should exceed expressive (${expressiveSpring.stiffness})",
            snappySpring.stiffness > expressiveSpring.stiffness
        )
        assertTrue(
            "Expressive spring damping (${expressiveSpring.dampingRatio}) should be bouncier than snappy (${snappySpring.dampingRatio})",
            expressiveSpring.dampingRatio < snappySpring.dampingRatio
        )

        // Transitions collapse to None when animations are turned off
        assertEquals(
            androidx.compose.animation.EnterTransition.None,
            com.example.ui.theme.expressiveSpringExpand(reducedMotion = true, speedScale = 1.0f)
        )
        assertEquals(
            androidx.compose.animation.ExitTransition.None,
            com.example.ui.theme.expressiveSpringShrink(reducedMotion = true, speedScale = 1.0f)
        )
        val disabledTransform = com.example.ui.theme.expressiveContentTransform(
            reducedMotion = true,
            speedScale = 0f,
            slideDirection = 1
        )
        assertEquals(androidx.compose.animation.EnterTransition.None, disabledTransform.targetContentEnter)
        assertEquals(androidx.compose.animation.ExitTransition.None, disabledTransform.initialContentExit)

        val activeTransform = com.example.ui.theme.expressiveContentTransform(
            reducedMotion = false,
            speedScale = 1.0f,
            slideDirection = 1
        )
        assertNotNull(activeTransform)
    }

    @Test
    fun testCropHitTestNotificationIdsAndOcrHelpers() {
        // Unified Crop corner / edge / interior hit testing
        assertEquals(
            com.example.ui.components.DragHandleType.TOP_LEFT,
            com.example.ui.components.hitTestCropDragHandle(
                touchX = 105f,
                touchY = 205f,
                boxLeftPx = 100f,
                boxTopPx = 200f,
                boxRightPx = 500f,
                boxBottomPx = 700f,
                cornerTouchRadiusPx = 30f,
                edgeTouchRadiusPx = 24f
            )
        )
        assertEquals(
            com.example.ui.components.DragHandleType.EDGE_BOTTOM,
            com.example.ui.components.hitTestCropDragHandle(
                touchX = 300f,
                touchY = 695f,
                boxLeftPx = 100f,
                boxTopPx = 200f,
                boxRightPx = 500f,
                boxBottomPx = 700f,
                cornerTouchRadiusPx = 30f,
                edgeTouchRadiusPx = 24f
            )
        )
        assertEquals(
            com.example.ui.components.DragHandleType.MOVE_BOX,
            com.example.ui.components.hitTestCropDragHandle(
                touchX = 300f,
                touchY = 450f,
                boxLeftPx = 100f,
                boxTopPx = 200f,
                boxRightPx = 500f,
                boxBottomPx = 700f,
                cornerTouchRadiusPx = 30f,
                edgeTouchRadiusPx = 24f
            )
        )

        // Print notification ID stability
        val blankId = com.example.print.PrintQueueNotificationHelper.directNotificationIdFor("")
        val namedId = com.example.print.PrintQueueNotificationHelper.directNotificationIdFor("Booklet Proof")
        assertTrue(blankId in 52000 until 56000)
        assertTrue(namedId in 52000 until 56000)
        assertEquals(
            namedId,
            com.example.print.PrintQueueNotificationHelper.directNotificationIdFor("Booklet Proof")
        )

        // OCR density & reading-order validation
        val density = com.example.util.OcrImageEnhancer.computeOptimalPdfOcrDensity(595, 842)
        assertTrue("OCR density ($density) must fall inside [2.0f, 3.8f]", density in 2.0f..3.8f)
    }
}
