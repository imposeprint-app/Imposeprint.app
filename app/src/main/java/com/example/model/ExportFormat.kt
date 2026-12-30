package com.example.model

import androidx.compose.runtime.Immutable

/**
 * Top-level export format categories grouping every output format clearly without clutter.
 */
enum class ExportFormatCategory(
    val shortLabel: String,
    val subtitle: String
) {
    PDF("PDF", "Print-ready vector document"),
    IMAGE("Images", "JPG, PNG, WebP, BMP & TIFF"),
    OFFICE("Office", "DOCX, Slide Deck (PPTX) & Rich Text"),
    WEB_TEXT("Web & Text", "HTML, Markdown, Text & JSON")
}

/**
 * Which sheets from the filtered set should be included in the exported file.
 */
enum class SheetSelectionMode(
    val shortLabel: String,
    val description: String
) {
    ALL_SHEETS("All Sheets", "Export every sheet in the active pass"),
    CURRENT_SHEET("Current Sheet", "Export only the sheet currently shown in preview"),
    CUSTOM_RANGE("Custom Range", "Pick specific sheet numbers like 1-3, 5, 8")
}

/**
 * Color processing pipeline applied when rasterizing sheets to image formats.
 */
enum class ExportImageColorMode(
    val shortLabel: String,
    val description: String
) {
    ORIGINAL("Original", "Full 24-bit color matching your document"),
    GRAYSCALE("Grayscale", "Clean monochrome luminance for handouts & smaller files"),
    HIGH_CONTRAST_BW("Crisp B&W", "Boosted text contrast ideal for scanned notes & forms")
}

/**
 * Slide aspect ratio for PowerPoint / Google Slides (.pptx) exports.
 */
enum class PptxSlideAspect(
    val shortLabel: String,
    val displayName: String,
    val widthEmu: Long,
    val heightEmu: Long
) {
    WIDESCREEN_16_9("16:9 Wide", "16:9 Widescreen", 12192000L, 6858000L),
    CLASSIC_4_3("4:3 Classic", "4:3 Classic", 9144000L, 6858000L),
    MATCH_SHEET("Match Sheet", "Match Sheet Aspect", 0L, 0L)
}

/**
 * Appearance theme embedded into standalone HTML web document exports.
 */
enum class HtmlExportTheme(
    val shortLabel: String,
    val description: String
) {
    AUTO("Auto Theme", "Adapts automatically to browser light or dark mode"),
    PAPER_LIGHT("Light Paper", "Clean white editorial sheet with print stylesheet"),
    STUDIO_DARK("Dark Reader", "Low-glare dark theme for screen reading")
}

/**
 * Supported export formats for saving and sharing composed documents/sheets.
 */
