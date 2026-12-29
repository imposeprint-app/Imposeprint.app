package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.tr
import kotlin.math.roundToInt

@Composable
fun CustomGridDialog(
    initialCols: Int,
    initialRows: Int,
    onApply: (cols: Int, rows: Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var cols by remember { mutableIntStateOf(initialCols.coerceIn(1, 8)) }
    var rows by remember { mutableIntStateOf(initialRows.coerceIn(1, 8)) }
    val totalSlots = cols * rows
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val reducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()

    val gridPreviewSection: @Composable (Modifier) -> Unit = { previewMod ->
        StudioGlassCard(
            cornerRadius = 24.dp,
            accentBorder = colorful.cyan,
            modifier = previewMod
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .animateContentSize(animationSpec = ExpressiveMotion.defaultSpatialIntSize),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            for (r in 0 until rows) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    for (c in 0 until cols) {
                                        val cellColor by animateColorAsState(
                                            targetValue = colorful.cyan.copy(alpha = 0.16f),
                                            animationSpec = ExpressiveMotion.effects,
                                            label = "custom_grid_cell_bg"
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = cellColor,
                                            border = BorderStroke(0.9.dp, colorful.cyan.copy(alpha = 0.68f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "${r * cols + c + 1}",
                                                    fontSize = if (totalSlots > 16) 9.sp else 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colorful.cyan
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
                    color = colorful.emerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colorful.emerald.copy(alpha = 0.55f))
                ) {
                    AnimatedContent(
                        targetState = totalSlots,
                        transitionSpec = {
                            if (reducedMotion || speedScale <= 0f) {
                                androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                            } else {
                                val up = targetState >= initialState
                                (slideInVertically(animationSpec = ExpressiveMotion.scaledSpring(0.84f, 700f, speedScale, false)) { if (up) it / 2 else -it / 2 } +
                                    fadeIn(ExpressiveMotion.scaledSpring(0.94f, 860f, speedScale, false)) +
                                    scaleIn(initialScale = 0.92f, animationSpec = ExpressiveMotion.scaledSpring(0.48f, 780f, speedScale, false))) togetherWith (
                                    slideOutVertically(animationSpec = ExpressiveMotion.scaledTween(110, speedScale, false)) { if (up) -it / 2 else it / 2 } +
                                        fadeOut(ExpressiveMotion.scaledTween(95, speedScale, false))
                                    ) using androidx.compose.animation.SizeTransform(clip = true)
                            }
                        },
                        label = "grid_total_slots"
                    ) { slots ->
                        Text(
                            text = "$cols ${tr("Columns")} × $rows ${tr("Rows")} = $slots ${tr("Pages per Sheet")}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = colorful.emerald,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    val controlsSection: @Composable (Modifier) -> Unit = { ctrlMod ->
        StudioGlassCard(
            cornerRadius = 24.dp,
            modifier = ctrlMod
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Columns Stepper
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr("Columns across"),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall,
                            color = titleColor,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedContent(
                            targetState = cols,
                            transitionSpec = {
                                if (reducedMotion || speedScale <= 0f) {
                                    androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                                } else {
                                    val up = targetState >= initialState
                                    (slideInVertically(animationSpec = ExpressiveMotion.scaledSpring(0.84f, 700f, speedScale, false)) { if (up) it / 2 else -it / 2 } +
                                        fadeIn(ExpressiveMotion.scaledSpring(0.94f, 860f, speedScale, false))) togetherWith (
                                        slideOutVertically(animationSpec = ExpressiveMotion.scaledTween(110, speedScale, false)) { if (up) -it / 2 else it / 2 } +
                                            fadeOut(ExpressiveMotion.scaledTween(95, speedScale, false))
                                        ) using androidx.compose.animation.SizeTransform(clip = true)
                                }
                            },
                            label = "cols_count"
                        ) { cCount ->
                            Text("$cCount ${tr("cols")}", fontWeight = FontWeight.ExtraBold, color = colorful.cyan)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val decColInteraction = remember { MutableInteractionSource() }
                        val decColPressed by decColInteraction.collectIsPressedAsState()
                        val decColScale by animateFloatAsState(
                            targetValue = if (decColPressed) 0.84f else 1f,
                            animationSpec = ExpressiveMotion.bouncyScale,
                            label = "dec_col_scale"
                        )
                        IconButton(
                            onClick = { if (cols > 1) cols-- },
                            enabled = cols > 1,
                            interactionSource = decColInteraction,
                            modifier = Modifier
                                .size(48.dp)
                                .scale(decColScale)
                                .testTag("custom_grid_cols_minus")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = tr("Decrease columns"), tint = colorful.coral)
                        }
                        Slider(
                            value = cols.toFloat(),
                            onValueChange = { cols = it.roundToInt().coerceIn(1, 8) },
                            valueRange = 1f..8f,
                            steps = 6,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = colorful.cyan,
                                activeTrackColor = colorful.cyan,
                                inactiveTrackColor = (if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.24f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        val incColInteraction = remember { MutableInteractionSource() }
                        val incColPressed by incColInteraction.collectIsPressedAsState()
                        val incColScale by animateFloatAsState(
                            targetValue = if (incColPressed) 0.84f else 1f,
                            animationSpec = ExpressiveMotion.bouncyScale,
                            label = "inc_col_scale"
                        )
                        IconButton(
                            onClick = { if (cols < 8) cols++ },
                            enabled = cols < 8,
                            interactionSource = incColInteraction,
                            modifier = Modifier
                                .size(48.dp)
                                .scale(incColScale)
                                .testTag("custom_grid_cols_plus")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = tr("Increase columns"), tint = colorful.emerald)
                        }
                    }
                }

                // Rows Stepper
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr("Rows down"),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall,
                            color = titleColor,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedContent(
                            targetState = rows,
                            transitionSpec = {
                                if (reducedMotion || speedScale <= 0f) {
                                    androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                                } else {
                                    val up = targetState >= initialState
                                    (slideInVertically(animationSpec = ExpressiveMotion.scaledSpring(0.84f, 700f, speedScale, false)) { if (up) it / 2 else -it / 2 } +
                                        fadeIn(ExpressiveMotion.scaledSpring(0.94f, 860f, speedScale, false))) togetherWith (
                                        slideOutVertically(animationSpec = ExpressiveMotion.scaledTween(110, speedScale, false)) { if (up) -it / 2 else it / 2 } +
                                            fadeOut(ExpressiveMotion.scaledTween(95, speedScale, false))
                                        ) using androidx.compose.animation.SizeTransform(clip = true)
                                }
                            },
                            label = "rows_count"
                        ) { rCount ->
                            Text("$rCount ${tr("rows")}", fontWeight = FontWeight.ExtraBold, color = colorful.violet)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val decRowInteraction = remember { MutableInteractionSource() }
                        val decRowPressed by decRowInteraction.collectIsPressedAsState()
                        val decRowScale by animateFloatAsState(
                            targetValue = if (decRowPressed) 0.84f else 1f,
                            animationSpec = ExpressiveMotion.bouncyScale,
                            label = "dec_row_scale"
                        )
                        IconButton(
                            onClick = { if (rows > 1) rows-- },
                            enabled = rows > 1,
                            interactionSource = decRowInteraction,
                            modifier = Modifier
                                .size(48.dp)
                                .scale(decRowScale)
                                .testTag("custom_grid_rows_minus")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = tr("Decrease rows"), tint = colorful.coral)
                        }
                        Slider(
                            value = rows.toFloat(),
                            onValueChange = { rows = it.roundToInt().coerceIn(1, 8) },
                            valueRange = 1f..8f,
                            steps = 6,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = colorful.violet,
                                activeTrackColor = colorful.violet,
                                inactiveTrackColor = (if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.24f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        val incRowInteraction = remember { MutableInteractionSource() }
                        val incRowPressed by incRowInteraction.collectIsPressedAsState()
                        val incRowScale by animateFloatAsState(
                            targetValue = if (incRowPressed) 0.84f else 1f,
                            animationSpec = ExpressiveMotion.bouncyScale,
                            label = "inc_row_scale"
                        )
                        IconButton(
                            onClick = { if (rows < 8) rows++ },
                            enabled = rows < 8,
                            interactionSource = incRowInteraction,
                            modifier = Modifier
                                .size(48.dp)
                                .scale(incRowScale)
                                .testTag("custom_grid_rows_plus")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = tr("Increase rows"), tint = colorful.emerald)
                        }
                    }
                }
            }
        }
    }

    FullScreenStudioDialog(onDismissRequest = onDismiss) { dismissAnimated ->
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .testTag("custom_grid_fullscreen_studio")
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 480.dp

            Column(modifier = Modifier.fillMaxSize()) {
                FullScreenStudioTopBar(
                    title = tr("Custom Grid Matrix"),
                    subtitle = tr("Layout Grid Builder") + " • ${cols}×${rows} ($totalSlots-Up)",
                    navigationIcon = Icons.Default.Close,
                    navigationContentDescription = tr("Close"),
                    onNavigateBack = dismissAnimated,
                    leadingBadgeIcon = Icons.Default.GridOn,
                    leadingBadgeAccent = colorful.cyan,
                    navigationTestTag = "custom_grid_close_btn"
                )

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        gridPreviewSection(Modifier.weight(0.50f))
                        Column(
                            modifier = Modifier
                                .weight(0.50f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.Top
                        ) {
                            controlsSection(Modifier.fillMaxWidth())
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
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            gridPreviewSection(Modifier.fillMaxWidth())
                            controlsSection(Modifier.fillMaxWidth())
                        }
                    }
                }

                // Bottom Action Bar respecting navigation bar insets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = navBarBottom + 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isM3BlurGrid = !isLiquid && LocalMaterialBlurEnabled.current
                    OutlinedButton(
                        onClick = dismissAnimated,
                        colors = themedOutlinedButtonColors(accent = colorful.coral),
                        border = themedOutlinedButtonBorder(colorful.coral),
                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 220.dp)
                            .defaultMinSize(minHeight = 50.dp)
                            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp))
                            .then(
                                if (isLiquid || isM3BlurGrid) {
                                    Modifier.android16BackdropBlur(
                                        cornerRadius = 18.dp,
                                        useBackgroundOnly = true,
                                        isButton = true
                                    )
                                } else Modifier
                            )
                            .testTag("custom_grid_cancel_btn")
                    ) {
                        Text(tr("Cancel"), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onApply(cols, rows)
                            dismissAnimated()
                        },
                        colors = themedButtonColors(accent = colorful.cyan),
                        border = themedButtonBorder(accent = colorful.cyan),
                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .widthIn(max = 320.dp)
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("custom_grid_apply_btn")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("${tr("Apply Matrix")} ($totalSlots-Up)", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
