package com.example.util

import com.example.model.ComposedSheet
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.SheetConfig
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class PrinterProfile(
    val label: String,
    val inkCostMultiplier: Float,
    val fuserWhPerPass: Float
) {
    LASER_TONER("Laser / LED", inkCostMultiplier = 1.0f, fuserWhPerPass = 1.85f),
    INKJET("Inkjet / Tank", inkCostMultiplier = 2.4f, fuserWhPerPass = 0.35f),
    COMMERCIAL_PRESS("Offset Press", inkCostMultiplier = 0.55f, fuserWhPerPass = 1.20f)
}

enum class ImpactGrade(val letter: String, val title: String) {
    A_PLUS("A+", "Peak Prepress Sustainability"),
    A("A", "Highly Resource-Efficient"),
    B("B", "Balanced Optimization"),
    C("C", "Moderate Optimization Potential"),
    D("D", "Unoptimized Print Run")
}

enum class ImpactOptimizationAction {
    ENABLE_ECO_TONER,
    SWITCH_TO_2_IN_1,
    SWITCH_TO_4_IN_1,
    ENABLE_DUPLEX
}

data class ImpactRecommendation(
    val id: String,
    val title: String,
    val detail: String,
    val gainBadge: String,
    val priority: Int,
    val action: ImpactOptimizationAction? = null
)

data class ImpactScenario(
    val name: String,
    val physicalSheets: Int,
    val totalCost: Float,
    val co2Grams: Double,
    val waterLiters: Double,
    val isCurrent: Boolean = false
)

data class PrintImpactReport(
    val copies: Int,
    val isDuplexPrinting: Boolean,
    val isRecycledPaper: Boolean,
    val printerProfile: PrinterProfile,
    val sheetAreaM2: Double,
    val gramsPerPhysicalSheet: Double,
    val baselinePhysicalSheets: Int,
    val imposedSheetSides: Int,
    val physicalSheetsUsed: Int,
    val physicalSheetsSaved: Int,
    val extraSheetsExpanded: Int,
    val effectiveUnitsProduced: Int,
    val isExpansionMode: Boolean,
    val paperReductionPercent: Float,
    val slotUtilizationPercent: Float,
    val blankPaddingSlots: Int,
    val rawInkCoveragePercent: Float,
    val effectiveInkCoveragePercent: Float,
    val inkReductionPercent: Float,
    val inkGramsSaved: Double,
    val energyWhSaved: Double,
    val paperMoneySaved: Float,
    val inkMoneySaved: Float,
    val baselineTotalCost: Float,
    val imposedTotalCost: Float,
    val totalMoneySaved: Float,
    val paperGramsSaved: Double,
    val waterLitersSaved: Double,
    val co2GramsSaved: Double,
    val treeFractionPercent: Double,
    val ecoScore: Int,
    val grade: ImpactGrade,
    val smartSummary: String,
    val recommendations: List<ImpactRecommendation>,
    val scenarios: List<ImpactScenario>
)

/**
 * Physically-calibrated prepress environmental, material, energy, and cost impact engine.
 * Models exact paper area (m²) × GSM weight, simplex vs duplex physical sheet passes,
 * Step-and-Repeat yield, Poster Tiling expansion, blank signature padding waste,
 * measured bitmap ink coverage, printer type, and recycled vs virgin fiber LCA factors.
 */
object PrintImpactEngine {

    const val ECO_TONER_REDUCTION_FACTOR = 0.28f // 28% toner/ink reduction

    // PostScript points to meters: 1 pt = 0.0254 / 72 meters
    private const val PT_TO_METER = 0.0254 / 72.0

    // Life-cycle factors per gram of paper mass (aligned with EPA/EDF Paper Calculator averages)
    private const val CO2_G_PER_GRAM_VIRGIN_PAPER = 1.84
    private const val CO2_G_PER_GRAM_RECYCLED_PAPER = 1.15
    private const val WATER_L_PER_GRAM_VIRGIN_PAPER = 0.020
    private const val WATER_L_PER_GRAM_RECYCLED_PAPER = 0.0095
    private const val TREES_PER_KG_VIRGIN = 0.024
    private const val TREES_PER_KG_RECYCLED = 0.004

