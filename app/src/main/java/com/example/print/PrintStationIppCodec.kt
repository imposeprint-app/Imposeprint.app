package com.example.print

import com.example.model.PaperSize
import com.example.model.SheetOrientation
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import kotlin.math.abs

/**
 * Pure IPP 1.1 / IPPS binary protocol builders, attribute parsers, and HTTP/1.1 framing helpers.
 */
internal object PrintStationIppCodec {

    internal fun buildGetPrinterAttributesRequest(
        printerUri: String,
        requestId: Int = 1
    ): ByteArray {
        val baos = ByteArrayOutputStream(320)
        val out = DataOutputStream(baos)

        out.writeByte(0x01)
        out.writeByte(0x01)
        out.writeShort(0x000B) // Get-Printer-Attributes
        out.writeInt(requestId)

        out.writeByte(0x01) // Operation Attributes
        writeIppStringAttr(out, 0x47, "attributes-charset", "utf-8")
        writeIppStringAttr(out, 0x48, "attributes-natural-language", "en")
        writeIppStringAttr(out, 0x45, "printer-uri", printerUri)
        writeIppStringAttr(out, 0x44, "requested-attributes", "document-format-supported")
        writeIppAdditionalStringValue(out, 0x44, "sides-supported")
        writeIppAdditionalStringValue(out, 0x44, "color-supported")
        writeIppAdditionalStringValue(out, 0x44, "print-color-mode-supported")
        writeIppAdditionalStringValue(out, 0x44, "print-quality-supported")
        writeIppAdditionalStringValue(out, 0x44, "pwg-raster-document-resolution-supported")
        writeIppAdditionalStringValue(out, 0x44, "pwg-raster-document-type-supported")
        writeIppAdditionalStringValue(out, 0x44, "printer-resolution-supported")
        writeIppAdditionalStringValue(out, 0x44, "media-supported")
        writeIppAdditionalStringValue(out, 0x44, "media-ready")
        writeIppAdditionalStringValue(out, 0x44, "printer-input-tray")
        writeIppAdditionalStringValue(out, 0x44, "marker-names")
        writeIppAdditionalStringValue(out, 0x44, "marker-levels")
        writeIppAdditionalStringValue(out, 0x44, "marker-colors")
        writeIppAdditionalStringValue(out, 0x44, "marker-types")
        writeIppAdditionalStringValue(out, 0x44, "printer-is-accepting-jobs")
        writeIppAdditionalStringValue(out, 0x44, "printer-make-and-model")
        writeIppAdditionalStringValue(out, 0x44, "printer-state")
        writeIppAdditionalStringValue(out, 0x44, "printer-state-reasons")

        out.writeByte(0x03) // End of Attributes
        out.flush()
        return baos.toByteArray()
    }

    internal fun buildGetJobAttributesRequest(
        printerUri: String,
        jobId: Int,
        requestId: Int = 2
    ): ByteArray {
        val baos = ByteArrayOutputStream(200)
        val out = DataOutputStream(baos)
        out.writeByte(0x01)
        out.writeByte(0x01)
        out.writeShort(0x0009) // Get-Job-Attributes
        out.writeInt(requestId)

        out.writeByte(0x01)
        writeIppStringAttr(out, 0x47, "attributes-charset", "utf-8")
        writeIppStringAttr(out, 0x48, "attributes-natural-language", "en")
        writeIppStringAttr(out, 0x45, "printer-uri", printerUri)
        writeIppIntAttr(out, 0x21, "job-id", jobId)
        writeIppStringAttr(out, 0x44, "requested-attributes", "job-state")
        writeIppAdditionalStringValue(out, 0x44, "job-state-reasons")
        out.writeByte(0x03)
        out.flush()
        return baos.toByteArray()
    }

