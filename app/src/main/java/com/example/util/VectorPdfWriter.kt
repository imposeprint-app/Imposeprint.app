package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.example.model.ComposedSheet
import com.example.model.CropRect
import com.example.model.ExportOptions
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.PaginationStyle
import com.example.model.PdfOptimizationPreset
import com.example.model.SheetCell
import com.example.model.SheetConfig
import com.example.model.WatermarkPosition
import com.example.model.normalizeRotationDegrees
import com.tom_roush.pdfbox.multipdf.LayerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.util.Matrix
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * True-vector PDF imposition writer powered by PDFBox.
 *
 * Why this drastically reduces exported PDF file size compared to Android's `PdfDocument`:
 * 1. PDF-backed pages are imported natively as vector `PDFormXObject`s via `LayerUtility`,
 *    preserving original fonts, vector paths, text selectability, and original image compression
 *    without rasterizing every page to a giant 3000px lossless bitmap.
 * 2. Repeated source pages (Step & Repeat, duplicated pages, Poster Tiling) reuse the exact same
 *    Form XObject or Image XObject stream so content is stored only once.
 * 3. Non-PDF bitmap pages (photos/scans) and pixel-filtered modes (Eco / CMYK simulation) are
 *    embedded losslessly at native resolution in High-Resolution Mode or JPEG-compressed in Compact Mode.
 * 4. Metadata and optional 128-bit AES encryption are applied in the same single pass.
 */
object VectorPdfWriter {

    internal data class FormVisualBounds(
        val minX: Float,
        val minY: Float,
        val maxX: Float,
        val maxY: Float,
        val extraSourceRotationDeg: Int
    ) {
        val width: Float get() = (maxX - minX).coerceAtLeast(1f)
        val height: Float get() = (maxY - minY).coerceAtLeast(1f)
        val centerX: Float get() = (minX + maxX) / 2f
        val centerY: Float get() = (minY + maxY) / 2f
    }

    private enum class FontRole {
        REGULAR, BOLD, ITALIC, BOLD_ITALIC,
        SERIF_REGULAR, SERIF_BOLD, SERIF_ITALIC, SERIF_BOLD_ITALIC
    }

    private class FontBundle(private val doc: PDDocument) {
        private fun tryLoad(paths: List<String>, fallback: () -> PDFont): PDFont? {
            for (path in paths) {
                val f = File(path)
                if (f.exists() && f.isFile && f.canRead()) {
                    try {
                        return PDType0Font.load(doc, f)
                    } catch (ignoredEx: Throwable) {
            // Fall through to next candidate / Type1 fallback
            com.example.util.AppLogger.d("VectorPdfWriter", "Ignored Throwable", ignoredEx)
        }
                }
            }
            return try {
                fallback()
            } catch (_: Throwable) {
                null
            }
        }

        private val unicodeRegular: PDFont? by lazy {
            tryLoad(listOf("/system/fonts/Roboto-Regular.ttf", "/system/fonts/DroidSans.ttf")) {
                PDType1Font.HELVETICA
            }
        }
        private val unicodeBold: PDFont? by lazy {
            tryLoad(listOf("/system/fonts/Roboto-Bold.ttf", "/system/fonts/DroidSans-Bold.ttf")) {
                PDType1Font.HELVETICA_BOLD
            }
        }
        private val unicodeItalic: PDFont? by lazy {
            tryLoad(listOf("/system/fonts/Roboto-Italic.ttf")) {
                PDType1Font.HELVETICA_OBLIQUE
            }
        }
        private val unicodeBoldItalic: PDFont? by lazy {
            tryLoad(listOf("/system/fonts/Roboto-BoldItalic.ttf")) {
                PDType1Font.HELVETICA_BOLD_OBLIQUE
            }
        }
        private val unicodeSerifRegular: PDFont? by lazy {
            tryLoad(listOf("/system/fonts/NotoSerif-Regular.ttf", "/system/fonts/DroidSerif-Regular.ttf")) {
                PDType1Font.TIMES_ROMAN
            }
        }
        private val unicodeSerifBold: PDFont? by lazy {
            tryLoad(listOf("/system/fonts/NotoSerif-Bold.ttf", "/system/fonts/DroidSerif-Bold.ttf")) {
                PDType1Font.TIMES_BOLD
            }
        }
        private val unicodeSerifItalic: PDFont? by lazy {
            tryLoad(listOf("/system/fonts/NotoSerif-Italic.ttf", "/system/fonts/DroidSerif-Italic.ttf")) {
                PDType1Font.TIMES_ITALIC
            }
        }
        private val unicodeSerifBoldItalic: PDFont? by lazy {
            tryLoad(listOf("/system/fonts/NotoSerif-BoldItalic.ttf", "/system/fonts/DroidSerif-BoldItalic.ttf")) {
                PDType1Font.TIMES_BOLD_ITALIC
            }
        }

        /**
         * Returns a zero-byte PDF Core-14 font whenever [text] is pure WinAnsi (matching Adobe Acrobat
         * & Microsoft Word PDF minimalism), and lazily loads an embedded TrueType subset font only
         * when non-WinAnsi Unicode glyphs are actually present.
         */
        fun resolveForText(role: FontRole, text: String): PDFont? {
            val cleaned = text
                .replace("\r", " ")
                .replace("\n", " ")
                .replace("\t", " ")
                .replace("…", "...")
                .replace("•", "-")
                .replace("✂", "[Crop]")
                .replace("⛶", "[Full]")
            if (PdfCodeOptimizer.canEncodeWithWinAnsi(cleaned)) {
                return when (role) {
                    FontRole.REGULAR -> PDType1Font.HELVETICA
                    FontRole.BOLD -> PDType1Font.HELVETICA_BOLD
                    FontRole.ITALIC -> PDType1Font.HELVETICA_OBLIQUE
                    FontRole.BOLD_ITALIC -> PDType1Font.HELVETICA_BOLD_OBLIQUE
                    FontRole.SERIF_REGULAR -> PDType1Font.TIMES_ROMAN
                    FontRole.SERIF_BOLD -> PDType1Font.TIMES_BOLD
                    FontRole.SERIF_ITALIC -> PDType1Font.TIMES_ITALIC
                    FontRole.SERIF_BOLD_ITALIC -> PDType1Font.TIMES_BOLD_ITALIC
                }
            }
            return when (role) {
                FontRole.REGULAR -> unicodeRegular
                FontRole.BOLD -> unicodeBold
                FontRole.ITALIC -> unicodeItalic
                FontRole.BOLD_ITALIC -> unicodeBoldItalic
                FontRole.SERIF_REGULAR -> unicodeSerifRegular
                FontRole.SERIF_BOLD -> unicodeSerifBold
                FontRole.SERIF_ITALIC -> unicodeSerifItalic
                FontRole.SERIF_BOLD_ITALIC -> unicodeSerifBoldItalic
            }
        }
    }

    private fun loadFontBundle(doc: PDDocument): FontBundle = FontBundle(doc)

    /**
     * Computes exact aspect-preserving native pixel dimensions for a PDF cell or poster tile
     * at [targetDpi], safely clamped to the mode's maximum long edge (4800px in High-Resolution Mode,
     * 2400px in Compact Standard Mode).
     */
    internal fun computeNativePdfTargetDimensions(
        drawWidthPt: Float,
        drawHeightPt: Float,
        highResolutionMode: Boolean,
        targetDpi: Float = ExportOptions.computePdfRasterDpi(highResolutionMode)
    ): Pair<Int, Int> {
        val safeW = drawWidthPt.coerceAtLeast(1f)
        val safeH = drawHeightPt.coerceAtLeast(1f)
        val dpiScale = targetDpi.coerceIn(72f, 600f) / 72f
        val rawW = (safeW * dpiScale).roundToInt().coerceAtLeast(64)
        val rawH = (safeH * dpiScale).roundToInt().coerceAtLeast(64)
        val maxEdge = ExportOptions.computePdfMaxLongEdgePx(highResolutionMode)
        val longEdge = max(rawW, rawH)
        return if (longEdge > maxEdge) {
            val factor = maxEdge.toFloat() / longEdge.toFloat()
            Pair(
                (rawW * factor).roundToInt().coerceAtLeast(16),
                (rawH * factor).roundToInt().coerceAtLeast(16)
            )
        } else {
            Pair(rawW, rawH)
        }
    }

