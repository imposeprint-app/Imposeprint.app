package com.example.model

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.example.util.PdfRendererHelper
import kotlin.math.roundToInt

/**
 * Normalizes any signed rotation angle into [0, 360) (e.g. -90 -> 270, 450 -> 90).
 */
fun normalizeRotationDegrees(degrees: Int): Int = ((degrees % 360) + 360) % 360

/**
 * Normalized bounding box for page cropping (coordinates 0.0f .. 1.0f).
 * (left, top) = top-left corner, (right, bottom) = bottom-right corner.
 */
@Immutable
data class CropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f
) {
    val isFull: Boolean
        get() = left <= 0.001f && top <= 0.001f && right >= 0.999f && bottom >= 0.999f

    val widthFrac: Float
        get() = (right - left).coerceAtLeast(0.01f)

    val heightFrac: Float
        get() = (bottom - top).coerceAtLeast(0.01f)

    // Percentage of margins trimmed from each side
    val leftPercent: Int get() = (left * 100f).roundToInt()
    val topPercent: Int get() = (top * 100f).roundToInt()
    val rightPercent: Int get() = ((1f - right) * 100f).roundToInt()
    val bottomPercent: Int get() = ((1f - bottom) * 100f).roundToInt()

    /**
     * Rotates this normalized crop rectangle clockwise by [deltaDegrees] (multiples of 90°)
     * so crop boundaries stay aligned with the rotated page pixels.
     */
    fun rotated(deltaDegrees: Int): CropRect {
        if (isFull) return FULL
        val normalized = normalizeRotationDegrees(deltaDegrees)
        return when (normalized) {
            90 -> CropRect(
                left = (1f - bottom).coerceIn(0f, 1f),
                top = left.coerceIn(0f, 1f),
                right = (1f - top).coerceIn(0f, 1f),
                bottom = right.coerceIn(0f, 1f)
            )
            180 -> CropRect(
                left = (1f - right).coerceIn(0f, 1f),
                top = (1f - bottom).coerceIn(0f, 1f),
                right = (1f - left).coerceIn(0f, 1f),
                bottom = (1f - top).coerceIn(0f, 1f)
            )
            270 -> CropRect(
                left = top.coerceIn(0f, 1f),
                top = (1f - right).coerceIn(0f, 1f),
                right = bottom.coerceIn(0f, 1f),
                bottom = (1f - left).coerceIn(0f, 1f)
            )
            else -> this
        }
    }

    /**
     * Composes a secondary print-only [subCrop] inside this crop rectangle without mutating the
     * underlying document page crop. Coordinates remain in full oriented page space [0..1].
     */
    fun composeSubCrop(subCrop: CropRect?): CropRect {
        if (subCrop == null || subCrop.isFull) return this
        if (isFull) return subCrop
        val newLeft = (left + subCrop.left * widthFrac).coerceIn(0f, 0.98f)
        val newTop = (top + subCrop.top * heightFrac).coerceIn(0f, 0.98f)
        val newRight = (left + subCrop.right * widthFrac).coerceIn(newLeft + 0.02f, 1f)
        val newBottom = (top + subCrop.bottom * heightFrac).coerceIn(newTop + 0.02f, 1f)
        return CropRect(
            left = newLeft,
            top = newTop,
            right = newRight,
            bottom = newBottom
        )
    }

    companion object {
        val FULL = CropRect(0f, 0f, 1f, 1f)

        fun composePrintCrop(baseCrop: CropRect?, printOnlyCrop: CropRect?): CropRect? {
            if (printOnlyCrop == null || printOnlyCrop.isFull) return baseCrop
            return (baseCrop ?: FULL).composeSubCrop(printOnlyCrop)
        }
    }
}

/**
 * Per-cell transformation for scaling (shrink/expand) and panning inside a sheet cell slot.
 */
@Immutable
data class CellTransform(
    val scale: Float = 1.0f,      // 0.25f .. 3.0f (shrink or expand image inside cell)
    val offsetXPt: Float = 0f,    // Horizontal pan inside cell
    val offsetYPt: Float = 0f     // Vertical pan inside cell
)

