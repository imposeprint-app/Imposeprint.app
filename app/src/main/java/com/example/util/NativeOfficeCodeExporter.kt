package com.example.util

import android.graphics.Bitmap
import com.example.model.ComposedSheet
import com.example.model.OfficeExportMode
import com.example.model.PageComment
import com.example.model.PageItem
import com.example.model.PdfEditableTextBlock
import com.example.model.PptxSlideAspect
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Multi-core Native OOXML Code Exporter for Microsoft Word / Google Docs (.docx)
 * and Microsoft PowerPoint / Google Slides (.pptx).
 *
 * Instead of taking flat bitmap screenshots of PDFs and wrapping images inside Office files,
 * this engine extracts structured document code (headings, paragraphs, bullets, font styles,
 * embedded photos, speaker notes, and comments) in parallel across all CPU cores and compiles
 * standards-compliant editable OOXML packages.
 */
object NativeOfficeCodeExporter {

    internal enum class OfficeTextAlign { LEFT, CENTER, RIGHT }

    internal data class StructuredTextBlock(
        val text: String,
        val isHeading: Boolean = false,
        val headingLevel: Int = 0, // 1..3 when isHeading is true
        val isBullet: Boolean = false,
        val isBold: Boolean = false,
        val isItalic: Boolean = false,
        val fontSizePt: Float = 11f,
        val normalizedLeft: Float = 0.08f,
        val normalizedTop: Float = 0.08f,
        val normalizedRight: Float = 0.92f,
        val normalizedBottom: Float = 0.14f,
        val alignment: OfficeTextAlign = OfficeTextAlign.LEFT,
        val indentFrac: Float = 0f
    )

    internal data class ExtractedOfficeImage(
        val bytes: ByteArray,
        val extension: String, // "jpg" or "png"
        val widthPx: Int,
        val heightPx: Int
    )

    internal data class StructuredOfficePage(
        val pageIndex: Int, // 1-based
        val title: String,
        val widthPt: Float,
        val heightPt: Float,
        val textBlocks: List<StructuredTextBlock>,
        val embeddedImages: List<ExtractedOfficeImage> = emptyList(),
        val fallbackSnapshot: ExtractedOfficeImage? = null,
        val speakerNotes: String = "",
        val comments: List<PageComment> = emptyList()
    )

    private const val MAX_EXTRACTED_IMAGES_PER_PAGE = 3
    private const val MAX_OFFICE_IMAGE_LONG_EDGE_PX = 1400

    /**
     * Extracts structured editable text, embedded images, speaker notes, and comments
     * for every unique content page across all CPU cores using [ParallelComputeEngine].
     */
    internal suspend fun extractStructuredPagesParallel(
        sheets: List<ComposedSheet>,
        mode: OfficeExportMode,
        imageQuality: Int,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers(),
        fallbackSnapshotProvider: (PageItem) -> ExtractedOfficeImage?
    ): List<StructuredOfficePage> {
        val uniquePages = linkedMapOf<String, PageItem>()
        for (sheet in sheets) {
            for (cell in sheet.cells) {
                val raw = cell.pageItem ?: continue
                if (raw.isBlank) continue
                val resolved = workspacePageLookup[raw.id] ?: raw
                uniquePages.putIfAbsent(resolved.id, resolved)
            }
        }
        val orderedPages = uniquePages.values.toList()
        if (orderedPages.isEmpty()) return emptyList()

        val jpegQuality = imageQuality.coerceIn(55, 95)
        val effectiveWorkers = workerConcurrency.coerceIn(1, orderedPages.size.coerceAtMost(8))
        val indexedPages = orderedPages.mapIndexed { idx, page -> idx to page }
        val chunkSize = kotlin.math.ceil(indexedPages.size.toDouble() / effectiveWorkers.toDouble()).toInt().coerceAtLeast(1)
        val chunks = indexedPages.chunked(chunkSize)

        val chunkedResults = ParallelComputeEngine.mapIndexedParallelOrdered(
            items = chunks,
            concurrency = effectiveWorkers
        ) { _, chunk ->
            val openDocs = HashMap<String, com.tom_roush.pdfbox.pdmodel.PDDocument>()
            try {
                chunk.map { (idx, page) ->
                    val rawW = if (page.pdfPageWidthPt > 0) page.pdfPageWidthPt.toFloat() else 595f
                    val rawH = if (page.pdfPageHeightPt > 0) page.pdfPageHeightPt.toFloat() else 842f
                    val userRotQuarter = com.example.model.normalizeRotationDegrees(page.rotationDegrees) % 180 == 90
                    val pdfWidthPt = if (userRotQuarter) rawH else rawW
                    val pdfHeightPt = if (userRotQuarter) rawW else rawH

                    val (extractedBlocks, extractedImages) = extractFromPdfBackingPooled(
                        page = page,
                        includeImages = mode == OfficeExportMode.SMART_HYBRID,
                        jpegQuality = jpegQuality,
                        openDocs = openDocs
                    )

                    val mergedAnalysis = MultiFormatExporter.mergeOcrBlocksWithUserEdits(
                        ocrBlocks = extractedBlocks,
                        userEdits = page.textEdits
                    )
                    val structuredBlocks = classifyEditableBlocks(mergedAnalysis.mergedBlocks)

                    // In SMART_HYBRID mode, if a page has zero native text (camera scan / image-only page),
                    // gracefully attach a crisp compressed visual snapshot so scanned documents are never blank.
                    val fallbackSnap = if (
                        mode == OfficeExportMode.SMART_HYBRID &&
                        structuredBlocks.isEmpty() &&
                        extractedImages.isEmpty()
                    ) {
                        fallbackSnapshotProvider(page)
                    } else {
                        null
                    }

                    idx to StructuredOfficePage(
                        pageIndex = idx + 1,
                        title = page.displayTitle,
                        widthPt = pdfWidthPt,
                        heightPt = pdfHeightPt,
                        textBlocks = structuredBlocks,
                        embeddedImages = extractedImages,
                        fallbackSnapshot = fallbackSnap,
                        speakerNotes = page.speakerNotes.trim(),
                        comments = page.comments
                    )
                }
            } finally {
                openDocs.values.forEach { d -> runCatching { d.close() }.onFailure { com.example.util.AppLogger.d("NativeOfficeCodeExporter", "Operation failed", it) } }
            }
        }

        val ordered = arrayOfNulls<StructuredOfficePage>(orderedPages.size)
        for (chunk in chunkedResults) {
            for ((idx, resultPage) in chunk) {
                if (idx in ordered.indices) ordered[idx] = resultPage
            }
        }
        return ordered.filterNotNull()
    }