    internal fun buildCancelJobRequest(
        printerUri: String,
        jobId: Int,
        requestId: Int = 3
    ): ByteArray {
        val baos = ByteArrayOutputStream(200)
        val out = DataOutputStream(baos)
        out.writeByte(0x01)
        out.writeByte(0x01)
        out.writeShort(0x0008) // Cancel-Job
        out.writeInt(requestId)

        out.writeByte(0x01)
        writeIppStringAttr(out, 0x47, "attributes-charset", "utf-8")
        writeIppStringAttr(out, 0x48, "attributes-natural-language", "en")
        writeIppStringAttr(out, 0x45, "printer-uri", printerUri)
        writeIppIntAttr(out, 0x21, "job-id", jobId)
        writeIppStringAttr(out, 0x42, "requesting-user-name", "ImposePrint")
        out.writeByte(0x03)
        out.flush()
        return baos.toByteArray()
    }

    internal fun parseIppCapabilitiesResponse(body: ByteArray): IppPrinterCapabilities {
        if (body.size < 9) return IppPrinterCapabilities()
        val formats = linkedSetOf<String>()
        val sides = linkedSetOf<String>()
        val colorModes = linkedSetOf<String>()
        val rasterTypes = linkedSetOf<String>()
        val dpis = linkedSetOf<Int>()
        val qualities = linkedSetOf<Int>()
        val media = linkedSetOf<String>()
        val mediaReady = mutableListOf<String>()
        val markerNames = mutableListOf<String>()
        val markerLevels = mutableListOf<Int>()
        val markerColors = mutableListOf<String>()
        val markerTypes = mutableListOf<String>()
        val rawInputTrays = mutableListOf<String>()
        val stateReasons = linkedSetOf<String>()
        var colorSupported: Boolean? = null
        var isAcceptingJobs: Boolean? = null
        var makeAndModel = ""
        var printerState = 0

        var idx = 8
        var currentAttrName = ""
        while (idx < body.size) {
            val tag = body[idx].toInt() and 0xFF
            idx++
            if (tag == 0x03) break
            if (tag in 0x00..0x0F) {
                currentAttrName = ""
                continue
            }
            if (idx + 2 > body.size) break
            val nameLen = ((body[idx].toInt() and 0xFF) shl 8) or (body[idx + 1].toInt() and 0xFF)
            idx += 2
            if (idx + nameLen > body.size) break
            if (nameLen > 0) {
                currentAttrName = String(body, idx, nameLen, StandardCharsets.UTF_8)
                idx += nameLen
            }
            if (idx + 2 > body.size) break
            val valLen = ((body[idx].toInt() and 0xFF) shl 8) or (body[idx + 1].toInt() and 0xFF)
            idx += 2
            if (idx + valLen > body.size) break

            when (tag) {
                0x22 -> { // boolean
                    if (valLen == 1) {
                        val bVal = (body[idx].toInt() and 0xFF) != 0
                        when (currentAttrName) {
                            "color-supported" -> colorSupported = bVal
                            "printer-is-accepting-jobs" -> isAcceptingJobs = bVal
                        }
                    }
                }
                0x21, 0x23 -> { // integer / enum
                    if (valLen == 4) {
                        val intVal = ((body[idx].toInt() and 0xFF) shl 24) or
                            ((body[idx + 1].toInt() and 0xFF) shl 16) or
                            ((body[idx + 2].toInt() and 0xFF) shl 8) or
                            (body[idx + 3].toInt() and 0xFF)
                        when (currentAttrName) {
                            "printer-state" -> printerState = intVal
                            "print-quality-supported" -> if (intVal in 3..5) qualities.add(intVal)
                            "marker-levels" -> markerLevels.add(intVal)
                        }
                    }
                }
                0x30 -> { // octetString (e.g., printer-input-tray per PWG 5100.13)
                    if (currentAttrName == "printer-input-tray" && valLen > 0) {
                        val trayRaw = String(body, idx, valLen, StandardCharsets.UTF_8).trim()
                        if (trayRaw.isNotEmpty()) rawInputTrays.add(trayRaw)
                    }
                }
                in 0x41..0x4F -> {
                    val strVal = String(body, idx, valLen, StandardCharsets.UTF_8).trim()
                    if (strVal.isNotEmpty()) {
                        when (currentAttrName) {
                            "document-format-supported" -> formats.add(strVal)
                            "sides-supported" -> sides.add(strVal)
                            "print-color-mode-supported" -> colorModes.add(strVal)
                            "pwg-raster-document-type-supported" -> rasterTypes.add(strVal)
                            "media-supported" -> media.add(strVal)
                            "media-ready" -> if (strVal !in mediaReady) mediaReady.add(strVal)
                            "marker-names" -> markerNames.add(strVal)
                            "marker-colors" -> markerColors.add(strVal)
                            "marker-types" -> markerTypes.add(strVal)
                            "printer-input-tray" -> rawInputTrays.add(strVal)
                            "printer-make-and-model" -> if (makeAndModel.isBlank()) makeAndModel = strVal
                            "printer-state-reasons" -> if (!strVal.equals("none", ignoreCase = true)) stateReasons.add(strVal)
                        }
                    }
                }
                0x32 -> { // resolution
                    if (valLen == 9 && (
                            currentAttrName == "pwg-raster-document-resolution-supported" ||
                                currentAttrName == "printer-resolution-supported"
                            )
                    ) {
                        val xRes = ((body[idx].toInt() and 0xFF) shl 24) or
                            ((body[idx + 1].toInt() and 0xFF) shl 16) or
                            ((body[idx + 2].toInt() and 0xFF) shl 8) or
                            (body[idx + 3].toInt() and 0xFF)
                        val unit = body[idx + 8].toInt() and 0xFF
                        val dpi = if (unit == 4) (xRes * 2.54).toInt() else xRes
                        if (dpi in 72..2400) dpis.add(dpi)
                    }
                }
            }
            idx += valLen
        }

        // Build live Ink/Toner supply list from paired IPP marker-* attributes
        val supplyCount = maxOf(markerNames.size, markerLevels.size)
        val inkSupplies = mutableListOf<PrinterInkSupply>()
        for (i in 0 until supplyCount) {
            val mType = markerTypes.getOrNull(i).orEmpty()
            if (mType.contains("waste", ignoreCase = true) || mType.contains("fuser", ignoreCase = true)) {
                continue
            }
            val rawName = markerNames.getOrNull(i)?.takeIf { it.isNotBlank() } ?: "Supply ${i + 1}"
            val rawLevel = markerLevels.getOrNull(i) ?: -2
            val rawColor = markerColors.getOrNull(i)?.takeIf { it.startsWith("#") }
                ?: inferMarkerColorHex(rawName)
            inkSupplies.add(
                PrinterInkSupply(
                    name = rawName,
                    levelPercent = rawLevel.coerceIn(-3, 100),
                    colorHex = rawColor,
                    type = mType
                )
            )
        }

        // Build live Paper Tray list from printer-input-tray (or fallback to media-ready + paper state reasons)
        val parsedTrays = rawInputTrays.mapIndexedNotNull { idxTray, spec ->
            parseInputTraySpec(spec, idxTray, mediaReady)
        }.toMutableList()

        if (parsedTrays.isEmpty()) {
            val hasEmptyPaper = stateReasons.any { it.contains("media-empty", ignoreCase = true) || it.contains("media-needed", ignoreCase = true) }
            val hasLowPaper = stateReasons.any { it.contains("media-low", ignoreCase = true) }
            if (mediaReady.isNotEmpty() || hasEmptyPaper || hasLowPaper) {
                val primaryMedia = mediaReady.firstOrNull()?.let { formatIppMediaName(it) } ?: "Paper"
                parsedTrays.add(
                    PrinterPaperTray(
                        name = "Main Tray",
                        mediaLabel = primaryMedia,
                        levelPercent = if (hasEmptyPaper) 0 else null,
                        statusLabel = when {
                            hasEmptyPaper -> "Empty"
                            hasLowPaper -> "Low"
                            else -> "Loaded"
                        },
                        isEmpty = hasEmptyPaper,
                        isLow = hasLowPaper
                    )
                )
            }
        }

        return IppPrinterCapabilities(
            documentFormats = formats,
            sidesSupported = sides,
            colorSupported = colorSupported,
            colorModesSupported = colorModes,
            pwgRasterTypes = rasterTypes,
            supportedDpis = dpis,
            supportedQualities = qualities,
            mediaSupported = media,
            mediaReady = mediaReady,
            inkSupplies = inkSupplies,
            paperTrays = parsedTrays,
            isAcceptingJobs = isAcceptingJobs,
            makeAndModel = makeAndModel,
            printerState = printerState,
            stateReasons = stateReasons
        )
    }