/**
 * Editable text block detected via OCR or PDFBox font stream on a page.
 */
@Immutable
data class PdfEditableTextBlock(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val normalizedLeft: Float,   // 0.0 .. 1.0 relative to page width
    val normalizedTop: Float,    // 0.0 .. 1.0 relative to page height
    val normalizedRight: Float,
    val normalizedBottom: Float,
    val fontSizePt: Float = 12f,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val fontName: String? = null,
    val textColorHex: String = "#000000",
    val backgroundColorHex: String = "#FFFFFF",
    val isSerif: Boolean = false,
    val confidence: Float = 1.0f,
    val sourceTag: String = "OCR",
    val rotationDegrees: Int = 0
) {
    /**
     * Rotates this text block's normalized coordinates and text orientation clockwise by
     * [deltaDegrees] (multiples of 90°) so text stays locked to the exact page content.
     */
    fun rotated(deltaDegrees: Int): PdfEditableTextBlock {
        val delta = normalizeRotationDegrees(deltaDegrees)
        if (delta == 0) return this
        val r = CropRect(normalizedLeft, normalizedTop, normalizedRight, normalizedBottom).rotated(delta)
        return copy(
            normalizedLeft = r.left,
            normalizedTop = r.top,
            normalizedRight = r.right,
            normalizedBottom = r.bottom,
            rotationDegrees = normalizeRotationDegrees(rotationDegrees + delta)
        )
    }

    /**
     * Remaps this text block's normalized coordinates when a page's crop changes from [oldCrop]
     * to [newCrop] (both in full oriented page coordinates).
     * First un-projects from [oldCrop] back to full oriented page space, then projects into
     * [newCrop]. Returns null if the block falls completely outside [newCrop].
     */
    fun remappedForCropChange(oldCrop: CropRect?, newCrop: CropRect?): PdfEditableTextBlock? {
        val effOld = oldCrop?.takeIf { !it.isFull }
        val fullL = if (effOld != null) effOld.left + normalizedLeft * effOld.widthFrac else normalizedLeft
        val fullR = if (effOld != null) effOld.left + normalizedRight * effOld.widthFrac else normalizedRight
        val fullT = if (effOld != null) effOld.top + normalizedTop * effOld.heightFrac else normalizedTop
        val fullB = if (effOld != null) effOld.top + normalizedBottom * effOld.heightFrac else normalizedBottom

        val effNew = newCrop?.takeIf { !it.isFull }
        if (effNew == null) {
            val safeL = fullL.coerceIn(0f, 1f)
            val safeR = fullR.coerceIn(safeL, 1f)
            val safeT = fullT.coerceIn(0f, 1f)
            val safeB = fullB.coerceIn(safeT, 1f)
            if (safeR - safeL <= 0.002f || safeB - safeT <= 0.002f) return null
            return copy(
                normalizedLeft = safeL,
                normalizedTop = safeT,
                normalizedRight = safeR,
                normalizedBottom = safeB
            )
        }

        if (fullR <= effNew.left || fullL >= effNew.right || fullB <= effNew.top || fullT >= effNew.bottom) {
            return null
        }

        val clampedL = maxOf(fullL, effNew.left)
        val clampedR = minOf(fullR, effNew.right)
        val clampedT = maxOf(fullT, effNew.top)
        val clampedB = minOf(fullB, effNew.bottom)

        val newL = ((clampedL - effNew.left) / effNew.widthFrac).coerceIn(0f, 1f)
        val newR = ((clampedR - effNew.left) / effNew.widthFrac).coerceIn(newL, 1f)
        val newT = ((clampedT - effNew.top) / effNew.heightFrac).coerceIn(0f, 1f)
        val newB = ((clampedB - effNew.top) / effNew.heightFrac).coerceIn(newT, 1f)

        if (newR - newL <= 0.002f || newB - newT <= 0.002f) return null
        return copy(
            normalizedLeft = newL,
            normalizedTop = newT,
            normalizedRight = newR,
            normalizedBottom = newB
        )
    }
}

