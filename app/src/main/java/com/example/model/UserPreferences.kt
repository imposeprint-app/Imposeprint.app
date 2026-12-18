package com.example.model

/**
 * Global User Preferences for Page Weaver.
 * Governs defaults applied to newly created projects as well as old/existing saved drafts.
 */
data class UserPreferences(
    val defaultLayoutMode: LayoutMode = LayoutMode.TWO_IN_ONE,
    val defaultImpositionOrder: ImpositionOrder = ImpositionOrder.SEQUENTIAL,
    val defaultPaperSize: PaperSize = PaperSize.A4,
    val defaultOrientation: SheetOrientation = SheetOrientation.AUTO,
    val defaultDrawMargins: Boolean = false,
    val defaultMarginPt: Float = 0f,
    val defaultSpacingPt: Float = 0f,
    val defaultShowCutLines: Boolean = false,
    val defaultShowSheetPageNumbers: Boolean = false,
    val defaultShowOriginalBadge: Boolean = false,
    val defaultExpandOddFinalPage: Boolean = true,
    val defaultRotateExpandedOddPage: Boolean = true,
    val defaultBleedPt: Float = 0f,
    val defaultCropMarkOffsetPt: Float = 4f,
    val defaultCropMarkLengthPt: Float = 12f,
    val defaultCropMarkWeightPt: Float = 0.75f,
    val defaultSafeMarginPt: Float = 0f,
    val defaultShowSafeZoneGuide: Boolean = false,
    val defaultShowBleedGuide: Boolean = false,
    val defaultShowPrinterSlug: Boolean = false,
    val defaultWatermarkText: String = "",
    val defaultWatermarkOpacity: Float = 0.20f,
    val defaultWatermarkPosition: WatermarkPosition = WatermarkPosition.DIAGONAL,
    val defaultCostPerSheet: Float = 0.05f,
    val defaultCurrencySymbol: String = currencyForCountry(java.util.Locale.getDefault().country),
    val defaultMeasurementUnit: String = "mm", // "mm", "in", "pt"
    val autoDraftEnabled: Boolean = true,
    val uiFontScale: Float = 1.0f,
    val liquidGlowPreset: String = "obsidian",
    val homeTopBarActions: List<String> = HomeBarItem.DEFAULT_TOP_BAR,
    val homeBottomBarActions: List<String> = HomeBarItem.DEFAULT_BOTTOM_BAR,
    val workspaceTopBarActions: List<String> = WorkspaceBarItem.DEFAULT_TOP_BAR,
    val workspaceBottomBarActions: List<String> = WorkspaceBarItem.DEFAULT_BOTTOM_BAR,
    val lastExternalBackupFolderLabel: String = "",
    val defaultPdfAuthor: String = "",
    val defaultPdfKeywords: String = "",
    val defaultPdfSubject: String = "",
    val defaultSanitizeMetadata: Boolean = false,
    val workspaceLayoutConfig: WorkspaceLayoutConfig = WorkspaceLayoutConfig.DEFAULT,
    val expressiveMorphConfig: ExpressiveMorphConfig = ExpressiveMorphConfig.DEFAULT,
    val performanceTier: com.example.util.DevicePerformanceTier = com.example.util.DevicePerformanceTier.ALL_CORE_FAST,
    val animationsEnabled: Boolean = true,
    val animationSpeedScale: Float = 1.0f
) {
    /**
     * Constructs a pristine [SheetConfig] from current user preference defaults.
     */
    fun toSheetConfig(documentTitle: String = "Untitled Document"): SheetConfig {
        return SheetConfig(
            layoutMode = defaultLayoutMode,
            impositionOrder = defaultImpositionOrder,
            paperSize = defaultPaperSize,
            orientation = defaultOrientation,
            drawMargins = defaultDrawMargins,
            marginPt = defaultMarginPt,
            spacingPt = defaultSpacingPt,
            showCutLines = defaultShowCutLines,
            showSheetPageNumbers = defaultShowSheetPageNumbers,
            showOriginalBadge = defaultShowOriginalBadge,
            expandOddFinalPage = defaultExpandOddFinalPage,
            rotateExpandedOddPage = defaultRotateExpandedOddPage,
            bleedPt = defaultBleedPt,
            cropMarkOffsetPt = defaultCropMarkOffsetPt,
            cropMarkLengthPt = defaultCropMarkLengthPt,
            cropMarkWeightPt = defaultCropMarkWeightPt,
            safeMarginPt = defaultSafeMarginPt,
            showSafeZoneGuide = defaultShowSafeZoneGuide,
            showBleedGuide = defaultShowBleedGuide,
            showPrinterSlug = defaultShowPrinterSlug,
            watermarkText = defaultWatermarkText,
            watermarkOpacity = defaultWatermarkOpacity,
            watermarkPosition = defaultWatermarkPosition,
            documentTitle = documentTitle,
            sanitizeMetadata = defaultSanitizeMetadata,
            pdfAuthor = defaultPdfAuthor,
            pdfKeywords = defaultPdfKeywords,
            pdfSubject = defaultPdfSubject
        )
    }

    /**
     * Applies preferred layout, paper, margins, and prepress standards to an existing project configuration.
     */
    fun applyToSheetConfig(existing: SheetConfig): SheetConfig {
        return existing.copy(
            layoutMode = defaultLayoutMode,
            impositionOrder = defaultImpositionOrder,
            paperSize = defaultPaperSize,
            orientation = defaultOrientation,
            drawMargins = defaultDrawMargins,
            marginPt = defaultMarginPt,
            spacingPt = defaultSpacingPt,
            showCutLines = defaultShowCutLines,
            showSheetPageNumbers = defaultShowSheetPageNumbers,
            showOriginalBadge = defaultShowOriginalBadge,
            expandOddFinalPage = defaultExpandOddFinalPage,
            rotateExpandedOddPage = defaultRotateExpandedOddPage,
            bleedPt = defaultBleedPt,
            cropMarkOffsetPt = defaultCropMarkOffsetPt,
            cropMarkLengthPt = defaultCropMarkLengthPt,
            cropMarkWeightPt = defaultCropMarkWeightPt,
            safeMarginPt = defaultSafeMarginPt,
            showSafeZoneGuide = defaultShowSafeZoneGuide,
            showBleedGuide = defaultShowBleedGuide,
            showPrinterSlug = defaultShowPrinterSlug,
            watermarkText = if (defaultWatermarkText.isNotBlank()) defaultWatermarkText else existing.watermarkText,
            watermarkOpacity = defaultWatermarkOpacity,
            watermarkPosition = defaultWatermarkPosition,
            sanitizeMetadata = defaultSanitizeMetadata || existing.sanitizeMetadata,
            pdfAuthor = if (defaultPdfAuthor.isNotBlank()) defaultPdfAuthor else existing.pdfAuthor,
            pdfKeywords = if (defaultPdfKeywords.isNotBlank()) defaultPdfKeywords else existing.pdfKeywords,
            pdfSubject = if (defaultPdfSubject.isNotBlank()) defaultPdfSubject else existing.pdfSubject
        )
    }

    companion object {
        val DEFAULT = UserPreferences()

        data class CountryCurrencyOption(
            val countryCode: String,
            val countryName: String,
            val currencySymbol: String,
            val defaultSheetCost: Float
        )

        val COUNTRY_CURRENCIES = listOf(
            CountryCurrencyOption("US", "United States", "$", 0.05f),
            CountryCurrencyOption("IN", "India", "₹", 2.00f),
            CountryCurrencyOption("GB", "United Kingdom", "£", 0.04f),
            CountryCurrencyOption("EU", "Eurozone", "€", 0.05f),
            CountryCurrencyOption("JP", "Japan", "¥", 10.0f),
            CountryCurrencyOption("CN", "China", "¥", 0.50f),
            CountryCurrencyOption("KR", "South Korea", "₩", 80.0f),
            CountryCurrencyOption("RU", "Russia", "₽", 5.00f),
            CountryCurrencyOption("BR", "Brazil", "R$", 0.30f),
            CountryCurrencyOption("AE", "UAE", "AED", 0.25f),
            CountryCurrencyOption("AU", "Australia", "A$", 0.08f),
            CountryCurrencyOption("CA", "Canada", "C$", 0.07f),
            CountryCurrencyOption("CH", "Switzerland", "Fr", 0.06f)
        )

        fun currencyForCountry(countryCode: String): String {
            return when (countryCode.uppercase(java.util.Locale.ROOT)) {
                "IN" -> "₹"
                "GB" -> "£"
                "JP", "CN" -> "¥"
                "KR" -> "₩"
                "RU" -> "₽"
                "BR" -> "R$"
                "AE" -> "AED"
                "AU" -> "A$"
                "CA" -> "C$"
                "CH" -> "Fr"
                "DE", "FR", "ES", "IT", "PT", "NL", "BE", "AT", "IE", "FI", "GR", "EU" -> "€"
                else -> "$"
            }
        }
    }
}
