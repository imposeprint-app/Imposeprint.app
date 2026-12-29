package com.example.print

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class PrintStationManagerTest {

    @Test
    fun buildIppPrintJobHeader_encodesValidIpp11PrintJob() {
        val header = PrintStationManager.buildIppPrintJobHeader(
            printerUri = "ipp://192.168.1.50:631/ipp/print",
            jobName = "Booklet Test",
            copies = 3,
            requestId = 42,
            colorMode = PrintStationColorMode.MONOCHROME,
            duplexMode = PrintStationDuplexMode.SHORT_EDGE,
            quality = PrintStationQuality.BEST,
            paperSize = com.example.model.PaperSize.A4,
            orientation = com.example.model.SheetOrientation.LANDSCAPE
        )

        // Version 1.1
        assertEquals(0x01.toByte(), header[0])
        assertEquals(0x01.toByte(), header[1])
        // Operation Print-Job (0x0002)
        assertEquals(0x00.toByte(), header[2])
        assertEquals(0x02.toByte(), header[3])
        // Request ID = 42
        assertEquals(42.toByte(), header[7])
        // Operation attributes tag (0x01)
        assertEquals(0x01.toByte(), header[8])
        // Ends with end-of-attributes-tag (0x03)
        assertEquals(0x03.toByte(), header.last())

        val ascii = String(header, StandardCharsets.UTF_8)
        assertTrue(ascii.contains("ipp://192.168.1.50:631/ipp/print"))
        assertTrue(ascii.contains("application/pdf"))
        assertTrue(ascii.contains("Booklet Test"))
        assertTrue(ascii.contains("two-sided-short-edge"))
        assertTrue(ascii.contains("monochrome"))
        assertTrue(ascii.contains("print-quality"))
        assertTrue(ascii.contains("iso_a4_210x297mm"))
        assertTrue(ascii.contains("orientation-requested"))
    }

    @Test
    fun draftPrintSettings_defaultsToNormal300DpiPrintMaster() {
        val defaults = com.example.model.DraftPrintSettings()
        assertEquals(com.example.model.PdfOptimizationPreset.PRINT_MASTER, defaults.printQuality)
        assertEquals(PrintStationQuality.NORMAL, PrintStationQuality.fromPreset(defaults.printQuality))
        assertEquals(300, PrintStationQuality.NORMAL.dpi)
        assertEquals(150, PrintStationQuality.DRAFT.dpi)
        assertEquals(600, PrintStationQuality.BEST.dpi)
        assertEquals(1, defaults.copies)
        assertEquals(false, defaults.hasCustomSaved)
    }

    @Test
    fun parseIppStatusCode_decodesSuccessAndErrorCodes() {
        val okResponse = byteArrayOf(0x01, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01)
        assertEquals(0x0000, PrintStationManager.parseIppStatusCode(okResponse))

        val clientErr = byteArrayOf(0x01, 0x01, 0x04, 0x0A, 0x00, 0x00, 0x00, 0x01)
        assertEquals(0x040A, PrintStationManager.parseIppStatusCode(clientErr))

        assertEquals(-1, PrintStationManager.parseIppStatusCode(byteArrayOf(0x01, 0x01)))
    }

    @Test
    fun mergeDiscoveredPrinter_deduplicatesByHostAndPrioritizesSecureIppsWithFallbacks() {
        val raw9100 = PrintStationPrinter(
            id = "lan_192.168.2.108",
            name = "HP Ink Tank Wireless 410 series [5ACA39]",
            description = "Direct Raw TCP • 192.168.2.108:9100",
            protocol = PrintStationProtocol.RAW_9100,
            host = "192.168.2.108",
            port = 9100,
            fallbackRawPort = 9100
        )
        val ipps443 = PrintStationPrinter(
            id = "lan_192.168.2.108",
            name = "HP Ink Tank Wireless 410 series [5ACA39]",
            description = "TLS Secure IPPS • 192.168.2.108:443",
            protocol = PrintStationProtocol.IPPS,
            host = "192.168.2.108",
            port = 443,
            resourcePath = "/ipp/print"
        )
        val ipp631 = PrintStationPrinter(
            id = "lan_192.168.2.108",
            name = "HP Ink Tank Wireless 410 series [5ACA39]",
            description = "Wi-Fi / LAN IPP • 192.168.2.108:631",
            protocol = PrintStationProtocol.IPP,
            host = "192.168.2.108",
            port = 631,
            resourcePath = "/ipp/print"
        )

        val step1 = PrintStationManager.mergeDiscoveredPrinter(null, raw9100)
        val step2 = PrintStationManager.mergeDiscoveredPrinter(step1, ipps443)
        val merged = PrintStationManager.mergeDiscoveredPrinter(step2, ipp631)

        assertEquals("lan_192.168.2.108", merged.id)
        // TLS IPPS is prioritized over plaintext IPP and Raw 9100
        assertEquals(PrintStationProtocol.IPPS, merged.protocol)
        assertEquals(443, merged.port)
        assertEquals(631, merged.fallbackIppPort)
        assertEquals(9100, merged.fallbackRawPort)
        assertEquals(443, merged.fallbackIppsPort)
        assertTrue(merged.isEncrypted)
        assertEquals("HP Ink Tank Wireless 410 series [5ACA39]", merged.name)
    }

    @Test
    fun pwgRasterHeader_isExactly1796BytesWithValidFields() {
        val geom = PwgRasterEncoder.resolvePortraitGeometry(com.example.model.PaperSize.A4, 300)
        assertEquals(2480, geom.widthPx)
        assertEquals(3508, geom.heightPx)

        val header = PwgRasterEncoder.buildPageHeader(
            geometry = geom,
            useSGray = false,
            duplex = false,
            shortEdgeTumble = false,
            totalPages = 2,
            printQualityEnum = 4
        )
        assertEquals(1796, header.size)
        assertEquals("PwgRaster", String(header, 0, 9, StandardCharsets.US_ASCII))
        assertEquals("iso_a4_210x297mm", String(header, 1732, 16, StandardCharsets.US_ASCII))

        fun readIntBE(offset: Int): Int =
            ((header[offset].toInt() and 0xFF) shl 24) or
                ((header[offset + 1].toInt() and 0xFF) shl 16) or
                ((header[offset + 2].toInt() and 0xFF) shl 8) or
                (header[offset + 3].toInt() and 0xFF)

        assertEquals(300, readIntBE(276)) // HWResolution X
        assertEquals(300, readIntBE(280)) // HWResolution Y
        assertEquals(2480, readIntBE(372)) // cupsWidth
        assertEquals(3508, readIntBE(376)) // cupsHeight
        assertEquals(24, readIntBE(388)) // cupsBitsPerPixel
        assertEquals(2480 * 3, readIntBE(392)) // cupsBytesPerLine
        assertEquals(PwgRasterEncoder.COLOR_SPACE_SRGB, readIntBE(400))
        assertEquals(3, readIntBE(420)) // cupsNumColors
        assertEquals(2, readIntBE(452)) // TotalPageCount
    }

    @Test
    fun pwgRasterPackBits_roundTripsMixedRgbAndGrayScanlinesLosslessly() {
        val samplePixels = IntArray(310) { idx ->
            when {
                idx < 140 -> 0xFFFFFF // Long white run > 128
                idx == 140 -> 0x112233 // Singleton
                idx in 141..145 -> (idx * 0x050709) and 0xFFFFFF // Literal run of 5
                idx in 146..155 -> 0x000000 // Black repeat run of 10
                else -> if (idx % 3 == 0) 0xFF0000 else 0x00FF00
            }
        }

        // Test 24-bit RGB round-trip
        val rgbOut = java.io.ByteArrayOutputStream()
        PwgRasterEncoder.encodePackBitsScanline(samplePixels, samplePixels.size, encodeAsGray = false, out = rgbOut)
        val decodedRgb = decodePackBits(rgbOut.toByteArray(), bytesPerPixel = 3)
        assertEquals(samplePixels.size, decodedRgb.size)
        for (i in samplePixels.indices) {
            assertEquals("RGB pixel mismatch at $i", samplePixels[i] and 0xFFFFFF, decodedRgb[i])
        }

        // Test 8-bit Gray round-trip
        val grayPixels = IntArray(samplePixels.size) { i -> samplePixels[i] and 0xFF }
        val grayOut = java.io.ByteArrayOutputStream()
        PwgRasterEncoder.encodePackBitsScanline(grayPixels, grayPixels.size, encodeAsGray = true, out = grayOut)
        val decodedGray = decodePackBits(grayOut.toByteArray(), bytesPerPixel = 1)
        assertEquals(grayPixels.size, decodedGray.size)
        for (i in grayPixels.indices) {
            assertEquals("Gray pixel mismatch at $i", grayPixels[i], decodedGray[i])
        }
    }

    @Test
    fun parseHttpIppResponse_handles100ContinueAndChunkedBody() {
        val ippBody = byteArrayOf(0x01, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01)
        val raw = (
            "HTTP/1.1 100 Continue\r\n\r\n" +
                "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/ipp\r\n" +
                "Transfer-Encoding: chunked\r\n\r\n" +
                "8\r\n"
            ).toByteArray(StandardCharsets.US_ASCII) +
            ippBody +
            "\r\n0\r\n\r\n".toByteArray(StandardCharsets.US_ASCII)

        val (httpCode, body) = PrintStationManager.parseHttpIppResponse(raw)
        assertEquals(200, httpCode)
        assertEquals(8, body.size)
        assertEquals(0x0000, PrintStationManager.parseIppStatusCode(body))
    }

    @Test
    fun readHttpIppResponse_stopsAtContentLengthWithoutWaitingForEof() {
        val ippBody = byteArrayOf(0x01, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01)
        val responseBytes = (
            "HTTP/1.1 100 Continue\r\n\r\n" +
                "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/ipp\r\n" +
                "Connection: keep-alive\r\n" +
                "Content-Length: 8\r\n\r\n"
            ).toByteArray(StandardCharsets.US_ASCII) + ippBody

        // Stream that throws SocketTimeoutException if anyone tries to read past Content-Length
        val keepAliveStream = object : java.io.InputStream() {
            private var pos = 0
            override fun read(): Int {
                if (pos >= responseBytes.size) throw java.net.SocketTimeoutException("Blocked waiting for EOF!")
                return responseBytes[pos++].toInt() and 0xFF
            }
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (pos >= responseBytes.size) throw java.net.SocketTimeoutException("Blocked waiting for EOF!")
                val avail = minOf(len, responseBytes.size - pos)
                System.arraycopy(responseBytes, pos, b, off, avail)
                pos += avail
                return avail
            }
        }

        val (httpCode, body) = PrintStationManager.readHttpIppResponse(keepAliveStream)
        assertEquals(200, httpCode)
        assertEquals(8, body.size)
        assertEquals(0x0000, PrintStationManager.parseIppStatusCode(body))
    }

    @Test
    fun parseIppCapabilitiesResponse_extractsFormatsSidesColorAndIndividualDpis() {
        val baos = java.io.ByteArrayOutputStream()
        val out = java.io.DataOutputStream(baos)
        // IPP 1.1 OK response header
        out.writeByte(0x01); out.writeByte(0x01); out.writeShort(0x0000); out.writeInt(1)
        // Printer attributes group (0x04)
        out.writeByte(0x04)
        fun writeStr(tag: Int, name: String, value: String) {
            out.writeByte(tag)
            out.writeShort(name.length); out.writeBytes(name)
            out.writeShort(value.length); out.writeBytes(value)
        }
        writeStr(0x49, "document-format-supported", "application/PCLm")
        writeStr(0x49, "", "image/pwg-raster")
        writeStr(0x49, "", "image/jpeg")
        writeStr(0x44, "sides-supported", "one-sided")
        // color-supported = true (tag 0x22)
        out.writeByte(0x22)
        out.writeShort("color-supported".length); out.writeBytes("color-supported")
        out.writeShort(1); out.writeByte(1)
        // Resolutions: 150, 300, 600 DPI
        for ((idx, dpi) in listOf(150, 300, 600).withIndex()) {
            out.writeByte(0x32)
            val attrName = if (idx == 0) "pwg-raster-document-resolution-supported" else ""
            out.writeShort(attrName.length); out.writeBytes(attrName)
            out.writeShort(9); out.writeInt(dpi); out.writeInt(dpi); out.writeByte(3)
        }
        out.writeByte(0x03) // end of attributes

        val caps = PrintStationManager.parseIppCapabilitiesResponse(baos.toByteArray())
        assertTrue(caps.supportsPwgRaster)
        assertTrue(!caps.supportsPdf)
        assertTrue(caps.supportsColor)
        assertTrue(caps.duplexKnownUnsupported)
        assertTrue(caps.supportsSides("one-sided"))
        assertTrue(!caps.supportsSides("two-sided-long-edge"))
        assertEquals(150, caps.resolveDpiForQuality(PrintStationQuality.DRAFT))
        assertEquals(300, caps.resolveDpiForQuality(PrintStationQuality.NORMAL))
        assertEquals(600, caps.resolveDpiForQuality(PrintStationQuality.BEST))
        assertEquals(600, caps.resolveBestRasterDpi(PrintStationQuality.BEST))
    }

    @Test
    fun parseIppJobResponse_and_buildCancelJobRequest_handleRemoteJobLifecycle() {
        val baos = java.io.ByteArrayOutputStream()
        val out = java.io.DataOutputStream(baos)
        out.writeByte(0x01); out.writeByte(0x01); out.writeShort(0x0000); out.writeInt(7)
        out.writeByte(0x02) // Job attributes group
        // job-id = 42 (integer tag 0x21)
        out.writeByte(0x21)
        out.writeShort("job-id".length); out.writeBytes("job-id")
        out.writeShort(4); out.writeInt(42)
        // job-state = 5 (processing, enum tag 0x23)
        out.writeByte(0x23)
        out.writeShort("job-state".length); out.writeBytes("job-state")
        out.writeShort(4); out.writeInt(5)
        out.writeByte(0x03)

        val info = PrintStationManager.parseIppJobResponse(baos.toByteArray())
        assertEquals(0x0000, info.statusCode)
        assertEquals(42, info.jobId)
        assertEquals(5, info.jobState)

        val cancelPacket = PrintStationManager.buildCancelJobRequest(
            printerUri = "ipps://192.168.2.108:443/ipp/print",
            jobId = 42
        )
        assertEquals(0x00.toByte(), cancelPacket[2])
        assertEquals(0x08.toByte(), cancelPacket[3]) // Cancel-Job operation ID
        assertEquals(0x03.toByte(), cancelPacket.last())
    }

    @Test
    fun printerErrorCatalog_decodesBrandSpecificCodesAndIppStatus() {
        val hpJam = PrinterErrorCatalog.diagnoseStateReasons(
            reasons = setOf("media-jam-error"),
            brand = PrinterBrand.HP
        )
        assertEquals("HP E4 / media-jam", hpJam?.code)

        val canonJam = PrinterErrorCatalog.diagnoseStateReasons(
            reasons = setOf("media-jam"),
            brand = PrinterBrand.CANON
        )
        assertEquals("Canon 1300 / media-jam", canonJam?.code)

        val unsupportedFormat = PrinterErrorCatalog.diagnoseIppStatus(
            ippStatusCode = 0x040A,
            httpCode = 200,
            brand = PrinterBrand.EPSON,
            printerName = "Epson EcoTank"
        )
        assertEquals("IPP 0x040A", unsupportedFormat.code)
    }

    @Test
    fun cropRect_composePrintCrop_preservesEditorCropAndNestsPrintOnlyCrop() {
        val editorCrop = com.example.model.CropRect(0.10f, 0.10f, 0.90f, 0.90f)
        val printOnlyCrop = com.example.model.CropRect(0.0f, 0.0f, 1.0f, 0.5f)
        val combined = com.example.model.CropRect.composePrintCrop(editorCrop, printOnlyCrop)!!

        assertEquals(0.10f, combined.left, 0.001f)
        assertEquals(0.10f, combined.top, 0.001f)
        assertEquals(0.90f, combined.right, 0.001f)
        assertEquals(0.50f, combined.bottom, 0.001f)
    }

    @Test
    fun esclScannerManager_buildsValidEsclSettingsXml() {
        val xml = EsclScannerManager.buildScanSettingsXml(
            source = ScannerInputSource.PLATEN,
            colorMode = ScannerColorMode.COLOR,
            dpi = 300,
            width300ths = 2480,
            height300ths = 3508
        )
        assertTrue(xml.contains("<scan:InputSource>Platen</scan:InputSource>"))
        assertTrue(xml.contains("<scan:ColorMode>RGB24</scan:ColorMode>"))
        assertTrue(xml.contains("<scan:XResolution>300</scan:XResolution>"))
        assertTrue(xml.contains("<scan:YResolution>300</scan:YResolution>"))
    }

    @Test
    fun esclScannerManager_readFramedHttpResponse_returnsImmediatelyOnKeepAlive201WithoutContentLength() {
        val rawHeaders = "HTTP/1.1 201 Created\r\nLocation: /eSCL/ScanJobs/9\r\n\r\n"
            .toByteArray(java.nio.charset.StandardCharsets.US_ASCII)
        // Simulate a keep-alive printer socket that throws if the reader tries to read past headers waiting for EOF
        val nonClosingStream = object : java.io.InputStream() {
            private var pos = 0
            override fun read(): Int {
                if (pos < rawHeaders.size) return rawHeaders[pos++].toInt() and 0xFF
                throw java.net.SocketTimeoutException("Should not wait for EOF on 201 Created")
            }
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (pos >= rawHeaders.size) {
                    throw java.net.SocketTimeoutException("Should not wait for EOF on 201 Created")
                }
                val n = minOf(len, rawHeaders.size - pos)
                System.arraycopy(rawHeaders, pos, b, off, n)
                pos += n
                return n
            }
        }

        val resp = EsclScannerManager.readFramedHttpResponse(nonClosingStream, method = "POST")
        assertEquals(201, resp.code)
        assertEquals("/eSCL/ScanJobs/9", resp.headers["location"])
        assertEquals(0, resp.body.size)
    }

    @Test
    fun printerErrorCatalog_diagnoseNetworkError_distinguishesTlsPinMismatchFromGenericHandshake() {
        val pinMismatch = javax.net.ssl.SSLHandshakeException("Handshake failed").apply {
            initCause(java.security.cert.CertificateException("TLS certificate changed for 192.168.2.108"))
        }
        val pinDiag = PrinterErrorCatalog.diagnoseNetworkError(pinMismatch, "192.168.2.108", 443)
        assertEquals("TLS-PIN", pinDiag.code)

        val genericTls = javax.net.ssl.SSLHandshakeException("Unsupported cipher suite")
        val genericDiag = PrinterErrorCatalog.diagnoseNetworkError(genericTls, "192.168.2.108", 443)
        assertEquals("TLS Handshake Error", genericDiag.code)
    }

    @Test
    fun parseIppCapabilities_extractsLiveInkSuppliesPaperTraysAndBusySleepStates() {
        val baos = java.io.ByteArrayOutputStream()
        val out = java.io.DataOutputStream(baos)
        // IPP 1.1 response header: version 1.1, status 0x0000 OK, requestId 1
        out.writeByte(0x01); out.writeByte(0x01)
        out.writeShort(0x0000)
        out.writeInt(1)
        out.writeByte(0x04) // Printer Attributes tag

        fun writeStr(tag: Int, name: String, value: String) {
            val nb = name.toByteArray(java.nio.charset.StandardCharsets.UTF_8)
            val vb = value.toByteArray(java.nio.charset.StandardCharsets.UTF_8)
            out.writeByte(tag)
            out.writeShort(nb.size); out.write(nb)
            out.writeShort(vb.size); out.write(vb)
        }
        fun writeIntAttr(tag: Int, name: String, value: Int) {
            val nb = name.toByteArray(java.nio.charset.StandardCharsets.UTF_8)
            out.writeByte(tag)
            out.writeShort(nb.size); out.write(nb)
            out.writeShort(4); out.writeInt(value)
        }

        writeIntAttr(0x23, "printer-state", 3)
        writeStr(0x44, "printer-state-reasons", "energy-save-report")
        writeStr(0x42, "marker-names", "Black Ink")
        writeStr(0x42, "", "Cyan Ink")
        writeStr(0x42, "", "Magenta Ink")
        writeStr(0x42, "", "Yellow Ink")
        writeIntAttr(0x21, "marker-levels", 85)
        writeIntAttr(0x21, "", 12)
        writeIntAttr(0x21, "", 60)
        writeIntAttr(0x21, "", -3)
        writeStr(0x42, "marker-colors", "#000000")
        writeStr(0x42, "", "#00FFFF")
        writeStr(0x42, "", "#FF00FF")
        writeStr(0x42, "", "#FFFF00")
        writeStr(
            0x30,
            "printer-input-tray",
            "type=sheetFeedAutoRemovableTray;maxcapacity=100;level=70;status=0;name=Main Tray;mediafeed=297000;mediaxfeed=210000;"
        )
        writeStr(0x44, "media-ready", "iso_a4_210x297mm")
        out.writeByte(0x03) // End of attributes
        out.flush()

        val caps = PrintStationManager.parseIppCapabilitiesResponse(baos.toByteArray()).copy(scannedAtMs = 1000L)
        assertEquals(PrinterLiveStatus.SLEEP, caps.liveStatus)
        assertEquals(4, caps.inkSupplies.size)
        assertEquals("K", caps.inkSupplies[0].compactLabel)
        assertEquals(85, caps.inkSupplies[0].levelPercent)
        assertTrue(caps.inkSupplies[1].isLow)
        assertEquals("OK", caps.inkSupplies[3].displayLevel)

        assertEquals(1, caps.paperTrays.size)
        assertEquals("Main Tray", caps.paperTrays[0].name)
        assertEquals("A4", caps.paperTrays[0].mediaLabel)
        assertEquals(70, caps.paperTrays[0].levelPercent)

        val busyCaps = caps.copy(printerState = 4, stateReasons = emptySet())
        assertEquals(PrinterLiveStatus.BUSY, busyCaps.liveStatus)
    }

    @Test
    fun scanImageEnhancer_estimatesSkewAngleAndTrimsFlatbedLidMargins() {
        val w = 240
        val h = 320
        val luma = IntArray(w * h) { 248 }

        // Draw synthetic document lines tilted by +3.0 degrees clockwise
        val angleRad = Math.toRadians(3.0)
        val cx = w / 2.0
        val cy = h / 2.0
        for (lineY in 48..272 step 16) {
            for (x in 32 until (w - 32)) {
                val dx = x - cx
                val dy = lineY - cy
                val rx = (dx * kotlin.math.cos(angleRad) - dy * kotlin.math.sin(angleRad) + cx).toInt()
                val ry = (dx * kotlin.math.sin(angleRad) + dy * kotlin.math.cos(angleRad) + cy).toInt()
                for (t in 0..2) {
                    val py = ry + t
                    if (rx in 0 until w && py in 0 until h) {
                        luma[py * w + rx] = 28
                    }
                }
            }
        }
        val detectedAngle = ScanImageEnhancer.estimateSkewAngleFromLuma(luma, w, h)
        assertTrue(
            "Expected skew angle near +3.0 deg, got $detectedAngle",
            kotlin.math.abs(detectedAngle - 3.0f) <= 0.75f
        )

        // Synthetic page with dark flatbed lid shadows on top (20px) and left (22px)
        val bordered = IntArray(w * h) { 246 }
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (y < 20 || x < 22) bordered[y * w + x] = 22
            }
        }
        for (y in 44..280 step 18) {
            for (x in 42..210) {
                bordered[y * w + x] = 30
            }
        }
        val bounds = ScanImageEnhancer.detectContentBoundsFromLuma(bordered, w, h)
        assertTrue("Expected dark left/top flatbed borders to be trimmed", bounds.isTrimmed)
        assertTrue("Expected left trim >= 22px (${22f / w}), got ${bounds.left}", bounds.left >= (20f / w))
        assertTrue("Expected top trim >= 20px (${20f / h}), got ${bounds.top}", bounds.top >= (18f / h))
    }

    @Test
    fun applyPrintCropDrag_handlesCornersEdgesAndPanWithoutInverting() {
        val full = com.example.model.CropRect.FULL
        val shrunk = com.example.ui.components.applyPrintCropDrag(
            current = full,
            handle = com.example.ui.components.PrintCropDragHandle.TOP_LEFT,
            dx = 0.15f,
            dy = 0.10f
        )
        assertEquals(0.15f, shrunk.left, 0.001f)
        assertEquals(0.10f, shrunk.top, 0.001f)
        assertEquals(1.0f, shrunk.right, 0.001f)
        assertEquals(1.0f, shrunk.bottom, 0.001f)

        val trimmedRight = com.example.ui.components.applyPrintCropDrag(
            current = shrunk,
            handle = com.example.ui.components.PrintCropDragHandle.EDGE_RIGHT,
            dx = -0.20f,
            dy = 0f
        )
        assertEquals(0.80f, trimmedRight.right, 0.001f)

        val panned = com.example.ui.components.applyPrintCropDrag(
            current = trimmedRight,
            handle = com.example.ui.components.PrintCropDragHandle.MOVE_BOX,
            dx = 0.05f,
            dy = -0.05f
        )
        assertEquals(0.20f, panned.left, 0.001f)
        assertEquals(0.85f, panned.right, 0.001f)
        assertEquals(0.05f, panned.top, 0.001f)
        assertEquals(0.95f, panned.bottom, 0.001f)
    }

    @Test
    fun normalizeHostKey_and_normalizeUuidKey_stripBracketsZonesDotsAndPrefixes() {
        assertEquals("fe80::1", PrintStationManager.normalizeHostKey("[fe80::1%wlan0]"))
        assertEquals("192.168.1.42", PrintStationManager.normalizeHostKey(" 192.168.1.42. "))
        assertEquals("printer.local", PrintStationManager.normalizeHostKey("PRINTER.local."))

        assertEquals("12345678-abcd-ef00-1111-222233334444", PrintStationManager.normalizeUuidKey("urn:uuid:12345678-ABCD-EF00-1111-222233334444"))
        assertEquals("abcdef01-2345", PrintStationManager.normalizeUuidKey("UUID:ABCDEF01-2345"))
        assertEquals("", PrintStationManager.normalizeUuidKey("short"))
    }

    @Test
    fun mergeDiscoveredPrinter_dualStackIpv6AndIpv4_prefersIpv4AndMergesUuid() {
        val ipv6Ipp = PrintStationPrinter(
            id = "lan_fe80::10",
            name = "Brother HL-L2350DW",
            description = "Wi-Fi / LAN IPP • fe80::10:631",
            protocol = PrintStationProtocol.IPP,
            host = "fe80::10",
            port = 631,
            uuid = "urn:uuid:99887766-5544-3322-1100-aabbccddeeff"
        )
        val ipv4Ipps = PrintStationPrinter(
            id = "lan_192.168.1.77",
            name = "Network Printer (192.168.1.77)",
            description = "TLS Secure IPPS • 192.168.1.77:443",
            protocol = PrintStationProtocol.IPPS,
            host = "192.168.1.77",
            port = 443,
            uuid = "99887766-5544-3322-1100-aabbccddeeff"
        )

        val merged = PrintStationManager.mergeDiscoveredPrinter(ipv6Ipp, ipv4Ipps)
        assertEquals("lan_192.168.1.77", merged.id)
        assertEquals("192.168.1.77", merged.host)
        assertEquals(PrintStationProtocol.IPPS, merged.protocol)
        assertEquals(631, merged.fallbackIppPort)
        assertEquals(443, merged.fallbackIppsPort)
        assertEquals("Brother HL-L2350DW", merged.name)
        assertEquals("99887766-5544-3322-1100-aabbccddeeff", merged.uuid)
    }

    @Test
    fun deduplicatePrintersList_mergesManualAndDiscoveredByHostOrUuid() {
        val discoveredIpv6 = PrintStationPrinter(
            id = "lan_fe80::42",
            name = "Epson EcoTank L3250",
            description = "Wi-Fi / LAN IPP • fe80::42:631",
            protocol = PrintStationProtocol.IPP,
            host = "fe80::42",
            port = 631,
            uuid = "urn:uuid:11112222-3333-4444-5555-666677778888"
        )
        val discoveredIpv4 = PrintStationPrinter(
            id = "lan_192.168.1.25",
            name = "Epson EcoTank L3250",
            description = "TLS Secure IPPS • 192.168.1.25:443",
            protocol = PrintStationProtocol.IPPS,
            host = "192.168.1.25",
            port = 443,
            uuid = "11112222-3333-4444-5555-666677778888"
        )
        val manualSameHost = PrintStationPrinter(
            id = "manual_abc",
            name = "Office Epson",
            description = "Manual • 192.168.1.25:9100",
            protocol = PrintStationProtocol.RAW_9100,
            host = "192.168.1.25.",
            port = 9100,
            isManual = true
        )
        val manualOther = PrintStationPrinter(
            id = "manual_other",
            name = "Basement Canon",
            description = "Manual • 192.168.1.90:631",
            protocol = PrintStationProtocol.IPP,
            host = "192.168.1.90",
            port = 631,
            isManual = true
        )

        val result = PrintStationManager.deduplicatePrintersList(
            discovered = listOf(discoveredIpv6, discoveredIpv4),
            manual = listOf(manualSameHost, manualOther)
        )
        assertEquals(2, result.size)
        val epson = result.first { it.host == "192.168.1.25" }
        assertEquals("lan_192.168.1.25", epson.id)
        assertTrue(epson.isManual)
        assertEquals(PrintStationProtocol.IPPS, epson.protocol)
        assertEquals(9100, epson.fallbackRawPort)
        assertEquals(631, epson.fallbackIppPort)
    }

    @Test
    fun shouldAllowProtocolFallback_preventsDuplicateSendAfterPayloadUploaded() {
        val preUploadFailure = PrintDispatchResult(
            success = false,
            message = "TLS handshake failed",
            errorCode = "TLS Handshake Error",
            payloadSent = false,
            remoteJobId = -1
        )
        assertTrue(PrintStationManager.shouldAllowProtocolFallback(preUploadFailure))

        val postUploadFailure = PrintDispatchResult(
            success = false,
            message = "Connection reset reading response",
            payloadSent = true,
            remoteJobId = -1
        )
        assertTrue(!PrintStationManager.shouldAllowProtocolFallback(postUploadFailure))

        val acceptedWithRemoteJob = PrintDispatchResult(
            success = false,
            message = "Warning after accept",
            payloadSent = false,
            remoteJobId = 17
        )
        assertTrue(!PrintStationManager.shouldAllowProtocolFallback(acceptedWithRemoteJob))

        val tlsPinMismatch = PrintDispatchResult(
            success = false,
            message = "Cert changed",
            errorCode = "TLS-PIN",
            payloadSent = false,
            remoteJobId = -1
        )
        assertTrue(!PrintStationManager.shouldAllowProtocolFallback(tlsPinMismatch))
    }

    @Test
    fun isKnownThirdPartyPrinterApp_matchesPrinterAppsWithoutFalsePositives() {
        assertTrue(PrintStationManager.isKnownThirdPartyPrinterApp("HP Smart", "com.hp.printercontrol"))
        assertTrue(PrintStationManager.isKnownThirdPartyPrinterApp("NokoPrint", "com.nokoprint"))
        assertTrue(PrintStationManager.isKnownThirdPartyPrinterApp("Epson iPrint", "epson.print"))
        assertTrue(PrintStationManager.isKnownThirdPartyPrinterApp("Sharpdesk Mobile", "jp.co.sharp.print"))
        assertTrue(!PrintStationManager.isKnownThirdPartyPrinterApp("Snapshot Editor", "com.example.snapshot"))
        assertTrue(!PrintStationManager.isKnownThirdPartyPrinterApp("Launchpad", "com.example.launchpad"))
    }

    private fun decodePackBits(encoded: ByteArray, bytesPerPixel: Int): IntArray {
        val pixels = mutableListOf<Int>()
        var pos = 0
        while (pos < encoded.size) {
            val ctrl = encoded[pos++].toInt() and 0xFF
            if (ctrl <= 127) {
                val count = ctrl + 1
                var px = 0
                repeat(bytesPerPixel) {
                    px = (px shl 8) or (encoded[pos++].toInt() and 0xFF)
                }
                repeat(count) { pixels.add(px) }
            } else {
                val count = 257 - ctrl
                repeat(count) {
                    var px = 0
                    repeat(bytesPerPixel) {
                        px = (px shl 8) or (encoded[pos++].toInt() and 0xFF)
                    }
                    pixels.add(px)
                }
            }
        }
        return pixels.toIntArray()
    }
}
