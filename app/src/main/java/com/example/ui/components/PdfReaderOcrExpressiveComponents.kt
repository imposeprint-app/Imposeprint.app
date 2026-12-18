package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import com.example.ui.theme.toArgbLong
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.model.PageItem
import com.example.model.PdfEditableTextBlock
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.Material3ExpressiveBlurBackdrop
import com.example.ui.theme.ProvideClampedFontScale
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedSettingsBorderColor
import com.example.util.OcrRecognitionReport
import com.example.util.OcrScanMode
import com.example.util.tr
import kotlin.math.roundToInt

/**
 * Material 3 Expressive & Liquid Glass OCR Editor Workspace (Portrait & Landscape).
 * Features floating translucent/tonal glass capsules, 4-action OCR strip, side-by-side
 * Document Preview & Recognised Text cards, fullscreen document inspection, and floating
 * bottom page navigator capsule.
 */
@Composable
internal fun OcrExpressiveWorkspace(
    pages: List<PageItem>,
    selectedPageIndex: Int,
    currentPage: PageItem,
    documentName: String,
    isLandscape: Boolean,
    isOcrScanning: Boolean,
    scanMode: OcrScanMode,
    enableDeskew: Boolean,
    enableBinarize: Boolean,
    showRegionGuides: Boolean,
    detectedBlocks: List<PdfEditableTextBlock>,
    ocrReport: OcrRecognitionReport?,
    isFocusMode: Boolean,
    onBackToImpose: () -> Unit,
    onTriggerOcrScan: () -> Unit,
    onCycleScanMode: () -> Unit,
    onToggleDeskewBinarize: () -> Unit,
    onToggleGuides: () -> Unit,
    onAddCustomTextBlock: () -> Unit,
    onSelectBlock: (PdfEditableTextBlock) -> Unit,
    onCopyAll: () -> Unit,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    onExpandPage: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    onToggleFocusMode: (() -> Unit)? = null,
    onDirectPrint: (() -> Unit)? = null,
    onDirectPrintDoublePress: (() -> Unit)? = null,
    onDirectPrintLongPress: (() -> Unit)? = null,
    onExportClick: (() -> Unit)? = null,
    pageCanvasContent: @Composable (PageItem, List<PdfEditableTextBlock>) -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    val haptic = LocalHapticFeedback.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val softSpecularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    val isM3BlurActive = !isLiquid && LocalMaterialBlurEnabled.current
    val glassSurfaceBg = com.example.ui.theme.themedFloatingGlassTintColor(
        defaultColor = MaterialTheme.colorScheme.surfaceContainerLow,
        isFloatingBar = true
    )
    val glassBorderStroke: BorderStroke = when {
        isLiquid || isM3BlurActive -> BorderStroke(1.dp, specularRim)
        isPureWhite -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        else -> BorderStroke(1.dp, themedSettingsBorderColor())
    }
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val primaryAccent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.secondary

    ProvideClampedFontScale(maxScale = 1.18f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isLandscape) {
                        Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(top = statusBarTop + 6.dp, start = 12.dp, end = 12.dp, bottom = navBarBottom + 8.dp)
                    } else {
                        Modifier.padding(top = statusBarTop + 6.dp, start = 14.dp, end = 14.dp, bottom = navBarBottom + 10.dp)
                    }
                ),
            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 10.dp else 10.dp)
        ) {
            if (isLandscape) {
                // =============================================================
                // LANDSCAPE UNIFIED STUDIO HEADER CAPSULE (Row 1 + Row 2 Pills)
                // =============================================================
                OcrGlassContainer(
                    cornerRadius = 20.dp,
                    backgroundColor = glassSurfaceBg,
                    border = glassBorderStroke,
                    isLiquid = isLiquid,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Row 1: Back + Doc icon + Title/Subtitle + Right Studio Actions & Export Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OcrCircleIconButton(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr("Back to Impose"),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onBackToImpose()
                                },
                                size = 44.dp,
                                tint = titleColor,
                                modifier = Modifier.testTag("ocr_back_button")
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isLiquid) Color(0xFF38BDF8).copy(alpha = 0.24f) else primaryAccent.copy(alpha = 0.14f),
                                border = if (isLiquid) BorderStroke(1.dp, softSpecularRim) else null,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = if (isLiquid) Color.White else primaryAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = tr("PDF Reader & OCR Editor"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${tr("Page")} ${selectedPageIndex + 1} ${tr("of")} ${pages.size} • ${tr("Tap text box to edit")}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                    color = subColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Studio Quick Actions Cluster
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (onOpenSettings != null) {
                                    OcrCircleIconButton(
                                        icon = Icons.Default.Settings,
                                        contentDescription = tr("Studio Settings"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenSettings()
                                        },
                                        size = 42.dp,
                                        tint = titleColor,
                                        modifier = Modifier.testTag("ocr_landscape_settings_button")
                                    )
                                }
                                if (onToggleFocusMode != null) {
                                    OcrCircleIconButton(
                                        icon = if (isFocusMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = tr("Focus Preview"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleFocusMode()
                                        },
                                        size = 42.dp,
                                        tint = titleColor,
                                        modifier = Modifier.testTag("ocr_landscape_focus_button")
                                    )
                                }
                                if (onDirectPrint != null) {
                                    OcrCircleIconButton(
                                        icon = Icons.Default.Print,
                                        contentDescription = tr("Print Station (double-tap for Android Spooler, hold for filter)"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onDirectPrint()
                                        },
                                        onDoubleClick = onDirectPrintDoublePress,
                                        onLongClick = onDirectPrintLongPress,
                                        size = 42.dp,
                                        tint = titleColor,
                                        modifier = Modifier.testTag("ocr_landscape_print_button")
                                    )
                                }
                                if (onExportClick != null) {
                                    OcrGradientPillButton(
                                        label = tr("Export"),
                                        icon = Icons.Default.FileUpload,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onExportClick()
                                        },
                                        modifier = Modifier.testTag("ocr_landscape_export_button")
                                    )
                                }
                            }
                        }

                        // Row 2: 4 Horizontal Action Pills (Auto Smart, Deskew + Binarize, Guides On, + Add)
                        val preprocessActive = enableDeskew || enableBinarize
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OcrLandscapeActionPill(
                                label = if (isOcrScanning) tr("Scanning...") else tr(scanMode.label),
                                icon = Icons.Default.AutoAwesome,
                                isHighlighted = true,
                                isLoading = isOcrScanning,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTriggerOcrScan()
                                },
                                modifier = Modifier.testTag("ocr_scan_button")
                            )
                            OcrLandscapeActionPill(
                                label = tr("Deskew + Binarize"),
                                icon = Icons.Default.CropFree,
                                isHighlighted = preprocessActive,
                                isSubtleHighlight = true,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleDeskewBinarize()
                                },
                                modifier = Modifier.testTag("ocr_landscape_preprocess_toggle")
                            )
                            OcrLandscapeActionPill(
                                label = if (showRegionGuides) tr("Guides On") else tr("Guides Off"),
                                icon = Icons.Default.GridView,
                                isHighlighted = showRegionGuides,
                                isSubtleHighlight = true,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleGuides()
                                },
                                modifier = Modifier.testTag("ocr_guides_toggle_button")
                            )
                            OcrLandscapeActionPill(
                                label = tr("Add"),
                                icon = Icons.Default.Add,
                                isHighlighted = false,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddCustomTextBlock()
                                },
                                modifier = Modifier.testTag("ocr_add_text_button")
                            )
                        }
                    }
                }
            } else {
                // =============================================================
                // PORTRAIT UNIFIED HEADER CAPSULE (Single Back + Studio Actions)
                // =============================================================
                OcrGlassContainer(
                    cornerRadius = 20.dp,
                    backgroundColor = glassSurfaceBg,
                    border = glassBorderStroke,
                    isLiquid = isLiquid,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OcrCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Back to Impose"),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onBackToImpose()
                            },
                            size = 44.dp,
                            tint = if (isLiquid) Color.White else primaryAccent,
                            containerTint = if (isLiquid) Color.White.copy(alpha = if (isLightTone) 0.42f else 0.18f) else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.testTag("ocr_back_button")
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = tr("PDF Reader & OCR Editor"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tr("Page")} ${selectedPageIndex + 1} ${tr("of")} ${pages.size} • ${tr("Tap text box to edit")}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = subColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (onOpenSettings != null) {
                            OcrCircleIconButton(
                                icon = Icons.Default.Settings,
                                contentDescription = tr("Studio Settings"),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenSettings()
                                },
                                size = 40.dp,
                                tint = titleColor,
                                modifier = Modifier.testTag("ocr_portrait_settings_button")
                            )
                        }
                        if (onExportClick != null) {
                            OcrCircleIconButton(
                                icon = Icons.Default.FileUpload,
                                contentDescription = tr("Export"),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onExportClick()
                                },
                                size = 40.dp,
                                tint = if (isLiquid) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                containerTint = if (isLiquid) Color(0xFF38BDF8).copy(alpha = 0.34f) else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.testTag("ocr_portrait_export_button")
                            )
                        }
                    }
                }

                // 4-Tile Expressive Action Row (Auto Smart | Deskew + Binarize | Guides On | + Add)
                val preprocessActive = enableDeskew || enableBinarize
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OcrPortraitActionTile(
                        label = if (isOcrScanning) tr("Scanning...") else tr(scanMode.label),
                        icon = Icons.Default.AutoAwesome,
                        isPrimaryGradient = isOcrScanning,
                        isActive = detectedBlocks.isNotEmpty(),
                        isLoading = isOcrScanning,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTriggerOcrScan()
                        },
                        modifier = Modifier
                            .weight(1.02f)
                            .testTag("ocr_scan_button")
                    )
                    OcrPortraitActionTile(
                        label = tr("Deskew + Binarize"),
                        icon = Icons.Default.AutoFixHigh,
                        isPrimaryGradient = preprocessActive,
                        isActive = preprocessActive,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleDeskewBinarize()
                        },
                        modifier = Modifier
                            .weight(1.22f)
                            .testTag("ocr_toggle_deskew")
                    )
                    OcrPortraitActionTile(
                        label = if (showRegionGuides) tr("Guides On") else tr("Guides Off"),
                        icon = Icons.Default.GridView,
                        isPrimaryGradient = false,
                        isActive = showRegionGuides,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleGuides()
                        },
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("ocr_guides_toggle_button")
                    )
                    OcrPortraitActionTile(
                        label = tr("Add"),
                        icon = Icons.Default.Add,
                        isPrimaryGradient = true,
                        isActive = true,
                        isCompactAccent = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddCustomTextBlock()
                        },
                        modifier = Modifier
                            .weight(0.72f)
                            .testTag("ocr_add_text_button")
                    )
                }
            }

            // =================================================================
            // SIDE-BY-SIDE 2-CARD WORKSPACE (BOTH PORTRAIT & LANDSCAPE)
            // Left: Framed Document Preview Card + Fullscreen Expand Button
            // Right: Recognised Text Card with Copy, OCR Report & Text Blocks
            // =================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 12.dp else 10.dp)
            ) {
                // LEFT CARD: Framed Document Preview Card
                val previewCardBorder = when {
                    isLiquid || isM3BlurActive -> BorderStroke(1.dp, specularRim)
                    else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f))
                }
                OcrGlassContainer(
                    cornerRadius = 20.dp,
                    backgroundColor = glassSurfaceBg,
                    border = previewCardBorder,
                    isLiquid = isLiquid,
                    modifier = Modifier
                        .weight(if (isLandscape) 1.08f else 0.47f)
                        .fillMaxHeight()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    horizontal = if (isLandscape) 12.dp else 8.dp,
                                    vertical = if (isLandscape) 10.dp else 8.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 6.dp)
                        ) {
                            // Compact Preview Header Row (keeps Fullscreen Expand button off the scanned page content)
                            val expandInteraction = remember { MutableInteractionSource() }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (isLandscape) {
                                    Text(
                                        text = documentName.ifBlank { tr("Document") },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (isLiquid) Color.Black.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    border = if (isLiquid) BorderStroke(0.8.dp, softSpecularRim) else null
                                ) {
                                    Text(
                                        text = "${selectedPageIndex + 1} / ${pages.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLiquid) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = when {
                                        isLiquid -> Color(0xFF1E293B).copy(alpha = 0.72f)
                                        isLandscape -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        else -> MaterialTheme.colorScheme.inverseSurface
                                    },
                                    border = if (isLiquid) {
                                        BorderStroke(1.dp, softSpecularRim)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    },
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .tactileSpringPress(expandInteraction, pressedScale = 0.92f)
                                        .clip(CircleShape)
                                        .clickable(interactionSource = expandInteraction, indication = null) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onExpandPage()
                                        }
                                        .testTag("ocr_expand_page_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ZoomOutMap,
                                            contentDescription = tr("Fullscreen Page View"),
                                            tint = if (!isLiquid && isLandscape) primaryAccent else Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = selectedPageIndex,
                                    transitionSpec = {
                                        if (reducedMotion) {
                                            fadeIn(tween(100)) togetherWith fadeOut(tween(90))
                                        } else {
                                            val dir = if (targetState >= initialState) 1 else -1
                                            (slideInHorizontally(animationSpec = ExpressiveMotion.defaultSpatialIntOffset) { dir * it / 4 } +
                                                fadeIn(animationSpec = ExpressiveMotion.fastSpatial) +
                                                scaleIn(initialScale = 0.96f, animationSpec = ExpressiveMotion.defaultSpatial)) togetherWith (
                                                slideOutHorizontally(animationSpec = ExpressiveMotion.defaultSpatialIntOffset) { -dir * it / 4 } +
                                                    fadeOut(animationSpec = ExpressiveMotion.fastSpatial)
                                                )
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                    label = "ocr_expressive_page_turn"
                                ) { idx ->
                                    val pageForIdx = pages.getOrElse(idx) { currentPage }
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        pageCanvasContent(
                                            pageForIdx,
                                            if (idx == selectedPageIndex) detectedBlocks else emptyList()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // RIGHT CARD: Recognised Text Card
                OcrGlassContainer(
                    cornerRadius = 20.dp,
                    backgroundColor = glassSurfaceBg,
                    border = glassBorderStroke,
                    isLiquid = isLiquid,
                    modifier = Modifier
                        .weight(if (isLandscape) 0.92f else 0.53f)
                        .fillMaxHeight()
                ) {
                    val activeBlocks = if (detectedBlocks.isNotEmpty()) detectedBlocks else currentPage.textEdits
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Header: [Doc Icon] Recognised Text (N) + Circular Copy Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isLandscape) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = if (isLiquid && !isLightTone) Color.White else primaryAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "${tr("Recognised Text")} (${activeBlocks.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            OcrCircleIconButton(
                                icon = Icons.Default.ContentCopy,
                                contentDescription = tr("Copy All Text"),
                                enabled = activeBlocks.isNotEmpty(),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCopyAll()
                                },
                                size = 38.dp,
                                tint = if (isLiquid && !isLightTone) Color.White else primaryAccent,
                                containerTint = if (isLiquid && !isLightTone) Color(0xFF0EA5E9).copy(alpha = 0.28f) else primaryAccent.copy(alpha = 0.14f),
                                modifier = Modifier.testTag("ocr_copy_all_button")
                            )
                        }

                        // OCR Status Summary (Green checkmark + Engine • Confidence • Threshold • Passes)
                        if (ocrReport != null && detectedBlocks.isNotEmpty()) {
                            val confPct = (ocrReport.avgConfidence * 100f).roundToInt()
                            val line1 = "${ocrReport.engineUsed.label} • $confPct%"
                            val line2Parts = buildList {
                                if (kotlin.math.abs(ocrReport.deskewAngleDeg) >= 0.6f) {
                                    val sign = if (ocrReport.deskewAngleDeg > 0f) "+" else ""
                                    add("Deskew $sign${String.format(java.util.Locale.US, "%.1f", ocrReport.deskewAngleDeg)}°")
                                }
                                if (ocrReport.binarizationApplied) add(tr("Threshold"))
                                if (ocrReport.recoveredRotationDeg != 0) {
                                    add("${ocrReport.recoveredRotationDeg}°")
                                } else if (ocrReport.tilePassesRun > 1) {
                                    add("${ocrReport.tilePassesRun} ${tr("passes")}")
                                }
                            }
                            val statusColor = (if (isLiquid && !isLightTone) Color(0xFF4ADE80) else Color(0xFF15803D))
                                .let { c ->
                                    if (com.example.ui.theme.ContrastEngine.wcagContrastRatio(c.toArgbLong(), MaterialTheme.colorScheme.surface.toArgbLong()) >= 4.5f) c
                                    else colorful.emerald
                                }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isLiquid && !isLightTone) Color(0xFF22C55E) else Color(0xFF16A34A)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = line1,
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (line2Parts.isNotEmpty()) {
                                        Text(
                                            text = line2Parts.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = statusColor.copy(alpha = 0.90f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else {
                            // Idle status pill + scan mode cycler so all 3 scan modes stay reachable
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCycleScanMode()
                                    },
                                    shape = CircleShape,
                                    color = if (isLiquid) Color.White.copy(alpha = 0.16f) else primaryAccent.copy(alpha = 0.11f),
                                    border = if (isLiquid) BorderStroke(0.8.dp, softSpecularRim) else null,
                                    modifier = Modifier.testTag("ocr_mode_cycle_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (isLiquid) Color(0xFF7DD3FC) else primaryAccent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "${tr("Engine")}: ${tr(scanMode.label)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            color = if (isLiquid) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )

                        // Inline Editing Tip Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = if (isLiquid) Color(0xFFC4B5FD) else primaryAccent,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = tr("Tap any text block to edit font, style, or content inline."),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                color = subColor,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Recognised Text Blocks List OR Quick Run OCR CTA when idle
                        if (activeBlocks.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                OcrGradientPillButton(
                                    label = if (isOcrScanning) tr("Scanning...") else tr("Run OCR"),
                                    icon = Icons.Default.AutoAwesome,
                                    isLoading = isOcrScanning,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onTriggerOcrScan()
                                    },
                                    modifier = Modifier.testTag("ocr_empty_run_button")
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                                contentPadding = PaddingValues(bottom = 4.dp)
                            ) {
                                itemsIndexed(activeBlocks) { idx, block ->
                                    val blockInteraction = remember { MutableInteractionSource() }
                                    val blockBg = when {
                                        isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.44f else 0.14f)
                                        isPureWhite -> Color.White
                                        else -> MaterialTheme.colorScheme.surfaceContainerLowest
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = blockBg,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isLiquid) Color.White.copy(alpha = if (isLightTone) 0.55f else 0.24f)
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .tactileSpringPress(blockInteraction, pressedScale = 0.97f)
                                            .clickable(interactionSource = blockInteraction, indication = null) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectBlock(block)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(
                                                        if (isLiquid) Color(0xFF38BDF8).copy(alpha = 0.24f)
                                                        else primaryAccent.copy(alpha = 0.14f)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isLiquid) Color.White else primaryAccent,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = block.text,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                                    fontWeight = if (block.isBold) FontWeight.Bold else FontWeight.Medium,
                                                    fontStyle = if (block.isItalic) FontStyle.Italic else FontStyle.Normal,
                                                    color = titleColor,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val confPct = (block.confidence * 100f).roundToInt()
                                                Text(
                                                    text = "${block.sourceTag} • $confPct%",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = subColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = tr("Edit Block"),
                                                tint = if (isLiquid) Color(0xFF7DD3FC) else secondaryAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // =================================================================
            // FLOATING BOTTOM PAGE NAVIGATOR CAPSULE
            // =================================================================
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                OcrGlassContainer(
                    cornerRadius = 28.dp,
                    backgroundColor = glassSurfaceBg,
                    border = glassBorderStroke,
                    isLiquid = isLiquid,
                    modifier = Modifier
                        .then(if (isLandscape) Modifier.widthIn(min = 320.dp, max = 460.dp) else Modifier.fillMaxWidth())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OcrCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Previous Page"),
                            enabled = selectedPageIndex > 0,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPreviousPage()
                            },
                            size = 48.dp,
                            tint = if (isLiquid) Color.White else primaryAccent,
                            containerTint = if (isLiquid) Color.White.copy(alpha = if (isLightTone) 0.42f else 0.18f) else primaryAccent.copy(alpha = 0.12f),
                            modifier = Modifier.testTag("ocr_prev_page_button")
                        )

                        Text(
                            text = "${tr("Page")} ${selectedPageIndex + 1} ${tr("of")} ${pages.size} • ${currentPage.textEdits.size} ${tr("text edits")}",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )

                        OcrCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = tr("Next Page"),
                            enabled = selectedPageIndex < pages.size - 1,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNextPage()
                            },
                            size = 48.dp,
                            tint = if (isLiquid) Color.White else primaryAccent,
                            containerTint = if (isLiquid) Color.White.copy(alpha = if (isLightTone) 0.42f else 0.18f) else primaryAccent.copy(alpha = 0.12f),
                            modifier = Modifier.testTag("ocr_next_page_button")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Fullscreen Pinch-to-Zoom OCR Page Inspection & Inline Editing Dialog.
 */
@Composable
internal fun OcrFullscreenPageDialog(
    currentPage: PageItem,
    pageIndex: Int,
    totalPages: Int,
    documentName: String,
    detectedBlocks: List<PdfEditableTextBlock>,
    showRegionGuides: Boolean,
    onToggleGuides: () -> Unit,
    onSelectBlock: (PdfEditableTextBlock) -> Unit,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    onDismiss: () -> Unit,
    pageCanvasContent: @Composable (PageItem, List<PdfEditableTextBlock>) -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    FullScreenStudioDialog(
        onDismissRequest = onDismiss
    ) { dismissAnimated ->
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Transparent
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                ProvideClampedFontScale(maxScale = 1.18f) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                when {
                                    isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.74f) else Color(0xFF0F172A).copy(alpha = 0.82f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            )
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { dismissAnimated() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("ocr_fullscreen_close")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = tr("Close"), tint = titleColor)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = documentName.ifBlank { tr("PDF Reader & OCR Editor") },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tr("Page")} ${pageIndex + 1} ${tr("of")} $totalPages • ${tr("Pinch to zoom • Tap text to edit")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = subColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            onClick = onToggleGuides,
                            shape = CircleShape,
                            color = if (showRegionGuides) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GridView,
                                    contentDescription = null,
                                    tint = if (showRegionGuides) MaterialTheme.colorScheme.primary else subColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (showRegionGuides) tr("Guides On") else tr("Guides Off"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (showRegionGuides) MaterialTheme.colorScheme.primary else titleColor
                                )
                            }
                        }
                        IconButton(
                            onClick = { zoomScale = (zoomScale + 0.5f).coerceIn(1f, 4f) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = tr("Zoom In"), tint = titleColor)
                        }
                        IconButton(
                            onClick = {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.ZoomOut, contentDescription = tr("Reset Zoom"), tint = titleColor)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                zoomScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                if (zoomScale > 1.01f) {
                                    panOffset += pan
                                } else {
                                    panOffset = Offset.Zero
                                }
                            }
                        }
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        pageCanvasContent(currentPage, detectedBlocks)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OcrCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("Previous Page"),
                        enabled = pageIndex > 0,
                        onClick = {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                            onPreviousPage()
                        },
                        size = 48.dp,
                        tint = titleColor
                    )
                    Text(
                        text = "${tr("Page")} ${pageIndex + 1} / $totalPages",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    OcrCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = tr("Next Page"),
                        enabled = pageIndex < totalPages - 1,
                        onClick = {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                            onNextPage()
                        },
                        size = 48.dp,
                        tint = titleColor
                    )
                }
            }
        }
    }
}

