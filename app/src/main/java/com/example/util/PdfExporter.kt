package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.model.ComposedSheet
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.PdfOptimizationPreset
import com.example.model.SheetCell
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.model.WatermarkPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Filter for duplex printing passes (all sheets vs manual duplex passes).
 */
enum class SheetExportFilter(
    val label: String,
    val subtitle: String,
    val fileSuffix: String,
    val jobTitleSuffix: String
) {
    ALL(
        label = "All Sheets",
        subtitle = "Export complete document (standard duplex or single-sided)",
        fileSuffix = "",
        jobTitleSuffix = ""
    ),
    FRONT_ONLY(
        label = "Odd Sheets (1, 3, 5...)",
        subtitle = "Print Pass 1: Odd sheets first for manual 2-sided printing",
        fileSuffix = "_Odd_Pass1",
        jobTitleSuffix = " (Pass 1 - Odd)"
    ),
    BACK_ONLY(
        label = "Even Sheets (2, 4, 6...)",
        subtitle = "Print Pass 2: Even sheets in forward sequence",
        fileSuffix = "_Even_Pass2",
        jobTitleSuffix = " (Pass 2 - Even)"
    ),
    REVERSE_BACK_ONLY(
        label = "Alternate (Reverse Even)",
        subtitle = "Print Pass 2 in reverse order (...6, 4, 2) for direct tray re-feed",
        fileSuffix = "_Alt_ReverseEven",
        jobTitleSuffix = " (Pass 2 - Alternate)"
    );

    fun nextFilter(): SheetExportFilter = when (this) {
        ALL -> FRONT_ONLY
        FRONT_ONLY -> BACK_ONLY
        BACK_ONLY -> REVERSE_BACK_ONLY
        REVERSE_BACK_ONLY -> ALL
    }

    /**
     * Resolves 0-based page/sheet indices matching this duplex pass filter for [totalCount] items.
     */
    fun resolvePageIndices(totalCount: Int): List<Int> {
        if (totalCount <= 0) return emptyList()
        return when (this) {
            ALL -> (0 until totalCount).toList()
            FRONT_ONLY -> (0 until totalCount step 2).toList()
            BACK_ONLY -> (1 until totalCount step 2).toList()
            REVERSE_BACK_ONLY -> (1 until totalCount step 2).toList().reversed()
        }
    }
}

object PdfExporter {