/**
 * Google Docs / Microsoft Word-style inline comment attached to a document page or slide.
 */
@Immutable
data class PageComment(
    val id: String = java.util.UUID.randomUUID().toString(),
    val author: String = "You",
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val isResolved: Boolean = false
)

/**
 * Represents a single extracted or created document page.
 */
@Stable
data class PageItem(
    val id: String,
    val sourceName: String,
    val originalPageIndex: Int, // 0-based
    val bitmap: Bitmap,
    val rotationDegrees: Int = 0,
    val isBlank: Boolean = false,
    val cropRect: CropRect? = null,
    val croppedBitmap: Bitmap? = null,
    val pdfFilePath: String? = null,
    val pdfPageWidthPt: Int = 0,
    val pdfPageHeightPt: Int = 0,
    val textEdits: List<PdfEditableTextBlock> = emptyList(),
    val highResBitmap: Bitmap? = null,
    val sourceImagePath: String? = null,
    val speakerNotes: String = "",
    val comments: List<PageComment> = emptyList()
) {
    val displayTitle: String
        get() = if (isBlank) "Blank Page" else "$sourceName P.${originalPageIndex + 1}"

    /**
     * Highest-resolution uncropped bitmap buffer held directly in workspace state for export,
     * bypassing UI preview textures and preview-resolution [croppedBitmap].
     */
    val exportBaseBitmap: Bitmap
        get() = highResBitmap?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 } ?: bitmap

    /**
     * Returns true when this workspace page owns a higher-resolution bitmap buffer, untouched
     * source image file, or backing vector PDF beyond the UI preview texture.
     */
    fun hasHigherResWorkspaceBuffer(): Boolean {
        val hiRes = highResBitmap
        if (hiRes != null && !hiRes.isRecycled && (hiRes.width > bitmap.width || hiRes.height > bitmap.height)) {
            return true
        }
        if (!sourceImagePath.isNullOrBlank()) return true
        if (!pdfFilePath.isNullOrBlank()) return true
        return false
    }

    /**
     * Fully rendered bitmap representing this page, with rotation and crop applied.
     * Cached via lazy to prevent continuous bitmap allocation and GC pressure on every frame.
     */
    val effectiveBitmap: Bitmap by lazy {
        if (croppedBitmap != null && !croppedBitmap.isRecycled) {
            croppedBitmap
        } else {
            val normalizedRot = normalizeRotationDegrees(rotationDegrees)
            val oriented = if (normalizedRot != 0) {
                PdfRendererHelper.rotateBitmap(bitmap, normalizedRot)
            } else {
                bitmap
            }
            if (cropRect != null && !cropRect.isFull) {
                val cropped = PdfRendererHelper.cropBitmap(oriented, cropRect)
                if (oriented !== bitmap && cropped !== oriented && !oriented.isRecycled) {
                    oriented.recycle()
                }
                cropped
            } else {
                oriented
            }
        }
    }

    val isCropped: Boolean
        get() = cropRect != null && !cropRect.isFull

    val isLandscape: Boolean
        get() {
            if (isBlank) return false
            if (croppedBitmap != null && !croppedBitmap.isRecycled && croppedBitmap.width > 0 && croppedBitmap.height > 0) {
                return croppedBitmap.width > croppedBitmap.height
            }
            val rot = normalizeRotationDegrees(rotationDegrees)
            val usePdfPts = (bitmap.isRecycled || bitmap.width <= 1 || bitmap.height <= 1) &&
                pdfPageWidthPt > 1 && pdfPageHeightPt > 1
            val rawW = if (usePdfPts) pdfPageWidthPt.toFloat() else bitmap.width.toFloat().coerceAtLeast(1f)
            val rawH = if (usePdfPts) pdfPageHeightPt.toFloat() else bitmap.height.toFloat().coerceAtLeast(1f)
            val orientedW = if (rot == 90 || rot == 270) rawH else rawW
            val orientedH = if (rot == 90 || rot == 270) rawW else rawH
            val effW = orientedW * (cropRect?.widthFrac ?: 1f)
            val effH = orientedH * (cropRect?.heightFrac ?: 1f)
            return effW > effH
        }

    val orientationLabel: String
        get() = if (isLandscape) "Landscape" else "Portrait"

    val rotationLabel: String
        get() = "${normalizeRotationDegrees(rotationDegrees)}°"
}