@Composable
private fun OcrGlassContainer(
    cornerRadius: Dp,
    backgroundColor: Color,
    border: BorderStroke,
    isLiquid: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val materialBlurEnabled = LocalMaterialBlurEnabled.current
    val isM3BlurActive = !isLiquid && materialBlurEnabled
    Box(modifier = modifier) {
        if (isLiquid) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f)
                    .liquidFrostedPanel(cornerRadius = cornerRadius, borderAlpha = 0.34f, isButton = false, useBackgroundOnly = true)
            )
        } else if (isM3BlurActive) {
            Material3ExpressiveBlurBackdrop(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(0f),
                cornerRadius = cornerRadius,
                baseColor = MaterialTheme.colorScheme.surfaceContainerLow,
                accentColor = MaterialTheme.colorScheme.primary,
                useBackgroundOnly = true,
                blurRadius = 26.dp
            )
        }
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = backgroundColor,
            border = border,
            shadowElevation = if (isLiquid || isM3BlurActive) 0.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
        ) {
            content()
        }
    }
}

@Composable
private fun OcrCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    size: Dp = 44.dp,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerTint: Color? = null,
    modifier: Modifier = Modifier
) {
    StudioCircleActionButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        onLongClick = onLongClick,
        onDoubleClick = onDoubleClick,
        enabled = enabled,
        tint = tint,
        containerTint = containerTint,
        size = size,
        modifier = modifier
    )
}

