package com.example.print

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.model.PaperSize
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Standards-compliant PWG Raster (PWG 5102.4 / IPP Everywhere / Mopria) encoder.
 *
 * Converts a PDF file into a PackBits-compressed PWG Raster stream (`RaS2` + 1796-byte
 * big-endian page headers + RLE-compressed sRGB/sGray scanlines) using Android's native
 * [PdfRenderer] so modern Wi-Fi printers (HP Ink Tank, DeskJet, Envy, Canon, Epson, Brother)
 * can print silently in the background over IPP/IPPS without opening Android's system print UI.
 */
object PwgRasterEncoder {

    internal const val HEADER_SIZE_BYTES = 1796
    internal const val COLOR_SPACE_SGRAY = 18
    internal const val COLOR_SPACE_SRGB = 19

    data class PageGeometry(
        val mediaName: String,
        val widthPts: Int,
        val heightPts: Int,
        val widthPx: Int,
        val heightPx: Int,
        val dpi: Int
    )

    fun resolvePortraitGeometry(paperSize: PaperSize, dpi: Int): PageGeometry {
        val safeDpi = dpi.coerceIn(150, 600)
        // Portrait physical tray dimensions in PostScript points (1/72 inch) and exact mm-derived px
        val (mediaName, widthPts, heightPts, widthIn, heightIn) = when (paperSize) {
            PaperSize.A4 -> Tuple5("iso_a4_210x297mm", 595, 842, 210.0 / 25.4, 297.0 / 25.4)
            PaperSize.LETTER -> Tuple5("na_letter_8.5x11in", 612, 792, 8.5, 11.0)
            PaperSize.LEGAL -> Tuple5("na_legal_8.5x14in", 612, 1008, 8.5, 14.0)
            PaperSize.TABLOID -> Tuple5("na_ledger_11x17in", 792, 1224, 11.0, 17.0)
            PaperSize.A3 -> Tuple5("iso_a3_297x420mm", 842, 1191, 297.0 / 25.4, 420.0 / 25.4)
        }
        val widthPx = (widthIn * safeDpi).roundToInt().coerceAtLeast(1)
        val heightPx = (heightIn * safeDpi).roundToInt().coerceAtLeast(1)
        return PageGeometry(
            mediaName = mediaName,
            widthPts = widthPts,
            heightPts = heightPts,
            widthPx = widthPx,
            heightPx = heightPx,
            dpi = safeDpi
        )
    }

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