enum class ExportFormat(
    val shortLabel: String,
    val displayName: String,
    val extension: String,
    val mimeType: String,
    val description: String,
    val isImageFormat: Boolean = false,
    val supportsQualityControl: Boolean = false,
    val isLosslessImage: Boolean = false
) {
    PDF(
        shortLabel = "PDF",
        displayName = "PDF Document",
        extension = "pdf",
        mimeType = "application/pdf",
        description = "Native vector print-ready document with optional security & marks"
    ),
    JPG(
        shortLabel = "JPG",
        displayName = "JPEG Image",
        extension = "jpg",
        mimeType = "image/jpeg",
        description = "Compact universal image for quick sharing & chat",
        isImageFormat = true,
        supportsQualityControl = true
    ),
    PNG(
        shortLabel = "PNG",
        displayName = "PNG Image",
        extension = "png",
        mimeType = "image/png",
        description = "Lossless crisp text, diagrams & sharp UI lines",
        isImageFormat = true,
        supportsQualityControl = true,
        isLosslessImage = true
    ),
    WEBP(
        shortLabel = "WebP",
        displayName = "WebP Image",
        extension = "webp",
        mimeType = "image/webp",
        description = "Modern ultra-compact image (lossless at 100%)",
        isImageFormat = true,
        supportsQualityControl = true
    ),
    BMP(
        shortLabel = "BMP",
        displayName = "BMP Bitmap",
        extension = "bmp",
        mimeType = "image/bmp",
        description = "Uncompressed 24-bit lossless bitmap for raw pipelines",
        isImageFormat = true,
        supportsQualityControl = true,
        isLosslessImage = true
    ),
    TIFF(
        shortLabel = "TIFF",
        displayName = "TIFF Print Image",
        extension = "tif",
        mimeType = "image/tiff",
        description = "Print-shop lossless 24-bit RGB with embedded DPI tags",
        isImageFormat = true,
        supportsQualityControl = true,
        isLosslessImage = true
    ),
    DOCX(
        shortLabel = "DOCX",
        displayName = "DOCX Document",
        extension = "docx",
        mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        description = "Editable OOXML document (.docx) with headings, media & comments",
        supportsQualityControl = true
    ),
    PPTX(
        shortLabel = "PPTX",
        displayName = "Slide Deck (PPTX)",
        extension = "pptx",
        mimeType = "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        description = "Editable presentation deck (.pptx) with speaker notes",
        supportsQualityControl = true
    ),
    RTF(
        shortLabel = "RTF",
        displayName = "Rich Text Document",
        extension = "rtf",
        mimeType = "application/rtf",
        description = "Universal formatted document compatible with desktop & mobile suites"
    ),
    HTML(
        shortLabel = "HTML",
        displayName = "Interactive Web Page",
        extension = "html",
        mimeType = "text/html",
        description = "Self-contained web & print document with embedded visuals & notes",
        supportsQualityControl = true
    ),
    MARKDOWN(
        shortLabel = "MD",
        displayName = "Markdown Document",
        extension = "md",
        mimeType = "text/markdown",
        description = "Clean headings, bullets & notes for Notion, Obsidian & GitHub"
    ),
    TXT(
        shortLabel = "TXT",
        displayName = "Plain Text",
        extension = "txt",
        mimeType = "text/plain",
        description = "Extracted document text, edits & optional OCR diagnostics"
    ),
    JSON(
        shortLabel = "JSON",
        displayName = "Structured Data",
        extension = "json",
        mimeType = "application/json",
        description = "Machine-readable page text, comments, notes & layout metadata"
    );

    val category: ExportFormatCategory
        get() = when {
            isImageFormat -> ExportFormatCategory.IMAGE
            this == PDF -> ExportFormatCategory.PDF
            this == DOCX || this == PPTX || this == RTF -> ExportFormatCategory.OFFICE
            else -> ExportFormatCategory.WEB_TEXT
        }

    val isOfficeFormat: Boolean
        get() = this == DOCX || this == PPTX || this == RTF

    val isWebOrTextFormat: Boolean
        get() = this == HTML || this == MARKDOWN || this == TXT || this == JSON

    /**
     * Resolves the actual output extension when exporting [sheetCount] sheets.
     * For image formats exported through a single-file SAF destination with multiple sheets,
     * sheets are bundled cleanly into a `.zip` archive unless single-sheet export is selected.
     */
    fun resolveOutputExtension(sheetCount: Int, singleSheetOnly: Boolean): String {
        return if (isImageFormat && !singleSheetOnly && sheetCount > 1) {
            "zip"
        } else {
            extension
        }
    }

    /**
     * Resolves the MIME type for a single-file SAF/Share export of [sheetCount] sheets.
     */
    fun resolveOutputMimeType(sheetCount: Int, singleSheetOnly: Boolean): String {
        return if (isImageFormat && !singleSheetOnly && sheetCount > 1) {
            "application/zip"
        } else {
            mimeType
        }
    }

    companion object {
        val IMAGE_FORMATS: List<ExportFormat> = listOf(JPG, PNG, WEBP, BMP, TIFF)
        val OFFICE_FORMATS: List<ExportFormat> = listOf(DOCX, PPTX, RTF)
        val WEB_TEXT_FORMATS: List<ExportFormat> = listOf(HTML, MARKDOWN, TXT, JSON)

        fun fromFileName(fileName: String): ExportFormat {
            val lower = fileName.lowercase()
            return when {
                lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> JPG
                lower.endsWith(".png") -> PNG
                lower.endsWith(".webp") -> WEBP
                lower.endsWith(".bmp") -> BMP
                lower.endsWith(".tif") || lower.endsWith(".tiff") -> TIFF
                lower.endsWith(".docx") -> DOCX
                lower.endsWith(".pptx") -> PPTX
                lower.endsWith(".rtf") -> RTF
                lower.endsWith(".html") || lower.endsWith(".htm") -> HTML
                lower.endsWith(".md") || lower.endsWith(".markdown") -> MARKDOWN
                lower.endsWith(".json") -> JSON
                lower.endsWith(".txt") -> TXT
                else -> PDF
            }
        }

        fun getMimeTypeForFileName(fileName: String): String {
            val lower = fileName.lowercase()
            return when {
                lower.endsWith(".pdf") -> "application/pdf"
                lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
                lower.endsWith(".png") -> "image/png"
                lower.endsWith(".webp") -> "image/webp"
                lower.endsWith(".bmp") -> "image/bmp"
                lower.endsWith(".tif") || lower.endsWith(".tiff") -> "image/tiff"
                lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                lower.endsWith(".doc") -> "application/msword"
                lower.endsWith(".pptx") -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                lower.endsWith(".ppt") -> "application/vnd.ms-powerpoint"
                lower.endsWith(".rtf") -> "application/rtf"
                lower.endsWith(".xlsx") -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                lower.endsWith(".html") || lower.endsWith(".htm") -> "text/html"
                lower.endsWith(".md") || lower.endsWith(".markdown") -> "text/markdown"
                lower.endsWith(".json") -> "application/json"
                lower.endsWith(".txt") -> "text/plain"
                lower.endsWith(".zip") -> "application/zip"
                else -> "application/octet-stream"
            }
        }

        fun stripKnownExtension(name: String): String {
            val trimmed = name.trim()
            val dotIdx = trimmed.lastIndexOf('.')
            if (dotIdx <= 0) return trimmed
            val ext = trimmed.substring(dotIdx + 1).lowercase()
            val known = setOf(
                "pdf", "jpg", "jpeg", "png", "webp", "bmp", "tif", "tiff", "gif", "heic", "heif",
                "docx", "doc", "pptx", "ppt", "xlsx", "xls", "odt", "odp", "ods",
                "rtf", "txt", "md", "markdown", "csv", "tsv", "html", "htm", "xml", "json", "zip"
            )
            return if (ext in known) trimmed.substring(0, dotIdx) else trimmed
        }
    }
}