    internal fun parseInputTraySpec(
        rawSpec: String,
        trayIndex: Int,
        mediaReady: List<String> = emptyList()
    ): PrinterPaperTray? {
        if (rawSpec.isBlank()) return null
        val fields = mutableMapOf<String, String>()
        rawSpec.split(';').forEach { token ->
            val eq = token.indexOf('=')
            if (eq > 0) {
                val k = token.substring(0, eq).trim().lowercase()
                val v = token.substring(eq + 1).trim()
                if (k.isNotEmpty()) fields[k] = v
            }
        }
        if (fields.isEmpty()) return null

        val rawType = fields["type"].orEmpty()
        val rawName = fields["name"]?.takeIf { it.isNotBlank() } ?: when {
            rawType.contains("manual", ignoreCase = true) -> "Manual Feed"
            rawType.contains("bypass", ignoreCase = true) -> "Bypass Tray"
            trayIndex == 0 -> "Main Tray"
            else -> "Tray ${trayIndex + 1}"
        }
        val maxCap = fields["maxcapacity"]?.toIntOrNull() ?: -2
        val rawLevel = fields["level"]?.toIntOrNull() ?: -2
        val rawStatus = fields["status"]?.toIntOrNull() ?: 0

        val levelPct: Int? = when {
            rawLevel == 0 -> 0
            rawLevel in 1..100 && (maxCap <= 0 || maxCap == 100) -> rawLevel
            rawLevel > 0 && maxCap > 0 -> ((rawLevel * 100f) / maxCap).toInt().coerceIn(0, 100)
            else -> null
        }

        val isEmpty = rawLevel == 0 || (rawStatus and 0x08) != 0 && levelPct == 0
        val isLow = !isEmpty && (levelPct != null && levelPct <= 15)
        val statusLabel = when {
            isEmpty -> "Empty"
            isLow -> "Low"
            levelPct != null -> "$levelPct%"
            rawLevel == -3 -> "OK"
            else -> "Ready"
        }

        val mediaFromDim = run {
            val feed = fields["mediafeed"]?.toIntOrNull() ?: 0
            val xfeed = fields["mediaxfeed"]?.toIntOrNull() ?: 0
            when {
                feed in 290000..305000 && xfeed in 205000..215000 -> "A4"
                feed in 275000..285000 && xfeed in 210000..220000 -> "Letter"
                feed in 415000..425000 && xfeed in 290000..305000 -> "A3"
                else -> ""
            }
        }
        val mediaLabel = mediaFromDim.ifBlank {
            mediaReady.getOrNull(trayIndex)?.let { formatIppMediaName(it) }
                ?: mediaReady.firstOrNull()?.let { formatIppMediaName(it) }
                ?: ""
        }

        return PrinterPaperTray(
            name = rawName,
            mediaLabel = mediaLabel,
            levelPercent = levelPct,
            statusLabel = statusLabel,
            isEmpty = isEmpty,
            isLow = isLow
        )
    }

