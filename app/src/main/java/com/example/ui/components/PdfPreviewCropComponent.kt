package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.model.CropRect
import com.example.model.PageItem
import com.example.ui.theme.ExpressiveMotion
import com.example.util.PdfRendererHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal enum class DragHandleType {
    NONE,
    MOVE_BOX,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    EDGE_TOP,
    EDGE_BOTTOM,
    EDGE_LEFT,
    EDGE_RIGHT
}

internal fun applyCropDrag(
    current: CropRect,
    dragHandle: DragHandleType,
    dx: Float,
    dy: Float,
    imageW: Float,
    imageH: Float,
    targetRatio: Float?
): CropRect {
    val minFrac = 0.04f
    val safeImgW = imageW.coerceAtLeast(1f)
    val safeImgH = imageH.coerceAtLeast(1f)
    val normRatio = if (targetRatio != null && targetRatio > 0f) {
        targetRatio * (safeImgH / safeImgW)
    } else {
        null
    }

    var newL = current.left
    var newT = current.top
    var newR = current.right
    var newB = current.bottom

    when (dragHandle) {
        DragHandleType.MOVE_BOX -> {
            val boxW = current.widthFrac
            val boxH = current.heightFrac
            val targetL = (current.left + dx).coerceIn(0f, (1f - boxW).coerceAtLeast(0f))
            val targetT = (current.top + dy).coerceIn(0f, (1f - boxH).coerceAtLeast(0f))
            newL = targetL
            newT = targetT
            newR = (targetL + boxW).coerceAtMost(1f)
            newB = (targetT + boxH).coerceAtMost(1f)
        }
        DragHandleType.TOP_LEFT -> {
            val candL = (current.left + dx).coerceIn(0f, (current.right - minFrac).coerceAtLeast(0f))
            val candT = (current.top + dy).coerceIn(0f, (current.bottom - minFrac).coerceAtLeast(0f))
            if (normRatio == null) {
                newL = candL
                newT = candT
            } else {
                val maxW = minOf(newR, newB * normRatio).coerceAtLeast(0.001f)
                val minW = maxOf(minFrac, minFrac * normRatio).coerceAtMost(maxW)
                val desiredW = if (kotlin.math.abs(dx) >= kotlin.math.abs(dy)) {
                    newR - candL
                } else {
                    (newB - candT) * normRatio
                }
                val w = desiredW.coerceIn(minW, maxW)
                val h = (w / normRatio).coerceIn(0.001f, newB)
                newL = (newR - w).coerceAtLeast(0f)
                newT = (newB - h).coerceAtLeast(0f)
            }
        }
        DragHandleType.TOP_RIGHT -> {
            val candR = (current.right + dx).coerceIn((current.left + minFrac).coerceAtMost(1f), 1f)
            val candT = (current.top + dy).coerceIn(0f, (current.bottom - minFrac).coerceAtLeast(0f))
            if (normRatio == null) {
                newR = candR
                newT = candT
            } else {
                val maxW = minOf(1f - newL, newB * normRatio).coerceAtLeast(0.001f)
                val minW = maxOf(minFrac, minFrac * normRatio).coerceAtMost(maxW)
                val desiredW = if (kotlin.math.abs(dx) >= kotlin.math.abs(dy)) {
                    candR - newL
                } else {
                    (newB - candT) * normRatio
                }
                val w = desiredW.coerceIn(minW, maxW)
                val h = (w / normRatio).coerceIn(0.001f, newB)
                newR = (newL + w).coerceAtMost(1f)
                newT = (newB - h).coerceAtLeast(0f)
            }
        }
        DragHandleType.BOTTOM_LEFT -> {
            val candL = (current.left + dx).coerceIn(0f, (current.right - minFrac).coerceAtLeast(0f))
            val candB = (current.bottom + dy).coerceIn((current.top + minFrac).coerceAtMost(1f), 1f)
            if (normRatio == null) {
                newL = candL
                newB = candB
            } else {
                val maxW = minOf(newR, (1f - newT) * normRatio).coerceAtLeast(0.001f)
                val minW = maxOf(minFrac, minFrac * normRatio).coerceAtMost(maxW)
                val desiredW = if (kotlin.math.abs(dx) >= kotlin.math.abs(dy)) {
                    newR - candL
                } else {
                    (candB - newT) * normRatio
                }
                val w = desiredW.coerceIn(minW, maxW)
                val h = (w / normRatio).coerceIn(0.001f, 1f - newT)
                newL = (newR - w).coerceAtLeast(0f)
                newB = (newT + h).coerceAtMost(1f)
            }
        }
        DragHandleType.BOTTOM_RIGHT -> {
            val candR = (current.right + dx).coerceIn((current.left + minFrac).coerceAtMost(1f), 1f)
            val candB = (current.bottom + dy).coerceIn((current.top + minFrac).coerceAtMost(1f), 1f)
            if (normRatio == null) {
                newR = candR
                newB = candB
            } else {
                val maxW = minOf(1f - newL, (1f - newT) * normRatio).coerceAtLeast(0.001f)
                val minW = maxOf(minFrac, minFrac * normRatio).coerceAtMost(maxW)
                val desiredW = if (kotlin.math.abs(dx) >= kotlin.math.abs(dy)) {
                    candR - newL
                } else {
                    (candB - newT) * normRatio
                }
                val w = desiredW.coerceIn(minW, maxW)
                val h = (w / normRatio).coerceIn(0.001f, 1f - newT)
                newR = (newL + w).coerceAtMost(1f)
                newB = (newT + h).coerceAtMost(1f)
            }
        }
        DragHandleType.EDGE_TOP -> {
            val candT = (current.top + dy).coerceIn(0f, (current.bottom - minFrac).coerceAtLeast(0f))
            if (normRatio == null) {
                newT = candT
            } else {
                val maxH = minOf(newB, 1f / normRatio).coerceAtLeast(0.001f)
                val minH = maxOf(minFrac, minFrac / normRatio).coerceAtMost(maxH)
                val h = (newB - candT).coerceIn(minH, maxH)
                val w = (h * normRatio).coerceIn(0.001f, 1f)
                val centerW = (current.left + current.right) / 2f
                newT = (newB - h).coerceAtLeast(0f)
                newL = (centerW - w / 2f).coerceIn(0f, (1f - w).coerceAtLeast(0f))
                newR = (newL + w).coerceAtMost(1f)
            }
        }
        DragHandleType.EDGE_BOTTOM -> {
            val candB = (current.bottom + dy).coerceIn((current.top + minFrac).coerceAtMost(1f), 1f)
            if (normRatio == null) {
                newB = candB
            } else {
                val maxH = minOf(1f - newT, 1f / normRatio).coerceAtLeast(0.001f)
                val minH = maxOf(minFrac, minFrac / normRatio).coerceAtMost(maxH)
                val h = (candB - newT).coerceIn(minH, maxH)
                val w = (h * normRatio).coerceIn(0.001f, 1f)
                val centerW = (current.left + current.right) / 2f
                newB = (newT + h).coerceAtMost(1f)
                newL = (centerW - w / 2f).coerceIn(0f, (1f - w).coerceAtLeast(0f))
                newR = (newL + w).coerceAtMost(1f)
            }
        }
        DragHandleType.EDGE_LEFT -> {
            val candL = (current.left + dx).coerceIn(0f, (current.right - minFrac).coerceAtLeast(0f))
            if (normRatio == null) {
                newL = candL
            } else {
                val maxW = minOf(newR, normRatio).coerceAtLeast(0.001f)
                val minW = maxOf(minFrac, minFrac * normRatio).coerceAtMost(maxW)
                val w = (newR - candL).coerceIn(minW, maxW)
                val h = (w / normRatio).coerceIn(0.001f, 1f)
                val centerH = (current.top + current.bottom) / 2f
                newL = (newR - w).coerceAtLeast(0f)
                newT = (centerH - h / 2f).coerceIn(0f, (1f - h).coerceAtLeast(0f))
                newB = (newT + h).coerceAtMost(1f)
            }
        }
        DragHandleType.EDGE_RIGHT -> {
            val candR = (current.right + dx).coerceIn((current.left + minFrac).coerceAtMost(1f), 1f)
            if (normRatio == null) {
                newR = candR
            } else {
                val maxW = minOf(1f - newL, normRatio).coerceAtLeast(0.001f)
                val minW = maxOf(minFrac, minFrac * normRatio).coerceAtMost(maxW)
                val w = (candR - newL).coerceIn(minW, maxW)
                val h = (w / normRatio).coerceIn(0.001f, 1f)
                val centerH = (current.top + current.bottom) / 2f
                newR = (newL + w).coerceAtMost(1f)
                newT = (centerH - h / 2f).coerceIn(0f, (1f - h).coerceAtLeast(0f))
                newB = (newT + h).coerceAtMost(1f)
            }
        }
        DragHandleType.NONE -> Unit
    }

    return CropRect(
        left = newL.coerceIn(0f, 1f - minFrac),
        top = newT.coerceIn(0f, 1f - minFrac),
        right = newR.coerceIn((newL + minFrac).coerceAtMost(1f), 1f),
        bottom = newB.coerceIn((newT + minFrac).coerceAtMost(1f), 1f)
    )
}

