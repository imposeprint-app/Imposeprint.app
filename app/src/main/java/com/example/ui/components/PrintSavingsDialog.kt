package com.example.ui.components

import com.example.ui.theme.liquidFrostedPanel

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ComposedSheet
import com.example.model.LayoutMode
import com.example.model.SheetConfig
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveStaggeredReveal
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.ImpactGrade
import com.example.util.ImpactOptimizationAction
import com.example.util.PdfExporter
import com.example.util.PrintImpactEngine
import com.example.util.PrinterProfile
import com.example.util.tr
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrintSavingsDialog(
    originalPageCount: Int,
    composedSheetCount: Int,
    layoutLabel: String,
    composedSheets: List<ComposedSheet> = emptyList(),
    isEcoMode: Boolean = false,
    currencySymbol: String = "$",
    initialCostPerSheet: Float = 0.05f,
    config: SheetConfig = SheetConfig(isEcoMode = isEcoMode),
    onToggleEcoMode: (() -> Unit)? = null,
    onUpdateConfig: ((SheetConfig) -> Unit)? = null,
    onDismiss: () -> Unit,
    onShareSummary: (String) -> Unit
) {
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val safeSymbol = currencySymbol.ifBlank { "$" }

    fun formatMoney(amount: Float): String {
        val decimals = if (safeSymbol == "¥" || safeSymbol == "₩" || amount >= 100f) 0 else 2
        return "$safeSymbol${String.format(Locale.US, "%.${decimals}f", amount)}"
    }

    fun formatMass(grams: Double): String {
        return if (grams >= 1000.0) {
            "${String.format(Locale.US, "%.2f", grams / 1000.0)} kg"
        } else {
            "${String.format(Locale.US, "%.0f", grams)} g"
        }
    }

    fun formatCo2(grams: Double): String {
        return if (grams >= 1000.0) {
            "${String.format(Locale.US, "%.2f", grams / 1000.0)} kg CO₂e"
        } else {
            "${String.format(Locale.US, "%.0f", grams)} g CO₂e"
        }
    }

    val effectiveConfig = remember(config, isEcoMode) {
        if (config.isEcoMode != isEcoMode) config.copy(isEcoMode = isEcoMode) else config
    }

    // Raw measured ink coverage cached across bitmap sheets
    val rawInkCoveragePercent = remember(composedSheets) {
        PdfExporter.estimateInkCoveragePercent(composedSheets, isEcoMode = false)
    }

    // Adaptive cost slider bounds calibrated to user's currency unit
    val minCost = when (safeSymbol) {
        "¥", "₩" -> 1f
        "₹", "₽" -> 0.25f
        else -> 0.01f
    }
    val maxCost = when (safeSymbol) {
        "₩" -> maxOf(500f, initialCostPerSheet * 3f)
        "¥" -> maxOf(100f, initialCostPerSheet * 3f)
        "₹", "₽" -> maxOf(25f, initialCostPerSheet * 3f)
        else -> maxOf(0.50f, initialCostPerSheet * 3f)
    }
    var costPerSheet by remember(initialCostPerSheet, safeSymbol) {
        mutableFloatStateOf(initialCostPerSheet.coerceIn(minCost, maxCost))
    }

    // Smart Interactive Print Run Controls
    var printCopies by remember { mutableIntStateOf(1) }
    var isDuplexPrinting by remember(effectiveConfig.impositionOrder, composedSheetCount) {
        mutableStateOf(PrintImpactEngine.defaultDuplexForConfig(effectiveConfig, composedSheetCount))
    }
    var isRecycledPaper by remember { mutableStateOf(false) }
    var printerProfile by remember { mutableStateOf(PrinterProfile.LASER_TONER) }

    val impactReport = remember(
        originalPageCount,
        composedSheetCount,
        effectiveConfig,
        composedSheets,
        rawInkCoveragePercent,
        costPerSheet,
        printCopies,
        isDuplexPrinting,
        isRecycledPaper,
        printerProfile
    ) {
        PrintImpactEngine.calculate(
            originalPageCount = originalPageCount,
            composedSheetSides = composedSheetCount,
            config = effectiveConfig,
            composedSheets = composedSheets,
            rawInkCoveragePercent = rawInkCoveragePercent,
            costPerSheet = costPerSheet,
            copies = printCopies,
            isDuplexPrinting = isDuplexPrinting,
            isRecycledPaper = isRecycledPaper,
            printerProfile = printerProfile
        )
    }

    // Entrance KPI count-up animations
    var revealMetrics by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealMetrics = true }

    val animatedPercentSaved by animateFloatAsState(
        targetValue = if (revealMetrics) impactReport.paperReductionPercent else 0f,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "savings_percent_countup"
    )
    val animatedSheetsSaved by animateIntAsState(
        targetValue = if (revealMetrics) impactReport.physicalSheetsSaved else 0,
        animationSpec = tween(durationMillis = 640, easing = FastOutSlowInEasing),
        label = "savings_sheets_countup"
    )
    val animatedMoneySaved by animateFloatAsState(
        targetValue = if (revealMetrics) impactReport.totalMoneySaved else 0f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "savings_money_countup"
    )
    val animatedEcoScore by animateIntAsState(
        targetValue = if (revealMetrics) impactReport.ecoScore else 0,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "savings_ecoscore_countup"
    )
    val animatedInkCoverage by animateFloatAsState(
        targetValue = if (revealMetrics) impactReport.effectiveInkCoveragePercent else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "savings_ink_countup"
    )

    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val cardBorder = if (isPureWhite) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    val gradeAccent = when (impactReport.grade) {
        ImpactGrade.A_PLUS, ImpactGrade.A -> colorful.emerald
        ImpactGrade.B -> colorful.cyan
        ImpactGrade.C -> colorful.amber
        ImpactGrade.D -> colorful.coral
    }

    val shareText = buildString {
        appendLine("ImposePrint — Smart Print & Eco Impact Report")
        appendLine("• Eco Score: ${impactReport.ecoScore}/100 (${impactReport.grade.letter} — ${impactReport.grade.title})")
        appendLine("• Run Specs: $printCopies × ${effectiveConfig.paperSize.name} (${effectiveConfig.paperStockGsm}gsm, ${if (isRecycledPaper) "Recycled" else "Virgin"} Stock)")
        appendLine("• Imposition & Duplex: $layoutLabel • ${if (isDuplexPrinting) "Duplex (2-Sided)" else "Simplex (1-Sided)"} • ${printerProfile.label}")
        appendLine("• Physical Sheets Used: ${impactReport.physicalSheetsUsed} (vs ${impactReport.baselinePhysicalSheets} 1-Up Simplex)")
        appendLine("• Physical Paper Saved: ${impactReport.physicalSheetsSaved} sheets (${String.format(Locale.US, "%.1f", impactReport.paperReductionPercent)}% • ${formatMass(impactReport.paperGramsSaved)})")
        appendLine("• Ink/Toner Profile: ${String.format(Locale.US, "%.1f", impactReport.effectiveInkCoveragePercent)}% avg coverage${if (effectiveConfig.isEcoMode) " (Eco Toner -28%)" else ""}")
        appendLine("• Financial Savings: ${formatMoney(impactReport.totalMoneySaved)} (Paper: ${formatMoney(impactReport.paperMoneySaved)} + Ink: ${formatMoney(impactReport.inkMoneySaved)})")
        appendLine("• Footprint Avoided: ~${String.format(Locale.US, "%.1f", impactReport.waterLitersSaved)}L water, ${formatCo2(impactReport.co2GramsSaved)}, ${String.format(Locale.US, "%.0f", impactReport.energyWhSaved)} Wh energy")
    }

    fun applyOptimizationAction(action: ImpactOptimizationAction) {
        when (action) {
            ImpactOptimizationAction.ENABLE_ECO_TONER -> {
                if (!effectiveConfig.isEcoMode) {
                    if (onUpdateConfig != null) {
                        onUpdateConfig(effectiveConfig.copy(isEcoMode = true))
                    } else {
                        onToggleEcoMode?.invoke()
                    }
                }
            }
            ImpactOptimizationAction.ENABLE_DUPLEX -> {
                isDuplexPrinting = true
            }
            ImpactOptimizationAction.SWITCH_TO_2_IN_1 -> {
                onUpdateConfig?.invoke(effectiveConfig.copy(layoutMode = LayoutMode.TWO_IN_ONE))
            }
            ImpactOptimizationAction.SWITCH_TO_4_IN_1 -> {
                onUpdateConfig?.invoke(effectiveConfig.copy(layoutMode = LayoutMode.FOUR_IN_ONE))
            }
        }
    }

    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val studioTitleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val studioSubColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val studioDividerColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)

    FullScreenStudioDialog(
        onDismissRequest = onDismiss
    ) { dismissAnimated ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val isLandscapeStudio = maxWidth > maxHeight && maxWidth >= 560.dp

            val heroCardSection: @Composable () -> Unit = {
                StudioGlassCard(
                    cornerRadius = 24.dp,
                    accentBorder = gradeAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(if (isLandscapeStudio) 16.dp else 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (impactReport.isExpansionMode) {
                                        "+${impactReport.extraSheetsExpanded} ${tr("POSTER TILES")}"
                                    } else {
                                        "${String.format(Locale.US, "%.0f", animatedPercentSaved)}% ${tr("LESS PAPER")}"
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = gradeAccent
                                )
                                Text(
                                    text = "${impactReport.baselinePhysicalSheets} ${tr("1-Up sheets")} → ${impactReport.physicalSheetsUsed} ${tr("physical sheets")} (${printCopies}×)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = studioTitleColor.copy(alpha = 0.88f),
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }

                            // Eco Efficiency Score Pill
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = gradeAccent.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.16f),
                                border = BorderStroke(1.2.dp, gradeAccent.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("eco_score_badge")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = impactReport.grade.letter,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Black,
                                        color = gradeAccent
                                    )
                                    Text(
                                        text = "$animatedEcoScore/100",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = studioTitleColor
                                    )
                                }
                            }
                        }

                        // Smart Model Diagnosis Summary
                        Text(
                            text = impactReport.smartSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = studioSubColor,
                            lineHeight = 19.sp
                        )

                        // Animated Paper Reduction / Score Bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50))
                                .background(gradeAccent.copy(alpha = 0.16f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((animatedEcoScore / 100f).coerceIn(0.04f, 1f))
                                    .clip(RoundedCornerShape(50))
                                    .background(gradeAccent)
                            )
                        }

                        val metricsFontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
                        if (metricsFontScale >= 1.25f) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MetricPill(
                                        label = tr("Sheets Saved"),
                                        value = "$animatedSheetsSaved",
                                        subValue = formatMass(impactReport.paperGramsSaved),
                                        icon = Icons.Default.Layers,
                                        accent = colorful.cyan,
                                        modifier = Modifier.weight(1f)
                                    )
                                    MetricPill(
                                        label = tr("Total Saved"),
                                        value = formatMoney(animatedMoneySaved),
                                        subValue = "${tr("Paper")} + ${tr("Ink")}",
                                        icon = Icons.Default.AttachMoney,
                                        accent = colorful.emerald,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                MetricPill(
                                    label = tr("Slot Fill"),
                                    value = "${impactReport.slotUtilizationPercent.roundToInt()}%",
                                    subValue = "${effectiveConfig.paperSize.name} ${effectiveConfig.paperStockGsm}g",
                                    icon = Icons.Default.Print,
                                    accent = colorful.violet,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricPill(
                                    label = tr("Sheets Saved"),
                                    value = "$animatedSheetsSaved",
                                    subValue = formatMass(impactReport.paperGramsSaved),
                                    icon = Icons.Default.Layers,
                                    accent = colorful.cyan,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricPill(
                                    label = tr("Total Saved"),
                                    value = formatMoney(animatedMoneySaved),
                                    subValue = "${tr("Paper")} + ${tr("Ink")}",
                                    icon = Icons.Default.AttachMoney,
                                    accent = colorful.emerald,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricPill(
                                    label = tr("Slot Fill"),
                                    value = "${impactReport.slotUtilizationPercent.roundToInt()}%",
                                    subValue = "${effectiveConfig.paperSize.name} ${effectiveConfig.paperStockGsm}g",
                                    icon = Icons.Default.Print,
                                    accent = colorful.violet,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            val runCalibrationSection: @Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = tr("Print Run Parameters"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = studioTitleColor,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    StudioGlassCard(
                        cornerRadius = 22.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Print Copies Multiplier Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = tr("Run Volume (Copies)"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = studioTitleColor
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", impactReport.gramsPerPhysicalSheet)}g ${tr("per")} ${effectiveConfig.paperSize.name} ${tr("sheet")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = studioSubColor
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ExpressiveMorphSurface(
                                        onClick = { if (printCopies > 1) printCopies = maxOf(1, printCopies - (if (printCopies >= 20) 10 else 1)) },
                                        enabled = printCopies > 1,
                                        shape = CircleShape,
                                        color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.14f) else themedCardContainerColor(MaterialTheme.colorScheme.surface),
                                        contentColor = studioTitleColor,
                                        border = BorderStroke(1.dp, if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.22f) else cardBorder),
                                        modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).testTag("copies_minus_btn")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("−", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        }
                                    }
                                    Text(
                                        text = "${printCopies}×",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colorful.cyan
                                    )
                                    ExpressiveMorphSurface(
                                        onClick = { printCopies = (printCopies + (if (printCopies >= 20) 10 else 1)).coerceAtMost(500) },
                                        shape = CircleShape,
                                        color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.14f) else themedCardContainerColor(MaterialTheme.colorScheme.surface),
                                        contentColor = colorful.cyan,
                                        border = BorderStroke(1.dp, colorful.cyan.copy(alpha = 0.55f)),
                                        modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).testTag("copies_plus_btn")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Add, contentDescription = tr("Increase copies"), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(1, 10, 25, 50, 100, 250).forEach { preset ->
                                    val selected = printCopies == preset
                                    FilterChip(
                                        selected = selected,
                                        onClick = { printCopies = preset },
                                        colors = themedFilterChipColors(accent = colorful.cyan),
                                        border = themedFilterChipBorder(selected, colorful.cyan),
                                        label = { Text("${preset}×", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }

                            HorizontalDivider(color = studioDividerColor)

                            // Duplex vs Simplex + Virgin vs Recycled
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = isDuplexPrinting,
                                    onClick = { isDuplexPrinting = !isDuplexPrinting },
                                    colors = themedFilterChipColors(accent = colorful.emerald),
                                    border = themedFilterChipBorder(isDuplexPrinting, colorful.emerald),
                                    label = {
                                        Text(
                                            text = if (isDuplexPrinting) tr("Duplex (2-Sided)") else tr("Simplex (1-Sided)"),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    modifier = Modifier.testTag("toggle_duplex_impact")
                                )
                                FilterChip(
                                    selected = isRecycledPaper,
                                    onClick = { isRecycledPaper = !isRecycledPaper },
                                    colors = themedFilterChipColors(accent = colorful.emerald),
                                    border = themedFilterChipBorder(isRecycledPaper, colorful.emerald),
                                    leadingIcon = {
                                        Icon(Icons.Default.Eco, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    label = {
                                        Text(
                                            text = if (isRecycledPaper) tr("100% Recycled Stock") else tr("Standard Fiber"),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    modifier = Modifier.testTag("toggle_recycled_impact")
                                )
                            }

                            // Printer Technology Selector
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PrinterProfile.entries.forEach { profile ->
                                    val selected = printerProfile == profile
                                    FilterChip(
                                        selected = selected,
                                        onClick = { printerProfile = profile },
                                        colors = themedFilterChipColors(accent = colorful.violet),
                                        border = themedFilterChipBorder(selected, colorful.violet),
                                        label = { Text(tr(profile.label), fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val smartRecommendationsSection: @Composable () -> Unit = {
                if (impactReport.recommendations.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colorful.amber, modifier = Modifier.size(18.dp))
                            Text(
                                text = tr("Smart Impact Advisor"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = studioTitleColor
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            impactReport.recommendations.forEach { rec ->
                                val recAccent = when (rec.priority) {
                                    1 -> colorful.emerald
                                    2 -> colorful.cyan
                                    else -> colorful.amber
                                }
                                StudioGlassCard(
                                    cornerRadius = 20.dp,
                                    accentBorder = recAccent,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = rec.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = studioTitleColor
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = recAccent.copy(alpha = 0.20f)
                                                ) {
                                                    Text(
                                                        text = rec.gainBadge,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = recAccent,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = rec.detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = studioSubColor,
                                                lineHeight = 16.sp
                                            )
                                        }

                                        val action = rec.action
                                        if (action != null && (onUpdateConfig != null || action == ImpactOptimizationAction.ENABLE_DUPLEX || (action == ImpactOptimizationAction.ENABLE_ECO_TONER && onToggleEcoMode != null))) {
                                            ExpressiveMorphSurface(
                                                onClick = { applyOptimizationAction(action) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = recAccent.copy(alpha = 0.20f),
                                                contentColor = if (isLiquid && !isLightTone) Color.White else recAccent,
                                                border = BorderStroke(1.dp, recAccent.copy(alpha = 0.7f)),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 40.dp)
                                                    .testTag("apply_rec_${rec.id}")
                                            ) {
                                                Text(
                                                    text = tr("Apply"),
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val scenarioMatrixSection: @Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = tr("Scenario Benchmark Comparison"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = studioTitleColor,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    StudioGlassCard(
                        cornerRadius = 22.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val maxSheets = impactReport.scenarios.maxOfOrNull { it.physicalSheets }?.coerceAtLeast(1) ?: 1
                            impactReport.scenarios.forEachIndexed { idx, scenario ->
                                val barAccent = when (idx) {
                                    0 -> colorful.coral
                                    1 -> colorful.cyan
                                    else -> colorful.emerald
                                }
                                val barFraction = (scenario.physicalSheets.toFloat() / maxSheets.toFloat()).coerceIn(0.05f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = scenario.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (scenario.isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                color = studioTitleColor
                                            )
                                            if (scenario.isCurrent) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = colorful.cyan.copy(alpha = 0.20f)
                                                ) {
                                                    Text(
                                                        text = tr("Active"),
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colorful.cyan,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${scenario.physicalSheets} sh • ${formatMoney(scenario.totalCost)} • ${formatCo2(scenario.co2Grams)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = barAccent
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(barAccent.copy(alpha = 0.16f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(barFraction)
                                                .clip(RoundedCornerShape(50))
                                                .background(barAccent)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val costEstimatorSection: @Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = tr("Interactive Cost Estimator"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = studioTitleColor,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    StudioGlassCard(
                        cornerRadius = 22.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("Base Sheet Media Cost"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = studioTitleColor
                                )
                                Text(
                                    text = formatMoney(costPerSheet),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorful.amber
                                )
                            }

                            Slider(
                                value = costPerSheet.coerceIn(minCost, maxCost),
                                onValueChange = { costPerSheet = it },
                                valueRange = minCost..maxCost,
                                colors = androidx.compose.material3.SliderDefaults.colors(
                                    thumbColor = colorful.amber,
                                    activeTrackColor = colorful.amber,
                                    inactiveTrackColor = (if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.24f)
                                ),
                                modifier = Modifier.testTag("slider_cost_per_sheet")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${formatMoney(minCost)} (${tr("Low")})", fontSize = 11.5.sp, color = studioSubColor)
                                Text("${formatMoney((minCost + maxCost) / 2f)} (${tr("Avg")})", fontSize = 11.5.sp, color = studioSubColor)
                                Text("${formatMoney(maxCost)} (${tr("High")})", fontSize = 11.5.sp, color = studioSubColor)
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = studioDividerColor)
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(tr("1-Up Simplex Cost"), style = MaterialTheme.typography.bodySmall, color = studioSubColor)
                                    Text(formatMoney(impactReport.baselineTotalCost), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = colorful.coral)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(tr("Paper + Ink Saved"), style = MaterialTheme.typography.bodySmall, color = studioSubColor)
                                    Text(
                                        "${formatMoney(impactReport.paperMoneySaved)} + ${formatMoney(impactReport.inkMoneySaved)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colorful.cyan
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${tr("Current Run")}", style = MaterialTheme.typography.bodySmall, color = studioSubColor)
                                    Text(formatMoney(impactReport.imposedTotalCost), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = colorful.emerald)
                                }
                            }
                        }
                    }
                }
            }

            val environmentalSection: @Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = tr("Environmental Footprint Avoided"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = studioTitleColor,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    StudioGlassCard(
                        cornerRadius = 22.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EcoRow(
                                icon = Icons.Default.Forest,
                                accent = colorful.emerald,
                                label = tr("Paper Mass Saved"),
                                value = "${impactReport.physicalSheetsSaved} ${tr("sheets")} (${formatMass(impactReport.paperGramsSaved)})"
                            )
                            EcoRow(
                                icon = Icons.Default.WaterDrop,
                                accent = colorful.cyan,
                                label = tr("Production Water Conserved"),
                                value = "~${String.format(Locale.US, "%.1f", impactReport.waterLitersSaved)} ${tr("Liters")}"
                            )
                            EcoRow(
                                icon = Icons.Default.Eco,
                                accent = colorful.violet,
                                label = tr("Embodied Carbon Offset"),
                                value = "~${formatCo2(impactReport.co2GramsSaved)}"
                            )
                            EcoRow(
                                icon = Icons.Default.Bolt,
                                accent = colorful.amber,
                                label = tr("Print Fuser Energy Saved"),
                                value = if (impactReport.energyWhSaved >= 1000.0) {
                                    "${String.format(Locale.US, "%.2f", impactReport.energyWhSaved / 1000.0)} kWh"
                                } else {
                                    "${String.format(Locale.US, "%.0f", impactReport.energyWhSaved)} Wh"
                                }
                            )
                            EcoRow(
                                icon = Icons.Default.WaterDrop,
                                accent = colorful.coral,
                                label = tr("Measured Ink Density"),
                                value = "${String.format(Locale.US, "%.1f", animatedInkCoverage)}%${if (effectiveConfig.isEcoMode) " (-28% Eco)" else ""}"
                            )
                        }
                    }
                }
            }

            val ecoActionSection: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (onToggleEcoMode != null) {
                        FilledTonalButton(
                            onClick = onToggleEcoMode,
                            colors = themedOutlinedButtonColors(accent = colorful.emerald),
                            border = themedOutlinedButtonBorder(accent = colorful.emerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("toggle_eco_toner_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.Eco, contentDescription = null, tint = colorful.emerald, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            AnimatedContent(
                                targetState = effectiveConfig.isEcoMode,
                                transitionSpec = {
                                    fadeIn(ExpressiveMotion.navigationFade) togetherWith fadeOut(androidx.compose.animation.core.tween(100))
                                },
                                label = "eco_mode_button_label"
                            ) { ecoActive ->
                                Text(
                                    text = if (ecoActive) tr("Eco Toner Saver: ACTIVE (-28% Ink)") else tr("Enable Eco Toner Saver (-28% Ink)"),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilledTonalButton(
                            onClick = dismissAnimated,
                            colors = themedOutlinedButtonColors(accent = colorful.coral),
                            border = themedOutlinedButtonBorder(accent = colorful.coral),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(tr("Close"))
                        }

                        Button(
                            onClick = { onShareSummary(shareText) },
                            modifier = Modifier.weight(1.3f).defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = themedButtonColors(accent = colorful.cyan),
                            border = themedButtonBorder(accent = colorful.cyan)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Share Report"))
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = navBarInset)
            ) {
                // Unified Floating Studio Header
                FullScreenStudioTopBar(
                    title = tr("Smart Impact & Savings Model"),
                    subtitle = "${effectiveConfig.paperSize.name} ${effectiveConfig.paperStockGsm}gsm • ${impactReport.grade.title} ($safeSymbol)",
                    navigationIcon = Icons.Default.Close,
                    navigationContentDescription = tr("Close"),
                    onNavigateBack = dismissAnimated,
                    leadingBadgeIcon = Icons.Default.Savings,
                    leadingBadgeAccent = colorful.emerald,
                    navigationTestTag = "savings_close_button",
                    actions = {
                        StudioCircleActionButton(
                            icon = Icons.Default.Share,
                            contentDescription = tr("Share Report"),
                            tint = if (isLiquid && !isLightTone) Color.White else colorful.cyan,
                            onClick = { onShareSummary(shareText) }
                        )
                    }
                )

                if (isLandscapeStudio) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExpressiveStaggeredReveal(delayMillis = 0) { heroCardSection() }
                            ExpressiveStaggeredReveal(delayMillis = 45) { runCalibrationSection() }
                            ExpressiveStaggeredReveal(delayMillis = 90) { ecoActionSection() }
                        }

                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveStaggeredReveal(delayMillis = 30) { smartRecommendationsSection() }
                            ExpressiveStaggeredReveal(delayMillis = 65) { scenarioMatrixSection() }
                            ExpressiveStaggeredReveal(delayMillis = 100) { costEstimatorSection() }
                            ExpressiveStaggeredReveal(delayMillis = 135) { environmentalSection() }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExpressiveStaggeredReveal(delayMillis = 0) { heroCardSection() }
                        ExpressiveStaggeredReveal(delayMillis = 40) { runCalibrationSection() }
                        ExpressiveStaggeredReveal(delayMillis = 80) { smartRecommendationsSection() }
                        ExpressiveStaggeredReveal(delayMillis = 115) { scenarioMatrixSection() }
                        ExpressiveStaggeredReveal(delayMillis = 145) { costEstimatorSection() }
                        ExpressiveStaggeredReveal(delayMillis = 175) { environmentalSection() }
                        ExpressiveStaggeredReveal(delayMillis = 205) { ecoActionSection() }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    subValue: String = "",
    icon: ImageVector,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val pillTextColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val pillSubColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.54f else 0.10f)
            isPureWhite -> Color(0xFFF8FAFC)
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = pillTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = pillSubColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subValue.isNotEmpty()) {
                Text(
                    text = subValue,
                    fontSize = 9.5.sp,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EcoRow(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val rowTextColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.16f),
                border = BorderStroke(0.9.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isLiquid && !isLightTone) Color.White else accent,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = rowTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}