    private fun inferMarkerColorHex(name: String): String {
        val lower = name.lowercase()
        return when {
            "cyan" in lower -> "#06B6D4"
            "magenta" in lower -> "#EC4899"
            "yellow" in lower -> "#EAB308"
            "black" in lower -> "#1E293B"
            "gray" in lower || "grey" in lower -> "#64748B"
            "tri" in lower || "color" in lower -> "#06B6D4#EC4899#EAB308"
            else -> "#475569"
        }
    }

    internal fun formatIppMediaName(rawMedia: String): String {
        val lower = rawMedia.lowercase()
        return when {
            "iso_a4" in lower -> "A4"
            "iso_a3" in lower -> "A3"
            "iso_a5" in lower -> "A5"
            "na_letter" in lower -> "Letter"
            "na_legal" in lower -> "Legal"
            "na_ledger" in lower || "tabloid" in lower -> "Tabloid"
            "4x6" in lower || "100x150" in lower || "101.6x152.4" in lower -> "4×6 Photo"
            "5x7" in lower -> "5×7 Photo"
            "envelope" in lower || "dl_" in lower || "number-10" in lower -> "Envelope"
            else -> rawMedia.substringAfter('_').substringBefore('_').replaceFirstChar { it.uppercase() }.take(12)
        }
    }