    /**
     * Determines the output pixel dimensions for an already-decoded native bitmap (such as a camera
     * scan or gallery image) when embedding into a PDF.
     * - In **High-Resolution Mode**, native bitmap pixels are preserved 1:1 without premature
     *   downsampling (clamped only at the safe 4800px memory ceiling).
     * - In **Compact Standard Mode**, oversized bitmaps are scaled proportionally to [targetCellLongEdgePx]
     *   (capped at 2400px) to reduce file size.
     */
    internal fun computeNativeRasterPreservationSize(
        srcWidth: Int,
        srcHeight: Int,
        targetCellLongEdgePx: Int,
        highResolutionMode: Boolean
    ): Pair<Int, Int> {
        val safeW = srcWidth.coerceAtLeast(1)
        val safeH = srcHeight.coerceAtLeast(1)
        val maxSide = max(safeW, safeH)
        val allowedMax = if (highResolutionMode) {
            ExportOptions.PDF_HIGH_RES_MAX_LONG_EDGE_PX
        } else {
            min(targetCellLongEdgePx.coerceAtLeast(400), ExportOptions.PDF_STANDARD_MAX_LONG_EDGE_PX)
        }
        return if (maxSide > allowedMax) {
            val scale = allowedMax.toFloat() / maxSide.toFloat()
            Pair(
                (safeW * scale).roundToInt().coerceAtLeast(1),
                (safeH * scale).roundToInt().coerceAtLeast(1)
            )
        } else {
            Pair(safeW, safeH)
        }
    }

    /**
     * Writes [sheets] to [outFile] using native PDF vector imposition for PDF-backed pages
     * and either lossless native-resolution bitmaps (High-Resolution Mode) or JPEG-compressed
     * cell-sized images (Compact Standard Mode) for photo/scan/Eco/CMYK pages.
     *
     * Returns `true` if a non-empty valid PDF was written cleanly.
     */
    fun writeSheetsToPdfFile(
        context: Context?,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        outFile: File,
        rasterQuality: Float = 0.92f,
        rasterTargetDpi: Float = 280f,
        highResolutionMode: Boolean = true,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        pdfOptimizationPreset: PdfOptimizationPreset = PdfOptimizationPreset.FEATHERLIGHT_CLEAR
    ): Boolean {
        if (sheets.isEmpty()) return false
        if (context != null) {
            try {
                PdfOcrAndEditHelper.initIfNeeded(context)
            } catch (ignoredEx: Throwable) {
            // Continue; standard Type1 fonts & vector forms still work
            com.example.util.AppLogger.d("VectorPdfWriter", "Ignored Throwable", ignoredEx)
        }
        }

        // Fast Path: 1-Up pure PDF-code direct page cloning (zero Form wrapping, zero rasterization,
        // preserves original PDF links, annotations, fonts, and streams at near-instant speed).
        if (PdfCodeOptimizer.tryDirectNativePageCloneExport(
                sheets = sheets,
                config = config,
                outFile = outFile,
                workspacePageLookup = workspacePageLookup,
                applyMetadataAndSecurity = ::applyMetadataAndSecurityInMemory
            )
        ) {
            return true
        }

        val effectivePreset = if (!highResolutionMode && pdfOptimizationPreset == PdfOptimizationPreset.ARCHIVAL_LOSSLESS) {
            PdfOptimizationPreset.FEATHERLIGHT_CLEAR
        } else {
            pdfOptimizationPreset
        }
        val effectiveDpi = when (effectivePreset) {
            PdfOptimizationPreset.FEATHERLIGHT_CLEAR -> min(rasterTargetDpi, effectivePreset.targetDpi)
            PdfOptimizationPreset.PRINT_MASTER -> effectivePreset.targetDpi
            PdfOptimizationPreset.ARCHIVAL_LOSSLESS -> max(rasterTargetDpi, ExportOptions.PDF_HIGH_RES_DPI)
        }
        val sourceDocs = linkedMapOf<String, PDDocument>()
        val failedSourcePaths = hashSetOf<String>()
        val importedForms = hashMapOf<Pair<String, Int>, Pair<PDFormXObject, FormVisualBounds>>()
        val cachedImages = hashMapOf<String, PDImageXObject>()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        // Eco Mode now operates purely on native PDF vector color operators instead of rasterizing!
        // Only CMYK soft-proofing requires pixel-level color matrix simulation.
        val needsPixelColorFilter = config.cmykSimulationMode

        val outDoc = PDDocument()
        return try {
            val layerUtility = LayerUtility(outDoc)
            val fonts = loadFontBundle(outDoc)

            for (sheet in sheets) {
                val sheetW = sheet.sheetWidth.coerceAtLeast(1f)
                val sheetH = sheet.sheetHeight.coerceAtLeast(1f)
                val outPage = PDPage(PDRectangle(sheetW, sheetH))
                outDoc.addPage(outPage)

                PDPageContentStream(
                    outDoc,
                    outPage,
                    PDPageContentStream.AppendMode.OVERWRITE,
                    true,
                    true
                ).use { cs ->
                    // Solid white paper background
                    setFillArgb(cs, 0xFFFFFFFF.toInt())
                    cs.addRect(0f, 0f, sheetW, sheetH)
                    cs.fill()

                    val effectiveMarginPt = if (config.drawMargins) config.marginPt else 0f
                    val isBackSheet = (sheet.sheetIndex % 2 == 1)
                    val hasDuplexOffset = isBackSheet &&
                        (config.duplexBackOffsetXPt != 0f || config.duplexBackOffsetYPt != 0f)

                    if (hasDuplexOffset) {
                        cs.saveGraphicsState()
                        // Android downward Y offset maps to negative PDF Y translation
                        cs.transform(
                            Matrix.getTranslateInstance(
                                config.duplexBackOffsetXPt,
                                -config.duplexBackOffsetYPt
                            )
                        )
                    }

                    // 1. Printer crop marks
                    if (config.showCutLines) {
                        drawPrinterCropMarks(cs, sheetW, sheetH, effectiveMarginPt, config)
                    }

                    // 2. Booklet spine fold guide
                    if (config.showCutLines &&
                        config.impositionOrder == ImpositionOrder.BOOKLET &&
                        config.layoutMode == LayoutMode.TWO_IN_ONE
                    ) {
                        drawBookletSpineFold(cs, sheetW, sheetH, effectiveMarginPt)
                    }

                    // 3. Cells (vector PDF pages or smart-compressed images + cell overlays)
                    for (cell in sheet.cells) {
                        val cellLeft = cell.boundsLeft
                        val cellTopA = cell.boundsTop
                        val cellRight = cell.boundsRight
                        val cellBottomA = cell.boundsBottom
                        val cellW = (cellRight - cellLeft).coerceAtLeast(1f)
                        val cellH = (cellBottomA - cellTopA).coerceAtLeast(1f)
                        val cellBottomPdf = sheetH - cellBottomA

                        if (config.showCutLines) {
                            drawCellCutLinesAndTicks(cs, cellLeft, cellBottomPdf, cellW, cellH, config)
                        }

                        val rawPageItem = cell.pageItem
                        val pageItem = if (rawPageItem != null) {
                            WorkspaceBitmapBufferResolver.resolveAuthoritativePage(rawPageItem, workspacePageLookup)
                        } else null
                        if (pageItem != null && !pageItem.isBlank) {
                            val vectorEntry = if (!needsPixelColorFilter) {
                                resolveVectorForm(
                                    pageItem = pageItem,
                                    layerUtility = layerUtility,
                                    sourceDocs = sourceDocs,
                                    failedSourcePaths = failedSourcePaths,
                                    importedForms = importedForms,
                                    applyEcoVectorTransform = config.isEcoMode
                                )
                            } else {
                                null
                            }

                            if (vectorEntry != null) {
                                drawVectorCell(
                                    cs = cs,
                                    form = vectorEntry.first,
                                    bounds = vectorEntry.second,
                                    cell = cell,
                                    pageItem = pageItem,
                                    sheetH = sheetH,
                                    config = config,
                                    fonts = fonts
                                )
                            } else {
                                drawCompressedRasterCell(
                                    outDoc = outDoc,
                                    cs = cs,
                                    cell = cell,
                                    pageItem = pageItem,
                                    sheetH = sheetH,
                                    config = config,
                                    fonts = fonts,
                                    rasterQuality = rasterQuality,
                                    rasterTargetDpi = effectiveDpi,
                                    highResolutionMode = highResolutionMode,
                                    cachedImages = cachedImages,
                                    workspacePageLookup = workspacePageLookup,
                                    pdfOptimizationPreset = effectivePreset
                                )
                            }

                            // Bates numbering
                            if (config.showBatesNumbering) {
                                val batesIndex = config.batesStartNumber +
                                    (sheet.sheetIndex * config.effectivePagesPerSheet) + cell.slotIndex
                                val batesStr = "${config.batesPrefix}${batesIndex.toString().padStart(config.batesDigits, '0')}"
                                drawAlignedText(
                                    cs = cs,
                                    font = fonts.resolveForText(FontRole.BOLD, batesStr),
                                    fontSize = 7.5f,
                                    text = batesStr,
                                    x = cellRight - 4f,
                                    baselineY = cellBottomPdf + 3f,
                                    argb = 0xFF1E293B.toInt(),
                                    align = TextAlign.RIGHT
                                )
                            }

                            // Standard pagination stamp
                            if (config.paginationStyle != PaginationStyle.NONE) {
                                val pageNum = pageItem.originalPageIndex + 1
                                val pageStr = when (config.paginationStyle) {
                                    PaginationStyle.NUMERIC -> "$pageNum"
                                    PaginationStyle.PAGE_OF_TOTAL -> "Page $pageNum of ${sheet.effectiveTotalPages}"
                                    PaginationStyle.OUTER_CORNER -> "$pageNum"
                                    PaginationStyle.NONE -> ""
                                }
                                val isOuterLeft = config.paginationStyle == PaginationStyle.OUTER_CORNER &&
                                    (cell.slotIndex % 2 == 0)
                                val isOuterRight = config.paginationStyle == PaginationStyle.OUTER_CORNER &&
                                    (cell.slotIndex % 2 != 0)
                                val stampX = when {
                                    isOuterLeft -> cellLeft + 6f
                                    isOuterRight -> cellRight - 6f
                                    else -> (cellLeft + cellRight) / 2f
                                }
                                val align = when {
                                    isOuterLeft -> TextAlign.LEFT
                                    isOuterRight -> TextAlign.RIGHT
                                    else -> TextAlign.CENTER
                                }
                                drawAlignedText(
                                    cs = cs,
                                    font = fonts.resolveForText(FontRole.BOLD, pageStr),
                                    fontSize = config.paginationFontSizePt,
                                    text = pageStr,
                                    x = stampX,
                                    baselineY = cellBottomPdf + 4f,
                                    argb = 0xFF000000.toInt(),
                                    align = align
                                )
                            }

                            // Original page badge
                            if (config.showOriginalBadge) {
                                drawOriginalPageBadge(
                                    cs = cs,
                                    fonts = fonts,
                                    cell = cell,
                                    pageItem = pageItem,
                                    cellLeft = cellLeft,
                                    cellTopPdf = sheetH - cellTopA,
                                    cellW = cellW
                                )
                            }
                        }
                    }

                    // 4. Watermark overlay
                    if (config.watermarkText.isNotBlank()) {
                        drawWatermark(cs, fonts, sheetW, sheetH, effectiveMarginPt, config)
                    }

                    // 5. Prepress slug & CMYK calibration bar
                    if (config.showPrinterSlug) {
                        drawPrinterSlugAndCmykBar(cs, fonts, sheet, sheetW, sheetH, config, dateFormat)
                    }

                    // 6. Sheet page numbering
                    if (config.showSheetPageNumbers) {
                        val text = "Sheet ${sheet.sheetIndex + 1} of ${sheet.totalSheets}"
                        val textX = sheetW - max(6f, effectiveMarginPt)
                        drawAlignedText(
                            cs = cs,
                            font = fonts.resolveForText(FontRole.REGULAR, text),
                            fontSize = 8.5f,
                            text = text,
                            x = textX,
                            baselineY = 8f,
                            argb = 0xFF64748B.toInt(),
                            align = TextAlign.RIGHT
                        )
                    }

                    // 7. Vector QR Code Stamp
                    if (config.qrStampText.isNotBlank()) {
                        drawVectorQrStamp(
                            cs = cs,
                            fonts = fonts,
                            payload = config.qrStampText,
                            rightX = sheetW - max(10f, effectiveMarginPt * 0.6f),
                            bottomPdfY = max(18f, effectiveMarginPt * 0.6f),
                            sizePt = 38f
                        )
                    }

                    // 8. Vector Approval / Signature Stamp
                    if (config.signatureStampText.isNotBlank()) {
                        drawVectorSignatureStamp(
                            cs = cs,
                            fonts = fonts,
                            signatureText = config.signatureStampText,
                            leftX = max(10f, effectiveMarginPt * 0.6f),
                            bottomPdfY = max(18f, effectiveMarginPt * 0.6f)
                        )
                    }

                    if (hasDuplexOffset) {
                        cs.restoreGraphicsState()
                    }
                }
            }

            // Apply metadata & optional 128-bit password protection in the same single pass
            applyMetadataAndSecurityInMemory(outDoc, config)

            outDoc.save(outFile)
            outFile.exists() && outFile.length() > 0L
        } catch (e: Throwable) {
            AppLogger.w("VectorPdfWriter", "Failed to write vector PDF", e)
            false
        } finally {
            try { outDoc.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("VectorPdfWriter", "Ignored Throwable", ignoredEx) }
            sourceDocs.values.forEach { src ->
                try { src.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("VectorPdfWriter", "Ignored Throwable", ignoredEx) }
            }
        }
    }

