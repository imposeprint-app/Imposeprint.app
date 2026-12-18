package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.print.PreflightIssue
import com.example.print.PreflightQuickAction
import com.example.print.PreflightSeverity
import com.example.print.PrintPreflightReport
import com.example.print.PrintRecipe
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.ExpressiveAlertDialog
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.ensureWcagContrastOver
import com.example.ui.theme.tactileSpringPress
import com.example.util.tr
import kotlin.math.cos
import kotlin.math.sin

/**
 * Horizontal 1-tap Print Studio Recipes strip + Save Recipe action.
 * Strictly obeys Page Weaver's active theme (opaque M3 / Full Dark / Full Light; glass ONLY in Liquid Glass).
 */
@Composable
internal fun PrintRecipesStrip(
    recipes: List<PrintRecipe>,
    activeRecipeId: String?,
    onApplyRecipe: (PrintRecipe) -> Unit,
    onDeleteCustomRecipe: (String) -> Unit,
    onRequestSaveRecipe: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val accent = scheme.primary.ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val onAccent = accent.bestContrastingForeground(scheme.onPrimary)
    val primaryText = if (isLiquid && !isLightTone) Color.White else scheme.onSurface
    val secondaryText = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else scheme.onSurfaceVariant
    val hairline = com.example.ui.theme.themedSettingsBorderColor()

    StudioGlassCard(
        cornerRadius = 22.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tr("Print Recipes"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                }
                val saveInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onRequestSaveRecipe,
                    interactionSource = saveInteraction,
                    shape = CircleShape,
                    color = if (isLiquid) accent.copy(alpha = if (isLightTone) 0.14f else 0.24f) else scheme.primaryContainer,
                    modifier = Modifier
                        .tactileSpringPress(interactionSource = saveInteraction, pressedScale = 0.93f)
                        .testTag("print_recipe_save_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = if (isLiquid) accent else scheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = tr("Save Current"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isLiquid) accent else scheme.onPrimaryContainer
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                recipes.forEach { recipe ->
                    val isSelected = recipe.id == activeRecipeId
                    val chipInteraction = remember { MutableInteractionSource() }
                    val chipBg = if (isSelected) accent else com.example.ui.theme.themedSettingsSubCardColor()
                    val chipText = if (isSelected) onAccent else primaryText
                    val chipSubText = if (isSelected) {
                        chipText.copy(alpha = 0.82f)
                    } else {
                        secondaryText
                    }
                    Surface(
                        onClick = { onApplyRecipe(recipe) },
                        interactionSource = chipInteraction,
                        shape = RoundedCornerShape(14.dp),
                        color = chipBg,
                        border = BorderStroke(
                            width = if (isSelected) 0.dp else 0.8.dp,
                            color = if (isSelected) Color.Transparent else hairline
                        ),
                        modifier = Modifier
                            .tactileSpringPress(interactionSource = chipInteraction, pressedScale = 0.94f)
                            .testTag("print_recipe_chip_${recipe.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            if (!recipe.isBuiltIn) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = chipText,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = tr(recipe.name),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = chipText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = recipe.summaryTag(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = chipSubText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!recipe.isBuiltIn) {
                                IconButton(
                                    onClick = { onDeleteCustomRecipe(recipe.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = tr("Delete Recipe"),
                                        tint = chipSubText,
                                        modifier = Modifier.size(14.dp)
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

/**
 * Expandable Pre-Flight Inspector card showing real-time ink, tray, paper-size, booklet padding,
 * monochrome, and simplex-vs-duplex checks before printing.
 */
@Composable
internal fun PrintPreflightCard(
    report: PrintPreflightReport,
    onQuickAction: (PreflightQuickAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val accent = scheme.primary.ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val primaryText = if (isLiquid && !isLightTone) Color.White else scheme.onSurface
    val secondaryText = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else scheme.onSurfaceVariant

    val positiveColor = (if (isLightTone) Color(0xFF15803D) else Color(0xFF34D399))
        .ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val warnColor = (if (isLightTone) Color(0xFFB45309) else Color(0xFFFBBF24))
        .ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)
    val alertColor = scheme.error.ensureWcagContrastOver(scheme.surface, ContrastEngine.WCAG_NORMAL_TEXT_AA)

    val statusTint = when (report.highestSeverity) {
        PreflightSeverity.OK -> positiveColor
        PreflightSeverity.WARNING -> warnColor
        PreflightSeverity.ALERT -> alertColor
    }
    var expanded by remember(report.issues.size, report.highestSeverity) {
        mutableStateOf(report.highestSeverity == PreflightSeverity.ALERT)
    }

    if (report.isAllClear) {
        Surface(
            shape = CircleShape,
            color = statusTint.copy(alpha = 0.11f),
            border = BorderStroke(0.8.dp, statusTint.copy(alpha = 0.34f)),
            modifier = modifier
                .fillMaxWidth()
                .testTag("print_preflight_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = statusTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = tr("Pre-Flight Ready"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusTint,
                    maxLines = 1
                )
                Text(
                    text = "· ${tr("Paper, layout & printer checked")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        return
    }

    StudioGlassCard(
        cornerRadius = 18.dp,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("print_preflight_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val headerInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = { if (report.issues.isNotEmpty()) expanded = !expanded },
                enabled = report.issues.isNotEmpty(),
                interactionSource = headerInteraction,
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = statusTint.copy(alpha = 0.14f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (report.highestSeverity) {
                                    PreflightSeverity.OK -> Icons.Default.CheckCircle
                                    PreflightSeverity.WARNING -> Icons.Default.WarningAmber
                                    PreflightSeverity.ALERT -> Icons.Default.ErrorOutline
                                },
                                contentDescription = null,
                                tint = statusTint,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                report.issues.size == 1 -> report.issues.first().title
                                else -> "${report.issues.size} ${tr("Pre-Flight Checks")}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (!expanded) report.issues.first().detail else tr("Tap an action below to resolve before printing"),
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = tr("Toggle Pre-Flight Details"),
                        tint = secondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded && report.issues.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    report.issues.forEach { issue ->
                        PreflightIssueRow(
                            issue = issue,
                            accent = accent,
                            warnColor = warnColor,
                            alertColor = alertColor,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            isLiquid = isLiquid,
                            onAction = { onQuickAction(issue.quickAction) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreflightIssueRow(
    issue: PreflightIssue,
    accent: Color,
    warnColor: Color,
    alertColor: Color,
    primaryText: Color,
    secondaryText: Color,
    isLiquid: Boolean,
    onAction: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val tint = if (issue.severity == PreflightSeverity.ALERT) alertColor else warnColor
    val rowBg = if (isLiquid) tint.copy(alpha = 0.12f) else com.example.ui.theme.themedSettingsSubCardColor()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = rowBg,
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.36f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (issue.severity == PreflightSeverity.ALERT) Icons.Default.ErrorOutline else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = issue.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
                Text(
                    text = issue.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText
                )
            }
            if (issue.actionLabel != null && issue.quickAction != PreflightQuickAction.NONE) {
                val btnInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onAction,
                    interactionSource = btnInteraction,
                    shape = CircleShape,
                    color = accent,
                    modifier = Modifier.tactileSpringPress(interactionSource = btnInteraction, pressedScale = 0.93f)
                ) {
                    Text(
                        text = tr(issue.actionLabel),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent.bestContrastingForeground(scheme.onPrimary),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/**
 * Dialog to save the user's current Print Station configuration as a named reusable Print Recipe.
 */
@Composable
internal fun SavePrintRecipeDialog(
    summaryPreview: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = tr("Save Print Recipe"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = summaryPreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(36) },
                    label = { Text(tr("Recipe Name")) },
                    placeholder = { Text(tr("e.g. A5 Booklet Ink Saver")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_print_recipe_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim().ifBlank { "Custom Recipe" }) },
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("save_print_recipe_confirm")
            ) {
                Text(tr("Save"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(tr("Cancel"))
            }
        }
    )
}

/**
 * Guided 2-Step Manual Duplex Wizard inside Print Station for single-sided Wi-Fi printers
 * (such as HP Ink Tank 410 / DeskJet / EcoTank simplex models).
 *
 * Step 1: Prints Front (Odd) sheets straight to the printer.
 * Animated Flip Diagram: Shows exact paper stack flip direction for Long-Edge vs Short-Edge binding.
 * Step 2: Prints Back (Even) sheets once the user reloads the paper stack.
 */
@Composable
internal fun GuidedManualDuplexDialog(
    printerName: String,
    totalSheets: Int,
    initialShortEdgeFlip: Boolean,
    isPrintingStep: Boolean,
    stepStatusMessage: String?,
    onPrintFrontPass: (shortEdge: Boolean) -> Unit,
    onPrintBackPass: (shortEdge: Boolean, reverseBackOrder: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val frontCount = (totalSheets + 1) / 2
    val backCount = totalSheets / 2

    var shortEdgeFlip by remember { mutableStateOf(initialShortEdgeFlip) }
    var reverseBackOrder by remember { mutableStateOf(false) }
    var frontSent by remember { mutableStateOf(false) }

    ExpressiveAlertDialog(
        onDismissRequest = { if (!isPrintingStep) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.Flip,
                contentDescription = null,
                tint = accent
            )
        },
        title = {
            Text(
                text = tr("Guided Manual 2-Sided"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "${tr("Printer")}: $printerName • $frontCount ${tr("front")} + $backCount ${tr("back")} ${tr("sheets")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )

                // Binding flip edge selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        false to tr("Long Edge (Book)"),
                        true to tr("Short Edge (Booklet)")
                    ).forEach { (isShort, label) ->
                        val selected = shortEdgeFlip == isShort
                        Surface(
                            onClick = { shortEdgeFlip = isShort },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) accent else scheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 40.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) scheme.onPrimary else scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Animated Paper Flip Diagram
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = com.example.ui.theme.themedSettingsCardColor(),
                    border = com.example.ui.theme.themedSettingsBorder(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaperFlipAnimatedDiagram(
                            shortEdgeFlip = shortEdgeFlip,
                            accent = accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                        )
                        Text(
                            text = if (shortEdgeFlip) {
                                tr("After fronts print, flip the stack end-over-end along the short top edge and re-insert into the tray.")
                            } else {
                                tr("After fronts print, flip the stack like turning a book page along the long side and re-insert into the tray.")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                // Step 1 Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (frontSent) scheme.primaryContainer.copy(alpha = 0.55f) else scheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "1. ${tr("Print Front Sides")} ($frontCount)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (frontSent) tr("Front pass sent • reload flipped stack") else tr("Prints odd sheets 1, 3, 5..."),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                frontSent = true
                                onPrintFrontPass(shortEdgeFlip)
                            },
                            enabled = !isPrintingStep,
                            shape = CircleShape,
                            contentPadding = ButtonDefaults.ContentPadding,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .testTag("manual_duplex_step1_button")
                        ) {
                            if (isPrintingStep && !frontSent) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(
                                    imageVector = if (frontSent) Icons.Default.Refresh else Icons.Default.Print,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(if (frontSent) tr("Resend") else tr("Print"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Step 2 Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (frontSent) scheme.surfaceContainerHigh else scheme.surfaceContainerLow,
                    border = if (frontSent) BorderStroke(1.2.dp, accent.copy(alpha = 0.5f)) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "2. ${tr("Print Back Sides")} ($backCount)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr("Prints even sheets 2, 4, 6... onto backs"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { onPrintBackPass(shortEdgeFlip, reverseBackOrder) },
                                enabled = !isPrintingStep && backCount > 0,
                                shape = CircleShape,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .testTag("manual_duplex_step2_button")
                            ) {
                                if (isPrintingStep && frontSent) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Print,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(tr("Print"), fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = tr("Reverse back order (face-up output tray)"),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = reverseBackOrder,
                                onCheckedChange = { reverseBackOrder = it }
                            )
                        }
                    }
                }

                if (!stepStatusMessage.isNullOrBlank()) {
                    Text(
                        text = stepStatusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isPrintingStep,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 44.dp)
            ) {
                Text(tr("Done"))
            }
        }
    )
}

@Composable
private fun PaperFlipAnimatedDiagram(
    shortEdgeFlip: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()
    val phase = if (reducedMotion || speedScale <= 0f) {
        0.5f
    } else {
        val infinite = rememberInfiniteTransition(label = "duplex_flip_diagram")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = com.example.ui.theme.ExpressiveMotion.scaledDuration(1800, speedScale, false)
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "flip_phase"
        )
        p
    }
    val sheetFill = MaterialTheme.colorScheme.surface
    val sheetStroke = MaterialTheme.colorScheme.outline

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val sheetW = (size.height * 0.64f).coerceAtMost(size.width * 0.28f)
        val sheetH = size.height * 0.78f

        // Left sheet (Front printed)
        val leftX = cx - sheetW * 1.45f
        val topY = cy - sheetH / 2f
        drawRoundRect(
            color = sheetFill,
            topLeft = Offset(leftX, topY),
            size = Size(sheetW, sheetH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawRoundRect(
            color = sheetStroke,
            topLeft = Offset(leftX, topY),
            size = Size(sheetW, sheetH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx())
        )
        // Content lines on front sheet
        for (i in 0..2) {
            val ly = topY + sheetH * (0.26f + i * 0.18f)
            drawLine(
                color = accent.copy(alpha = 0.65f),
                start = Offset(leftX + sheetW * 0.18f, ly),
                end = Offset(leftX + sheetW * 0.82f, ly),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Right sheet (Flipped for Back)
        val rightX = cx + sheetW * 0.45f
        drawRoundRect(
            color = sheetFill,
            topLeft = Offset(rightX, topY),
            size = Size(sheetW, sheetH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawRoundRect(
            color = accent,
            topLeft = Offset(rightX, topY),
            size = Size(sheetW, sheetH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 1.8.dp.toPx())
        )

        // Flip axis dashed indicator on right sheet
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        if (shortEdgeFlip) {
            drawLine(
                color = accent,
                start = Offset(rightX - 6.dp.toPx(), topY),
                end = Offset(rightX + sheetW + 6.dp.toPx(), topY),
                strokeWidth = 2.dp.toPx(),
                pathEffect = dash
            )
        } else {
            drawLine(
                color = accent,
                start = Offset(rightX, topY - 4.dp.toPx()),
                end = Offset(rightX, topY + sheetH + 4.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                pathEffect = dash
            )
        }

        // Curved animated flip arrow in center
        val arrowR = (size.height * 0.24f)
        val angleStart = if (shortEdgeFlip) -150f else 210f
        val sweep = (120f * phase).coerceAtLeast(24f)
        val arcPath = Path()
        val steps = 16
        for (i in 0..steps) {
            val deg = angleStart + (sweep * i / steps)
            val rad = Math.toRadians(deg.toDouble())
            val px = cx + (cos(rad) * arrowR).toFloat()
            val py = cy + (sin(rad) * arrowR).toFloat()
            if (i == 0) arcPath.moveTo(px, py) else arcPath.lineTo(px, py)
        }
        drawPath(
            path = arcPath,
            color = accent,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