internal enum class CropControlSection(val label: String) {
    PRESETS("Presets"),
    ASPECT("Ratio"),
    NUDGE("Nudge")
}

/**
 * Aspect ratio constraints for PDF document crop definition.
 */
enum class PdfCropAspectRatio(val label: String, val ratio: Float?) {
    FREE("Freeform", null),
    ORIGINAL("Original", -1f),
    SQUARE("1:1", 1.0f),
    FOUR_THREE("4:3", 4f / 3f),
    SIXTEEN_NINE("16:9", 16f / 9f),
    A_SERIES("A4 / ISO", 1f / 1.4142f)
}

/**
 * PDF Preview and Visual Cropping Component using Jetpack Compose.
 *
 * Displays a document page with high-fidelity vector rendering via Android's native PdfRenderer
 * and delegates to the Material 3 Expressive Crop Studio with interactive drag handles,
 * rule-of-thirds guides, aspect ratio locks, margin presets, and micro-nudging steppers.
 */
@Composable
fun PdfPreviewCropComponent(
    page: PageItem,
    modifier: Modifier = Modifier,
    initialCropRect: CropRect = page.cropRect ?: CropRect.FULL,
    onCropRegionChange: (CropRect) -> Unit = {},
    showControls: Boolean = true,
    showPreviewToggle: Boolean = true,
    showDimensionsHud: Boolean = true,
    showBatchApply: Boolean = false,
    allPagesCount: Int = 1,
    currentPageIndex: Int = 0,
    onPageSelected: ((Int) -> Unit)? = null,
    onApplyCrop: ((cropRect: CropRect, applyToAll: Boolean) -> Unit)? = null,
    onCancel: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val normalizedRot = com.example.model.normalizeRotationDegrees(page.rotationDegrees)
    val isQuarterTurn = normalizedRot == 90 || normalizedRot == 270
    var renderedBitmap by remember(page.id, normalizedRot) { mutableStateOf<Bitmap?>(null) }
    var docDimensionsPt by remember(page.id, normalizedRot) {
        val rawW = if (page.pdfPageWidthPt > 0) page.pdfPageWidthPt else page.bitmap.width
        val rawH = if (page.pdfPageHeightPt > 0) page.pdfPageHeightPt else page.bitmap.height
        mutableStateOf(if (isQuarterTurn) Pair(rawH, rawW) else Pair(rawW, rawH))
    }

    // Silent high-res rendering under the hood via native Android PdfRenderer
    LaunchedEffect(page.id, normalizedRot) {
        val result: Pair<Bitmap, Pair<Int, Int>>? = withContext(Dispatchers.IO) {
            val pdfFile = PdfRendererHelper.ensurePdfFileForPage(context, page)
            val renderResult = PdfRendererHelper.renderPageWithPdfRenderer(
                pdfFile = pdfFile,
                pageIndex = page.originalPageIndex,
                densityMultiplier = 2.0f,
                rotationDegrees = normalizedRot
            )
            if (renderResult != null) {
                renderResult
            } else {
                val fallback = if (normalizedRot != 0) {
                    PdfRendererHelper.rotateBitmap(page.bitmap, normalizedRot)
                } else {
                    page.bitmap
                }
                val rawW = if (page.pdfPageWidthPt > 0) page.pdfPageWidthPt else page.bitmap.width
                val rawH = if (page.pdfPageHeightPt > 0) page.pdfPageHeightPt else page.bitmap.height
                Pair(fallback, if (isQuarterTurn) Pair(rawH, rawW) else Pair(rawW, rawH))
            }
        }
        if (result != null) {
            val isStillActive = kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive == true
            if (!isStillActive) {
                if (result.first !== page.bitmap && !result.first.isRecycled) {
                    result.first.recycle()
                }
            } else {
                // Do not synchronously recycle previous bitmaps handed to Compose/RenderThread;
                // Android ART GC reclaims native pixel memory safely once drawing finishes.
                renderedBitmap = result.first
                docDimensionsPt = result.second
            }
        }
    }

    androidx.compose.runtime.DisposableEffect(page.id, normalizedRot) {
        onDispose {
            renderedBitmap = null
        }
    }

    val fallbackBitmap = remember(page.bitmap, normalizedRot) {
        if (normalizedRot != 0 && !page.bitmap.isRecycled) {
            PdfRendererHelper.rotateBitmap(page.bitmap, normalizedRot)
        } else {
            page.bitmap
        }
    }

    val displayBitmap = renderedBitmap?.takeIf { !it.isRecycled } ?: fallbackBitmap

    PdfPreviewCropComponent(
        bitmap = displayBitmap,
        pageWidthPt = docDimensionsPt.first,
        pageHeightPt = docDimensionsPt.second,
        sourceName = page.sourceName,
        modifier = modifier,
        initialCropRect = initialCropRect,
        cropSessionKey = "${page.id}_$normalizedRot",
        onCropRegionChange = onCropRegionChange,
        showControls = showControls,
        showPreviewToggle = showPreviewToggle,
        showDimensionsHud = showDimensionsHud,
        showBatchApply = showBatchApply,
        allPagesCount = allPagesCount,
        currentPageIndex = currentPageIndex,
        onPageSelected = onPageSelected,
        onApplyCrop = onApplyCrop,
        onCancel = onCancel
    )
}