    // =========================================================================
    // VECTOR FORM IMPORT & EXACT GEOMETRY
    // =========================================================================

    private fun resolveVectorForm(
        pageItem: PageItem,
        layerUtility: LayerUtility,
        sourceDocs: MutableMap<String, PDDocument>,
        failedSourcePaths: MutableSet<String>,
        importedForms: MutableMap<Pair<String, Int>, Pair<PDFormXObject, FormVisualBounds>>,
        applyEcoVectorTransform: Boolean = false
    ): Pair<PDFormXObject, FormVisualBounds>? {
        val path = pageItem.pdfFilePath ?: return null
        if (path in failedSourcePaths) return null

        val key = path to pageItem.originalPageIndex
        importedForms[key]?.let { return it }

        val srcFile = File(path)
        if (!srcFile.exists() || srcFile.length() <= 0L) {
            failedSourcePaths.add(path)
            return null
        }

        return try {
            val srcDoc = sourceDocs.getOrPut(path) {
                PdfCodeOptimizer.loadDocumentLowRam(srcFile)
            }
            if (pageItem.originalPageIndex !in 0 until srcDoc.numberOfPages) {
                return null
            }
            val srcPage = srcDoc.getPage(pageItem.originalPageIndex)
            val srcPageRot = normalizeRotationDegrees(srcPage.rotation)
            val form = layerUtility.importPageAsForm(srcDoc, pageItem.originalPageIndex)
            if (applyEcoVectorTransform) {
                PdfCodeOptimizer.applyEcoColorTransformToForm(form)
            }
            val bounds = computeFormVisualBounds(form, srcPageRot)
            val pair = form to bounds
            importedForms[key] = pair
            pair
        } catch (e: Throwable) {
            AppLogger.w("VectorPdfWriter", "Failed to resolve vector form", e)
            if (!sourceDocs.containsKey(path)) {
                failedSourcePaths.add(path)
            }
            null
        }
    }

    /**
     * Strips PDFBox `LayerUtility`'s non-uniformly scaled `/Matrix` on rotated source pages
     * (which stretches rotated pages back into an unrotated box) and returns the pure,
     * undistorted CropBox bounds together with the normalized [sourcePageRotationDeg]
     * so we apply an exact aspect-preserving rotation in [drawVectorCell].
     */
    internal fun computeFormVisualBounds(
        form: PDFormXObject,
        sourcePageRotationDeg: Int
    ): FormVisualBounds {
        val bbox = form.bBox ?: PDRectangle(595f, 842f)
        // Reset form /Matrix to identity so rotated source pages are never non-uniformly squashed
        form.cosObject.removeItem(com.tom_roush.pdfbox.cos.COSName.MATRIX)

        return FormVisualBounds(
            minX = bbox.lowerLeftX,
            minY = bbox.lowerLeftY,
            maxX = bbox.upperRightX,
            maxY = bbox.upperRightY,
            extraSourceRotationDeg = normalizeRotationDegrees(sourcePageRotationDeg)
        )
    }

