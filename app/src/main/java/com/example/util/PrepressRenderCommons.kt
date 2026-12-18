package com.example.util

import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import com.example.model.SheetConfig
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

/**
 * Single source of truth for shared prepress rendering primitives, PDF metadata/security
 * application, QR matrix generation, cached color parsing, and filename sanitization.
 *
 * Eliminates duplication between [PdfExporter], [VectorPdfWriter], [MultiFormatExporter],
 * [RecentsDraftsManager], and [com.example.ui.PageWeaverViewModel].
 */
object PrepressRenderCommons {

    private val ILLEGAL_FILENAME_REGEX = Regex("[\\\\/:*?\"<>|]")
    private val UNSAFE_PATH_SEGMENT_REGEX = Regex("[^a-zA-Z0-9._-]")
    private val parsedColorCache = ConcurrentHashMap<String, Int>()

    const val QR_GRID_COUNT = 21

    val ECO_COLOR_FILTER: ColorMatrixColorFilter by lazy {
        val contrast = 2.4f
        val brightness = -45f
        ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    contrast * 0.30f, contrast * 0.59f, contrast * 0.11f, 0f, brightness,
                    contrast * 0.30f, contrast * 0.59f, contrast * 0.11f, 0f, brightness,
                    contrast * 0.30f, contrast * 0.59f, contrast * 0.11f, 0f, brightness,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val CMYK_COLOR_FILTER: ColorMatrixColorFilter by lazy {
        ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    0.94f, 0.04f, 0.02f, 0f, 0f,
                    0.03f, 0.95f, 0.02f, 0f, 0f,
                    0.02f, 0.03f, 0.94f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val CMYK_PATCH_COLORS: IntArray = intArrayOf(
        0xFF00A3E0.toInt(), // Cyan
        0xFFEC008C.toInt(), // Magenta
        0xFFFFEB00.toInt(), // Yellow
        0xFF000000.toInt(), // Black
        0xFF404040.toInt(), // 75% Gray
        0xFF808080.toInt(), // 50% Gray
        0xFFC0C0C0.toInt()  // 25% Gray
    )

    fun resolveCellColorFilter(config: SheetConfig): ColorMatrixColorFilter? = when {
        config.isEcoMode -> ECO_COLOR_FILTER
        config.cmykSimulationMode -> CMYK_COLOR_FILTER
        else -> null
    }

    fun parseColorCached(hex: String, fallback: Int): Int {
        parsedColorCache[hex]?.let { return it }
        val resolved = try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }
        if (parsedColorCache.size < 256) {
            parsedColorCache[hex] = resolved
        }
        return resolved
    }

    /**
     * Strips filesystem-illegal characters from a user-facing document filename using a precompiled regex.
     */
    fun sanitizeFileName(name: String, fallback: String = "Document"): String {
        return name
            .trim()
            .replace(ILLEGAL_FILENAME_REGEX, "_")
            .trim()
            .ifBlank { fallback }
    }

    /**
     * Sanitizes an internal cache/storage path segment to ASCII alphanumerics, dots, dashes, and underscores.
     */
    fun sanitizePathSegment(segment: String, fallback: String = "item"): String {
        return segment
            .trim()
            .replace(UNSAFE_PATH_SEGMENT_REGEX, "_")
            .ifBlank { fallback }
    }

    /**
     * Generates a deterministic 21x21 Version-1 QR stamp matrix shared identically between
     * Android Canvas previews/fallbacks and PDFBox vector output.
     */
    fun buildQrMatrix(payload: String): Array<BooleanArray>? {
        val trimmed = payload.trim()
        if (trimmed.isEmpty()) return null
        val hashBytes = trimmed.toByteArray(Charsets.UTF_8)

        fun isFinderPattern(r: Int, c: Int, fr: Int, fc: Int): Boolean {
            val dr = r - fr
            val dc = c - fc
            if (dr !in 0..6 || dc !in 0..6) return false
            if (dr == 0 || dr == 6 || dc == 0 || dc == 6) return true
            if (dr in 2..4 && dc in 2..4) return true
            return false
        }

        fun isFinderArea(r: Int, c: Int): Boolean {
            return (r <= 7 && c <= 7) || (r <= 7 && c >= 13) || (r >= 13 && c <= 7)
        }

        return Array(QR_GRID_COUNT) { r ->
            BooleanArray(QR_GRID_COUNT) { c ->
                when {
                    isFinderPattern(r, c, 0, 0) -> true
                    isFinderPattern(r, c, 0, 14) -> true
                    isFinderPattern(r, c, 14, 0) -> true
                    isFinderArea(r, c) -> false
                    r == 6 -> c % 2 == 0
                    c == 6 -> r % 2 == 0
                    else -> {
                        val bitIndex = r * QR_GRID_COUNT + c
                        val byteVal = hashBytes[bitIndex % hashBytes.size].toInt() and 0xFF
                        ((byteVal xor (r * 31 + c * 17)) and (1 shl (bitIndex % 7))) != 0
                    }
                }
            }
        }
    }

    /**
     * Applies document metadata (or full metadata sanitization) and optional 128-bit AES password
     * protection onto an open PDFBox [PDDocument].
     */
    fun applyPdfMetadataAndSecurity(
        doc: PDDocument,
        config: SheetConfig,
        producerName: String = "ImposePrint PDF Engine"
    ) {
        if (config.sanitizeMetadata) {
            doc.documentInformation = PDDocumentInformation().apply {
                title = ""
                author = ""
                subject = ""
                keywords = ""
                creator = ""
                producer = ""
            }
        } else {
            val info = doc.documentInformation ?: PDDocumentInformation()
            if (config.documentTitle.isNotBlank()) info.title = config.documentTitle.trim()
            if (config.pdfAuthor.isNotBlank()) info.author = config.pdfAuthor.trim()
            if (config.pdfSubject.isNotBlank()) info.subject = config.pdfSubject.trim()
            if (config.pdfKeywords.isNotBlank()) info.keywords = config.pdfKeywords.trim()
            info.creator = config.pdfCreator.ifBlank { "ImposePrint" }
            info.producer = producerName
            val now = Calendar.getInstance()
            if (info.creationDate == null) info.creationDate = now
            info.modificationDate = now
            doc.documentInformation = info
        }

        if (config.pdfPassword.isNotBlank()) {
            val ap = AccessPermission()
            val spp = StandardProtectionPolicy(config.pdfPassword, config.pdfPassword, ap).apply {
                encryptionKeyLength = 128
                permissions = ap
            }
            doc.protect(spp)
        }
    }
}