    /**
     * Renders every page of [pdfFile] into a PWG Raster file at [outputFile].
     * Landscape PDF pages are automatically rotated 90° clockwise onto portrait physical media
     * to match standard paper tray orientation and prevent printer paper-size mismatch errors.
     *
     * @return total number of physical raster pages written, or 0 on failure.
     */
    fun encodePdfToPwgRaster(
        pdfFile: File,
        outputFile: File,
        paperSize: PaperSize,
        dpi: Int = 300,
        copies: Int = 1,
        monochrome: Boolean = false,
        useSGrayColorSpace: Boolean = false,
        duplex: Boolean = false,
        shortEdgeTumble: Boolean = false,
        printQualityEnum: Int = 4,
        onPageProgress: ((pageIndex: Int, totalPages: Int) -> Unit)? = null
    ): Int {
        if (!pdfFile.exists() || pdfFile.length() == 0L) return 0

        val safeCopies = copies.coerceIn(1, 99)
        var effectiveDpi = dpi.coerceIn(150, 600)
        var bitmap: Bitmap? = null
        var geometry = resolvePortraitGeometry(paperSize, effectiveDpi)

        // Allocate a single reusable page bitmap; fall back gracefully if device RAM is tight
        for (candidateDpi in listOf(effectiveDpi, 300, 200, 150).distinct()) {
            try {
                geometry = resolvePortraitGeometry(paperSize, candidateDpi)
                bitmap = Bitmap.createBitmap(geometry.widthPx, geometry.heightPx, Bitmap.Config.ARGB_8888)
                effectiveDpi = candidateDpi
                break
            } catch (_: OutOfMemoryError) {
                bitmap?.recycle()
                bitmap = null
            }
        }
        val pageBitmap = bitmap ?: return 0

        val encodeAsGray = monochrome && useSGrayColorSpace
        val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        try {
            PdfRenderer(pfd).use { renderer ->
                val srcPageCount = renderer.pageCount
                if (srcPageCount <= 0) return 0

                val totalOutputPages = srcPageCount * safeCopies
                val rowCurrent = IntArray(geometry.widthPx)
                val rowPrevious = IntArray(geometry.widthPx)

                BufferedOutputStream(FileOutputStream(outputFile), 65536).use { out ->
                    // PWG Raster Sync Word ("RaS2" big-endian)
                    out.write('R'.code)
                    out.write('a'.code)
                    out.write('S'.code)
                    out.write('2'.code)

                    val pageHeader = buildPageHeader(
                        geometry = geometry,
                        useSGray = encodeAsGray,
                        duplex = duplex,
                        shortEdgeTumble = shortEdgeTumble,
                        totalPages = totalOutputPages,
                        printQualityEnum = printQualityEnum
                    )

                    var writtenPages = 0
                    for (copyIdx in 0 until safeCopies) {
                        for (pageIdx in 0 until srcPageCount) {
                            onPageProgress?.invoke(writtenPages + 1, totalOutputPages)
                            renderer.openPage(pageIdx).use { page ->
                                pageBitmap.eraseColor(Color.WHITE)
                                val matrix = computeFitToPortraitMatrix(
                                    srcWidth = page.width.toFloat(),
                                    srcHeight = page.height.toFloat(),
                                    dstWidth = geometry.widthPx.toFloat(),
                                    dstHeight = geometry.heightPx.toFloat()
                                )
                                page.render(
                                    pageBitmap,
                                    null,
                                    matrix,
                                    PdfRenderer.Page.RENDER_MODE_FOR_PRINT
                                )
                            }

                            out.write(pageHeader)
                            writeBitmapAsPackBitsRaster(
                                bitmap = pageBitmap,
                                rowCurrent = rowCurrent,
                                rowPrevious = rowPrevious,
                                encodeAsGray = encodeAsGray,
                                forceGrayscaleInRgb = monochrome && !encodeAsGray,
                                out = out
                            )
                            writtenPages++
                        }
                    }
                    out.flush()
                    return writtenPages
                }
            }
        } finally {
            pageBitmap.recycle()
            runCatching { pfd.close() }.onFailure { com.example.util.AppLogger.d("PwgRasterEncoder", "Operation failed", it) }
        }
    }

    /**
     * Computes a transformation matrix that fits a PDF page cleanly onto portrait physical media,
     * rotating landscape pages 90° clockwise so they print cleanly on portrait-feed printers.
     */
    internal fun computeFitToPortraitMatrix(
        srcWidth: Float,
        srcHeight: Float,
        dstWidth: Float,
        dstHeight: Float
    ): Matrix {
        val safeW = srcWidth.coerceAtLeast(1f)
        val safeH = srcHeight.coerceAtLeast(1f)
        val matrix = Matrix()
        if (safeW > safeH && dstHeight >= dstWidth) {
            // Landscape source page -> rotate 90° clockwise onto portrait sheet
            val scale = min(dstHeight / safeW, dstWidth / safeH)
            val drawnW = safeH * scale
            val drawnH = safeW * scale
            val tx = (dstWidth - drawnW) * 0.5f + drawnW
            val ty = (dstHeight - drawnH) * 0.5f
            matrix.postScale(scale, scale)
            matrix.postRotate(90f)
            matrix.postTranslate(tx, ty)
        } else {
            val scale = min(dstWidth / safeW, dstHeight / safeH)
            val drawnW = safeW * scale
            val drawnH = safeH * scale
            val tx = (dstWidth - drawnW) * 0.5f
            val ty = (dstHeight - drawnH) * 0.5f
            matrix.postScale(scale, scale)
            matrix.postTranslate(tx, ty)
        }
        return matrix
    }

