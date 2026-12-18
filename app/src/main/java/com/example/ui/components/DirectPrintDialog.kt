package com.example.ui.components

import com.example.ui.theme.liquidFrostedPanel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ComposedSheet
import com.example.model.ImpositionOrder
import com.example.model.SheetConfig
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.ExpressiveButtonGroup
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalLiquidGlowPreset
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.ensureWcagContrastOver
import com.example.ui.theme.getMeshGlowPalette
import com.example.util.PdfExporter
import com.example.util.SheetExportFilter

/**
 * Interactive Direct Print & Duplex Passes Dialog.
 *
 * Provides dedicated options to print:
 * 1. All Sheets (Complete job)
 * 2. Odd Sheets (Pass 1 - Fronts: 1, 3, 5...)
 * 3. Even Sheets (Pass 2 - Backs: 2, 4, 6...)
 * 4. Alternate (Reverse Even: ...6, 4, 2 for direct tray re-feed)
 * 5. Guided 2-Pass Manual Duplex Assistant (Step 1 -> Flip -> Step 2)
 *
 * Fully adaptive to dynamic font scaling, meeting 48dp touch targets
 * without text truncation and supporting both light and dark themes.
 */
@Composable
fun DirectPrintDialog(
    documentName: String,
    config: SheetConfig,
    sheets: List<ComposedSheet>? = null,
    sheetCount: Int = sheets?.size ?: 1,
    onPrint: (SheetExportFilter) -> Unit,
    onSharePrintPass: ((SheetExportFilter) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val liquidPreset = LocalLiquidGlowPreset.current
    val liquidPalette = remember(liquidPreset) { getMeshGlowPalette(liquidPreset) }
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current

    val primaryTextColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val dialogBorderColor = com.example.ui.theme.themedSettingsBorderColor()
    val doneGreen = colorful.emerald.ensureWcagContrastOver(MaterialTheme.colorScheme.surface, ContrastEngine.WCAG_UI_COMPONENT_AA)
    val onDoneGreen = doneGreen.bestContrastingForeground()

    val requestNotificationAndProceed = rememberPrintNotificationPermissionRequester()

    var selectedFilter by remember { mutableStateOf(SheetExportFilter.ALL) }
    var activeTab by remember { mutableIntStateOf(0) } // 0: Direct Options, 1: Duplex Guide

    // Duplex Wizard state tracking
    var pass1Done by remember { mutableStateOf(false) }
    var pass2Done by remember { mutableStateOf(false) }

    val totalSheets = (sheets?.size ?: sheetCount).coerceAtLeast(1)
    val oddCount = (totalSheets + 1) / 2
    val evenCount = totalSheets / 2

    LaunchedEffect(evenCount) {
        if (evenCount == 0 && (selectedFilter == SheetExportFilter.BACK_ONLY || selectedFilter == SheetExportFilter.REVERSE_BACK_ONLY)) {
            selectedFilter = SheetExportFilter.ALL
        }
    }

    val oddSheetLabels = remember(sheets, totalSheets) {
        if (sheets != null) {
            sheets.filterIndexed { index, _ -> index % 2 == 0 }.map { it.sheetIndex + 1 }
        } else {
            (1..totalSheets step 2).toList()
        }
    }
    val evenSheetLabels = remember(sheets, totalSheets) {
        if (sheets != null) {
            sheets.filterIndexed { index, _ -> index % 2 == 1 }.map { it.sheetIndex + 1 }
        } else {
            (2..totalSheets step 2).toList()
        }
    }
    val reverseEvenSheetLabels = remember(evenSheetLabels) { evenSheetLabels.reversed() }

    val currentTargetCount = remember(selectedFilter, totalSheets, oddCount, evenCount, sheets) {
        if (sheets != null) {
            PdfExporter.filterSheets(sheets, selectedFilter).size
        } else {
            when (selectedFilter) {
                SheetExportFilter.ALL -> totalSheets
                SheetExportFilter.FRONT_ONLY -> oddCount
                SheetExportFilter.BACK_ONLY,
                SheetExportFilter.REVERSE_BACK_ONLY -> evenCount
            }
        }
    }

    FullScreenStudioDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("direct_print_dialog")
    ) { dismissAnimated ->
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Unified Floating Studio Header (always pinned above scroll)
            FullScreenStudioTopBar(
                title = com.example.util.tr("Direct Print Options"),
                subtitle = com.example.util.tr("Spooler & Duplex Passes"),
                navigationIcon = Icons.Default.Close,
                navigationContentDescription = com.example.util.tr("Close"),
                onNavigateBack = dismissAnimated,
                leadingBadgeIcon = Icons.Default.Print,
                leadingBadgeAccent = colorful.cyan,
                navigationTestTag = "direct_print_close_button"
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.TopCenter
            ) {
                val isLandscapeWide = maxWidth > maxHeight && maxWidth >= 520.dp
                val isSmallLandscapeHeight = maxHeight < 440.dp

                val liquidPresetId = LocalLiquidGlowPreset.current
                val activeLiquidPalette = remember(liquidPresetId) { getMeshGlowPalette(liquidPresetId) }

                val docInfoBanner: @Composable () -> Unit = {
                    StudioGlassCard(
                        cornerRadius = 22.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                horizontal = if (isSmallLandscapeHeight) 12.dp else 16.dp,
                                vertical = if (isSmallLandscapeHeight) 9.dp else 12.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(if (isSmallLandscapeHeight) 6.dp else 8.dp)
                        ) {
                            Text(
                                text = documentName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PrintInfoChip(
                                    icon = Icons.Default.Layers,
                                    label = "${com.example.util.tr(config.layoutMode.label)} • ${if (config.impositionOrder == ImpositionOrder.BOOKLET) com.example.util.tr("Booklet") else config.paperSize.name}",
                                    isLiquid = isLiquid,
                                    isLightTone = isLightTone
                                )
                                PrintInfoChip(
                                    icon = Icons.Default.Reorder,
                                    label = "$totalSheets ${com.example.util.tr(if (totalSheets != 1) "sheets" else "Sheet")}",
                                    isLiquid = isLiquid,
                                    isLightTone = isLightTone
                                )
                                if (config.isEcoMode) {
                                    PrintInfoChip(
                                        icon = Icons.Default.AutoMode,
                                        label = com.example.util.tr("Eco Monochrome"),
                                        isLiquid = isLiquid,
                                        isLightTone = isLightTone,
                                        tint = colorful.emerald
                                    )
                                }
                            }
                        }
                    }
                }

                val tabSwitcher: @Composable () -> Unit = {
                    ExpressiveButtonGroup(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Item(
                            index = 0,
                            totalItems = 2,
                            isSelected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tab_direct_options")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    com.example.util.tr("Direct Passes"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1
                                )
                            }
                        }

                        Item(
                            index = 1,
                            totalItems = 2,
                            isSelected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tab_duplex_wizard")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    com.example.util.tr("Duplex Guide"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                val directAdvisoryPill: @Composable () -> Unit = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedFilter == SheetExportFilter.ALL) {
                            if (isLiquid) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            if (isLiquid) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.tertiaryContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (selectedFilter == SheetExportFilter.ALL) Icons.Default.AutoMode else Icons.Default.SwapVert,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (selectedFilter == SheetExportFilter.ALL) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = com.example.util.tr(
                                    when (selectedFilter) {
                                        SheetExportFilter.ALL -> "Standard duplex print job."
                                        SheetExportFilter.FRONT_ONLY -> "Pass 1: 1-sided odd fronts, then flip stack."
                                        SheetExportFilter.BACK_ONLY -> "Pass 2: 1-sided even backs (forward)."
                                        SheetExportFilter.REVERSE_BACK_ONLY -> "Pass 2: Reversed even backs (face-down output)."
                                    }
                                ) + " ($currentTargetCount)",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.5.sp,
                                color = if (selectedFilter == SheetExportFilter.ALL) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                val directFooterActions: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("direct_print_cancel_button")
                        ) {
                            Text(com.example.util.tr("Cancel"), fontWeight = FontWeight.SemiBold, color = secondaryTextColor)
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (onSharePrintPass != null) {
                            ExpressiveMorphSurface(
                                onClick = {
                                    if (currentTargetCount > 0) {
                                        requestNotificationAndProceed {
                                            onSharePrintPass(selectedFilter)
                                            onDismiss()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = com.example.ui.theme.themedSettingsSubCardColor(),
                                contentColor = primaryTextColor,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("direct_print_share_app_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = null,
                                        tint = colorful.violet,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = com.example.util.tr("Printer App"),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        ExpressiveMorphSurface(
                            onClick = {
                                if (currentTargetCount > 0) {
                                    requestNotificationAndProceed {
                                        onPrint(selectedFilter)
                                        onDismiss()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("direct_print_submit_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Print,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${com.example.util.tr("Print")} ${com.example.util.tr(selectedFilter.label)} ($currentTargetCount)",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                val allOptionCard: @Composable () -> Unit = {
                    PrintOptionCard(
                        title = com.example.util.tr("All Sheets"),
                        subtitle = com.example.util.tr("Complete document"),
                        badgeText = "$totalSheets ${com.example.util.tr("sheets")}",
                        sheetPreviewText = "${com.example.util.tr("Sheets")}: 1 - $totalSheets",
                        isSelected = selectedFilter == SheetExportFilter.ALL,
                        onClick = { selectedFilter = SheetExportFilter.ALL },
                        isLiquid = isLiquid,
                        isLightTone = isLightTone,
                        accentColor = colorful.cyan,
                        testTag = "option_all_sheets"
                    )
                }
                val oddOptionCard: @Composable () -> Unit = {
                    PrintOptionCard(
                        title = com.example.util.tr("Odd Sheets (Pass 1)"),
                        subtitle = com.example.util.tr("Fronts only: 1, 3, 5…"),
                        badgeText = "$oddCount ${com.example.util.tr("sheets")}",
                        sheetPreviewText = if (oddCount > 0) {
                            "${com.example.util.tr("Sheets")}: " + oddSheetLabels.joinToString(", ")
                        } else {
                            com.example.util.tr("No odd sheets")
                        },
                        isSelected = selectedFilter == SheetExportFilter.FRONT_ONLY,
                        onClick = { selectedFilter = SheetExportFilter.FRONT_ONLY },
                        isLiquid = isLiquid,
                        isLightTone = isLightTone,
                        accentColor = colorful.emerald,
                        testTag = "option_odd_sheets"
                    )
                }
                val evenOptionCard: @Composable () -> Unit = {
                    PrintOptionCard(
                        title = com.example.util.tr("Even Sheets (Pass 2 - Forward)"),
                        subtitle = com.example.util.tr("Backs forward: 2, 4, 6…"),
                        badgeText = "$evenCount ${com.example.util.tr("sheets")}",
                        sheetPreviewText = if (evenCount > 0) {
                            "${com.example.util.tr("Sheets")}: " + evenSheetLabels.joinToString(", ")
                        } else {
                            com.example.util.tr("Single-sheet job")
                        },
                        isSelected = selectedFilter == SheetExportFilter.BACK_ONLY,
                        enabled = evenCount > 0,
                        onClick = { selectedFilter = SheetExportFilter.BACK_ONLY },
                        isLiquid = isLiquid,
                        isLightTone = isLightTone,
                        accentColor = colorful.violet,
                        testTag = "option_even_sheets"
                    )
                }
                val alternateOptionCard: @Composable () -> Unit = {
                    PrintOptionCard(
                        title = com.example.util.tr("Alternate (Reverse Even)"),
                        subtitle = com.example.util.tr("Reversed backs: …6, 4, 2"),
                        badgeText = "$evenCount ${com.example.util.tr("sheets")}",
                        sheetPreviewText = if (evenCount > 0) {
                            "${com.example.util.tr("Sheets")}: " + reverseEvenSheetLabels.joinToString(", ")
                        } else {
                            com.example.util.tr("Single-sheet job")
                        },
                        isSelected = selectedFilter == SheetExportFilter.REVERSE_BACK_ONLY,
                        enabled = evenCount > 0,
                        onClick = { selectedFilter = SheetExportFilter.REVERSE_BACK_ONLY },
                        isLiquid = isLiquid,
                        isLightTone = isLightTone,
                        accentColor = colorful.amber,
                        testTag = "option_alternate_sheets"
                    )
                }

                val dpReducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
                val dpSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()

                val duplexStatusBanners: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimatedVisibility(
                            visible = pass1Done && !pass2Done,
                            enter = com.example.ui.theme.expressiveSpringExpand(dpReducedMotion, dpSpeedScale),
                            exit = com.example.ui.theme.expressiveSpringShrink(dpReducedMotion, dpSpeedScale)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isLiquid) activeLiquidPalette.secondary.copy(alpha = 0.20f) else MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, (if (isLiquid) activeLiquidPalette.primary else colorful.cyan).copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colorful.cyan, modifier = Modifier.size(20.dp))
                                    Text(
                                        com.example.util.tr("Pass 1 (Odd Sheets) sent! Collect pages, flip stack per Step 2, then print Pass 2."),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryTextColor
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = pass1Done && pass2Done,
                            enter = com.example.ui.theme.expressiveSpringExpand(dpReducedMotion, dpSpeedScale),
                            exit = com.example.ui.theme.expressiveSpringShrink(dpReducedMotion, dpSpeedScale)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isLiquid) doneGreen.copy(alpha = 0.18f) else MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(1.dp, doneGreen.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = doneGreen, modifier = Modifier.size(22.dp))
                                    Column {
                                        Text(
                                            com.example.util.tr("Manual Duplex Print Complete!"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryTextColor
                                        )
                                        Text(
                                            com.example.util.tr("Both front and back passes have been sent to your printer."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = secondaryTextColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val step1Card: @Composable () -> Unit = {
                    DuplexWizardStepCard(
                        stepNumber = 1,
                        title = com.example.util.tr("Pass 1: Print Odd Sheets (Fronts)"),
                        description = com.example.util.tr("Print fronts [1, 3, 5…] first."),
                        buttonLabel = if (pass1Done) "✓ ${com.example.util.tr("Re-print Pass 1")} ($oddCount)" else "${com.example.util.tr("Print Pass 1")} ($oddCount)",
                        isCompleted = pass1Done,
                        onAction = {
                            requestNotificationAndProceed {
                                onPrint(SheetExportFilter.FRONT_ONLY)
                                pass1Done = true
                            }
                        },
                        isLiquid = isLiquid,
                        isLightTone = isLightTone,
                        testTag = "wizard_print_odd_button"
                    )
                }

                val step2Card: @Composable () -> Unit = {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (pass1Done && !pass2Done) {
                            if (isLiquid) activeLiquidPalette.secondary.copy(alpha = if (isLightTone) 0.16f else 0.28f) else MaterialTheme.colorScheme.primaryContainer
                        } else {
                            com.example.ui.theme.themedSettingsSubCardColor()
                        },
                        border = BorderStroke(
                            if (pass1Done && !pass2Done) 2.dp else 1.dp,
                            if (pass1Done && !pass2Done) (if (isLiquid) activeLiquidPalette.primary else colorful.cyan) else dialogBorderColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isLiquid && !isLightTone) activeLiquidPalette.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.RotateRight,
                                        contentDescription = null,
                                        tint = colorful.amber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = com.example.util.tr("Step 2: Flip the Printed Stack"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryTextColor
                                )
                                Text(
                                    text = com.example.util.tr("Flip stack blank-side up without rotating left/right, then re-insert into feed tray."),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }
                    }
                }

                val step3Card: @Composable () -> Unit = {
                    val step3SurfaceBg = com.example.ui.theme.themedSettingsSubCardColor()
                    val stdBtnBg = if (isLiquid && !isLightTone) activeLiquidPalette.primary.copy(alpha = 0.34f) else MaterialTheme.colorScheme.primaryContainer
                    val stdBtnFg = stdBtnBg.bestContrastingForeground(MaterialTheme.colorScheme.onPrimaryContainer)
                    val altBtnBg = if (isLiquid && !isLightTone) activeLiquidPalette.secondary.copy(alpha = 0.56f) else MaterialTheme.colorScheme.primary
                    val altBtnFg = altBtnBg.bestContrastingForeground(MaterialTheme.colorScheme.onPrimary)
                    val badgeSurfaceBg = if (pass2Done) doneGreen else if (isLiquid && !isLightTone) activeLiquidPalette.primary.copy(alpha = 0.32f) else MaterialTheme.colorScheme.primaryContainer
                    val badgeSurfaceFg = badgeSurfaceBg.bestContrastingForeground()

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = step3SurfaceBg,
                        border = BorderStroke(
                            if (pass1Done && !pass2Done) 2.dp else 1.dp,
                            if (pass1Done && !pass2Done) colorful.cyan else dialogBorderColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = badgeSurfaceBg,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        if (pass2Done) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = badgeSurfaceFg, modifier = Modifier.size(15.dp))
                                        } else {
                                            Text(
                                                text = "3",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = badgeSurfaceFg
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = com.example.util.tr("Step 3: Print Even Sheets (Backs)"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryTextColor
                                )
                            }

                            Text(
                                text = com.example.util.tr("Choose back order for your tray:"),
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.5.sp,
                                color = secondaryTextColor
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExpressiveMorphSurface(
                                    onClick = {
                                        requestNotificationAndProceed {
                                            onPrint(SheetExportFilter.BACK_ONLY)
                                            pass2Done = true
                                        }
                                    },
                                    enabled = evenCount > 0,
                                    shape = RoundedCornerShape(12.dp),
                                    color = stdBtnBg,
                                    contentColor = stdBtnFg,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("wizard_print_even_standard")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(com.example.util.tr("Standard Even"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text("${com.example.util.tr("Forward")} [2, 4, 6…]", fontSize = 10.sp)
                                    }
                                }

                                ExpressiveMorphSurface(
                                    onClick = {
                                        requestNotificationAndProceed {
                                            onPrint(SheetExportFilter.REVERSE_BACK_ONLY)
                                            pass2Done = true
                                        }
                                    },
                                    enabled = evenCount > 0,
                                    shape = RoundedCornerShape(12.dp),
                                    color = altBtnBg,
                                    contentColor = altBtnFg,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("wizard_print_even_alternate")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(com.example.util.tr("Alternate (Reverse)"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text("${com.example.util.tr("Tray Feed")} […6, 4, 2]", fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                val wizardFooterActions: @Composable () -> Unit = {
                    val finishBtnBg = if (pass1Done && pass2Done) doneGreen else MaterialTheme.colorScheme.primary
                    val finishBtnFg = finishBtnBg.bestContrastingForeground(MaterialTheme.colorScheme.onPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = dismissAnimated,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("wizard_cancel_button")
                        ) {
                            Text(com.example.util.tr("Cancel"), fontWeight = FontWeight.SemiBold, color = secondaryTextColor)
                        }

                        ExpressiveMorphSurface(
                            onClick = dismissAnimated,
                            shape = RoundedCornerShape(16.dp),
                            color = finishBtnBg,
                            contentColor = finishBtnFg,
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("wizard_finish_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (pass1Done && pass2Done) Icons.Default.Check else Icons.Default.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = com.example.util.tr(if (pass1Done && pass2Done) "Done" else "Close Guide"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                    }
                }

                val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                if (isLandscapeWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1020.dp)
                            .padding(
                                start = if (isSmallLandscapeHeight) 10.dp else 16.dp,
                                end = if (isSmallLandscapeHeight) 10.dp else 16.dp,
                                top = if (isSmallLandscapeHeight) 4.dp else 8.dp,
                                bottom = navBottomPad + (if (isSmallLandscapeHeight) 8.dp else 14.dp)
                            ),
                        horizontalArrangement = Arrangement.spacedBy(if (isSmallLandscapeHeight) 10.dp else 14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.42f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(if (isSmallLandscapeHeight) 8.dp else 10.dp)
                        ) {
                            docInfoBanner()
                            tabSwitcher()
                            if (activeTab == 0) {
                                directAdvisoryPill()
                                directFooterActions()
                            } else {
                                duplexStatusBanners()
                                wizardFooterActions()
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.58f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (activeTab == 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) { allOptionCard() }
                                    Box(modifier = Modifier.weight(1f)) { oddOptionCard() }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) { evenOptionCard() }
                                    Box(modifier = Modifier.weight(1f)) { alternateOptionCard() }
                                }
                            } else {
                                step1Card()
                                step2Card()
                                step3Card()
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = navBottomPad + 18.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        docInfoBanner()
                        tabSwitcher()
                        if (activeTab == 0) {
                            allOptionCard()
                            oddOptionCard()
                            evenOptionCard()
                            alternateOptionCard()
                            directAdvisoryPill()
                            directFooterActions()
                        } else {
                            duplexStatusBanners()
                            step1Card()
                            step2Card()
                            step3Card()
                            wizardFooterActions()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrintOptionCard(
    title: String,
    subtitle: String,
    badgeText: String,
    sheetPreviewText: String,
    isSelected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    isLiquid: Boolean,
    isLightTone: Boolean,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    testTag: String
) {
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val primaryText = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    val backgroundColor = when {
        isPureWhite -> if (isSelected) accentColor.copy(alpha = 0.08f) else Color.White
        !enabled -> com.example.ui.theme.themedSettingsSubCardColor().copy(alpha = 0.55f)
        isSelected -> if (isLiquid) accentColor.copy(alpha = if (isLightTone) 0.18f else 0.24f) else MaterialTheme.colorScheme.primaryContainer
        else -> com.example.ui.theme.themedSettingsSubCardColor()
    }
    val safeAccent = accentColor.ensureWcagContrastOver(MaterialTheme.colorScheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val onSafeAccent = safeAccent.bestContrastingForeground()

    val borderColor = when {
        isSelected -> safeAccent
        else -> com.example.ui.theme.themedSettingsBorderColor()
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Radio Indicator
            Surface(
                shape = CircleShape,
                color = if (isSelected) safeAccent else Color.Transparent,
                border = BorderStroke(2.dp, if (isSelected) safeAccent else secondaryText.copy(alpha = 0.65f)),
                modifier = Modifier.size(22.dp)
            ) {
                if (isSelected) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = onSafeAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) primaryText else primaryText.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) safeAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) safeAccent else secondaryText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.5.sp,
                    color = if (enabled) secondaryText else secondaryText.copy(alpha = 0.55f)
                )

                Text(
                    text = sheetPreviewText,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) safeAccent else secondaryText.copy(alpha = 0.80f)
                )
            }
        }
    }
}

@Composable
private fun DuplexWizardStepCard(
    stepNumber: Int,
    title: String,
    description: String,
    buttonLabel: String,
    isCompleted: Boolean = false,
    onAction: () -> Unit,
    isLiquid: Boolean,
    isLightTone: Boolean,
    testTag: String
) {
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val stepLiquidPreset = LocalLiquidGlowPreset.current
    val stepLiquidPalette = remember(stepLiquidPreset) { getMeshGlowPalette(stepLiquidPreset) }
    val primaryText = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val doneGreen = colorful.emerald.ensureWcagContrastOver(MaterialTheme.colorScheme.surface, ContrastEngine.WCAG_UI_COMPONENT_AA)
    val badgeBg = if (isCompleted) doneGreen else if (isLiquid && !isLightTone) stepLiquidPalette.primary.copy(alpha = 0.30f) else MaterialTheme.colorScheme.primaryContainer
    val badgeFg = badgeBg.bestContrastingForeground(MaterialTheme.colorScheme.onPrimaryContainer)
    val btnBg = if (isCompleted) doneGreen else if (isLiquid && !isLightTone) stepLiquidPalette.secondary.copy(alpha = 0.52f) else MaterialTheme.colorScheme.primary
    val btnFg = btnBg.bestContrastingForeground(MaterialTheme.colorScheme.onPrimary)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = com.example.ui.theme.themedSettingsSubCardColor(),
        border = BorderStroke(
            1.dp,
            if (isCompleted) doneGreen.copy(alpha = 0.70f) else com.example.ui.theme.themedSettingsBorderColor()
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (isCompleted) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = badgeFg, modifier = Modifier.size(15.dp))
                        } else {
                            Text(
                                text = "$stepNumber",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = badgeFg
                            )
                        }
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 12.sp,
                color = secondaryText
            )

            ExpressiveMorphSurface(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                color = btnBg,
                contentColor = btnFg,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag(testTag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Default.Check else Icons.Default.Print,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(buttonLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun PrintInfoChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isLiquid: Boolean,
    isLightTone: Boolean = false,
    tint: Color? = null
) {
    val defaultText = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant
    val safeTint = tint?.ensureWcagContrastOver(MaterialTheme.colorScheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA) ?: defaultText

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.14f) else com.example.ui.theme.themedSettingsBorderColor()
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = safeTint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = safeTint
            )
        }
    }
}