/**
 * Clear PDF optimization profiles.
 * All profiles preserve 100% native vector PDF code for PDF-backed & Office-imported pages;
 * they govern how camera scans and gallery photos are compressed and downsampled.
 */
enum class PdfOptimizationPreset(
    val shortLabel: String,
    val displayName: String,
    val subtitle: String,
    val targetDpi: Float,
    val maxLongEdgePx: Int,
    val photoJpegQuality: Float,
    val allowDirectJpegPassthrough: Boolean,
    val preferCrispGrayscaleForTextScans: Boolean,
    val forceLosslessAllRaster: Boolean
) {
    FEATHERLIGHT_CLEAR(
        shortLabel = "Compact",
        displayName = "Compact & Sharp (Recommended)",
        subtitle = "100% native vector text • Smart photo & scan compression (70–90% smaller)",
        targetDpi = 210f,
        maxLongEdgePx = 2600,
        photoJpegQuality = 0.88f,
        allowDirectJpegPassthrough = true,
        preferCrispGrayscaleForTextScans = true,
        forceLosslessAllRaster = false
    ),
    PRINT_MASTER(
        shortLabel = "Print 300 DPI",
        displayName = "Print Master (300 DPI)",
        subtitle = "100% native vector text • Crisp 300 DPI print photos & sharp diagrams",
        targetDpi = 300f,
        maxLongEdgePx = 3800,
        photoJpegQuality = 0.94f,
        allowDirectJpegPassthrough = true,
        preferCrispGrayscaleForTextScans = false,
        forceLosslessAllRaster = false
    ),
    ARCHIVAL_LOSSLESS(
        shortLabel = "Archival",
        displayName = "Archival Lossless",
        subtitle = "100% native vector text • Uncompressed lossless Flate for every photo",
        targetDpi = 360f,
        maxLongEdgePx = 4800,
        photoJpegQuality = 0.98f,
        allowDirectJpegPassthrough = false,
        preferCrispGrayscaleForTextScans = false,
        forceLosslessAllRaster = true
    );
}

/**
 * Transparent pre-export summary indicating whether a PDF export stays 100% native vector code
 * and providing an approximate output file size estimate.
 */
