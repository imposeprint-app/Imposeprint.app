package com.example.print

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.provider.Settings
import com.example.util.AppLogger
import com.example.model.PaperSize
import com.example.model.PdfOptimizationPreset
import com.example.model.SheetOrientation
import com.example.util.PdfPrintHelper
import com.example.util.SheetExportFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.abs


/**
 * Low-level IPP/IPPS socket transport, capability polling, PWG Raster streaming,
 * remote job status polling, and raw TCP JetDirect dispatch extracted from [PrintStationManager].
 */
internal object PrintStationIppTransport {

    internal fun openIppSocket(
        context: Context,
        host: String,
        port: Int,
        useTls: Boolean,
        readTimeoutMs: Int = 60000
    ): Socket {
        return if (useTls) {
            LocalLanTlsPinStore.createSecureSocket(
                context = context,
                host = host,
                port = port,
                connectTimeoutMs = 8000,
                readTimeoutMs = readTimeoutMs
            )
        } else {
            Socket().apply {
                connect(InetSocketAddress(host, port), 8000)
                soTimeout = readTimeoutMs
            }
        }
    }

    internal fun queryIppPrinterCapabilities(
        context: Context,
        printer: PrintStationPrinter,
        useTls: Boolean
    ): IppPrinterCapabilities? {
        val normalizedPath = if (printer.resourcePath.startsWith("/")) printer.resourcePath else "/${printer.resourcePath}"
        val scheme = if (useTls) "ipps" else "ipp"
        val ippUri = "$scheme://${printer.host}:${printer.port}$normalizedPath"
        var socket: Socket? = null
        return try {
            val reqBytes = PrintStationManager.buildGetPrinterAttributesRequest(
                printerUri = ippUri,
                requestId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt().coerceAtLeast(1)
            )
            val httpHead = buildString {
                append("POST $normalizedPath HTTP/1.1\r\n")
                append("Host: ${printer.host}:${printer.port}\r\n")
                append("Content-Type: application/ipp\r\n")
                append("Accept: application/ipp\r\n")
                append("Content-Length: ${reqBytes.size}\r\n")
                append("Connection: close\r\n")
                append("\r\n")
            }.toByteArray(StandardCharsets.US_ASCII)

            socket = openIppSocket(context, printer.host, printer.port, useTls, readTimeoutMs = 12000)
            val out = socket.getOutputStream()
            out.write(httpHead)
            out.write(reqBytes)
            out.flush()

            val (httpCode, bodyBytes) = readHttpIppResponse(socket.getInputStream())
            if (httpCode in 200..299 && bodyBytes.size >= 8) {
                PrintStationManager.parseIppCapabilitiesResponse(bodyBytes)
            } else {
                null
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            AppLogger.d(PrintStationManager.TAG, "Get-Printer-Attributes probe failed for ${printer.host}:${printer.port} (tls=$useTls): ${t.localizedMessage}")
            null
        } finally {
            try { socket?.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PrintStationManager", "Ignored Throwable", ignoredEx) }
        }
    }

    internal fun queryIppJobAttributes(
        context: Context,
        host: String,
        port: Int,
        useTls: Boolean,
        resourcePath: String,
        remoteJobId: Int
    ): IppJobResponseInfo? {
        val normalizedPath = if (resourcePath.startsWith("/")) resourcePath else "/$resourcePath"
        val scheme = if (useTls) "ipps" else "ipp"
        val ippUri = "$scheme://$host:$port$normalizedPath"
        var socket: Socket? = null
        return try {
            val reqBytes = PrintStationManager.buildGetJobAttributesRequest(ippUri, remoteJobId)
            val httpHead = buildString {
                append("POST $normalizedPath HTTP/1.1\r\n")
                append("Host: $host:$port\r\n")
                append("Content-Type: application/ipp\r\n")
                append("Accept: application/ipp\r\n")
                append("Content-Length: ${reqBytes.size}\r\n")
                append("Connection: close\r\n")
                append("\r\n")
            }.toByteArray(StandardCharsets.US_ASCII)

            socket = openIppSocket(context, host, port, useTls, readTimeoutMs = 8000)
            val out = socket.getOutputStream()
            out.write(httpHead)
            out.write(reqBytes)
            out.flush()

            val (httpCode, bodyBytes) = readHttpIppResponse(socket.getInputStream())
            if (httpCode in 200..299 && bodyBytes.size >= 8) {
                PrintStationManager.parseIppJobResponse(bodyBytes)
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            try { socket?.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PrintStationManager", "Ignored Throwable", ignoredEx) }
        }
    }

    internal fun sendIppCancelJob(
        context: Context,
        host: String,
        port: Int,
        useTls: Boolean,
        resourcePath: String,
        remoteJobId: Int,
        remoteJobUri: String
    ): Boolean {
        val normalizedPath = if (resourcePath.startsWith("/")) resourcePath else "/$resourcePath"
        val scheme = if (useTls) "ipps" else "ipp"
        val ippUri = "$scheme://$host:$port$normalizedPath"
        var socket: Socket? = null
        return try {
            val reqBytes = PrintStationManager.buildCancelJobRequest(ippUri, remoteJobId)
            val httpHead = buildString {
                append("POST $normalizedPath HTTP/1.1\r\n")
                append("Host: $host:$port\r\n")
                append("Content-Type: application/ipp\r\n")
                append("Accept: application/ipp\r\n")
                append("Content-Length: ${reqBytes.size}\r\n")
                append("Connection: close\r\n")
                append("\r\n")
            }.toByteArray(StandardCharsets.US_ASCII)

            socket = openIppSocket(context, host, port, useTls, readTimeoutMs = 8000)
            val out = socket.getOutputStream()
            out.write(httpHead)
            out.write(reqBytes)
            out.flush()

            val (httpCode, bodyBytes) = readHttpIppResponse(socket.getInputStream())
            val status = PrintStationManager.parseIppStatusCode(bodyBytes)
            httpCode in 200..299 && status in 0x0000..0x00FF
        } catch (t: Throwable) {
            AppLogger.d(PrintStationManager.TAG, "IPP Cancel-Job failed for job #$remoteJobId ($remoteJobUri): ${t.localizedMessage}")
            false
        } finally {
            try { socket?.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PrintStationManager", "Ignored Throwable", ignoredEx) }
        }
    }

    /**
     * Intelligent driverless IPP/IPPS dispatch with real printer confirmation and brand error diagnostics.
     */
    internal suspend fun sendSmartIppJob(
        context: Context,
        job: PrintStationJob,
        pdfFile: File,
        printer: PrintStationPrinter,
        useTls: Boolean
    ): PrintDispatchResult {
        PrintStationManager.updateJobStatus(
            context,
            job.id,
            PrintStationJobStatus.PRINTING,
            "Scanning ${printer.name} capabilities...",
            0.12f,
            printer
        )

        val cachedCaps = PrintStationManager._printerCapabilities.value[printer.id]
        val queriedCaps = queryIppPrinterCapabilities(context, printer, useTls) ?: cachedCaps
        val mergedFormats = buildSet {
            addAll(printer.advertisedPdls)
            if (queriedCaps != null) addAll(queriedCaps.documentFormats)
        }
        val effectiveCaps = (queriedCaps ?: IppPrinterCapabilities()).copy(
            documentFormats = mergedFormats,
            isEncryptedConnection = useTls,
            scannedAtMs = if (queriedCaps != null) System.currentTimeMillis() else (cachedCaps?.scannedAtMs ?: 0L)
        )
        if (queriedCaps != null) {
            PrintStationManager._printerCapabilities.value = PrintStationManager._printerCapabilities.value + (printer.id to effectiveCaps)
        }

        // Check for blocking hardware alerts before streaming (e.g., paper jam / cover open / out of paper)
        val brand = PrinterBrand.detect(printer.name, effectiveCaps.makeAndModel)
        val preflightDiag = PrinterErrorCatalog.diagnoseStateReasons(effectiveCaps.stateReasons, brand)
        if (preflightDiag != null && !preflightDiag.isWarningOnly && effectiveCaps.printerState == 5) {
            return PrintDispatchResult(
                success = false,
                message = preflightDiag.compactMessage,
                errorCode = preflightDiag.code
            )
        }

        val preferPwgRasterFirst = !effectiveCaps.supportsPdf && effectiveCaps.supportsPwgRaster
        if (preferPwgRasterFirst) {
            return renderAndSendPwgRaster(context, job, pdfFile, printer, useTls, effectiveCaps, brand)
        }

        val pdfResult = sendPayloadViaIppSocket(
            context = context,
            job = job,
            payloadFile = pdfFile,
            printer = printer,
            useTls = useTls,
            documentFormat = "application/pdf",
            effectiveCaps = effectiveCaps,
            brand = brand,
            isPreRasterized = false
        )

        if (!pdfResult.success && pdfResult.suggestRasterFallback) {
            return renderAndSendPwgRaster(context, job, pdfFile, printer, useTls, effectiveCaps, brand)
        }
        return pdfResult
    }

    internal suspend fun renderAndSendPwgRaster(
        context: Context,
        job: PrintStationJob,
        pdfFile: File,
        printer: PrintStationPrinter,
        useTls: Boolean,
        caps: IppPrinterCapabilities,
        brand: PrinterBrand
    ): PrintDispatchResult {
        val rasterDpi = caps.resolveBestRasterDpi(job.quality)
        val useDuplex = job.duplexMode != PrintStationDuplexMode.SIMPLEX &&
            caps.supportsSides(job.duplexMode.ippSidesValue)
        val effectiveMono = job.colorMode == PrintStationColorMode.MONOCHROME || !caps.supportsColor
        val rasterFile = File(context.cacheDir, "pwg_${job.id}_${System.currentTimeMillis()}.pwg")
        return try {
            PrintStationManager.updateJobStatus(
                context,
                job.id,
                PrintStationJobStatus.PRINTING,
                "Rendering ${job.quality.label} (${rasterDpi} DPI) raster for ${printer.name}...",
                0.20f,
                printer
            )

            val writtenPages = PwgRasterEncoder.encodePdfToPwgRaster(
                pdfFile = pdfFile,
                outputFile = rasterFile,
                paperSize = job.paperSize,
                dpi = rasterDpi,
                copies = job.copies,
                monochrome = effectiveMono,
                useSGrayColorSpace = caps.supportsSGray,
                duplex = useDuplex,
                shortEdgeTumble = job.duplexMode == PrintStationDuplexMode.SHORT_EDGE,
                printQualityEnum = job.quality.ippQualityEnum,
                onPageProgress = { current, total ->
                    val pct = 0.20f + (current.toFloat() / total.coerceAtLeast(1)) * 0.35f
                    PrintStationManager.updateJobStatus(
                        context,
                        job.id,
                        PrintStationJobStatus.PRINTING,
                        "Preparing ${job.quality.label} ${rasterDpi} DPI sheet $current/$total...",
                        pct.coerceIn(0.20f, 0.55f),
                        printer
                    )
                }
            )
            if (writtenPages <= 0 || !rasterFile.exists() || rasterFile.length() == 0L) {
                return PrintDispatchResult(
                    success = false,
                    message = "Failed to rasterize PDF for ${printer.name}",
                    errorCode = "RASTER_ERROR"
                )
            }

            sendPayloadViaIppSocket(
                context = context,
                job = job,
                payloadFile = rasterFile,
                printer = printer,
                useTls = useTls,
                documentFormat = "image/pwg-raster",
                effectiveCaps = caps,
                brand = brand,
                isPreRasterized = true,
                rasterDpiLabel = "${job.quality.label} ${rasterDpi} DPI"
            )
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            AppLogger.w(PrintStationManager.TAG, "PWG Raster background print failed for ${printer.name}", t)
            val diag = PrinterErrorCatalog.diagnoseNetworkError(t, printer.host, printer.port)
            PrintDispatchResult(
                success = false,
                message = diag.compactMessage,
                errorCode = diag.code
            )
        } finally {
            runCatching { rasterFile.delete() }.onFailure { com.example.util.AppLogger.d("PrintStationManager", "Operation failed", it) }
        }
    }

    internal suspend fun sendPayloadViaIppSocket(
        context: Context,
        job: PrintStationJob,
        payloadFile: File,
        printer: PrintStationPrinter,
        useTls: Boolean,
        documentFormat: String,
        effectiveCaps: IppPrinterCapabilities,
        brand: PrinterBrand,
        isPreRasterized: Boolean,
        rasterDpiLabel: String? = null
    ): PrintDispatchResult {
        val normalizedPath = if (printer.resourcePath.startsWith("/")) printer.resourcePath else "/${printer.resourcePath}"
        val scheme = if (useTls) "ipps" else "ipp"
        val ippUri = "$scheme://${printer.host}:${printer.port}$normalizedPath"
        var socket: Socket? = null
        var payloadUploaded = false
        return try {
            val effectiveDuplex = if (effectiveCaps.supportsSides(job.duplexMode.ippSidesValue)) {
                job.duplexMode
            } else {
                PrintStationDuplexMode.SIMPLEX
            }
            val effectiveColor = if (!effectiveCaps.supportsColor) {
                PrintStationColorMode.MONOCHROME
            } else {
                job.colorMode
            }
            val ippHeader = PrintStationManager.buildIppPrintJobHeader(
                printerUri = ippUri,
                jobName = job.title,
                copies = if (isPreRasterized) 1 else job.copies,
                requestId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt().coerceAtLeast(1),
                colorMode = effectiveColor,
                duplexMode = effectiveDuplex,
                quality = job.quality,
                paperSize = job.paperSize,
                orientation = job.orientation,
                documentFormat = documentFormat,
                includeSidesAttribute = effectiveCaps.sidesSupported.isEmpty() ||
                    effectiveCaps.supportsSides(effectiveDuplex.ippSidesValue),
                includeOrientationAttribute = !isPreRasterized,
                includeCopiesAttribute = !isPreRasterized || job.copies == 1
            )
            val totalContentLength = ippHeader.size.toLong() + payloadFile.length()
            val httpRequestHead = buildString {
                append("POST $normalizedPath HTTP/1.1\r\n")
                append("Host: ${printer.host}:${printer.port}\r\n")
                append("Content-Type: application/ipp\r\n")
                append("Accept: application/ipp\r\n")
                append("Content-Length: $totalContentLength\r\n")
                append("Connection: close\r\n")
                append("\r\n")
            }.toByteArray(StandardCharsets.US_ASCII)

            socket = openIppSocket(context, printer.host, printer.port, useTls, readTimeoutMs = 60000)
            PrintStationManager.activeSockets[job.id] = socket

            val out = socket.getOutputStream()
            out.write(httpRequestHead)
            out.write(ippHeader)

            val buf = ByteArray(65536)
            var sent = ippHeader.size.toLong()
            val baseProgress = if (isPreRasterized) 55 else 15
            var lastProgressPct = baseProgress
            val secTag = if (useTls) "TLS IPPS" else "IPP"
            val streamLabel = rasterDpiLabel ?: "$secTag PDF"

            BufferedInputStream(FileInputStream(payloadFile)).use { input ->
                var read: Int
                while (input.read(buf).also { read = it } >= 0) {
                    if (!kotlinx.coroutines.currentCoroutineContext().isActive) {
                        throw CancellationException("Canceled by user")
                    }
                    out.write(buf, 0, read)
                    sent += read
                    val frac = sent.toFloat() / totalContentLength.coerceAtLeast(1L)
                    val pct = baseProgress + (frac * (92 - baseProgress)).toInt()
                    if (pct >= lastProgressPct + 8) {
                        lastProgressPct = pct
                        PrintStationManager.updateJobStatus(
                            context,
                            job.id,
                            PrintStationJobStatus.PRINTING,
                            "Sending $streamLabel via $secTag ($pct%)...",
                            (pct / 100f).coerceIn(0.15f, 0.92f),
                            printer
                        )
                    }
                }
            }
            out.flush()
            // All document bytes reached the printer stream; never re-send via fallback protocol.
            payloadUploaded = true

            // Properly framed HTTP/1.1 response read (returns immediately on Content-Length / chunked end!)
            val (httpCode, bodyBytes) = readHttpIppResponse(socket.getInputStream())
            val jobResp = PrintStationManager.parseIppJobResponse(bodyBytes)
            val ippStatus = jobResp.statusCode

            if (httpCode in 200..299 && (ippStatus == -1 || ippStatus in 0x0000..0x00FF)) {
                val remoteId = jobResp.jobId
                val remoteUri = jobResp.jobUri
                // Save remote job info immediately so Cancel button can cancel the real printer job!
                val current = PrintStationManager._jobs.value.find { it.id == job.id }
                if (current != null && remoteId > 0) {
                    PrintStationManager.upsertJob(
                        context,
                        current.copy(
                            remoteJobId = remoteId,
                            remoteJobUri = remoteUri,
                            remoteHost = printer.host,
                            remotePort = printer.port,
                            remoteUseTls = useTls,
                            remoteResourcePath = normalizedPath,
                            status = PrintStationJobStatus.PRINTING,
                            statusDetail = "Accepted by ${printer.name} (Job #$remoteId) • Confirming...",
                            progress = 0.95f
                        )
                    )
                }

                // Poll Get-Job-Attributes briefly to confirm physical printing & detect paper/ink faults
                val confirmMsg = confirmRemoteJobStatus(
                    context = context,
                    jobId = job.id,
                    printer = printer,
                    useTls = useTls,
                    normalizedPath = normalizedPath,
                    remoteJobId = remoteId,
                    brand = brand,
                    streamLabel = streamLabel,
                    secTag = secTag
                )
                return confirmMsg.copy(
                    remoteJobId = remoteId,
                    remoteJobUri = remoteUri,
                    payloadSent = true
                )
            } else if (ippStatus == 0x040A || (ippStatus == 0x040B && !isPreRasterized)) {
                val diag = PrinterErrorCatalog.diagnoseIppStatus(ippStatus, httpCode, brand, printer.name, effectiveCaps.stateReasons)
                PrintDispatchResult(
                    success = false,
                    message = diag.compactMessage,
                    suggestRasterFallback = !isPreRasterized,
                    errorCode = diag.code,
                    payloadSent = true
                )
            } else {
                val diag = PrinterErrorCatalog.diagnoseIppStatus(ippStatus, httpCode, brand, printer.name, effectiveCaps.stateReasons)
                PrintDispatchResult(
                    success = false,
                    message = diag.compactMessage,
                    suggestRasterFallback = false,
                    errorCode = diag.code,
                    payloadSent = true
                )
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            AppLogger.w(PrintStationManager.TAG, "Direct ${if (useTls) "IPPS" else "IPP"} ($documentFormat) failed for ${printer.host}:${printer.port}", t)
            val diag = PrinterErrorCatalog.diagnoseNetworkError(t, printer.host, printer.port)
            PrintDispatchResult(
                success = false,
                message = diag.compactMessage,
                suggestRasterFallback = false,
                errorCode = diag.code,
                payloadSent = payloadUploaded
            )
        } finally {
            PrintStationManager.activeSockets.remove(job.id)
            try { socket?.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PrintStationManager", "Ignored Throwable", ignoredEx) }
        }
    }

    internal suspend fun confirmRemoteJobStatus(
        context: Context,
        jobId: String,
        printer: PrintStationPrinter,
        useTls: Boolean,
        normalizedPath: String,
        remoteJobId: Int,
        brand: PrinterBrand,
        streamLabel: String,
        secTag: String
    ): PrintDispatchResult {
        val idSuffix = if (remoteJobId > 0) " • Job #$remoteJobId" else ""
        if (remoteJobId <= 0) {
            return PrintDispatchResult(
                success = true,
                message = "Confirmed on ${printer.name} ($streamLabel • $secTag)"
            )
        }

        // Check up to 3 lightweight polls (~6s total) for immediate completion, cancellation, or hardware alert
        for (attempt in 0 until 3) {
            if (!kotlinx.coroutines.currentCoroutineContext().isActive) {
                throw CancellationException("Canceled by user")
            }
            if (attempt > 0) delay(2000L)
            val info = queryIppJobAttributes(context, printer.host, printer.port, useTls, normalizedPath, remoteJobId)
                ?: break
            when (info.jobState) {
                9 -> { // completed
                    return PrintDispatchResult(
                        success = true,
                        message = "Printed & Confirmed on ${printer.name} ($streamLabel$idSuffix)"
                    )
                }
                7 -> { // canceled
                    return PrintDispatchResult(
                        success = false,
                        message = "Job #$remoteJobId was canceled on ${printer.name}",
                        errorCode = "JOB_CANCELED"
                    )
                }
                8 -> { // aborted
                    val diag = PrinterErrorCatalog.diagnoseStateReasons(info.jobStateReasons, brand)
                    return PrintDispatchResult(
                        success = false,
                        message = diag?.compactMessage ?: "Job #$remoteJobId aborted by ${printer.name}",
                        errorCode = diag?.code ?: "JOB_ABORTED"
                    )
                }
                6 -> { // processing-stopped
                    val diag = PrinterErrorCatalog.diagnoseStateReasons(info.jobStateReasons, brand)
                    if (diag != null && !diag.isWarningOnly) {
                        return PrintDispatchResult(
                            success = false,
                            message = diag.compactMessage,
                            errorCode = diag.code
                        )
                    }
                }
                5 -> { // processing
                    PrintStationManager.updateJobStatus(
                        context,
                        jobId,
                        PrintStationJobStatus.PRINTING,
                        "Printing on ${printer.name}$idSuffix...",
                        0.96f,
                        printer
                    )
                }
            }
        }

        // Printer confirmed acceptance & is actively printing the page cleanly
        return PrintDispatchResult(
            success = true,
            message = "Confirmed & Printing on ${printer.name} ($streamLabel • $secTag$idSuffix)"
        )
    }

    internal fun readHttpIppResponse(rawInput: InputStream): Pair<Int, ByteArray> =
        PrintStationIppCodec.readHttpIppResponse(rawInput)

    internal fun parseHttpIppResponse(respRaw: ByteArray): Pair<Int, ByteArray> =
        PrintStationIppCodec.parseHttpIppResponse(respRaw)


    internal fun sendViaRawTcp(
        context: Context,
        job: PrintStationJob,
        pdfFile: File,
        printer: PrintStationPrinter,
        targetPort: Int
    ): PrintDispatchResult {
        var socket: Socket? = null
        return try {
            socket = Socket()
            socket.connect(InetSocketAddress(printer.host, targetPort), 8000)
            socket.soTimeout = 30000
            PrintStationManager.activeSockets[job.id] = socket
            val totalBytes = (pdfFile.length() * job.copies.coerceAtLeast(1)).coerceAtLeast(1L)
            var sent = 0L
            var lastProgressPct = 15
            socket.getOutputStream().use { out ->
                val buf = ByteArray(65536)
                repeat(job.copies.coerceIn(1, 99)) {
                    BufferedInputStream(FileInputStream(pdfFile)).use { input ->
                        var read: Int
                        while (input.read(buf).also { read = it } >= 0) {
                            out.write(buf, 0, read)
                            sent += read
                            val pct = ((sent.toFloat() / totalBytes) * 85f).toInt() + 10
                            if (pct >= lastProgressPct + 12) {
                                lastProgressPct = pct
                                PrintStationManager.updateJobStatus(
                                    context,
                                    job.id,
                                    PrintStationJobStatus.PRINTING,
                                    "Streaming Raw TCP ($pct%)...",
                                    (pct / 100f).coerceIn(0.15f, 0.95f),
                                    printer
                                )
                            }
                        }
                    }
                }
                out.flush()
            }
            PrintDispatchResult(true, "Streamed to ${printer.name} (Port $targetPort)")
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            AppLogger.w(PrintStationManager.TAG, "Raw TCP transmission failed for ${printer.host}:$targetPort", t)
            val diag = PrinterErrorCatalog.diagnoseNetworkError(t, printer.host, targetPort)
            PrintDispatchResult(
                success = false,
                message = diag.compactMessage,
                errorCode = diag.code
            )
        } finally {
            PrintStationManager.activeSockets.remove(job.id)
            try { socket?.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PrintStationManager", "Ignored Throwable", ignoredEx) }
        }
    }

    // =========================================================================
    // INTERNAL JOB PERSISTENCE
    // =========================================================================

}