    /**
     * Reads native PDF vector text lines (with position, font size, bold/italic metadata)
     * and embedded raster [PDImageXObject] figures using a worker-local low-RAM [PDDocument] pool
     * so large multi-page PDFs are parsed once per CPU worker instead of once per page.
     */
    private fun extractFromPdfBackingPooled(
        page: PageItem,
        includeImages: Boolean,
        jpegQuality: Int,
        openDocs: HashMap<String, com.tom_roush.pdfbox.pdmodel.PDDocument>
    ): Pair<List<PdfEditableTextBlock>, List<ExtractedOfficeImage>> {
        val pdfPath = page.pdfFilePath ?: return emptyList<PdfEditableTextBlock>() to emptyList()
        val pdfFile = File(pdfPath)
        if (!pdfFile.exists() || pdfFile.length() <= 0L) return emptyList<PdfEditableTextBlock>() to emptyList()

        return try {
            val doc = openDocs.getOrPut(pdfPath) {
                PdfCodeOptimizer.loadDocumentLowRam(pdfFile)
            }
            val totalPages = doc.numberOfPages
            if (page.originalPageIndex !in 0 until totalPages) {
                return emptyList<PdfEditableTextBlock>() to emptyList()
            }
            val pdPage = doc.getPage(page.originalPageIndex)
            val box = pdPage.cropBox ?: pdPage.mediaBox
            val rawBoxW = (box?.width ?: 595f).coerceAtLeast(1f)
            val rawBoxH = (box?.height ?: 842f).coerceAtLeast(1f)
            val pdRotQuarter = com.example.model.normalizeRotationDegrees(pdPage.rotation) % 180 == 90
            val fallbackPageW = if (pdRotQuarter) rawBoxH else rawBoxW
            val fallbackPageH = if (pdRotQuarter) rawBoxW else rawBoxH

            val blocks = mutableListOf<PdfEditableTextBlock>()
            val stripper = object : PDFTextStripper() {
                override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                    val cleaned = text?.replace(Regex("\\s+"), " ")?.trim() ?: return
                    if (cleaned.isEmpty() || textPositions.isNullOrEmpty()) return

                    var minX = Float.MAX_VALUE
                    var maxX = Float.MIN_VALUE
                    var minY = Float.MAX_VALUE
                    var maxY = Float.MIN_VALUE
                    var fontSizeSum = 0f
                    var boldHits = 0
                    var italicHits = 0

                    for (tp in textPositions) {
                        val x = tp.xDirAdj
                        val y = tp.yDirAdj
                        val w = tp.widthDirAdj.coerceAtLeast(1f)
                        val h = tp.heightDir.coerceAtLeast(tp.fontSizeInPt.coerceAtLeast(6f))
                        minX = min(minX, x)
                        maxX = max(maxX, x + w)
                        minY = min(minY, y - h)
                        maxY = max(maxY, y)
                        fontSizeSum += tp.fontSizeInPt.coerceIn(6f, 96f)
                        val fn = tp.font?.name?.lowercase(Locale.US) ?: ""
                        if (fn.contains("bold") || fn.contains("black") || fn.contains("heavy") || fn.contains("demi")) {
                            boldHits++
                        }
                        if (fn.contains("italic") || fn.contains("oblique")) {
                            italicHits++
                        }
                    }

                    // TextPosition xDirAdj/yDirAdj live in rotated display space — normalize against
                    // TextPosition's own oriented pageWidth/pageHeight to prevent drift on rotated PDFs.
                    val orientedPageW = textPositions.firstOrNull()?.pageWidth?.takeIf { it > 1f } ?: fallbackPageW
                    val orientedPageH = textPositions.firstOrNull()?.pageHeight?.takeIf { it > 1f } ?: fallbackPageH
                    val avgFont = (fontSizeSum / textPositions.size.coerceAtLeast(1)).coerceIn(7f, 72f)
                    val normL = (minX / orientedPageW).coerceIn(0f, 0.98f)
                    val normR = (maxX / orientedPageW).coerceIn((normL + 0.02f).coerceAtMost(1f), 1f)
                    val normT = (minY / orientedPageH).coerceIn(0f, 0.98f)
                    val normB = (maxY / orientedPageH).coerceIn((normT + 0.015f).coerceAtMost(1f), 1f)

                    blocks.add(
                        PdfEditableTextBlock(
                            text = cleaned,
                            normalizedLeft = normL,
                            normalizedTop = normT,
                            normalizedRight = normR,
                            normalizedBottom = normB,
                            fontSizePt = avgFont,
                            isBold = boldHits > textPositions.size / 2,
                            isItalic = italicHits > textPositions.size / 2,
                            sourceTag = "PDF_CODE"
                        )
                    )
                }
            }
            stripper.sortByPosition = true
            stripper.startPage = page.originalPageIndex + 1
            stripper.endPage = page.originalPageIndex + 1
            stripper.getText(doc)

            val images = if (includeImages) {
                extractEmbeddedPdfImages(pdPage.resources, jpegQuality)
            } else {
                emptyList()
            }

            blocks to images
        } catch (_: Throwable) {
            emptyList<PdfEditableTextBlock>() to emptyList()
        }
    }

    private fun extractEmbeddedPdfImages(
        resources: com.tom_roush.pdfbox.pdmodel.PDResources?,
        jpegQuality: Int
    ): List<ExtractedOfficeImage> {
        if (resources == null) return emptyList()
        val result = mutableListOf<ExtractedOfficeImage>()
        try {
            val names = resources.xObjectNames ?: return emptyList()
            for (name: COSName in names) {
                if (result.size >= MAX_EXTRACTED_IMAGES_PER_PAGE) break
                val xObj = runCatching { resources.getXObject(name) }.onFailure { com.example.util.AppLogger.d("NativeOfficeCodeExporter", "Operation failed", it) }.getOrNull()
                if (xObj is PDImageXObject) {
                    // Skip tiny decorative icons/1px masks
                    if (xObj.width < 48 || xObj.height < 48) continue
                    val bmp = runCatching { xObj.image }.onFailure { com.example.util.AppLogger.d("NativeOfficeCodeExporter", "Operation failed", it) }.getOrNull() ?: continue
                    try {
                        val encoded = encodeBitmapForOffice(bmp, jpegQuality)
                        if (encoded != null) result.add(encoded)
                    } finally {
                        if (!bmp.isRecycled) bmp.recycle()
                    }
                }
            }
        } catch (ignoredEx: Throwable) {
            // Best-effort embedded photo extraction
            com.example.util.AppLogger.d("NativeOfficeCodeExporter", "Ignored Throwable", ignoredEx)
        }
        return result
    }

    internal fun encodeBitmapForOffice(bitmap: Bitmap, jpegQuality: Int = 86): ExtractedOfficeImage? {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        val longEdge = max(bitmap.width, bitmap.height)
        val working = if (longEdge > MAX_OFFICE_IMAGE_LONG_EDGE_PX) {
            val scale = MAX_OFFICE_IMAGE_LONG_EDGE_PX.toFloat() / longEdge.toFloat()
            val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
            runCatching { Bitmap.createScaledBitmap(bitmap, targetW, targetH, true) }.onFailure { com.example.util.AppLogger.d("NativeOfficeCodeExporter", "Operation failed", it) }.getOrNull() ?: bitmap
        } else {
            bitmap
        }
        return try {
            val baos = ByteArrayOutputStream()
            val ok = working.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(60, 95), baos)
            if (ok && baos.size() > 0) {
                ExtractedOfficeImage(
                    bytes = baos.toByteArray(),
                    extension = "jpg",
                    widthPx = working.width,
                    heightPx = working.height
                )
            } else null
        } finally {
            if (working !== bitmap && !working.isRecycled) working.recycle()
        }
    }

    /**
     * Infers horizontal text alignment from normalized `[0..1]` left and right margins.
     */
    internal fun detectHorizontalAlignment(
        normalizedLeft: Float,
        normalizedRight: Float
    ): OfficeTextAlign {
        val leftMargin = normalizedLeft.coerceIn(0f, 1f)
        val rightMargin = (1f - normalizedRight).coerceIn(0f, 1f)
        val width = (normalizedRight - normalizedLeft).coerceAtLeast(0f)
        return when {
            width < 0.78f && leftMargin >= 0.14f && rightMargin >= 0.14f && abs(leftMargin - rightMargin) <= 0.065f ->
                OfficeTextAlign.CENTER
            width < 0.72f && leftMargin >= 0.34f && rightMargin <= 0.16f && (leftMargin - rightMargin) >= 0.22f ->
                OfficeTextAlign.RIGHT
            else -> OfficeTextAlign.LEFT
        }
    }

    /**
     * Scales an image into `(maxW, maxH)` while strictly preserving its exact aspect ratio
     * without independently clamping width or height.
     */
    internal fun computeAspectPreservingDocxSizePt(
        imgW: Float,
        imgH: Float,
        maxW: Float,
        maxH: Float
    ): Pair<Float, Float> {
        val safeW = imgW.coerceAtLeast(1f)
        val safeH = imgH.coerceAtLeast(1f)
        val safeMaxW = maxW.coerceAtLeast(36f)
        val safeMaxH = maxH.coerceAtLeast(36f)
        val fitScale = min(safeMaxW / safeW, safeMaxH / safeH)
        val drawW = (safeW * fitScale).coerceAtLeast(1f)
        val drawH = (safeH * fitScale).coerceAtLeast(1f)
        return drawW to drawH
    }

    /**
     * Classifies raw extracted text lines into semantic headings, bullet points, and merged
     * body paragraphs using relative font scale, horizontal alignment, and vertical spacing heuristics.
     */
    internal fun classifyEditableBlocks(blocks: List<PdfEditableTextBlock>): List<StructuredTextBlock> {
        if (blocks.isEmpty()) return emptyList()

        val sortedSizes = blocks.map { it.fontSizePt }.sorted()
        val medianFontPt = sortedSizes[sortedSizes.size / 2].coerceIn(8f, 24f)

        // Estimate baseline left margin from left-aligned lines so genuinely indented blocks keep their indent
        val leftAlignedMargins = blocks.mapNotNull { b ->
            val align = detectHorizontalAlignment(b.normalizedLeft, b.normalizedRight)
            if (align == OfficeTextAlign.LEFT) b.normalizedLeft.coerceIn(0f, 0.5f) else null
        }.sorted()
        val pageLeftBaseline = if (leftAlignedMargins.isNotEmpty()) {
            leftAlignedMargins[(leftAlignedMargins.size * 0.15f).toInt().coerceIn(0, leftAlignedMargins.lastIndex)]
                .coerceIn(0.03f, 0.22f)
        } else {
            0.08f
        }

        val result = mutableListOf<StructuredTextBlock>()
        val bulletPrefixRegex = Regex("""^(?:[•◦▪▫●○\-*–—]\s+|\d+[.)]\s+)""")

        for (block in blocks) {
            val rawText = block.text.trim()
            if (rawText.isEmpty()) continue

            val ratio = block.fontSizePt / medianFontPt
            val looksBullet = bulletPrefixRegex.containsMatchIn(rawText)
            val cleanText = if (looksBullet) rawText.replaceFirst(bulletPrefixRegex, "").trim() else rawText
            if (cleanText.isEmpty()) continue

            val isHeading = !looksBullet && (
                ratio >= 1.24f ||
                    (block.isBold && ratio >= 1.08f && cleanText.length <= 120)
                )
            val headingLevel = when {
                !isHeading -> 0
                ratio >= 1.55f -> 1
                ratio >= 1.28f -> 2
                else -> 3
            }

            val alignment = if (looksBullet) {
                OfficeTextAlign.LEFT
            } else {
                detectHorizontalAlignment(block.normalizedLeft, block.normalizedRight)
            }
            val indentFrac = if (alignment == OfficeTextAlign.LEFT && !isHeading && !looksBullet) {
                (block.normalizedLeft - pageLeftBaseline).coerceIn(0f, 0.45f)
            } else {
                0f
            }

            // Merge consecutive body lines only when alignment and left column match
            val prev = result.lastOrNull()
            val alignmentCompatible = prev != null &&
                alignment == prev.alignment &&
                (alignment == OfficeTextAlign.CENTER || abs(block.normalizedLeft - prev.normalizedLeft) <= 0.075f)
            val canMergeWithPrev = prev != null &&
                alignmentCompatible &&
                !isHeading &&
                !looksBullet &&
                !prev.isHeading &&
                !prev.isBullet &&
                abs(block.fontSizePt - prev.fontSizePt) <= 1.5f &&
                block.isBold == prev.isBold &&
                block.isItalic == prev.isItalic &&
                (block.normalizedTop - prev.normalizedBottom) in -0.01f..0.022f &&
                prev.text.length < 700 &&
                !prev.text.endsWith(".") &&
                !prev.text.endsWith(":")

            if (canMergeWithPrev) {
                val mergedText = if (prev.text.endsWith("-")) {
                    prev.text.dropLast(1) + cleanText
                } else {
                    "${prev.text} $cleanText"
                }
                result[result.lastIndex] = prev.copy(
                    text = mergedText,
                    normalizedLeft = min(prev.normalizedLeft, block.normalizedLeft),
                    normalizedRight = max(prev.normalizedRight, block.normalizedRight),
                    normalizedBottom = max(prev.normalizedBottom, block.normalizedBottom)
                )
            } else {
                result.add(
                    StructuredTextBlock(
                        text = cleanText,
                        isHeading = isHeading,
                        headingLevel = headingLevel,
                        isBullet = looksBullet,
                        isBold = block.isBold || isHeading,
                        isItalic = block.isItalic,
                        fontSizePt = block.fontSizePt,
                        normalizedLeft = block.normalizedLeft,
                        normalizedTop = block.normalizedTop,
                        normalizedRight = block.normalizedRight,
                        normalizedBottom = block.normalizedBottom,
                        alignment = alignment,
                        indentFrac = indentFrac
                    )
                )
            }
        }
        return result
    }

    // =========================================================================
    // 1. NATIVE EDITABLE WORD / GOOGLE DOCS (.DOCX) COMPILER
    // =========================================================================

    internal fun writeNativeDocxPackage(
        pages: List<StructuredOfficePage>,
        title: String,
        outFile: File,
        authorName: String = "ImposePrint",
        includeComments: Boolean = true,
        includeSpeakerNotes: Boolean = true,
        insertPageBreaks: Boolean = true
    ) {
        val safeTitle = title.ifBlank { "ImposePrint Document" }
        val safeAuthor = authorName.trim()
        val firstW = pages.firstOrNull()?.widthPt ?: 595f
        val firstH = pages.firstOrNull()?.heightPt ?: 842f
        val pgWTwips = (firstW * 20f).roundToInt().coerceIn(5760, 24480)
        val pgHTwips = (firstH * 20f).roundToInt().coerceIn(5760, 24480)
        val isLandscape = firstW > firstH

        val isoNow = formatIsoUtc(System.currentTimeMillis())

        // Collect media entries & global comments with deterministic IDs
        data class MediaRef(val rId: String, val targetName: String, val image: ExtractedOfficeImage)
        data class IndexedComment(val id: Int, val comment: PageComment)

        val mediaRefs = mutableListOf<MediaRef>()
        val pageMediaMap = hashMapOf<Int, List<MediaRef>>()
        val allComments = mutableListOf<IndexedComment>()
        val pageCommentMap = hashMapOf<Int, List<IndexedComment>>()

        var nextRelId = 10
        var nextMediaNum = 1
        var nextCommentId = 0

        for (page in pages) {
            val imgsForPage = mutableListOf<MediaRef>()
            val sourceImages = if (page.fallbackSnapshot != null) {
                listOf(page.fallbackSnapshot)
            } else {
                page.embeddedImages
            }
            for (img in sourceImages) {
                val rId = "rId${nextRelId++}"
                val targetName = "img_${nextMediaNum++}.${img.extension}"
                val ref = MediaRef(rId, targetName, img)
                mediaRefs.add(ref)
                imgsForPage.add(ref)
            }
            pageMediaMap[page.pageIndex] = imgsForPage

            if (includeComments) {
                val commentsForPage = page.comments
                    .filter { it.text.isNotBlank() }
                    .map { c -> IndexedComment(nextCommentId++, c) }
                if (commentsForPage.isNotEmpty()) {
                    allComments.addAll(commentsForPage)
                    pageCommentMap[page.pageIndex] = commentsForPage
                }
            }
        }

        val hasComments = allComments.isNotEmpty()

        val contentTypesXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
            append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
            append("""<Default Extension="xml" ContentType="application/xml"/>""")
            append("""<Default Extension="jpg" ContentType="image/jpeg"/>""")
            append("""<Default Extension="jpeg" ContentType="image/jpeg"/>""")
            append("""<Default Extension="png" ContentType="image/png"/>""")
            append("""<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""")
            append("""<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""")
            append("""<Override PartName="/word/numbering.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml"/>""")
            if (hasComments) {
                append("""<Override PartName="/word/comments.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.comments+xml"/>""")
            }
            append("""<Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>""")
            append("""</Types>""")
        }

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
</Relationships>"""

        val corePropsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:dcterms="http://purl.org/dc/terms/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
  <dc:title>${escapeXml(safeTitle)}</dc:title>
  <dc:creator>${escapeXml(safeAuthor)}</dc:creator>
  <dcterms:created xsi:type="dcterms:W3CDTF">$isoNow</dcterms:created>
  <dcterms:modified xsi:type="dcterms:W3CDTF">$isoNow</dcterms:modified>
</cp:coreProperties>"""

        val docRelsXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
            append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
            append("""<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering" Target="numbering.xml"/>""")
            if (hasComments) {
                append("""<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/comments" Target="comments.xml"/>""")
            }
            for (media in mediaRefs) {
                append("""<Relationship Id="${media.rId}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/${media.targetName}"/>""")
            }
            append("""</Relationships>""")
        }

        val stylesXml = buildDocxStylesXml()
        val numberingXml = buildDocxNumberingXml()

        val commentsXml = if (hasComments) {
            buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                append("""<w:comments xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">""")
                for (item in allComments) {
                    val author = escapeXml(item.comment.author.ifBlank { "Reviewer" })
                    val initials = escapeXml(
                        item.comment.author.trim().split(Regex("\\s+"))
                            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                            .take(2)
                            .joinToString("")
                            .ifEmpty { "PW" }
                    )
                    val dateStr = formatIsoUtc(item.comment.timestampMs)
                    val bodyText = if (item.comment.isResolved) {
                        "[Resolved] ${item.comment.text.trim()}"
                    } else {
                        item.comment.text.trim()
                    }
                    append("""<w:comment w:id="${item.id}" w:author="$author" w:date="$dateStr" w:initials="$initials">""")
                    append("""<w:p><w:r><w:t xml:space="preserve">${escapeXml(bodyText)}</w:t></w:r></w:p>""")
                    append("""</w:comment>""")
                }
                append("""</w:comments>""")
            }
        } else null

        // Match <w:pgMar w:top/right/bottom/left="1080"/> (54pt each side = 108pt total)
        val maxContentWidthPt = (firstW - 108f).coerceAtLeast(240f)
        val maxContentHeightPt = (firstH - 120f).coerceAtLeast(240f)
        var nextDrawingId = 1

        val documentXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" """)
            append("""xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" """)
            append("""xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" """)
            append("""xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" """)
            append("""xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">""")
            append("<w:body>")

            pages.forEachIndexed { idx, page ->
                val pageComments = pageCommentMap[page.pageIndex].orEmpty()
                var anchoredComments = false

                fun appendCommentStarts() {
                    if (!anchoredComments && pageComments.isNotEmpty()) {
                        pageComments.forEach { c -> append("""<w:commentRangeStart w:id="${c.id}"/>""") }
                    }
                }

                fun appendCommentEnds() {
                    if (!anchoredComments && pageComments.isNotEmpty()) {
                        pageComments.forEach { c ->
                            append("""<w:commentRangeEnd w:id="${c.id}"/>""")
                            append("""<w:r><w:commentReference w:id="${c.id}"/></w:r>""")
                        }
                        anchoredComments = true
                    }
                }

                if (page.textBlocks.isNotEmpty()) {
                    for (block in page.textBlocks) {
                        append("<w:p>")
                        append("<w:pPr>")
                        when {
                            block.isHeading -> {
                                val styleId = when (block.headingLevel) {
                                    1 -> "Heading1"
                                    2 -> "Heading2"
                                    else -> "Heading3"
                                }
                                append("""<w:pStyle w:val="$styleId"/>""")
                            }
                            block.isBullet -> {
                                append("""<w:pStyle w:val="ListParagraph"/>""")
                                append("""<w:numPr><w:ilvl w:val="0"/><w:numId w:val="1"/></w:numPr>""")
                            }
                        }
                        when (block.alignment) {
                            OfficeTextAlign.CENTER -> append("""<w:jc w:val="center"/>""")
                            OfficeTextAlign.RIGHT -> append("""<w:jc w:val="right"/>""")
                            OfficeTextAlign.LEFT -> {
                                if (!block.isHeading && !block.isBullet && block.indentFrac >= 0.045f) {
                                    val indentTwips = (block.indentFrac * maxContentWidthPt * 20f)
                                        .roundToInt()
                                        .coerceIn(180, (maxContentWidthPt * 10f).roundToInt().coerceAtLeast(720))
                                    append("""<w:ind w:left="$indentTwips"/>""")
                                }
                            }
                        }
                        append("</w:pPr>")
                        appendCommentStarts()

                        val halfPts = (block.fontSizePt.coerceIn(8f, 36f) * 2f).roundToInt()
                        append("<w:r><w:rPr>")
                        if (block.isBold) append("<w:b/>")
                        if (block.isItalic) append("<w:i/>")
                        if (!block.isHeading) {
                            append("""<w:sz w:val="$halfPts"/><w:szCs w:val="$halfPts"/>""")
                        }
                        append("</w:rPr>")
                        append("""<w:t xml:space="preserve">${escapeXml(block.text)}</w:t>""")
                        append("</w:r>")

                        appendCommentEnds()
                        append("</w:p>")
                    }
                } else if (pageMediaMap[page.pageIndex].isNullOrEmpty()) {
                    // Pure text mode on an image-only page: emit an editable section header
                    append("<w:p><w:pPr><w:pStyle w:val=\"Heading2\"/></w:pPr>")
                    appendCommentStarts()
                    append("""<w:r><w:t xml:space="preserve">${escapeXml(page.title)}</w:t></w:r>""")
                    appendCommentEnds()
                    append("</w:p>")
                }

                // Inline images (either extracted figures or scanned-page fallback snapshot)
                val pageImgs = pageMediaMap[page.pageIndex].orEmpty()
                for (media in pageImgs) {
                    val imgW = media.image.widthPx.coerceAtLeast(1).toFloat()
                    val imgH = media.image.heightPx.coerceAtLeast(1).toFloat()
                    val (drawWPt, drawHPt) = computeAspectPreservingDocxSizePt(
                        imgW = imgW,
                        imgH = imgH,
                        maxW = maxContentWidthPt,
                        maxH = maxContentHeightPt
                    )
                    val cx = (drawWPt * 12700f).toLong().coerceAtLeast(12700L)
                    val cy = (drawHPt * 12700f).toLong().coerceAtLeast(12700L)
                    val docPrId = nextDrawingId++
                    val picId = nextDrawingId++

                    append("""<w:p><w:pPr><w:spacing w:before="120" w:after="120"/><w:jc w:val="center"/></w:pPr>""")
                    appendCommentStarts()
                    append("<w:r><w:drawing>")
                    append("""<wp:inline distT="0" distB="0" distL="0" distR="0">""")
                    append("""<wp:extent cx="$cx" cy="$cy"/>""")
                    append("""<wp:docPr id="$docPrId" name="Image $docPrId"/>""")
                    append("""<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">""")
                    append("""<pic:pic>""")
                    append("""<pic:nvPicPr><pic:cNvPr id="$picId" name="${media.targetName}"/><pic:cNvPicPr/></pic:nvPicPr>""")
                    append("""<pic:blipFill><a:blip r:embed="${media.rId}"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>""")
                    append("""<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>""")
                    append("""</pic:pic></a:graphicData></a:graphic></wp:inline>""")
                    append("</w:drawing></w:r>")
                    appendCommentEnds()
                    append("</w:p>")
                }

                // Preserve presenter speaker notes cleanly as a subtle callout paragraph in DOCX when enabled
                if (includeSpeakerNotes && page.speakerNotes.isNotBlank()) {
                    append("""<w:p><w:pPr><w:spacing w:before="160" w:after="120"/></w:pPr>""")
                    append("""<w:r><w:rPr><w:b/><w:i/><w:color w:val="475569"/><w:sz w:val="20"/></w:rPr>""")
                    append("""<w:t xml:space="preserve">Speaker Notes: </w:t></w:r>""")
                    append("""<w:r><w:rPr><w:i/><w:color w:val="475569"/><w:sz w:val="20"/></w:rPr>""")
                    append("""<w:t xml:space="preserve">${escapeXml(page.speakerNotes)}</w:t></w:r></w:p>""")
                }

                if (insertPageBreaks && idx < pages.lastIndex) {
                    append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                }
            }

            append("<w:sectPr>")
            append("""<w:pgSz w:w="$pgWTwips" w:h="$pgHTwips"${if (isLandscape) """ w:orient="landscape"""" else ""}/>""")
            append("""<w:pgMar w:top="1080" w:right="1080" w:bottom="1080" w:left="1080" w:header="720" w:footer="720" w:gutter="0"/>""")
            append("</w:sectPr></w:body></w:document>")
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            putZipString(zos, "[Content_Types].xml", contentTypesXml)
            putZipString(zos, "_rels/.rels", rootRelsXml)
            putZipString(zos, "docProps/core.xml", corePropsXml)
            putZipString(zos, "word/_rels/document.xml.rels", docRelsXml)
            putZipString(zos, "word/styles.xml", stylesXml)
            putZipString(zos, "word/numbering.xml", numberingXml)
            if (commentsXml != null) {
                putZipString(zos, "word/comments.xml", commentsXml)
            }
            putZipString(zos, "word/document.xml", documentXml)
            for (media in mediaRefs) {
                zos.putNextEntry(ZipEntry("word/media/${media.targetName}"))
                zos.write(media.image.bytes)
                zos.closeEntry()
            }
            zos.finish()
        }
    }

    // =========================================================================
    // 2. NATIVE EDITABLE POWERPOINT / GOOGLE SLIDES (.PPTX) COMPILER
    // =========================================================================

    internal fun writeNativePptxPackage(
        pages: List<StructuredOfficePage>,
        title: String,
        outFile: File,
        authorName: String = "ImposePrint",
        slideAspect: PptxSlideAspect = PptxSlideAspect.WIDESCREEN_16_9,
        includeComments: Boolean = true,
        includeSpeakerNotes: Boolean = true
    ) {
        val safeTitle = title.ifBlank { "ImposePrint Presentation" }
        val safeAuthor = authorName.trim()
        val firstW = pages.firstOrNull()?.widthPt ?: 960f
        val firstH = pages.firstOrNull()?.heightPt ?: 540f
        val (slideCx, slideCy, presFormatName) = when (slideAspect) {
            PptxSlideAspect.CLASSIC_4_3 -> Triple(slideAspect.widthEmu, slideAspect.heightEmu, "On-screen Show (4:3)")
            PptxSlideAspect.MATCH_SHEET -> {
                val cx = (firstW * 12700f).toLong().coerceIn(914400L, 51206400L)
                val cy = (firstH * 12700f).toLong().coerceIn(914400L, 51206400L)
                Triple(cx, cy, "Custom")
            }
            PptxSlideAspect.WIDESCREEN_16_9 -> Triple(slideAspect.widthEmu, slideAspect.heightEmu, "Widescreen")
        }
        val isoNow = formatIsoUtc(System.currentTimeMillis())

        val slideNotesTextMap = pages.associate { page ->
            val combinedNotes = buildString {
                if (includeSpeakerNotes && page.speakerNotes.isNotBlank()) {
                    append(page.speakerNotes.trim())
                }
                val activeComments = if (includeComments) {
                    page.comments.filter { it.text.isNotBlank() }
                } else emptyList()
                if (activeComments.isNotEmpty()) {
                    if (isNotEmpty()) append("\n\n")
                    append("Comments:")
                    for (c in activeComments) {
                        val status = if (c.isResolved) " [Resolved]" else ""
                        append("\n• ${c.author.ifBlank { "Reviewer" }}$status: ${c.text.trim()}")
                    }
                }
            }
            page.pageIndex to combinedNotes
        }
        val slidesWithNotes = pages.filter { !slideNotesTextMap[it.pageIndex].isNullOrBlank() }
        val hasAnyNotes = slidesWithNotes.isNotEmpty()

        val contentTypesXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
            append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
            append("""<Default Extension="xml" ContentType="application/xml"/>""")
            append("""<Default Extension="jpg" ContentType="image/jpeg"/>""")
            append("""<Default Extension="jpeg" ContentType="image/jpeg"/>""")
            append("""<Default Extension="png" ContentType="image/png"/>""")
            append("""<Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>""")
            append("""<Override PartName="/ppt/presProps.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presProps+xml"/>""")
            append("""<Override PartName="/ppt/viewProps.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.viewProps+xml"/>""")
            append("""<Override PartName="/ppt/tableStyles.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.tableStyles+xml"/>""")
            append("""<Override PartName="/ppt/theme/theme1.xml" ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>""")
            append("""<Override PartName="/ppt/slideMasters/slideMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml"/>""")
            append("""<Override PartName="/ppt/slideLayouts/slideLayout1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml"/>""")
            if (hasAnyNotes) {
                append("""<Override PartName="/ppt/notesMasters/notesMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.notesMaster+xml"/>""")
            }
            pages.forEach { p ->
                append("""<Override PartName="/ppt/slides/slide${p.pageIndex}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>""")
                if (!slideNotesTextMap[p.pageIndex].isNullOrBlank()) {
                    append("""<Override PartName="/ppt/notesSlides/notesSlide${p.pageIndex}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.notesSlide+xml"/>""")
                }
            }
            append("""<Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>""")
            append("""<Override PartName="/docProps/app.xml" ContentType="application/vnd.openxmlformats-officedocument.extended-properties+xml"/>""")
            append("""</Types>""")
        }

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties" Target="docProps/app.xml"/>
</Relationships>"""

        val corePropsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:dcterms="http://purl.org/dc/terms/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
  <dc:title>${escapeXml(safeTitle)}</dc:title>
  <dc:creator>${escapeXml(safeAuthor)}</dc:creator>
  <cp:lastModifiedBy>${escapeXml(safeAuthor)}</cp:lastModifiedBy>
  <cp:revision>1</cp:revision>
  <dcterms:created xsi:type="dcterms:W3CDTF">$isoNow</dcterms:created>
  <dcterms:modified xsi:type="dcterms:W3CDTF">$isoNow</dcterms:modified>
</cp:coreProperties>"""

        val appPropsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties" xmlns:vt="http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes">
  <Application>ImposePrint</Application>
  <PresentationFormat>${escapeXml(presFormatName)}</PresentationFormat>
  <Slides>${pages.size}</Slides>
  <Notes>${slidesWithNotes.size}</Notes>
  <HiddenSlides>0</HiddenSlides>
  <ScaleCrop>false</ScaleCrop>