    internal fun parseIppJobResponse(body: ByteArray): IppJobResponseInfo {
        val statusCode = parseIppStatusCode(body)
        if (body.size < 9) return IppJobResponseInfo(statusCode = statusCode)
        var jobId = -1
        var jobUri = ""
        var jobState = 0
        var statusMsg = ""
        val reasons = linkedSetOf<String>()

        var idx = 8
        var currentAttrName = ""
        while (idx < body.size) {
            val tag = body[idx].toInt() and 0xFF
            idx++
            if (tag == 0x03) break
            if (tag in 0x00..0x0F) {
                currentAttrName = ""
                continue
            }
            if (idx + 2 > body.size) break
            val nameLen = ((body[idx].toInt() and 0xFF) shl 8) or (body[idx + 1].toInt() and 0xFF)
            idx += 2
            if (idx + nameLen > body.size) break
            if (nameLen > 0) {
                currentAttrName = String(body, idx, nameLen, StandardCharsets.UTF_8)
                idx += nameLen
            }
            if (idx + 2 > body.size) break
            val valLen = ((body[idx].toInt() and 0xFF) shl 8) or (body[idx + 1].toInt() and 0xFF)
            idx += 2
            if (idx + valLen > body.size) break

            when (tag) {
                0x21, 0x23 -> if (valLen == 4) {
                    val v = ((body[idx].toInt() and 0xFF) shl 24) or
                        ((body[idx + 1].toInt() and 0xFF) shl 16) or
                        ((body[idx + 2].toInt() and 0xFF) shl 8) or
                        (body[idx + 3].toInt() and 0xFF)
                    when (currentAttrName) {
                        "job-id" -> jobId = v
                        "job-state" -> jobState = v
                    }
                }
                in 0x41..0x4F -> {
                    val s = String(body, idx, valLen, StandardCharsets.UTF_8).trim()
                    if (s.isNotEmpty()) {
                        when (currentAttrName) {
                            "job-uri" -> jobUri = s
                            "status-message" -> statusMsg = s
                            "job-state-reasons" -> if (!s.equals("none", ignoreCase = true)) reasons.add(s)
                        }
                    }
                }
            }
            idx += valLen
        }

        return IppJobResponseInfo(
            statusCode = statusCode,
            jobId = jobId,
            jobUri = jobUri,
            jobState = jobState,
            jobStateReasons = reasons,
            statusMessage = statusMsg
        )
    }

