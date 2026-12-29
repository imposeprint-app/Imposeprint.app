package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.media.ExifInterface
import com.example.model.ComposedSheet
import com.example.model.CropRect
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.PaginationStyle
import com.example.model.PdfOptimizationPreset
import com.example.model.SheetConfig
import com.example.model.normalizeRotationDegrees
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.cos.COSFloat
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSNumber
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdfparser.PDFStreamParser
import com.tom_roush.pdfbox.pdfwriter.ContentStreamWriter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Adobe Acrobat / Microsoft Word-grade PDF-code optimizer and content-aware image encoder.
 *
 * Eliminates hidden image-of-PDF rasterization paths by:
 * 1. Loading source PDFs with low-RAM disk-backed buffers ([MemoryUsageSetting]) so older
 *    devices never OOM and fall back to bitmap screenshots.
 * 2. Rewriting PDF color operators (`rg`/`RG`/`k`/`K`/`g`/`G`) directly inside vector Form XObject
 *    content streams for Eco / Ink-Saver mode—preserving 100% vector text and paths.
 * 3. Direct native `PDPage` COS cloning for 1-Up / crop / rotate / reorder / split exports.
 * 4. Zero-reencode direct JPEG stream passthrough and content-aware compression (monochrome scan
 *    vs. flat diagram vs. continuous-tone photograph) for genuine camera photos/scans.
 */
object PdfCodeOptimizer {

    enum class RasterContentKind {
        MONOCHROME_TEXT_SCAN,
        FLAT_GRAPHIC,
        CONTINUOUS_PHOTO
    }

    /**
     * Loads a source PDF safely on low-RAM older devices using mixed memory + temp-file buffering,
     * falling back to empty-password unlock for owner-locked (print/view allowed) PDFs.
     */
    fun loadDocumentLowRam(file: File, heapBudgetBytes: Long = 4L * 1024L * 1024L): PDDocument {
        val memSetting = MemoryUsageSetting.setupMixed(heapBudgetBytes.coerceAtLeast(1024L * 1024L))
        return try {
            PDDocument.load(file, memSetting)
        } catch (_: Throwable) {
            PDDocument.load(file, "", memSetting)
        }
    }

    /**
     * Returns true when [text] can be encoded cleanly with standard PDF WinAnsi Core-14 Type1 fonts
     * (0 KB embedded font overhead vs. 300–500 KB TTF embedding, just like Word & Acrobat).
     */
    private val WIN_ANSI_EXTRA_CODEPOINTS = intArrayOf(
        0x20AC, // €
        0x201A, // ‚
        0x0192, // ƒ
        0x201E, // „
        0x2026, // …
        0x2020, // †
        0x2021, // ‡
        0x02C6, // ˆ
        0x2030, // ‰
        0x0160, // Š
        0x2039, // ‹
        0x0152, // Œ
        0x017D, // Ž
        0x2018, // ‘
        0x2019, // ’
        0x201C, // “
        0x201D, // ”
        0x2022, // •
        0x2013, // –
        0x2014, // —
        0x02DC, // ˜
        0x2122, // ™
        0x0161, // š
        0x203A, // ›
        0x0153, // œ
        0x017E, // ž
        0x0178  // Ÿ
    )

    fun canEncodeWithWinAnsi(text: String): Boolean {
        for (ch in text) {
            val code = ch.code
            if (code == 0x09 || code == 0x0A || code == 0x0D) continue
            if (code in 0x20..0x7E) continue
            if (code in 0xA0..0xFF) continue
            var matchedExtra = false
            for (extra in WIN_ANSI_EXTRA_CODEPOINTS) {
                if (extra == code) {
                    matchedExtra = true
                    break
                }
            }
            if (matchedExtra) continue
            return false
        }
        return true
    }

    /**
     * Pure JVM-testable luminance + ink-saver curve mapping RGB `[0..1]` to light-ink grayscale `[0..1]`.
     * Matches Page Weaver's Eco Toner-Saver visual curve while operating purely on PDF vector operators.
     */
    fun convertRgbToEcoGray(r: Float, g: Float, b: Float): Float {
        val rr = r.coerceIn(0f, 1f)
        val gg = g.coerceIn(0f, 1f)
        val bb = b.coerceIn(0f, 1f)
        val lum = (0.299f * rr + 0.587f * gg + 0.114f * bb).coerceIn(0f, 1f)
        return (0.26f + 0.74f * lum).coerceIn(0f, 1f)
    }