</Properties>"""

        val notesMasterRelId = "rId5"
        val firstSlideRelNum = if (hasAnyNotes) 6 else 5

        val presRelsXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
            append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="slideMasters/slideMaster1.xml"/>""")
            append("""<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/presProps" Target="presProps.xml"/>""")
            append("""<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/viewProps" Target="viewProps.xml"/>""")
            append("""<Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/tableStyles" Target="tableStyles.xml"/>""")
            if (hasAnyNotes) {
                append("""<Relationship Id="$notesMasterRelId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/notesMaster" Target="notesMasters/notesMaster1.xml"/>""")
            }
            pages.forEachIndexed { idx, p ->
                val relNum = firstSlideRelNum + idx
                append("""<Relationship Id="rId$relNum" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${p.pageIndex}.xml"/>""")
            }
            append("""</Relationships>""")
        }

        val presentationXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" saveSubsetFonts="1">""")
            append("""<p:sldMasterIdLst><p:sldMasterId id="2147483648" r:id="rId1"/></p:sldMasterIdLst>""")
            if (hasAnyNotes) {
                append("""<p:notesMasterIdLst><p:notesMasterId r:id="$notesMasterRelId"/></p:notesMasterIdLst>""")
            }
            append("<p:sldIdLst>")
            pages.forEachIndexed { idx, _ ->
                val relNum = firstSlideRelNum + idx
                append("""<p:sldId id="${256 + idx}" r:id="rId$relNum"/>""")
            }
            append("</p:sldIdLst>")
            append("""<p:sldSz cx="$slideCx" cy="$slideCy"/>""")
            append("""<p:notesSz cx="6858000" cy="9144000"/>""")
            append("""<p:defaultTextStyle><a:defPPr><a:defRPr lang="en-US"/></a:defPPr></p:defaultTextStyle>""")
            append("</p:presentation>")
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            putZipString(zos, "[Content_Types].xml", contentTypesXml)
            putZipString(zos, "_rels/.rels", rootRelsXml)
            putZipString(zos, "docProps/core.xml", corePropsXml)
            putZipString(zos, "docProps/app.xml", appPropsXml)
            putZipString(zos, "ppt/presentation.xml", presentationXml)
            putZipString(zos, "ppt/_rels/presentation.xml.rels", presRelsXml)
            putZipString(zos, "ppt/presProps.xml", buildPptxPresPropsXml())
            putZipString(zos, "ppt/viewProps.xml", buildPptxViewPropsXml())
            putZipString(zos, "ppt/tableStyles.xml", buildPptxTableStylesXml())
            putZipString(zos, "ppt/theme/theme1.xml", buildPptxThemeXml())
            putZipString(zos, "ppt/slideMasters/slideMaster1.xml", buildPptxSlideMasterXml())
            putZipString(zos, "ppt/slideMasters/_rels/slideMaster1.xml.rels", buildPptxSlideMasterRelsXml())
            putZipString(zos, "ppt/slideLayouts/slideLayout1.xml", buildPptxSlideLayoutXml())
            putZipString(zos, "ppt/slideLayouts/_rels/slideLayout1.xml.rels", buildPptxSlideLayoutRelsXml())
            if (hasAnyNotes) {
                putZipString(zos, "ppt/notesMasters/notesMaster1.xml", buildPptxNotesMasterXml())
                putZipString(zos, "ppt/notesMasters/_rels/notesMaster1.xml.rels", buildPptxNotesMasterRelsXml())
            }

            var mediaCounter = 1
            for (page in pages) {
                val notesText = slideNotesTextMap[page.pageIndex].orEmpty()
                val hasNotes = notesText.isNotBlank()

                val slideRels = StringBuilder()
                slideRels.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                slideRels.append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                slideRels.append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>""")
                var nextSlideRelNum = 2
                if (hasNotes) {
                    val notesRelId = "rId${nextSlideRelNum++}"
                    slideRels.append("""<Relationship Id="$notesRelId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/notesSlide" Target="../notesSlides/notesSlide${page.pageIndex}.xml"/>""")
                }

                val slideMediaList = mutableListOf<Pair<String, ExtractedOfficeImage>>()
                val mediaToEmbed = if (page.textBlocks.isEmpty() && page.fallbackSnapshot != null) {
                    listOf(page.fallbackSnapshot)
                } else {
                    page.embeddedImages.take(2)
                }
                for (img in mediaToEmbed) {
                    val rId = "rId${nextSlideRelNum++}"
                    val mediaFileName = "slide_img_${mediaCounter++}.${img.extension}"
                    slideRels.append("""<Relationship Id="$rId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="../media/$mediaFileName"/>""")
                    slideMediaList.add(rId to img)
                    zos.putNextEntry(ZipEntry("ppt/media/$mediaFileName"))
                    zos.write(img.bytes)
                    zos.closeEntry()
                }
                slideRels.append("""</Relationships>""")

                val slideXml = buildNativeEditableSlideXml(
                    page = page,
                    slideCx = slideCx,
                    slideCy = slideCy,
                    slideMedia = slideMediaList
                )
                putZipString(zos, "ppt/slides/slide${page.pageIndex}.xml", slideXml)
                putZipString(zos, "ppt/slides/_rels/slide${page.pageIndex}.xml.rels", slideRels.toString())

                if (hasNotes) {
                    putZipString(
                        zos,
                        "ppt/notesSlides/notesSlide${page.pageIndex}.xml",
                        buildPptxNotesSlideXml(notesText, page.pageIndex)
                    )
                    putZipString(
                        zos,
                        "ppt/notesSlides/_rels/notesSlide${page.pageIndex}.xml.rels",
                        buildPptxNotesSlideRelsXml(page.pageIndex)
                    )
                }
            }
            zos.finish()
        }
    }

    private fun buildNativeEditableSlideXml(
        page: StructuredOfficePage,
        slideCx: Long,
        slideCy: Long,
        slideMedia: List<Pair<String, ExtractedOfficeImage>>
    ): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">""")
        append("<p:cSld><p:spTree>")
        append("""<p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>""")
        append("""<p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>""")

        // Full-bleed image fallback for textless scanned pages in Smart Hybrid mode
        if (page.textBlocks.isEmpty() && slideMedia.isNotEmpty()) {
            val (rId, img) = slideMedia.first()
            val imgAspect = (img.widthPx.toFloat() / img.heightPx.coerceAtLeast(1).toFloat()).coerceAtLeast(0.1f)
            val slideAspect = slideCx.toFloat() / slideCy.toFloat()
            val drawCx: Long
            val drawCy: Long
            if (imgAspect > slideAspect) {
                drawCx = slideCx
                drawCy = (slideCx / imgAspect).toLong().coerceAtLeast(1L)
            } else {
                drawCy = slideCy
                drawCx = (slideCy * imgAspect).toLong().coerceAtLeast(1L)
            }
            val offX = ((slideCx - drawCx) / 2L).coerceAtLeast(0L)
            val offY = ((slideCy - drawCy) / 2L).coerceAtLeast(0L)
            appendPptxPicture(id = 2, name = "Slide ${page.pageIndex}", rId = rId, x = offX, y = offY, cx = drawCx, cy = drawCy)
        } else {
            var nextShapeId = 2
            // Subtle top accent bar
            append("""<p:sp><p:nvSpPr><p:cNvPr id="${nextShapeId++}" name="AccentBar"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>""")
            append("""<p:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$slideCx" cy="91440"/></a:xfrm>""")
            append("""<a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:solidFill><a:srgbClr val="2563EB"/></a:solidFill><a:ln><a:noFill/></a:ln></p:spPr></p:sp>""")

            val marginX = 685800L // 0.75 in
            val titleTop = 365760L
            val titleHeight = 960120L
            val contentWidth = slideCx - marginX * 2L

            val firstBlock = page.textBlocks.firstOrNull()
            val slideTitleText = when {
                firstBlock != null && (firstBlock.isHeading || firstBlock.text.length <= 90) -> firstBlock.text
                else -> page.title
            }
            val titleAlignment = if (firstBlock != null && slideTitleText == firstBlock.text) {
                firstBlock.alignment
            } else {
                OfficeTextAlign.LEFT
            }
            val bodyBlocks = if (firstBlock != null && slideTitleText == firstBlock.text) {
                page.textBlocks.drop(1)
            } else {
                page.textBlocks
            }

            val hasImages = slideMedia.isNotEmpty()
            val isCoverTitleSlide = bodyBlocks.isEmpty() && !hasImages
            val effectiveTitleTop = if (isCoverTitleSlide) (slideCy - 1500000L) / 2L else titleTop
            val effectiveTitleHeight = if (isCoverTitleSlide) 1500000L else titleHeight
            val effectiveTitleAlgn = when {
                isCoverTitleSlide -> "ctr"
                titleAlignment == OfficeTextAlign.CENTER -> "ctr"
                titleAlignment == OfficeTextAlign.RIGHT -> "r"
                else -> "l"
            }
            val effectiveTitleSize = if (isCoverTitleSlide) 3400 else 2800

            // Editable Title Text Frame (explicit uniform insets + normAutofit prevent overflow into body)
            append("""<p:sp><p:nvSpPr><p:cNvPr id="${nextShapeId++}" name="Title ${page.pageIndex}"/><p:cNvSpPr txBox="1"/><p:nvPr/></p:nvSpPr>""")
            append("""<p:spPr><a:xfrm><a:off x="$marginX" y="$effectiveTitleTop"/><a:ext cx="$contentWidth" cy="$effectiveTitleHeight"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/></p:spPr>""")
            append("""<p:txBody><a:bodyPr wrap="square" lIns="91440" tIns="45720" rIns="91440" bIns="45720" anchor="ctr"><a:normAutofit/></a:bodyPr><a:lstStyle/>""")
            append("""<a:p><a:pPr algn="$effectiveTitleAlgn"/><a:r><a:rPr lang="en-US" sz="$effectiveTitleSize" b="1"><a:solidFill><a:srgbClr val="0F172A"/></a:solidFill><a:latin typeface="Calibri"/></a:rPr>""")
            append("""<a:t>${escapeXml(slideTitleText)}</a:t></a:r></a:p>""")
            append("</p:txBody></p:sp>")

            // Editable Body / Bullet Text Frame
            val bodyTop = titleTop + titleHeight + 182880L
            val footerReserve = 548640L // 0.60 in bottom reserve for aligned slide number footer
            val bodyHeight = (slideCy - bodyTop - footerReserve).coerceAtLeast(1828800L)
            val bodyWidth = if (hasImages) (contentWidth * 56L / 100L) else contentWidth

            if (bodyBlocks.isNotEmpty()) {
                append("""<p:sp><p:nvSpPr><p:cNvPr id="${nextShapeId++}" name="Content ${page.pageIndex}"/><p:cNvSpPr txBox="1"/><p:nvPr/></p:nvSpPr>""")
                append("""<p:spPr><a:xfrm><a:off x="$marginX" y="$bodyTop"/><a:ext cx="$bodyWidth" cy="$bodyHeight"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/></p:spPr>""")
                append("""<p:txBody><a:bodyPr wrap="square" lIns="91440" tIns="45720" rIns="91440" bIns="45720" anchor="t"><a:normAutofit/></a:bodyPr><a:lstStyle/>""")

                for (blk in bodyBlocks.take(28)) {
                    val szHundredths = when {
                        blk.isHeading -> 2000
                        bodyBlocks.size > 12 -> 1400
                        else -> 1650
                    }
                    val colorHex = if (blk.isHeading) "1E3A5F" else "334155"
                    val boldAttr = if (blk.isBold || blk.isHeading) """ b="1"""" else ""
                    val italicAttr = if (blk.isItalic) """ i="1"""" else ""
                    val algnAttr = when (blk.alignment) {
                        OfficeTextAlign.CENTER -> "ctr"
                        OfficeTextAlign.RIGHT -> "r"
                        OfficeTextAlign.LEFT -> "l"
                    }

                    append("<a:p>")
                    if (blk.isBullet) {
                        append("""<a:pPr marL="285750" indent="-228600" algn="l"><a:spcBef><a:spcPts val="400"/></a:spcBef><a:buChar char="•"/></a:pPr>""")
                    } else {
                        append("""<a:pPr algn="$algnAttr"><a:spcBef><a:spcPts val="${if (blk.isHeading) 900 else 500}"/></a:spcBef><a:buNone/></a:pPr>""")
                    }
                    append("""<a:r><a:rPr lang="en-US" sz="$szHundredths"$boldAttr$italicAttr><a:solidFill><a:srgbClr val="$colorHex"/></a:solidFill><a:latin typeface="Calibri"/></a:rPr>""")
                    append("""<a:t>${escapeXml(blk.text)}</a:t></a:r></a:p>""")
                }
                append("</p:txBody></p:sp>")
            }

            // Side-by-side embedded image(s) with symmetric vertical centering & clean inter-image gap
            if (hasImages) {
                val imgAreaLeft = if (bodyBlocks.isNotEmpty()) marginX + (contentWidth * 60L / 100L) else marginX
                val imgAreaWidth = if (bodyBlocks.isNotEmpty()) (contentWidth * 40L / 100L) else contentWidth
                val imgCount = slideMedia.size.coerceAtLeast(1)
                val gap = if (imgCount > 1) 160000L else 0L
                val boxH = ((bodyHeight - gap * (imgCount - 1)) / imgCount).coerceAtLeast(600000L)
                slideMedia.forEachIndexed { i, (rId, img) ->
                    val imgAspect = (img.widthPx.toFloat() / img.heightPx.coerceAtLeast(1).toFloat()).coerceAtLeast(0.1f)
                    val boxAspect = imgAreaWidth.toFloat() / boxH.toFloat()
                    val drawCx: Long
                    val drawCy: Long
                    if (imgAspect > boxAspect) {
                        drawCx = imgAreaWidth
                        drawCy = (imgAreaWidth / imgAspect).toLong().coerceAtLeast(100000L)
                    } else {
                        drawCy = boxH
                        drawCx = (boxH * imgAspect).toLong().coerceAtLeast(100000L)
                    }
                    val x = imgAreaLeft + (imgAreaWidth - drawCx) / 2L
                    val y = bodyTop + i * (boxH + gap) + (boxH - drawCy) / 2L
                    appendPptxPicture(
                        id = nextShapeId++,
                        name = "Picture ${page.pageIndex}_${i + 1}",
                        rId = rId,
                        x = x,
                        y = y,
                        cx = drawCx,
                        cy = drawCy
                    )
                }
            }

            // Clean right-aligned slide number footer aligned with the content right margin
            val footerW = 1371600L // 1.5 in
            val footerH = 274320L  // 0.3 in
            val footerX = slideCx - marginX - footerW
            val footerY = slideCy - 365760L
            append("""<p:sp><p:nvSpPr><p:cNvPr id="${nextShapeId++}" name="SlideFooter ${page.pageIndex}"/><p:cNvSpPr txBox="1"/><p:nvPr/></p:nvSpPr>""")
            append("""<p:spPr><a:xfrm><a:off x="$footerX" y="$footerY"/><a:ext cx="$footerW" cy="$footerH"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom><a:noFill/></p:spPr>""")
            append("""<p:txBody><a:bodyPr wrap="none" lIns="0" tIns="0" rIns="91440" bIns="0" anchor="ctr"/><a:lstStyle/>""")
            append("""<a:p><a:pPr algn="r"/><a:r><a:rPr lang="en-US" sz="1100"><a:solidFill><a:srgbClr val="64748B"/></a:solidFill><a:latin typeface="Calibri"/></a:rPr>""")
            append("""<a:t>${page.pageIndex}</a:t></a:r></a:p></p:txBody></p:sp>""")
        }

        append("</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sld>")
    }

    private fun StringBuilder.appendPptxPicture(
        id: Int,
        name: String,
        rId: String,
        x: Long,
        y: Long,
        cx: Long,
        cy: Long
    ) {
        append("""<p:pic><p:nvPicPr><p:cNvPr id="$id" name="${escapeXml(name)}"/><p:cNvPicPr><a:picLocks noChangeAspect="1"/></p:cNvPicPr><p:nvPr/></p:nvPicPr>""")
        append("""<p:blipFill><a:blip r:embed="$rId"/><a:stretch><a:fillRect/></a:stretch></p:blipFill>""")
        append("""<p:spPr><a:xfrm><a:off x="$x" y="$y"/><a:ext cx="$cx" cy="$cy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr></p:pic>""")
    }

    // =========================================================================
    // STANDARD OOXML TEMPLATE PARTS (DOCX STYLES/NUMBERING + PPTX THEME/NOTES)
    // =========================================================================

    private fun buildDocxStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:docDefaults>
    <w:rPrDefault><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri" w:cs="Calibri"/><w:sz w:val="22"/><w:szCs w:val="22"/><w:color w:val="1E293B"/></w:rPr></w:rPrDefault>
    <w:pPrDefault><w:pPr><w:spacing w:after="120" w:line="276" w:lineRule="auto"/></w:pPr></w:pPrDefault>
  </w:docDefaults>
  <w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/></w:style>
  <w:style w:type="paragraph" w:styleId="Heading1">
    <w:name w:val="heading 1"/><w:basedOn w:val="Normal"/><w:next w:val="Normal"/>
    <w:pPr><w:keepNext/><w:spacing w:before="280" w:after="120"/></w:pPr>
    <w:rPr><w:b/><w:color w:val="0F172A"/><w:sz w:val="36"/><w:szCs w:val="36"/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading2">
    <w:name w:val="heading 2"/><w:basedOn w:val="Normal"/><w:next w:val="Normal"/>
    <w:pPr><w:keepNext/><w:spacing w:before="220" w:after="80"/></w:pPr>
    <w:rPr><w:b/><w:color w:val="1E3A5F"/><w:sz w:val="28"/><w:szCs w:val="28"/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading3">
    <w:name w:val="heading 3"/><w:basedOn w:val="Normal"/><w:next w:val="Normal"/>
    <w:pPr><w:keepNext/><w:spacing w:before="180" w:after="60"/></w:pPr>
    <w:rPr><w:b/><w:color w:val="334155"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="ListParagraph">
    <w:name w:val="List Paragraph"/><w:basedOn w:val="Normal"/>
    <w:pPr><w:ind w:left="720"/><w:spacing w:after="80"/></w:pPr>
  </w:style>