/**
 * Bitmap-based PDF Preview & Crop Component.
 */
@Composable
fun PdfPreviewCropComponent(
    bitmap: Bitmap,
    pageWidthPt: Int = bitmap.width,
    pageHeightPt: Int = bitmap.height,
    sourceName: String = "Document Page",
    modifier: Modifier = Modifier,
    initialCropRect: CropRect = CropRect.FULL,
    cropSessionKey: Any = bitmap,
    onCropRegionChange: (CropRect) -> Unit = {},
    showControls: Boolean = true,
    showPreviewToggle: Boolean = true,
    showDimensionsHud: Boolean = true,
    showBatchApply: Boolean = false,
    allPagesCount: Int = 1,
    currentPageIndex: Int = 0,
    onPageSelected: ((Int) -> Unit)? = null,
    onApplyCrop: ((cropRect: CropRect, applyToAll: Boolean) -> Unit)? = null,
    onCancel: (() -> Unit)? = null
) {
    var currentCropRect by remember(cropSessionKey) {
        mutableStateOf(initialCropRect)
    }
    var isPreviewMode by remember(cropSessionKey) { mutableStateOf(false) }
    var selectedAspectRatio by remember(cropSessionKey) { mutableStateOf(PdfCropAspectRatio.FREE) }
    var selectedSection by remember { mutableStateOf(CropControlSection.PRESETS) }
    var applyToAllPages by remember { mutableStateOf(false) }
    var isGuillotineCutting by remember(cropSessionKey) { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("pdf_preview_crop_component")
    ) {
        val isLandscapeSplit = maxWidth > maxHeight && maxWidth >= 520.dp
        val isCompactLandscapeHeight = isLandscapeSplit && maxHeight < 440.dp

        PageCropExpressiveStudio(
            bitmap = bitmap,
            currentCropRect = currentCropRect,
            isPreviewMode = isPreviewMode,
            selectedAspectRatio = selectedAspectRatio,
            selectedSection = selectedSection,
            applyToAllPages = applyToAllPages,
            isGuillotineCutting = isGuillotineCutting,
            isLandscapeSplit = isLandscapeSplit,
            showControls = showControls,
            showPreviewToggle = showPreviewToggle,
            showBatchApply = showBatchApply,
            allPagesCount = allPagesCount,
            currentPageIndex = currentPageIndex,
            onPageSelected = onPageSelected,
            onCropRectChange = { newRect ->
                currentCropRect = newRect
                onCropRegionChange(newRect)
            },
            onTogglePreview = { isPreviewMode = !isPreviewMode },
            onResetCrop = {
                currentCropRect = CropRect.FULL
                isPreviewMode = false
                selectedAspectRatio = PdfCropAspectRatio.FREE
                onCropRegionChange(CropRect.FULL)
            },
            onSelectSection = { selectedSection = it },
            onSelectAspectRatio = { aspect ->
                selectedAspectRatio = aspect
                val snapped = snapCropRectToAspectRatio(
                    current = currentCropRect,
                    aspectRatio = aspect,
                    bmpW = bitmap.width.toFloat(),
                    bmpH = bitmap.height.toFloat()
                )
                currentCropRect = snapped
                onCropRegionChange(snapped)
            },
            onToggleApplyAll = { applyToAllPages = it },
            hasApplyAction = onApplyCrop != null,
            onCancel = onCancel,
            onTriggerApply = {
                if (!currentCropRect.isFull) {
                    isGuillotineCutting = true
                } else {
                    onApplyCrop?.invoke(currentCropRect, applyToAllPages)
                }
            },
            onGuillotineComplete = {
                isGuillotineCutting = false
                onApplyCrop?.invoke(currentCropRect, applyToAllPages)
            }
        )
    }
}