    // Grid electricity carbon intensity & toner embodied CO2
    private const val CO2_G_PER_WH = 0.42
    private const val CO2_G_PER_GRAM_TONER = 3.80
    private const val FULL_PAGE_TONER_GRAMS = 0.14 // ~0.14g toner at 100% full-bleed A4 coverage

    fun defaultDuplexForConfig(config: SheetConfig, composedSheetSides: Int): Boolean {
        return when (config.impositionOrder) {
            ImpositionOrder.BOOKLET -> true
            ImpositionOrder.POSTER_TILING,
            ImpositionOrder.POSTER_TILING_ALL,
            ImpositionOrder.MINI_ZINE_8,
            ImpositionOrder.STEP_AND_REPEAT -> false
            else -> composedSheetSides >= 2
        }
    }

    fun calculate(
        originalPageCount: Int,
        composedSheetSides: Int,
        config: SheetConfig,
        composedSheets: List<ComposedSheet> = emptyList(),
        rawInkCoveragePercent: Float = PdfExporter.estimateInkCoveragePercent(composedSheets, isEcoMode = false),
        costPerSheet: Float = 0.05f,
        copies: Int = 1,
        isDuplexPrinting: Boolean = defaultDuplexForConfig(config, composedSheetSides),
        isRecycledPaper: Boolean = false,
        printerProfile: PrinterProfile = PrinterProfile.LASER_TONER
    ): PrintImpactReport {
        val safeCopies = copies.coerceIn(1, 5000)
        val safePages = originalPageCount.coerceAtLeast(0)
        val safeSides = composedSheetSides.coerceAtLeast(0)

        // 1. Exact physical sheet dimensions & mass from PaperSize × GSM
        val widthMeters = config.paperSize.widthPt * PT_TO_METER
        val heightMeters = config.paperSize.heightPt * PT_TO_METER
        val sheetAreaM2 = (widthMeters * heightMeters).coerceAtLeast(0.01)
        val gramsPerPhysicalSheet = sheetAreaM2 * config.paperStockGsm.coerceIn(40, 400)
        val areaScaleRelToA4 = (sheetAreaM2 / 0.06237).coerceIn(0.5, 4.0)

        // 2. Analyze placed content vs blank padding slots from ComposedSheets
        val isStepAndRepeat = config.impositionOrder == ImpositionOrder.STEP_AND_REPEAT
        val isPosterExpansion = config.impositionOrder == ImpositionOrder.POSTER_TILING ||
            config.impositionOrder == ImpositionOrder.POSTER_TILING_ALL

        var totalSlots = 0
        var contentSlots = 0
        for (sheet in composedSheets) {
            for (cell in sheet.cells) {
                totalSlots++
                if (cell.pageItem != null && !cell.pageItem.isBlank) {
                    contentSlots++
                }
            }
        }
        if (totalSlots == 0 && safeSides > 0) {
            totalSlots = safeSides * config.effectivePagesPerSheet.coerceAtLeast(1)
            contentSlots = if (isStepAndRepeat) {
                if (safePages > 0) totalSlots else 0
            } else {
                safePages.coerceAtMost(totalSlots)
            }
        }
        val blankPaddingSlots = (totalSlots - contentSlots).coerceAtLeast(0)
        val slotUtilizationPercent = if (totalSlots > 0) {
            (contentSlots.toFloat() / totalSlots.toFloat() * 100f).coerceIn(0f, 100f)
        } else 100f

        // 3. Physical sheets & baseline equivalence

        val physicalSheetsPerCopy = if (safeSides == 0) 0 else if (isDuplexPrinting) {
            ceil(safeSides / 2.0).toInt()
        } else {
            safeSides
        }
        val physicalSheetsUsed = physicalSheetsPerCopy * safeCopies

        // For Step & Repeat, each filled slot is an individual print item that would otherwise take 1 sheet
        val baselineSheetsPerCopy = when {
            isStepAndRepeat -> maxOf(safePages, contentSlots)
            else -> safePages
        }
        val baselinePhysicalSheets = baselineSheetsPerCopy * safeCopies
        val effectiveUnitsProduced = baselinePhysicalSheets

        val rawDeltaSheets = baselinePhysicalSheets - physicalSheetsUsed
        val physicalSheetsSaved = rawDeltaSheets.coerceAtLeast(0)
        val extraSheetsExpanded = (-rawDeltaSheets).coerceAtLeast(0)
        val isExpansionMode = isPosterExpansion && rawDeltaSheets < 0

        val paperReductionPercent = if (baselinePhysicalSheets > 0) {
            ((physicalSheetsSaved.toFloat() / baselinePhysicalSheets.toFloat()) * 100f).coerceIn(0f, 100f)
        } else 0f

        // 4. Ink / Toner physics & savings
        val clampedRawInk = if (safePages == 0 && safeSides == 0) 0f else rawInkCoveragePercent.coerceIn(1.5f, 85f)
        val effectiveInkCoveragePercent = if (config.isEcoMode) {
            (clampedRawInk * (1f - ECO_TONER_REDUCTION_FACTOR)).coerceAtLeast(1.0f)
        } else {
            clampedRawInk
        }

        // Imposition consolidation trims redundant whitespace/border margins slightly (~6% at >= 2-Up)
        val impositionInkFactor = when {
            config.effectivePagesPerSheet >= 4 -> 0.90f
            config.effectivePagesPerSheet >= 2 -> 0.94f
            else -> 1.0f
        }
        val baselineTonerGrams = baselinePhysicalSheets * (clampedRawInk / 100.0) * FULL_PAGE_TONER_GRAMS * areaScaleRelToA4
        val imposedTonerGramsPerSide = (effectiveInkCoveragePercent / 100.0) * FULL_PAGE_TONER_GRAMS * areaScaleRelToA4 * impositionInkFactor
        val imposedTonerGrams = if (isPosterExpansion) {
            // Poster distributes source pixels across tile area rather than multiplying page ink 1:1
            imposedTonerGramsPerSide * safeSides * safeCopies
        } else {
            // Content area scales ~1/N across sheets; eco mode & margin consolidation still cut toner mass
            baselineTonerGrams * (if (config.isEcoMode) (1.0 - ECO_TONER_REDUCTION_FACTOR) else 1.0) * impositionInkFactor
        }
        val inkGramsSaved = (baselineTonerGrams - imposedTonerGrams).coerceAtLeast(0.0)
        val inkReductionPercent = if (baselineTonerGrams > 0.0) {
            ((inkGramsSaved / baselineTonerGrams) * 100.0).toFloat().coerceIn(0f, 95f)
        } else 0f

        // 5. Financial breakdown (separates paper media cost vs ink/toner consumables cost)
        val safeCostPerSheet = costPerSheet.coerceAtLeast(0f)
        // Approximate consumable ink cost as a fraction of sheet cost weighted by ink coverage and printer profile
        val baselineInkCostPerPage = safeCostPerSheet * (clampedRawInk / 15f) * 0.42f * printerProfile.inkCostMultiplier
        val paperCostRatio = 1f
        val baselinePaperCost = baselinePhysicalSheets * safeCostPerSheet * paperCostRatio
        val imposedPaperCost = physicalSheetsUsed * safeCostPerSheet * paperCostRatio
        val paperMoneySaved = (baselinePaperCost - imposedPaperCost).coerceAtLeast(0f)

        val baselineInkCost = baselinePhysicalSheets * baselineInkCostPerPage
        val imposedInkCost = baselineInkCost * (1f - (inkReductionPercent / 100f))
        val inkMoneySaved = (baselineInkCost - imposedInkCost).coerceAtLeast(0f)

        val baselineTotalCost = baselinePaperCost + baselineInkCost
        val imposedTotalCost = imposedPaperCost + imposedInkCost
        val totalMoneySaved = (baselineTotalCost - imposedTotalCost).coerceAtLeast(0f)

        // 6. Paper mass, water, CO2e, energy, and trees avoided
        val paperGramsSaved = physicalSheetsSaved * gramsPerPhysicalSheet
        val paperKgSaved = paperGramsSaved / 1000.0

        val waterFactor = if (isRecycledPaper) WATER_L_PER_GRAM_RECYCLED_PAPER else WATER_L_PER_GRAM_VIRGIN_PAPER
        val co2PaperFactor = if (isRecycledPaper) CO2_G_PER_GRAM_RECYCLED_PAPER else CO2_G_PER_GRAM_VIRGIN_PAPER
        val treeFactor = if (isRecycledPaper) TREES_PER_KG_RECYCLED else TREES_PER_KG_VIRGIN

        // Sheet feed / fuser heating Wh avoided (duplex side saves ~35% fuser idle vs separate sheet feed)
        val baselineEnergyWh = baselinePhysicalSheets * printerProfile.fuserWhPerPass.toDouble()
        val imposedEnergyWh = (physicalSheetsUsed * printerProfile.fuserWhPerPass * 0.65) +
            (safeSides * safeCopies * printerProfile.fuserWhPerPass * 0.35)
        val energyWhSaved = (baselineEnergyWh - imposedEnergyWh).coerceAtLeast(0.0)

        val waterLitersSaved = (paperGramsSaved * waterFactor) + (inkGramsSaved * 0.08)
        val co2GramsSaved = (paperGramsSaved * co2PaperFactor) +
            (energyWhSaved * CO2_G_PER_WH) +
            (inkGramsSaved * CO2_G_PER_GRAM_TONER)
        val treeFractionPercent = (paperKgSaved * treeFactor * 100.0).coerceAtLeast(0.0)

        // 7. Smart Eco Score (0..100)
        val ecoScore = computeEcoScore(
            paperReductionPercent = paperReductionPercent,
            isDuplexPrinting = isDuplexPrinting,
            isEcoMode = config.isEcoMode,
            slotUtilizationPercent = slotUtilizationPercent,
            isPosterExpansion = isExpansionMode,
            baselinePhysicalSheets = baselinePhysicalSheets
        )
        val grade = when {
            ecoScore >= 85 -> ImpactGrade.A_PLUS
            ecoScore >= 70 -> ImpactGrade.A
            ecoScore >= 50 -> ImpactGrade.B
            ecoScore >= 30 -> ImpactGrade.C
            else -> ImpactGrade.D
        }

        // 8. Actionable Smart Recommendations
        val recommendations = buildRecommendations(
            safePages = safePages,
            safeSides = safeSides,
            physicalSheetsPerCopy = physicalSheetsPerCopy,
            safeCopies = safeCopies,
            config = config,
            isDuplexPrinting = isDuplexPrinting,
            isExpansionMode = isExpansionMode,
            blankPaddingSlots = blankPaddingSlots,
            clampedRawInk = clampedRawInk,
            gramsPerPhysicalSheet = gramsPerPhysicalSheet
        )

        // 9. 3-Scenario Benchmark Matrix (1-Up Simplex vs Current vs Peak Eco)
        val peakConfig = config.copy(
            layoutMode = if (isStepAndRepeat) config.layoutMode else if (safePages >= 4) LayoutMode.FOUR_IN_ONE else LayoutMode.TWO_IN_ONE,
            isEcoMode = true
        )
        val peakPagesPerSheet = if (isPosterExpansion) 1 else peakConfig.effectivePagesPerSheet.coerceAtLeast(1)
        val peakSheetSidesPerCopy = if (safePages == 0) 0 else if (isStepAndRepeat) safePages else ceil(safePages.toDouble() / peakPagesPerSheet).toInt()
        val peakPhysicalPerCopy = if (peakSheetSidesPerCopy == 0) 0 else ceil(peakSheetSidesPerCopy / 2.0).toInt()
        val peakPhysicalSheets = peakPhysicalPerCopy * safeCopies
        val peakInkCost = baselineInkCost * (1f - ECO_TONER_REDUCTION_FACTOR) * 0.90f
        val peakTotalCost = (peakPhysicalSheets * safeCostPerSheet) + peakInkCost
        val peakLayoutLabel = when {
            isStepAndRepeat -> "${peakPagesPerSheet}-Up"
            peakPagesPerSheet >= 4 -> "4-Up"
            peakPagesPerSheet >= 2 -> "2-Up"
            else -> "1-Up"
        }

        val scenarios = listOf(
            ImpactScenario(
                name = "1-Up Simplex",
                physicalSheets = baselinePhysicalSheets,
                totalCost = baselineTotalCost,
                co2Grams = baselinePhysicalSheets * gramsPerPhysicalSheet * co2PaperFactor,
                waterLiters = baselinePhysicalSheets * gramsPerPhysicalSheet * waterFactor,
                isCurrent = (physicalSheetsUsed == baselinePhysicalSheets && !config.isEcoMode && !isDuplexPrinting)
            ),
            ImpactScenario(
                name = "Current Run",
                physicalSheets = physicalSheetsUsed,
                totalCost = imposedTotalCost,
                co2Grams = physicalSheetsUsed * gramsPerPhysicalSheet * co2PaperFactor,
                waterLiters = physicalSheetsUsed * gramsPerPhysicalSheet * waterFactor,
                isCurrent = true
            ),
            ImpactScenario(
                name = "Peak Eco ($peakLayoutLabel + Duplex)",
                physicalSheets = peakPhysicalSheets,
                totalCost = peakTotalCost,
                co2Grams = (peakPhysicalSheets * gramsPerPhysicalSheet * co2PaperFactor),
                waterLiters = (peakPhysicalSheets * gramsPerPhysicalSheet * waterFactor),
                isCurrent = (physicalSheetsUsed <= peakPhysicalSheets && config.isEcoMode)
            )
        )

        val smartSummary = buildSmartSummary(
            safePages = safePages,
            isExpansionMode = isExpansionMode,
            isStepAndRepeat = isStepAndRepeat,
            paperReductionPercent = paperReductionPercent,
            physicalSheetsSaved = physicalSheetsSaved,
            extraSheetsExpanded = extraSheetsExpanded,
            isDuplexPrinting = isDuplexPrinting,
            config = config,
            clampedRawInk = clampedRawInk,
            inkReductionPercent = inkReductionPercent
        )

        return PrintImpactReport(
            copies = safeCopies,
            isDuplexPrinting = isDuplexPrinting,
            isRecycledPaper = isRecycledPaper,
            printerProfile = printerProfile,
            sheetAreaM2 = sheetAreaM2,
            gramsPerPhysicalSheet = gramsPerPhysicalSheet,
            baselinePhysicalSheets = baselinePhysicalSheets,
            imposedSheetSides = safeSides,
            physicalSheetsUsed = physicalSheetsUsed,
            physicalSheetsSaved = physicalSheetsSaved,
            extraSheetsExpanded = extraSheetsExpanded,
            effectiveUnitsProduced = effectiveUnitsProduced,
            isExpansionMode = isExpansionMode,
            paperReductionPercent = paperReductionPercent,
            slotUtilizationPercent = slotUtilizationPercent,
            blankPaddingSlots = blankPaddingSlots,
            rawInkCoveragePercent = clampedRawInk,
            effectiveInkCoveragePercent = effectiveInkCoveragePercent,
            inkReductionPercent = inkReductionPercent,
            inkGramsSaved = inkGramsSaved,
            energyWhSaved = energyWhSaved,
            paperMoneySaved = paperMoneySaved,
            inkMoneySaved = inkMoneySaved,
            baselineTotalCost = baselineTotalCost,
            imposedTotalCost = imposedTotalCost,
            totalMoneySaved = totalMoneySaved,
            paperGramsSaved = paperGramsSaved,
            waterLitersSaved = waterLitersSaved,
            co2GramsSaved = co2GramsSaved,
            treeFractionPercent = treeFractionPercent,
            ecoScore = ecoScore,
            grade = grade,
            smartSummary = smartSummary,
            recommendations = recommendations,
            scenarios = scenarios
        )
    }

