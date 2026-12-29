package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Brush
import com.example.ui.theme.liquidGlassBackdrop
import com.example.ui.theme.liquidMagneticMotion
import com.example.ui.theme.liquidParallax
import com.example.ui.theme.ensureGlassLegibility
import com.example.ui.theme.LocalLiquidTiltOffset
import com.example.ui.theme.LocalLiquidParallaxMultiplier
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AppsOutage
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StayCurrentLandscape
import androidx.compose.material.icons.filled.StayCurrentPortrait
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ZoomOutMap
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.LocalIsCustomTheme
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalLiquidGlowPreset
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.Material3ExpressiveBlurBackdrop
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.getMeshGlowPalette
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.ui.theme.themedFloatingGlassTintColor
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.model.UserPreferences
import com.example.model.WorkspaceBarItem
import java.util.Locale


/**
 * ImpositionInspectorPanel: Dedicated side panel for wide screens (tablets, Chromebooks,
 * landscape phones). Eliminates empty space in the preview pane by placing high-visibility,
 * full-sized imposition parameters and studio controls side-by-side with the sheet canvas.
 */
@Composable
fun ImpositionInspectorPanel(
    config: SheetConfig,
    onSelectLayoutMode: (LayoutMode) -> Unit,
    onSelectImpositionOrder: (ImpositionOrder) -> Unit,
    onSelectPaperSize: (PaperSize) -> Unit,
    onSelectOrientation: (SheetOrientation) -> Unit,
    onMarginChange: (Float) -> Unit,
    onGutterChange: (Float) -> Unit,
    onToggleSafeZone: () -> Unit,
    onToggleBleed: () -> Unit,
    onToggleCropMarks: () -> Unit,
    onSetPosterGrid: (rows: Int, cols: Int) -> Unit = { _, _ -> },
    onRotate: () -> Unit,
    onCrop: () -> Unit,
    onReorder: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onInsertBlank: () -> Unit,
    onScanPages: () -> Unit = {},
    onImportPdfs: () -> Unit = {},
    onImportImages: () -> Unit = {},
    onOpenFullSettings: () -> Unit,
    onOpenMarginsControl: () -> Unit = onOpenFullSettings,
    onOpenBleedMarks: () -> Unit = onOpenFullSettings,
    onOpenCustomGrid: () -> Unit = {},
    onOpenBarCustomizer: () -> Unit = {},
    onOpenMetadataSettings: () -> Unit = {},
    onApplyPreset: ((com.example.model.PrepressPresetProfile) -> Unit)? = null,
    userPreferences: UserPreferences = UserPreferences.DEFAULT,
    draftsCount: Int = 0,
    onSaveUserPreferences: ((UserPreferences, Boolean, Boolean) -> Unit)? = null,
    hasSelectedPage: Boolean,
    canDelete: Boolean,
    isCollapsed: Boolean = false,
    onToggleCollapse: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var editedPrefs by remember(userPreferences) { mutableStateOf(userPreferences) }
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val materialBlurEnabled = LocalMaterialBlurEnabled.current
    val isM3BlurActive = !isLiquid && materialBlurEnabled
    val colorful = LocalThemeColorfulPalette.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val isPoster1ToN = config.impositionOrder == ImpositionOrder.POSTER_TILING
    val isPosterNToN = config.impositionOrder == ImpositionOrder.POSTER_TILING_ALL
    val isPosterActive = isPoster1ToN || isPosterNToN
    val inspectorCorner = 22.dp
    val inspectorShape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(inspectorCorner)

    Surface(
        shape = inspectorShape,
        color = themedFloatingGlassTintColor(
            defaultColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            isFloatingBar = true
        ),
        tonalElevation = if (isLiquid || isPureWhite || isM3BlurActive) 0.dp else 6.dp,
        shadowElevation = if (isLiquid || isM3BlurActive) 0.dp else 6.dp,
        border = when {
            isLiquid || isM3BlurActive -> BorderStroke(1.dp, specularRim)
            isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        },
        modifier = modifier
            .fillMaxHeight()
            .then(
                when {
                    isLiquid -> Modifier.liquidFrostedPanel(
                        cornerRadius = inspectorCorner,
                        isButton = false,
                        useBackgroundOnly = true
                    )
                    isM3BlurActive -> Modifier.android16BackdropBlur(
                        cornerRadius = inspectorCorner,
                        shape = inspectorShape,
                        useBackgroundOnly = true,
                        blurRadius = 28.dp
                    )
                    else -> Modifier
                }
            )
    ) {
        val deckSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
        AnimatedContent(
            targetState = isCollapsed,
            transitionSpec = {
                com.example.ui.theme.expressiveContentTransform(
                    reducedMotion = reducedMotion,
                    speedScale = deckSpeedScale,
                    slideDirection = 0
                )
            },
            label = "inspector_collapse_content"
        ) { collapsedState ->
        if (collapsedState) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { onToggleCollapse?.invoke() },
                    shape = CircleShape,
                    color = when {
                        isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.56f else 0.18f)
                        else -> themedCardContainerColor(MaterialTheme.colorScheme.primaryContainer)
                    },
                    border = if (isLiquid) BorderStroke(1.dp, specularRim) else null,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .testTag("inspector_expand_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = com.example.util.tr("Expand"),
                            tint = if (isLiquid && !isLightTone) Color.White else colorful.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(
                    color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                )

                listOf(
                    Triple(0, PageWeaverIcons.FourUpGrid, colorful.primary to "Layout"),
                    Triple(1, Icons.Default.Straighten, colorful.teal to "Marks"),
                    Triple(2, Icons.Default.Build, colorful.violet to "Tools"),
                    Triple(3, Icons.Default.DisplaySettings, colorful.emerald to "Defaults")
                ).forEach { (idx, icon, tintPair) ->
                    val (tint, desc) = tintPair
                    val isTabSel = selectedTab == idx
                    Surface(
                        onClick = {
                            selectedTab = idx
                            onToggleCollapse?.invoke()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isLiquid && isTabSel -> Color.White.copy(alpha = if (isLightTone) 0.62f else 0.24f)
                            isLiquid -> Color.Transparent
                            isTabSel -> tint.copy(alpha = 0.14f)
                            else -> Color.Transparent
                        },
                        border = when {
                            isLiquid && isTabSel -> BorderStroke(1.dp, specularRim)
                            isTabSel -> BorderStroke(1.dp, tint.copy(alpha = 0.8f))
                            else -> null
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = com.example.util.tr(desc),
                                tint = if (isLiquid && !isLightTone) Color.White else tint,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))
                HorizontalDivider(
                    color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                )

                Surface(
                    onClick = onOpenCustomGrid,
                    shape = CircleShape,
                    color = when {
                        isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.50f else 0.16f)
                        else -> themedCardContainerColor(MaterialTheme.colorScheme.secondaryContainer)
                    },
                    border = if (isLiquid) BorderStroke(0.9.dp, specularRim) else null,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(42.dp)
                        .testTag("inspector_open_custom_grid")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Apps,
                            contentDescription = com.example.util.tr("Custom Grid"),
                            tint = if (isLiquid && !isLightTone) Color.White else colorful.violet,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    onClick = onOpenBarCustomizer,
                    shape = CircleShape,
                    color = when {
                        isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.50f else 0.16f)
                        else -> themedCardContainerColor(MaterialTheme.colorScheme.secondaryContainer)
                    },
                    border = if (isLiquid) BorderStroke(0.9.dp, specularRim) else null,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(42.dp)
                        .testTag("inspector_open_bar_customizer")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.DashboardCustomize,
                            contentDescription = com.example.util.tr("Customize Bars"),
                            tint = if (isLiquid && !isLightTone) Color.White else colorful.indigo,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    onClick = onOpenBleedMarks,
                    shape = CircleShape,
                    color = when {
                        isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.50f else 0.16f)
                        else -> themedCardContainerColor(MaterialTheme.colorScheme.secondaryContainer)
                    },
                    border = if (isLiquid) BorderStroke(0.9.dp, specularRim) else null,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(42.dp)
                        .testTag("inspector_open_bleed_marks")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.DisplaySettings,
                            contentDescription = com.example.util.tr("Prepress & Bleed Settings"),
                            tint = if (isLiquid && !isLightTone) Color.White else colorful.sky,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact Header: Collapse + Title + Quick Icons
            ProvideClampedFontScale(maxScale = 1.18f) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onToggleCollapse != null) {
                        Surface(
                            onClick = onToggleCollapse,
                            shape = CircleShape,
                            color = when {
                                isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.54f else 0.16f)
                                else -> themedCardContainerColor(MaterialTheme.colorScheme.secondaryContainer)
                            },
                            border = if (isLiquid) BorderStroke(0.9.dp, specularRim) else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .testTag("inspector_collapse_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = com.example.util.tr("Collapse"),
                                    tint = if (isLiquid && !isLightTone) Color.White else colorful.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    AnimatedImpositionMatrix(
                        layoutMode = config.layoutMode,
                        impositionOrder = config.impositionOrder,
                        sheetWidth = 34.dp,
                        sheetHeight = 26.dp
                    )
                    Text(
                        text = if (isPosterActive) com.example.util.tr("Poster Tiling (1 to N)") else com.example.util.tr(config.layoutMode.label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Surface(
                        onClick = onOpenCustomGrid,
                        shape = CircleShape,
                        color = when {
                            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.52f else 0.16f)
                            else -> themedCardContainerColor(MaterialTheme.colorScheme.secondaryContainer)
                        },
                        border = if (isLiquid) BorderStroke(0.9.dp, specularRim) else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .testTag("inspector_open_custom_grid")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Apps,
                                contentDescription = com.example.util.tr("Custom Grid"),
                                tint = if (isLiquid && !isLightTone) Color.White else colorful.violet,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenBarCustomizer,
                        shape = CircleShape,
                        color = when {
                            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.52f else 0.16f)
                            else -> themedCardContainerColor(MaterialTheme.colorScheme.secondaryContainer)
                        },
                        border = if (isLiquid) BorderStroke(0.9.dp, specularRim) else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .testTag("inspector_open_bar_customizer")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DashboardCustomize,
                                contentDescription = com.example.util.tr("Customize Bars"),
                                tint = if (isLiquid && !isLightTone) Color.White else colorful.indigo,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenBleedMarks,
                        shape = CircleShape,
                        color = when {
                            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.52f else 0.16f)
                            else -> themedCardContainerColor(MaterialTheme.colorScheme.secondaryContainer)
                        },
                        border = if (isLiquid) BorderStroke(0.9.dp, specularRim) else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .testTag("inspector_open_bleed_marks_header")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DisplaySettings,
                                contentDescription = com.example.util.tr("Prepress & Bleed Settings"),
                                tint = if (isLiquid && !isLightTone) Color.White else colorful.sky,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            }

            // Sticky 3-Tab Segmented Switcher (Layout | Marks | Tools)
            ProvideClampedFontScale(maxScale = 1.18f) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when {
                    isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.36f else 0.12f)
                    isPureWhite -> Color(0xFFF1F5F9)
                    else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest)
                },
                border = if (isLiquid) BorderStroke(0.9.dp, specularRim) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        Triple(0, "Layout", colorful.primary),
                        Triple(1, "Marks", colorful.teal),
                        Triple(2, "Tools", colorful.violet),
                        Triple(3, "Defaults", colorful.emerald)
                    )
                    tabs.forEach { (idx, label, accent) ->
                        val isSel = selectedTab == idx
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedTab = idx
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isLiquid && isSel -> Color.White.copy(alpha = if (isLightTone) 0.70f else 0.24f)
                                isLiquid -> Color.Transparent
                                isSel && isPureWhite -> Color.White
                                isSel -> MaterialTheme.colorScheme.primaryContainer
                                else -> Color.Transparent
                            },
                            border = when {
                                isLiquid && isSel -> BorderStroke(0.9.dp, specularRim)
                                isSel && isPureWhite -> BorderStroke(1.dp, accent)
                                else -> null
                            },
                            shadowElevation = if (isSel && isPureWhite) 1.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                                Text(
                                    text = com.example.util.tr(label),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = when {
                                        isLiquid && !isLightTone && isSel -> Color.White
                                        isLiquid && !isLightTone -> Color.White.copy(alpha = 0.76f)
                                        isSel -> accent
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    com.example.ui.theme.expressiveContentTransform(
                        reducedMotion = reducedMotion,
                        speedScale = deckSpeedScale,
                        slideDirection = if (targetState >= initialState) 1 else -1
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "inspector_tab_content"
            ) { activeTab ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            if (activeTab == 0) {
            // SECTION 1: Layout Mode Cards
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

                // Dedicated Split 1 to N and Split N to N Poster Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InspectorModeButton(
                        title = "Split 1 to N",
                        desc = if (isPoster1ToN) "${config.posterGridCols}×${config.posterGridRows} (1 Page)" else "1 Page ➔ N Sheets",
                        icon = PageWeaverIcons.PosterSplitSingle,
                        isSelected = isPoster1ToN,
                        isGreyedOut = false,
                        onClick = {
                            if (isPoster1ToN) {
                                onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                            } else {
                                onSelectImpositionOrder(ImpositionOrder.POSTER_TILING)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    InspectorModeButton(
                        title = "Split N to N",
                        desc = if (isPosterNToN) "${config.posterGridCols}×${config.posterGridRows} (All Pages)" else "N Pages ➔ N×Grid",
                        icon = PageWeaverIcons.PosterSplitAll,
                        isSelected = isPosterNToN,
                        isGreyedOut = false,
                        onClick = {
                            if (isPosterNToN) {
                                onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                            } else {
                                onSelectImpositionOrder(ImpositionOrder.POSTER_TILING_ALL)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                AnimatedVisibility(
                    visible = isPosterActive,
                    enter = expressiveSpringExpand(reducedMotion, deckSpeedScale),
                    exit = expressiveSpringShrink(reducedMotion, deckSpeedScale)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = com.example.ui.theme.themedSettingsSubCardColor(),
                        border = BorderStroke(1.dp, colorful.cyan.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(com.example.util.tr("Poster Grid Split"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colorful.cyan)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    Pair(2, 2) to "2×2",
                                    Pair(3, 3) to "3×3",
                                    Pair(2, 1) to "2×1",
                                    Pair(1, 2) to "1×2",
                                    Pair(4, 4) to "4×4"
                                ).forEach { (dim, label) ->
                                    val (r, c) = dim
                                    val isSel = config.posterGridRows == r && config.posterGridCols == c
                                    FilterChip(
                                        selected = isSel,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetPosterGrid(r, c)
                                        },
                                        colors = themedFilterChipColors(colorful.cyan),
                                        border = themedFilterChipBorder(isSel, colorful.cyan),
                                        label = { Text("$label (${r * c} ${com.example.util.tr("Sheets")})", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1-Up
                        InspectorModeButton(
                            title = "1-Up",
                            desc = "Single",
                            icon = PageWeaverIcons.OneUpSheet,
                            isSelected = config.layoutMode == LayoutMode.ONE_IN_ONE && !isPosterActive && config.impositionOrder != ImpositionOrder.BOOKLET,
                            isGreyedOut = isPosterActive,
                            onClick = {
                                if (isPosterActive || config.impositionOrder == ImpositionOrder.BOOKLET) {
                                    onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                }
                                onSelectLayoutMode(LayoutMode.ONE_IN_ONE)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        // 2-Up
                        InspectorModeButton(
                            title = "2-Up",
                            desc = "Spread",
                            icon = PageWeaverIcons.TwoUpSpread,
                            isSelected = config.layoutMode == LayoutMode.TWO_IN_ONE && !isPosterActive && config.impositionOrder != ImpositionOrder.BOOKLET,
                            isGreyedOut = isPosterActive,
                            onClick = {
                                if (isPosterActive || config.impositionOrder == ImpositionOrder.BOOKLET) {
                                    onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                }
                                onSelectLayoutMode(LayoutMode.TWO_IN_ONE)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Booklet Card
                        InspectorModeButton(
                            title = "Booklet",
                            desc = "Saddle-Stitch",
                            icon = PageWeaverIcons.BookletFold,
                            isSelected = config.impositionOrder == ImpositionOrder.BOOKLET && !isPosterActive,
                            isGreyedOut = isPosterActive,
                            onClick = {
                                onSelectImpositionOrder(ImpositionOrder.BOOKLET)
                                onSelectLayoutMode(LayoutMode.TWO_IN_ONE)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        // 4-Up
                        InspectorModeButton(
                            title = "4-Up",
                            desc = "2×2 Grid",
                            icon = PageWeaverIcons.FourUpGrid,
                            isSelected = config.layoutMode == LayoutMode.FOUR_IN_ONE && !isPosterActive,
                            isGreyedOut = isPosterActive,
                            onClick = {
                                if (isPosterActive || config.impositionOrder == ImpositionOrder.BOOKLET) {
                                    onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                }
                                onSelectLayoutMode(LayoutMode.FOUR_IN_ONE)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 2-Up (V)
                        InspectorModeButton(
                            title = "2-Up (V)",
                            desc = "1×2 Column",
                            icon = PageWeaverIcons.TwoUpStack,
                            isSelected = config.layoutMode == LayoutMode.TWO_IN_ONE_VERTICAL && !isPosterActive,
                            isGreyedOut = isPosterActive,
                            onClick = {
                                if (isPosterActive || config.impositionOrder == ImpositionOrder.BOOKLET) {
                                    onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                }
                                onSelectLayoutMode(LayoutMode.TWO_IN_ONE_VERTICAL)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        // 8-Up (Custom 4×2 8-piece icon)
                        InspectorModeButton(
                            title = "8-Up",
                            desc = "4×2 Grid",
                            icon = PageWeaverIcons.EightUpGrid,
                            isSelected = config.layoutMode == LayoutMode.EIGHT_IN_ONE && !isPosterActive,
                            isGreyedOut = isPosterActive,
                            onClick = {
                                if (isPosterActive || config.impositionOrder == ImpositionOrder.BOOKLET) {
                                    onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                }
                                onSelectLayoutMode(LayoutMode.EIGHT_IN_ONE)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 12-Up
                        InspectorModeButton(
                            title = "12-Up",
                            desc = "4×3 Grid",
                            icon = PageWeaverIcons.TwelveUpGrid,
                            isSelected = config.layoutMode == LayoutMode.TWELVE_IN_ONE,
                            onClick = {
                                if (config.impositionOrder == ImpositionOrder.BOOKLET) {
                                    onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                }
                                onSelectLayoutMode(LayoutMode.TWELVE_IN_ONE)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        // 16-Up
                        InspectorModeButton(
                            title = "16-Up",
                            desc = "4×4 Grid",
                            icon = PageWeaverIcons.SixteenUpGrid,
                            isSelected = config.layoutMode == LayoutMode.SIXTEEN_IN_ONE,
                            onClick = {
                                if (config.impositionOrder == ImpositionOrder.BOOKLET) {
                                    onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                }
                                onSelectLayoutMode(LayoutMode.SIXTEEN_IN_ONE)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Mini-Zine
                        val isMiniZine = config.impositionOrder == ImpositionOrder.MINI_ZINE_8 && !isPosterActive
                        InspectorModeButton(
                            title = "Mini-Zine",
                            desc = "8-Pg Fold",
                            icon = PageWeaverIcons.MiniZineFold,
                            isSelected = isMiniZine,
                            isGreyedOut = isPosterActive,
                            onClick = {
                                onSelectImpositionOrder(ImpositionOrder.MINI_ZINE_8)
                                onSelectLayoutMode(LayoutMode.EIGHT_IN_ONE)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        // Step & Repeat
                        val isStepRepeat = config.impositionOrder == ImpositionOrder.STEP_AND_REPEAT && !isPosterActive
                        InspectorModeButton(
                            title = "Step & Repeat",
                            desc = "Clone 1➔N",
                            icon = PageWeaverIcons.StepAndRepeat,
                            isSelected = isStepRepeat,
                            isGreyedOut = isPosterActive,
                            onClick = {
                                if (isStepRepeat) {
                                    onSelectImpositionOrder(ImpositionOrder.SEQUENTIAL)
                                } else {
                                    onSelectImpositionOrder(ImpositionOrder.STEP_AND_REPEAT)
                                    if (config.layoutMode == LayoutMode.ONE_IN_ONE) {
                                        onSelectLayoutMode(LayoutMode.EIGHT_IN_ONE)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            } else if (selectedTab == 1) {

            // SECTION 2: Paper Size & Sheet Orientation
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = com.example.util.tr("Paper & Orientation"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Paper Size Chips (Generous 44dp height)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaperSize.values().forEach { size ->
                        val isSelected = config.paperSize == size
                        ExpressiveMorphSurface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPaperSize(size)
                            },
                            isSelected = isSelected,
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isPureWhite -> Color.White
                                else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest)
                            },
                            contentColor = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                when {
                                    isSelected -> colorful.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                }
                            ),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = size.name,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Orientation Buttons (Portrait, Landscape, Auto)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrientationButton(
                        label = "Portrait",
                        icon = Icons.Default.StayCurrentPortrait,
                        isSelected = config.orientation == SheetOrientation.PORTRAIT,
                        onClick = { onSelectOrientation(SheetOrientation.PORTRAIT) },
                        modifier = Modifier.weight(1f)
                    )
                    OrientationButton(
                        label = "Landscape",
                        icon = Icons.Default.StayCurrentLandscape,
                        isSelected = config.orientation == SheetOrientation.LANDSCAPE,
                        onClick = { onSelectOrientation(SheetOrientation.LANDSCAPE) },
                        modifier = Modifier.weight(1f)
                    )
                    OrientationButton(
                        label = "Auto",
                        icon = Icons.Default.AutoAwesome,
                        isSelected = config.orientation == SheetOrientation.AUTO,
                        onClick = { onSelectOrientation(SheetOrientation.AUTO) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            // SECTION 3: Margins & Gutter Spacing Steppers
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = com.example.util.tr("Margins & Gutter Spacing"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Outer Margin Stepper
                InspectorStepperRow(
                    label = "Outer Margin",
                    valuePt = config.marginPt,
                    onMinus = {
                        val newMargin = (config.marginPt - 4f).coerceAtLeast(0f)
                        onMarginChange(newMargin)
                    },
                    onPlus = {
                        val newMargin = (config.marginPt + 4f).coerceAtMost(72f)
                        onMarginChange(newMargin)
                    }
                )

                // Cell Gutter Stepper
                InspectorStepperRow(
                    label = "Cell Gutter",
                    valuePt = config.spacingPt,
                    onMinus = {
                        val newSpacing = (config.spacingPt - 2f).coerceAtLeast(0f)
                        onGutterChange(newSpacing)
                    },
                    onPlus = {
                        val newSpacing = (config.spacingPt + 2f).coerceAtMost(48f)
                        onGutterChange(newSpacing)
                    }
                )

                InspectorActionButton(
                    label = "Full Margin & Gutter Studio",
                    icon = Icons.Default.CropFree,
                    isEnabled = true,
                    onClick = onOpenMarginsControl,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            // SECTION 4: Print Guides Toggles
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = com.example.util.tr("Print Guides & Marks"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GuideToggleChip(
                        label = "Safe Zone",
                        isActive = config.showSafeZoneGuide,
                        activeColor = Color(0xFF0D9488),
                        onClick = onToggleSafeZone,
                        modifier = Modifier.weight(1f)
                    )
                    GuideToggleChip(
                        label = "Bleed",
                        isActive = config.showBleedGuide && config.bleedPt > 0f,
                        activeColor = Color(0xFFE11D48),
                        onClick = onToggleBleed,
                        modifier = Modifier.weight(1f)
                    )
                    GuideToggleChip(
                        label = "Marks",
                        isActive = config.showCutLines,
                        activeColor = MaterialTheme.colorScheme.primary,
                        onClick = onToggleCropMarks,
                        modifier = Modifier.weight(1f)
                    )
                }

                InspectorActionButton(
                    label = "Prepress & Bleed Studio",
                    icon = Icons.Default.DisplaySettings,
                    isEnabled = true,
                    onClick = onOpenBleedMarks,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            } else if (activeTab == 2) {

            // SECTION 5: Page Operations (Large 48dp Buttons)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = com.example.util.tr("Page Operations"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InspectorActionButton(
                        label = "Rotate 90°",
                        icon = Icons.Default.RotateRight,
                        isEnabled = true,
                        onClick = onRotate,
                        modifier = Modifier.weight(1f)
                    )
                    InspectorActionButton(
                        label = "Crop Page",
                        icon = Icons.Default.Crop,
                        isEnabled = true,
                        onClick = onCrop,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InspectorActionButton(
                        label = "Organise",
                        icon = Icons.Default.GridView,
                        isEnabled = true,
                        onClick = onReorder,
                        modifier = Modifier.weight(1f)
                    )
                    var showInspectorAddMenu by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(1f)) {
                        InspectorActionButton(
                            label = "Add Page",
                            icon = Icons.Default.Add,
                            isEnabled = true,
                            onClick = { showInspectorAddMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        AddPageDropdownMenu(
                            expanded = showInspectorAddMenu,
                            onDismissRequest = { showInspectorAddMenu = false },
                            onScanPages = onScanPages,
                            onImportPdfs = onImportPdfs,
                            onImportImages = onImportImages,
                            onInsertBlank = onInsertBlank
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InspectorActionButton(
                        label = "Duplicate",
                        icon = Icons.Default.ContentCopy,
                        isEnabled = true,
                        onClick = onDuplicate,
                        modifier = Modifier.weight(1f)
                    )
                    InspectorActionButton(
                        label = "Delete Page",
                        icon = Icons.Default.Delete,
                        isEnabled = canDelete,
                        isDestructive = true,
                        onClick = onDelete,
                        modifier = Modifier.weight(1f)
                    )
                }

                InspectorActionButton(
                    label = "PDF Metadata (Title, Author)",
                    icon = Icons.Default.Description,
                    isEnabled = true,
                    onClick = onOpenMetadataSettings,
                    modifier = Modifier.fillMaxWidth()
                )

                if (onApplyPreset != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    Text(
                        text = com.example.util.tr("1-Tap Prepress Preset Profiles"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorful.teal
                    )
                    com.example.model.PrepressPresetProfile.BUILTIN_PRESETS.forEach { preset ->
                        ExpressiveMorphSurface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onApplyPreset(preset)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPureWhite) Color.White else themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = com.example.util.tr(preset.name),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = com.example.util.tr(preset.subtitle),
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            } else {
                LivePreviewImpositionDefaultsPanel(
                    prefs = editedPrefs,
                    draftsCount = draftsCount,
                    onUpdatePrefs = { editedPrefs = it },
                    onSaveDefaults = { newPrefs, applyCurrent, applyDrafts ->
                        onSaveUserPreferences?.invoke(newPrefs, applyCurrent, applyDrafts)
                    },
                    onResetDefaults = {
                        editedPrefs = WorkspaceRuleOperations.resetImpositionDefaults(editedPrefs)
                    },
                    onOpenMetadataSettings = onOpenMetadataSettings,
                    compactMode = true
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            }
            }
        }
        }
        }
    }
}



// ----------------------------------------------------
// HELPER COMPOSABLES FOR INSPECTOR
// ----------------------------------------------------

@Composable
private fun InspectorModeButton(
    title: String,
    desc: String,
    isSelected: Boolean,
    isGreyedOut: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.GridView
) {
    val haptic = LocalHapticFeedback.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val containerColor by animateColorAsState(
        targetValue = when {
            isPureWhite && isSelected -> colorful.primary.copy(alpha = 0.14f)
            isPureWhite -> Color.White
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            isGreyedOut -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest)
        },
        label = "insp_mode_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isPureWhite && isSelected -> colorful.primary
            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
            isGreyedOut -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "insp_mode_fg"
    )

    ExpressiveMorphSurface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        isSelected = isSelected,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            when {
                isSelected -> colorful.primary
                isGreyedOut -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            }
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .graphicsLayer { alpha = if (isGreyedOut) 0.45f else 1.0f }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isPureWhite) colorful.primary.copy(alpha = if (isGreyedOut) 0.4f else 1f) else contentColor,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = com.example.util.tr(title),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = contentColor,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = com.example.util.tr(desc),
                    fontSize = 10.sp,
                    color = if (isSelected) contentColor.copy(alpha = 0.88f) else contentColor.copy(alpha = if (isGreyedOut) 0.55f else 0.82f),
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OrientationButton(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val fgColor = when {
        isPureWhite && isSelected -> colorful.amber
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    ExpressiveMorphSurface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        isSelected = isSelected,
        shape = RoundedCornerShape(12.dp),
        color = when {
            isPureWhite && isSelected -> colorful.amber.copy(alpha = 0.14f)
            isPureWhite -> Color.White
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest)
        },
        contentColor = fgColor,
        border = BorderStroke(
            if (isSelected) 1.5.dp else 1.dp,
            when {
                isSelected && isPureWhite -> colorful.amber
                isSelected -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            }
        ),
        modifier = modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = com.example.util.tr(label),
                tint = if (isPureWhite) colorful.amber else fgColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = com.example.util.tr(label),
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = fgColor,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InspectorStepperRow(
    label: String,
    valuePt: Float,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val colorful = LocalThemeColorfulPalette.current
    val valueMm = valuePt / 2.83465f

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = com.example.util.tr(label),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = String.format(Locale.US, "%.0f pt (%.1f mm)", valuePt, valueMm),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val minusInteraction = remember { MutableInteractionSource() }
            val minusPressed by minusInteraction.collectIsPressedAsState()
            val minusScale by animateFloatAsState(
                targetValue = if (minusPressed) 0.86f else 1f,
                animationSpec = ExpressiveMotion.bouncyScale,
                label = "stepper_minus_scale"
            )
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onMinus()
                },
                shape = CircleShape,
                color = themedCardContainerColor(MaterialTheme.colorScheme.secondaryContainer),
                border = null,
                interactionSource = minusInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .scale(minusScale)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Remove, contentDescription = "${com.example.util.tr("Decrease")} ${com.example.util.tr(label)}", tint = colorful.rose, modifier = Modifier.size(18.dp))
                }
            }

            val stepperReducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
            val stepperSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = com.example.ui.theme.themedSettingsSubCardColor(),
                border = null,
                modifier = Modifier
                    .defaultMinSize(minWidth = 54.dp, minHeight = 40.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                    AnimatedContent(
                        targetState = valuePt.toInt(),
                        transitionSpec = {
                            if (stepperReducedMotion || stepperSpeedScale <= 0f) {
                                androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                            } else {
                                val dir = if (targetState >= initialState) -1 else 1
                                (slideInVertically(
                                    animationSpec = ExpressiveMotion.scaledSpring(0.86f, 620f, stepperSpeedScale, false)
                                ) { dir * it } + fadeIn(ExpressiveMotion.scaledTween(110, stepperSpeedScale, false))) togetherWith (
                                    slideOutVertically(
                                        animationSpec = ExpressiveMotion.scaledTween(100, stepperSpeedScale, false)
                                    ) { -dir * it } + fadeOut(ExpressiveMotion.scaledTween(90, stepperSpeedScale, false))
                                    ) using androidx.compose.animation.SizeTransform(clip = true)
                            }
                        },
                        label = "stepper_value_anim"
                    ) { ptInt ->
                        Text(
                            text = "${ptInt}pt",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }

            val plusInteraction = remember { MutableInteractionSource() }
            val plusPressed by plusInteraction.collectIsPressedAsState()
            val plusScale by animateFloatAsState(
                targetValue = if (plusPressed && !stepperReducedMotion) 0.86f else 1f,
                animationSpec = ExpressiveMotion.scaledSpring(0.46f, 520f, stepperSpeedScale, stepperReducedMotion),
                label = "stepper_plus_scale"
            )
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPlus()
                },
                shape = CircleShape,
                color = themedCardContainerColor(MaterialTheme.colorScheme.secondaryContainer),
                border = null,
                interactionSource = plusInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .scale(plusScale)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, contentDescription = "${com.example.util.tr("Increase")} ${com.example.util.tr(label)}", tint = colorful.emerald, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun GuideToggleChip(
    label: String,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val dotScale by animateFloatAsState(
        targetValue = if (isActive) 1.28f else 0.85f,
        animationSpec = ExpressiveMotion.bouncyScale,
        label = "guide_dot_scale"
    )
    val dotColor by animateColorAsState(
        targetValue = if (isActive) activeColor else Color.Gray,
        animationSpec = ExpressiveMotion.effects,
        label = "guide_dot_color"
    )
    val chipBgColor by animateColorAsState(
        targetValue = when {
            isActive -> activeColor.copy(alpha = 0.15f)
            isPureWhite -> Color.White
            else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest)
        },
        animationSpec = ExpressiveMotion.effects,
        label = "guide_bg_color"
    )
    val chipBorderColor by animateColorAsState(
        targetValue = if (isActive) activeColor.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        animationSpec = ExpressiveMotion.effects,
        label = "guide_border_color"
    )
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = chipBgColor,
        border = BorderStroke(
            if (isActive) 1.3.dp else 1.dp,
            chipBorderColor
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .liquidMagneticMotion()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .scale(dotScale)
                    .background(dotColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = com.example.util.tr(label),
                fontSize = 12.sp,
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                color = if (isActive) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InspectorActionButton(
    label: String,
    icon: ImageVector,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val contentColor = when {
        !isEnabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        isDestructive -> colorful.rose
        else -> MaterialTheme.colorScheme.onSurface
    }
    val iconColor = when {
        !isEnabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        isDestructive -> colorful.rose
        else -> colorful.primary
    }

    ExpressiveMorphSurface(
        onClick = {
            haptic.performHapticFeedback(if (isDestructive) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = isEnabled,
        shape = RoundedCornerShape(14.dp),
        color = when {
            isPureWhite -> Color.White
            isEnabled -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest)
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            1.dp,
            when {
                isDestructive && isEnabled -> colorful.rose.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            }
        ),
        modifier = modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = com.example.util.tr(label),
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = com.example.util.tr(label),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