@Composable
private fun OcrPortraitActionTile(
    label: String,
    icon: ImageVector,
    isPrimaryGradient: Boolean,
    isActive: Boolean,
    isCompactAccent: Boolean = false,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isPrimaryGradient)
    val interaction = remember { MutableInteractionSource() }
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    val bgBrush = when {
        isLiquid && isPrimaryGradient -> Brush.verticalGradient(
            listOf(Color(0xFF38BDF8).copy(alpha = 0.85f), Color(0xFF0284C7).copy(alpha = 0.92f))
        )
        isLiquid -> Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isLightTone) 0.56f else 0.22f),
                Color.White.copy(alpha = if (isLightTone) 0.38f else 0.13f)
            )
        )
        isPrimaryGradient -> Brush.linearGradient(
            listOf(
                if (isCompactAccent) primaryColor.copy(alpha = 0.92f) else primaryColor,
                if (isCompactAccent) secondaryColor else secondaryColor.copy(alpha = 0.95f)
            )
        )
        else -> Brush.verticalGradient(
            listOf(
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        )
    }

    val fgColor by animateColorAsState(
        targetValue = when {
            isLiquid -> if (isLightTone && !isPrimaryGradient) MaterialTheme.colorScheme.onSurface else Color.White
            isPrimaryGradient -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "ocr_tile_fg"
    )
    val iconColor = when {
        isPrimaryGradient -> Color.White
        isLiquid && !isLightTone -> Color.White
        isActive -> primaryColor
        else -> MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = modifier
            .height(64.dp)
            .tactileSpringPress(interaction, pressedScale = 0.94f)
            .shadow(
                elevation = if (isLiquid) 0.dp else if (isPrimaryGradient) 5.dp else 2.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = primaryColor,
                spotColor = primaryColor
            )
            .clip(RoundedCornerShape(18.dp))
            .background(bgBrush, RoundedCornerShape(18.dp))
            .border(
                width = 1.dp,
                brush = when {
                    isLiquid -> specularRim
                    isPrimaryGradient -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    else -> Brush.linearGradient(listOf(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)))
                },
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(interactionSource = interaction, indication = null, enabled = !isLoading, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = fgColor,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 12.sp),
                fontWeight = FontWeight.Bold,
                color = fgColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OcrLandscapeActionPill(
    label: String,
    icon: ImageVector,
    isHighlighted: Boolean,
    isSubtleHighlight: Boolean = false,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isHighlighted && !isSubtleHighlight)
    val interaction = remember { MutableInteractionSource() }

    val strongGradient = isHighlighted && !isSubtleHighlight
    val bgBrush = when {
        isLiquid && strongGradient -> Brush.horizontalGradient(
            listOf(Color(0xFF38BDF8).copy(alpha = 0.80f), Color(0xFF0284C7).copy(alpha = 0.88f))
        )
        isLiquid -> Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = if (isLightTone) 0.54f else if (isHighlighted) 0.24f else 0.16f),
                Color.White.copy(alpha = if (isLightTone) 0.40f else if (isHighlighted) 0.18f else 0.12f)
            )
        )
        strongGradient -> Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
        else -> Brush.horizontalGradient(
            listOf(
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        )
    }

    val fgColor = when {
        isLiquid -> if (isLightTone && !strongGradient) MaterialTheme.colorScheme.onSurface else Color.White
        strongGradient -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val iconTint = when {
        strongGradient -> Color.White
        isLiquid && !isLightTone -> Color.White
        isHighlighted -> primaryColor
        else -> primaryColor
    }

    Box(
        modifier = modifier
            .height(42.dp)
            .tactileSpringPress(interaction, pressedScale = 0.95f)
            .shadow(
                elevation = if (isLiquid) 0.dp else if (strongGradient) 4.dp else 1.dp,
                shape = CircleShape,
                ambientColor = primaryColor,
                spotColor = primaryColor
            )
            .clip(CircleShape)
            .background(bgBrush, CircleShape)
            .border(
                width = 1.dp,
                brush = when {
                    isLiquid -> specularRim
                    isHighlighted && isSubtleHighlight -> Brush.linearGradient(listOf(primaryColor.copy(alpha = 0.40f), secondaryColor.copy(alpha = 0.30f)))
                    else -> Brush.linearGradient(listOf(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f), MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)))
                },
                shape = CircleShape
            )
            .clickable(interactionSource = interaction, indication = null, enabled = !isLoading, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = fgColor, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
            } else {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                fontWeight = FontWeight.Bold,
                color = fgColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OcrGradientPillButton(
    label: String,
    icon: ImageVector,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val interaction = remember { MutableInteractionSource() }

    val bgBrush = when {
        isLiquid -> Brush.horizontalGradient(listOf(Color(0xFF38BDF8).copy(alpha = 0.88f), Color(0xFF0284C7).copy(alpha = 0.94f)))
        else -> Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
    }
    val fgColor = Color.White

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .tactileSpringPress(interaction, pressedScale = 0.95f)
            .shadow(
                elevation = 5.dp,
                shape = CircleShape,
                ambientColor = primaryColor,
                spotColor = primaryColor
            )
            .clip(CircleShape)
            .background(bgBrush, CircleShape)
            .border(
                width = if (isLiquid) 1.1.dp else 0.dp,
                brush = specularRim,
                shape = CircleShape
            )
            .clickable(interactionSource = interaction, indication = null, enabled = !isLoading, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = fgColor, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
            } else {
                Icon(imageVector = icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(17.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = FontWeight.ExtraBold,
                color = fgColor,
                maxLines = 1
            )
        }
    }
}