/**
 * N-in-1 imposition layout modes.
 */
enum class LayoutMode(val label: String, val pagesPerSheet: Int, val cols: Int, val rows: Int) {
    ONE_IN_ONE("1-in-1 (1-Up)", 1, 1, 1),
    TWO_IN_ONE("2-in-1 (Side-by-Side)", 2, 2, 1),
    TWO_IN_ONE_VERTICAL("2-Up Stack", 2, 1, 2),
    THREE_IN_ONE("3-in-1 (Hero + 2)", 3, 2, 2),
    THREE_IN_ONE_HORIZONTAL("3-in-1 (Row of 3)", 3, 3, 1),
    THREE_IN_ONE_VERTICAL("3-in-1 (Column of 3)", 3, 1, 3),
    FOUR_IN_ONE("4-in-1 (2×2 Grid)", 4, 2, 2),
    FOUR_IN_ONE_HORIZONTAL("4-in-1 (4×1 Row)", 4, 4, 1),
    FOUR_IN_ONE_VERTICAL("4-in-1 (1×4 Column)", 4, 1, 4),
    SIX_IN_ONE("6-in-1 (3×2 Grid)", 6, 3, 2),
    SIX_IN_ONE_VERTICAL("6-in-1 (2×3 Grid)", 6, 2, 3),
    EIGHT_IN_ONE("8-in-1 (4×2 Grid)", 8, 4, 2),
    EIGHT_IN_ONE_VERTICAL("8-in-1 (2×4 Grid)", 8, 2, 4),
    NINE_IN_ONE("9-in-1 (3×3 Grid)", 9, 3, 3),
    TWELVE_IN_ONE("12-in-1 (4×3 Grid)", 12, 4, 3),
    TWELVE_IN_ONE_VERTICAL("12-in-1 (3×4 Grid)", 12, 3, 4),
    SIXTEEN_IN_ONE("16-in-1 (4×4 Grid)", 16, 4, 4),
    TWENTY_FOUR_IN_ONE("24-in-1 (6×4 Grid)", 24, 6, 4),
    THIRTY_TWO_IN_ONE("32-in-1 (8×4 Grid)", 32, 8, 4),
    CUSTOM_GRID("Custom Grid (N×M)", 0, 0, 0);
}

/**
 * Page ordering scheme across sheets.
 */
enum class ImpositionOrder(val label: String, val description: String) {
    SEQUENTIAL(
        "Sequential",
        "Pages fill sheets left-to-right, top-to-bottom in consecutive order (1, 2, 3, 4...)."
    ),
    BOOKLET(
        "Booklet (Saddle-Stitch)",
        "Reorders pages into 4-page folding signatures for double-sided folding into a booklet."
    ),
    CUT_AND_STACK(
        "Cut & Stack",
        "Orders sheets so cutting the printed stack down the middle creates two consecutive blocks."
    ),
    STEP_AND_REPEAT(
        "Step & Repeat",
        "Duplicates each page to fill its entire sheet (ideal for badges, cards, labels)."
    ),
    MINI_ZINE_8(
        "Mini-Zine (8-Fold 1-Sheet)",
        "Imposes 8 pages onto a single sheet oriented for folding & slitting into an 8-page pocket zine."
    ),
    POSTER_TILING(
        "Poster Tiling (Split 1 to N)",
        "Slices a single page across a grid of sheets (2×2, 3×3) with alignment tabs for printing large wall posters."
    ),
    POSTER_TILING_ALL(
        "Poster Tiling (Split N to N)",
        "Slices ALL pages across a grid of sheets (2×2, 3×3) with alignment tabs for large multi-page posters."
    )
}