/**
 * Interactive Touch Canvas rendering the document page with precision visual crop frame handles,
 * darkened vignette scrim, rule-of-thirds composition guides, and aspect ratio constraints.
 */
@Composable
internal fun PdfDocumentInteractiveCanvas(
    bitmap: Bitmap,
    cropRect: CropRect,
    isPreviewOnly: Boolean,
    aspectRatio: PdfCropAspectRatio,
    onCropRectChange: (CropRect) -> Unit
) {
    val density = LocalDensity.current
    var dragHandle by remember { mutableStateOf(DragHandleType.NONE) }

    val currentCropState = rememberUpdatedState(cropRect)
    val onCropChangeState = rememberUpdatedState(onCropRectChange)

    val isDragging = dragHandle != DragHandleType.NONE
    val cropBoxSpring = remember { spring<Float>(dampingRatio = 0.72f, stiffness = 500f) }

    // Instant 1:1 tracking while dragging, smooth spring glide for presets / aspect lock / nudge / reset
    val animLeft by animateFloatAsState(
        targetValue = cropRect.left,
        animationSpec = if (isDragging) snap() else cropBoxSpring,
        label = "crop_anim_left"
    )
    val animTop by animateFloatAsState(
        targetValue = cropRect.top,
        animationSpec = if (isDragging) snap() else cropBoxSpring,
        label = "crop_anim_top"
    )
    val animRight by animateFloatAsState(
        targetValue = cropRect.right,
        animationSpec = if (isDragging) snap() else cropBoxSpring,
        label = "crop_anim_right"
    )
    val animBottom by animateFloatAsState(
        targetValue = cropRect.bottom,
        animationSpec = if (isDragging) snap() else cropBoxSpring,
        label = "crop_anim_bottom"
    )

    // Continuous spring blend between interactive crop editor (0f) and zoomed cropped preview (1f)
    val previewBlend by animateFloatAsState(
        targetValue = if (isPreviewOnly) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "crop_preview_blend"
    )

    // Tactile grip expansion on touch drag
    val activeHaloProgress by animateFloatAsState(
        targetValue = if (dragHandle != DragHandleType.NONE && dragHandle != DragHandleType.MOVE_BOX) 1f else 0f,
        animationSpec = ExpressiveMotion.bouncyScale,
        label = "crop_handle_halo"
    )
    val gripScale by animateFloatAsState(
        targetValue = if (dragHandle != DragHandleType.NONE) 1.16f else 1.0f,
        animationSpec = ExpressiveMotion.bouncyScale,
        label = "crop_grip_scale"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return@BoxWithConstraints
        val containerW = (maxWidth.value * density.density).coerceAtLeast(1f)
        val containerH = (maxHeight.value * density.density).coerceAtLeast(1f)

        val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
        val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)

        // Fit page bitmap inside viewport preserving aspect ratio
        val scale = minOf(containerW / bmpW, containerH / bmpH)
        val imageW = (bmpW * scale).coerceAtLeast(1f)
        val imageH = (bmpH * scale).coerceAtLeast(1f)
        val imageLeft = (containerW - imageW) / 2f
        val imageTop = (containerH - imageH) / 2f

        // Touch target radius for corners and edges (at least 48dp touchable zone)
        val cornerTouchRadiusPx = with(density) { 38.dp.toPx() }
        val edgeTouchRadiusPx = with(density) { 32.dp.toPx() }

        val cachedBmpImage = remember(bitmap) { bitmap.asImageBitmap() }
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("pdf_renderer_crop_canvas")
                .pointerInput(imageW, imageH, imageLeft, imageTop, isPreviewOnly, aspectRatio) {
                    if (isPreviewOnly) return@pointerInput

                    detectDragGestures(
                        onDragStart = { offset ->
                            val current = currentCropState.value
                            val x = offset.x
                            val y = offset.y

                            val boxLeftPx = imageLeft + current.left * imageW
                            val boxTopPx = imageTop + current.top * imageH
                            val boxRightPx = imageLeft + current.right * imageW
                            val boxBottomPx = imageTop + current.bottom * imageH

                            dragHandle = hitTestCropDragHandle(
                                touchX = offset.x,
                                touchY = offset.y,
                                boxLeftPx = boxLeftPx,
                                boxTopPx = boxTopPx,
                                boxRightPx = boxRightPx,
                                boxBottomPx = boxBottomPx,
                                cornerTouchRadiusPx = cornerTouchRadiusPx,
                                edgeTouchRadiusPx = edgeTouchRadiusPx
                            )
                        },
                        onDragEnd = {
                            dragHandle = DragHandleType.NONE
                        },
                        onDragCancel = {
                            dragHandle = DragHandleType.NONE
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (dragHandle == DragHandleType.NONE || imageW <= 0f || imageH <= 0f) return@detectDragGestures

                            val current = currentCropState.value
                            val dx = dragAmount.x / imageW
                            val dy = dragAmount.y / imageH

                            val targetRatio = when (aspectRatio) {
                                PdfCropAspectRatio.FREE -> null
                                PdfCropAspectRatio.ORIGINAL -> if (bmpH > 0f) bmpW / bmpH else null
                                else -> aspectRatio.ratio
                            }

                            val updatedRect = applyCropDrag(
                                current = current,
                                dragHandle = dragHandle,
                                dx = dx,
                                dy = dy,
                                imageW = imageW,
                                imageH = imageH,
                                targetRatio = targetRatio
                            )
                            onCropChangeState.value(updatedRect)
                        }
                    )
                }
        ) {
            val bmpImage = cachedBmpImage
            val t = previewBlend.coerceIn(0f, 1f)
            val overlayAlpha = (1f - t).coerceIn(0f, 1f)

            val fullBoxL = imageLeft + animLeft * imageW
            val fullBoxT = imageTop + animTop * imageH
            val fullBoxR = imageLeft + animRight * imageW
            val fullBoxB = imageTop + animBottom * imageH
            val fullBoxW = (fullBoxR - fullBoxL).coerceAtLeast(2f)
            val fullBoxH = (fullBoxB - fullBoxT).coerceAtLeast(2f)

            val cropWPxF = ((animRight - animLeft) * bmpW).coerceAtLeast(2f)
            val cropHPxF = ((animBottom - animTop) * bmpH).coerceAtLeast(2f)
            val previewScale = minOf((containerW * 0.90f) / cropWPxF, (containerH * 0.90f) / cropHPxF)
            val previewW = cropWPxF * previewScale
            val previewH = cropHPxF * previewScale
            val previewLeft = (containerW - previewW) / 2f
            val previewTop = (containerH - previewH) / 2f

            // Continuous spring interpolation of the crop frame between Edit and Preview views
            val boxL = fullBoxL + (previewLeft - fullBoxL) * t
            val boxT = fullBoxT + (previewTop - fullBoxT) * t
            val boxW = fullBoxW + (previewW - fullBoxW) * t
            val boxH = fullBoxH + (previewH - fullBoxH) * t
            val boxR = boxL + boxW
            val boxB = boxT + boxH

            val fracW = (animRight - animLeft).coerceAtLeast(0.04f)
            val fracH = (animBottom - animTop).coerceAtLeast(0.04f)
            val curImgW = boxW / fracW
            val curImgH = boxH / fracH
            val curImgL = boxL - animLeft * curImgW
            val curImgT = boxT - animTop * curImgH

            // 1. Background uncropped document (fades out cleanly as preview zooms in)
            if (overlayAlpha > 0.01f) {
                drawImage(
                    image = bmpImage,
                    dstOffset = IntOffset(curImgL.roundToInt(), curImgT.roundToInt()),
                    dstSize = IntSize(curImgW.roundToInt().coerceAtLeast(1), curImgH.roundToInt().coerceAtLeast(1)),
                    alpha = overlayAlpha
                )
            }

            // 2. Crisp Cropped Document Interior (white paper backing + clipped document region)
            drawRect(
                color = Color.White,
                topLeft = Offset(boxL, boxT),
                size = Size(boxW, boxH)
            )
            clipRect(left = boxL, top = boxT, right = boxR, bottom = boxB) {
                drawImage(
                    image = bmpImage,
                    dstOffset = IntOffset(curImgL.roundToInt(), curImgT.roundToInt()),
                    dstSize = IntSize(curImgW.roundToInt().coerceAtLeast(1), curImgH.roundToInt().coerceAtLeast(1))
                )
            }

            // 3. Unified Scrim, Rule-of-Thirds Grid, Glowing Border, & Circular Corner/Edge Handles
            drawUnifiedCropFrameOverlay(
                imgLeft = curImgL,
                imgTop = curImgT,
                imgW = curImgW,
                imgH = curImgH,
                boxL = boxL,
                boxT = boxT,
                boxR = boxR,
                boxB = boxB,
                overlayAlpha = overlayAlpha,
                dragHandle = dragHandle,
                gripScale = gripScale,
                activeHaloProgress = activeHaloProgress
            )
        }
    }
}