    private fun computeEcoScore(
        paperReductionPercent: Float,
        isDuplexPrinting: Boolean,
        isEcoMode: Boolean,
        slotUtilizationPercent: Float,
        isPosterExpansion: Boolean,
        baselinePhysicalSheets: Int
    ): Int {
        if (baselinePhysicalSheets <= 0) return 50
        if (isPosterExpansion) {
            return (45 + (if (isEcoMode) 25 else 0) + (slotUtilizationPercent * 0.2f).roundToInt()).coerceIn(20, 90)
        }
        val sheetPts = (paperReductionPercent / 87.5f * 48f).coerceIn(0f, 48f)
        val duplexPts = if (isDuplexPrinting) 20f else 0f
        val tonerPts = if (isEcoMode) 20f else 0f
        val slotPts = (slotUtilizationPercent / 100f * 12f).coerceIn(0f, 12f)
        return (sheetPts + duplexPts + tonerPts + slotPts).roundToInt().coerceIn(5, 100)
    }

    private fun buildSmartSummary(
        safePages: Int,
        isExpansionMode: Boolean,
        isStepAndRepeat: Boolean,
        paperReductionPercent: Float,
        physicalSheetsSaved: Int,
        extraSheetsExpanded: Int,
        isDuplexPrinting: Boolean,
        config: SheetConfig,
        clampedRawInk: Float,
        inkReductionPercent: Float
    ): String {
        if (safePages <= 0) return "Load pages to compute sheet mass, ink coverage, and carbon footprint."
        return when {
            isExpansionMode ->
                "Poster tiling expands output by +$extraSheetsExpanded sheets across ${config.paperSize.name} (${config.paperStockGsm}gsm) with -${inkReductionPercent.roundToInt()}% ink optimization."
            isStepAndRepeat ->
                "Step & Repeat maximizes ${config.paperSize.name} yield to cut sheet waste by ${paperReductionPercent.roundToInt()}% ($physicalSheetsSaved sheets avoided)."
            physicalSheetsSaved == 0 && !isDuplexPrinting ->
                "1-to-1 simplex print run saves 0 sheets right now. Pair 2-in-1 + Duplex to cut paper use by up to 75%."
            clampedRawInk >= 22f && !config.isEcoMode ->
                "Heavy ${clampedRawInk.roundToInt()}% ink density detected — enabling Eco Toner cuts cartridge cost & toner mass by 28%."
            else ->
                "${config.layoutMode.label}${if (isDuplexPrinting) " + Duplex" else ""} on ${config.paperSize.name} (${config.paperStockGsm}gsm) avoids ${paperReductionPercent.roundToInt()}% paper waste."
        }
    }