/**
 * Standard paper sizes in PostScript points (72 points = 1 inch).
 */
enum class PaperSize(val label: String, val widthPt: Float, val heightPt: Float) {
    A4("A4 (210 × 297 mm)", 595.28f, 841.89f),
    LETTER("US Letter (8.5 × 11 in)", 612f, 792f),
    LEGAL("US Legal (8.5 × 14 in)", 612f, 1008f),
    TABLOID("Tabloid / Ledger (11 × 17 in)", 792f, 1224f),
    A3("A3 (297 × 420 mm)", 841.89f, 1190.55f);
}

enum class SheetOrientation(val label: String) {
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape"),
    AUTO("Auto-Fit")
}

enum class WatermarkPosition(val label: String) {
    DIAGONAL("Diagonal Center"),
    HEADER("Top Header"),
    FOOTER("Bottom Footer")
}

enum class PaginationStyle(val label: String) {
    NONE("None"),
    NUMERIC("1, 2, 3..."),
    PAGE_OF_TOTAL("Page 1 of N"),
    OUTER_CORNER("Outer Corner Booklet")
}

@Immutable
data class DraftPrintSettings(
    val printerId: String = "pageweaver_inapp_station",
    val presetId: String = "PRINT_MASTER",
    val copies: Int = 1,
    val isDoubleSided: Boolean = true,
    val duplexEdgeName: String = "LONG_EDGE",
    val isBlackAndWhite: Boolean = false,
    val paperSizeOverride: PaperSize? = null,
    val orientationOverride: SheetOrientation? = null,
    val printQuality: PdfOptimizationPreset = PdfOptimizationPreset.PRINT_MASTER,
    val sheetFilterName: String = "ALL",
    val excludedSheetNumbers: Set<Int> = emptySet(),
    val printCropRect: CropRect? = null,
    val printLayoutModeOverride: LayoutMode? = null,
    val printImpositionOrderOverride: ImpositionOrder? = null,
    val printMarginPtOverride: Float? = null,
    val printSpacingPtOverride: Float? = null,
    val printShowCutLinesOverride: Boolean? = null,
    val hasCustomSaved: Boolean = false
) {
    val hasPrintCropOrLayoutOverride: Boolean
        get() = (printCropRect != null && !printCropRect.isFull) ||
            printLayoutModeOverride != null ||
            printImpositionOrderOverride != null ||
            printMarginPtOverride != null ||
            printSpacingPtOverride != null ||
            printShowCutLinesOverride != null
}