    /**
     * Builds the exact 1796-byte big-endian PWG 5102.4 page header.
     */
    internal fun buildPageHeader(
        geometry: PageGeometry,
        useSGray: Boolean,
        duplex: Boolean,
        shortEdgeTumble: Boolean,
        totalPages: Int,
        printQualityEnum: Int
    ): ByteArray {
        val baos = ByteArrayOutputStream(HEADER_SIZE_BYTES)
        val out = DataOutputStream(baos)

        // 0..255: MediaClass (64), MediaColor (64), MediaType (64), OutputType (64)
        writeFixedString(out, "PwgRaster", 64)
        writeFixedString(out, "", 64)
        writeFixedString(out, "", 64)
        writeFixedString(out, "", 64)

        // 256..275
        out.writeInt(0) // AdvanceDistance
        out.writeInt(0) // AdvanceMedia
        out.writeInt(0) // Collate
        out.writeInt(0) // CutMedia
        out.writeInt(if (duplex) 1 else 0) // Duplex

        // 276..283: HWResolution[2]
        out.writeInt(geometry.dpi)
        out.writeInt(geometry.dpi)

        // 284..299: ImagingBoundingBox[4]
        repeat(4) { out.writeInt(0) }

        // 300..319
        out.writeInt(0) // InsertSheet
        out.writeInt(0) // Jog
        out.writeInt(0) // LeadingEdge
        out.writeInt(0) // Margins[0]
        out.writeInt(0) // Margins[1]

        // 320..351
        out.writeInt(0) // ManualFeed
        out.writeInt(0) // MediaPosition
        out.writeInt(0) // MediaWeight
        out.writeInt(0) // MirrorPrint
        out.writeInt(0) // NegativePrint
        out.writeInt(1) // NumCopies (copies unrolled into raster pages for universal compatibility)
        out.writeInt(0) // Orientation
        out.writeInt(0) // OutputFaceUp

        // 352..359: PageSize[2] (PostScript points)
        out.writeInt(geometry.widthPts)
        out.writeInt(geometry.heightPts)

        // 360..371
        out.writeInt(0) // Separations
        out.writeInt(0) // TraySwitch
        out.writeInt(if (duplex && shortEdgeTumble) 1 else 0) // Tumble

        // 372..423: CUPS/PWG Raster pixel format
        val bitsPerPixel = if (useSGray) 8 else 24
        val bytesPerLine = if (useSGray) geometry.widthPx else geometry.widthPx * 3
        val colorSpace = if (useSGray) COLOR_SPACE_SGRAY else COLOR_SPACE_SRGB
        val numColors = if (useSGray) 1 else 3

        out.writeInt(geometry.widthPx)   // 372: cupsWidth
        out.writeInt(geometry.heightPx)  // 376: cupsHeight
        out.writeInt(0)                  // 380: cupsMediaType
        out.writeInt(8)                  // 384: cupsBitsPerColor
        out.writeInt(bitsPerPixel)       // 388: cupsBitsPerPixel
        out.writeInt(bytesPerLine)       // 392: cupsBytesPerLine
        out.writeInt(0)                  // 396: cupsColorOrder (chunky)
        out.writeInt(colorSpace)         // 400: cupsColorSpace (18=sGray, 19=sRGB)
        out.writeInt(0)                  // 404: cupsCompression
        out.writeInt(0)                  // 408: cupsRowCount
        out.writeInt(0)                  // 412: cupsRowFeed
        out.writeInt(0)                  // 416: cupsRowStep
        out.writeInt(numColors)          // 420: cupsNumColors

        // 424..451: 7 floats (borderless scaling, cupsPageSize[2], cupsImagingBBox[4])
        repeat(7) { out.writeInt(0) }

        // 452..515: cupsInteger[16]
        out.writeInt(totalPages.coerceAtLeast(1))            // [0] TotalPageCount
        out.writeInt(1)                                      // [1] CrossFeedTransform
        out.writeInt(1)                                      // [2] FeedTransform
        out.writeInt(0)                                      // [3] ImageBoxLeft
        out.writeInt(0)                                      // [4] ImageBoxTop
        out.writeInt(0)                                      // [5] ImageBoxRight
        out.writeInt(0)                                      // [6] ImageBoxBottom
        out.writeInt(0x00FFFFFF)                             // [7] AlternatePrimary (white)
        out.writeInt(printQualityEnum.coerceIn(3, 5))        // [8] PrintQuality (3=Draft, 4=Normal, 5=High)
        repeat(7) { out.writeInt(0) }                        // [9..15]

        // 516..579: cupsReal[16] (64 bytes)
        repeat(16) { out.writeInt(0) }

        // 580..1603: cupsString[16][64] (1024 bytes)
        out.write(ByteArray(1024))

        // 1604..1731: cupsMarkerType (64) + cupsRenderingIntent (64)
        out.write(ByteArray(128))

        // 1732..1795: cupsPageSizeName (64 bytes)
        writeFixedString(out, geometry.mediaName, 64)

        out.flush()
        return baos.toByteArray()
    }