@Immutable
data class ExportIntegritySummary(
    val vectorPageCount: Int,
    val rasterPageCount: Int,
    val isPureVectorPdf: Boolean,
    val usesDirectPageCloneFastPath: Boolean,
    val estimatedBytes: Long
) {
    fun formatEstimatedSize(): String {
        val bytes = estimatedBytes.coerceAtLeast(1024L)
        return when {
            bytes < 1024L * 1024L -> "${((bytes + 512L) / 1024L).coerceAtLeast(1L)} KB"
            else -> String.format(java.util.Locale.US, "%.1f MB", bytes.toDouble() / (1024.0 * 1024.0))
        }
    }
}

/**
 * Export strategy for Microsoft Word / Google Docs (.docx) and Microsoft PowerPoint / Google Slides (.pptx).
 * Defaults to [SMART_HYBRID] so digital documents stay ultra-lightweight, editable native OOXML code
 * while scanned/image-only pages gracefully retain crisp embedded photos.
 */
enum class OfficeExportMode(
    val shortLabel: String,
    val displayName: String,
    val subtitle: String
) {
    SMART_HYBRID(
        shortLabel = "Editable + Media",
        displayName = "Editable Text + Images",
        subtitle = "Native editable headings, text & embedded photos (auto-captures scans)"
    ),
    PURE_EDITABLE_TEXT(
        shortLabel = "Text Only",
        displayName = "Pure Editable Text",
        subtitle = "Ultra-lightweight editable text, headings, bullets & notes without heavy images"
    ),
    VISUAL_SNAPSHOT(
        shortLabel = "Exact Layout",
        displayName = "Exact Visual Snapshot",
        subtitle = "Preserves exact imposed sheet appearance as crisp high-DPI embedded pages"
    );
}

/**
 * Transparent pre-export summary for DOCX / PPTX exports showing native editable text coverage,
 * comments/speaker notes count, and estimated output file size.
 */
@Immutable
data class OfficeExportIntegritySummary(
    val editableTextPageCount: Int,
    val imageOnlyPageCount: Int,
    val commentCount: Int,
    val speakerNoteCount: Int,
    val estimatedBytes: Long,
    val mode: OfficeExportMode
) {
    fun formatEstimatedSize(): String {
        val bytes = estimatedBytes.coerceAtLeast(1024L)
        return when {
            bytes < 1024L * 1024L -> "${((bytes + 512L) / 1024L).coerceAtLeast(1L)} KB"
            else -> String.format(java.util.Locale.US, "%.1f MB", bytes.toDouble() / (1024.0 * 1024.0))
        }
    }
}

/**
 * Encapsulates user-selected export format, scope, and format-specific rendering options.
 */