    internal fun buildIppPrintJobHeader(
        printerUri: String,
        jobName: String,
        copies: Int = 1,
        requestId: Int = 1,
        colorMode: PrintStationColorMode = PrintStationColorMode.COLOR,
        duplexMode: PrintStationDuplexMode = PrintStationDuplexMode.LONG_EDGE,
        quality: PrintStationQuality = PrintStationQuality.NORMAL,
        paperSize: PaperSize = PaperSize.A4,
        orientation: SheetOrientation = SheetOrientation.AUTO,
        documentFormat: String = "application/pdf",
        includeSidesAttribute: Boolean = true,
        includeOrientationAttribute: Boolean = true,
        includeCopiesAttribute: Boolean = true
    ): ByteArray {
        val baos = ByteArrayOutputStream(360)
        val out = DataOutputStream(baos)

        out.writeByte(0x01)
        out.writeByte(0x01)
        out.writeShort(0x0002) // Print-Job
        out.writeInt(requestId)

        out.writeByte(0x01) // Operation Attributes
        writeIppStringAttr(out, 0x47, "attributes-charset", "utf-8")
        writeIppStringAttr(out, 0x48, "attributes-natural-language", "en")
        writeIppStringAttr(out, 0x45, "printer-uri", printerUri)
        writeIppStringAttr(out, 0x42, "requesting-user-name", "ImposePrint")
        writeIppStringAttr(out, 0x42, "job-name", jobName.take(120))
        writeIppStringAttr(out, 0x49, "document-format", documentFormat)

        out.writeByte(0x02) // Job Attributes
        if (includeCopiesAttribute) {
            writeIppIntAttr(out, 0x21, "copies", copies.coerceIn(1, 99))
        }
        if (includeSidesAttribute) {
            writeIppStringAttr(out, 0x44, "sides", duplexMode.ippSidesValue)
        }
        writeIppStringAttr(out, 0x44, "print-color-mode", colorMode.ippColorValue)
        writeIppIntAttr(out, 0x23, "print-quality", quality.ippQualityEnum)
        val ippMedia = when (paperSize) {
            PaperSize.A4 -> "iso_a4_210x297mm"
            PaperSize.LETTER -> "na_letter_8.5x11in"
            PaperSize.LEGAL -> "na_legal_8.5x14in"
            PaperSize.TABLOID -> "na_ledger_11x17in"
            PaperSize.A3 -> "iso_a3_297x420mm"
        }
        writeIppStringAttr(out, 0x44, "media", ippMedia)
        if (includeOrientationAttribute &&
            (orientation == SheetOrientation.PORTRAIT || orientation == SheetOrientation.LANDSCAPE)
        ) {
            val orientCode = if (orientation == SheetOrientation.PORTRAIT) 3 else 4
            writeIppIntAttr(out, 0x23, "orientation-requested", orientCode)
        }

        out.writeByte(0x03) // End of Attributes
        out.flush()
        return baos.toByteArray()
    }

    internal fun parseIppStatusCode(responseBytes: ByteArray): Int {
        if (responseBytes.size < 4) return -1
        return ((responseBytes[2].toInt() and 0xFF) shl 8) or (responseBytes[3].toInt() and 0xFF)
    }

    private fun writeIppStringAttr(out: DataOutputStream, valueTag: Int, name: String, value: String) {
        val nameBytes = name.toByteArray(StandardCharsets.UTF_8)
        val valueBytes = value.toByteArray(StandardCharsets.UTF_8)
        out.writeByte(valueTag)
        out.writeShort(nameBytes.size)
        out.write(nameBytes)
        out.writeShort(valueBytes.size)
        out.write(valueBytes)
    }

    private fun writeIppAdditionalStringValue(out: DataOutputStream, valueTag: Int, value: String) {
        val valueBytes = value.toByteArray(StandardCharsets.UTF_8)
        out.writeByte(valueTag)
        out.writeShort(0)
        out.writeShort(valueBytes.size)
        out.write(valueBytes)
    }

    private fun writeIppIntAttr(out: DataOutputStream, valueTag: Int, name: String, value: Int) {
        val nameBytes = name.toByteArray(StandardCharsets.UTF_8)
        out.writeByte(valueTag)
        out.writeShort(nameBytes.size)
        out.write(nameBytes)
        out.writeShort(4)
        out.writeInt(value)
    }