    private fun drawVectorCell(
        cs: PDPageContentStream,
        form: PDFormXObject,
        bounds: FormVisualBounds,
        cell: SheetCell,
        pageItem: PageItem,
        sheetH: Float,
        config: SheetConfig,
        fonts: FontBundle
    ) {
        val cellLeft = cell.boundsLeft
        val cellTopA = cell.boundsTop
        val cellRight = cell.boundsRight
        val cellBottomA = cell.boundsBottom
        val cellW = (cellRight - cellLeft).coerceAtLeast(1f)
        val cellH = (cellBottomA - cellTopA).coerceAtLeast(1f)
        val cellBottomPdf = sheetH - cellBottomA

        val totalPageRot = normalizeRotationDegrees(bounds.extraSourceRotationDeg + pageItem.rotationDegrees)
        val isQuarterPageRot = totalPageRot == 90 || totalPageRot == 270
        val rotW = if (isQuarterPageRot) bounds.height else bounds.width
        val rotH = if (isQuarterPageRot) bounds.width else bounds.height

        val crop = pageItem.cropRect?.takeIf { !it.isFull } ?: CropRect.FULL
        val cropLeftPt = crop.left * rotW
        val cropRightPt = crop.right * rotW
        val cropBottomPt = (1f - crop.bottom) * rotH
        val cropTopPt = (1f - crop.top) * rotH
        val croppedW = (cropRightPt - cropLeftPt).coerceAtLeast(1f)
        val croppedH = (cropTopPt - cropBottomPt).coerceAtLeast(1f)

        if (cell.isTiled) {
            val tileCols = cell.totalTileCols.coerceAtLeast(1)
            val tileRows = cell.totalTileRows.coerceAtLeast(1)
            val tileW = croppedW / tileCols
            val tileH = croppedH / tileRows
            val overlapX = tileW * 0.04f
            val overlapY = tileH * 0.04f

            val srcL = (cell.tileCol * tileW - if (cell.tileCol > 0) overlapX else 0f).coerceIn(0f, croppedW - 1f)
            val srcR = ((cell.tileCol + 1) * tileW + if (cell.tileCol < tileCols - 1) overlapX else 0f).coerceIn(srcL + 1f, croppedW)
            val srcTTop = (cell.tileRow * tileH - if (cell.tileRow > 0) overlapY else 0f).coerceIn(0f, croppedH - 1f)
            val srcBTop = ((cell.tileRow + 1) * tileH + if (cell.tileRow < tileRows - 1) overlapY else 0f).coerceIn(srcTTop + 1f, croppedH)

            val tileLeftPt = cropLeftPt + srcL
            val tileRightPt = cropLeftPt + srcR
            val tileTopPt = cropTopPt - srcTTop
            val tileBottomPt = cropTopPt - srcBTop
            val sliceW = (tileRightPt - tileLeftPt).coerceAtLeast(1f)
            val sliceH = (tileTopPt - tileBottomPt).coerceAtLeast(1f)
            val sliceCenterX = (tileLeftPt + tileRightPt) / 2f
            val sliceCenterY = (tileBottomPt + tileTopPt) / 2f

            val tileAspect = sliceW / sliceH
            val boxAspect = cellW / cellH
            val drawW: Float
            val drawH: Float
            if (boxAspect > tileAspect) {
                drawH = cellH
                drawW = cellH * tileAspect
            } else {
                drawW = cellW
                drawH = cellW / tileAspect
            }
            val drawL = cellLeft + (cellW - drawW) / 2f
            val drawBPdf = cellBottomPdf + (cellH - drawH) / 2f
            val scaleFactor = drawW / sliceW

            cs.saveGraphicsState()
            cs.addRect(drawL, drawBPdf, drawW, drawH)
            cs.clip()

            cs.transform(Matrix.getTranslateInstance(drawL + drawW / 2f, drawBPdf + drawH / 2f))
            cs.transform(Matrix.getScaleInstance(scaleFactor, scaleFactor))
            cs.transform(Matrix.getTranslateInstance(-sliceCenterX, -sliceCenterY))
            cs.transform(Matrix.getTranslateInstance(rotW / 2f, rotH / 2f))
            if (totalPageRot != 0) {
                cs.transform(Matrix.getRotateInstance(-Math.toRadians(totalPageRot.toDouble()), 0f, 0f))
            }
            cs.transform(Matrix.getTranslateInstance(-bounds.centerX, -bounds.centerY))
            cs.drawForm(form)
            cs.restoreGraphicsState()

            drawTileGuideOverlay(cs, fonts, cell, drawL, drawBPdf, drawW, drawH)
            return
        }

        val cellRot = normalizeRotationDegrees(cell.rotationOffset)
        val isQuarterCell = cellRot == 90 || cellRot == 270
        val orientedW = if (isQuarterCell) croppedH else croppedW
        val orientedH = if (isQuarterCell) croppedW else croppedH

        val transform = config.cellTransforms[pageItem.id]
        val userScale = transform?.scale ?: 1.0f
        val userPanX = transform?.offsetXPt ?: 0f
        val userPanY = transform?.offsetYPt ?: 0f

        val scaleFactor = min(cellW / orientedW, cellH / orientedH)
        val drawW = orientedW * scaleFactor
        val drawH = orientedH * scaleFactor
        val drawLeftA = cellLeft + (cellW - drawW) / 2f
        val drawTopA = cellTopA + (cellH - drawH) / 2f
        val centerX = drawLeftA + drawW / 2f + userPanX
        val centerYPdf = sheetH - (drawTopA + drawH / 2f + userPanY)

        val rawW = croppedW * scaleFactor * userScale
        val rawH = croppedH * scaleFactor * userScale
        val cropCenterX = (cropLeftPt + cropRightPt) / 2f
        val cropCenterY = (cropBottomPt + cropTopPt) / 2f

        cs.saveGraphicsState()
        // Clip strictly to the outer sheet cell bounds so zoomed/panned pages never bleed into neighboring cells
        cs.addRect(cellLeft, cellBottomPdf, cellW, cellH)
        cs.clip()
        cs.transform(Matrix.getTranslateInstance(centerX, centerYPdf))
        if (cellRot != 0) {
            cs.transform(Matrix.getRotateInstance(-Math.toRadians(cellRot.toDouble()), 0f, 0f))
        }
        // Clip strictly to the cropped page rectangle in cell-local space
        cs.addRect(-rawW / 2f, -rawH / 2f, rawW, rawH)
        cs.clip()

        // Draw the native vector PDF page
        cs.saveGraphicsState()
        cs.transform(Matrix.getScaleInstance(scaleFactor * userScale, scaleFactor * userScale))
        cs.transform(Matrix.getTranslateInstance(-cropCenterX, -cropCenterY))
        cs.transform(Matrix.getTranslateInstance(rotW / 2f, rotH / 2f))
        if (totalPageRot != 0) {
            cs.transform(Matrix.getRotateInstance(-Math.toRadians(totalPageRot.toDouble()), 0f, 0f))
        }
        cs.transform(Matrix.getTranslateInstance(-bounds.centerX, -bounds.centerY))
        cs.drawForm(form)
        cs.restoreGraphicsState()

        // Draw inline text edits on top in the same local rotated frame
        if (pageItem.textEdits.isNotEmpty()) {
            drawInlineTextEdits(cs, fonts, pageItem, -rawW / 2f, -rawH / 2f, rawW, rawH)
        }
        cs.restoreGraphicsState()
    }

    // =========================================================================
    // NATIVE HIGH-RESOLUTION / COMPACT RASTER CELL (PHOTOS / SCANS / ECO / CMYK)
    // =========================================================================

    private fun drawCompressedRasterCell(
        outDoc: PDDocument,
        cs: PDPageContentStream,
        cell: SheetCell,
        pageItem: PageItem,
        sheetH: Float,
        config: SheetConfig,
        fonts: FontBundle,
        rasterQuality: Float,
        rasterTargetDpi: Float,
        highResolutionMode: Boolean,
        cachedImages: MutableMap<String, PDImageXObject>,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        pdfOptimizationPreset: PdfOptimizationPreset = PdfOptimizationPreset.FEATHERLIGHT_CLEAR
    ) {
        val cellLeft = cell.boundsLeft
        val cellTopA = cell.boundsTop
        val cellRight = cell.boundsRight
        val cellBottomA = cell.boundsBottom
        val cellW = (cellRight - cellLeft).coerceAtLeast(1f)
        val cellH = (cellBottomA - cellTopA).coerceAtLeast(1f)
        val cellBottomPdf = sheetH - cellBottomA

        val (nativeW, nativeH) = WorkspaceBitmapBufferResolver.resolveOrientedAspectDimensions(
            pageItem = pageItem,
            workspacePageLookup = workspacePageLookup
        )
        val pageAspect = nativeW / nativeH.coerceAtLeast(1f)

        val filterTag = when {
            config.isEcoMode -> "eco"
            config.cmykSimulationMode -> "cmyk"
            else -> "std"
        }
        val modeTag = if (highResolutionMode) "hr" else "cmp"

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

            val tileFracW = (tileRFrac - tileLFrac).coerceAtLeast(0.001f)
            val tileFracH = (tileBFrac - tileTFrac).coerceAtLeast(0.001f)
            val tileAspect = (tileFracW * pageAspect) / tileFracH
            val boxAspect = cellW / cellH
            val drawW: Float
            val drawH: Float
            if (boxAspect > tileAspect) {
                drawH = cellH
                drawW = cellH * tileAspect
            } else {
                drawW = cellW
                drawH = cellW / tileAspect
            }
            val drawL = cellLeft + (cellW - drawW) / 2f
            val drawBPdf = cellBottomPdf + (cellH - drawH) / 2f

            val (tileTargetW, tileTargetH) = computeNativePdfTargetDimensions(
                drawWidthPt = drawW,
                drawHeightPt = drawH,
                highResolutionMode = highResolutionMode,
                targetDpi = rasterTargetDpi
            )
            val cacheKey = "${pageItem.id}_${modeTag}_${tileTargetW}x${tileTargetH}_${filterTag}_t_${cell.tileCol}_${cell.tileRow}_${tileCols}_${tileRows}"

            val pdImage = cachedImages.getOrPut(cacheKey) {
                val tileSubCrop = CropRect(tileLFrac, tileTFrac, tileRFrac, tileBFrac)
                val resolved = WorkspaceBitmapBufferResolver.resolvePageBufferForExport(
                    pageItem = pageItem,
                    targetWidthPx = tileTargetW,
                    targetHeightPx = tileTargetH,
                    highResolutionMode = highResolutionMode,
                    workspacePageLookup = workspacePageLookup,
                    subCrop = tileSubCrop,
                    preferVectorPdfRaster = true
                )
                try {
                    val tileBitmap = resolved?.bitmap ?: pageItem.effectiveBitmap
                    createPdfImageXObject(
                        outDoc = outDoc,
                        source = tileBitmap,
                        targetCellLongEdgePx = max(tileTargetW, tileTargetH),
                        config = config,
                        jpegQuality = rasterQuality,
                        highResolutionMode = highResolutionMode,
                        pdfOptimizationPreset = pdfOptimizationPreset
                    )
                } finally {
                    resolved?.recycleIfOwned()
                }
            }

            cs.drawImage(pdImage, drawL, drawBPdf, drawW, drawH)
            if (pageItem.textEdits.isNotEmpty()) {
                val fullPageW = drawW / tileFracW
                val fullPageH = drawH / tileFracH
                val fullPageLeft = drawL - tileLFrac * fullPageW
                val fullPageBottomPdf = (drawBPdf + drawH) + tileTFrac * fullPageH - fullPageH
                cs.saveGraphicsState()
                cs.addRect(drawL, drawBPdf, drawW, drawH)
                cs.clip()
                drawInlineTextEdits(cs, fonts, pageItem, fullPageLeft, fullPageBottomPdf, fullPageW, fullPageH)
                cs.restoreGraphicsState()
            }
            drawTileGuideOverlay(cs, fonts, cell, drawL, drawBPdf, drawW, drawH)
            return
        }