@Immutable
data class SheetConfig(
    val layoutMode: LayoutMode = LayoutMode.TWO_IN_ONE,
    val impositionOrder: ImpositionOrder = ImpositionOrder.SEQUENTIAL,
    val paperSize: PaperSize = PaperSize.A4,
    val orientation: SheetOrientation = SheetOrientation.AUTO,
    val drawMargins: Boolean = false,
    val marginPt: Float = 0f,
    val spacingPt: Float = 0f,
    val showCutLines: Boolean = false,
    val showSheetPageNumbers: Boolean = false,
    val showOriginalBadge: Boolean = false,
    val expandOddFinalPage: Boolean = true,
    val rotateExpandedOddPage: Boolean = true,
    val watermarkText: String = "",
    val watermarkOpacity: Float = 0.20f,
    val watermarkPosition: WatermarkPosition = WatermarkPosition.DIAGONAL,
    val isEcoMode: Boolean = false,
    val showPrinterSlug: Boolean = false,
    val documentTitle: String = "Untitled Document",
    val perSheetOrientation: Map<Int, SheetOrientation> = emptyMap(),
    val bleedPt: Float = 0f,
    val cropMarkOffsetPt: Float = 4f,
    val cropMarkLengthPt: Float = 12f,
    val cropMarkWeightPt: Float = 0.75f,
    val safeMarginPt: Float = 0f,
    val showSafeZoneGuide: Boolean = false,
    val showBleedGuide: Boolean = false,
    val customCols: Int = 2,
    val customRows: Int = 2,
    val creepPt: Float = 0f,
    val cmykSimulationMode: Boolean = false,
    val batesPrefix: String = "DOC-",
    val batesStartNumber: Int = 1,
    val batesDigits: Int = 5,
    val showBatesNumbering: Boolean = false,
    val paginationStyle: PaginationStyle = PaginationStyle.NONE,
    val paginationFontSizePt: Float = 9f,
    val paperStockGsm: Int = 80,
    val cellTransforms: Map<String, CellTransform> = emptyMap(), // Keyed by PageItem.id
    val posterGridRows: Int = 2,
    val posterGridCols: Int = 2,
    val posterOverlapPt: Float = 14f,
    val posterTargetPageId: String? = null,
    val duplexBackOffsetXMm: Float = 0f,
    val duplexBackOffsetYMm: Float = 0f,
    val qrStampText: String = "",
    val signatureStampText: String = "",
    val sanitizeMetadata: Boolean = false,
    val pdfPassword: String = "",
    val pdfAuthor: String = "",
    val pdfKeywords: String = "",
    val pdfSubject: String = "",
    val pdfCreator: String = "ImposePrint",
    val printSettings: DraftPrintSettings = DraftPrintSettings()
) {
    val bleedMm: Float get() = bleedPt / 2.83465f
    val safeMarginMm: Float get() = safeMarginPt / 2.83465f
    val cropMarkOffsetMm: Float get() = cropMarkOffsetPt / 2.83465f
    val cropMarkLengthMm: Float get() = cropMarkLengthPt / 2.83465f
    val creepMm: Float get() = creepPt / 2.83465f
    val duplexBackOffsetXPt: Float get() = duplexBackOffsetXMm * 2.83465f
    val duplexBackOffsetYPt: Float get() = duplexBackOffsetYMm * 2.83465f

    val effectiveCols: Int
        get() = if (layoutMode == LayoutMode.CUSTOM_GRID) customCols.coerceIn(1, 8) else layoutMode.cols

    val effectiveRows: Int
        get() = if (layoutMode == LayoutMode.CUSTOM_GRID) customRows.coerceIn(1, 8) else layoutMode.rows

    val effectivePagesPerSheet: Int
        get() = if (layoutMode == LayoutMode.CUSTOM_GRID) (effectiveCols * effectiveRows) else layoutMode.pagesPerSheet

    fun calculateSpineThicknessMm(pageCount: Int): Float =
        ((pageCount / 2f) * (paperStockGsm / 800f)).coerceAtLeast(0.1f)

    /**
     * Effective margin accounting for the drawMargins toggle.
     */
    val effectiveMargin: Float
        get() = if (drawMargins) marginPt else 0f
    /**
     * Effective paper width and height depending on orientation and layout.
     */
    fun getEffectiveDimensions(): Pair<Float, Float> {
        val baseW = paperSize.widthPt
        val baseH = paperSize.heightPt
        val cols = effectiveCols
        val rows = effectiveRows
        return when (orientation) {
            SheetOrientation.PORTRAIT -> Pair(minOf(baseW, baseH), maxOf(baseW, baseH))
            SheetOrientation.LANDSCAPE -> Pair(maxOf(baseW, baseH), minOf(baseW, baseH))
            SheetOrientation.AUTO -> {
                // If cols > rows, landscape usually gives better cell aspect ratio
                if (cols > rows) {
                    Pair(maxOf(baseW, baseH), minOf(baseW, baseH))
                } else {
                    Pair(minOf(baseW, baseH), maxOf(baseW, baseH))
                }
            }
        }
    }
}

/**
 * Represents a compiled sheet containing placed cells.
 */
@Immutable
data class ComposedSheet(
    val sheetIndex: Int,
    val totalSheets: Int,
    val cells: List<SheetCell>,
    val sheetWidth: Float,
    val sheetHeight: Float,
    val isOddExpanded: Boolean = false,
    val totalPages: Int = 0
) {
    val isLandscape: Boolean get() = sheetWidth > sheetHeight
    val orientationLabel: String get() = if (isLandscape) "Landscape" else "Portrait"
    val effectiveTotalPages: Int get() = if (totalPages > 0) totalPages else totalSheets
}