    private fun writeFixedString(out: DataOutputStream, text: String, length: Int) {
        val bytes = ByteArray(length)
        val encoded = text.toByteArray(StandardCharsets.US_ASCII)
        val copyLen = min(encoded.size, length - 1)
        System.arraycopy(encoded, 0, bytes, 0, copyLen)
        out.write(bytes)
    }

    private fun writeBitmapAsPackBitsRaster(
        bitmap: Bitmap,
        rowCurrent: IntArray,
        rowPrevious: IntArray,
        encodeAsGray: Boolean,
        forceGrayscaleInRgb: Boolean,
        out: OutputStream
    ) {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return

        val lineBuf = ByteArrayOutputStream(width * (if (encodeAsGray) 1 else 3) + 64)

        var y = 0
        while (y < height) {
            bitmap.getPixels(rowCurrent, 0, width, 0, y, width, 1)
            normalizeRowPixels(rowCurrent, encodeAsGray || forceGrayscaleInRgb)

            // Count identical consecutive scanlines (up to 256 per PWG 5102.4)
            var repeatLines = 1
            while (y + repeatLines < height && repeatLines < 256) {
                bitmap.getPixels(rowPrevious, 0, width, 0, y + repeatLines, width, 1)
                normalizeRowPixels(rowPrevious, encodeAsGray || forceGrayscaleInRgb)
                if (rowCurrent.contentEquals(rowPrevious)) {
                    repeatLines++
                } else {
                    break
                }
            }

            lineBuf.reset()
            encodePackBitsScanline(
                pixels = rowCurrent,
                width = width,
                encodeAsGray = encodeAsGray,
                out = lineBuf
            )
            out.write((repeatLines - 1) and 0xFF)
            lineBuf.writeTo(out)
            y += repeatLines
        }
    }

    private fun normalizeRowPixels(row: IntArray, toGrayscale: Boolean) {
        if (toGrayscale) {
            for (i in row.indices) {
                val p = row[i]
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val luma = ((77 * r + 150 * g + 29 * b) ushr 8) and 0xFF
                row[i] = (luma shl 16) or (luma shl 8) or luma
            }
        } else {
            for (i in row.indices) {
                row[i] = row[i] and 0x00FFFFFF
            }
        }
    }

    /**
     * PWG 5102.4 §4.3.1 PackBits pixel-run encoder for a single scanline (without the leading
     * line-repeat byte).
     *
     * - Control `0..127` (`count - 1`): repeat next single pixel `count` (`1..128`) times.
     * - Control `129..255` (`257 - count`): copy next `count` (`2..128`) literal pixels.
     */
    internal fun encodePackBitsScanline(
        pixels: IntArray,
        width: Int,
        encodeAsGray: Boolean,
        out: OutputStream
    ) {
        var x = 0
        while (x < width) {
            val current = pixels[x]
            if (x + 1 < width && pixels[x + 1] == current) {
                var runLen = 2
                while (x + runLen < width && runLen < 128 && pixels[x + runLen] == current) {
                    runLen++
                }
                out.write((runLen - 1) and 0xFF)
                writePixel(out, current, encodeAsGray)
                x += runLen
            } else {
                var litLen = 1
                while (x + litLen < width && litLen < 128) {
                    if (x + litLen + 1 < width && pixels[x + litLen] == pixels[x + litLen + 1]) {
                        break
                    }
                    litLen++
                }
                if (litLen == 1) {
                    // Single literal pixel uses repeat-1 packet (0x00)
                    out.write(0)
                    writePixel(out, current, encodeAsGray)
                } else {
                    // 2..128 literal pixels use (257 - litLen) -> 255..129
                    out.write((257 - litLen) and 0xFF)
                    for (i in 0 until litLen) {
                        writePixel(out, pixels[x + i], encodeAsGray)
                    }
                }
                x += litLen
            }
        }
    }

    private fun writePixel(out: OutputStream, rgb: Int, encodeAsGray: Boolean) {
        if (encodeAsGray) {
            out.write(rgb and 0xFF)
        } else {
            out.write((rgb ushr 16) and 0xFF)
            out.write((rgb ushr 8) and 0xFF)
            out.write(rgb and 0xFF)
        }
    }
}