@Immutable
data class ExportOptions(
    val format: ExportFormat = ExportFormat.PDF,
    val imageQuality: Int = 92,           // 30..100 controlling both compression and resolution
    val imageDpiScale: Float = computeDpiScaleForQuality(92), // 1.5f (~108 DPI) .. 4.2f (~302 DPI)
    val singleSheetOnly: Boolean = false, // Export only the currently previewed sheet
    val selectedSheetIndex: Int = 0,
    val highResolutionPdf: Boolean = true, // Native vector + high-DPI bitmap scaling for PDFs
    val pdfOptimizationPreset: PdfOptimizationPreset = PdfOptimizationPreset.FEATHERLIGHT_CLEAR,
    val officeExportMode: OfficeExportMode = OfficeExportMode.SMART_HYBRID,
    val sheetSelectionMode: SheetSelectionMode = if (singleSheetOnly) SheetSelectionMode.CURRENT_SHEET else SheetSelectionMode.ALL_SHEETS,
    val sheetRangeSpec: String = "",
    val imageColorMode: ExportImageColorMode = ExportImageColorMode.ORIGINAL,
    val pptxSlideAspect: PptxSlideAspect = PptxSlideAspect.WIDESCREEN_16_9,
    val includeComments: Boolean = true,
    val includeSpeakerNotes: Boolean = true,
    val insertPageBreaks: Boolean = true,
    val htmlTheme: HtmlExportTheme = HtmlExportTheme.AUTO,
    val embedHtmlVisuals: Boolean = true,
    val includePageHeaders: Boolean = true,
    val includeOcrDiagnostics: Boolean = false,
    val appendDateStamp: Boolean = false
) {
    /**
     * Effective sheet selection mode keeping legacy [singleSheetOnly] callers synchronized.
     */
    val effectiveSheetSelectionMode: SheetSelectionMode
        get() = when {
            sheetSelectionMode != SheetSelectionMode.ALL_SHEETS -> sheetSelectionMode
            singleSheetOnly -> SheetSelectionMode.CURRENT_SHEET
            else -> SheetSelectionMode.ALL_SHEETS
        }

    companion object {
        const val MIN_QUALITY = 30
        const val MAX_QUALITY = 100
        const val PDF_HIGH_RES_DPI = 360f
        const val PDF_STANDARD_DPI = 220f
        const val PDF_HIGH_RES_MAX_LONG_EDGE_PX = 4800
        const val PDF_STANDARD_MAX_LONG_EDGE_PX = 2400

        /**
         * Parses a human-friendly 1-based sheet range string such as `"1-3, 5, 8-10"` into
         * ordered, deduplicated 0-based indices within `0 until totalSheets`.
         * Returns an empty list if [spec] is blank or contains no valid sheet numbers.
         */
        fun parseSheetRange(spec: String, totalSheets: Int): List<Int> {
            if (totalSheets <= 0 || spec.isBlank()) return emptyList()
            val result = LinkedHashSet<Int>()
            val tokens = spec.split(',', ';', ' ')
            for (rawToken in tokens) {
                val token = rawToken.trim()
                if (token.isEmpty()) continue
                val dashIdx = token.indexOf('-')
                if (dashIdx > 0 && dashIdx < token.lastIndex) {
                    val startNum = token.substring(0, dashIdx).trim().toIntOrNull() ?: continue
                    val endNum = token.substring(dashIdx + 1).trim().toIntOrNull() ?: continue
                    val step = if (startNum <= endNum) 1 else -1
                    var cur = startNum
                    while (true) {
                        if (cur in 1..totalSheets) {
                            result.add(cur - 1)
                        }
                        if (cur == endNum) break
                        cur += step
                    }
                } else {
                    val num = token.toIntOrNull() ?: continue
                    if (num in 1..totalSheets) {
                        result.add(num - 1)
                    }
                }
            }
            return result.toList()
        }

        /**
         * Maps the user quality percentage (30..100) smoothly onto a print-ready rendering DPI scale
         * so adjusting the quality slider genuinely affects both output sharpness and file size.
         */
        fun computeDpiScaleForQuality(quality: Int): Float {
            val q = quality.coerceIn(MIN_QUALITY, MAX_QUALITY)
            val fraction = (q - MIN_QUALITY).toFloat() / (MAX_QUALITY - MIN_QUALITY).toFloat()
            return 1.5f + fraction * 2.7f // 1.5f (~108 DPI) at 30% -> 4.2f (~302 DPI) at 100%
        }

        /**
         * Computes the approximate output DPI corresponding to [quality].
         */
        fun computeTargetDpi(quality: Int): Int {
            return (computeDpiScaleForQuality(quality) * 72f).toInt()
        }

        /**
         * Returns the target rasterization DPI for PDF cells that require pixel rendering
         * (non-PDF scans/photos, CMYK proof, or poster tiling fallbacks).
         */
        fun computePdfRasterDpi(highResolutionPdf: Boolean): Float {
            return if (highResolutionPdf) PDF_HIGH_RES_DPI else PDF_STANDARD_DPI
        }

        /**
         * Returns the safe maximum long-edge pixel cap for embedded PDF cell bitmaps.
         */
        fun computePdfMaxLongEdgePx(highResolutionPdf: Boolean): Int {
            return if (highResolutionPdf) PDF_HIGH_RES_MAX_LONG_EDGE_PX else PDF_STANDARD_MAX_LONG_EDGE_PX
        }

        /**
         * Returns the native bitmap pixel multiplier relative to 72pt PDF coordinates
         * (e.g., 5.0x = 360 DPI in High-Resolution Mode vs ~3.06x = 220 DPI in Compact Mode).
         */
        fun computePdfNativeBitmapScale(highResolutionPdf: Boolean): Float {
            return computePdfRasterDpi(highResolutionPdf) / 72f
        }

        /**
         * Pure JVM-testable estimator showing how many pages stay pure native PDF vector code vs.
         * smart-compressed raster images, and estimating output size across optimization presets.
         */
        fun estimatePdfExportIntegrity(
            sheets: List<ComposedSheet>,
            config: SheetConfig,
            preset: PdfOptimizationPreset = PdfOptimizationPreset.FEATHERLIGHT_CLEAR
        ): ExportIntegritySummary {
            val seenPageIds = hashSetOf<String>()
            var vectorPages = 0
            var rasterPages = 0
            var totalUniqueVectorSourceBytes = 0L
            val seenSourcePaths = hashSetOf<String>()

            for (sheet in sheets) {
                for (cell in sheet.cells) {
                    val page = cell.pageItem ?: continue
                    if (page.isBlank) continue
                    if (!seenPageIds.add(page.id)) continue
                    val pdfPath = page.pdfFilePath
                    if (!pdfPath.isNullOrBlank() && !config.cmykSimulationMode) {
                        vectorPages++
                        if (seenSourcePaths.add(pdfPath)) {
                            val fileLen = runCatching { java.io.File(pdfPath).length() }.onFailure { com.example.util.AppLogger.d("ExportFormat", "Operation failed", it) }.getOrDefault(0L)
                            if (fileLen > 0L) {
                                totalUniqueVectorSourceBytes += fileLen
                            }
                        }
                    } else {
                        rasterPages++
                    }
                }
            }

            val isPureVector = vectorPages > 0 && rasterPages == 0
            val directCloneEligible = isPureVector &&
                config.layoutMode == LayoutMode.ONE_IN_ONE &&
                config.impositionOrder == ImpositionOrder.SEQUENTIAL &&
                !config.isEcoMode &&
                !config.cmykSimulationMode &&
                !config.drawMargins &&
                !config.showCutLines &&
                !config.showSheetPageNumbers &&
                !config.showOriginalBadge &&
                !config.showPrinterSlug &&
                !config.showBatesNumbering &&
                config.paginationStyle == PaginationStyle.NONE &&
                config.watermarkText.isBlank() &&
                config.qrStampText.isBlank() &&
                config.signatureStampText.isBlank() &&
                config.cellTransforms.isEmpty()

            val vectorBytesEstimate = if (totalUniqueVectorSourceBytes > 0L) {
                (totalUniqueVectorSourceBytes * 0.92).toLong().coerceAtLeast(vectorPages * 18L * 1024L)
            } else {
                vectorPages * 32L * 1024L
            }
            val perRasterPageBytes = when (preset) {
                PdfOptimizationPreset.FEATHERLIGHT_CLEAR -> 165L * 1024L
                PdfOptimizationPreset.PRINT_MASTER -> 480L * 1024L
                PdfOptimizationPreset.ARCHIVAL_LOSSLESS -> 2_200L * 1024L
            }
            val estimated = (12L * 1024L) + vectorBytesEstimate + (rasterPages * perRasterPageBytes)

            return ExportIntegritySummary(
                vectorPageCount = vectorPages,
                rasterPageCount = rasterPages,
                isPureVectorPdf = isPureVector,
                usesDirectPageCloneFastPath = directCloneEligible,
                estimatedBytes = estimated
            )
        }

        /**
         * Pure JVM-testable estimator for native OOXML Word (.docx), PowerPoint (.pptx), and RTF exports.
         * Shows how many pages emit pure editable code vs. visual image fallbacks, along with
         * comment & speaker-note counts and approximate output size.
         */
        fun estimateOfficeExportIntegrity(
            sheets: List<ComposedSheet>,
            format: ExportFormat,
            mode: OfficeExportMode = OfficeExportMode.SMART_HYBRID
        ): OfficeExportIntegritySummary {
            val seenPageIds = hashSetOf<String>()
            var editableTextPages = 0
            var imageOnlyPages = 0
            var commentCount = 0
            var speakerNoteCount = 0

            for (sheet in sheets) {
                for (cell in sheet.cells) {
                    val page = cell.pageItem ?: continue
                    if (page.isBlank) continue
                    if (!seenPageIds.add(page.id)) continue
                    val hasDigitalTextSource = !page.pdfFilePath.isNullOrBlank() || page.textEdits.isNotEmpty()
                    if (hasDigitalTextSource) {
                        editableTextPages++
                    } else {
                        imageOnlyPages++
                    }
                    commentCount += page.comments.size
                    if (page.speakerNotes.isNotBlank()) {
                        speakerNoteCount++
                    }
                }
            }

            val baseOverhead = when (format) {
                ExportFormat.PPTX -> 26L * 1024L
                ExportFormat.RTF -> 4L * 1024L
                else -> 14L * 1024L
            }
            val effectiveMode = if (format == ExportFormat.RTF) OfficeExportMode.PURE_EDITABLE_TEXT else mode
            val estimatedBytes = when (effectiveMode) {
                OfficeExportMode.PURE_EDITABLE_TEXT -> {
                    val totalPages = (editableTextPages + imageOnlyPages).coerceAtLeast(1)
                    baseOverhead + totalPages * 6L * 1024L + commentCount * 512L + speakerNoteCount * 1024L
                }
                OfficeExportMode.SMART_HYBRID -> {
                    baseOverhead +
                        editableTextPages * 18L * 1024L +
                        imageOnlyPages * 175L * 1024L +
                        commentCount * 512L +
                        speakerNoteCount * 1024L
                }
                OfficeExportMode.VISUAL_SNAPSHOT -> {
                    val sheetCount = sheets.size.coerceAtLeast(1)
                    baseOverhead + sheetCount * 440L * 1024L
                }
            }

            return OfficeExportIntegritySummary(
                editableTextPageCount = editableTextPages,
                imageOnlyPageCount = imageOnlyPages,
                commentCount = commentCount,
                speakerNoteCount = speakerNoteCount,
                estimatedBytes = estimatedBytes,
                mode = effectiveMode
            )
        }

        fun forQuality(
            format: ExportFormat,
            quality: Int,
            singleSheetOnly: Boolean = false,
            selectedSheetIndex: Int = 0,
            highResolutionPdf: Boolean = true,
            pdfOptimizationPreset: PdfOptimizationPreset = PdfOptimizationPreset.FEATHERLIGHT_CLEAR,
            officeExportMode: OfficeExportMode = OfficeExportMode.SMART_HYBRID,
            sheetSelectionMode: SheetSelectionMode = if (singleSheetOnly) SheetSelectionMode.CURRENT_SHEET else SheetSelectionMode.ALL_SHEETS,
            sheetRangeSpec: String = "",
            imageColorMode: ExportImageColorMode = ExportImageColorMode.ORIGINAL,
            pptxSlideAspect: PptxSlideAspect = PptxSlideAspect.WIDESCREEN_16_9,
            includeComments: Boolean = true,
            includeSpeakerNotes: Boolean = true,
            insertPageBreaks: Boolean = true,
            htmlTheme: HtmlExportTheme = HtmlExportTheme.AUTO,
            embedHtmlVisuals: Boolean = true,
            includePageHeaders: Boolean = true,
            includeOcrDiagnostics: Boolean = false,
            appendDateStamp: Boolean = false
        ): ExportOptions {
            val clampedQ = quality.coerceIn(MIN_QUALITY, MAX_QUALITY)
            val resolvedSingle = sheetSelectionMode == SheetSelectionMode.CURRENT_SHEET || singleSheetOnly
            return ExportOptions(
                format = format,
                imageQuality = clampedQ,
                imageDpiScale = computeDpiScaleForQuality(clampedQ),
                singleSheetOnly = resolvedSingle,
                selectedSheetIndex = selectedSheetIndex,
                highResolutionPdf = highResolutionPdf,
                pdfOptimizationPreset = pdfOptimizationPreset,
                officeExportMode = officeExportMode,
                sheetSelectionMode = if (resolvedSingle && sheetSelectionMode == SheetSelectionMode.ALL_SHEETS) {
                    SheetSelectionMode.CURRENT_SHEET
                } else {
                    sheetSelectionMode
                },
                sheetRangeSpec = sheetRangeSpec.trim(),
                imageColorMode = imageColorMode,
                pptxSlideAspect = pptxSlideAspect,
                includeComments = includeComments,
                includeSpeakerNotes = includeSpeakerNotes,
                insertPageBreaks = insertPageBreaks,
                htmlTheme = htmlTheme,
                embedHtmlVisuals = embedHtmlVisuals,
                includePageHeaders = includePageHeaders,
                includeOcrDiagnostics = includeOcrDiagnostics,
                appendDateStamp = appendDateStamp
            )
        }
    }
}