</w:styles>"""

    private fun buildDocxNumberingXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:numbering xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:abstractNum w:abstractNumId="0">
    <w:lvl w:ilvl="0">
      <w:start w:val="1"/>
      <w:numFmt w:val="bullet"/>
      <w:lvlText w:val="•"/>
      <w:lvlJc w:val="left"/>
      <w:pPr><w:ind w:left="720" w:hanging="360"/></w:pPr>
    </w:lvl>
  </w:abstractNum>
  <w:num w:numId="1"><w:abstractNumId w:val="0"/></w:num>
</w:numbering>"""

    private fun buildPptxPresPropsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentationPr xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"/>"""

    private fun buildPptxViewPropsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:viewPr xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:normalViewPr><p:restoredLeft sz="15620"/><p:restoredTop sz="94660"/></p:normalViewPr>
  <p:slideViewPr><p:cSldViewPr><p:cViewPr varScale="1"><p:scale><a:sx n="100" d="100"/><a:sy n="100" d="100"/></p:scale><p:origin x="0" y="0"/></p:cViewPr></p:cSldViewPr></p:slideViewPr>
  <p:gridSpacing cx="72008" cy="72008"/>
</p:viewPr>"""

    private fun buildPptxTableStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<a:tblStyleLst xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" def="{5C22544A-7EE6-4342-B048-85BDC9FD1C3A}"/>"""

    private fun buildPptxThemeXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="Office Theme">
  <a:themeElements>
    <a:clrScheme name="Office">
      <a:dk1><a:sysClr val="windowText" lastClr="000000"/></a:dk1>
      <a:lt1><a:sysClr val="window" lastClr="FFFFFF"/></a:lt1>
      <a:dk2><a:srgbClr val="1F497D"/></a:dk2>
      <a:lt2><a:srgbClr val="EEECE1"/></a:lt2>
      <a:accent1><a:srgbClr val="2563EB"/></a:accent1>
      <a:accent2><a:srgbClr val="C0504D"/></a:accent2>
      <a:accent3><a:srgbClr val="9BBB59"/></a:accent3>
      <a:accent4><a:srgbClr val="8064A2"/></a:accent4>
      <a:accent5><a:srgbClr val="4BACC6"/></a:accent5>
      <a:accent6><a:srgbClr val="F79646"/></a:accent6>
      <a:hlink><a:srgbClr val="0000FF"/></a:hlink>
      <a:folHlink><a:srgbClr val="800080"/></a:folHlink>
    </a:clrScheme>
    <a:fontScheme name="Office">
      <a:majorFont><a:latin typeface="Calibri"/><a:ea typeface=""/><a:cs typeface=""/></a:majorFont>
      <a:minorFont><a:latin typeface="Calibri"/><a:ea typeface=""/><a:cs typeface=""/></a:minorFont>
    </a:fontScheme>
    <a:fmtScheme name="Office">
      <a:fillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:fillStyleLst>
      <a:lnStyleLst><a:ln w="9525"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln><a:ln w="25400"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln><a:ln w="38100"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln></a:lnStyleLst>
      <a:effectStyleLst><a:effectStyle><a:effectLst/></a:effectStyle><a:effectStyle><a:effectLst/></a:effectStyle><a:effectStyle><a:effectLst/></a:effectStyle></a:effectStyleLst>
      <a:bgFillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:bgFillStyleLst>
    </a:fmtScheme>
  </a:themeElements>
