package com.example.util

import android.content.Context
import com.example.model.PageItem
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

enum class ReaderViewMode(val label: String) {
    SINGLE_PAGE("Single"),
    CONTINUOUS_SCROLL("Scroll"),
    LIQUID_REFLOW("Reflow");

    fun next(): ReaderViewMode = when (this) {
        SINGLE_PAGE -> CONTINUOUS_SCROLL
        CONTINUOUS_SCROLL -> LIQUID_REFLOW
        LIQUID_REFLOW -> SINGLE_PAGE
    }
}

enum class ReaderColorTheme(val label: String) {
    ORIGINAL("Paper"),
    SEPIA("Sepia"),
    NIGHT("Night"),
    HIGH_CONTRAST("Contrast");

    fun next(): ReaderColorTheme = when (this) {
        ORIGINAL -> SEPIA
        SEPIA -> NIGHT
        NIGHT -> HIGH_CONTRAST
        HIGH_CONTRAST -> ORIGINAL
    }
}

data class PdfSearchMatch(
    val pageIndex: Int,
    val matchIndexOnPage: Int,
    val snippet: String,
    val matchStartInSnippet: Int,
    val matchLength: Int
)

data class DocumentOutlineEntry(
    val title: String,
    val pageIndex: Int,
    val depth: Int
)

data class ReflowParagraph(
    val text: String,
    val isHeading: Boolean,
    val pageIndex: Int
)

data class DocumentReadingStats(
    val pageCount: Int,
    val vectorPageCount: Int,
    val wordCount: Int,
    val charCount: Int,
    val estimatedReadMinutes: Int
)

/**
 * Multi-core Microsoft Word & Adobe PDF Reader intelligence engine:
 * - Parallel full-document text extraction directly from native PDF code across all CPU cores
 * - Fast case-insensitive full-document search with contextual snippets
 * - Embedded PDF Outline (Table of Contents) tree extraction
 * - Liquid Reflow paragraph structuring for small mobile screens
 * - Live document reading stats (words, reading time, native vector page count)
 */
object PdfReaderIntelligence {

    private const val WORDS_PER_MINUTE = 220

    /**
     * Pure JVM-testable full-document search across pre-extracted per-page strings.
     */
    fun findMatchesInPageTexts(
        pageTexts: List<String>,
        query: String,
        maxMatches: Int = 500
    ): List<PdfSearchMatch> {
        val needle = query.trim()
        if (needle.isEmpty() || pageTexts.isEmpty()) return emptyList()
        val matches = mutableListOf<PdfSearchMatch>()
        val lowerNeedle = needle.lowercase()

        for ((pageIdx, rawText) in pageTexts.withIndex()) {
            if (rawText.isBlank()) continue
            val normalized = rawText.replace('\r', ' ').replace('\n', ' ')
            val lowerText = normalized.lowercase()
            var searchFrom = 0
            var onPageIdx = 0
            while (searchFrom < lowerText.length) {
                val found = lowerText.indexOf(lowerNeedle, startIndex = searchFrom)
                if (found < 0) break

                val snippetStart = max(0, found - 34)
                val snippetEnd = min(normalized.length, found + needle.length + 46)
                val prefix = if (snippetStart > 0) "…" else ""
                val suffix = if (snippetEnd < normalized.length) "…" else ""
                val core = normalized.substring(snippetStart, snippetEnd).trim()
                val snippet = "$prefix$core$suffix"
                val relStart = snippet.lowercase().indexOf(lowerNeedle).coerceAtLeast(0)

                matches.add(
                    PdfSearchMatch(
                        pageIndex = pageIdx,
                        matchIndexOnPage = onPageIdx,
                        snippet = snippet,
                        matchStartInSnippet = relStart,
                        matchLength = needle.length
                    )
                )
                onPageIdx++
                if (matches.size >= maxMatches) return matches
                searchFrom = found + max(1, needle.length)
            }
        }
        return matches
    }

    /**
     * Pure JVM-testable Liquid Reflow parser turning raw PDF page text into readable headings & paragraphs.
     */
    fun buildReflowParagraphs(
        pageText: String,
        pageIndex: Int
    ): List<ReflowParagraph> {
        val normalized = pageText.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isEmpty()) return emptyList()

        val rawLines = normalized.split('\n')
        val paragraphs = mutableListOf<ReflowParagraph>()
        val buffer = StringBuilder()