        val cellRot = normalizeRotationDegrees(cell.rotationOffset)
        val isQuarterCell = cellRot == 90 || cellRot == 270
        val orientedW = if (isQuarterCell) nativeH else nativeW
        val orientedH = if (isQuarterCell) nativeW else nativeH

        val transform = config.cellTransforms[pageItem.id]
        val userScale = transform?.scale ?: 1.0f
        val userPanX = transform?.offsetXPt ?: 0f
        val userPanY = transform?.offsetYPt ?: 0f

        val scaleFactor = min(cellW / orientedW, cellH / orientedH)
        val drawW = orientedW * scaleFactor
        val drawH = orientedH * scaleFactor
        val drawLeftA = cellLeft + (cellW - drawW) / 2f
        val drawTopA = cellTopA + (cellH - drawH) / 2f
        val centerX = drawLeftA + drawW / 2f + userPanX
        val centerYPdf = sheetH - (drawTopA + drawH / 2f + userPanY)

        val rawW = nativeW * scaleFactor * userScale
        val rawH = nativeH * scaleFactor * userScale

        val (exactTargetW, exactTargetH) = computeNativePdfTargetDimensions(
            drawWidthPt = rawW,
            drawHeightPt = rawH,
            highResolutionMode = highResolutionMode,
            targetDpi = rasterTargetDpi
        )
        val cacheKey = "${pageItem.id}_${modeTag}_${exactTargetW}x${exactTargetH}_${filterTag}_full"

        val pdImage = cachedImages.getOrPut(cacheKey) {
            // Zero-reencode JPEG passthrough: untouched camera JPEGs embed straight into the PDF
            // without decoding/re-compressing (instant speed, zero generation loss, compact size).
            PdfCodeOptimizer.tryDirectJpegPassthrough(
                outDoc = outDoc,
                pageItem = pageItem,
                config = config,
                preset = pdfOptimizationPreset,
                hasSubCrop = false
            ) ?: run {
                val resolved = WorkspaceBitmapBufferResolver.resolvePageBufferForExport(
                    pageItem = pageItem,
                    targetWidthPx = exactTargetW,
                    targetHeightPx = exactTargetH,
                    highResolutionMode = highResolutionMode,
                    workspacePageLookup = workspacePageLookup,
                    subCrop = null,
                    preferVectorPdfRaster = true
                )
                try {
                    val sourceBmp = resolved?.bitmap ?: pageItem.effectiveBitmap
                    createPdfImageXObject(
                        outDoc = outDoc,
                        source = sourceBmp,
                        targetCellLongEdgePx = max(exactTargetW, exactTargetH),
                        config = config,
                        jpegQuality = rasterQuality,
                        highResolutionMode = highResolutionMode,
                        pdfOptimizationPreset = pdfOptimizationPreset
                    )
                } finally {
                    resolved?.recycleIfOwned()
                }
            }
        }

        cs.saveGraphicsState()
        // Clip strictly to the outer sheet cell bounds so zoomed/panned raster pages cannot overflow
        cs.addRect(cellLeft, cellBottomPdf, cellW, cellH)
        cs.clip()
        cs.transform(Matrix.getTranslateInstance(centerX, centerYPdf))
        if (cellRot != 0) {
            cs.transform(Matrix.getRotateInstance(-Math.toRadians(cellRot.toDouble()), 0f, 0f))
        }
        cs.drawImage(pdImage, -rawW / 2f, -rawH / 2f, rawW, rawH)