</a:theme>"""

    private fun buildPptxSlideMasterXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:bg><p:bgPr><a:solidFill><a:srgbClr val="FFFFFF"/></a:solidFill><a:effectLst/></p:bgPr></p:bg>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
    </p:spTree>
  </p:cSld>
  <p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/>
  <p:sldLayoutIdLst><p:sldLayoutId id="2147483649" r:id="rId1"/></p:sldLayoutIdLst>
</p:sldMaster>"""

    private fun buildPptxSlideMasterRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="../theme/theme1.xml"/>
</Relationships>"""

    private fun buildPptxSlideLayoutXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldLayout xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" type="blank" preserve="1">
  <p:cSld name="Blank">
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
    </p:spTree>
  </p:cSld>
  <p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>
</p:sldLayout>"""

    private fun buildPptxSlideLayoutRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="../slideMasters/slideMaster1.xml"/>
</Relationships>"""

    private fun buildPptxNotesMasterXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:notesMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
    </p:spTree>
  </p:cSld>
  <p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/>
</p:notesMaster>"""

    private fun buildPptxNotesMasterRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="../theme/theme1.xml"/>
</Relationships>"""

    private fun buildPptxNotesSlideXml(notesText: String, slideIndex: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<p:notes xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">""")
        append("<p:cSld><p:spTree>")
        append("""<p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>""")
        append("""<p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>""")
        // Explicit placeholder geometry for standard 6858000 x 9144000 EMU notes page
        append("""<p:sp><p:nvSpPr><p:cNvPr id="2" name="Slide Image Placeholder 1"/><p:cNvSpPr><a:spLocks noGrp="1" noRot="1" noChangeAspect="1"/></p:cNvSpPr><p:nvPr><p:ph type="sldImg"/></p:nvPr></p:nvSpPr><p:spPr><a:xfrm><a:off x="685800" y="685800"/><a:ext cx="5486400" cy="3086100"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr></p:sp>""")
        append("""<p:sp><p:nvSpPr><p:cNvPr id="3" name="Notes Placeholder 2"/><p:cNvSpPr><a:spLocks noGrp="1"/></p:cNvSpPr><p:nvPr><p:ph type="body" idx="1"/></p:nvPr></p:nvSpPr><p:spPr><a:xfrm><a:off x="685800" y="4114800"/><a:ext cx="5486400" cy="4343400"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr>""")
        append("""<p:txBody><a:bodyPr wrap="square" lIns="91440" tIns="45720" rIns="91440" bIns="45720"/><a:lstStyle/>""")
        val lines = notesText.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        for (line in lines) {
            append("""<a:p><a:pPr algn="l"/><a:r><a:rPr lang="en-US" sz="1200"/><a:t>${escapeXml(line)}</a:t></a:r></a:p>""")
        }
        append("</p:txBody></p:sp>")
        append("""<p:sp><p:nvSpPr><p:cNvPr id="4" name="Slide Number Placeholder 3"/><p:cNvSpPr><a:spLocks noGrp="1"/></p:cNvSpPr><p:nvPr><p:ph type="sldNum" sz="quarter" idx="10"/></p:nvPr></p:nvSpPr><p:spPr><a:xfrm><a:off x="4800600" y="8572500"/><a:ext cx="1371600" cy="365760"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr><p:txBody><a:bodyPr/><a:lstStyle/><a:p><a:pPr algn="r"/><a:fld id="{A1B2C3D4-0000-0000-0000-000000000001}" type="slidenum"><a:rPr lang="en-US" sz="1000"/><a:t>$slideIndex</a:t></a:fld></a:p></p:txBody></p:sp>""")
        append("</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:notes>")
    }

    private fun buildPptxNotesSlideRelsXml(slideIndex: Int): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/notesMaster" Target="../notesMasters/notesMaster1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="../slides/slide$slideIndex.xml"/>
