package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.expressiveContentTransform
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.rememberAnimationSpeedScale
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedSettingsBorderColor
import com.example.ui.theme.themedSettingsSubCardColor
import com.example.util.tr

enum class EditorWorkflowStage(val stepNumber: String, val label: String) {
    PREPARE("1", "Prepare"),
    LAYOUT("2", "Layout"),
    OUTPUT("3", "Output")
}

/**
 * Canvas-first, ultra-slim collapsible 3-step studio workflow pill bar for PdfEditorScreen:
 *   1. Prepare (Scan / Organise / Crop / Read & OCR)
 *   2. Layout  (Paper & Margins / Bleed & Marks / Custom Grid)
 *   3. Output  (Print Station / Smart Copy / Export / Savings)
 *
 * Starts collapsed to a single 38dp stage pill so the live PDF canvas gets maximum breathing room.
 * Tapping any stage smoothly reveals its contextual action tray; tapping again or choosing a tool
 * collapses back to full canvas focus.
 *
 * Strictly obeys Page Weaver's active theme (opaque M3 / Full Dark / Full Light; glass ONLY in Liquid Glass).
 */
@Composable
fun EditorWorkflowStepperBar(
    onScanPages: () -> Unit,
    onOpenOrganiser: () -> Unit,
    onCropPage: () -> Unit,
    onOpenOcrReader: () -> Unit,
    onOpenBleedMarks: () -> Unit,
    onOpenCustomGrid: () -> Unit,
    onOpenPaperLayout: () -> Unit,
    onOpenPrintStation: () -> Unit,
    onOpenSmartCopy: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenSavings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current

    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()
    val accent = scheme.primary
    val onAccent = scheme.onPrimary
    val primaryText = if (isLiquid && !isLightTone) Color.White else scheme.onSurface
    val secondaryText = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else scheme.onSurfaceVariant
    val trackBg = themedSettingsSubCardColor()
    val hairline = themedSettingsBorderColor()

    // Collapsed by default so the live PDF sheet canvas gets maximum breathing room
    var expandedStage by remember { mutableStateOf<EditorWorkflowStage?>(null) }

    fun triggerAndCollapse(action: () -> Unit) {
        expandedStage = null
        action()
    }

    StudioGlassCard(
        cornerRadius = 18.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("editor_workflow_stepper_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Ultra-slim 1-Row 3-Stage Stepper Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(trackBg)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditorWorkflowStage.entries.forEach { stage ->
                    val selected = stage == expandedStage
                    val stageInt = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            expandedStage = if (selected) null else stage
                        },
                        interactionSource = stageInt,
                        shape = CircleShape,
                        color = if (selected) accent else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .tactileSpringPress(interactionSource = stageInt, pressedScale = 0.95f)
                            .testTag("editor_workflow_stage_${stage.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${stage.stepNumber}. ${tr(stage.label)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) onAccent else primaryText.copy(alpha = 0.86f),
                                maxLines = 1
                            )
                            Icon(
                                imageVector = if (selected) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = if (selected) onAccent else secondaryText,
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .size(13.dp)
                            )
                        }
                    }
                }
            }

            // Expandable Contextual Quick-Action Tray (only visible when a stage is opened)
            AnimatedVisibility(
                visible = expandedStage != null,
                enter = expressiveSpringExpand(reducedMotion, speedScale),
                exit = expressiveSpringShrink(reducedMotion, speedScale)
            ) {
                val activeStage = expandedStage ?: EditorWorkflowStage.OUTPUT
                AnimatedContent(
                    targetState = activeStage,
                    transitionSpec = {
                        expressiveContentTransform(
                            reducedMotion = reducedMotion,
                            speedScale = speedScale,
                            slideDirection = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                        )
                    },
                    label = "editor_workflow_stage_actions"
                ) { stage ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (stage) {
                                EditorWorkflowStage.PREPARE -> {
                                    WorkflowActionChip(
                                        label = tr("Scan"),
                                        icon = Icons.Default.DocumentScanner,
                                        bg = trackBg,
                                        fg = primaryText,
                                        iconTint = accent,
                                        border = hairline,
                                        onClick = { triggerAndCollapse(onScanPages) }
                                    )
                                    WorkflowActionChip(
                                        label = tr("Organise"),
                                        icon = Icons.Default.SwapVert,
                                        bg = trackBg,
                                        fg = primaryText,
                                        iconTint = accent,
                                        border = hairline,
                                        onClick = { triggerAndCollapse(onOpenOrganiser) }
                                    )
                                    WorkflowActionChip(
                                        label = tr("Crop"),
                                        icon = Icons.Default.Crop,
                                        bg = trackBg,
                                        fg = primaryText,
                                        iconTint = accent,
                                        border = hairline,
                                        onClick = { triggerAndCollapse(onCropPage) }
                                    )
                                    WorkflowActionChip(
                                        label = tr("Read & OCR"),
                                        icon = Icons.Default.Description,
                                        bg = trackBg,
                                        fg = primaryText,
                                        iconTint = accent,
                                        border = hairline,
                                        onClick = { triggerAndCollapse(onOpenOcrReader) }
                                    )
                                }
                                EditorWorkflowStage.LAYOUT -> {
                                    WorkflowActionChip(
                                        label = tr("Paper & Margins"),
                                        icon = Icons.AutoMirrored.Filled.MenuBook,
                                        bg = trackBg,
                                        fg = primaryText,
                                        iconTint = accent,
                                        border = hairline,
                                        onClick = { triggerAndCollapse(onOpenPaperLayout) }
                                    )
                                    WorkflowActionChip(
                                        label = tr("Bleed & Marks"),
                                        icon = Icons.Default.Tune,
                                        bg = trackBg,
                                        fg = primaryText,
                                        iconTint = accent,
                                        border = hairline,
                                        onClick = { triggerAndCollapse(onOpenBleedMarks) }
                                    )
                                    WorkflowActionChip(
                                        label = tr("Custom Grid"),
                                        icon = Icons.Default.GridView,
                                        bg = trackBg,
                                        fg = primaryText,
                                        iconTint = accent,
                                        border = hairline,
                                        onClick = { triggerAndCollapse(onOpenCustomGrid) }
                                    )
                                }
                                EditorWorkflowStage.OUTPUT -> {
                                    WorkflowActionChip(
                                        label = tr("Print Station"),
                                        icon = Icons.Default.Print,
                                        bg = accent,
                                        fg = onAccent,
                                        iconTint = onAccent,
                                        border = Color.Transparent,
                                        onClick = { triggerAndCollapse(onOpenPrintStation) }
                                    )
                                    WorkflowActionChip(
                                        label = tr("Smart Copy"),
                                        icon = Icons.Default.ContentCopy,
                                        bg = trackBg,
                                        fg = primaryText,
                                        iconTint = accent,
                                        border = hairline,
                                        onClick = { triggerAndCollapse(onOpenSmartCopy) }
                                    )
                                    WorkflowActionChip(
                                        label = tr("Export"),
                                        icon = Icons.Default.IosShare,
                                        bg = trackBg,
                                        fg = primaryText,
                                        iconTint = accent,
                                        border = hairline,
                                        onClick = { triggerAndCollapse(onOpenExport) }
                                    )
                                    WorkflowActionChip(
                                        label = tr("Savings"),
                                        icon = Icons.Default.Eco,
                                        bg = trackBg,
                                        fg = primaryText,
                                        iconTint = accent,
                                        border = hairline,
                                        onClick = { triggerAndCollapse(onOpenSavings) }
                                    )
                                }
                            }
                        }

                        // Compact Collapse Pill with full 48dp touch target
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { expandedStage = null }
                                )
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = trackBg,
                                border = BorderStroke(0.8.dp, hairline),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = tr("Collapse workflow tray"),
                                    tint = secondaryText,
                                    modifier = Modifier.padding(7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkflowActionChip(
    label: String,
    icon: ImageVector,
    bg: Color,
    fg: Color,
    iconTint: Color,
    border: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = bg,
        border = if (border != Color.Transparent) BorderStroke(0.8.dp, border) else null,
        modifier = Modifier
            .defaultMinSize(minHeight = 32.dp)
            .tactileSpringPress(interactionSource = interaction, pressedScale = 0.93f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}