/**
 * A single cell slot within a sheet.
 */
@Immutable
data class SheetCell(
    val slotIndex: Int,
    val pageItem: PageItem?, // null if blank filler
    val boundsLeft: Float,
    val boundsTop: Float,
    val boundsRight: Float,
    val boundsBottom: Float,
    val isExpandedFullSheet: Boolean = false,
    val rotationOffset: Int = 0,
    val tileCol: Int = 0,
    val tileRow: Int = 0,
    val totalTileCols: Int = 1,
    val totalTileRows: Int = 1,
    val isTiled: Boolean = false
)

/**
 * Reusable Prepress Preset Profile combining layout, imposition order, paper size, creep, and marks.
 */
@Immutable
data class PrepressPresetProfile(
    val id: String,
    val name: String,
    val subtitle: String,
    val layoutMode: LayoutMode,
    val impositionOrder: ImpositionOrder,
    val paperSize: PaperSize = PaperSize.A4,
    val marginPt: Float = 24f,
    val spacingPt: Float = 12f,
    val creepPt: Float = 0f,
    val showCutLines: Boolean = true,
    val isEcoMode: Boolean = false
) {
    fun applyTo(config: SheetConfig): SheetConfig = config.copy(
        layoutMode = layoutMode,
        impositionOrder = impositionOrder,
        paperSize = paperSize,
        drawMargins = marginPt > 0f,
        marginPt = marginPt,
        spacingPt = spacingPt,
        creepPt = creepPt,
        showCutLines = showCutLines,
        isEcoMode = isEcoMode
    )

    companion object {
        val BUILTIN_PRESETS = listOf(
            PrepressPresetProfile(
                id = "a5_booklet_a4",
                name = "A5 Saddle Booklet",
                subtitle = "2-Up Booklet • A4 • 0.5mm Creep",
                layoutMode = LayoutMode.TWO_IN_ONE,
                impositionOrder = ImpositionOrder.BOOKLET,
                paperSize = PaperSize.A4,
                marginPt = 18f,
                spacingPt = 0f,
                creepPt = 1.4f,
                showCutLines = true
            ),
            PrepressPresetProfile(
                id = "business_cards_8up",
                name = "8× Business Cards",
                subtitle = "Step & Repeat 8-Up • Cut Marks",
                layoutMode = LayoutMode.EIGHT_IN_ONE,
                impositionOrder = ImpositionOrder.STEP_AND_REPEAT,
                paperSize = PaperSize.A4,
                marginPt = 20f,
                spacingPt = 8f,
                showCutLines = true
            ),
            PrepressPresetProfile(
                id = "lecture_notes_4up",
                name = "4-Up Eco Lecture Notes",
                subtitle = "2×2 Sequential • Toner Saver",
                layoutMode = LayoutMode.FOUR_IN_ONE,
                impositionOrder = ImpositionOrder.SEQUENTIAL,
                paperSize = PaperSize.A4,
                marginPt = 16f,
                spacingPt = 10f,
                isEcoMode = true
            ),
            PrepressPresetProfile(
                id = "pocket_zine_8",
                name = "8-Page Pocket Zine",
                subtitle = "1-Sheet Fold & Slit Mini-Zine",
                layoutMode = LayoutMode.EIGHT_IN_ONE,
                impositionOrder = ImpositionOrder.MINI_ZINE_8,
                paperSize = PaperSize.A4,
                marginPt = 12f,
                spacingPt = 4f,
                showCutLines = true
            ),
            PrepressPresetProfile(
                id = "cut_stack_tickets",
                name = "Cut & Stack Tickets",
                subtitle = "4-Up Guillotine Stack Order",
                layoutMode = LayoutMode.FOUR_IN_ONE,
                impositionOrder = ImpositionOrder.CUT_AND_STACK,
                paperSize = PaperSize.A4,
                marginPt = 18f,
                spacingPt = 6f,
                showCutLines = true
            )
        )
    }
}