    private fun buildRecommendations(
        safePages: Int,
        safeSides: Int,
        physicalSheetsPerCopy: Int,
        safeCopies: Int,
        config: SheetConfig,
        isDuplexPrinting: Boolean,
        isExpansionMode: Boolean,
        blankPaddingSlots: Int,
        clampedRawInk: Float,
        gramsPerPhysicalSheet: Double
    ): List<ImpactRecommendation> {
        val list = mutableListOf<ImpactRecommendation>()
        if (safePages <= 0) return list

        // 1. High-density ink warning + 1-tap Eco Toner action
        if (!config.isEcoMode) {
            val priority = if (clampedRawInk >= 18f) 1 else 2
            list.add(
                ImpactRecommendation(
                    id = "rec_eco_toner",
                    title = if (clampedRawInk >= 18f) {
                        "High Ink Density (${String.format(Locale.US, "%.0f", clampedRawInk)}%)"
                    } else {
                        "Enable Eco Toner Saver"
                    },
                    detail = if (clampedRawInk >= 18f) {
                        "Dark backgrounds or scans detected. Eco Toner Saver cuts toner draw and cartridge wear significantly."
                    } else {
                        "Reduces toner/ink mass per page while keeping vector typography crisp."
                    },
                    gainBadge = "-28% Ink",
                    priority = priority,
                    action = ImpactOptimizationAction.ENABLE_ECO_TONER
                )
            )
        }

        // 2. Duplex recommendation if printing multi-side on simplex
        if (!isDuplexPrinting && safeSides >= 2 && !isExpansionMode) {
            val duplexSheets = ceil(safeSides / 2.0).toInt()
            val extraSaved = (physicalSheetsPerCopy - duplexSheets) * safeCopies
            if (extraSaved > 0) {
                val extraMassG = extraSaved * gramsPerPhysicalSheet
                list.add(
                    ImpactRecommendation(
                        id = "rec_duplex",
                        title = "Print Double-Sided (Duplex)",
                        detail = "Consolidates $safeSides sheet sides onto $duplexSheets physical sheets per copy (~${extraMassG.roundToInt()}g saved).",
                        gainBadge = "-$extraSaved Sheets",
                        priority = 1,
                        action = ImpactOptimizationAction.ENABLE_DUPLEX
                    )
                )
            }
        }

        // 3. Layout up-scaling recommendation (1-in-1 -> 2-in-1 or 4-in-1)
        if (!isExpansionMode && config.layoutMode == LayoutMode.ONE_IN_ONE && safePages >= 2) {
            list.add(
                ImpactRecommendation(
                    id = "rec_2up",
                    title = "Switch to 2-in-1 Imposition",
                    detail = "Places two pages per side cleanly, halving sheet passes and fuser power.",
                    gainBadge = "-50% Paper",
                    priority = 1,
                    action = ImpactOptimizationAction.SWITCH_TO_2_IN_1
                )
            )
        } else if (!isExpansionMode && config.layoutMode == LayoutMode.TWO_IN_ONE && safePages >= 4 && config.impositionOrder != ImpositionOrder.BOOKLET) {
            list.add(
                ImpactRecommendation(
                    id = "rec_4up",
                    title = "Upgrade to 4-in-1 Grid for Handouts",
                    detail = "Doubles density again to cut paper & mailing weight by another 50%.",
                    gainBadge = "-75% Paper",
                    priority = 2,
                    action = ImpactOptimizationAction.SWITCH_TO_4_IN_1
                )
            )
        }

        // 4. Blank signature padding advisory
        if (blankPaddingSlots >= 2 && config.impositionOrder == ImpositionOrder.BOOKLET) {
            list.add(
                ImpactRecommendation(
                    id = "rec_blank_slots",
                    title = "$blankPaddingSlots Trailing Blank Booklet Slots",
                    detail = "Saddle-stitch rounds sheets to multiples of 4. Add ${blankPaddingSlots} note pages or switch to Sequential for zero empty quadrants.",
                    gainBadge = "0 Waste Tip",
                    priority = 3,
                    action = null
                )
            )
        }

        // 5. Heavy paper stock awareness
        if (config.paperStockGsm >= 110) {
            list.add(
                ImpactRecommendation(
                    id = "rec_heavy_stock",
                    title = "Heavy Stock Impact (${config.paperStockGsm}gsm ${config.paperSize.name})",
                    detail = "Each ${config.paperSize.name} sheet weighs ${String.format(Locale.US, "%.1f", gramsPerPhysicalSheet)}g — every sheet avoided saves ${(gramsPerPhysicalSheet / 5.0).let { String.format(Locale.US, "%.1f", it) }}× standard 80gsm office paper.",
                    gainBadge = "${String.format(Locale.US, "%.1f", gramsPerPhysicalSheet)}g/sheet",
                    priority = 3,
                    action = null
                )
            )
        }

        return list.sortedBy { it.priority }.take(3)
    }
}