    private val slugDateFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    }

    private class CanvasRenderCache {
        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            style = Paint.Style.STROKE
        }
        val cropMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            style = Paint.Style.STROKE
        }
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            alpha = 210
            style = Paint.Style.FILL
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        val bleedTintPaint = Paint().apply {
            color = Color.argb(16, 225, 29, 72)
            style = Paint.Style.FILL
        }
        val bleedBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(225, 29, 72)
            style = Paint.Style.STROKE
        }
        val bleedLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(225, 29, 72)
            isFakeBoldText = true
            textAlign = Paint.Align.LEFT
        }
        val foldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(99, 102, 241)
            style = Paint.Style.STROKE
        }
        val safeZonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(13, 148, 136)
            style = Paint.Style.STROKE
        }
        val safeZoneCornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(13, 148, 136)
            style = Paint.Style.STROKE
        }
        val safeZoneLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(13, 148, 136)
            isFakeBoldText = true
            textAlign = Paint.Align.LEFT
        }
        val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
            isFilterBitmap = true
            isDither = true
        }
        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(217, 119, 6)
            style = Paint.Style.STROKE
        }
        val guideLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 83, 9)
            isFakeBoldText = true
        }
        val paperFillPaint = Paint().apply { style = Paint.Style.FILL }
        val editPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val batesPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        val pageStampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            isFakeBoldText = true
        }
        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        val regPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
        }
        val patchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val slugPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textAlign = Paint.Align.LEFT
            isSubpixelText = true
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textAlign = Paint.Align.RIGHT
            isSubpixelText = true
        }
        val qrBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val qrBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            style = Paint.Style.STROKE
        }
        val qrModulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            style = Paint.Style.FILL
        }
        val qrLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        val sigBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 255, 255, 255)
            style = Paint.Style.FILL
        }
        val sigBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(3, 105, 161)
            style = Paint.Style.STROKE
        }
        val sigHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(3, 105, 161)
            isFakeBoldText = true
        }
        val sigTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
        }
        val srcRect = Rect()
        val destRect = RectF()
        val badgeRect = RectF()
        val stampRect = RectF()

        var lastDashScale = -1f
        var cutDashEffect: DashPathEffect? = null
        var bleedDashEffect: DashPathEffect? = null
        var foldDashEffect: DashPathEffect? = null
        var safeDashEffect: DashPathEffect? = null
        var guideDashEffect: DashPathEffect? = null

        fun ensureDashEffects(scale: Float) {
            if (lastDashScale != scale) {
                lastDashScale = scale
                cutDashEffect = DashPathEffect(floatArrayOf(6f * scale, 6f * scale), 0f)
                bleedDashEffect = DashPathEffect(floatArrayOf(5f * scale, 3.5f * scale), 0f)
                foldDashEffect = DashPathEffect(floatArrayOf(4f * scale, 4f * scale), 0f)
                safeDashEffect = DashPathEffect(floatArrayOf(4.5f * scale, 3f * scale), 0f)
                guideDashEffect = DashPathEffect(floatArrayOf(4f * scale, 3f * scale), 0f)
            }
        }
    }

    private val renderCache: ThreadLocal<CanvasRenderCache> = ThreadLocal.withInitial { CanvasRenderCache() }

    /**
     * Filters sheets according to manual duplex pass selection.
     */
    fun filterSheets(sheets: List<ComposedSheet>, filter: SheetExportFilter): List<ComposedSheet> {
        if (filter == SheetExportFilter.ALL) return sheets
        return filter.resolvePageIndices(sheets.size).map { sheets[it] }
    }

    /**
     * Selects composed sheets by 1-based sheet numbers in the exact custom sequence requested
     * (e.g. listOf(1, 2, 5, 7, 10)), skipping any out-of-range indices safely.
     */
    fun filterSheetsBySequence(
        sheets: List<ComposedSheet>,
        oneBasedSequence: List<Int>
    ): List<ComposedSheet> {
        if (sheets.isEmpty() || oneBasedSequence.isEmpty()) return emptyList()
        return oneBasedSequence.mapNotNull { sheetNum ->
            val zeroIndex = sheetNum - 1
            if (zeroIndex in sheets.indices) sheets[zeroIndex] else null
        }
    }

    /**
     * Calculates the list of composed sheets based on layout mode, imposition order, and margins.
     */
    fun composeSheets(pages: List<PageItem>, config: SheetConfig): List<ComposedSheet> {
        if (pages.isEmpty()) return emptyList()

        if (config.impositionOrder == ImpositionOrder.POSTER_TILING) {
            val (sheetW, sheetH) = config.getEffectiveDimensions()
            val gridCols = config.posterGridCols.coerceIn(1, 6)
            val gridRows = config.posterGridRows.coerceIn(1, 6)
            val tilesPerPage = gridCols * gridRows
            val resultSheets = mutableListOf<ComposedSheet>()

            val targetPage = pages.find { it.id == config.posterTargetPageId } ?: pages.first()
            var globalSheetIdx = 0

            val rawMarginPt = if (config.drawMargins) config.marginPt else 0f
            val safePosterMargin = rawMarginPt.coerceIn(0f, minOf((sheetW - 20f) / 2f, (sheetH - 20f) / 2f).coerceAtLeast(0f))
            for (row in 0 until gridRows) {
                for (col in 0 until gridCols) {
                    val cell = SheetCell(
                        slotIndex = 0,
                        pageItem = targetPage,
                        boundsLeft = safePosterMargin,
                        boundsTop = safePosterMargin,
                        boundsRight = sheetW - safePosterMargin,
                        boundsBottom = sheetH - safePosterMargin,
                        isExpandedFullSheet = true,
                        rotationOffset = 0,
                        tileCol = col,
                        tileRow = row,
                        totalTileCols = gridCols,
                        totalTileRows = gridRows,
                        isTiled = true
                    )
                    resultSheets.add(
                        ComposedSheet(
                            sheetIndex = globalSheetIdx,
                            totalSheets = tilesPerPage,
                            cells = listOf(cell),
                            sheetWidth = sheetW,
                            sheetHeight = sheetH,
                            isOddExpanded = false,
                            totalPages = pages.size
                        )
                    )
                    globalSheetIdx++
                }
            }
            return resultSheets
        }

        if (config.impositionOrder == ImpositionOrder.POSTER_TILING_ALL) {
            val (sheetW, sheetH) = config.getEffectiveDimensions()
            val gridCols = config.posterGridCols.coerceIn(1, 6)
            val gridRows = config.posterGridRows.coerceIn(1, 6)
            val tilesPerPage = gridCols * gridRows
            val totalSheets = pages.size * tilesPerPage
            val resultSheets = mutableListOf<ComposedSheet>()
            var globalSheetIdx = 0
            val rawMarginPt = if (config.drawMargins) config.marginPt else 0f
            val safePosterMargin = rawMarginPt.coerceIn(0f, minOf((sheetW - 20f) / 2f, (sheetH - 20f) / 2f).coerceAtLeast(0f))

            for (pageItem in pages) {
                for (row in 0 until gridRows) {
                    for (col in 0 until gridCols) {
                        val cell = SheetCell(
                            slotIndex = 0,
                            pageItem = pageItem,
                            boundsLeft = safePosterMargin,
                            boundsTop = safePosterMargin,
                            boundsRight = sheetW - safePosterMargin,
                            boundsBottom = sheetH - safePosterMargin,
                            isExpandedFullSheet = true,
                            rotationOffset = 0,
                            tileCol = col,
                            tileRow = row,
                            totalTileCols = gridCols,
                            totalTileRows = gridRows,
                            isTiled = true
                        )
                        resultSheets.add(
                            ComposedSheet(
                                sheetIndex = globalSheetIdx,
                                totalSheets = totalSheets,
                                cells = listOf(cell),
                                sheetWidth = sheetW,
                                sheetHeight = sheetH,
                                isOddExpanded = false,
                                totalPages = pages.size
                            )
                        )
                        globalSheetIdx++
                    }
                }
            }
            return resultSheets
        }

        val orderedPages = applyImpositionOrder(pages, config)
        val (defaultSheetW, defaultSheetH) = config.getEffectiveDimensions()

        val pagesPerSheet = config.effectivePagesPerSheet
        val totalSheets = (orderedPages.size + pagesPerSheet - 1) / pagesPerSheet

        val resultSheets = mutableListOf<ComposedSheet>()

        for (sheetIndex in 0 until totalSheets) {
            val customOrientation = config.perSheetOrientation[sheetIndex]
            val (sheetWidth, sheetHeight) = if (customOrientation != null) {
                val rawW = config.paperSize.widthPt
                val rawH = config.paperSize.heightPt
                when (customOrientation) {
                    SheetOrientation.PORTRAIT -> Pair(minOf(rawW, rawH), maxOf(rawW, rawH))
                    SheetOrientation.LANDSCAPE -> Pair(maxOf(rawW, rawH), minOf(rawW, rawH))
                    SheetOrientation.AUTO -> Pair(defaultSheetW, defaultSheetH)
                }
            } else {
                Pair(defaultSheetW, defaultSheetH)
            }

            val startIndex = sheetIndex * pagesPerSheet
            val sheetPages = mutableListOf<PageItem?>()
            for (slot in 0 until pagesPerSheet) {
                val pageIdx = startIndex + slot
                sheetPages.add(if (pageIdx < orderedPages.size) orderedPages[pageIdx] else null)
            }

            val nonNullPages = sheetPages.filterNotNull()
            val effectiveMarginPt = if (config.drawMargins) config.marginPt else 0f
            val maxMarginW = (sheetWidth - 20f) / 2f
            val maxMarginH = (sheetHeight - 20f) / 2f
            val safeMargin = effectiveMarginPt.coerceIn(0f, minOf(maxMarginW, maxMarginH))
            val usableWidth = maxOf(10f, sheetWidth - (safeMargin * 2))
            val usableHeight = maxOf(10f, sheetHeight - (safeMargin * 2))

            // Expand Odd / Solo Final Page option:
            // When enabled on non-folding multi-up layouts, expand a lone final-sheet page to cover the sheet.
            // Folding signatures (Booklet, Mini-Zine) must preserve exact half/slot geometry even when padded.
            val isFoldingLayout = config.impositionOrder == ImpositionOrder.BOOKLET ||
                config.impositionOrder == ImpositionOrder.MINI_ZINE_8
            if (config.expandOddFinalPage &&
                !isFoldingLayout &&
                sheetIndex == totalSheets - 1 &&
                config.layoutMode != LayoutMode.ONE_IN_ONE &&
                nonNullPages.size == 1
            ) {
                val soloPage = nonNullPages.first()
                var rotOffset = 0
                if (config.rotateExpandedOddPage && soloPage.rotationDegrees == 0) {
                    // Use non-allocating orientation geometry instead of triggering effectiveBitmap crop/rotation in layout math
                    val isSheetLandscape = usableWidth > usableHeight
                    if (isSheetLandscape != soloPage.isLandscape) {
                        rotOffset = 90
                    }
                }

                val expandedCell = SheetCell(
                    slotIndex = 0,
                    pageItem = soloPage,
                    boundsLeft = safeMargin,
                    boundsTop = safeMargin,
                    boundsRight = sheetWidth - safeMargin,
                    boundsBottom = sheetHeight - safeMargin,
                    isExpandedFullSheet = true,
                    rotationOffset = rotOffset
                )

                resultSheets.add(
                    ComposedSheet(
                        sheetIndex = sheetIndex,
                        totalSheets = totalSheets,
                        cells = listOf(expandedCell),
                        sheetWidth = sheetWidth,
                        sheetHeight = sheetHeight,
                        isOddExpanded = true,
                        totalPages = pages.size
                    )
                )
            } else {
                val rawCells = calculateCellSlots(
                    config = config,
                    sheetWidth = sheetWidth,
                    sheetHeight = sheetHeight,
                    marginPt = effectiveMarginPt,
                    spacingPt = config.spacingPt,
                    pages = sheetPages
                )

                // Booklet Creep Compensation:
                // Shifts inner physical leaves of saddle-stitch signatures toward the spine so
                // front and back sides of the same physical sheet receive identical registration shift.
                val totalPhysicalSheets = (totalSheets + 1) / 2
                val physicalSheetIndex = sheetIndex / 2
                val cells = if (config.impositionOrder == ImpositionOrder.BOOKLET && config.creepPt > 0f && totalPhysicalSheets > 1 && rawCells.size == 2) {
                    val creepFraction = physicalSheetIndex.toFloat() / (totalPhysicalSheets - 1).toFloat()
                    val creepShift = creepFraction * config.creepPt
                    rawCells.mapIndexed { idx, cell ->
                        if (idx == 0) {
                            // Left page moves right towards spine
                            cell.copy(boundsLeft = cell.boundsLeft + creepShift, boundsRight = cell.boundsRight + creepShift)
                        } else {
                            // Right page moves left towards spine
                            cell.copy(boundsLeft = cell.boundsLeft - creepShift, boundsRight = cell.boundsRight - creepShift)
                        }
                    }
                } else {
                    rawCells
                }

                resultSheets.add(
                    ComposedSheet(
                        sheetIndex = sheetIndex,
                        totalSheets = totalSheets,
                        cells = cells,
                        sheetWidth = sheetWidth,
                        sheetHeight = sheetHeight,
                        isOddExpanded = false,
                        totalPages = pages.size
                    )
                )
            }
        }

        return resultSheets
    }

    private fun applyImpositionOrder(pages: List<PageItem>, config: SheetConfig): List<PageItem?> {
        return when (config.impositionOrder) {
            ImpositionOrder.SEQUENTIAL -> pages

            ImpositionOrder.BOOKLET -> {
                // Booklet imposition typically applies to 2-in-1 (side by side spreads)
                // A booklet signature is a multiple of 4 pages
                val targetCount = ((pages.size + 3) / 4) * 4
                val paddedPages = MutableList<PageItem?>(targetCount) { i ->
                    if (i < pages.size) pages[i] else null
                }

                // Rearrange in saddle-stitch order:
                // For 8 pages: Sheet 1 Front: [8, 1], Back: [2, 7], Sheet 2 Front: [6, 3], Back: [4, 5]
                val bookletOrder = mutableListOf<PageItem?>()
                var left = 0
                var right = targetCount - 1
                var sheetCount = targetCount / 2

                for (s in 0 until sheetCount) {
                    if (s % 2 == 0) {
                        // Front spread
                        bookletOrder.add(paddedPages[right--])
                        bookletOrder.add(paddedPages[left++])
                    } else {
                        // Back spread
                        bookletOrder.add(paddedPages[left++])
                        bookletOrder.add(paddedPages[right--])
                    }
                }
                bookletOrder
            }

            ImpositionOrder.CUT_AND_STACK -> {
                val k = config.effectivePagesPerSheet
                val totalSheets = (pages.size + k - 1) / k
                val totalSlots = totalSheets * k
                val padded = MutableList<PageItem?>(totalSlots) { i ->
                    if (i < pages.size) pages[i] else null
                }
                val cutStackOrder = mutableListOf<PageItem?>()
                for (s in 0 until totalSheets) {
                    for (slot in 0 until k) {
                        val srcIdx = slot * totalSheets + s
                        cutStackOrder.add(if (srcIdx < padded.size) padded[srcIdx] else null)
                    }
                }
                cutStackOrder
            }

            ImpositionOrder.STEP_AND_REPEAT -> {
                // Each page is repeated to fill an entire sheet
                val k = config.effectivePagesPerSheet
                val repeatOrder = mutableListOf<PageItem?>()
                for (page in pages) {
                    for (slot in 0 until k) {
                        repeatOrder.add(page)
                    }
                }
                repeatOrder
            }

            ImpositionOrder.MINI_ZINE_8 -> {
                // 8 pages imposed per sheet (4 columns × 2 rows) in consecutive 8-page signatures.
                // Top row is rotated 180°: [P8, P7, P6, P5]
                // Bottom row is right-side up: [P1, P2, P3, P4]
                val signatureCount = ((pages.size + 7) / 8).coerceAtLeast(1)
                val zineOrder = mutableListOf<PageItem?>()
                for (sig in 0 until signatureCount) {
                    val base = sig * 8
                    val group = List<PageItem?>(8) { i ->
                        val idx = base + i
                        if (idx < pages.size) pages[idx] else null
                    }
                    zineOrder.addAll(
                        listOf(
                            group[7], group[6], group[5], group[4],
                            group[0], group[1], group[2], group[3]
                        )
                    )
                }
                zineOrder
            }

            ImpositionOrder.POSTER_TILING, ImpositionOrder.POSTER_TILING_ALL -> {
                // Poster tiling page slices are handled directly in composeSheets
                pages.map { it }
            }
        }
    }

    private fun calculateCellSlots(
        config: SheetConfig,
        sheetWidth: Float,
        sheetHeight: Float,
        marginPt: Float,
        spacingPt: Float,
        pages: List<PageItem?>
    ): List<SheetCell> {
        val layoutMode = config.layoutMode
        val maxMarginW = (sheetWidth - 20f) / 2f
        val maxMarginH = (sheetHeight - 20f) / 2f
        val safeMargin = marginPt.coerceIn(0f, minOf(maxMarginW, maxMarginH))
        val usableWidth = maxOf(10f, sheetWidth - (safeMargin * 2))
        val usableHeight = maxOf(10f, sheetHeight - (safeMargin * 2))

        val cells = mutableListOf<SheetCell>()

        when (layoutMode) {
            LayoutMode.ONE_IN_ONE -> {
                cells.add(
                    SheetCell(
                        slotIndex = 0,
                        pageItem = pages.getOrNull(0),
                        boundsLeft = safeMargin,
                        boundsTop = safeMargin,
                        boundsRight = sheetWidth - safeMargin,
                        boundsBottom = sheetHeight - safeMargin
                    )
                )
            }

            LayoutMode.THREE_IN_ONE -> {
                // Special layout: 1 top cell spanning full width, 2 bottom cells side-by-side
                val safeSpacing = spacingPt.coerceIn(0f, minOf(usableWidth - 10f, usableHeight - 10f))
                val rowHeight = (usableHeight - safeSpacing) / 2f
                val bottomCellWidth = (usableWidth - safeSpacing) / 2f

                // Top cell (spans full width)
                cells.add(
                    SheetCell(
                        slotIndex = 0,
                        pageItem = pages.getOrNull(0),
                        boundsLeft = safeMargin,
                        boundsTop = safeMargin,
                        boundsRight = safeMargin + usableWidth,
                        boundsBottom = safeMargin + rowHeight
                    )
                )

                // Bottom left
                val botTop = safeMargin + rowHeight + safeSpacing
                cells.add(
                    SheetCell(
                        slotIndex = 1,
                        pageItem = pages.getOrNull(1),
                        boundsLeft = safeMargin,
                        boundsTop = botTop,
                        boundsRight = safeMargin + bottomCellWidth,
                        boundsBottom = botTop + rowHeight
                    )
                )

                // Bottom right
                val botRightLeft = safeMargin + bottomCellWidth + safeSpacing
                cells.add(
                    SheetCell(
                        slotIndex = 2,
                        pageItem = pages.getOrNull(2),
                        boundsLeft = botRightLeft,
                        boundsTop = botTop,
                        boundsRight = botRightLeft + bottomCellWidth,
                        boundsBottom = botTop + rowHeight
                    )
                )
            }

            else -> {
                val cols = config.effectiveCols
                val rows = config.effectiveRows
                val maxSpacingX = if (cols > 1) (usableWidth - 10f * cols) / (cols - 1) else Float.MAX_VALUE
                val maxSpacingY = if (rows > 1) (usableHeight - 10f * rows) / (rows - 1) else Float.MAX_VALUE
                val maxSpacing = if (cols > 1 || rows > 1) minOf(maxSpacingX, maxSpacingY).coerceAtLeast(0f) else 0f
                val safeSpacing = spacingPt.coerceIn(0f, maxSpacing)

                val cellWidth = if (cols > 0) (usableWidth - safeSpacing * (cols - 1)) / cols.toFloat() else usableWidth
                val cellHeight = if (rows > 0) (usableHeight - safeSpacing * (rows - 1)) / rows.toFloat() else usableHeight

                var slotIdx = 0
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val left = safeMargin + c * (cellWidth + safeSpacing)
                        val top = safeMargin + r * (cellHeight + safeSpacing)
                        val rotOffset = if (config.impositionOrder == ImpositionOrder.MINI_ZINE_8 && r == 0) 180 else 0
                        cells.add(
                            SheetCell(
                                slotIndex = slotIdx,
                                pageItem = pages.getOrNull(slotIdx),
                                boundsLeft = left,
                                boundsTop = top,
                                boundsRight = left + cellWidth,
                                boundsBottom = top + cellHeight,
                                rotationOffset = rotOffset
                            )
                        )
                        slotIdx++
                    }
                }
            }
        }

        return cells
    }

    /**
     * Renders a ComposedSheet onto an Android Canvas (used for preview & vector PDF export).
     */
    fun drawSheetToCanvas(
        canvas: Canvas,
        sheet: ComposedSheet,
        config: SheetConfig,
        scale: Float = 1f,
        isExport: Boolean = false,
        highResBitmapOverrides: Map<String, Bitmap> = emptyMap(),
        streamExactPdfCells: Boolean = false,
        nativeBitmapScale: Float = 1f,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        bypassPreviewDownscale: Boolean = isExport
    ) {
        val effectiveBitmapScale = nativeBitmapScale.coerceAtLeast(1f)
        val cache = renderCache.get() ?: CanvasRenderCache().also { renderCache.set(it) }
        cache.ensureDashEffects(scale)
        cache.bitmapPaint.isFilterBitmap = true
        cache.bitmapPaint.isAntiAlias = true
        cache.editPaint.isSubpixelText = true

        val cutPaint = cache.cutPaint.apply {
            strokeWidth = maxOf(1.1f, 1.25f * scale)
            pathEffect = cache.cutDashEffect
        }
        val cropMarkPaint = cache.cropMarkPaint.apply {
            strokeWidth = (config.cropMarkWeightPt * scale).coerceAtLeast(1.1f * scale)
        }
        val badgeBgPaint = cache.badgeBgPaint
        val badgeTextPaint = cache.badgeTextPaint.apply {
            textSize = 10f * scale
        }

        val effectiveMarginPt = if (config.drawMargins) config.marginPt else 0f
        val trimMargin = effectiveMarginPt * scale
        val sWidth = sheet.sheetWidth * scale
        val sHeight = sheet.sheetHeight * scale

        // Duplex Back-Side Registration Offset Calibration (applied to back/verso sheets: sheetIndex % 2 == 1)
        val isBackSheet = (sheet.sheetIndex % 2 == 1)
        val hasDuplexOffset = isBackSheet && (config.duplexBackOffsetXPt != 0f || config.duplexBackOffsetYPt != 0f)
        if (hasDuplexOffset) {
            canvas.save()
            canvas.translate(config.duplexBackOffsetXPt * scale, config.duplexBackOffsetYPt * scale)
        }

        val trimLeft = trimMargin
        val trimTop = trimMargin
        val trimRight = sWidth - trimMargin
        val trimBottom = sHeight - trimMargin

        // 1. VISUAL GUIDES: Bleed Area & Outline in Preview
        if (!isExport && config.showBleedGuide && config.bleedPt > 0f) {
            val bleedDist = config.bleedPt * scale
            val bLeft = (trimLeft - bleedDist).coerceAtLeast(0f)
            val bTop = (trimTop - bleedDist).coerceAtLeast(0f)
            val bRight = minOf(sWidth, trimRight + bleedDist)
            val bBottom = minOf(sHeight, trimBottom + bleedDist)

            canvas.drawRect(bLeft, bTop, bRight, bBottom, cache.bleedTintPaint)

            val bleedBorderPaint = cache.bleedBorderPaint.apply {
                strokeWidth = 1.2f * scale
                pathEffect = cache.bleedDashEffect
            }
            canvas.drawRect(bLeft, bTop, bRight, bBottom, bleedBorderPaint)

            val bleedLabelPaint = cache.bleedLabelPaint.apply {
                textSize = 7.5f * scale
            }
            val bleedLabelY = (bTop - 3f * scale).coerceAtLeast(8.5f * scale)
            canvas.drawText("BLEED (+${config.bleedPt.toInt()}pt)", bLeft + 3f * scale, bleedLabelY, bleedLabelPaint)
        }

        // 2. PRINTER CROP MARKS (Using Custom Offset, Length and Weight; auto-inset if margin is 0 so marks never clip off-canvas)
        if (config.showCutLines) {
            val markLen = (config.cropMarkLengthPt * scale).coerceAtLeast(6f * scale)
            val offset = (config.cropMarkOffsetPt * scale).coerceAtLeast(2f * scale)
            val minInset = offset + markLen + 3f * scale
            val markLeft = trimLeft.coerceAtLeast(minInset)
            val markTop = trimTop.coerceAtLeast(minInset)
            val markRight = trimRight.coerceAtMost(sWidth - minInset)
            val markBottom = trimBottom.coerceAtMost(sHeight - minInset)

            canvas.drawLine(markLeft, markTop - offset, markLeft, markTop - offset - markLen, cropMarkPaint)
            canvas.drawLine(markLeft - offset, markTop, markLeft - offset - markLen, markTop, cropMarkPaint)
            canvas.drawLine(markRight, markTop - offset, markRight, markTop - offset - markLen, cropMarkPaint)
            canvas.drawLine(markRight + offset, markTop, markRight + offset + markLen, markTop, cropMarkPaint)
            canvas.drawLine(markLeft, markBottom + offset, markLeft, markBottom + offset + markLen, cropMarkPaint)
            canvas.drawLine(markLeft - offset, markBottom, markLeft - offset - markLen, markBottom, cropMarkPaint)
            canvas.drawLine(markRight, markBottom + offset, markRight, markBottom + offset + markLen, cropMarkPaint)
            canvas.drawLine(markRight + offset, markBottom, markRight + offset + markLen, markBottom, cropMarkPaint)
        }

        // Draw booklet spine fold guide if in booklet imposition mode
        if (config.showCutLines && config.impositionOrder == ImpositionOrder.BOOKLET && config.layoutMode == LayoutMode.TWO_IN_ONE) {
            val foldPaint = cache.foldPaint.apply {
                strokeWidth = 1f * scale
                pathEffect = cache.foldDashEffect
            }
            val midX = sWidth / 2f
            canvas.drawLine(midX, 0f, midX, trimMargin.coerceAtLeast(10f * scale), foldPaint)
            canvas.drawLine(midX, sHeight - trimMargin.coerceAtLeast(10f * scale), midX, sHeight, foldPaint)
        }

        val safeZonePaint = cache.safeZonePaint.apply {
            strokeWidth = 1.1f * scale
            pathEffect = cache.safeDashEffect
        }
        val safeZoneCornerPaint = cache.safeZoneCornerPaint.apply {
            strokeWidth = 1.8f * scale
        }
        val safeZoneLabelPaint = cache.safeZoneLabelPaint.apply {
            textSize = 7.5f * scale
        }
        cache.bitmapPaint.colorFilter = PrepressRenderCommons.resolveCellColorFilter(config)

        for (cell in sheet.cells) {
            val cellLeft = cell.boundsLeft * scale
            val cellTop = cell.boundsTop * scale
            val cellRight = cell.boundsRight * scale
            val cellBottom = cell.boundsBottom * scale
            val cellW = cellRight - cellLeft
            val cellH = cellBottom - cellTop

            if (config.showCutLines) {
                canvas.drawRect(cellLeft, cellTop, cellRight, cellBottom, cutPaint)
                val tickLen = minOf(8f * scale, cellW * 0.08f, cellH * 0.08f).coerceAtLeast(4f * scale)
                // Cell corner trim registration ticks
                canvas.drawLine(cellLeft, cellTop, cellLeft + tickLen, cellTop, cropMarkPaint)
                canvas.drawLine(cellLeft, cellTop, cellLeft, cellTop + tickLen, cropMarkPaint)
                canvas.drawLine(cellRight, cellTop, cellRight - tickLen, cellTop, cropMarkPaint)
                canvas.drawLine(cellRight, cellTop, cellRight, cellTop + tickLen, cropMarkPaint)
                canvas.drawLine(cellLeft, cellBottom, cellLeft + tickLen, cellBottom, cropMarkPaint)
                canvas.drawLine(cellLeft, cellBottom, cellLeft, cellBottom - tickLen, cropMarkPaint)
                canvas.drawLine(cellRight, cellBottom, cellRight - tickLen, cellBottom, cropMarkPaint)
                canvas.drawLine(cellRight, cellBottom, cellRight, cellBottom - tickLen, cropMarkPaint)
            }

            if (!isExport && config.showSafeZoneGuide && config.safeMarginPt > 0f) {
                val safeDist = config.safeMarginPt * scale
                val safeL = cellLeft + safeDist
                val safeT = cellTop + safeDist
                val safeR = cellRight - safeDist
                val safeB = cellBottom - safeDist

                if (safeR > safeL + 12f * scale && safeB > safeT + 12f * scale) {
                    canvas.drawRect(safeL, safeT, safeR, safeB, safeZonePaint)
                    val bracketLen = minOf(8f * scale, (safeR - safeL) * 0.15f)
                    canvas.drawLine(safeL, safeT, safeL + bracketLen, safeT, safeZoneCornerPaint)
                    canvas.drawLine(safeL, safeT, safeL, safeT + bracketLen, safeZoneCornerPaint)
                    canvas.drawLine(safeR, safeT, safeR - bracketLen, safeT, safeZoneCornerPaint)
                    canvas.drawLine(safeR, safeT, safeR, safeT + bracketLen, safeZoneCornerPaint)
                    canvas.drawLine(safeL, safeB, safeL + bracketLen, safeB, safeZoneCornerPaint)
                    canvas.drawLine(safeL, safeB, safeL, safeB - bracketLen, safeZoneCornerPaint)
                    canvas.drawLine(safeR, safeB, safeR - bracketLen, safeB, safeZoneCornerPaint)
                    canvas.drawLine(safeR, safeB, safeR, safeB - bracketLen, safeZoneCornerPaint)

                    if (cell.slotIndex == 0) {
                        canvas.drawText("SAFE (-${config.safeMarginPt.toInt()}pt)", safeL + 2.5f * scale, safeT + 7.5f * scale, safeZoneLabelPaint)
                    }
                }
            }

            val rawCellPage = cell.pageItem
            val pageItem = if (rawCellPage != null && workspacePageLookup.isNotEmpty()) {
                WorkspaceBitmapBufferResolver.resolveAuthoritativePage(rawCellPage, workspacePageLookup)
            } else {
                rawCellPage
            }
            if (pageItem != null && !pageItem.isBlank) {
                val overrideBmp = highResBitmapOverrides[pageItem.id]?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
                val (layoutW, layoutH) = if (overrideBmp != null) {
                    overrideBmp.width.toFloat() to overrideBmp.height.toFloat()
                } else if (isExport) {
                    WorkspaceBitmapBufferResolver.resolveOrientedAspectDimensions(pageItem, workspacePageLookup)
                } else {
                    val preview = pageItem.effectiveBitmap
                    if (preview.isRecycled || preview.width <= 0 || preview.height <= 0) continue
                    preview.width.toFloat() to preview.height.toFloat()
                }

                if (cell.isTiled) {
                    val tileCols = cell.totalTileCols.coerceAtLeast(1)
                    val tileRows = cell.totalTileRows.coerceAtLeast(1)
                    val tileWFrac = 1f / tileCols.toFloat()
                    val tileHFrac = 1f / tileRows.toFloat()
                    val overlapXFrac = tileWFrac * 0.04f
                    val overlapYFrac = tileHFrac * 0.04f

                    val tileLFrac = (cell.tileCol * tileWFrac - (if (cell.tileCol > 0) overlapXFrac else 0f)).coerceIn(0f, 0.99f)
                    val tileTFrac = (cell.tileRow * tileHFrac - (if (cell.tileRow > 0) overlapYFrac else 0f)).coerceIn(0f, 0.99f)
                    val tileRFrac = ((cell.tileCol + 1) * tileWFrac + (if (cell.tileCol < tileCols - 1) overlapXFrac else 0f)).coerceIn(tileLFrac + 0.01f, 1f)
                    val tileBFrac = ((cell.tileRow + 1) * tileHFrac + (if (cell.tileRow < tileRows - 1) overlapYFrac else 0f)).coerceIn(tileTFrac + 0.01f, 1f)

                    val pageAspect = layoutW / layoutH.coerceAtLeast(1f)
                    val tileAspect = ((tileRFrac - tileLFrac) * pageAspect) / (tileBFrac - tileTFrac).coerceAtLeast(0.001f)
                    val boxW = cellRight - cellLeft
                    val boxH = cellBottom - cellTop
                    val boxAspect = boxW / boxH

                    val drawW: Float
                    val drawH: Float
                    if (boxAspect > tileAspect) {
                        drawH = boxH
                        drawW = boxH * tileAspect
                    } else {
                        drawW = boxW
                        drawH = boxW / tileAspect
                    }
                    val snapToPixelGrid = effectiveBitmapScale <= 1.01f
                    val drawL = if (snapToPixelGrid) kotlin.math.round(cellLeft + (boxW - drawW) / 2f) else (cellLeft + (boxW - drawW) / 2f)
                    val drawT = if (snapToPixelGrid) kotlin.math.round(cellTop + (boxH - drawH) / 2f) else (cellTop + (boxH - drawH) / 2f)
                    val destTileW = if (snapToPixelGrid) kotlin.math.round(drawW).coerceAtLeast(16f) else drawW.coerceAtLeast(1f)
                    val destTileH = if (snapToPixelGrid) kotlin.math.round(drawH).coerceAtLeast(16f) else drawH.coerceAtLeast(1f)
                    val renderTileW = kotlin.math.round(drawW * effectiveBitmapScale).toInt().coerceAtLeast(16)
                    val renderTileH = kotlin.math.round(drawH * effectiveBitmapScale).toInt().coerceAtLeast(16)
                    cache.destRect.set(drawL, drawT, drawL + destTileW, drawT + destTileH)

                    if (isExport && overrideBmp == null) {
                        val tileSubCrop = com.example.model.CropRect(tileLFrac, tileTFrac, tileRFrac, tileBFrac)
                        val resolvedTile = WorkspaceBitmapBufferResolver.resolvePageBufferForExport(
                            pageItem = pageItem,
                            targetWidthPx = renderTileW,
                            targetHeightPx = renderTileH,
                            highResolutionMode = bypassPreviewDownscale,
                            workspacePageLookup = workspacePageLookup,
                            subCrop = tileSubCrop,
                            preferVectorPdfRaster = streamExactPdfCells
                        )
                        if (resolvedTile != null) {
                            try {
                                canvas.drawBitmap(resolvedTile.bitmap, null, cache.destRect, cache.bitmapPaint)
                            } finally {
                                resolvedTile.recycleIfOwned()
                            }
                        }
                    } else {
                        val rawBmp = overrideBmp ?: pageItem.effectiveBitmap
                        if (!rawBmp.isRecycled && rawBmp.width > 0 && rawBmp.height > 0) {
                            val srcL = (tileLFrac * rawBmp.width).toInt().coerceIn(0, rawBmp.width - 1)
                            val srcT = (tileTFrac * rawBmp.height).toInt().coerceIn(0, rawBmp.height - 1)
                            val srcR = (tileRFrac * rawBmp.width).toInt().coerceIn(srcL + 1, rawBmp.width)
                            val srcB = (tileBFrac * rawBmp.height).toInt().coerceIn(srcT + 1, rawBmp.height)
                            cache.srcRect.set(srcL, srcT, srcR, srcB)
                            canvas.drawBitmap(rawBmp, cache.srcRect, cache.destRect, cache.bitmapPaint)
                        }
                    }

                    if (pageItem.textEdits.isNotEmpty()) {
                        val tileFracW = (tileRFrac - tileLFrac).coerceAtLeast(0.001f)
                        val tileFracH = (tileBFrac - tileTFrac).coerceAtLeast(0.001f)
                        val fullW = destTileW / tileFracW
                        val fullH = destTileH / tileFracH
                        val fullPageRect = RectF(
                            drawL - tileLFrac * fullW,
                            drawT - tileTFrac * fullH,
                            drawL + (1f - tileLFrac) * fullW,
                            drawT + (1f - tileTFrac) * fullH
                        )
                        canvas.save()
                        canvas.clipRect(cache.destRect)
                        drawTextEditsOnCanvas(canvas, pageItem, fullPageRect, scale, cache)
                        canvas.restore()
                    }

                    val guidePaint = cache.guidePaint.apply {
                        strokeWidth = 1.2f * scale
                        pathEffect = cache.guideDashEffect
                    }
                    val labelPaint = cache.guideLabelPaint.apply {
                        textSize = 8.5f * scale
                    }
                    canvas.drawRect(cache.destRect, guidePaint)
                    val tileLabel = "Tile [Col ${cell.tileCol + 1}/${cell.totalTileCols}, Row ${cell.tileRow + 1}/${cell.totalTileRows}] • ✂ Alignment / Glue Tab"
                    canvas.drawText(tileLabel, drawL + 6f * scale, drawT + 14f * scale, labelPaint)
                } else {
                    val rot = ((cell.rotationOffset % 360) + 360) % 360
                    val isQuarterTurn = rot == 90 || rot == 270
                    val orientedW = if (isQuarterTurn) layoutH else layoutW
                    val orientedH = if (isQuarterTurn) layoutW else layoutH

                    val transform = config.cellTransforms[pageItem.id]
                    val userScale = transform?.scale ?: 1.0f
                    val userPanX = (transform?.offsetXPt ?: 0f) * scale
                    val userPanY = (transform?.offsetYPt ?: 0f) * scale

                    val scaleFactor = minOf(cellW / orientedW, cellH / orientedH)
                    val drawW = orientedW * scaleFactor
                    val drawH = orientedH * scaleFactor
                    val drawLeft = cellLeft + (cellW - drawW) / 2f
                    val drawTop = cellTop + (cellH - drawH) / 2f
                    val centerX = drawLeft + drawW / 2f
                    val centerY = drawTop + drawH / 2f

                    val rawW = layoutW * scaleFactor * userScale
                    val rawH = layoutH * scaleFactor * userScale
                    val exactTargetW = kotlin.math.round(rawW).toInt().coerceAtLeast(16)
                    val exactTargetH = kotlin.math.round(rawH).toInt().coerceAtLeast(16)
                    val renderTargetW = kotlin.math.round(rawW * effectiveBitmapScale).toInt().coerceAtLeast(16)
                    val renderTargetH = kotlin.math.round(rawH * effectiveBitmapScale).toInt().coerceAtLeast(16)

                    canvas.save()
                    canvas.clipRect(cellLeft, cellTop, cellRight, cellBottom)
                    if (rot == 0 && isExport && effectiveBitmapScale <= 1.01f) {
                        val snappedLeft = kotlin.math.round(centerX + userPanX - exactTargetW / 2f)
                        val snappedTop = kotlin.math.round(centerY + userPanY - exactTargetH / 2f)
                        canvas.translate(snappedLeft + exactTargetW / 2f, snappedTop + exactTargetH / 2f)
                        cache.destRect.set(-exactTargetW / 2f, -exactTargetH / 2f, exactTargetW / 2f, exactTargetH / 2f)
                    } else {
                        canvas.translate(centerX + userPanX, centerY + userPanY)
                        if (rot != 0) {
                            canvas.rotate(rot.toFloat())
                        }
                        cache.destRect.set(-rawW / 2f, -rawH / 2f, rawW / 2f, rawH / 2f)
                    }

                    val resolvedBuffer = if (isExport && overrideBmp == null) {
                        WorkspaceBitmapBufferResolver.resolvePageBufferForExport(
                            pageItem = pageItem,
                            targetWidthPx = renderTargetW,
                            targetHeightPx = renderTargetH,
                            highResolutionMode = bypassPreviewDownscale,
                            workspacePageLookup = workspacePageLookup,
                            subCrop = null,
                            preferVectorPdfRaster = streamExactPdfCells
                        )
                    } else null

                    try {
                        val drawBmp = resolvedBuffer?.bitmap ?: overrideBmp ?: pageItem.effectiveBitmap
                        if (!drawBmp.isRecycled && drawBmp.width > 0 && drawBmp.height > 0) {
                            val skipDownscale = WorkspaceBitmapBufferResolver.shouldBypassPreviewDownscale(
                                srcWidth = drawBmp.width,
                                srcHeight = drawBmp.height,
                                targetWidth = renderTargetW,
                                targetHeight = renderTargetH,
                                highResolutionMode = isExport && bypassPreviewDownscale
                            )
                            if (isExport && !skipDownscale &&
                                (drawBmp.width > renderTargetW * 1.75f || drawBmp.height > renderTargetH * 1.75f)
                            ) {
                                val crispDownscaled = downscaleBitmapProgressively(drawBmp, renderTargetW, renderTargetH)
                                if (crispDownscaled != null && crispDownscaled !== drawBmp) {
                                    try {
                                        canvas.drawBitmap(crispDownscaled, null, cache.destRect, cache.bitmapPaint)
                                    } finally {
                                        if (!crispDownscaled.isRecycled) crispDownscaled.recycle()
                                    }
                                } else {
                                    canvas.drawBitmap(drawBmp, null, cache.destRect, cache.bitmapPaint)
                                }
                            } else {
                                canvas.drawBitmap(drawBmp, null, cache.destRect, cache.bitmapPaint)
                            }
                        }
                    } finally {
                        resolvedBuffer?.recycleIfOwned()
                    }

                    // Draw seamless inline text replacements (paper-matched fill + typography & rotation matched text)
                    if (pageItem.textEdits.isNotEmpty()) {
                        drawTextEditsOnCanvas(canvas, pageItem, cache.destRect, scale, cache)
                    }

                    if (!isExport && config.showCutLines) {
                        canvas.drawRect(cache.destRect, cutPaint)
                    }
                    canvas.restore()
                }

                // Bates Stamping
                if (config.showBatesNumbering) {
                    val batesIndex = config.batesStartNumber + (sheet.sheetIndex * config.effectivePagesPerSheet) + cell.slotIndex
                    val batesStr = "${config.batesPrefix}${batesIndex.toString().padStart(config.batesDigits, '0')}"
                    cache.batesPaint.textSize = 7.5f * scale
                    canvas.drawText(batesStr, cellRight - 4f * scale, cellBottom - 3f * scale, cache.batesPaint)
                }

                // Standard Pagination Stamp
                if (config.paginationStyle != com.example.model.PaginationStyle.NONE) {
                    val pageNum = pageItem.originalPageIndex + 1
                    val pageStr = when (config.paginationStyle) {
                        com.example.model.PaginationStyle.NUMERIC -> "$pageNum"
                        com.example.model.PaginationStyle.PAGE_OF_TOTAL -> "Page $pageNum of ${sheet.effectiveTotalPages}"
                        com.example.model.PaginationStyle.OUTER_CORNER -> "$pageNum"
                    }
                    cache.pageStampPaint.textSize = config.paginationFontSizePt * scale
                    val isOuterLeft = config.paginationStyle == com.example.model.PaginationStyle.OUTER_CORNER && (cell.slotIndex % 2 == 0)
                    val isOuterRight = config.paginationStyle == com.example.model.PaginationStyle.OUTER_CORNER && (cell.slotIndex % 2 != 0)
                    cache.pageStampPaint.textAlign = when {
                        isOuterLeft -> Paint.Align.LEFT
                        isOuterRight -> Paint.Align.RIGHT
                        else -> Paint.Align.CENTER
                    }
                    val stampX = when {
                        isOuterLeft -> cellLeft + 6f * scale
                        isOuterRight -> cellRight - 6f * scale
                        else -> (cellLeft + cellRight) / 2f
                    }
                    canvas.drawText(pageStr, stampX, cellBottom - 4f * scale, cache.pageStampPaint)
                }

                // Original page badge
                if (config.showOriginalBadge) {
                    val badgePrefix = if (cell.isExpandedFullSheet) "⛶ " else if (pageItem.isCropped) "✂ " else ""
                    val badgeText = "${badgePrefix}P.${pageItem.originalPageIndex + 1}"
                    badgeTextPaint.textSize = (8.5f * scale).coerceAtMost(cellW * 0.12f)
                    val measuredW = badgeTextPaint.measureText(badgeText)
                    val badgeW = (measuredW + 8f * scale).coerceAtMost(cellW - 6f * scale)
                    val badgeH = 16f * scale
                    if (badgeW > 12f * scale) {
                        cache.badgeRect.set(
                            cellLeft + 4f * scale,
                            cellTop + 4f * scale,
                            cellLeft + 4f * scale + badgeW,
                            cellTop + 4f * scale + badgeH
                        )
                        canvas.drawRoundRect(cache.badgeRect, 4f * scale, 4f * scale, badgeBgPaint)
                        val fm = badgeTextPaint.fontMetrics
                        val baselineY = cache.badgeRect.centerY() - (fm.descent + fm.ascent) / 2f
                        canvas.drawText(
                            badgeText,
                            cache.badgeRect.centerX(),
                            baselineY,
                            badgeTextPaint
                        )
                    }
                }
            }
        }

        // Watermark overlay with auto space adjusting and multi-line wrapping
        if (config.watermarkText.isNotBlank()) {
            val wmPaint = cache.wmPaint
            wmPaint.alpha = (config.watermarkOpacity.coerceIn(0.05f, 0.85f) * 255).toInt()
            when (config.watermarkPosition) {
                WatermarkPosition.DIAGONAL -> {
                    val diagonal = kotlin.math.hypot(sWidth, sHeight)
                    val maxWmWidth = diagonal * 0.82f
                    var wmSize = minOf(sWidth, sHeight) * 0.11f
                    wmPaint.textSize = wmSize
                    val lines = config.watermarkText.uppercase().split("\n")
                    val maxLineW = lines.maxOfOrNull { wmPaint.measureText(it) } ?: 0f
                    if (maxLineW > maxWmWidth && maxLineW > 0f) {
                        wmSize = (wmSize * (maxWmWidth / maxLineW)).coerceAtLeast(10f * scale)
                        wmPaint.textSize = wmSize
                    }
                    canvas.save()
                    canvas.translate(sWidth / 2f, sHeight / 2f)
                    val angle = Math.toDegrees(Math.atan2(sHeight.toDouble(), sWidth.toDouble())).toFloat()
                    canvas.rotate(-angle)
                    val lineHeight = wmPaint.textSize * 1.22f
                    val capHeight = wmPaint.textSize * 0.72f
                    var curY = -((lines.size - 1) * lineHeight - capHeight) / 2f
                    for (line in lines) {
                        canvas.drawText(line, 0f, curY, wmPaint)
                        curY += lineHeight
                    }
                    canvas.restore()
                }
                WatermarkPosition.HEADER -> {
                    val maxHeaderW = (sWidth - 2 * maxOf(16f * scale, trimMargin)).coerceAtLeast(24f * scale)
                    var hSize = 12f * scale
                    wmPaint.textSize = hSize
                    val measured = wmPaint.measureText(config.watermarkText)
                    if (measured > maxHeaderW && measured > 0f) {
                        hSize = (hSize * (maxHeaderW / measured)).coerceAtLeast(7f * scale)
                        wmPaint.textSize = hSize
                    }
                    canvas.drawText(config.watermarkText, sWidth / 2f, maxOf(12f * scale, trimMargin / 2f + 4f * scale), wmPaint)
                }
                WatermarkPosition.FOOTER -> {
                    val maxFooterW = (sWidth - 2 * maxOf(16f * scale, trimMargin)).coerceAtLeast(24f * scale)
                    var fSize = 12f * scale
                    wmPaint.textSize = fSize
                    val measured = wmPaint.measureText(config.watermarkText)
                    if (measured > maxFooterW && measured > 0f) {
                        fSize = (fSize * (maxFooterW / measured)).coerceAtLeast(7f * scale)
                        wmPaint.textSize = fSize
                    }
                    canvas.drawText(config.watermarkText, sWidth / 2f, sHeight - maxOf(8f * scale, trimMargin / 2f), wmPaint)
                }
            }
        }

        // Professional Prepress Slug & CMYK Calibration Bar
        if (config.showPrinterSlug) {
            val regPaint = cache.regPaint.apply { strokeWidth = 0.75f * scale }
            fun drawRegTarget(cx: Float, cy: Float, r: Float) {
                canvas.drawCircle(cx, cy, r, regPaint)
                canvas.drawCircle(cx, cy, r * 0.5f, regPaint)
                canvas.drawLine(cx - r * 1.3f, cy, cx + r * 1.3f, cy, regPaint)
                canvas.drawLine(cx, cy - r * 1.3f, cx, cy + r * 1.3f, regPaint)
            }
            val regR = 5f * scale
            val regOffset = 7f * scale
            drawRegTarget(regOffset, regOffset, regR)
            drawRegTarget(sWidth - regOffset, regOffset, regR)
            drawRegTarget(regOffset, sHeight - regOffset, regR)
            drawRegTarget(sWidth - regOffset, sHeight - regOffset, regR)

            val patchW = 9f * scale
            val patchH = 3.5f * scale
            val patchColors = PrepressRenderCommons.CMYK_PATCH_COLORS
            val totalPatchW = patchColors.size * patchW + (patchColors.size - 1).coerceAtLeast(0) * 1.5f * scale
            val patchStartX = (sWidth - totalPatchW) / 2f
            val patchY = 3f * scale
            val patchPaint = cache.patchPaint
            for (i in patchColors.indices) {
                patchPaint.color = patchColors[i]
                val bx = patchStartX + i * (patchW + 1.5f * scale)
                canvas.drawRect(bx, patchY, bx + patchW, patchY + patchH, patchPaint)
            }

            val slugPaint = cache.slugPaint.apply { textSize = 6f * scale }
            val dateStr = (slugDateFormat.get() ?: SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)).format(Date())
            val metaInfo = "Sheet ${sheet.sheetIndex + 1}/${sheet.totalSheets} | ${config.layoutMode.label} (${config.impositionOrder.label}) | ${config.paperSize.label.substringBefore(" ")} | $dateStr"

            val footerText = "Sheet ${sheet.sheetIndex + 1} of ${sheet.totalSheets}"
            val footerPaint = cache.footerPaint.apply { textSize = 8.5f * scale }
            val footerW = if (config.showSheetPageNumbers) footerPaint.measureText(footerText) + 16f * scale else 0f
            val maxSlugW = (sWidth - 32f * scale - footerW).coerceAtLeast(80f * scale)

            var displaySlug = "${config.documentTitle} | $metaInfo"
            if (slugPaint.measureText(displaySlug) > maxSlugW) {
                slugPaint.textSize = 5f * scale
                if (slugPaint.measureText(displaySlug) > maxSlugW) {
                    var docTitle = config.documentTitle
                    while (docTitle.length > 3 && slugPaint.measureText("$docTitle… | $metaInfo") > maxSlugW) {
                        docTitle = docTitle.dropLast(2)
                    }
                    displaySlug = "$docTitle… | $metaInfo"
                }
            }
            canvas.drawText(displaySlug, 16f * scale, sHeight - 8f * scale, slugPaint)
        }

        // Sheet page numbering
        if (config.showSheetPageNumbers) {
            val footerPaint = cache.footerPaint.apply { textSize = 8.5f * scale }
            val text = "Sheet ${sheet.sheetIndex + 1} of ${sheet.totalSheets}"
            val textX = (sheet.sheetWidth - maxOf(6f, effectiveMarginPt)) * scale
            val textY = (sheet.sheetHeight - 8f) * scale
            canvas.drawText(text, textX, textY, footerPaint)
        }

        // Vector QR Code Stamp (Bottom-Right Corner)
        if (config.qrStampText.isNotBlank()) {
            drawVectorQrStamp(
                canvas = canvas,
                payload = config.qrStampText,
                rightX = sWidth - maxOf(10f * scale, trimMargin * 0.6f),
                bottomY = sHeight - maxOf(18f * scale, trimMargin * 0.6f),
                sizePx = 38f * scale,
                scale = scale,
                cache = cache
            )
        }

        // Vector Approval / Signature Stamp (Bottom-Left Corner)
        if (config.signatureStampText.isNotBlank()) {
            drawVectorSignatureStamp(
                canvas = canvas,
                signatureText = config.signatureStampText,
                leftX = maxOf(10f * scale, trimMargin * 0.6f),
                bottomY = sHeight - maxOf(18f * scale, trimMargin * 0.6f),
                scale = scale,
                cache = cache
            )
        }

        if (hasDuplexOffset) {
            canvas.restore()
        }
    }

    /**
     * Draws a crisp 21x21 Version-1 Vector QR Code Matrix Stamp directly onto the PDF/Preview Canvas.
     */
    private fun drawVectorQrStamp(
        canvas: Canvas,
        payload: String,
        rightX: Float,
        bottomY: Float,
        sizePx: Float,
        scale: Float,
        cache: CanvasRenderCache
    ) {
        val matrix = PrepressRenderCommons.buildQrMatrix(payload) ?: return
        val gridCount = PrepressRenderCommons.QR_GRID_COUNT
        val moduleSize = sizePx / gridCount.toFloat()
        val leftX = rightX - sizePx
        val topY = bottomY - sizePx

        val pad = 2.5f * scale
        cache.stampRect.set(leftX - pad, topY - pad, rightX + pad, bottomY + pad + 7f * scale)
        cache.qrBorderPaint.strokeWidth = 0.8f * scale
        canvas.drawRoundRect(cache.stampRect, 3f * scale, 3f * scale, cache.qrBgPaint)
        canvas.drawRoundRect(cache.stampRect, 3f * scale, 3f * scale, cache.qrBorderPaint)

        for (r in 0 until gridCount) {
            val row = matrix[r]
            val my = topY + r * moduleSize
            for (c in 0 until gridCount) {
                if (row[c]) {
                    val mx = leftX + c * moduleSize
                    canvas.drawRect(mx, my, mx + moduleSize, my + moduleSize, cache.qrModulePaint)
                }
            }
        }

        cache.qrLabelPaint.textSize = 4.8f * scale
        val shortLabel = if (payload.length > 12) payload.take(11) + "…" else payload
        canvas.drawText(shortLabel, leftX + sizePx / 2f, bottomY + 5.5f * scale, cache.qrLabelPaint)
    }

    /**
     * Draws a vector Prepress Approval / Digital Signature Stamp box onto the sheet.
     */
    private fun drawVectorSignatureStamp(
        canvas: Canvas,
        signatureText: String,
        leftX: Float,
        bottomY: Float,
        scale: Float,
        cache: CanvasRenderCache
    ) {
        val stampW = 96f * scale
        val stampH = 24f * scale
        val topY = bottomY - stampH
        cache.stampRect.set(leftX, topY, leftX + stampW, bottomY)

        cache.sigBorderPaint.strokeWidth = 1f * scale
        cache.sigHeaderPaint.textSize = 5.2f * scale
        cache.sigTextPaint.textSize = 8.5f * scale

        canvas.drawRoundRect(cache.stampRect, 3.5f * scale, 3.5f * scale, cache.sigBgPaint)
        canvas.drawRoundRect(cache.stampRect, 3.5f * scale, 3.5f * scale, cache.sigBorderPaint)
        canvas.drawText("APPROVED / SIGNED BY:", leftX + 4f * scale, topY + 7.5f * scale, cache.sigHeaderPaint)
        val displaySig = if (signatureText.length > 18) signatureText.take(17) + "…" else signatureText
        canvas.drawText(displaySig, leftX + 4f * scale, bottomY - 5.5f * scale, cache.sigTextPaint)
    }

    /**
     * Estimates average ink/toner coverage percentage (0%..100%) across all composed sheets.
     */
    fun estimateInkCoveragePercent(sheets: List<ComposedSheet>, isEcoMode: Boolean = false): Float {
        if (sheets.isEmpty()) return 0f
        var darkSum = 0.0
        var sampleCount = 0
        var rowBuffer = IntArray(0)
        for (sheet in sheets) {
            for (cell in sheet.cells) {
                val bmp = cell.pageItem?.effectiveBitmap ?: continue
                if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) continue
                val width = bmp.width
                val height = bmp.height
                if (rowBuffer.size < width) {
                    rowBuffer = IntArray(width)
                }
                val stepX = (width / 16).coerceAtLeast(1)
                val stepY = (height / 16).coerceAtLeast(1)
                var y = 0
                while (y < height) {
                    bmp.getPixels(rowBuffer, 0, width, 0, y, width, 1)
                    var x = 0
                    while (x < width) {
                        val pixel = rowBuffer[x]
                        val r = ((pixel ushr 16) and 0xFF) / 255.0
                        val g = ((pixel ushr 8) and 0xFF) / 255.0
                        val b = (pixel and 0xFF) / 255.0
                        val lum = 0.299 * r + 0.587 * g + 0.114 * b
                        val inkDensity = (1.0 - lum).coerceIn(0.0, 1.0)
                        darkSum += inkDensity
                        sampleCount++
                        x += stepX
                    }
                    y += stepY
                }
            }
        }
        if (sampleCount == 0) return 5.0f
        val rawPercent = ((darkSum / sampleCount.toDouble()) * 100.0).toFloat().coerceIn(1.5f, 85f)
        return if (isEcoMode) (rawPercent * (1f - PrintImpactEngine.ECO_TONER_REDUCTION_FACTOR)).coerceAtLeast(1.0f) else rawPercent
    }

    internal fun shouldPostProcessPdf(config: SheetConfig): Boolean {
        return config.pdfPassword.isNotBlank() ||
            config.sanitizeMetadata ||
            config.documentTitle.isNotBlank() ||
            config.pdfAuthor.isNotBlank() ||
            config.pdfKeywords.isNotBlank() ||
            config.pdfSubject.isNotBlank()
    }

    /**
     * Applies PDF Document Information metadata (Title, Author, Subject, Keywords, Creator, Producer)
     * or full metadata sanitization, plus optional 128-bit password protection to a generated PDF file.
     */
    internal fun applyPdfMetadataAndSecurity(pdfFile: File, config: SheetConfig) {
        if (!shouldPostProcessPdf(config)) return
        val parent = pdfFile.parentFile
        val tmpOutFile = if (parent != null) {
            File(parent, "${pdfFile.nameWithoutExtension}_${System.nanoTime()}.tmp.pdf")
        } else {
            File("${pdfFile.absolutePath}.${System.nanoTime()}.tmp")
        }
        try {
            runCatching {
                com.tom_roush.pdfbox.pdmodel.PDDocument.load(pdfFile).use { doc ->
                    PrepressRenderCommons.applyPdfMetadataAndSecurity(
                        doc = doc,
                        config = config,
                        producerName = "ImposePrint PDF Engine"
                    )
                    doc.save(tmpOutFile)
                }
                if (tmpOutFile.exists() && tmpOutFile.length() > 0L) {
                    tmpOutFile.copyTo(pdfFile, overwrite = true)
                }
            }.onFailure { com.example.util.AppLogger.d("PdfExporter", "Operation failed", it) }
        } finally {
            try { tmpOutFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfExporter", "Ignored Exception", ignoredEx) }
        }
    }

    /**
     * Single unified PDF rendering pipeline used by both [exportSheetsToPdf] and [exportToCachePdf]:
     * tries [VectorPdfWriter] first and falls back cleanly to Android's [PdfDocument] streaming
     * native high-DPI cells one at a time.
     */
    private fun renderSheetsToPdfFile(
        context: Context,
        targetSheets: List<ComposedSheet>,
        config: SheetConfig,
        outFile: File,
        highResolutionMode: Boolean,
        workspacePages: List<PageItem> = emptyList(),
        pdfOptimizationPreset: PdfOptimizationPreset = PdfOptimizationPreset.FEATHERLIGHT_CLEAR
    ): Boolean {
        val workspacePageLookup = if (workspacePages.isNotEmpty()) {
            workspacePages.associateBy { it.id }
        } else {
            emptyMap()
        }
        val vectorSucceeded = VectorPdfWriter.writeSheetsToPdfFile(
            context = context,
            sheets = targetSheets,
            config = config,
            outFile = outFile,
            highResolutionMode = highResolutionMode,
            workspacePageLookup = workspacePageLookup,
            pdfOptimizationPreset = pdfOptimizationPreset
        )
        if (vectorSucceeded && outFile.exists() && outFile.length() > 0L) {
            return true
        }

        // Safe fallback to Android PdfDocument streaming high-resolution workspace buffers directly
        if (outFile.exists()) outFile.delete()
        val nativePdfScale = com.example.model.ExportOptions.computePdfNativeBitmapScale(highResolutionMode)
        var pdfDocument: PdfDocument? = null
        return try {
            pdfDocument = PdfDocument()
            for ((outIdx, sheet) in targetSheets.withIndex()) {
                val pageInfo = PdfDocument.PageInfo.Builder(
                    sheet.sheetWidth.toInt().coerceAtLeast(1),
                    sheet.sheetHeight.toInt().coerceAtLeast(1),
                    outIdx + 1
                ).create()

                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                drawSheetToCanvas(
                    canvas = canvas,
                    sheet = sheet,
                    config = config,
                    scale = 1f,
                    isExport = true,
                    streamExactPdfCells = true,
                    nativeBitmapScale = nativePdfScale,
                    workspacePageLookup = workspacePageLookup,
                    bypassPreviewDownscale = highResolutionMode
                )

                pdfDocument.finishPage(page)
            }

            FileOutputStream(outFile).use { out ->
                pdfDocument.writeTo(out)
                out.flush()
            }
            try { pdfDocument.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfExporter", "Ignored Exception", ignoredEx) }
            pdfDocument = null

            if (!outFile.exists() || outFile.length() <= 0L) {
                return false
            }

            if (shouldPostProcessPdf(config)) {
                try {
                    PdfOcrAndEditHelper.initIfNeeded(context)
                    applyPdfMetadataAndSecurity(outFile, config)
                } catch (postErr: Throwable) {
                    AppLogger.w("PdfExporter", "PDF metadata/security post-process failed", postErr)
                }
            }
            outFile.exists() && outFile.length() > 0L
        } finally {
            try { pdfDocument?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfExporter", "Ignored Exception", ignoredEx) }
        }
    }

    /**
     * Exports all composed sheets to a high-quality vector PDF at [outputUri].
     */
    suspend fun exportSheetsToPdf(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        outputUri: Uri,
        filter: SheetExportFilter = SheetExportFilter.ALL,
        highResolutionMode: Boolean = true,
        workspacePages: List<PageItem> = emptyList(),
        pdfOptimizationPreset: PdfOptimizationPreset = PdfOptimizationPreset.FEATHERLIGHT_CLEAR
    ): Boolean = withContext(Dispatchers.IO) {
        var tempFile: File? = null
        try {
            val targetSheets = filterSheets(sheets, filter)
            if (targetSheets.isEmpty()) return@withContext false

            // Always stage to a verified local temp file first so cloud SAF providers never receive 0-byte/truncated writes
            tempFile = File(context.cacheDir, "temp_pdf_export_${java.util.UUID.randomUUID()}.pdf")
            if (!renderSheetsToPdfFile(context, targetSheets, config, tempFile, highResolutionMode, workspacePages, pdfOptimizationPreset)) {
                return@withContext false
            }

            val outStream = MultiFormatExporter.openReliableOutputStream(context, outputUri)
                ?: return@withContext false
            outStream.use { out ->
                tempFile.inputStream().use { input -> input.copyTo(out) }
                out.flush()
            }
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppLogger.w("PdfExporter", "Failed to export sheets to PDF URI", e)
            false
        } finally {
            try { tempFile?.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfExporter", "Ignored Exception", ignoredEx) }
        }
    }

    /**
     * Exports to a temporary cache file (for sharing, printing, Quick Save, and Recents).
     */
    suspend fun exportToCachePdf(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        suggestedFileName: String = "Document.pdf",
        filter: SheetExportFilter = SheetExportFilter.ALL,
        highResolutionMode: Boolean = true,
        workspacePages: List<PageItem> = emptyList(),
        pdfOptimizationPreset: PdfOptimizationPreset = PdfOptimizationPreset.FEATHERLIGHT_CLEAR
    ): File? = withContext(Dispatchers.IO) {
        var cacheFile: File? = null
        try {
            val cleaned = PrepressRenderCommons.sanitizeFileName(suggestedFileName, fallback = "Document")
            val safeName = if (cleaned.endsWith(".pdf", ignoreCase = true)) cleaned else "$cleaned.pdf"
            val targetFile = File(AndroidCompatUtils.sharedExportsDir(context), "export_$safeName")
            cacheFile = targetFile
            if (targetFile.exists()) targetFile.delete()

            val targetSheets = filterSheets(sheets, filter)
            if (targetSheets.isEmpty()) return@withContext null

            if (renderSheetsToPdfFile(context, targetSheets, config, targetFile, highResolutionMode, workspacePages, pdfOptimizationPreset)) {
                targetFile
            } else {
                try { targetFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfExporter", "Ignored Exception", ignoredEx) }
                null
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            try { cacheFile?.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfExporter", "Ignored Exception", ignoredEx) }
            throw ce
        } catch (e: Exception) {
            AppLogger.w("PdfExporter", "Failed to export sheets to cache PDF", e)
            try { cacheFile?.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfExporter", "Ignored Exception", ignoredEx) }
            null
        }
    }

    /**
     * Draws all inline text edits onto [canvas] inside [targetRect], respecting each edit's
     * clockwise [rotationDegrees] so edits stay locked to rotated and cropped page pixels.
     */
    private fun drawTextEditsOnCanvas(
        canvas: Canvas,
        pageItem: PageItem,
        targetRect: RectF,
        scale: Float,
        cache: CanvasRenderCache
    ) {
        val padPx = 1.0f * scale
        val rectW = targetRect.width()
        val rectH = targetRect.height()
        for (textEdit in pageItem.textEdits) {
            val bLeft = targetRect.left + textEdit.normalizedLeft * rectW
            val bTop = targetRect.top + textEdit.normalizedTop * rectH
            val bRight = targetRect.left + textEdit.normalizedRight * rectW
            val bBottom = targetRect.top + textEdit.normalizedBottom * rectH
            val bW = (bRight - bLeft).coerceAtLeast(6f * scale)
            val bH = (bBottom - bTop).coerceAtLeast(6f * scale)
            val editRot = com.example.model.normalizeRotationDegrees(textEdit.rotationDegrees)
            val isQuarter = editRot == 90 || editRot == 270
            val localW = (if (isQuarter) bH else bW).coerceAtLeast(10f * scale)
            val localH = (if (isQuarter) bW else bH).coerceAtLeast(8f * scale)
            val cx = (bLeft + bRight) * 0.5f
            val cy = (bTop + bBottom) * 0.5f

            canvas.save()
            canvas.translate(cx, cy)
            if (editRot != 0) {
                canvas.rotate(editRot.toFloat())
            }

            cache.paperFillPaint.color = PrepressRenderCommons.parseColorCached(textEdit.backgroundColorHex, Color.WHITE)
            canvas.drawRect(
                -localW * 0.5f - padPx,
                -localH * 0.5f - padPx,
                localW * 0.5f + padPx,
                localH * 0.5f + padPx,
                cache.paperFillPaint
            )

            val tfStyle = when {
                textEdit.isBold && textEdit.isItalic -> Typeface.BOLD_ITALIC
                textEdit.isBold -> Typeface.BOLD
                textEdit.isItalic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            val baseFamily = if (textEdit.isSerif) Typeface.SERIF else Typeface.SANS_SERIF
            cache.editPaint.color = PrepressRenderCommons.parseColorCached(textEdit.textColorHex, Color.BLACK)
            cache.editPaint.typeface = Typeface.create(baseFamily, tfStyle)
            cache.editPaint.textSize = (localH * 0.78f).coerceAtLeast(6f * scale)

            val measuredW = cache.editPaint.measureText(textEdit.text).coerceAtLeast(1f)
            if (measuredW > localW) {
                cache.editPaint.textSize = (cache.editPaint.textSize * (localW / measuredW)).coerceAtLeast(5.5f * scale)
            }
            val fm = cache.editPaint.fontMetrics
            val baselineY = -(fm.ascent + fm.descent) * 0.5f
            canvas.drawText(textEdit.text, -localW * 0.5f, baselineY, cache.editPaint)
            canvas.restore()
        }
    }

    /**
     * Multi-step halving downscale for oversized raster images (e.g. 12MP camera scans placed into
     * N-Up cells) so Android's software bilinear filter doesn't drop thin strokes or blur text.
     */
    internal fun downscaleBitmapProgressively(source: Bitmap, targetW: Int, targetH: Int): Bitmap? {
        if (source.isRecycled || targetW <= 0 || targetH <= 0) return null
        return try {
            var current = source
            while (current.width / 2 > targetW && current.height / 2 > targetH) {
                val nextW = (current.width / 2).coerceAtLeast(targetW)
                val nextH = (current.height / 2).coerceAtLeast(targetH)
                val next = Bitmap.createScaledBitmap(current, nextW, nextH, true)
                if (current !== source && current !== next && !current.isRecycled) {
                    current.recycle()
                }
                current = next
            }
            if (current.width != targetW || current.height != targetH) {
                val finalBmp = Bitmap.createScaledBitmap(current, targetW, targetH, true)
                if (current !== source && current !== finalBmp && !current.isRecycled) {
                    current.recycle()
                }
                finalBmp
            } else {
                current
            }
        } catch (_: Throwable) {
            null
        }
    }
}