</Relationships>"""

    private fun formatIsoUtc(timestampMs: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(timestampMs))
    }

    private fun putZipString(zos: ZipOutputStream, entryName: String, content: String) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    // =========================================================================
    // 3. UNIVERSAL RICH TEXT FORMAT (.RTF) COMPILER
    // =========================================================================

    /**
     * Generates a standards-compliant Rich Text Format 1.9 (.rtf) document with Unicode escaping,
     * headings, bold/italic styling, bullets, review comments, speaker notes, and optional page breaks.
     */
    internal fun writeRtfDocument(
        pages: List<StructuredOfficePage>,
        title: String,
        outFile: File,
        authorName: String = "ImposePrint",
        includeComments: Boolean = true,
        includeSpeakerNotes: Boolean = true,
        insertPageBreaks: Boolean = true
    ) {
        val safeTitle = title.ifBlank { "ImposePrint Document" }
        val rtf = buildString {
            append("""{\rtf1\ansi\ansicpg1252\deff0\nouicompat""")
            append("""{\fonttbl{\f0\fswiss\fcharset0 Calibri;}{\f1\fmodern\fcharset0 Courier New;}}""")
            append("""{\colortbl;\red15\green23\blue42;\red37\green99\blue235;\red71\green85\blue105;}""")
            append("""{\info{\title ${escapeRtf(safeTitle)}}""")
            if (authorName.isNotBlank()) {
                append("""{\author ${escapeRtf(authorName)}}""")
            }
            append("}\n")
            append("""\viewkind4\uc1\pard\sa160\sl276\slmult1\f0\fs22\cf1 """)
            // Document title header
            append("""\pard\sa200\b\fs34\cf2 ${escapeRtf(safeTitle)}\b0\fs22\cf1\par""")
            append("\n")

            pages.forEachIndexed { idx, page ->
                if (page.textBlocks.isNotEmpty()) {
                    for (block in page.textBlocks) {
                        val alignCmd = when (block.alignment) {
                            OfficeTextAlign.CENTER -> "\\qc"
                            OfficeTextAlign.RIGHT -> "\\qr"
                            OfficeTextAlign.LEFT -> "\\ql"
                        }
                        if (block.isHeading) {
                            val halfPt = when (block.headingLevel) {
                                1 -> 32
                                2 -> 28
                                else -> 24
                            }
                            append("""\pard$alignCmd\sb200\sa120\b\fs$halfPt\cf2 ${escapeRtf(block.text)}\b0\fs22\cf1\par""")
                        } else if (block.isBullet) {
                            val cleanBullet = block.text.replaceFirst(Regex("^[•\\-*▪▸◦]\\s*"), "")
                            append("""\pard\li360\fi-180\sa80\fs22\cf1 \u8226?  """)
                            if (block.isBold) append("\\b ")
                            if (block.isItalic) append("\\i ")
                            append(escapeRtf(cleanBullet))
                            if (block.isItalic) append("\\i0 ")
                            if (block.isBold) append("\\b0 ")
                            append("\\par")
                        } else {
                            val indentTwips = (block.indentFrac.coerceIn(0f, 0.3f) * 2880f).roundToInt()
                            val halfPt = (block.fontSizePt.coerceIn(9f, 22f) * 2f).roundToInt()
                            append("""\pard$alignCmd\li$indentTwips\sa120\fs$halfPt\cf1 """)
                            if (block.isBold) append("\\b ")
                            if (block.isItalic) append("\\i ")
                            append(escapeRtf(block.text))
                            if (block.isItalic) append("\\i0 ")
                            if (block.isBold) append("\\b0 ")
                            append("\\par")
                        }
                        append("\n")
                    }
                } else {
                    append("""\pard\sa120\i\cf3 [Page ${page.pageIndex}: ${escapeRtf(page.title)} — Image-based page]\i0\cf1\par""")
                    append("\n")
                }

                if (includeSpeakerNotes && page.speakerNotes.isNotBlank()) {
                    append("""\pard\li240\sb120\sa100\i\fs20\cf3 \b Speaker Notes:\b0  ${escapeRtf(page.speakerNotes)}\i0\fs22\cf1\par""")
                    append("\n")
                }

                if (includeComments) {
                    val activeComments = page.comments.filter { it.text.isNotBlank() }
                    if (activeComments.isNotEmpty()) {
                        append("""\pard\li240\sb80\sa60\b\fs20\cf3 Review Comments:\b0\par""")
                        for (c in activeComments) {
                            val status = if (c.isResolved) " [Resolved]" else ""
                            append("""\pard\li360\sa60\fs20\cf3 \u8226?  \b ${escapeRtf(c.author.ifBlank { "Reviewer" })}$status:\b0  ${escapeRtf(c.text.trim())}\par""")
                        }
                        append("\n")
                    }
                }

                if (insertPageBreaks && idx < pages.lastIndex) {
                    append("\\page\n")
                }
            }
            append("}")
        }

        FileOutputStream(outFile).use { out ->
            out.write(rtf.toByteArray(Charsets.US_ASCII))
            out.flush()
        }
    }

    internal fun escapeRtf(input: String): String {
        val sb = StringBuilder(input.length + 16)
        for (ch in input) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '{' -> sb.append("\\{")
                '}' -> sb.append("\\}")
                '\n' -> sb.append("\\line ")
                '\r' -> Unit
                '\t' -> sb.append("\\tab ")
                else -> {
                    val code = ch.code
                    if (code in 0x20..0x7E) {
                        sb.append(ch)
                    } else if (code > 0x7E) {
                        val signed16 = if (code > 32767) code - 65536 else code
                        sb.append("\\u").append(signed16).append('?')
                    }
                }
            }
        }
        return sb.toString()
    }

    private fun escapeXml(input: String): String = MultiFormatExporter.escapeXml(input)
}