    /**
     * Proper HTTP/1.1 streaming response reader:
     * - Reads header lines until `\r\n\r\n` (automatically skipping `HTTP/1.1 100 Continue`).
     * - If `Content-Length` is present, reads **exact** N bytes and returns immediately (no EOF hang!).
     * - If `Transfer-Encoding: chunked`, reads chunks until `0\r\n\r\n` and returns immediately!
     * - Otherwise reads until EOF.
     */
    internal fun readHttpIppResponse(rawInput: InputStream): Pair<Int, ByteArray> {
        val input = BufferedInputStream(rawInput, 8192)
        var httpCode = -1
        var headerStr = ""

        while (true) {
            val headerBytes = readUntilHeaderEnd(input) ?: return httpCode to ByteArray(0)
            headerStr = String(headerBytes, StandardCharsets.US_ASCII)
            httpCode = parseHttpStatusCode(headerStr)
            if (httpCode == 100) {
                continue
            }
            break
        }

        val isChunked = headerStr.lineSequence().any { line ->
            line.startsWith("Transfer-Encoding:", ignoreCase = true) &&
                line.contains("chunked", ignoreCase = true)
        }
        val contentLength = headerStr.lineSequence()
            .firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }
            ?.substringAfter(":")
            ?.trim()
            ?.toIntOrNull()

        val body = when {
            isChunked -> readChunkedStream(input)
            contentLength != null && contentLength >= 0 -> readExactBytes(input, contentLength)
            else -> input.readBytes()
        }
        return httpCode to body
    }

    private fun readUntilHeaderEnd(input: InputStream): ByteArray? {
        val baos = ByteArrayOutputStream(512)
        var state = 0
        while (baos.size() < 65536) {
            val b = input.read()
            if (b < 0) {
                return if (baos.size() == 0) null else baos.toByteArray()
            }
            baos.write(b)
            state = when {
                state == 0 && b == '\r'.code -> 1
                state == 1 && b == '\n'.code -> 2
                state == 2 && b == '\r'.code -> 3
                state == 3 && b == '\n'.code -> return baos.toByteArray()
                b == '\r'.code -> 1
                else -> 0
            }
        }
        return baos.toByteArray()
    }

    private fun readExactBytes(input: InputStream, count: Int): ByteArray {
        if (count <= 0) return ByteArray(0)
        val out = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val read = input.read(out, offset, count - offset)
            if (read < 0) return out.copyOf(offset)
            offset += read
        }
        return out
    }

    private fun readLineAscii(input: InputStream): String? {
        val baos = ByteArrayOutputStream(64)
        var prevCr = false
        while (baos.size() < 4096) {
            val b = input.read()
            if (b < 0) return if (baos.size() == 0) null else String(baos.toByteArray(), StandardCharsets.US_ASCII)
            if (b == '\n'.code) {
                val arr = baos.toByteArray()
                val len = if (prevCr && arr.isNotEmpty()) arr.size - 1 else arr.size
                return String(arr, 0, len, StandardCharsets.US_ASCII)
            }
            prevCr = (b == '\r'.code)
            baos.write(b)
        }
        return String(baos.toByteArray(), StandardCharsets.US_ASCII)
    }

    private fun readChunkedStream(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream(1024)
        while (true) {
            val sizeLine = readLineAscii(input) ?: break
            val cleanHex = sizeLine.substringBefore(';').trim()
            if (cleanHex.isEmpty()) continue
            val chunkSize = cleanHex.toIntOrNull(16) ?: break
            if (chunkSize <= 0) {
                // Consume trailing headers until blank line
                while (true) {
                    val trailer = readLineAscii(input) ?: break
                    if (trailer.isEmpty()) break
                }
                break
            }
            val chunk = readExactBytes(input, chunkSize)
            out.write(chunk)
            // Consume chunk trailing CRLF
            readLineAscii(input)
        }
        return out.toByteArray()
    }

    /**
     * Convenience helper for unit tests and byte-array HTTP/IPP response parsing.
     */
    internal fun parseHttpIppResponse(respRaw: ByteArray): Pair<Int, ByteArray> {
        return readHttpIppResponse(respRaw.inputStream())
    }

    private fun parseHttpStatusCode(headerBlock: String): Int {
        val firstLine = headerBlock.lineSequence().firstOrNull()?.trim() ?: return -1
        val parts = firstLine.split(" ")
        return parts.getOrNull(1)?.toIntOrNull() ?: -1
    }

}