private fun snapCropRectToAspectRatio(
    current: CropRect,
    aspectRatio: PdfCropAspectRatio,
    bmpW: Float,
    bmpH: Float
): CropRect {
    if (bmpW <= 0f || bmpH <= 0f) return current
    val targetRatio = when (aspectRatio) {
        PdfCropAspectRatio.FREE -> return current
        PdfCropAspectRatio.ORIGINAL -> bmpW / bmpH
        else -> aspectRatio.ratio ?: return current
    }.coerceAtLeast(0.05f)

    val centerX = (current.left + current.right) / 2f
    val centerY = (current.top + current.bottom) / 2f

    var newW = current.widthFrac * bmpW
    var newH = newW / targetRatio
    if (newH > bmpH * 0.92f) {
        newH = (current.heightFrac * bmpH).coerceAtMost(bmpH * 0.92f)
        newW = newH * targetRatio
    }
    if (newW > bmpW * 0.92f) {
        newW = bmpW * 0.92f
        newH = newW / targetRatio
    }

    val fracW = (newW / bmpW).coerceIn(0.12f, 1f)
    val fracH = (newH / bmpH).coerceIn(0.12f, 1f)

    var newL = centerX - fracW / 2f
    var newT = centerY - fracH / 2f
    if (newL < 0f) newL = 0f
    if (newT < 0f) newT = 0f
    if (newL + fracW > 1f) newL = 1f - fracW
    if (newT + fracH > 1f) newT = 1f - fracH

    return CropRect(
        left = newL.coerceIn(0f, 0.92f),
        top = newT.coerceIn(0f, 0.92f),
        right = (newL + fracW).coerceIn(0.08f, 1f),
        bottom = (newT + fracH).coerceIn(0.08f, 1f)
    )
}

