package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import com.example.model.ComposedSheet
import com.example.model.ExportFormat
import com.example.model.ExportImageColorMode
import com.example.model.ExportOptions
import com.example.model.HtmlExportTheme
import com.example.model.OfficeExportMode
import com.example.model.PageItem
import com.example.model.PdfEditableTextBlock
import com.example.model.PptxSlideAspect
import com.example.model.SheetConfig
import com.example.model.SheetSelectionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.min


/**
 * Text, markup, and structured-data export helpers (RTF, HTML, Markdown, JSON, TXT)
 * extracted from [MultiFormatExporter] for maintainability.
 */
internal object MultiFormatTextExporter {

    internal suspend fun writeRtfToFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            val title = config.documentTitle.ifBlank { "ImposePrint Document" }
            PdfOcrAndEditHelper.initIfNeeded(context)
            val structuredPages = NativeOfficeCodeExporter.extractStructuredPagesParallel(
                sheets = sheets,
                mode = OfficeExportMode.PURE_EDITABLE_TEXT,
                imageQuality = options.imageQuality,
                workspacePageLookup = workspacePageLookup,
                workerConcurrency = workerConcurrency
            ) { null }
            if (structuredPages.isEmpty()) return false
            NativeOfficeCodeExporter.writeRtfDocument(
                pages = structuredPages,
                title = title,
                outFile = outFile,
                authorName = MultiFormatExporter.resolveExportAuthor(config),
                includeComments = options.includeComments,
                includeSpeakerNotes = options.includeSpeakerNotes,
                insertPageBreaks = options.insertPageBreaks
            )
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Export format error", t)
            false
        }
    }

    // =========================================================================
    // 5. STANDALONE HTML5 WEB DOCUMENT WRITER
    // =========================================================================

    internal suspend fun writeHtmlToFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            val title = config.documentTitle.ifBlank { "ImposePrint Document" }
            PdfOcrAndEditHelper.initIfNeeded(context)
            val structuredPages = NativeOfficeCodeExporter.extractStructuredPagesParallel(
                sheets = sheets,
                mode = OfficeExportMode.PURE_EDITABLE_TEXT,
                imageQuality = options.imageQuality,
                workspacePageLookup = workspacePageLookup,
                workerConcurrency = workerConcurrency
            ) { null }

            val sheetDataUris: List<String> = if (options.embedHtmlVisuals) {
                val htmlScale = options.imageDpiScale.coerceIn(1.3f, 2.8f)
                val q = options.imageQuality.coerceIn(55, 92)
                ParallelComputeEngine.mapIndexedParallelOrdered(
                    items = sheets,
                    concurrency = workerConcurrency
                ) { _, sheet ->
                    val bmp = MultiFormatExporter.renderSheetToBitmap(sheet, config, htmlScale, workspacePageLookup, ExportImageColorMode.ORIGINAL)
                    try {
                        val baos = ByteArrayOutputStream()
                        bmp.compress(Bitmap.CompressFormat.JPEG, q, baos)
                        "data:image/jpeg;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    } finally {
                        if (!bmp.isRecycled) bmp.recycle()
                    }
                }
            } else emptyList()

            val html = buildHtmlDocumentString(
                title = title,
                author = MultiFormatExporter.resolveExportAuthor(config),
                pages = structuredPages,
                sheetImageDataUris = sheetDataUris,
                options = options
            )
            FileOutputStream(outFile).use { out ->
                out.write(html.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Export format error", t)
            false
        }
    }

    internal fun buildHtmlDocumentString(
        title: String,
        author: String,
        pages: List<NativeOfficeCodeExporter.StructuredOfficePage>,
        sheetImageDataUris: List<String>,
        options: ExportOptions
    ): String {
        val safeTitle = MultiFormatExporter.escapeXml(title.ifBlank { "ImposePrint Document" })
        val themeCss = when (options.htmlTheme) {
            HtmlExportTheme.PAPER_LIGHT -> """
                :root { --bg:#f8fafc; --card:#ffffff; --fg:#0f172a; --muted:#475569; --accent:#2563eb; --border:#e2e8f0; --note-bg:#f1f5f9; }
            """.trimIndent()
            HtmlExportTheme.STUDIO_DARK -> """
                :root { --bg:#0b1120; --card:#111827; --fg:#f8fafc; --muted:#94a3b8; --accent:#38bdf8; --border:#1f2937; --note-bg:#1e293b; }
            """.trimIndent()
            HtmlExportTheme.AUTO -> """
                :root { --bg:#f8fafc; --card:#ffffff; --fg:#0f172a; --muted:#475569; --accent:#2563eb; --border:#e2e8f0; --note-bg:#f1f5f9; }
                @media (prefers-color-scheme: dark) {
                  :root { --bg:#0b1120; --card:#111827; --fg:#f8fafc; --muted:#94a3b8; --accent:#38bdf8; --border:#1f2937; --note-bg:#1e293b; }
                }
            """.trimIndent()
        }
        return buildString {
            appendLine("<!DOCTYPE html>")
            appendLine("<html lang=\"en\">")
            appendLine("<head>")
            appendLine("  <meta charset=\"UTF-8\"/>")
            appendLine("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"/>")
            if (author.isNotBlank()) {
                appendLine("  <meta name=\"author\" content=\"${MultiFormatExporter.escapeXml(author)}\"/>")
            }
            appendLine("  <title>$safeTitle</title>")
            appendLine("  <style>")
            appendLine("    $themeCss")
            appendLine("    * { box-sizing: border-box; }")
            appendLine("    body { margin:0; padding:24px 16px 48px; background:var(--bg); color:var(--fg); font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif; line-height:1.6; }")
            appendLine("    main { max-width:920px; margin:0 auto; }")
            appendLine("    header.doc-header { border-bottom:1px solid var(--border); padding-bottom:16px; margin-bottom:24px; }")
            appendLine("    header.doc-header h1 { margin:0 0 6px; font-size:1.75rem; }")
            appendLine("    .meta { color:var(--muted); font-size:0.875rem; }")
            appendLine("    nav.toc { display:flex; flex-wrap:wrap; gap:8px; margin:16px 0 24px; }")
            appendLine("    nav.toc a { color:var(--accent); text-decoration:none; border:1px solid var(--border); padding:4px 10px; border-radius:999px; font-size:0.82rem; background:var(--card); }")
            appendLine("    section.card { background:var(--card); border:1px solid var(--border); border-radius:16px; padding:20px; margin-bottom:20px; box-shadow:0 4px 16px rgba(0,0,0,0.04); }")
            appendLine("    section.card h2.page-label { margin:0 0 12px; font-size:0.95rem; color:var(--accent); letter-spacing:0.02em; }")
            appendLine("    img.sheet-visual { width:100%; height:auto; border-radius:10px; border:1px solid var(--border); display:block; margin-bottom:14px; }")
            appendLine("    .callout { background:var(--note-bg); border-left:3px solid var(--accent); padding:10px 14px; border-radius:8px; margin-top:12px; font-size:0.92rem; }")
            appendLine("    .comments ul { margin:6px 0 0; padding-left:20px; }")
            appendLine("    @media print { body { background:#fff; color:#000; padding:0; } nav.toc { display:none; } section.card { break-inside:avoid; box-shadow:none; border:none; padding:0; margin-bottom:18px; } }")
            appendLine("  </style>")
            appendLine("</head>")
            appendLine("<body><main>")
            appendLine("  <header class=\"doc-header\">")
            appendLine("    <h1>$safeTitle</h1>")
            val metaBits = buildList {
                if (author.isNotBlank()) add("Author: ${MultiFormatExporter.escapeXml(author)}")
                if (sheetImageDataUris.isNotEmpty()) add("${sheetImageDataUris.size} sheets")
                if (pages.isNotEmpty()) add("${pages.size} pages")
            }
            if (metaBits.isNotEmpty()) {
                appendLine("    <div class=\"meta\">${metaBits.joinToString(" &middot; ")}</div>")
            }
            appendLine("  </header>")

            val sectionCount = maxOf(sheetImageDataUris.size, pages.size)
            if (sectionCount > 1 && options.includePageHeaders) {
                appendLine("  <nav class=\"toc\" aria-label=\"Sections\">")
                if (sheetImageDataUris.isNotEmpty()) {
                    sheetImageDataUris.indices.forEach { idx ->
                        appendLine("    <a href=\"#sheet-${idx + 1}\">Sheet ${idx + 1}</a>")
                    }
                } else {
                    pages.forEach { p ->
                        appendLine("    <a href=\"#page-${p.pageIndex}\">Page ${p.pageIndex}</a>")
                    }
                }
                appendLine("  </nav>")
            }

            if (sheetImageDataUris.isNotEmpty()) {
                sheetImageDataUris.forEachIndexed { idx, dataUri ->
                    appendLine("  <section class=\"card\" id=\"sheet-${idx + 1}\">")
                    if (options.includePageHeaders) {
                        appendLine("    <h2 class=\"page-label\">Sheet ${idx + 1}</h2>")
                    }
                    appendLine("    <img class=\"sheet-visual\" src=\"$dataUri\" alt=\"Sheet ${idx + 1}\"/>")
                    appendLine("  </section>")
                }
            }

            pages.forEach { page ->
                val hasBody = page.textBlocks.isNotEmpty() ||
                    (options.includeSpeakerNotes && page.speakerNotes.isNotBlank()) ||
                    (options.includeComments && page.comments.any { it.text.isNotBlank() })
                if (!hasBody && sheetImageDataUris.isNotEmpty()) return@forEach

                appendLine("  <section class=\"card\" id=\"page-${page.pageIndex}\">")
                if (options.includePageHeaders) {
                    appendLine("    <h2 class=\"page-label\">Page ${page.pageIndex}: ${MultiFormatExporter.escapeXml(page.title)}</h2>")
                }
                var inList = false
                for (block in page.textBlocks) {
                    if (block.isBullet) {
                        if (!inList) {
                            appendLine("    <ul>")
                            inList = true
                        }
                        val clean = block.text.replaceFirst(Regex("^[•\\-*▪▸◦]\\s*"), "")
                        appendLine("      <li>${MultiFormatExporter.escapeXml(clean)}</li>")
                    } else {
                        if (inList) {
                            appendLine("    </ul>")
                            inList = false
                        }
                        if (block.isHeading) {
                            val lvl = (block.headingLevel.coerceIn(1, 3) + 1).coerceAtMost(4)
                            appendLine("    <h$lvl>${MultiFormatExporter.escapeXml(block.text)}</h$lvl>")
                        } else {
                            var inner = MultiFormatExporter.escapeXml(block.text)
                            if (block.isItalic) inner = "<em>$inner</em>"
                            if (block.isBold) inner = "<strong>$inner</strong>"
                            appendLine("    <p>$inner</p>")
                        }
                    }
                }
                if (inList) appendLine("    </ul>")

                if (options.includeSpeakerNotes && page.speakerNotes.isNotBlank()) {
                    appendLine("    <div class=\"callout\"><strong>Speaker Notes:</strong> ${MultiFormatExporter.escapeXml(page.speakerNotes)}</div>")
                }
                if (options.includeComments) {
                    val comments = page.comments.filter { it.text.isNotBlank() }
                    if (comments.isNotEmpty()) {
                        appendLine("    <div class=\"callout comments\"><strong>Review Comments</strong><ul>")
                        comments.forEach { c ->
                            val status = if (c.isResolved) " <em>[Resolved]</em>" else ""
                            appendLine("      <li><strong>${MultiFormatExporter.escapeXml(c.author.ifBlank { "Reviewer" })}</strong>$status: ${MultiFormatExporter.escapeXml(c.text.trim())}</li>")
                        }
                        appendLine("    </ul></div>")
                    }
                }
                appendLine("  </section>")
            }

            appendLine("</main></body></html>")
        }
    }

    // =========================================================================
    // 6. MARKDOWN (.MD) WRITER (Notion / Obsidian / GitHub Ready)
    // =========================================================================

    internal suspend fun writeMarkdownToFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            val title = config.documentTitle.ifBlank { "ImposePrint Document" }
            PdfOcrAndEditHelper.initIfNeeded(context)
            val structuredPages = NativeOfficeCodeExporter.extractStructuredPagesParallel(
                sheets = sheets,
                mode = OfficeExportMode.PURE_EDITABLE_TEXT,
                imageQuality = options.imageQuality,
                workspacePageLookup = workspacePageLookup,
                workerConcurrency = workerConcurrency
            ) { null }
            val md = buildMarkdownDocumentString(
                title = title,
                author = MultiFormatExporter.resolveExportAuthor(config),
                pages = structuredPages,
                options = options
            )
            FileOutputStream(outFile).use { out ->
                out.write(md.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Export format error", t)
            false
        }
    }

    internal fun buildMarkdownDocumentString(
        title: String,
        author: String,
        pages: List<NativeOfficeCodeExporter.StructuredOfficePage>,
        options: ExportOptions
    ): String = buildString {
        appendLine("# ${title.ifBlank { "ImposePrint Document" }}")
        if (author.isNotBlank() && options.includePageHeaders) {
            appendLine()
            appendLine("_Author: ${author}_")
        }
        appendLine()

        if (pages.isEmpty()) {
            appendLine("_No readable text content found in the selected sheets._")
            return@buildString
        }

        pages.forEachIndexed { idx, page ->
            if (options.includePageHeaders) {
                if (idx > 0) {
                    appendLine("---")
                    appendLine()
                }
                appendLine("## Page ${page.pageIndex}: ${page.title}")
                appendLine()
            } else if (idx > 0) {
                appendLine()
            }

            if (page.textBlocks.isNotEmpty()) {
                for (block in page.textBlocks) {
                    if (block.isHeading) {
                        val hashes = "#".repeat((block.headingLevel.coerceIn(1, 3) + 1).coerceAtMost(4))
                        appendLine("$hashes ${block.text}")
                        appendLine()
                    } else if (block.isBullet) {
                        val clean = block.text.replaceFirst(Regex("^[•\\-*▪▸◦]\\s*"), "")
                        appendLine("- $clean")
                    } else {
                        val styled = when {
                            block.isBold && block.isItalic -> "***${block.text}***"
                            block.isBold -> "**${block.text}**"
                            block.isItalic -> "*${block.text}*"
                            else -> block.text
                        }
                        appendLine(styled)
                        appendLine()
                    }
                }
            } else {
                appendLine("_Image-only page (no selectable text extracted)._")
                appendLine()
            }

            if (options.includeSpeakerNotes && page.speakerNotes.isNotBlank()) {
                appendLine("> **Speaker Notes:** ${page.speakerNotes.replace("\n", "\n> ")}")
                appendLine()
            }

            if (options.includeComments) {
                val comments = page.comments.filter { it.text.isNotBlank() }
                if (comments.isNotEmpty()) {
                    appendLine("### Review Comments")
                    comments.forEach { c ->
                        val box = if (c.isResolved) "[x]" else "[ ]"
                        appendLine("- $box **${c.author.ifBlank { "Reviewer" }}**: ${c.text.trim()}")
                    }
                    appendLine()
                }
            }
        }
    }

    // =========================================================================
    // 7. STRUCTURED JSON (.JSON) WRITER (Pure-Kotlin UTF-8 Serializer)
    // =========================================================================

    internal suspend fun writeJsonToFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            val title = config.documentTitle.ifBlank { "ImposePrint Document" }
            PdfOcrAndEditHelper.initIfNeeded(context)
            val structuredPages = NativeOfficeCodeExporter.extractStructuredPagesParallel(
                sheets = sheets,
                mode = OfficeExportMode.PURE_EDITABLE_TEXT,
                imageQuality = options.imageQuality,
                workspacePageLookup = workspacePageLookup,
                workerConcurrency = workerConcurrency
            ) { null }
            val json = buildJsonDocumentString(
                title = title,
                author = MultiFormatExporter.resolveExportAuthor(config),
                config = config,
                sheetCount = sheets.size,
                pages = structuredPages,
                options = options
            )
            FileOutputStream(outFile).use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("MultiFormatExporter", "Export format error", t)
            false
        }
    }

    internal fun buildJsonDocumentString(
        title: String,
        author: String,
        config: SheetConfig,
        sheetCount: Int,
        pages: List<NativeOfficeCodeExporter.StructuredOfficePage>,
        options: ExportOptions
    ): String {
        val isoNow = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        return buildString {
            appendLine("{")
            appendLine("  \"title\": \"${escapeJson(title.ifBlank { "ImposePrint Document" })}\",")
            appendLine("  \"author\": \"${escapeJson(author)}\",")
            appendLine("  \"exportedAt\": \"$isoNow\",")
            appendLine("  \"layout\": {")
            appendLine("    \"mode\": \"${escapeJson(config.layoutMode.label)}\",")
            appendLine("    \"imposition\": \"${escapeJson(config.impositionOrder.label)}\",")
            appendLine("    \"paperSize\": \"${escapeJson(config.paperSize.name)}\",")
            appendLine("    \"sheetCount\": $sheetCount")
            appendLine("  },")
            appendLine("  \"pages\": [")
            pages.forEachIndexed { pIdx, page ->
                appendLine("    {")
                appendLine("      \"pageIndex\": ${page.pageIndex},")
                appendLine("      \"title\": \"${escapeJson(page.title)}\",")
                appendLine("      \"widthPt\": ${"%.1f".format(Locale.US, page.widthPt)},")
                appendLine("      \"heightPt\": ${"%.1f".format(Locale.US, page.heightPt)},")
                if (options.includeSpeakerNotes) {
                    appendLine("      \"speakerNotes\": \"${escapeJson(page.speakerNotes)}\",")
                }
                if (options.includeComments) {
                    val activeComments = page.comments.filter { it.text.isNotBlank() }
                    append("      \"comments\": [")
                    if (activeComments.isNotEmpty()) {
                        appendLine()
                        activeComments.forEachIndexed { cIdx, c ->
                            val comma = if (cIdx < activeComments.lastIndex) "," else ""
                            appendLine("        {\"author\": \"${escapeJson(c.author)}\", \"text\": \"${escapeJson(c.text.trim())}\", \"resolved\": ${c.isResolved}}$comma")
                        }
                        append("      ")
                    }
                    appendLine("],")
                }
                append("      \"blocks\": [")
                if (page.textBlocks.isNotEmpty()) {
                    appendLine()
                    page.textBlocks.forEachIndexed { bIdx, b ->
                        val comma = if (bIdx < page.textBlocks.lastIndex) "," else ""
                        val type = when {
                            b.isHeading -> "heading_${b.headingLevel.coerceIn(1, 3)}"
                            b.isBullet -> "bullet"
                            else -> "paragraph"
                        }
                        appendLine("        {\"type\": \"$type\", \"text\": \"${escapeJson(b.text)}\", \"bold\": ${b.isBold}, \"italic\": ${b.isItalic}}$comma")
                    }
                    append("      ")
                }
                appendLine("]")
                val pageComma = if (pIdx < pages.lastIndex) "," else ""
                appendLine("    }$pageComma")
            }
            appendLine("  ]")
            appendLine("}")
        }
    }

    internal fun escapeJson(input: String): String {
        val sb = StringBuilder(input.length + 8)
        for (ch in input) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }

    // =========================================================================
    // 8. PLAIN TEXT (.TXT) PARALLEL OCR + USER TEXT EDITS WRITER
    // =========================================================================

    internal suspend fun writeTxtToFile(
        context: Context,
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        options: ExportOptions,
        outFile: File,
        workspacePageLookup: Map<String, PageItem> = emptyMap(),
        workerConcurrency: Int = ParallelComputeEngine.recommendedWorkers()
    ): Boolean {
        return try {
            val uniquePages = linkedMapOf<String, PageItem>()
            for (sheet in sheets) {
                for (cell in sheet.cells) {
                    val raw = cell.pageItem ?: continue
                    if (!raw.isBlank) {
                        val resolved = workspacePageLookup[raw.id] ?: raw
                        uniquePages.putIfAbsent(resolved.id, resolved)
                    }
                }
            }
            val orderedPages = uniquePages.values.toList()

            val reports = if (orderedPages.isEmpty()) {
                emptyList()
            } else {
                ParallelComputeEngine.mapIndexedParallelOrdered(
                    items = orderedPages,
                    concurrency = workerConcurrency.coerceIn(1, 4)
                ) { _, page ->
                    try {
                        PdfOcrAndEditHelper.recognizePageDetailed(
                            context = context,
                            page = page,
                            scanMode = OcrScanMode.AUTO_HYBRID,
                            enableDeskew = true,
                            enableBinarize = true
                        )
                    } catch (ce: kotlinx.coroutines.CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        OcrRecognitionReport(
                            blocks = emptyList(),
                            engineUsed = OcrEngineTier.LOCAL_CONTRAST_FALLBACK,
                            avgConfidence = 0f
                        )
                    }
                }
            }

            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
            val sb = StringBuilder()
            if (options.includePageHeaders) {
                sb.appendLine(config.documentTitle.ifBlank { "ImposePrint Document" })
                sb.appendLine("=".repeat(56))
                if (options.includeOcrDiagnostics) {
                    sb.appendLine("OCR & Text Analysis Export")
                    sb.appendLine("Generated: $timestamp | Pages Analyzed: ${orderedPages.size}")
                }
                sb.appendLine()
            }

            if (orderedPages.isEmpty()) {
                sb.appendLine("No content pages were available for text extraction.")
            } else {
                orderedPages.forEachIndexed { pageIdx, page ->
                    val report = reports.getOrNull(pageIdx) ?: OcrRecognitionReport(
                        blocks = emptyList(),
                        engineUsed = OcrEngineTier.LOCAL_CONTRAST_FALLBACK,
                        avgConfidence = 0f
                    )
                    val analysis = MultiFormatExporter.mergeOcrBlocksWithUserEdits(report.blocks, page.textEdits)
                    val confidencePct = (report.avgConfidence * 100f).toInt().coerceIn(0, 100)

                    if (options.includePageHeaders) {
                        sb.appendLine("=== Page ${pageIdx + 1}: ${page.displayTitle} ===")
                        if (options.includeOcrDiagnostics) {
                            sb.appendLine(
                                "OCR Engine: ${report.engineUsed.label} (${confidencePct}% confidence) | " +
                                    "Detected Lines: ${report.blocks.size} | User Edits: ${page.textEdits.size}"
                            )
                        }
                        sb.appendLine("-".repeat(56))
                    }

                    if (analysis.formattedFullText.isNotBlank()) {
                        sb.appendLine(analysis.formattedFullText)
                    } else if (options.includePageHeaders || options.includeOcrDiagnostics) {
                        sb.appendLine("[No readable text detected on this page]")
                    }

                    if (options.includeSpeakerNotes && page.speakerNotes.isNotBlank()) {
                        sb.appendLine()
                        sb.appendLine("Speaker Notes: ${page.speakerNotes.trim()}")
                    }

                    if (options.includeComments) {
                        val comments = page.comments.filter { it.text.isNotBlank() }
                        if (comments.isNotEmpty()) {
                            sb.appendLine()
                            sb.appendLine("Review Comments:")
                            comments.forEach { c ->
                                val status = if (c.isResolved) " [Resolved]" else ""
                                sb.appendLine("  - ${c.author.ifBlank { "Reviewer" }}$status: ${c.text.trim()}")
                            }
                        }
                    }

                    if (options.includeOcrDiagnostics && (analysis.replacedEdits.isNotEmpty() || analysis.addedEdits.isNotEmpty())) {
                        sb.appendLine()
                        sb.appendLine("[User Text Edits & Additions]")
                        analysis.replacedEdits.forEach { (oldText, newText) ->
                            if (newText.isBlank()) {
                                sb.appendLine("  - Removed: \"$oldText\"")
                            } else {
                                sb.appendLine("  * Edited: \"$oldText\" -> \"$newText\"")
                            }
                        }
                        analysis.addedEdits.forEach { added ->
                            sb.appendLine("  + Added: \"$added\"")
                        }
                    }
                    sb.appendLine()
                }
            }

            FileOutputStream(outFile).use { out ->
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
                out.flush()
            }
            true
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppLogger.w("MultiFormatExporter", "Export write error", e)
            false
        }
    }

}
