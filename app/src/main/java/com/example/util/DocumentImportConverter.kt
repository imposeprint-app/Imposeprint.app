package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Html
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.model.ExportFormat
import com.example.model.PageComment
import com.example.model.PageItem
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.charset.Charset
import java.util.UUID
import java.util.zip.ZipInputStream

/**
 * Converts multi-format office documents, presentations, spreadsheets, and text files
 * (.docx, .doc, .pptx, .ppt, .xlsx, .csv, .odt, .odp, .rtf, .txt, .md, .html, .xml, .json)
 * into crisp rendered [PageItem] pages backed by a generated multi-page PDF in cacheDir so
 * high-DPI export, Crop Studio, rotation, and OCR work seamlessly.
 */
object DocumentImportConverter {

    // Broad SAF MIME filter supporting PDFs, Word, PowerPoint, Excel, OpenDocument, text, and images.
    val SUPPORTED_DOCUMENT_MIME_TYPES: Array<String> = arrayOf(
        "application/pdf",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document", // .docx
        "application/msword",                                                     // .doc
        "application/vnd.openxmlformats-officedocument.presentationml.presentation", // .pptx
        "application/vnd.ms-powerpoint",                                          // .ppt
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",      // .xlsx
        "application/vnd.ms-excel",                                               // .xls
        "application/vnd.oasis.opendocument.text",                                // .odt
        "application/vnd.oasis.opendocument.presentation",                        // .odp
        "application/rtf",
        "text/rtf",
        "text/plain",
        "text/markdown",
        "text/csv",
        "text/tab-separated-values",
        "text/html",
        "application/json",
        "application/xml",
        "text/xml",
        "image/*",
        "application/octet-stream" // fallback for providers that don't tag .docx/.pptx/.md MIME types
    )

    private const val MAX_ZIP_ENTRIES = 600
    private const val MAX_DECOMPRESSED_BYTES = 24L * 1024L * 1024L // 24 MB zip-bomb safety cap
    private const val MAX_PAGES_PER_IMPORT = 120

    internal enum class DocTextAlign { LEFT, CENTER, RIGHT }

    internal data class DocBlock(
        val text: String,
        val isHeading: Boolean = false,
        val headingLevel: Int = 0,
        val isBullet: Boolean = false,
        val isBold: Boolean = false,
        val isCodeOrTable: Boolean = false,
        val imageBytes: ByteArray? = null,
        val alignment: DocTextAlign = DocTextAlign.LEFT
    )

    internal data class SlideContent(
        val slideNumber: Int,
        val title: String,
        val bullets: List<String>,
        val images: List<ByteArray> = emptyList(),
        val speakerNotes: String = ""
    )

    fun isConvertibleDocument(mimeType: String, fileName: String): Boolean {
        val lowerName = fileName.lowercase()
        val lowerMime = mimeType.lowercase()
        val convertibleExtensions = listOf(
            ".docx", ".doc", ".pptx", ".ppt", ".xlsx", ".xls",
            ".odt", ".odp", ".rtf", ".txt", ".md", ".markdown",
            ".csv", ".tsv", ".html", ".htm", ".xml", ".json", ".log"
        )
        if (convertibleExtensions.any { lowerName.endsWith(it) }) return true
        return lowerMime.contains("wordprocessingml") ||
            lowerMime.contains("msword") ||
            lowerMime.contains("presentationml") ||
            lowerMime.contains("ms-powerpoint") ||
            lowerMime.contains("spreadsheetml") ||
            lowerMime.contains("ms-excel") ||
            lowerMime.contains("opendocument") ||
            lowerMime.contains("rtf") ||
            lowerMime.startsWith("text/") ||
            lowerMime == "application/json" ||
            lowerMime == "application/xml"
    }

    suspend fun convertUriToPages(
        context: Context,
        uri: Uri,
        fileName: String,
        mimeType: String
    ): List<PageItem> {
        val rawBytes = readUriBytesCapped(context, uri, MAX_DECOMPRESSED_BYTES) ?: return emptyList()
        if (rawBytes.isEmpty()) return emptyList()

        val displayName = fileName.ifBlank { "Imported Document" }
        val lowerName = displayName.lowercase()
        val lowerMime = mimeType.lowercase()
        val isZipHeader = rawBytes.size >= 4 &&
            rawBytes[0] == 'P'.code.toByte() &&
            rawBytes[1] == 'K'.code.toByte() &&
            rawBytes[2] == 3.toByte() &&
            rawBytes[3] == 4.toByte()

        // 1. OOXML / ODF ZIP-based office files
        if (isZipHeader) {
            val entries = readZipEntriesSafe(rawBytes)
            when {
                entries.containsKey("word/document.xml") ||
                    lowerName.endsWith(".docx") ||
                    lowerMime.contains("wordprocessingml") -> {
                    val blocks = parseDocxEntries(entries)
                    if (blocks.isNotEmpty()) {
                        val importedComments = parseDocxComments(entries)
                        val renderedPages = renderBlocksToPages(context, displayName, blocks, isLandscape = false)
                        return if (importedComments.isNotEmpty() && renderedPages.isNotEmpty()) {
                            renderedPages.mapIndexed { idx, p ->
                                if (idx == 0) p.copy(comments = importedComments) else p
                            }
                        } else {
                            renderedPages
                        }
                    }
                }
                entries.keys.any { it.startsWith("ppt/slides/slide") && it.endsWith(".xml") } ||
                    lowerName.endsWith(".pptx") ||
                    lowerMime.contains("presentationml") -> {
                    val slides = parsePptxEntries(entries)
                    if (slides.isNotEmpty()) {
                        return renderSlidesToPages(context, displayName, slides)
                    }
                }
                entries.containsKey("xl/workbook.xml") ||
                    entries.keys.any { it.startsWith("xl/worksheets/sheet") } ||
                    lowerName.endsWith(".xlsx") ||
                    lowerMime.contains("spreadsheetml") -> {
                    val blocks = parseXlsxEntries(entries)
                    if (blocks.isNotEmpty()) {
                        return renderBlocksToPages(context, displayName, blocks, isLandscape = true)
                    }
                }
                entries.containsKey("content.xml") &&
                    (lowerName.endsWith(".odp") || lowerMime.contains("opendocument.presentation")) -> {
                    val slides = parseOdpEntries(entries)
                    if (slides.isNotEmpty()) {
                        return renderSlidesToPages(context, displayName, slides)
                    }
                }
                entries.containsKey("content.xml") -> {
                    val blocks = parseOdtEntries(entries)
                    if (blocks.isNotEmpty()) {
                        return renderBlocksToPages(context, displayName, blocks, isLandscape = false)
                    }
                }
            }
        }

        // 2. Legacy binary Office (.doc / .ppt / .xls) best-effort readable text + embedded image extraction
        if (lowerName.endsWith(".doc") || lowerName.endsWith(".ppt") || lowerName.endsWith(".xls") ||
            lowerMime.contains("msword") || lowerMime.contains("ms-powerpoint") || lowerMime.contains("ms-excel")
        ) {
            val extracted = extractReadableTextFromLegacyBinary(rawBytes)
            val embeddedImages = extractEmbeddedImagesFromLegacyBinary(rawBytes)
            if (extracted.isNotEmpty() || embeddedImages.isNotEmpty()) {
                val isSlideDeck = lowerName.endsWith(".ppt") || lowerMime.contains("ms-powerpoint")
                val blocks = buildList {
                    add(DocBlock(ExportFormat.stripKnownExtension(displayName), isHeading = true, headingLevel = 1))
                    extracted.forEach { add(DocBlock(it)) }
                    embeddedImages.forEach { add(DocBlock(text = "", imageBytes = it)) }
                }
                return renderBlocksToPages(context, displayName, blocks, isLandscape = isSlideDeck)
            }
        }

        // 3. RTF
        if (lowerName.endsWith(".rtf") || lowerMime.contains("rtf")) {
            val plain = stripRtfToPlainText(rawBytes.toString(Charsets.UTF_8))
            val blocks = plainTextToBlocks(ExportFormat.stripKnownExtension(displayName), plain)
            return renderBlocksToPages(context, displayName, blocks, isLandscape = false)
        }

        // 4. HTML (with inline base64 data-URI images preserved)
        if (lowerName.endsWith(".html") || lowerName.endsWith(".htm") || lowerMime.contains("html")) {
            val rawHtml = rawBytes.toString(Charsets.UTF_8)
            val spanned = Html.fromHtml(rawHtml, Html.FROM_HTML_MODE_COMPACT).toString()
            val htmlImages = extractHtmlInlineBase64Images(rawHtml)
            val blocks = plainTextToBlocks(ExportFormat.stripKnownExtension(displayName), spanned) +
                htmlImages.map { DocBlock(text = "", imageBytes = it) }
            return renderBlocksToPages(context, displayName, blocks, isLandscape = false)
        }

        // 5. CSV / TSV
        if (lowerName.endsWith(".csv") || lowerName.endsWith(".tsv") || lowerMime.contains("csv") || lowerMime.contains("tab-separated")) {
            val delimiter = if (lowerName.endsWith(".tsv") || lowerMime.contains("tab-separated")) '\t' else ','
            val blocks = parseDelimitedText(ExportFormat.stripKnownExtension(displayName), rawBytes.toString(Charsets.UTF_8), delimiter)
            return renderBlocksToPages(context, displayName, blocks, isLandscape = true)
        }

        // 6. Markdown / Plain Text / JSON / XML
        if (isConvertibleDocument(mimeType, displayName) || looksLikeUtf8Text(rawBytes)) {
            val text = rawBytes.toString(Charsets.UTF_8)
            val blocks = if (lowerName.endsWith(".md") || lowerName.endsWith(".markdown")) {
                parseMarkdownToBlocks(text)
            } else {
                plainTextToBlocks(ExportFormat.stripKnownExtension(displayName), text)
            }
            if (blocks.isNotEmpty()) {
                return renderBlocksToPages(context, displayName, blocks, isLandscape = false)
            }
        }

        return emptyList()
    }