/**
 * 1-Tap Auto-Trim Whitespace algorithm.
 * Scans bitmap edges to detect where text or graphics start and returns a tight uniform CropRect.
 */
fun autoTrimMargins(bitmap: Bitmap): CropRect {
    if (bitmap.isRecycled || bitmap.width <= 2 || bitmap.height <= 2) return CropRect.FULL
    val w = bitmap.width
    val h = bitmap.height
    val pixels = try {
        IntArray(w * h).also { bitmap.getPixels(it, 0, w, 0, 0, w, h) }
    } catch (_: OutOfMemoryError) {
        return CropRect.FULL
    }

    var top = 0
    var bottom = h - 1
    var left = 0
    var right = w - 1
    var foundContent = false

    fun isContentPixel(pixel: Int): Boolean {
        val a = (pixel ushr 24) and 0xFF
        if (a <= 30) return false
        val r = (pixel ushr 16) and 0xFF
        val g = (pixel ushr 8) and 0xFF
        val b = pixel and 0xFF
        return r < 235 || g < 235 || b < 235
    }

    // Scan Top down
    topLoop@ for (y in 0 until h step 2) {
        val rowOffset = y * w
        for (x in 0 until w step 4) {
            if (isContentPixel(pixels[rowOffset + x])) {
                top = y
                foundContent = true
                break@topLoop
            }
        }
    }
    if (!foundContent) return CropRect.FULL

    // Scan Bottom up
    bottomLoop@ for (y in h - 1 downTo top step 2) {
        val rowOffset = y * w
        for (x in 0 until w step 4) {
            if (isContentPixel(pixels[rowOffset + x])) {
                bottom = y
                break@bottomLoop
            }
        }
    }

    // Scan Left right
    leftLoop@ for (x in 0 until w step 2) {
        for (y in top..bottom step 4) {
            if (isContentPixel(pixels[y * w + x])) {
                left = x
                break@leftLoop
            }
        }
    }

    // Scan Right left
    rightLoop@ for (x in w - 1 downTo left step 2) {
        for (y in top..bottom step 4) {
            if (isContentPixel(pixels[y * w + x])) {
                right = x
                break@rightLoop
            }
        }
    }

    if (top >= bottom || left >= right) return CropRect.FULL

    val padX = (w * 0.015f).toInt()
    val padY = (h * 0.015f).toInt()
    val cropLeft = ((left - padX).coerceAtLeast(0)).toFloat() / w
    val cropTop = ((top - padY).coerceAtLeast(0)).toFloat() / h
    val cropRight = ((right + padX).coerceAtMost(w)).toFloat() / w
    val cropBottom = ((bottom + padY).coerceAtMost(h)).toFloat() / h

    if (cropRight - cropLeft < 0.02f || cropBottom - cropTop < 0.02f) return CropRect.FULL
    return CropRect(cropLeft, cropTop, cropRight, cropBottom)
}