        fun flushBuffer() {
            val text = buffer.toString().replace(Regex("\\s+"), " ").trim()
            buffer.clear()
            if (text.isEmpty()) return
            val isHeading = text.length in 2..78 &&
                !text.endsWith(".") &&
                !text.endsWith(",") &&
                !text.endsWith(";") &&
                (text == text.uppercase() || text.split(' ').size <= 9)
            paragraphs.add(ReflowParagraph(text = text, isHeading = isHeading, pageIndex = pageIndex))
        }

        for (rawLine in rawLines) {
            val line = rawLine.trim()
            if (line.isEmpty()) {
                flushBuffer()
                continue
            }
            val looksLikeBulletOrHeading = line.startsWith("•") ||
                line.startsWith("- ") ||
                line.startsWith("* ") ||
                Regex("^\\d+[.)]\\s+.*").matches(line) ||
                (line.length in 3..64 && !line.endsWith(".") && !line.endsWith(",") && buffer.isEmpty())

            if (looksLikeBulletOrHeading && buffer.isNotEmpty()) {
                flushBuffer()
            }
            if (buffer.isNotEmpty()) {
                val prev = buffer.toString()
                if (prev.endsWith("-") && prev.length > 2 && prev[prev.length - 2].isLetter()) {
                    buffer.deleteCharAt(buffer.length - 1)
                } else {
                    buffer.append(' ')
                }
            }
            buffer.append(line)
            if (line.endsWith(".") || line.endsWith("!") || line.endsWith("?") || line.length < 42) {
                if (buffer.length >= 90 || looksLikeBulletOrHeading) {
                    flushBuffer()
                }
            }
        }
        flushBuffer()
        return paragraphs
    }

    /**
     * Pure JVM-testable Word-style live document statistics calculator.
     */
    fun computeDocumentStats(
        pageCount: Int,
        vectorPageCount: Int,
        pageTexts: List<String>
    ): DocumentReadingStats {
        var words = 0
        var chars = 0
        for (text in pageTexts) {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) continue
            chars += trimmed.length
            var inWord = false
            for (ch in trimmed) {
                if (ch.isWhitespace()) {
                    inWord = false
                } else if (!inWord) {
                    words++
                    inWord = true
                }
            }
        }
        val readMinutes = if (words <= 0) 0 else ceil(words.toDouble() / WORDS_PER_MINUTE.toDouble()).toInt().coerceAtLeast(1)
        return DocumentReadingStats(
            pageCount = pageCount.coerceAtLeast(0),
            vectorPageCount = vectorPageCount.coerceIn(0, pageCount.coerceAtLeast(0)),
            wordCount = words,
            charCount = chars,
            estimatedReadMinutes = readMinutes
        )
    }

    /**
     * Extracts text for every page across all available CPU cores directly from native PDF code
     * (using low-RAM disk-backed PDFBox loading), seamlessly merged with any inline OCR/text edits.
     */
    suspend fun extractAllPageTextsParallel(
        context: Context,
        pages: List<PageItem>
    ): List<String> = withContext(Dispatchers.IO) {
        if (pages.isEmpty()) return@withContext emptyList()
        PdfOcrAndEditHelper.initIfNeeded(context)
        val profile = PerformanceGovernor.currentProfile(context)
        val workerCount = profile.cpuWorkerCount.coerceIn(1, 6)

        // Partition pages into CPU-core chunks so each worker opens one low-RAM PDFBox handle
        // for its chunk instead of re-opening the file per page (blazing fast + OOM-safe).
        val indexedPages = pages.mapIndexed { idx, page -> idx to page }
        val chunkSize = ceil(indexedPages.size.toDouble() / workerCount.toDouble()).toInt().coerceAtLeast(1)
        val chunks = indexedPages.chunked(chunkSize)

        val chunkResults = ParallelComputeEngine.mapIndexedParallelOrdered(
            items = chunks,
            concurrency = workerCount
        ) { _, chunk ->
            val openDocs = HashMap<String, com.tom_roush.pdfbox.pdmodel.PDDocument>()
            val stripper = PDFTextStripper().apply {
                sortByPosition = true
            }
            try {
                chunk.map { (globalIdx, page) ->
                    val editsText = page.textEdits
                        .map { it.text.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString("\n")
                    val path = page.pdfFilePath
                    val pdfText = if (!page.isBlank && !path.isNullOrBlank()) {
                        val doc = openDocs.getOrPut(path) {
                            val f = File(path)
                            if (f.exists() && f.length() > 0L) {
                                PdfCodeOptimizer.loadDocumentLowRam(f)
                                    ?: com.tom_roush.pdfbox.pdmodel.PDDocument()
                            } else {
                                com.tom_roush.pdfbox.pdmodel.PDDocument()
                            }
                        }
                        val pdfPageNum = page.originalPageIndex + 1
                        if (pdfPageNum in 1..doc.numberOfPages) {
                            runCatching {
                                stripper.startPage = pdfPageNum
                                stripper.endPage = pdfPageNum
                                stripper.getText(doc).trim()
                            }.onFailure { com.example.util.AppLogger.d("PdfReaderIntelligence", "Operation failed", it) }.getOrDefault("")
                        } else ""
                    } else ""

                    val combined = when {
                        pdfText.isNotBlank() && editsText.isNotBlank() -> "$pdfText\n$editsText"
                        pdfText.isNotBlank() -> pdfText
                        else -> editsText
                    }
                    globalIdx to combined
                }
            } finally {
                openDocs.values.forEach { d -> runCatching { d.close() }.onFailure { com.example.util.AppLogger.d("PdfReaderIntelligence", "Operation failed", it) } }
            }
        }

        val ordered = MutableList(pages.size) { "" }
        for (chunk in chunkResults) {
            for ((idx, text) in chunk) {
                if (idx in ordered.indices) ordered[idx] = text
            }
        }
        ordered
    }

    /**
     * All-core full-document search returning both the cached page texts and ordered search matches.
     */
    suspend fun searchDocumentParallel(
        context: Context,
        pages: List<PageItem>,
        query: String,
        cachedPageTexts: List<String>? = null
    ): Pair<List<String>, List<PdfSearchMatch>> {
        val texts = if (cachedPageTexts != null && cachedPageTexts.size == pages.size) {
            cachedPageTexts
        } else {
            extractAllPageTextsParallel(context, pages)
        }
        val matches = withContext(Dispatchers.Default) {
            findMatchesInPageTexts(texts, query)
        }
        return texts to matches
    }

    /**
     * Extracts the embedded PDF Outline (Table of Contents / Bookmarks) directly from the PDF's
     * native COS document catalog.
     */
    suspend fun extractOutline(
        context: Context,
        pdfFilePath: String?
    ): List<DocumentOutlineEntry> = withContext(Dispatchers.IO) {
        if (pdfFilePath.isNullOrBlank()) return@withContext emptyList()
        val file = File(pdfFilePath)
        if (!file.exists() || file.length() <= 0L) return@withContext emptyList()
        PdfOcrAndEditHelper.initIfNeeded(context)

        val entries = mutableListOf<DocumentOutlineEntry>()
        val doc = PdfCodeOptimizer.loadDocumentLowRam(file) ?: return@withContext emptyList()
        try {
            val outline = doc.documentCatalog?.documentOutline ?: return@withContext emptyList()
            val pageTree = doc.pages

            fun walk(item: PDOutlineItem?, depth: Int) {
                var current = item
                var safety = 0
                while (current != null && entries.size < 250 && safety < 500) {
                    safety++
                    val title = current.title?.trim().orEmpty()
                    if (title.isNotEmpty()) {
                        val destPage = runCatching { current.findDestinationPage(doc) }.onFailure { com.example.util.AppLogger.d("PdfReaderIntelligence", "Operation failed", it) }.getOrNull()
                        val pageIdx = if (destPage != null) {
                            pageTree.indexOf(destPage).coerceAtLeast(0)
                        } else {
                            0
                        }
                        entries.add(DocumentOutlineEntry(title = title, pageIndex = pageIdx, depth = depth.coerceIn(0, 3)))
                    }
                    if (depth < 3) {
                        walk(current.firstChild, depth + 1)
                    }
                    current = current.nextSibling
                }
            }
            walk(outline.firstChild, 0)
        } catch (_: Throwable) {
            // Best-effort outline extraction
        } finally {
            runCatching { doc.close() }.onFailure { com.example.util.AppLogger.d("PdfReaderIntelligence", "Operation failed", it) }
        }
        entries
    }
}