    // =========================================================================
    // ZIP & OOXML PARSERS (Pure Android SDK — Zero Extra Dependencies)
    // =========================================================================

    private fun readUriBytesCapped(context: Context, uri: Uri, maxBytes: Long): ByteArray? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                readStreamCapped(input, maxBytes)
            }
        } catch (e: Exception) {
            AppLogger.w("DocumentImportConverter", "Handled import exception", e)
            null
        }
    }

    private fun readStreamCapped(input: InputStream, maxBytes: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = input.read(buf)
            if (read < 0) break
            if (read == 0) continue
            total += read
            if (total > maxBytes) break
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    internal fun readZipEntriesSafe(zipBytes: ByteArray): Map<String, ByteArray> {
        val entries = linkedMapOf<String, ByteArray>()
        var totalBytes = 0L
        var count = 0
        try {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                val buf = ByteArray(8192)
                while (count < MAX_ZIP_ENTRIES) {
                    val entry = zis.nextEntry ?: break
                    count++
                    val name = entry.name.replace('\\', '/').trimStart('/')
                    if (!entry.isDirectory && !name.contains("..")) {
                        val baos = ByteArrayOutputStream()
                        while (true) {
                            val r = zis.read(buf)
                            if (r <= 0) break
                            totalBytes += r
                            if (totalBytes > MAX_DECOMPRESSED_BYTES) {
                                return entries
                            }
                            baos.write(buf, 0, r)
                        }
                        entries[name] = baos.toByteArray()
                    }
                    zis.closeEntry()
                }
            }
        } catch (ignoredEx: Exception) {
            // Return whatever valid entries were already read
            com.example.util.AppLogger.d("DocumentImportConverter", "Ignored Exception", ignoredEx)
        }
        return entries
    }

    internal fun parseDocxEntries(entries: Map<String, ByteArray>): List<DocBlock> {
        val docXml = entries["word/document.xml"] ?: return emptyList()
        val relsMap = parseRelationships(entries["word/_rels/document.xml.rels"], baseDir = "word/")
        val blocks = mutableListOf<DocBlock>()

        try {
            val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
            val parser = factory.newPullParser()
            parser.setInput(ByteArrayInputStream(docXml), "UTF-8")

            var inParagraph = false
            var inTableRow = false
            val paragraphText = StringBuilder()
            val rowCells = mutableListOf<String>()
            val rowImages = mutableListOf<ByteArray>()
            var currentCellText = StringBuilder()
            var tableCellDepth = 0
            var isHeading = false
            var headingLevel = 0
            var isBullet = false
            var isBold = false
            var paragraphAlign = DocTextAlign.LEFT
            val paragraphImages = mutableListOf<ByteArray>()

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                val tag = parser.name ?: ""
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (tag) {
                            "tr" -> {
                                if (tableCellDepth == 0) {
                                    inTableRow = true
                                    rowCells.clear()
                                    rowImages.clear()
                                }
                            }
                            "tc" -> {
                                tableCellDepth++
                                if (tableCellDepth == 1) {
                                    currentCellText = StringBuilder()
                                }
                            }
                            "p" -> {
                                inParagraph = true
                                paragraphText.setLength(0)
                                isHeading = false
                                headingLevel = 0
                                isBullet = false
                                isBold = false
                                paragraphAlign = DocTextAlign.LEFT
                                paragraphImages.clear()
                            }
                            "pStyle" -> {
                                val styleVal = getAttrIgnoreNamespace(parser, "val") ?: ""
                                if (styleVal.contains("Heading", ignoreCase = true) ||
                                    styleVal.contains("Title", ignoreCase = true)
                                ) {
                                    isHeading = true
                                    headingLevel = styleVal.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 3) ?: 1
                                } else if (styleVal.contains("List", ignoreCase = true)) {
                                    isBullet = true
                                }
                            }
                            "jc" -> {
                                if (inParagraph) {
                                    val jcVal = (getAttrIgnoreNamespace(parser, "val") ?: "").lowercase()
                                    paragraphAlign = when (jcVal) {
                                        "center" -> DocTextAlign.CENTER
                                        "right", "end" -> DocTextAlign.RIGHT
                                        else -> DocTextAlign.LEFT
                                    }
                                }
                            }
                            "numPr" -> isBullet = true
                            "b" -> {
                                val valAttr = getAttrIgnoreNamespace(parser, "val")
                                if (valAttr == null || (valAttr != "0" && !valAttr.equals("false", true))) {
                                    isBold = true
                                }
                            }
                            "t" -> {
                                if (inParagraph) {
                                    val txt = safeNextText(parser)
                                    paragraphText.append(txt)
                                }
                            }
                            "tab" -> if (inParagraph) paragraphText.append("    ")
                            "br", "cr" -> if (inParagraph) paragraphText.append("\n")
                            "blip", "imagedata" -> {
                                val embedId = getAttrIgnoreNamespace(parser, "embed")
                                    ?: getAttrIgnoreNamespace(parser, "link")
                                    ?: getAttrIgnoreNamespace(parser, "id")
                                    ?: getAttrIgnoreNamespace(parser, "relid")
                                val targetPath = embedId?.let { relsMap[it] }
                                val imgBytes = targetPath?.let { entries[it] }
                                if (imgBytes != null && imgBytes.isNotEmpty()) {
                                    if (tableCellDepth > 0 && !inParagraph) {
                                        rowImages.add(imgBytes)
                                    } else {
                                        paragraphImages.add(imgBytes)
                                    }
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        when (tag) {
                            "p" -> {
                                val text = paragraphText.toString().trim()
                                if (tableCellDepth > 0) {
                                    if (text.isNotEmpty()) {
                                        if (currentCellText.isNotEmpty()) currentCellText.append(" ")
                                        currentCellText.append(text)
                                    }
                                    if (paragraphImages.isNotEmpty()) {
                                        rowImages.addAll(paragraphImages)
                                    }
                                } else {
                                    if (text.isNotEmpty()) {
                                        blocks.add(
                                            DocBlock(
                                                text = text,
                                                isHeading = isHeading,
                                                headingLevel = headingLevel,
                                                isBullet = isBullet,
                                                isBold = isBold,
                                                alignment = paragraphAlign
                                            )
                                        )
                                    }
                                    for (img in paragraphImages) {
                                        blocks.add(DocBlock(text = "", imageBytes = img))
                                    }
                                }
                                inParagraph = false
                            }
                            "tc" -> {
                                if (tableCellDepth > 0) {
                                    tableCellDepth--
                                    if (tableCellDepth == 0) {
                                        rowCells.add(currentCellText.toString().trim())
                                    }
                                }
                            }
                            "tr" -> {
                                if (tableCellDepth == 0) {
                                    if (inTableRow && rowCells.any { it.isNotEmpty() }) {
                                        blocks.add(
                                            DocBlock(
                                                text = rowCells.joinToString("  |  "),
                                                isCodeOrTable = true
                                            )
                                        )
                                    }
                                    if (inTableRow && rowImages.isNotEmpty()) {
                                        for (img in rowImages) {
                                            blocks.add(DocBlock(text = "", imageBytes = img))
                                        }
                                        rowImages.clear()
                                    }
                                    inTableRow = false
                                }
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            AppLogger.w("DocumentImportConverter", "Handled import exception", e)
        }
        return blocks
    }

    internal fun parsePptxEntries(entries: Map<String, ByteArray>): List<SlideContent> {
        val slideRegex = Regex("^ppt/slides/slide(\\d+)\\.xml$")
        val slideEntries = entries.keys
            .mapNotNull { path ->
                val match = slideRegex.matchEntire(path) ?: return@mapNotNull null
                val num = match.groupValues[1].toIntOrNull() ?: return@mapNotNull null
                num to path
            }
            .sortedBy { it.first }

        val slides = mutableListOf<SlideContent>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }

        for ((slideNum, slidePath) in slideEntries) {
            val xmlBytes = entries[slidePath] ?: continue
            val relsPath = "ppt/slides/_rels/slide${slideNum}.xml.rels"
            val relsMap = parseRelationships(entries[relsPath], baseDir = "ppt/slides/")

            val paragraphs = mutableListOf<String>()
            val slideImages = mutableListOf<ByteArray>()

            try {
                val parser = factory.newPullParser()
                parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
                val currentPara = StringBuilder()
                var inPara = false

                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT) {
                    val tag = parser.name ?: ""
                    when (eventType) {
                        XmlPullParser.START_TAG -> {
                            when (tag) {
                                "p" -> {
                                    inPara = true
                                    currentPara.setLength(0)
                                }
                                "t" -> {
                                    if (inPara) currentPara.append(safeNextText(parser))
                                }
                                "br" -> if (inPara) currentPara.append("\n")
                                "blip", "imagedata" -> {
                                    val embedId = getAttrIgnoreNamespace(parser, "embed")
                                        ?: getAttrIgnoreNamespace(parser, "link")
                                        ?: getAttrIgnoreNamespace(parser, "id")
                                        ?: getAttrIgnoreNamespace(parser, "relid")
                                    val targetPath = embedId?.let { relsMap[it] }
                                    val imgBytes = targetPath?.let { entries[it] }
                                    if (imgBytes != null && imgBytes.isNotEmpty()) {
                                        slideImages.add(imgBytes)
                                    }
                                }
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            if (tag == "p" && inPara) {
                                val text = currentPara.toString().trim()
                                if (text.isNotEmpty()) paragraphs.add(text)
                                inPara = false
                            }
                        }
                    }
                    eventType = parser.next()
                }
            } catch (e: Exception) {
                AppLogger.w("DocumentImportConverter", "Handled import exception", e)
            }

            val title = paragraphs.firstOrNull() ?: "Slide $slideNum"
            val bullets = if (paragraphs.size > 1) paragraphs.drop(1) else emptyList()
            val notesText = parsePptxSlideNotes(entries, slideNum, relsMap)
            slides.add(
                SlideContent(
                    slideNumber = slideNum,
                    title = title,
                    bullets = bullets,
                    images = slideImages,
                    speakerNotes = notesText
                )
            )
        }
        return slides
    }

    /**
     * Creates a secure XML DOM document builder (works identically on Android API 26–36 and JVM tests).
     */
    private fun parseXmlDomSafe(xmlBytes: ByteArray): org.w3c.dom.Document? {
        return try {
            val dbf = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }.onFailure { com.example.util.AppLogger.d("DocumentImportConverter", "Operation failed", it) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }.onFailure { com.example.util.AppLogger.d("DocumentImportConverter", "Operation failed", it) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }.onFailure { com.example.util.AppLogger.d("DocumentImportConverter", "Operation failed", it) }
            }
            dbf.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
        } catch (_: Throwable) {
            null
        }
    }

    private fun getDomAttrIgnoreNamespace(el: org.w3c.dom.Element, localName: String): String? {
        val attrs = el.attributes ?: return null
        for (i in 0 until attrs.length) {
            val item = attrs.item(i) ?: continue
            val name = item.localName ?: item.nodeName?.substringAfter(':') ?: item.nodeName
            if (name.equals(localName, ignoreCase = true)) {
                return item.nodeValue
            }
        }
        return null
    }

    /**
     * Parses Google Docs / Microsoft Word comments from `word/comments.xml` so imported
     * DOCX files preserve review threads inside Page Weaver.
     */
    internal fun parseDocxComments(entries: Map<String, ByteArray>): List<PageComment> {
        val commentsXml = entries["word/comments.xml"] ?: return emptyList()
        val dom = parseXmlDomSafe(commentsXml) ?: return emptyList()
        val results = mutableListOf<PageComment>()
        val commentNodes = dom.getElementsByTagNameNS("*", "comment")
        for (i in 0 until commentNodes.length) {
            val el = commentNodes.item(i) as? org.w3c.dom.Element ?: continue
            val author = getDomAttrIgnoreNamespace(el, "author")?.takeIf { it.isNotBlank() } ?: "Reviewer"
            val paraNodes = el.getElementsByTagNameNS("*", "p")
            val paras = mutableListOf<String>()
            for (pIdx in 0 until paraNodes.length) {
                val pEl = paraNodes.item(pIdx) as? org.w3c.dom.Element ?: continue
                val tNodes = pEl.getElementsByTagNameNS("*", "t")
                val line = StringBuilder()
                for (tIdx in 0 until tNodes.length) {
                    line.append(tNodes.item(tIdx)?.textContent ?: "")
                }
                val trimmedLine = line.toString().trim()
                if (trimmedLine.isNotEmpty()) paras.add(trimmedLine)
            }
            val raw = paras.joinToString("\n").trim()
            if (raw.isNotEmpty()) {
                val resolved = raw.startsWith("[Resolved]", ignoreCase = true)
                val cleaned = if (resolved) {
                    raw.replaceFirst(Regex("^\\[Resolved]\\s*", RegexOption.IGNORE_CASE), "").trim()
                } else {
                    raw
                }
                if (cleaned.isNotEmpty()) {
                    results.add(
                        PageComment(
                            author = author,
                            text = cleaned,
                            isResolved = resolved
                        )
                    )
                }
            }
        }
        return results
    }

    /**
     * Parses PowerPoint / Google Slides speaker notes for [slideNum] from `ppt/notesSlides/notesSlideN.xml`
     * (or via the slide's `.rels` target), skipping slide-number placeholder fields.
     */
    internal fun parsePptxSlideNotes(
        entries: Map<String, ByteArray>,
        slideNum: Int,
        slideRelsMap: Map<String, String> = emptyMap()
    ): String {
        val relTarget = slideRelsMap.values.firstOrNull { it.contains("notesSlides/", ignoreCase = true) }
        val notesPath = relTarget ?: "ppt/notesSlides/notesSlide$slideNum.xml"
        val notesXml = entries[notesPath] ?: return ""
        val dom = parseXmlDomSafe(notesXml) ?: return ""
        val paragraphs = mutableListOf<String>()
        val shapeNodes = dom.getElementsByTagNameNS("*", "sp")
        for (sIdx in 0 until shapeNodes.length) {
            val spEl = shapeNodes.item(sIdx) as? org.w3c.dom.Element ?: continue
            val phNodes = spEl.getElementsByTagNameNS("*", "ph")
            var skipShape = false
            for (phIdx in 0 until phNodes.length) {
                val phEl = phNodes.item(phIdx) as? org.w3c.dom.Element ?: continue
                val phType = getDomAttrIgnoreNamespace(phEl, "type") ?: ""
                if (phType.equals("sldNum", ignoreCase = true) || phType.equals("sldImg", ignoreCase = true)) {
                    skipShape = true
                    break
                }
            }
            if (skipShape) continue

            val pNodes = spEl.getElementsByTagNameNS("*", "p")
            for (pIdx in 0 until pNodes.length) {
                val pEl = pNodes.item(pIdx) as? org.w3c.dom.Element ?: continue
                val line = StringBuilder()
                val tNodes = pEl.getElementsByTagNameNS("*", "t")
                for (tIdx in 0 until tNodes.length) {
                    val tNode = tNodes.item(tIdx) ?: continue
                    // Skip text inside <a:fld> slide-number fields
                    var parent = tNode.parentNode
                    var insideField = false
                    while (parent != null && parent !== pEl) {
                        val pLocal = parent.localName ?: parent.nodeName?.substringAfter(':')
                        if (pLocal == "fld") {
                            insideField = true
                            break
                        }
                        parent = parent.parentNode
                    }
                    if (!insideField) {
                        line.append(tNode.textContent ?: "")
                    }
                }
                val trimmed = line.toString().trim()
                if (trimmed.isNotEmpty()) paragraphs.add(trimmed)
            }
        }
        return paragraphs.joinToString("\n").trim()
    }

    internal fun parseXlsxEntries(entries: Map<String, ByteArray>): List<DocBlock> {
        val sharedStrings = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }

        entries["xl/sharedStrings.xml"]?.let { ssBytes ->
            try {
                val parser = factory.newPullParser()
                parser.setInput(ByteArrayInputStream(ssBytes), "UTF-8")
                val siText = StringBuilder()
                var inSi = false
                var ev = parser.eventType
                while (ev != XmlPullParser.END_DOCUMENT) {
                    val tag = parser.name ?: ""
                    if (ev == XmlPullParser.START_TAG && tag == "si") {
                        inSi = true
                        siText.setLength(0)
                    } else if (ev == XmlPullParser.START_TAG && tag == "t" && inSi) {
                        siText.append(safeNextText(parser))
                    } else if (ev == XmlPullParser.END_TAG && tag == "si") {
                        sharedStrings.add(siText.toString())
                        inSi = false
                    }
                    ev = parser.next()
                }
            } catch (e: Exception) {
                AppLogger.d("DocumentImportConverter", "Failed parsing XLSX sharedStrings.xml", e)
            }
        }

        val sheetRegex = Regex("^xl/worksheets/sheet(\\d+)\\.xml$")
        val sheetPaths = entries.keys
            .mapNotNull { path ->
                val num = sheetRegex.matchEntire(path)?.groupValues?.get(1)?.toIntOrNull() ?: return@mapNotNull null
                num to path
            }
            .sortedBy { it.first }

        val blocks = mutableListOf<DocBlock>()
        for ((sheetNum, path) in sheetPaths) {
            val xml = entries[path] ?: continue
            blocks.add(DocBlock("Sheet $sheetNum", isHeading = true, headingLevel = 1))
            try {
                val parser = factory.newPullParser()
                parser.setInput(ByteArrayInputStream(xml), "UTF-8")
                var ev = parser.eventType
                val rowValues = mutableListOf<String>()
                var cellType = ""
                val currentValue = StringBuilder()
                while (ev != XmlPullParser.END_DOCUMENT) {
                    val tag = parser.name ?: ""
                    when (ev) {
                        XmlPullParser.START_TAG -> when (tag) {
                            "row" -> rowValues.clear()
                            "c" -> {
                                cellType = getAttrIgnoreNamespace(parser, "t") ?: ""
                                currentValue.setLength(0)
                            }
                            "v" -> {
                                val raw = safeNextText(parser)
                                currentValue.setLength(0)
                                currentValue.append(
                                    if (cellType == "s") {
                                        raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: raw
                                    } else raw
                                )
                            }
                            "t" -> {
                                currentValue.append(safeNextText(parser))
                            }
                        }
                        XmlPullParser.END_TAG -> when (tag) {
                            "c" -> rowValues.add(currentValue.toString().trim())
                            "row" -> {
                                if (rowValues.any { it.isNotEmpty() }) {
                                    blocks.add(DocBlock(rowValues.joinToString("  |  "), isCodeOrTable = true))
                                }
                            }
                        }
                    }
                    ev = parser.next()
                }
            } catch (e: Exception) {
                AppLogger.d("DocumentImportConverter", "Failed parsing XLSX worksheet $path", e)
            }
        }
        return blocks
    }

    private fun parseOdtEntries(entries: Map<String, ByteArray>): List<DocBlock> {
        val xml = entries["content.xml"] ?: return emptyList()
        val blocks = mutableListOf<DocBlock>()
        try {
            val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
            val parser = factory.newPullParser()
            parser.setInput(ByteArrayInputStream(xml), "UTF-8")
            var ev = parser.eventType
            val buf = StringBuilder()
            var inPara = false
            var isHeading = false
            while (ev != XmlPullParser.END_DOCUMENT) {
                val tag = parser.name ?: ""
                when (ev) {
                    XmlPullParser.START_TAG -> {
                        if (tag == "p" || tag == "h") {
                            inPara = true
                            isHeading = tag == "h"
                            buf.setLength(0)
                        } else if (tag == "image") {
                            val href = getAttrIgnoreNamespace(parser, "href")?.trimStart('/')
                            val imgBytes = href?.let { entries[it] }
                            if (imgBytes != null && imgBytes.isNotEmpty()) {
                                blocks.add(DocBlock(text = "", imageBytes = imgBytes))
                            }
                        }
                    }
                    XmlPullParser.TEXT -> if (inPara) buf.append(parser.text ?: "")
                    XmlPullParser.END_TAG -> {
                        if ((tag == "p" || tag == "h") && inPara) {
                            val text = buf.toString().trim()
                            if (text.isNotEmpty()) {
                                blocks.add(DocBlock(text, isHeading = isHeading, headingLevel = if (isHeading) 1 else 0))
                            }
                            inPara = false
                        }
                    }
                }
                ev = parser.next()
            }
        } catch (e: Exception) {
            AppLogger.d("DocumentImportConverter", "Failed parsing ODT content.xml", e)
        }
        return blocks
    }

    private fun parseOdpEntries(entries: Map<String, ByteArray>): List<SlideContent> {
        val xml = entries["content.xml"] ?: return emptyList()
        val slides = mutableListOf<SlideContent>()
        try {
            val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
            val parser = factory.newPullParser()
            parser.setInput(ByteArrayInputStream(xml), "UTF-8")
            var ev = parser.eventType
            var slideIdx = 0
            val slideLines = mutableListOf<String>()
            val slideImages = mutableListOf<ByteArray>()
            val buf = StringBuilder()
            var inPage = false
            var inPara = false
            while (ev != XmlPullParser.END_DOCUMENT) {
                val tag = parser.name ?: ""
                when (ev) {
                    XmlPullParser.START_TAG -> {
                        if (tag == "page") {
                            inPage = true
                            slideIdx++
                            slideLines.clear()
                            slideImages.clear()
                        } else if (inPage && (tag == "p" || tag == "h")) {
                            inPara = true
                            buf.setLength(0)
                        } else if (inPage && tag == "image") {
                            val href = getAttrIgnoreNamespace(parser, "href")?.trimStart('/')
                            val imgBytes = href?.let { entries[it] }
                            if (imgBytes != null && imgBytes.isNotEmpty()) {
                                slideImages.add(imgBytes)
                            }
                        }
                    }
                    XmlPullParser.TEXT -> if (inPara) buf.append(parser.text ?: "")
                    XmlPullParser.END_TAG -> {
                        if (inPara && (tag == "p" || tag == "h")) {
                            val txt = buf.toString().trim()
                            if (txt.isNotEmpty()) slideLines.add(txt)
                            inPara = false
                        } else if (tag == "page" && inPage) {
                            val title = slideLines.firstOrNull() ?: "Slide $slideIdx"
                            slides.add(
                                SlideContent(
                                    slideNumber = slideIdx,
                                    title = title,
                                    bullets = slideLines.drop(1),
                                    images = slideImages.toList()
                                )
                            )
                            inPage = false
                        }
                    }
                }
                ev = parser.next()
            }
        } catch (e: Exception) {
            AppLogger.d("DocumentImportConverter", "Failed parsing ODP content.xml", e)
        }
        return slides
    }

    private fun parseRelationships(relsXml: ByteArray?, baseDir: String): Map<String, String> {
        if (relsXml == null) return emptyMap()
        val map = mutableMapOf<String, String>()
        try {
            val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
            val parser = factory.newPullParser()
            parser.setInput(ByteArrayInputStream(relsXml), "UTF-8")
            var ev = parser.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG && parser.name == "Relationship") {
                    val id = getAttrIgnoreNamespace(parser, "Id")
                    val target = getAttrIgnoreNamespace(parser, "Target")
                    if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                        map[id] = normalizeZipPath(baseDir, target)
                    }
                }
                ev = parser.next()
            }
        } catch (e: Exception) {
            AppLogger.d("DocumentImportConverter", "Failed parsing Office relationships XML", e)
        }
        return map
    }

    private fun normalizeZipPath(baseDir: String, target: String): String {
        val raw = if (target.startsWith("/")) target.trimStart('/') else "$baseDir$target"
        val stack = ArrayDeque<String>()
        for (part in raw.split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> if (stack.isNotEmpty()) stack.removeLast()
                else -> stack.addLast(part)
            }
        }
        return stack.joinToString("/")
    }

    private fun getAttrIgnoreNamespace(parser: XmlPullParser, localName: String): String? {
        for (i in 0 until parser.attributeCount) {
            if (parser.getAttributeName(i).equals(localName, ignoreCase = true)) {
                return parser.getAttributeValue(i)
            }
        }
        return null
    }

    private fun safeNextText(parser: XmlPullParser): String {
        return try {
            parser.nextText() ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    // =========================================================================
    // TEXT / RTF / MARKDOWN / CSV / LEGACY OFFICE PARSERS
    // =========================================================================

    private fun plainTextToBlocks(title: String, text: String): List<DocBlock> {
        val blocks = mutableListOf<DocBlock>()
        if (title.isNotBlank()) {
            blocks.add(DocBlock(title, isHeading = true, headingLevel = 1))
        }
        text.replace("\r\n", "\n").replace('\r', '\n')
            .split("\n")
            .forEach { rawLine ->
                val trimmed = rawLine.trimEnd()
                if (trimmed.isNotBlank()) {
                    blocks.add(DocBlock(trimmed))
                } else {
                    blocks.add(DocBlock("")) // vertical spacer
                }
            }
        return blocks
    }

    private fun parseMarkdownToBlocks(markdown: String): List<DocBlock> {
        val blocks = mutableListOf<DocBlock>()
        markdown.replace("\r\n", "\n").replace('\r', '\n').split("\n").forEach { rawLine ->
            val line = rawLine.trimEnd()
            when {
                line.startsWith("### ") -> blocks.add(DocBlock(line.removePrefix("### ").trim(), isHeading = true, headingLevel = 3))
                line.startsWith("## ") -> blocks.add(DocBlock(line.removePrefix("## ").trim(), isHeading = true, headingLevel = 2))
                line.startsWith("# ") -> blocks.add(DocBlock(line.removePrefix("# ").trim(), isHeading = true, headingLevel = 1))
                line.startsWith("- ") || line.startsWith("* ") -> blocks.add(DocBlock(line.drop(2).trim(), isBullet = true))
                else -> blocks.add(DocBlock(line.replace("**", "").replace("__", "")))
            }
        }
        return blocks
    }

    internal fun splitDelimitedLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length && line[i + 1] == '"') {
                        field.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when {
                    ch == '"' && field.isBlank() -> {
                        field.setLength(0)
                        inQuotes = true
                    }
                    ch == delimiter -> {
                        result.add(field.toString().trim())
                        field.setLength(0)
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }
        result.add(field.toString().trim())
        return result
    }

    private fun parseDelimitedText(title: String, content: String, delimiter: Char): List<DocBlock> {
        val blocks = mutableListOf<DocBlock>()
        blocks.add(DocBlock(title, isHeading = true, headingLevel = 1))
        content.replace("\r\n", "\n").replace('\r', '\n').split("\n").forEachIndexed { idx, line ->
            if (line.isBlank()) return@forEachIndexed
            val cols = splitDelimitedLine(line, delimiter)
            blocks.add(
                DocBlock(
                    text = cols.joinToString("  |  "),
                    isBold = idx == 0,
                    isCodeOrTable = true
                )
            )
        }
        return blocks
    }

    private fun stripRtfToPlainText(rtf: String): String {
        val withoutHex = rtf.replace(Regex("\\\\'[0-9a-fA-F]{2}"), " ")
        val withNewlines = withoutHex
            .replace("\\par", "\n")
            .replace("\\line", "\n")
            .replace("\\tab", "    ")
        return withNewlines
            .replace(Regex("\\\\[a-zA-Z]+-?\\d* ?"), "")
            .replace("{", "")
            .replace("}", "")
            .trim()
    }

    private fun extractReadableTextFromLegacyBinary(bytes: ByteArray): List<String> {
        // Legacy .doc/.ppt often store UTF-16LE runs or ASCII runs. Extract longest clean runs.
        val utf16Runs = mutableListOf<String>()
        val utf16Text = String(bytes, Charset.forName("UTF-16LE"))
        val utf16Regex = Regex("[\\p{L}\\p{N}\\p{P} \\t]{16,}")
        utf16Regex.findAll(utf16Text).forEach { match ->
            val candidate = match.value.trim()
            if (candidate.count { it.isLetter() } >= 8 && !candidate.contains("Root Entry")) {
                utf16Runs.add(candidate)
            }
        }
        if (utf16Runs.size >= 2) return utf16Runs.distinct().take(400)

        val asciiText = String(bytes, Charsets.ISO_8859_1)
        val asciiRegex = Regex("[A-Za-z0-9 ,.;:!?()'\"\\-/%\\$@#]{18,}")
        return asciiRegex.findAll(asciiText)
            .map { it.value.trim() }
            .filter { it.count { ch -> ch.isLetter() } >= 8 && !it.startsWith("Microsoft") && !it.contains("Times New Roman") }
            .distinct()
            .take(400)
            .toList()
    }

    /**
     * Carves embedded PNG and JPEG image payloads out of legacy binary `.doc` / `.ppt` OLE containers
     * so imported office files keep their original visual assets alongside extracted vector text.
     */
    internal fun extractEmbeddedImagesFromLegacyBinary(bytes: ByteArray, maxImages: Int = 24): List<ByteArray> {
        if (bytes.size < 64) return emptyList()
        val found = mutableListOf<ByteArray>()
        var i = 0
        val limit = bytes.size - 12
        while (i < limit && found.size < maxImages) {
            val b0 = bytes[i].toInt() and 0xFF
            // PNG signature: 89 50 4E 47 0D 0A 1A 0A ... IEND AE 42 60 82
            if (b0 == 0x89 &&
                bytes[i + 1] == 0x50.toByte() &&
                bytes[i + 2] == 0x4E.toByte() &&
                bytes[i + 3] == 0x47.toByte() &&
                bytes[i + 4] == 0x0D.toByte() &&
                bytes[i + 5] == 0x0A.toByte() &&
                bytes[i + 6] == 0x1A.toByte() &&
                bytes[i + 7] == 0x0A.toByte()
            ) {
                var endIdx = -1
                val maxEnd = minOf(bytes.size - 12, i + 4_500_000)
                var j = i + 16
                while (j <= maxEnd) {
                    if (bytes[j] == 0x49.toByte() &&
                        bytes[j + 1] == 0x45.toByte() &&
                        bytes[j + 2] == 0x4E.toByte() &&
                        bytes[j + 3] == 0x44.toByte() &&
                        bytes[j + 4] == 0xAE.toByte() &&
                        bytes[j + 5] == 0x42.toByte() &&
                        bytes[j + 6] == 0x60.toByte() &&
                        bytes[j + 7] == 0x82.toByte()
                    ) {
                        endIdx = j + 8
                        break
                    }
                    j++
                }
                if (endIdx in (i + 64)..(i + 4_500_000)) {
                    found.add(bytes.copyOfRange(i, endIdx))
                    i = endIdx
                    continue
                }
            } else if (b0 == 0xFF &&
                bytes[i + 1] == 0xD8.toByte() &&
                bytes[i + 2] == 0xFF.toByte()
            ) {
                var endIdx = -1
                val maxEnd = minOf(bytes.size - 2, i + 4_500_000)
                var j = i + 20
                while (j <= maxEnd) {
                    if (bytes[j] == 0xFF.toByte() && bytes[j + 1] == 0xD9.toByte()) {
                        endIdx = j + 2
                        break
                    }
                    j++
                }
                if (endIdx in (i + 128)..(i + 4_500_000)) {
                    found.add(bytes.copyOfRange(i, endIdx))
                    i = endIdx
                    continue
                }
            }
            i++
        }
        return found
    }

    private fun extractHtmlInlineBase64Images(html: String, maxImages: Int = 24): List<ByteArray> {
        val regex = Regex("""data:image/(?:png|jpe?g|webp);base64,([A-Za-z0-9+/=\r\n]+)""", RegexOption.IGNORE_CASE)
        val out = mutableListOf<ByteArray>()
        for (match in regex.findAll(html)) {
            if (out.size >= maxImages) break
            val b64 = match.groupValues.getOrNull(1)?.replace(Regex("\\s+"), "") ?: continue
            if (b64.length < 32) continue
            val decoded = runCatching { android.util.Base64.decode(b64, android.util.Base64.DEFAULT) }.onFailure { com.example.util.AppLogger.d("DocumentImportConverter", "Operation failed", it) }.getOrNull()
            if (decoded != null && decoded.size >= 32) {
                out.add(decoded)
            }
        }
        return out
    }

    private fun looksLikeUtf8Text(bytes: ByteArray): Boolean {
        val sampleLen = minOf(bytes.size, 1024)
        var nonPrintable = 0
        for (i in 0 until sampleLen) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) return false
            if (b < 9 || (b in 14..31)) nonPrintable++
        }
        return nonPrintable < sampleLen / 10
    }

    // =========================================================================
    // TRUE NATIVE PDF-CODE COMPILER (WORD / OFFICE / TEXT -> VECTOR PDF)
    // =========================================================================

    private class NativePdfFontResolver(private val doc: com.tom_roush.pdfbox.pdmodel.PDDocument) {
        private val unicodeRegular by lazy {
            tryLoadTtf(listOf("/system/fonts/Roboto-Regular.ttf", "/system/fonts/DroidSans.ttf"))
                ?: com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA
        }
        private val unicodeBold by lazy {
            tryLoadTtf(listOf("/system/fonts/Roboto-Bold.ttf", "/system/fonts/DroidSans-Bold.ttf"))
                ?: com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA_BOLD
        }
        private val unicodeMono by lazy {
            tryLoadTtf(listOf("/system/fonts/DroidSansMono.ttf", "/system/fonts/RobotoMono-Regular.ttf"))
                ?: com.tom_roush.pdfbox.pdmodel.font.PDType1Font.COURIER
        }

        private fun tryLoadTtf(paths: List<String>): com.tom_roush.pdfbox.pdmodel.font.PDFont? {
            for (path in paths) {
                val f = File(path)
                if (f.exists() && f.isFile && f.canRead()) {
                    val loaded = runCatching {
                        com.tom_roush.pdfbox.pdmodel.font.PDType0Font.load(doc, f)
                    }.onFailure { com.example.util.AppLogger.d("DocumentImportConverter", "Operation failed", it) }.getOrNull()
                    if (loaded != null) return loaded
                }
            }
            return null
        }

        fun resolve(text: String, isBold: Boolean, isMono: Boolean): com.tom_roush.pdfbox.pdmodel.font.PDFont {
            if (PdfCodeOptimizer.canEncodeWithWinAnsi(text)) {
                return when {
                    isMono -> com.tom_roush.pdfbox.pdmodel.font.PDType1Font.COURIER
                    isBold -> com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA_BOLD
                    else -> com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA
                }
            }
            return when {
                isMono -> unicodeMono
                isBold -> unicodeBold
                else -> unicodeRegular
            }
        }
    }

    private fun sanitizePdfLine(text: String): String {
        return text
            .replace("\r", " ")
            .replace("\t", "    ")
            .replace("…", "...")
            .replace("•", "-")
            .replace("—", "--")
            .replace("–", "-")
            .replace("\u2018", "'")
            .replace("\u2019", "'")
            .replace("\u201C", "\"")
            .replace("\u201D", "\"")
            .replace("\u00A0", " ")
    }

    private fun safeMeasurePdfWidth(
        font: com.tom_roush.pdfbox.pdmodel.font.PDFont,
        text: String,
        fontSize: Float
    ): Float {
        if (text.isEmpty()) return 0f
        return try {
            (font.getStringWidth(text) / 1000f) * fontSize
        } catch (_: Throwable) {
            text.length * fontSize * 0.52f
        }
    }

    internal fun wrapTextToPdfLines(
        text: String,
        font: com.tom_roush.pdfbox.pdmodel.font.PDFont,
        fontSize: Float,
        maxWidthPt: Float,
        preserveWhitespace: Boolean = false
    ): List<String> = wrapTextLines(
        text = text,
        maxWidthPt = maxWidthPt,
        preserveWhitespace = preserveWhitespace,
        measureWidth = { s -> safeMeasurePdfWidth(font, s, fontSize) }
    )

    internal fun wrapTextLines(
        text: String,
        maxWidthPt: Float,
        preserveWhitespace: Boolean = false,
        measureWidth: (String) -> Float
    ): List<String> {
        val safeMax = maxWidthPt.coerceAtLeast(36f)
        val result = mutableListOf<String>()
        val paragraphs = text.split('\n')
        for (para in paragraphs) {
            val cleaned = sanitizePdfLine(para)
            if (cleaned.isEmpty()) {
                result.add("")
                continue
            }
            if (preserveWhitespace) {
                // Preserve exact column spacing in CSV/XLSX tables & code blocks
                if (measureWidth(cleaned) <= safeMax) {
                    result.add(cleaned)
                } else {
                    var chunk = StringBuilder()
                    for (ch in cleaned) {
                        chunk.append(ch)
                        if (measureWidth(chunk.toString()) > safeMax && chunk.length > 1) {
                            result.add(chunk.substring(0, chunk.length - 1))
                            chunk = StringBuilder().append(ch)
                        }
                    }
                    if (chunk.isNotEmpty()) result.add(chunk.toString())
                }
                continue
            }
            val words = cleaned.split(' ')
            val line = StringBuilder()
            for (word in words) {
                if (word.isEmpty()) continue
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (measureWidth(candidate) <= safeMax) {
                    if (line.isNotEmpty()) line.append(' ')
                    line.append(word)
                } else {
                    if (line.isNotEmpty()) {
                        result.add(line.toString())
                        line.clear()
                    }
                    if (measureWidth(word) <= safeMax) {
                        line.append(word)
                    } else {
                        // Break extra-long word/URL cleanly across lines
                        var chunk = StringBuilder()
                        for (ch in word) {
                            chunk.append(ch)
                            if (measureWidth(chunk.toString()) > safeMax && chunk.length > 1) {
                                result.add(chunk.substring(0, chunk.length - 1))
                                chunk = StringBuilder().append(ch)
                            }
                        }
                        if (chunk.isNotEmpty()) line.append(chunk)
                    }
                }
            }
            if (line.isNotEmpty()) result.add(line.toString())
        }
        return if (result.isEmpty()) listOf("") else result
    }

    private fun drawPdfTextLineSafe(
        cs: com.tom_roush.pdfbox.pdmodel.PDPageContentStream,
        font: com.tom_roush.pdfbox.pdmodel.font.PDFont,
        fontSize: Float,
        text: String,
        x: Float,
        y: Float,
        r: Float,
        g: Float,
        b: Float
    ) {
        if (text.isEmpty()) return
        val encodable = try {
            font.encode(text)
            text
        } catch (_: Throwable) {
            val sb = StringBuilder(text.length)
            for (ch in text) {
                if (ch.code in 32..126) sb.append(ch) else sb.append(' ')
            }
            sb.toString()
        }
        if (encodable.isEmpty()) return
        var inText = false
        try {
            cs.setNonStrokingColor(r, g, b)
            cs.beginText()
            inText = true
            cs.setFont(font, fontSize)
            cs.newLineAtOffset(x, y)
            cs.showText(encodable)
            cs.endText()
            inText = false
        } catch (_: Throwable) {
            if (inText) runCatching { cs.endText() }.onFailure { com.example.util.AppLogger.d("DocumentImportConverter", "Operation failed", it) }
            val ascii = encodable.map { if (it.code in 32..126) it else ' ' }.joinToString("")
            if (ascii.isNotBlank()) {
                runCatching {
                    cs.setNonStrokingColor(r, g, b)
                    cs.beginText()
                    cs.setFont(com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA, fontSize)
                    cs.newLineAtOffset(x, y)
                    cs.showText(ascii)
                    cs.endText()
                }.onFailure { com.example.util.AppLogger.d("DocumentImportConverter", "Operation failed", it) }
            }
        }
    }

    /**
     * Compiles parsed Word / Excel / Text / Markdown / HTML / RTF blocks directly into a
     * native Flate-compressed PDF vector document (selectable text, crisp infinite-zoom typography,
     * tiny ~15–60 KB file size) instead of rasterizing whole pages to images.
     * Then renders lightweight screen preview bitmaps across all CPU cores via [ShardedPdfRendererPool].
     */
    private suspend fun renderBlocksToPages(
        context: Context,
        sourceName: String,
        blocks: List<DocBlock>,
        isLandscape: Boolean
    ): List<PageItem> {
        val pageWidthPt = if (isLandscape) 842f else 595f
        val pageHeightPt = if (isLandscape) 595f else 842f
        val margin = 46f
        val contentWidth = (pageWidthPt - margin * 2f).coerceAtLeast(120f)
        val bottomLimit = margin + 22f
        val backingPdfFile = File(context.cacheDir, "converted_${UUID.randomUUID()}.pdf")

        val pageCount = try {
            PdfOcrAndEditHelper.initIfNeeded(context)
            com.tom_roush.pdfbox.pdmodel.PDDocument().use { doc ->
                val fonts = NativePdfFontResolver(doc)
                val pages = mutableListOf<com.tom_roush.pdfbox.pdmodel.PDPage>()
                var currentPage = com.tom_roush.pdfbox.pdmodel.PDPage(
                    com.tom_roush.pdfbox.pdmodel.common.PDRectangle(pageWidthPt, pageHeightPt)
                )
                doc.addPage(currentPage)
                pages.add(currentPage)
                var cs = com.tom_roush.pdfbox.pdmodel.PDPageContentStream(
                    doc,
                    currentPage,
                    com.tom_roush.pdfbox.pdmodel.PDPageContentStream.AppendMode.OVERWRITE,
                    true,
                    true
                )
                var cursorTopPt = margin // top-down offset in points

                fun startNextPage(): Boolean {
                    runCatching { cs.close() }.onFailure { com.example.util.AppLogger.d("DocumentImportConverter", "Operation failed", it) }
                    if (pages.size >= MAX_PAGES_PER_IMPORT) return false
                    currentPage = com.tom_roush.pdfbox.pdmodel.PDPage(
                        com.tom_roush.pdfbox.pdmodel.common.PDRectangle(pageWidthPt, pageHeightPt)
                    )
                    doc.addPage(currentPage)
                    pages.add(currentPage)
                    cs = com.tom_roush.pdfbox.pdmodel.PDPageContentStream(
                        doc,
                        currentPage,
                        com.tom_roush.pdfbox.pdmodel.PDPageContentStream.AppendMode.OVERWRITE,
                        true,
                        true
                    )
                    cursorTopPt = margin
                    return true
                }

                try {
                    val maxBottomTopDown = pageHeightPt - bottomLimit
                    for (block in blocks) {
                        if (pages.size > MAX_PAGES_PER_IMPORT) break

                        if (block.imageBytes != null) {
                            val imgBmp = try {
                                BitmapFactory.decodeByteArray(block.imageBytes, 0, block.imageBytes.size)
                            } catch (_: Throwable) { null }
                            if (imgBmp != null && imgBmp.width > 0 && imgBmp.height > 0) {
                                try {
                                    val maxImgH = (maxBottomTopDown - margin) * 0.58f
                                    val ratio = minOf(contentWidth / imgBmp.width.toFloat(), maxImgH / imgBmp.height.toFloat(), 0.75f)
                                    val drawW = (imgBmp.width * ratio).coerceAtLeast(24f)
                                    val drawH = (imgBmp.height * ratio).coerceAtLeast(24f)
                                    if (cursorTopPt + drawH > maxBottomTopDown && cursorTopPt > margin + 20f) {
                                        if (!startNextPage()) break
                                    }
                                    val pdImg = PdfCodeOptimizer.encodeSmartPdfImageXObject(
                                        outDoc = doc,
                                        prepared = imgBmp,
                                        preset = com.example.model.PdfOptimizationPreset.FEATHERLIGHT_CLEAR,
                                        fallbackQuality = 0.85f
                                    )
                                    val leftX = margin + (contentWidth - drawW) / 2f
                                    val bottomPdfY = pageHeightPt - (cursorTopPt + drawH)
                                    cs.drawImage(pdImg, leftX, bottomPdfY, drawW, drawH)
                                    cursorTopPt += drawH + 14f
                                } finally {
                                    if (!imgBmp.isRecycled) imgBmp.recycle()
                                }
                            }
                            continue
                        }

                        if (block.text.isBlank()) {
                            cursorTopPt += 8f
                            continue
                        }

                        val fontSize = when {
                            block.isHeading && block.headingLevel == 1 -> 18.5f
                            block.isHeading && block.headingLevel == 2 -> 14.5f
                            block.isHeading -> 12.5f
                            block.isCodeOrTable -> 9.2f
                            else -> 11f
                        }
                        val lineHeight = fontSize * 1.32f
                        val bulletMarkerX = margin + 8f
                        val indentPt = if (block.isBullet) 20f else 0f
                        val cleanedStr = sanitizePdfLine(block.text)
                        val font = fonts.resolve(
                            text = cleanedStr,
                            isBold = block.isHeading || block.isBold,
                            isMono = block.isCodeOrTable
                        )
                        val usableLineWidth = (contentWidth - indentPt).coerceAtLeast(80f)
                        val wrappedLines = wrapTextToPdfLines(
                            text = cleanedStr,
                            font = font,
                            fontSize = fontSize,
                            maxWidthPt = usableLineWidth,
                            preserveWhitespace = block.isCodeOrTable
                        )

                        val extraTop = if (block.isHeading && cursorTopPt > margin) 10f else 0f
                        val firstLineNeed = extraTop + lineHeight
                        if (cursorTopPt + firstLineNeed > maxBottomTopDown && cursorTopPt > margin + 16f) {
                            if (!startNextPage()) break
                        } else {
                            cursorTopPt += extraTop
                        }

                        val (r, g, b) = when {
                            block.isHeading -> Triple(15f / 255f, 23f / 255f, 42f / 255f)
                            block.isCodeOrTable -> Triple(30f / 255f, 41f / 255f, 59f / 255f)
                            else -> Triple(28f / 255f, 32f / 255f, 38f / 255f)
                        }

                        wrappedLines.forEachIndexed { lineIdx, line ->
                            if (cursorTopPt + lineHeight > maxBottomTopDown && cursorTopPt > margin + 16f) {
                                if (!startNextPage()) return@forEachIndexed
                            }
                            val baselinePdfY = pageHeightPt - cursorTopPt - fontSize * 0.85f
                            if (block.isBullet && lineIdx == 0) {
                                drawPdfTextLineSafe(
                                    cs = cs,
                                    font = font,
                                    fontSize = fontSize,
                                    text = "-",
                                    x = bulletMarkerX,
                                    y = baselinePdfY,
                                    r = r,
                                    g = g,
                                    b = b
                                )
                            }
                            val drawX = if (block.isBullet || block.isCodeOrTable || block.alignment == DocTextAlign.LEFT) {
                                margin + indentPt
                            } else {
                                val lineW = safeMeasurePdfWidth(font, line, fontSize).coerceAtMost(contentWidth)
                                when (block.alignment) {
                                    DocTextAlign.CENTER -> margin + (contentWidth - lineW) / 2f
                                    DocTextAlign.RIGHT -> margin + (contentWidth - lineW)
                                    DocTextAlign.LEFT -> margin
                                }
                            }
                            drawPdfTextLineSafe(
                                cs = cs,
                                font = font,
                                fontSize = fontSize,
                                text = line,
                                x = drawX,
                                y = baselinePdfY,
                                r = r,
                                g = g,
                                b = b
                            )
                            cursorTopPt += lineHeight
                        }

                        cursorTopPt += if (block.isHeading) 6f else 5f
                        if (block.isHeading && block.headingLevel == 1) {
                            val ruleY = pageHeightPt - cursorTopPt + 2f
                            cs.setStrokingColor(226f / 255f, 232f / 255f, 240f / 255f)
                            cs.setLineWidth(1.2f)
                            cs.moveTo(margin, ruleY)
                            cs.lineTo(pageWidthPt - margin, ruleY)
                            cs.stroke()
                            cursorTopPt += 6f
                        }
                    }
                } finally {
                    runCatching { cs.close() }.onFailure { com.example.util.AppLogger.d("DocumentImportConverter", "Operation failed", it) }
                }

                // Stamp crisp vector page numbers in footer
                val totalPages = pages.size
                val footerFont = com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA
                pages.forEachIndexed { idx, pg ->
                    com.tom_roush.pdfbox.pdmodel.PDPageContentStream(
                        doc,
                        pg,
                        com.tom_roush.pdfbox.pdmodel.PDPageContentStream.AppendMode.APPEND,
                        true,
                        true
                    ).use { footerCs ->
                        val label = "${idx + 1} / $totalPages"
                        val tw = safeMeasurePdfWidth(footerFont, label, 8.5f)
                        drawPdfTextLineSafe(
                            cs = footerCs,
                            font = footerFont,
                            fontSize = 8.5f,
                            text = label,
                            x = pageWidthPt - margin - tw,
                            y = 20f,
                            r = 120f / 255f,
                            g = 130f / 255f,
                            b = 145f / 255f
                        )
                    }
                }

                doc.save(backingPdfFile)
                totalPages
            }
        } catch (t: Throwable) {
            AppLogger.w("DocumentImportConverter", "Handled import conversion error", t)
            0
        }

        if (pageCount <= 0 || !backingPdfFile.exists() || backingPdfFile.length() <= 0L) {
            runCatching { backingPdfFile.delete() }.onFailure { com.example.util.AppLogger.d("DocumentImportConverter", "Operation failed", it) }
            return emptyList()
        }

        return PdfRendererHelper.renderPdfFileParallel(
            context = context,
            pdfFile = backingPdfFile,
            displayDocName = sourceName
        )
    }

    /**
     * Compiles PowerPoint / ODP slides directly into a 16:9 widescreen native vector PDF
     * (selectable vector typography, vector accent band, smart-compressed slide imagery)
     * and renders lightweight screen preview bitmaps across all CPU cores.
     */
    private suspend fun renderSlidesToPages(
        context: Context,
        sourceName: String,
        slides: List<SlideContent>
    ): List<PageItem> {
        val pageWidthPt = 960f
        val pageHeightPt = 540f
        val margin = 52f
        val backingPdfFile = File(context.cacheDir, "converted_slides_${UUID.randomUUID()}.pdf")
        val targetSlides = slides.take(MAX_PAGES_PER_IMPORT)
        if (targetSlides.isEmpty()) return emptyList()

        val pageCount = try {
            PdfOcrAndEditHelper.initIfNeeded(context)
            com.tom_roush.pdfbox.pdmodel.PDDocument().use { doc ->
                val fonts = NativePdfFontResolver(doc)
                val numFont = com.tom_roush.pdfbox.pdmodel.font.PDType1Font.HELVETICA

                for (slide in targetSlides) {
                    val page = com.tom_roush.pdfbox.pdmodel.PDPage(
                        com.tom_roush.pdfbox.pdmodel.common.PDRectangle(pageWidthPt, pageHeightPt)
                    )
                    doc.addPage(page)
                    com.tom_roush.pdfbox.pdmodel.PDPageContentStream(
                        doc,
                        page,
                        com.tom_roush.pdfbox.pdmodel.PDPageContentStream.AppendMode.OVERWRITE,
                        true,
                        true
                    ).use { cs ->
                        // Vector top accent bar
                        cs.setNonStrokingColor(37f / 255f, 99f / 255f, 235f / 255f)
                        cs.addRect(0f, pageHeightPt - 10f, pageWidthPt, 10f)
                        cs.fill()

                        val contentW = pageWidthPt - margin * 2f
                        val hasImage = slide.images.isNotEmpty()
                        val isTitleOnlySlide = slide.bullets.isEmpty() && !hasImage
                        var cursorTopPt = margin

                        // Slide title (vector text; center cover/divider slides cleanly)
                        val titleClean = sanitizePdfLine(slide.title)
                        val titleFont = fonts.resolve(titleClean, isBold = true, isMono = false)
                        val titleFontSize = if (isTitleOnlySlide) 30f else 25f
                        val titleLineStep = if (isTitleOnlySlide) 38f else 31f
                        val titleLines = wrapTextToPdfLines(titleClean, titleFont, titleFontSize, contentW).take(3)
                        if (isTitleOnlySlide) {
                            val totalTitleH = titleLines.size * titleLineStep
                            cursorTopPt = ((pageHeightPt - totalTitleH) / 2f).coerceAtLeast(margin)
                        }
                        for (line in titleLines) {
                            val baselineY = pageHeightPt - cursorTopPt - titleFontSize * 0.84f
                            val titleX = if (isTitleOnlySlide) {
                                val lineW = safeMeasurePdfWidth(titleFont, line, titleFontSize).coerceAtMost(contentW)
                                margin + (contentW - lineW) / 2f
                            } else {
                                margin
                            }
                            drawPdfTextLineSafe(
                                cs = cs,
                                font = titleFont,
                                fontSize = titleFontSize,
                                text = line,
                                x = titleX,
                                y = baselineY,
                                r = 15f / 255f,
                                g = 23f / 255f,
                                b = 42f / 255f
                            )
                            cursorTopPt += titleLineStep
                        }
                        cursorTopPt += 14f

                        val contentStartTop = cursorTopPt
                        val textWidth = if (hasImage && slide.bullets.isNotEmpty()) contentW * 0.56f else contentW
                        val maxBottomTopDown = pageHeightPt - margin - 18f

                        // Slide bullets (vector text with hanging indent strictly inside textWidth)
                        val bulletMarkerX = margin + 4f
                        val bulletTextIndent = 20f
                        val bulletWrapWidth = (textWidth - bulletTextIndent).coerceAtLeast(80f)
                        for (bullet in slide.bullets) {
                            if (cursorTopPt > maxBottomTopDown) break
                            val lineStr = sanitizePdfLine(bullet)
                            val bulletFont = fonts.resolve(lineStr, isBold = false, isMono = false)
                            val wrapped = wrapTextToPdfLines(lineStr, bulletFont, 15f, bulletWrapWidth)
                            wrapped.forEachIndexed { lineIdx, wLine ->
                                if (cursorTopPt + 20f > maxBottomTopDown) return@forEachIndexed
                                val baselineY = pageHeightPt - cursorTopPt - 13f
                                if (lineIdx == 0) {
                                    drawPdfTextLineSafe(
                                        cs = cs,
                                        font = bulletFont,
                                        fontSize = 15f,
                                        text = "-",
                                        x = bulletMarkerX,
                                        y = baselineY,
                                        r = 51f / 255f,
                                        g = 65f / 255f,
                                        b = 85f / 255f
                                    )
                                }
                                drawPdfTextLineSafe(
                                    cs = cs,
                                    font = bulletFont,
                                    fontSize = 15f,
                                    text = wLine,
                                    x = margin + bulletTextIndent,
                                    y = baselineY,
                                    r = 51f / 255f,
                                    g = 65f / 255f,
                                    b = 85f / 255f
                                )
                                cursorTopPt += 21f
                            }
                            cursorTopPt += 8f
                        }

                        // Embedded slide images (ALL slide images rendered cleanly as XObjects)
                        if (slide.images.isNotEmpty()) {
                            val imgLeft = if (slide.bullets.isNotEmpty()) margin + contentW * 0.58f else margin
                            val boxW = if (slide.bullets.isNotEmpty()) contentW * 0.42f else contentW
                            val boxH = (maxBottomTopDown - contentStartTop).coerceAtLeast(80f)
                            val imagesOnSlide = slide.images.take(6)
                            val cols = when {
                                imagesOnSlide.size <= 1 -> 1
                                !hasImage || slide.bullets.isEmpty() -> if (imagesOnSlide.size >= 2) 2 else 1
                                imagesOnSlide.size >= 4 -> 2
                                else -> 1
                            }
                            val rows = kotlin.math.ceil(imagesOnSlide.size.toFloat() / cols.toFloat()).toInt().coerceAtLeast(1)
                            val cellGap = 10f
                            val cellW = ((boxW - (cols - 1) * cellGap) / cols.toFloat()).coerceAtLeast(36f)
                            val cellH = ((boxH - (rows - 1) * cellGap) / rows.toFloat()).coerceAtLeast(36f)

                            imagesOnSlide.forEachIndexed { imgIdx, imgBytes ->
                                val imgBmp = try {
                                    BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)
                                } catch (_: Throwable) { null }
                                if (imgBmp != null && imgBmp.width > 0 && imgBmp.height > 0) {
                                    try {
                                        val col = imgIdx % cols
                                        val row = imgIdx / cols
                                        val cellLeft = imgLeft + col * (cellW + cellGap)
                                        val cellTop = contentStartTop + row * (cellH + cellGap)
                                        val ratio = minOf(cellW / imgBmp.width.toFloat(), cellH / imgBmp.height.toFloat())
                                        val drawW = (imgBmp.width * ratio).coerceAtLeast(18f)
                                        val drawH = (imgBmp.height * ratio).coerceAtLeast(18f)
                                        val drawX = cellLeft + (cellW - drawW) / 2f
                                        val drawBottomY = pageHeightPt - (cellTop + (cellH + drawH) / 2f)
                                        val pdImg = PdfCodeOptimizer.encodeSmartPdfImageXObject(
                                            outDoc = doc,
                                            prepared = imgBmp,
                                            preset = com.example.model.PdfOptimizationPreset.FEATHERLIGHT_CLEAR,
                                            fallbackQuality = 0.85f
                                        )
                                        cs.drawImage(pdImg, drawX, drawBottomY, drawW, drawH)
                                    } finally {
                                        if (!imgBmp.isRecycled) imgBmp.recycle()
                                    }
                                }
                            }
                        }

                        // Slide number footer
                        val numLabel = "${slide.slideNumber} / ${slides.size}"
                        val numW = safeMeasurePdfWidth(numFont, numLabel, 11f)
                        drawPdfTextLineSafe(
                            cs = cs,
                            font = numFont,
                            fontSize = 11f,
                            text = numLabel,
                            x = pageWidthPt - margin - numW,
                            y = 22f,
                            r = 100f / 255f,
                            g = 116f / 255f,
                            b = 139f / 255f
                        )
                    }
                }

                doc.save(backingPdfFile)
                targetSlides.size
            }
        } catch (t: Throwable) {
            AppLogger.w("DocumentImportConverter", "Handled import conversion error", t)
            0
        }

        if (pageCount <= 0 || !backingPdfFile.exists() || backingPdfFile.length() <= 0L) {
            runCatching { backingPdfFile.delete() }.onFailure { com.example.util.AppLogger.d("DocumentImportConverter", "Operation failed", it) }
            return emptyList()
        }

        val renderedPages = PdfRendererHelper.renderPdfFileParallel(
            context = context,
            pdfFile = backingPdfFile,
            displayDocName = sourceName
        )
        return renderedPages.mapIndexed { idx, page ->
            val notes = targetSlides.getOrNull(idx)?.speakerNotes.orEmpty()
            if (notes.isNotBlank()) page.copy(speakerNotes = notes) else page
        }
    }
}