    /**
     * Pure JVM-testable CMYK `[0..1]` to light-ink grayscale `[0..1]` conversion for PDF vector streams.
     */
    fun convertCmykToEcoGray(c: Float, m: Float, y: Float, k: Float): Float {
        val cc = c.coerceIn(0f, 1f)
        val mm = m.coerceIn(0f, 1f)
        val yy = y.coerceIn(0f, 1f)
        val kk = k.coerceIn(0f, 1f)
        val r = (1f - cc) * (1f - kk)
        val g = (1f - mm) * (1f - kk)
        val b = (1f - yy) * (1f - kk)
        return convertRgbToEcoGray(r, g, b)
    }

    /**
     * Rewrites PDF vector color operators (`rg`, `RG`, `k`, `K`, `g`, `G`) directly inside a
     * `PDFormXObject` content stream so Eco / Ink-Saver mode keeps 100% vector text, fonts, and
     * Bézier paths instead of rasterizing the page into a multi-megabyte bitmap.
     */
    fun applyEcoColorTransformToForm(form: PDFormXObject): Boolean {
        return try {
            val parser = PDFStreamParser(form)
            parser.parse()
            val tokens = parser.tokens ?: return false
            if (tokens.isEmpty()) return true

            val rewritten = ArrayList<Any>(tokens.size)
            for (token in tokens) {
                if (token is Operator) {
                    when (token.name) {
                        "rg", "RG" -> {
                            if (rewritten.size >= 3 &&
                                rewritten[rewritten.size - 1] is COSNumber &&
                                rewritten[rewritten.size - 2] is COSNumber &&
                                rewritten[rewritten.size - 3] is COSNumber
                            ) {
                                val b = (rewritten.removeAt(rewritten.size - 1) as COSNumber).floatValue()
                                val g = (rewritten.removeAt(rewritten.size - 1) as COSNumber).floatValue()
                                val r = (rewritten.removeAt(rewritten.size - 1) as COSNumber).floatValue()
                                val gray = convertRgbToEcoGray(r, g, b)
                                rewritten.add(COSFloat(gray))
                                rewritten.add(Operator.getOperator(if (token.name == "rg") "g" else "G"))
                            } else {
                                rewritten.add(token)
                            }
                        }
                        "k", "K" -> {
                            if (rewritten.size >= 4 &&
                                rewritten[rewritten.size - 1] is COSNumber &&
                                rewritten[rewritten.size - 2] is COSNumber &&
                                rewritten[rewritten.size - 3] is COSNumber &&
                                rewritten[rewritten.size - 4] is COSNumber
                            ) {
                                val k = (rewritten.removeAt(rewritten.size - 1) as COSNumber).floatValue()
                                val y = (rewritten.removeAt(rewritten.size - 1) as COSNumber).floatValue()
                                val m = (rewritten.removeAt(rewritten.size - 1) as COSNumber).floatValue()
                                val c = (rewritten.removeAt(rewritten.size - 1) as COSNumber).floatValue()
                                val gray = convertCmykToEcoGray(c, m, y, k)
                                rewritten.add(COSFloat(gray))
                                rewritten.add(Operator.getOperator(if (token.name == "k") "g" else "G"))
                            } else {
                                rewritten.add(token)
                            }
                        }
                        "g", "G" -> {
                            if (rewritten.isNotEmpty() && rewritten[rewritten.size - 1] is COSNumber) {
                                val lum = (rewritten.removeAt(rewritten.size - 1) as COSNumber).floatValue()
                                val eco = (0.26f + 0.74f * lum.coerceIn(0f, 1f)).coerceIn(0f, 1f)
                                rewritten.add(COSFloat(eco))
                                rewritten.add(token)
                            } else {
                                rewritten.add(token)
                            }
                        }
                        else -> rewritten.add(token)
                    }
                } else {
                    rewritten.add(token)
                }
            }

            form.cosObject.createOutputStream(COSName.FLATE_DECODE).use { out ->
                ContentStreamWriter(out).writeTokens(rewritten)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Checks whether [sheets] + [config] qualify for the ultra-fast **Direct Native PDPage Clone**
     * path (1-Up PDF-backed document with no overlays, watermarks, Eco transforms, or cell pans).
     * Cloning native `PDPage` COS dictionaries directly preserves interactive links, annotations,
     * fonts, and vector streams at near-zero CPU/RAM cost.
     */
    fun canUseDirectNativePageClone(
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        workspacePageLookup: Map<String, PageItem>
    ): Boolean {
        if (sheets.isEmpty()) return false
        if (config.layoutMode != LayoutMode.ONE_IN_ONE) return false
        if (config.impositionOrder != ImpositionOrder.SEQUENTIAL) return false
        if (config.isEcoMode || config.cmykSimulationMode) return false
        if (config.drawMargins && config.marginPt > 0.5f) return false
        if (config.showCutLines || config.showSheetPageNumbers || config.showOriginalBadge) return false
        if (config.showPrinterSlug || config.showBatesNumbering) return false
        if (config.paginationStyle != PaginationStyle.NONE) return false
        if (config.watermarkText.isNotBlank() || config.qrStampText.isNotBlank() || config.signatureStampText.isNotBlank()) return false
        if (config.duplexBackOffsetXPt != 0f || config.duplexBackOffsetYPt != 0f) return false
        if (config.cellTransforms.isNotEmpty()) return false

        var validPages = 0
        for (sheet in sheets) {
            if (sheet.cells.size != 1) return false
            val cell = sheet.cells[0]
            if (cell.isTiled || normalizeRotationDegrees(cell.rotationOffset) != 0) return false
            val rawPage = cell.pageItem ?: return false
            val page = WorkspaceBitmapBufferResolver.resolveAuthoritativePage(rawPage, workspacePageLookup)
            if (page.isBlank) return false
            if (page.textEdits.isNotEmpty()) return false
            val path = page.pdfFilePath ?: return false
            val f = File(path)
            if (!f.exists() || f.length() <= 0L) return false
            // If user selected a different paper size, orientation, or crop than the raw PDF page,
            // route through VectorPdfWriter.drawVectorCell so the page scales and centers cleanly
            // on the requested sheet while remaining 100% vector.
            val hasCrop = page.cropRect?.let { !it.isFull } == true
            if (hasCrop) return false
            if (page.pdfPageWidthPt > 0 && page.pdfPageHeightPt > 0) {
                val quarterRot = normalizeRotationDegrees(page.rotationDegrees) % 180 == 90
                val pageOrientedW = if (quarterRot) page.pdfPageHeightPt.toFloat() else page.pdfPageWidthPt.toFloat()
                val pageOrientedH = if (quarterRot) page.pdfPageWidthPt.toFloat() else page.pdfPageHeightPt.toFloat()
                if (kotlin.math.abs(pageOrientedW - sheet.sheetWidth) > 4f ||
                    kotlin.math.abs(pageOrientedH - sheet.sheetHeight) > 4f
                ) {
                    return false
                }
            }
            validPages++
        }
        return validPages > 0
    }

    /**
     * Directly clones native PDF pages into [outFile], applying `/CropBox` and `/Rotate` updates
     * strictly in PDF dictionary code—zero rasterization, zero Form XObject wrapping overhead.
     */
    fun tryDirectNativePageCloneExport(
        sheets: List<ComposedSheet>,
        config: SheetConfig,
        outFile: File,
        workspacePageLookup: Map<String, PageItem>,
        applyMetadataAndSecurity: (PDDocument, SheetConfig) -> Unit
    ): Boolean {
        if (!canUseDirectNativePageClone(sheets, config, workspacePageLookup)) return false

        val sourceDocs = linkedMapOf<String, PDDocument>()
        val outDoc = PDDocument()
        return try {
            for (sheet in sheets) {
                val cell = sheet.cells[0]
                val rawPage = cell.pageItem ?: return false
                val pageItem = WorkspaceBitmapBufferResolver.resolveAuthoritativePage(
                    rawPage,
                    workspacePageLookup
                )
                val path = pageItem.pdfFilePath ?: return false
                val srcDoc = sourceDocs.getOrPut(path) { loadDocumentLowRam(File(path)) }
                if (pageItem.originalPageIndex !in 0 until srcDoc.numberOfPages) {
                    return false
                }
                val srcPage = srcDoc.getPage(pageItem.originalPageIndex)
                val imported = outDoc.importPage(srcPage)

                val existingRot = normalizeRotationDegrees(srcPage.rotation)
                val addedRot = normalizeRotationDegrees(pageItem.rotationDegrees)
                val finalRot = normalizeRotationDegrees(existingRot + addedRot)
                imported.rotation = finalRot

                val crop = pageItem.cropRect?.takeIf { !it.isFull }
                if (crop != null) {
                    val baseBox = srcPage.cropBox ?: srcPage.mediaBox
                    if (baseBox != null) {
                        val updatedBox = computeCroppedPdfBox(baseBox, finalRot, crop)
                        imported.cropBox = updatedBox
                        imported.mediaBox = updatedBox
                    }
                }
            }

            applyMetadataAndSecurity(outDoc, config)
            outDoc.save(outFile)
            outFile.exists() && outFile.length() > 0L
        } catch (_: Throwable) {
            false
        } finally {
            try { outDoc.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfCodeOptimizer", "Ignored Throwable", ignoredEx) }
            sourceDocs.values.forEach { src ->
                try { src.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfCodeOptimizer", "Ignored Throwable", ignoredEx) }
            }
        }
    }

    /**
     * Pure coordinate transform mapping normalized oriented UI [crop] coordinates (`0..1` top-down)
     * onto unrotated PDF [baseBox] user-space coordinates (`lowerLeftX/Y .. upperRightX/Y`).
     */
    internal fun computeCroppedPdfBox(
        baseBox: PDRectangle,
        totalRotationDeg: Int,
        crop: CropRect
    ): PDRectangle {
        // Un-rotate the normalized crop rect back into unrotated page space (top-down)
        val unrotCrop = crop.rotated(normalizeRotationDegrees(360 - normalizeRotationDegrees(totalRotationDeg)))
        val w = baseBox.width.coerceAtLeast(1f)
        val h = baseBox.height.coerceAtLeast(1f)
        val llx = baseBox.lowerLeftX + unrotCrop.left * w
        val urx = baseBox.lowerLeftX + unrotCrop.right * w
        val lly = baseBox.lowerLeftY + (1f - unrotCrop.bottom) * h
        val ury = baseBox.lowerLeftY + (1f - unrotCrop.top) * h
        return PDRectangle(
            llx,
            lly,
            (urx - llx).coerceAtLeast(4f),
            (ury - lly).coerceAtLeast(4f)
        )
    }

    /**
     * Fast strided pixel classifier (pure JVM-testable on ARGB arrays) modeled after Adobe Acrobat's
     * Mixed Raster Content / Smart Image Optimizer:
     * - [RasterContentKind.MONOCHROME_TEXT_SCAN]: Near-zero color saturation & bimodal dark-on-light text.
     * - [RasterContentKind.FLAT_GRAPHIC]: Very few distinct quantized colors (charts, slides, diagrams).
     * - [RasterContentKind.CONTINUOUS_PHOTO]: Rich photographic gradients and varied colors.
     */
    fun classifySampledPixels(argbSamples: IntArray): RasterContentKind {
        if (argbSamples.isEmpty()) return RasterContentKind.CONTINUOUS_PHOTO
        var colorfulCount = 0
        var extremePaperOrInkCount = 0
        val quantizedBuckets = hashSetOf<Int>()

        for (px in argbSamples) {
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val maxC = max(r, max(g, b))
            val minC = min(r, min(g, b))
            val chroma = maxC - minC
            if (chroma > 26) {
                colorfulCount++
            }
            val lum = (77 * r + 150 * g + 29 * b) ushr 8
            if (lum >= 210 || lum <= 70) {
                extremePaperOrInkCount++
            }
            // 4-bit per channel color bucket (4096 possible buckets)
            quantizedBuckets.add(((r ushr 4) shl 8) or ((g ushr 4) shl 4) or (b ushr 4))
        }

        val total = argbSamples.size.toFloat()
        val colorfulFrac = colorfulCount / total
        val bimodalFrac = extremePaperOrInkCount / total

        if (colorfulFrac < 0.035f && bimodalFrac > 0.74f) {
            return RasterContentKind.MONOCHROME_TEXT_SCAN
        }
        if (quantizedBuckets.size <= 48 && bimodalFrac > 0.55f) {
            return RasterContentKind.FLAT_GRAPHIC
        }
        return RasterContentKind.CONTINUOUS_PHOTO
    }

    fun classifyImageContent(bitmap: Bitmap): RasterContentKind {
        if (bitmap.isRecycled || bitmap.width < 8 || bitmap.height < 8) {
            return RasterContentKind.CONTINUOUS_PHOTO
        }
        return try {
            val w = bitmap.width
            val h = bitmap.height
            val stepX = max(1, w / 36)
            val stepY = max(1, h / 36)
            val samples = ArrayList<Int>(1400)
            var y = stepY / 2
            while (y < h) {
                var x = stepX / 2
                while (x < w) {
                    samples.add(bitmap.getPixel(x, y))
                    x += stepX
                }
                y += stepY
            }
            classifySampledPixels(samples.toIntArray())
        } catch (_: Throwable) {
            RasterContentKind.CONTINUOUS_PHOTO
        }
    }

    /**
     * Checks if an untouched JPEG file on disk can be embedded straight into the output PDF
     * with zero decode / zero re-encode (instant speed, zero generation loss, tiny file size).
     */
    fun tryDirectJpegPassthrough(
        outDoc: PDDocument,
        pageItem: PageItem,
        config: SheetConfig,
        preset: PdfOptimizationPreset,
        hasSubCrop: Boolean
    ): PDImageXObject? {
        if (!preset.allowDirectJpegPassthrough) return null
        if (hasSubCrop || pageItem.isCropped) return null
        if (normalizeRotationDegrees(pageItem.rotationDegrees) != 0) return null
        if (config.isEcoMode || config.cmykSimulationMode) return null
        val path = pageItem.sourceImagePath ?: return null
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null
        val lower = file.name.lowercase()
        if (!lower.endsWith(".jpg") && !lower.endsWith(".jpeg")) return null

        return try {
            // Only passthrough when EXIF orientation is normal (otherwise rotation must be applied)
            val orientation = ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            if (orientation != ExifInterface.ORIENTATION_NORMAL && orientation != ExifInterface.ORIENTATION_UNDEFINED) {
                return null
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val maxDim = max(bounds.outWidth, bounds.outHeight)
            if (maxDim <= 0 || maxDim > preset.maxLongEdgePx + 400) {
                return null
            }
            PDImageXObject.createFromFile(file.absolutePath, outDoc)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Encodes a prepared opaque bitmap into a [PDImageXObject] using Adobe/Word content-aware
     * compression rules according to [preset].
     */
    fun encodeSmartPdfImageXObject(
        outDoc: PDDocument,
        prepared: Bitmap,
        preset: PdfOptimizationPreset,
        fallbackQuality: Float
    ): PDImageXObject {
        if (preset.forceLosslessAllRaster) {
            return try {
                LosslessFactory.createFromImage(outDoc, prepared)
            } catch (_: OutOfMemoryError) {
                JPEGFactory.createFromImage(outDoc, prepared, 0.98f)
            }
        }

        val kind = classifyImageContent(prepared)
        return when (kind) {
            RasterContentKind.MONOCHROME_TEXT_SCAN -> {
                if (preset.preferCrispGrayscaleForTextScans) {
                    var grayBmp: Bitmap? = null
                    try {
                        // Flatten to clean high-contrast grayscale (removes RGB noise & shrinks stream)
                        val gBmp = Bitmap.createBitmap(prepared.width, prepared.height, Bitmap.Config.ARGB_8888)
                        grayBmp = gBmp
                        val c = Canvas(gBmp)
                        c.drawColor(Color.WHITE)
                        val cm = ColorMatrix().apply {
                            setSaturation(0f)
                            // Gentle contrast lift so paper snaps pure white and text stays jet-crisp
                            postConcat(
                                ColorMatrix(
                                    floatArrayOf(
                                        1.18f, 0f, 0f, 0f, -18f,
                                        0f, 1.18f, 0f, 0f, -18f,
                                        0f, 0f, 1.18f, 0f, -18f,
                                        0f, 0f, 0f, 1f, 0f
                                    )
                                )
                            )
                        }
                        val p = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) }
                        c.drawBitmap(prepared, 0f, 0f, p)
                        JPEGFactory.createFromImage(outDoc, gBmp, max(preset.photoJpegQuality, 0.88f))
                    } catch (_: Throwable) {
                        JPEGFactory.createFromImage(outDoc, prepared, preset.photoJpegQuality)
                    } finally {
                        grayBmp?.let { if (!it.isRecycled) it.recycle() }
                    }
                } else {
                    JPEGFactory.createFromImage(outDoc, prepared, max(preset.photoJpegQuality, 0.92f))
                }
            }
            RasterContentKind.FLAT_GRAPHIC -> {
                // Diagrams, charts, and screenshots compress tiny & razor-sharp with lossless Flate
                try {
                    LosslessFactory.createFromImage(outDoc, prepared)
                } catch (_: OutOfMemoryError) {
                    JPEGFactory.createFromImage(outDoc, prepared, max(preset.photoJpegQuality, 0.94f))
                }
            }
            RasterContentKind.CONTINUOUS_PHOTO -> {
                val q = min(max(preset.photoJpegQuality, 0.72f), max(fallbackQuality, preset.photoJpegQuality))
                    .coerceIn(0.70f, 0.98f)
                JPEGFactory.createFromImage(outDoc, prepared, q)
            }
        }
    }
}