        if (pageItem.textEdits.isNotEmpty()) {
            drawInlineTextEdits(cs, fonts, pageItem, -rawW / 2f, -rawH / 2f, rawW, rawH)
        }
        cs.restoreGraphicsState()
    }

    private fun createPdfImageXObject(
        outDoc: PDDocument,
        source: Bitmap,
        targetCellLongEdgePx: Int,
        config: SheetConfig,
        jpegQuality: Float,
        highResolutionMode: Boolean,
        pdfOptimizationPreset: PdfOptimizationPreset = PdfOptimizationPreset.FEATHERLIGHT_CLEAR
    ): PDImageXObject {
        val srcW = source.width.coerceAtLeast(1)
        val srcH = source.height.coerceAtLeast(1)
        val effectiveTargetLongEdge = min(
            targetCellLongEdgePx.coerceAtLeast(400),
            pdfOptimizationPreset.maxLongEdgePx
        )
        val (targetW, targetH) = computeNativeRasterPreservationSize(
            srcWidth = srcW,
            srcHeight = srcH,
            targetCellLongEdgePx = effectiveTargetLongEdge,
            highResolutionMode = highResolutionMode && pdfOptimizationPreset.forceLosslessAllRaster
        )

        val filter = PrepressRenderCommons.resolveCellColorFilter(config)

        val needsResize = targetW < srcW || targetH < srcH
        var resizedBmp: Bitmap? = null
        val baseBmp = if (needsResize) {
            PdfExporter.downscaleBitmapProgressively(source, targetW, targetH)
                ?.also { if (it !== source) resizedBmp = it }
                ?: source
        } else {
            source
        }

        val needsFlattenedCopy = filter != null || baseBmp.hasAlpha() || baseBmp.width != targetW || baseBmp.height != targetH
        val prepared = if (needsFlattenedCopy) {
            val outBmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBmp)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = filter
            }
            canvas.drawBitmap(
                baseBmp,
                null,
                android.graphics.RectF(0f, 0f, targetW.toFloat(), targetH.toFloat()),
                paint
            )
            outBmp
        } else {
            baseBmp
        }

        return try {
            PdfCodeOptimizer.encodeSmartPdfImageXObject(
                outDoc = outDoc,
                prepared = prepared,
                preset = pdfOptimizationPreset,
                fallbackQuality = jpegQuality
            )
        } finally {
            if (prepared !== source && prepared !== resizedBmp && !prepared.isRecycled) {
                prepared.recycle()
            }
            resizedBmp?.let { bmp ->
                if (bmp !== source && !bmp.isRecycled) {
                    bmp.recycle()
                }
            }
        }
    }

    // =========================================================================
    // NATIVE VECTOR OVERLAYS (MARKS, TEXT EDITS, WATERMARK, SLUG, QR, STAMP)
    // =========================================================================

    private fun drawPrinterCropMarks(
        cs: PDPageContentStream,
        sheetW: Float,
        sheetH: Float,
        effectiveMarginPt: Float,
        config: SheetConfig
    ) {
        val markLen = config.cropMarkLengthPt.coerceAtLeast(6f)
        val offset = config.cropMarkOffsetPt.coerceAtLeast(2f)
        val minInset = offset + markLen + 3f
        val trimLeft = effectiveMarginPt.coerceAtLeast(minInset)
        val trimRight = (sheetW - effectiveMarginPt).coerceAtMost(sheetW - minInset)
        val trimTopPdf = (sheetH - effectiveMarginPt).coerceAtMost(sheetH - minInset)
        val trimBottomPdf = effectiveMarginPt.coerceAtLeast(minInset)

        cs.saveGraphicsState()
        setStrokeArgb(cs, 0xFF0F172A.toInt())
        cs.setLineWidth(config.cropMarkWeightPt.coerceAtLeast(1.1f))
        cs.setLineDashPattern(floatArrayOf(), 0f)

        // Top-left
        drawLine(cs, trimLeft, trimTopPdf + offset, trimLeft, trimTopPdf + offset + markLen)
        drawLine(cs, trimLeft - offset, trimTopPdf, trimLeft - offset - markLen, trimTopPdf)
        // Top-right
        drawLine(cs, trimRight, trimTopPdf + offset, trimRight, trimTopPdf + offset + markLen)
        drawLine(cs, trimRight + offset, trimTopPdf, trimRight + offset + markLen, trimTopPdf)
        // Bottom-left
        drawLine(cs, trimLeft, trimBottomPdf - offset, trimLeft, trimBottomPdf - offset - markLen)
        drawLine(cs, trimLeft - offset, trimBottomPdf, trimLeft - offset - markLen, trimBottomPdf)
        // Bottom-right
        drawLine(cs, trimRight, trimBottomPdf - offset, trimRight, trimBottomPdf - offset - markLen)
        drawLine(cs, trimRight + offset, trimBottomPdf, trimRight + offset + markLen, trimBottomPdf)
        cs.stroke()
        cs.restoreGraphicsState()
    }

    private fun drawBookletSpineFold(
        cs: PDPageContentStream,
        sheetW: Float,
        sheetH: Float,
        effectiveMarginPt: Float
    ) {
        val midX = sheetW / 2f
        val tick = effectiveMarginPt.coerceAtLeast(10f)
        cs.saveGraphicsState()
        setStrokeArgb(cs, 0xFF6366F1.toInt())
        cs.setLineWidth(1f)
        cs.setLineDashPattern(floatArrayOf(4f, 4f), 0f)
        drawLine(cs, midX, sheetH, midX, sheetH - tick)
        drawLine(cs, midX, tick, midX, 0f)
        cs.stroke()
        cs.restoreGraphicsState()
    }

    private fun drawCellCutLinesAndTicks(
        cs: PDPageContentStream,
        cellLeft: Float,
        cellBottomPdf: Float,
        cellW: Float,
        cellH: Float,
        config: SheetConfig
    ) {
        val cellRight = cellLeft + cellW
        val cellTopPdf = cellBottomPdf + cellH
        cs.saveGraphicsState()
        setStrokeArgb(cs, 0xFF475569.toInt())
        cs.setLineWidth(1.25f)
        cs.setLineDashPattern(floatArrayOf(6f, 6f), 0f)
        cs.addRect(cellLeft, cellBottomPdf, cellW, cellH)
        cs.stroke()

        val tickLen = minOf(8f, cellW * 0.08f, cellH * 0.08f).coerceAtLeast(4f)
        setStrokeArgb(cs, 0xFF0F172A.toInt())
        cs.setLineWidth(config.cropMarkWeightPt.coerceAtLeast(1.1f))
        cs.setLineDashPattern(floatArrayOf(), 0f)
        drawLine(cs, cellLeft, cellTopPdf, cellLeft + tickLen, cellTopPdf)
        drawLine(cs, cellLeft, cellTopPdf, cellLeft, cellTopPdf - tickLen)
        drawLine(cs, cellRight, cellTopPdf, cellRight - tickLen, cellTopPdf)
        drawLine(cs, cellRight, cellTopPdf, cellRight, cellTopPdf - tickLen)
        drawLine(cs, cellLeft, cellBottomPdf, cellLeft + tickLen, cellBottomPdf)
        drawLine(cs, cellLeft, cellBottomPdf, cellLeft, cellBottomPdf + tickLen)
        drawLine(cs, cellRight, cellBottomPdf, cellRight - tickLen, cellBottomPdf)
        drawLine(cs, cellRight, cellBottomPdf, cellRight, cellBottomPdf + tickLen)
        cs.stroke()
        cs.restoreGraphicsState()
    }

    private fun drawTileGuideOverlay(
        cs: PDPageContentStream,
        fonts: FontBundle,
        cell: SheetCell,
        drawL: Float,
        drawBPdf: Float,
        drawW: Float,
        drawH: Float
    ) {
        cs.saveGraphicsState()
        setStrokeArgb(cs, 0xFFD97706.toInt())
        cs.setLineWidth(1.2f)
        cs.setLineDashPattern(floatArrayOf(4f, 3f), 0f)
        cs.addRect(drawL, drawBPdf, drawW, drawH)
        cs.stroke()
        cs.restoreGraphicsState()

        val label = "Tile [Col ${cell.tileCol + 1}/${cell.totalTileCols}, Row ${cell.tileRow + 1}/${cell.totalTileRows}] - Alignment / Glue Tab"
        drawAlignedText(
            cs = cs,
            font = fonts.resolveForText(FontRole.BOLD, label),
            fontSize = 8.5f,
            text = label,
            x = drawL + 6f,
            baselineY = drawBPdf + drawH - 14f,
            argb = 0xFFB45309.toInt(),
            align = TextAlign.LEFT
        )
    }

    private fun drawInlineTextEdits(
        cs: PDPageContentStream,
        fonts: FontBundle,
        pageItem: PageItem,
        rectLeft: Float,
        rectBottomPdf: Float,
        rectW: Float,
        rectH: Float
    ) {
        val pad = 1.0f
        for (edit in pageItem.textEdits) {
            val bLeft = rectLeft + edit.normalizedLeft * rectW
            val bRight = rectLeft + edit.normalizedRight * rectW
            // normalizedTop / normalizedBottom are top-down (0 = top, 1 = bottom)
            val bTopPdf = rectBottomPdf + (1f - edit.normalizedTop) * rectH
            val bBottomPdf = rectBottomPdf + (1f - edit.normalizedBottom) * rectH
            val rawBoxW = (bRight - bLeft).coerceAtLeast(6f)
            val rawBoxH = (bTopPdf - bBottomPdf).coerceAtLeast(6f)
            val editRot = normalizeRotationDegrees(edit.rotationDegrees)
            val isQuarter = editRot == 90 || editRot == 270
            val localW = (if (isQuarter) rawBoxH else rawBoxW).coerceAtLeast(10f)
            val localH = (if (isQuarter) rawBoxW else rawBoxH).coerceAtLeast(8f)
            val cx = (bLeft + bRight) * 0.5f
            val cy = (bBottomPdf + bTopPdf) * 0.5f

            cs.saveGraphicsState()
            cs.transform(Matrix.getTranslateInstance(cx, cy))
            if (editRot != 0) {
                // PDF Y-axis points upward, so clockwise visual rotation is negative radians
                cs.transform(Matrix.getRotateInstance(-Math.toRadians(editRot.toDouble()), 0f, 0f))
            }

            val bgArgb = parseHexColor(edit.backgroundColorHex, 0xFFFFFFFF.toInt())
            if ((bgArgb ushr 24) > 0) {
                setFillArgb(cs, bgArgb)
                cs.addRect(-localW * 0.5f - pad, -localH * 0.5f - pad, localW + pad * 2f, localH + pad * 2f)
                cs.fill()
            }

            val fontRole = when {
                edit.isSerif && edit.isBold && edit.isItalic -> FontRole.SERIF_BOLD_ITALIC
                edit.isSerif && edit.isBold -> FontRole.SERIF_BOLD
                edit.isSerif && edit.isItalic -> FontRole.SERIF_ITALIC
                edit.isSerif -> FontRole.SERIF_REGULAR
                edit.isBold && edit.isItalic -> FontRole.BOLD_ITALIC
                edit.isBold -> FontRole.BOLD
                edit.isItalic -> FontRole.ITALIC
                else -> FontRole.REGULAR
            }
            val font = fonts.resolveForText(fontRole, edit.text)

            val safeText = sanitizeForFont(font, edit.text)
            if (safeText.isNotEmpty()) {
                var fontSize = (localH * 0.78f).coerceAtLeast(6f)
                val measured = safeStringWidth(font, safeText, fontSize).coerceAtLeast(1f)
                if (measured > localW) {
                    fontSize = (fontSize * (localW / measured)).coerceAtLeast(5.5f)
                }
                val baselineY = -(fontSize * 0.72f) * 0.5f
                drawAlignedText(
                    cs = cs,
                    font = font,
                    fontSize = fontSize,
                    text = safeText,
                    x = -localW * 0.5f,
                    baselineY = baselineY,
                    argb = parseHexColor(edit.textColorHex, 0xFF000000.toInt()),
                    align = TextAlign.LEFT
                )
            }
            cs.restoreGraphicsState()
        }
    }

    private fun drawOriginalPageBadge(
        cs: PDPageContentStream,
        fonts: FontBundle,
        cell: SheetCell,
        pageItem: PageItem,
        cellLeft: Float,
        cellTopPdf: Float,
        cellW: Float
    ) {
        val prefix = if (cell.isExpandedFullSheet) "[Full] " else if (pageItem.isCropped) "[Crop] " else ""
        val badgeText = "${prefix}P.${pageItem.originalPageIndex + 1}"
        val fontSize = 8.5f.coerceAtMost(cellW * 0.12f).coerceAtLeast(5.5f)
        val badgeFont = fonts.resolveForText(FontRole.BOLD, badgeText)
        val measuredW = safeStringWidth(badgeFont, badgeText, fontSize)
        val badgeW = (measuredW + 8f).coerceAtMost(cellW - 6f)
        val badgeH = 16f
        if (badgeW <= 12f) return

        val bx = cellLeft + 4f
        val by = cellTopPdf - 4f - badgeH
        cs.saveGraphicsState()
        val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = 210f / 255f }
        cs.setGraphicsStateParameters(gs)
        setFillArgb(cs, 0xFF0F172A.toInt())
        cs.addRect(bx, by, badgeW, badgeH)
        cs.fill()
        cs.restoreGraphicsState()

        drawAlignedText(
            cs = cs,
            font = badgeFont,
            fontSize = fontSize,
            text = badgeText,
            x = bx + badgeW / 2f,
            baselineY = by + (badgeH - fontSize * 0.72f) / 2f,
            argb = 0xFFFFFFFF.toInt(),
            align = TextAlign.CENTER
        )
    }

    private fun drawWatermark(
        cs: PDPageContentStream,
        fonts: FontBundle,
        sheetW: Float,
        sheetH: Float,
        effectiveMarginPt: Float,
        config: SheetConfig
    ) {
        val alpha = config.watermarkOpacity.coerceIn(0.05f, 0.85f)
        cs.saveGraphicsState()
        val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = alpha }
        cs.setGraphicsStateParameters(gs)
        val wmFont = fonts.resolveForText(FontRole.BOLD, config.watermarkText)

        when (config.watermarkPosition) {
            WatermarkPosition.DIAGONAL -> {
                val diagonal = hypot(sheetW, sheetH)
                val maxWmW = diagonal * 0.82f
                var wmSize = min(sheetW, sheetH) * 0.11f
                val lines = config.watermarkText.uppercase(Locale.getDefault()).split("\n")
                val maxLineW = lines.maxOfOrNull { safeStringWidth(wmFont, it, wmSize) } ?: 0f
                if (maxLineW > maxWmW && maxLineW > 0f) {
                    wmSize = (wmSize * (maxWmW / maxLineW)).coerceAtLeast(10f)
                }
                val angleRad = atan2(sheetH.toDouble(), sheetW.toDouble())
                cs.transform(Matrix.getTranslateInstance(sheetW / 2f, sheetH / 2f))
                cs.transform(Matrix.getRotateInstance(angleRad, 0f, 0f))
                val lineHeight = wmSize * 1.22f
                val capHeight = wmSize * 0.72f
                var curY = ((lines.size - 1) * lineHeight - capHeight) / 2f
                for (line in lines) {
                    drawAlignedText(
                        cs = cs,
                        font = wmFont,
                        fontSize = wmSize,
                        text = line,
                        x = 0f,
                        baselineY = curY,
                        argb = 0xFF1E293B.toInt(),
                        align = TextAlign.CENTER
                    )
                    curY -= lineHeight
                }
            }
            WatermarkPosition.HEADER -> {
                val maxW = sheetW - 2f * max(16f, effectiveMarginPt)
                var hSize = 12f
                val measured = safeStringWidth(wmFont, config.watermarkText, hSize)
                if (measured > maxW && measured > 0f) {
                    hSize = (hSize * (maxW / measured)).coerceAtLeast(7f)
                }
                drawAlignedText(
                    cs = cs,
                    font = wmFont,
                    fontSize = hSize,
                    text = config.watermarkText,
                    x = sheetW / 2f,
                    baselineY = sheetH - max(12f, effectiveMarginPt / 2f + 4f),
                    argb = 0xFF1E293B.toInt(),
                    align = TextAlign.CENTER
                )
            }
            WatermarkPosition.FOOTER -> {
                val maxW = sheetW - 2f * max(16f, effectiveMarginPt)
                var fSize = 12f
                val measured = safeStringWidth(wmFont, config.watermarkText, fSize)
                if (measured > maxW && measured > 0f) {
                    fSize = (fSize * (maxW / measured)).coerceAtLeast(7f)
                }
                drawAlignedText(
                    cs = cs,
                    font = wmFont,
                    fontSize = fSize,
                    text = config.watermarkText,
                    x = sheetW / 2f,
                    baselineY = max(8f, effectiveMarginPt / 2f),
                    argb = 0xFF1E293B.toInt(),
                    align = TextAlign.CENTER
                )
            }
        }
        cs.restoreGraphicsState()
    }

    private fun drawPrinterSlugAndCmykBar(
        cs: PDPageContentStream,
        fonts: FontBundle,
        sheet: ComposedSheet,
        sheetW: Float,
        sheetH: Float,
        config: SheetConfig,
        dateFormat: SimpleDateFormat
    ) {
        cs.saveGraphicsState()
        setStrokeArgb(cs, 0xFF000000.toInt())
        cs.setLineWidth(0.75f)
        cs.setLineDashPattern(floatArrayOf(), 0f)

        val regR = 5f
        val regOffset = 7f
        fun drawRegTarget(cx: Float, cy: Float) {
            drawCirclePath(cs, cx, cy, regR)
            drawCirclePath(cs, cx, cy, regR * 0.5f)
            drawLine(cs, cx - regR * 1.3f, cy, cx + regR * 1.3f, cy)
            drawLine(cs, cx, cy - regR * 1.3f, cx, cy + regR * 1.3f)
        }
        drawRegTarget(regOffset, sheetH - regOffset)
        drawRegTarget(sheetW - regOffset, sheetH - regOffset)
        drawRegTarget(regOffset, regOffset)
        drawRegTarget(sheetW - regOffset, regOffset)
        cs.stroke()
        cs.restoreGraphicsState()

        val patchW = 9f
        val patchH = 3.5f
        val patchColors = PrepressRenderCommons.CMYK_PATCH_COLORS
        val totalPatchW = patchColors.size * patchW + (patchColors.size - 1).coerceAtLeast(0) * 1.5f
        val patchStartX = (sheetW - totalPatchW) / 2f
        val patchBottomPdf = sheetH - 3f - patchH
        for (i in patchColors.indices) {
            setFillArgb(cs, patchColors[i])
            val bx = patchStartX + i * (patchW + 1.5f)
            cs.addRect(bx, patchBottomPdf, patchW, patchH)
            cs.fill()
        }

        val dateStr = dateFormat.format(Date())
        val metaInfo = "Sheet ${sheet.sheetIndex + 1}/${sheet.totalSheets} | ${config.layoutMode.label} (${config.impositionOrder.label}) | ${config.paperSize.label.substringBefore(" ")} | $dateStr"
        val footerText = "Sheet ${sheet.sheetIndex + 1} of ${sheet.totalSheets}"
        val slugFont = fonts.resolveForText(FontRole.REGULAR, "${config.documentTitle} | $metaInfo")
        val footerW = if (config.showSheetPageNumbers) safeStringWidth(slugFont, footerText, 8.5f) + 16f else 0f
        val maxSlugW = (sheetW - 32f - footerW).coerceAtLeast(80f)

        var slugFontSize = 6f
        var displaySlug = "${config.documentTitle} | $metaInfo"
        if (safeStringWidth(slugFont, displaySlug, slugFontSize) > maxSlugW) {
            slugFontSize = 5f
            if (safeStringWidth(slugFont, displaySlug, slugFontSize) > maxSlugW) {
                var docTitle = config.documentTitle
                while (docTitle.length > 3 && safeStringWidth(slugFont, "$docTitle... | $metaInfo", slugFontSize) > maxSlugW) {
                    docTitle = docTitle.dropLast(2)
                }
                displaySlug = "$docTitle... | $metaInfo"
            }
        }
        drawAlignedText(
            cs = cs,
            font = slugFont,
            fontSize = slugFontSize,
            text = displaySlug,
            x = 16f,
            baselineY = 8f,
            argb = 0xFF475569.toInt(),
            align = TextAlign.LEFT
        )
    }

    private fun drawVectorQrStamp(
        cs: PDPageContentStream,
        fonts: FontBundle,
        payload: String,
        rightX: Float,
        bottomPdfY: Float,
        sizePt: Float
    ) {
        val matrix = PrepressRenderCommons.buildQrMatrix(payload) ?: return
        val gridCount = PrepressRenderCommons.QR_GRID_COUNT
        val moduleSize = sizePt / gridCount.toFloat()
        val leftX = rightX - sizePt
        val topPdfY = bottomPdfY + sizePt
        val pad = 2.5f

        setFillArgb(cs, 0xFFFFFFFF.toInt())
        cs.addRect(leftX - pad, bottomPdfY - pad - 7f, sizePt + pad * 2f, sizePt + pad * 2f + 7f)
        cs.fill()

        setStrokeArgb(cs, 0xFF0F172A.toInt())
        cs.setLineWidth(0.8f)
        cs.addRect(leftX - pad, bottomPdfY - pad - 7f, sizePt + pad * 2f, sizePt + pad * 2f + 7f)
        cs.stroke()

        setFillArgb(cs, 0xFF0F172A.toInt())
        for (r in 0 until gridCount) {
            val row = matrix[r]
            val my = topPdfY - (r + 1) * moduleSize
            for (c in 0 until gridCount) {
                if (row[c]) {
                    val mx = leftX + c * moduleSize
                    cs.addRect(mx, my, moduleSize, moduleSize)
                }
            }
        }
        cs.fill()

        val shortLabel = if (payload.length > 12) payload.take(11) + "..." else payload
        drawAlignedText(
            cs = cs,
            font = fonts.resolveForText(FontRole.BOLD, shortLabel),
            fontSize = 4.8f,
            text = shortLabel,
            x = leftX + sizePt / 2f,
            baselineY = bottomPdfY - 5.5f,
            argb = 0xFF1E293B.toInt(),
            align = TextAlign.CENTER
        )
    }

    private fun drawVectorSignatureStamp(
        cs: PDPageContentStream,
        fonts: FontBundle,
        signatureText: String,
        leftX: Float,
        bottomPdfY: Float
    ) {
        val stampW = 96f
        val stampH = 24f

        cs.saveGraphicsState()
        val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = 235f / 255f }
        cs.setGraphicsStateParameters(gs)
        setFillArgb(cs, 0xFFFFFFFF.toInt())
        cs.addRect(leftX, bottomPdfY, stampW, stampH)
        cs.fill()
        cs.restoreGraphicsState()

        setStrokeArgb(cs, 0xFF0369A1.toInt())
        cs.setLineWidth(1f)
        cs.addRect(leftX, bottomPdfY, stampW, stampH)
        cs.stroke()

        val sigHeader = "APPROVED / SIGNED BY:"
        drawAlignedText(
            cs = cs,
            font = fonts.resolveForText(FontRole.BOLD, sigHeader),
            fontSize = 5.2f,
            text = sigHeader,
            x = leftX + 4f,
            baselineY = bottomPdfY + stampH - 7.5f,
            argb = 0xFF0369A1.toInt(),
            align = TextAlign.LEFT
        )
        val displaySig = if (signatureText.length > 18) signatureText.take(17) + "..." else signatureText
        drawAlignedText(
            cs = cs,
            font = fonts.resolveForText(FontRole.SERIF_BOLD_ITALIC, displaySig),
            fontSize = 8.5f,
            text = displaySig,
            x = leftX + 4f,
            baselineY = bottomPdfY + 5.5f,
            argb = 0xFF0F172A.toInt(),
            align = TextAlign.LEFT
        )
    }

    // =========================================================================
    // METADATA, SECURITY & LOW-LEVEL DRAWING HELPERS
    // =========================================================================

    private fun applyMetadataAndSecurityInMemory(doc: PDDocument, config: SheetConfig) {
        PrepressRenderCommons.applyPdfMetadataAndSecurity(
            doc = doc,
            config = config,
            producerName = "ImposePrint Vector PDF Engine"
        )
    }

    private enum class TextAlign { LEFT, CENTER, RIGHT }

    private fun drawAlignedText(
        cs: PDPageContentStream,
        font: PDFont?,
        fontSize: Float,
        text: String,
        x: Float,
        baselineY: Float,
        argb: Int,
        align: TextAlign
    ) {
        if (font == null) return
        val safe = sanitizeForFont(font, text)
        if (safe.isEmpty()) return
        val width = safeStringWidth(font, safe, fontSize)
        val drawX = when (align) {
            TextAlign.LEFT -> x
            TextAlign.CENTER -> x - width / 2f
            TextAlign.RIGHT -> x - width
        }
        var inText = false
        try {
            setFillArgb(cs, argb)
            cs.beginText()
            inText = true
            cs.setFont(font, fontSize)
            cs.newLineAtOffset(drawX, baselineY)
            cs.showText(safe)
            cs.endText()
            inText = false
        } catch (_: Throwable) {
            if (inText) {
                runCatching { cs.endText() }.onFailure { com.example.util.AppLogger.d("VectorPdfWriter", "Operation failed", it) }
                inText = false
            }
            // Fallback to ASCII-only Helvetica if a font lacks a specific glyph
            val ascii = toWinAnsiSafe(safe)
            if (ascii.isNotEmpty()) {
                try {
                    val fbFont = PDType1Font.HELVETICA
                    val fallbackWidth = safeStringWidth(fbFont, ascii, fontSize)
                    val fbX = when (align) {
                        TextAlign.LEFT -> x
                        TextAlign.CENTER -> x - fallbackWidth / 2f
                        TextAlign.RIGHT -> x - fallbackWidth
                    }
                    setFillArgb(cs, argb)
                    cs.beginText()
                    inText = true
                    cs.setFont(fbFont, fontSize)
                    cs.newLineAtOffset(fbX, baselineY)
                    cs.showText(ascii)
                    cs.endText()
                    inText = false
                } catch (_: Throwable) {
                    if (inText) {
                        runCatching { cs.endText() }.onFailure { com.example.util.AppLogger.d("VectorPdfWriter", "Operation failed", it) }
                    }
                }
            }
        }
    }

    private fun sanitizeForFont(font: PDFont?, text: String): String {
        val cleaned = text
            .replace("\r", " ")
            .replace("\n", " ")
            .replace("\t", " ")
            .replace("…", "...")
            .replace("•", "-")
            .replace("✂", "[Crop]")
            .replace("⛶", "[Full]")
        if (cleaned.isEmpty()) return ""
        if (font == null) return cleaned
        return try {
            // Verify font can encode the whole string
            font.encode(cleaned)
            cleaned
        } catch (_: Throwable) {
            val sb = StringBuilder(cleaned.length)
            for (ch in cleaned) {
                val s = ch.toString()
                try {
                    font.encode(s)
                    sb.append(ch)
                } catch (_: Throwable) {
                    if (ch.code in 32..126) sb.append(ch) else sb.append(' ')
                }
            }
            sb.toString().trim()
        }
    }

    private fun toWinAnsiSafe(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch.code in 32..126) sb.append(ch) else sb.append(' ')
        }
        return sb.toString().trim()
    }

    private fun safeStringWidth(font: PDFont?, text: String, fontSize: Float): Float {
        if (text.isEmpty()) return 0f
        if (font == null) return text.length * fontSize * 0.52f
        return try {
            (font.getStringWidth(sanitizeForFont(font, text)) / 1000f) * fontSize
        } catch (_: Throwable) {
            text.length * fontSize * 0.52f
        }
    }

    private fun drawLine(cs: PDPageContentStream, x1: Float, y1: Float, x2: Float, y2: Float) {
        cs.moveTo(x1, y1)
        cs.lineTo(x2, y2)
    }

    private fun drawCirclePath(cs: PDPageContentStream, cx: Float, cy: Float, r: Float) {
        val k = 0.55228475f * r
        cs.moveTo(cx + r, cy)
        cs.curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
        cs.curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
        cs.curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
        cs.curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
        cs.closePath()
    }

    private fun setFillArgb(cs: PDPageContentStream, argb: Int) {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        cs.setNonStrokingColor(r, g, b)
    }

    private fun setStrokeArgb(cs: PDPageContentStream, argb: Int) {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        cs.setStrokingColor(r, g, b)
    }

    private fun parseHexColor(hex: String, fallback: Int): Int {
        return try {
            val cleaned = hex.trim().removePrefix("#")
            when (cleaned.length) {
                6 -> (0xFF000000.toInt() or cleaned.toInt(16))
                8 -> cleaned.toLong(16).toInt()
                else -> fallback
            }
        } catch (_: Throwable) {
            fallback
        }
    }
}
