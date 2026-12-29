package com.example.util

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.model.PaperSize
import com.example.model.SheetOrientation
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.lang.ref.WeakReference
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

object PdfPrintHelper {

    private const val TAG = "PdfPrintHelper"
    private const val STREAM_BUFFER_BYTES = 65536
    private const val DUPLICATE_PRINT_WINDOW_MS = 1500L
    private val printLaunchLock = Any()
    @Volatile private var lastPrintJobKey: String = ""
    @Volatile private var lastPrintLaunchMs: Long = 0L

    @OptIn(ExperimentalCoroutinesApi::class)
    private val printIoScope: CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(2))

    /**
     * Track active Activity instance weakly so print service requests resolve to an Activity
     * without retaining a strong reference that could leak the Activity or its view hierarchy.
     */
    private var currentActivityRef: WeakReference<Activity>? = null

    var currentActivity: Activity?
        get() = currentActivityRef?.get()?.takeUnless { it.isDestroyed }
        set(value) {
            currentActivityRef = value?.let { WeakReference(it) }
        }

    /**
     * Unwraps any Context wrappers to retrieve the underlying Activity instance if available,
     * falling back to the globally tracked currentActivity.
     */
    fun Context.findActivity(): Activity? {
        var ctx: Context? = this
        var depth = 0
        while (ctx != null && depth < 16) {
            if (ctx is Activity) return ctx
            if (ctx is ContextWrapper) {
                val next = ctx.baseContext
                if (next == null || next === ctx) break
                ctx = next
                depth++
            } else {
                break
            }
        }
        return currentActivity
    }

    /**
     * Reads page count and first-page orientation in a single PdfRenderer pass.
     */
    fun inspectPdfHeader(file: File): Pair<Int, Boolean?> {
        if (!file.exists() || file.length() == 0L) return 0 to null
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount
                    val firstLandscape = if (count > 0) {
                        renderer.openPage(0).use { page -> page.width > page.height }
                    } else null
                    count to firstLandscape
                }
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, "Unable to inspect PDF header for ${file.name}", e)
            0 to null
        }
    }

    /**
     * Reads the exact page count of a PDF file using PdfRenderer without loading all pages into memory.
     */
    fun getPdfPageCount(file: File): Int = inspectPdfHeader(file).first

    /**
     * Inspects the first page of a PDF file to determine whether it is landscape (width > height).
     * Returns null if the PDF cannot be opened or has zero pages.
     */
    fun getPdfFirstPageIsLandscape(file: File): Boolean? = inspectPdfHeader(file).second

    /**
     * Adapter that feeds an existing PDF file directly into Android's native Print Spooler.
     * Complies fully with Android's PrintDocumentAdapter contract:
     * - Asynchronous off-main-thread I/O
     * - Provides accurate page count
     * - Returns matching PageRanges so PrintSpooler validation succeeds
     * - Leaves destination ParcelFileDescriptor open for the print service
     */
    class FilePrintDocumentAdapter(
        private val file: File,
        private val documentName: String,
        private val appContext: Context? = null
    ) : PrintDocumentAdapter() {

        private var totalPageCount: Int = 1

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback?,
            extras: Bundle?
        ) {
            val callbackDispatched = AtomicBoolean(false)
            fun dispatchCancelled() {
                if (callbackDispatched.compareAndSet(false, true)) {
                    runCatching { callback?.onLayoutCancelled() }.onFailure { com.example.util.AppLogger.d("PdfPrintHelper", "Operation failed", it) }
                }
            }
            fun dispatchFailed(msg: String) {
                if (callbackDispatched.compareAndSet(false, true)) {
                    appContext?.let {
                        com.example.print.PrintQueueNotificationHelper.showDirectPrintErrorNotification(
                            it,
                            documentName,
                            msg
                        )
                    }
                    runCatching { callback?.onLayoutFailed(msg) }.onFailure { com.example.util.AppLogger.d("PdfPrintHelper", "Operation failed", it) }
                }
            }
            fun dispatchFinished(info: PrintDocumentInfo, changed: Boolean) {
                if (callbackDispatched.compareAndSet(false, true)) {
                    runCatching { callback?.onLayoutFinished(info, changed) }.onFailure { com.example.util.AppLogger.d("PdfPrintHelper", "Operation failed", it) }
                }
            }

            if (cancellationSignal?.isCanceled == true) {
                dispatchCancelled()
                return
            }

            val job: Job = printIoScope.launch {
                try {
                    if (cancellationSignal?.isCanceled == true || !isActive) {
                        dispatchCancelled()
                        return@launch
                    }

                    // Await file flush only if not already ready, honoring cancellation immediately
                    var retries = 0
                    while ((!file.exists() || file.length() == 0L) && retries < 10 && cancellationSignal?.isCanceled != true && isActive) {
                        delay(35L)
                        retries++
                    }

                    if (cancellationSignal?.isCanceled == true || !isActive) {
                        dispatchCancelled()
                        return@launch
                    }

                    if (!file.exists() || file.length() == 0L) {
                        AppLogger.e(TAG, "PDF file missing or empty at onLayout: ${file.name}")
                        dispatchFailed("PDF file is invalid or missing.")
                        return@launch
                    }

                    val realCount = getPdfPageCount(file)
                    totalPageCount = if (realCount > 0) realCount else 1

                    if (cancellationSignal?.isCanceled == true || !isActive) {
                        dispatchCancelled()
                        return@launch
                    }

                    val printInfo = PrintDocumentInfo.Builder(documentName)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(totalPageCount)
                        .build()

                    val changed = newAttributes != oldAttributes
                    dispatchFinished(printInfo, changed)
                } catch (_: CancellationException) {
                    dispatchCancelled()
                } catch (t: Throwable) {
                    if (cancellationSignal?.isCanceled == true) {
                        dispatchCancelled()
                    } else {
                        AppLogger.e(TAG, "Error during print layout", t)
                        dispatchFailed(t.localizedMessage ?: "Layout computation failed")
                    }
                }
            }

            runCatching {
                cancellationSignal?.setOnCancelListener {
                    job.cancel()
                    dispatchCancelled()
                }
            }.onFailure { com.example.util.AppLogger.d("PdfPrintHelper", "Operation failed", it) }
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor?,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback?
        ) {
            val callbackDispatched = AtomicBoolean(false)
            fun dispatchCancelled() {
                if (callbackDispatched.compareAndSet(false, true)) {
                    runCatching { callback?.onWriteCancelled() }.onFailure { com.example.util.AppLogger.d("PdfPrintHelper", "Operation failed", it) }
                }
            }
            fun dispatchFailed(msg: String) {
                if (callbackDispatched.compareAndSet(false, true)) {
                    appContext?.let {
                        com.example.print.PrintQueueNotificationHelper.showDirectPrintErrorNotification(
                            it,
                            documentName,
                            msg
                        )
                    }
                    runCatching { callback?.onWriteFailed(msg) }.onFailure { com.example.util.AppLogger.d("PdfPrintHelper", "Operation failed", it) }
                }
            }
            fun dispatchFinished(ranges: Array<PageRange>) {
                if (callbackDispatched.compareAndSet(false, true)) {
                    appContext?.let {
                        com.example.print.PrintQueueNotificationHelper.showDirectPrintCompletedNotification(
                            it,
                            documentName,
                            totalPageCount
                        )
                    }
                    runCatching { callback?.onWriteFinished(ranges) }.onFailure { com.example.util.AppLogger.d("PdfPrintHelper", "Operation failed", it) }
                }
            }

            if (destination == null) {
                dispatchFailed("No print destination file descriptor provided")
                return
            }

            if (cancellationSignal?.isCanceled == true) {
                dispatchCancelled()
                return
            }

            val job: Job = printIoScope.launch {
                var input: FileInputStream? = null
                var output: FileOutputStream? = null

                try {
                    var retries = 0
                    while ((!file.exists() || file.length() == 0L) && retries < 10 && cancellationSignal?.isCanceled != true && isActive) {
                        delay(35L)
                        retries++
                    }

                    if (cancellationSignal?.isCanceled == true || !isActive) {
                        dispatchCancelled()
                        return@launch
                    }

                    if (!file.exists() || file.length() == 0L) {
                        AppLogger.e(TAG, "PDF file missing or empty at onWrite: ${file.name}")
                        dispatchFailed("PDF file is invalid or missing.")
                        return@launch
                    }

                    input = FileInputStream(file)
                    output = FileOutputStream(destination.fileDescriptor)

                    val buffer = ByteArray(STREAM_BUFFER_BYTES)
                    var bytesRead: Int

                    while (input.read(buffer).also { bytesRead = it } >= 0) {
                        if (cancellationSignal?.isCanceled == true || !isActive) {
                            dispatchCancelled()
                            return@launch
                        }
                        output.write(buffer, 0, bytesRead)
                    }
                    output.flush()

                    // Because onWrite writes the complete PDF file verbatim to destination,
                    // always report PageRange.ALL_PAGES so PrintSpooler accurately indexes any subset.
                    dispatchFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (_: CancellationException) {
                    dispatchCancelled()
                } catch (t: Throwable) {
                    if (cancellationSignal?.isCanceled == true) {
                        dispatchCancelled()
                    } else {
                        AppLogger.e(TAG, "Error writing to print destination", t)
                        dispatchFailed(t.localizedMessage ?: "Print writing failed")
                    }
                } finally {
                    try { input?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfPrintHelper", "Ignored Exception", ignoredEx) }
                    // Do NOT close output wrapping destination.fileDescriptor,
                    // as ParcelFileDescriptor is owned and closed by the print system.
                }
            }

            runCatching {
                cancellationSignal?.setOnCancelListener {
                    job.cancel()
                    dispatchCancelled()
                }
            }.onFailure { com.example.util.AppLogger.d("PdfPrintHelper", "Operation failed", it) }
        }
    }

    /**
     * Directly prints the given PDF file using Android's native PrintManager service.
     * If the native print service is unavailable on the device (e.g. emulator, missing spooler),
     * automatically falls back to launching an external PDF print/share chooser so the user is never stranded.
     */
    fun printPdfFile(
        context: Context,
        file: File,
        jobName: String,
        paperSize: PaperSize,
        orientation: SheetOrientation,
        isBooklet: Boolean = false,
        isEcoMode: Boolean = false,
        forceSimplex: Boolean = false,
        dpi: Int = 300
    ): Boolean {
        if (!file.exists() || file.length() == 0L) {
            AppLogger.e(TAG, "Cannot print non-existent or empty file: ${file.name}")
            return false
        }

        val cleanJobName = jobName.ifBlank { "Imposition Document" }
        val launchKey = "${file.absolutePath}|$cleanJobName|${file.length()}|${file.lastModified()}"
        val nowMs = System.currentTimeMillis()
        synchronized(printLaunchLock) {
            if (launchKey == lastPrintJobKey && (nowMs - lastPrintLaunchMs) in 0L until DUPLICATE_PRINT_WINDOW_MS) {
                AppLogger.d(TAG, "Ignoring duplicate print request for ${file.name} within ${DUPLICATE_PRINT_WINDOW_MS}ms")
                return true
            }
            lastPrintJobKey = launchKey
            lastPrintLaunchMs = nowMs
        }
        val appCtx = context.applicationContext ?: context
        val activity = context.findActivity()?.takeUnless { it.isFinishing || it.isDestroyed }
        val printManager = (activity?.getSystemService(Context.PRINT_SERVICE) as? PrintManager)
            ?: (context.getSystemService(Context.PRINT_SERVICE) as? PrintManager)

        if (activity != null && !activity.isFinishing && !activity.isDestroyed && printManager != null) {
            try {
                val adapter = FilePrintDocumentAdapter(file, cleanJobName, appCtx)

                val mediaSize = when (paperSize) {
                    PaperSize.A4 -> PrintAttributes.MediaSize.ISO_A4
                    PaperSize.LETTER -> PrintAttributes.MediaSize.NA_LETTER
                    PaperSize.LEGAL -> PrintAttributes.MediaSize.NA_LEGAL
                    PaperSize.TABLOID -> PrintAttributes.MediaSize.NA_TABLOID
                    PaperSize.A3 -> PrintAttributes.MediaSize.ISO_A3
                }

                val (headerCount, headerIsLandscape) = if (orientation == SheetOrientation.AUTO) {
                    inspectPdfHeader(file)
                } else {
                    getPdfPageCount(file) to null
                }

                val orientedMediaSize = when (orientation) {
                    SheetOrientation.LANDSCAPE -> mediaSize.asLandscape()
                    SheetOrientation.PORTRAIT -> mediaSize.asPortrait()
                    SheetOrientation.AUTO -> when (headerIsLandscape) {
                        true -> mediaSize.asLandscape()
                        false -> mediaSize.asPortrait()
                        null -> mediaSize
                    }
                }

                val safeDpi = dpi.coerceIn(150, 600)
                val attributesBuilder = PrintAttributes.Builder()
                    .setMediaSize(orientedMediaSize)
                    .setResolution(
                        PrintAttributes.Resolution(
                            "pw_${safeDpi}dpi",
                            "ImposePrint $safeDpi DPI",
                            safeDpi,
                            safeDpi
                        )
                    )
                    .setColorMode(if (isEcoMode) PrintAttributes.COLOR_MODE_MONOCHROME else PrintAttributes.COLOR_MODE_COLOR)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)

                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    val duplexMode = if (forceSimplex) {
                        PrintAttributes.DUPLEX_MODE_NONE
                    } else if (isBooklet) {
                        PrintAttributes.DUPLEX_MODE_SHORT_EDGE
                    } else {
                        PrintAttributes.DUPLEX_MODE_LONG_EDGE
                    }
                    attributesBuilder.setDuplexMode(duplexMode)
                }

                val job = printManager.print(cleanJobName, adapter, attributesBuilder.build())
                val count = if (headerCount > 0) headerCount else getPdfPageCount(file)
                com.example.print.PrintQueueNotificationHelper.showDirectPrintStartedNotification(
                    appCtx,
                    cleanJobName,
                    count
                )
                AppLogger.i(TAG, "Native print spooler initiated successfully: $cleanJobName (job: $job)")
                return true
            } catch (t: Throwable) {
                AppLogger.w(TAG, "Native PrintManager failed (${t.javaClass.simpleName}), launching fallback printer share intent", t)
            }
        } else {
            AppLogger.w(TAG, "PrintManager or Activity unavailable (activity=${activity != null}, pm=${printManager != null}), launching fallback printer share intent")
        }

        // Automatic fallback: Open share/send chooser to print via installed printer apps or PDF viewers
        return shareOrViewPdfFile(context, file, "Print $cleanJobName (Printer App)")
    }

    /**
     * Extracts a filtered pass (Odd/Fronts, Even/Backs, Reverse Even) from an existing PDF file.
     */
    fun extractFilteredPassFile(
        context: Context,
        file: File,
        filter: SheetExportFilter
    ): File? {
        if (!file.exists() || file.length() == 0L) return null
        if (filter == SheetExportFilter.ALL) return file

        // Fast lossless vector pass extraction via PDFBox (avoids rasterizing & bloating file size)
        var pdfBoxTempFile: File? = null
        try {
            PdfOcrAndEditHelper.initIfNeeded(context)
            com.tom_roush.pdfbox.pdmodel.PDDocument.load(file).use { srcDoc ->
                val pageCount = srcDoc.numberOfPages
                if (pageCount > 0) {
                    val targetIndices = filter.resolvePageIndices(pageCount)
                    if (targetIndices.isEmpty()) return null
                    val tempPassFile = File(AndroidCompatUtils.sharedExportsDir(context), "print_pass_${UUID.randomUUID()}.pdf")
                    pdfBoxTempFile = tempPassFile
                    com.tom_roush.pdfbox.pdmodel.PDDocument().use { outDoc ->
                        for (srcIdx in targetIndices) {
                            outDoc.importPage(srcDoc.getPage(srcIdx))
                        }
                        outDoc.save(tempPassFile)
                    }
                    if (tempPassFile.exists() && tempPassFile.length() > 0L) {
                        return tempPassFile
                    }
                    try { tempPassFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfPrintHelper", "Ignored Exception", ignoredEx) }
                }
            }
        } catch (_: Throwable) {
            try { pdfBoxTempFile?.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfPrintHelper", "Ignored Exception", ignoredEx) }
            // Fall back to PdfRenderer pass filtering below
        }

        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        var passDoc: PdfDocument? = null
        var fallbackTempFile: File? = null
        return try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val pageCount = renderer.pageCount
            if (pageCount == 0) {
                return null
            }

            val targetIndices = filter.resolvePageIndices(pageCount)

            if (targetIndices.isEmpty()) {
                return null
            }

            passDoc = PdfDocument()
            val scale = 4.1667f // Crisp 300 DPI print rendering for fallback pass export

            for ((outIndex, srcIndex) in targetIndices.withIndex()) {
                var page: PdfRenderer.Page? = null
                var bitmap: Bitmap? = null
                try {
                    page = renderer.openPage(srcIndex)
                    val pageW = page.width.coerceAtLeast(1)
                    val pageH = page.height.coerceAtLeast(1)
                    val (targetW, targetH) = computePassRenderSize(
                        pageWidth = pageW,
                        pageHeight = pageH,
                        scale = scale,
                        maxWidth = 4800,
                        maxHeight = 6800
                    )

                    val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, outIndex + 1).create()
                    val docPage = passDoc.startPage(pageInfo)
                    bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    android.graphics.Canvas(bitmap).drawColor(android.graphics.Color.WHITE)

                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                    docPage.canvas.save()
                    docPage.canvas.scale(pageW.toFloat() / targetW.toFloat(), pageH.toFloat() / targetH.toFloat())
                    docPage.canvas.drawBitmap(bitmap, 0f, 0f, null)
                    docPage.canvas.restore()

                    passDoc.finishPage(docPage)
                } finally {
                    try { bitmap?.recycle() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfPrintHelper", "Ignored Exception", ignoredEx) }
                    try { page?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfPrintHelper", "Ignored Exception", ignoredEx) }
                }
            }

            val tempPassFile = File(AndroidCompatUtils.sharedExportsDir(context), "print_pass_${UUID.randomUUID()}.pdf")
            fallbackTempFile = tempPassFile
            FileOutputStream(tempPassFile).use { fos ->
                passDoc.writeTo(fos)
                fos.flush()
            }
            if (tempPassFile.exists() && tempPassFile.length() > 0L) {
                tempPassFile
            } else {
                try { tempPassFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfPrintHelper", "Ignored Exception", ignoredEx) }
                null
            }
        } catch (oom: OutOfMemoryError) {
            try { fallbackTempFile?.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfPrintHelper", "Ignored Exception", ignoredEx) }
            AppLogger.e(TAG, "OOM extracting filtered pass file for $filter", oom)
            null
        } catch (t: Throwable) {
            try { fallbackTempFile?.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfPrintHelper", "Ignored Exception", ignoredEx) }
            AppLogger.e(TAG, "Failed to extract filtered pass file for $filter", t)
            null
        } finally {
            try { passDoc?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfPrintHelper", "Ignored Exception", ignoredEx) }
            try { renderer?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfPrintHelper", "Ignored Exception", ignoredEx) }
            try { pfd?.close() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PdfPrintHelper", "Ignored Exception", ignoredEx) }
        }
    }

    internal fun computePassRenderSize(
        pageWidth: Int,
        pageHeight: Int,
        scale: Float = 2.0f,
        maxWidth: Int = 3600,
        maxHeight: Int = 4800
    ): Pair<Int, Int> {
        val safeW = pageWidth.coerceAtLeast(1)
        val safeH = pageHeight.coerceAtLeast(1)
        val safeScale = if (scale.isFinite() && scale > 0f) scale else 1f
        val capW = maxWidth.coerceAtLeast(1)
        val capH = maxHeight.coerceAtLeast(1)
        val effectiveScale = minOf(safeScale, capW.toFloat() / safeW.toFloat(), capH.toFloat() / safeH.toFloat())
        val targetW = (safeW * effectiveScale).toInt().coerceIn(1, capW)
        val targetH = (safeH * effectiveScale).toInt().coerceIn(1, capH)
        return targetW to targetH
    }

    /**
     * Prints an existing PDF file with pass filtering (All, Odd/Fronts, Even/Backs, Reverse Even/Alternate).
     */
    fun printPdfFileWithFilter(
        context: Context,
        file: File,
        jobName: String,
        filter: SheetExportFilter = SheetExportFilter.ALL,
        paperSize: PaperSize = PaperSize.A4,
        orientation: SheetOrientation = SheetOrientation.AUTO,
        isBooklet: Boolean = false,
        isEcoMode: Boolean = false
    ): Boolean {
        if (!file.exists() || file.length() == 0L) return false
        if (filter == SheetExportFilter.ALL) {
            return printPdfFile(
                context = context,
                file = file,
                jobName = jobName,
                paperSize = paperSize,
                orientation = orientation,
                isBooklet = isBooklet,
                isEcoMode = isEcoMode,
                forceSimplex = false
            )
        }

        val tempPassFile = extractFilteredPassFile(context, file, filter) ?: return false

        return printPdfFile(
            context = context,
            file = tempPassFile,
            jobName = "$jobName${filter.jobTitleSuffix}",
            paperSize = paperSize,
            orientation = orientation,
            isBooklet = isBooklet,
            isEcoMode = isEcoMode,
            forceSimplex = true
        )
    }

    /**
     * Directly opens the Android system share sheet or printer app chooser for the specified PDF file.
     */
    fun sharePdfFile(
        context: Context,
        file: File,
        chooserTitle: String = "Share Imposition PDF"
    ): Boolean {
        return shareOrViewPdfFile(context, file, chooserTitle)
    }

    /**
     * Reliable Intent launcher that provides a chooser to view, share, or send a PDF to any printer app.
     * Bundles both ACTION_VIEW and ACTION_SEND to cover all installed PDF readers and wireless printer apps.
     */
    fun shareOrViewPdfFile(
        context: Context,
        file: File,
        chooserTitle: String = "Print / Send PDF to Printer"
    ): Boolean {
        if (!file.exists() || file.length() == 0L) {
            AppLogger.e(TAG, "Cannot share non-existent or empty file: ${file.name}")
            return false
        }
        return try {
            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val mimeType = com.example.model.ExportFormat.getMimeTypeForFileName(file.name)

            val targetContext = context.findActivity() ?: context
            val needsNewTask = targetContext !is Activity

            // Primary Intent: ACTION_VIEW for Viewers & Direct Printer Apps
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, mimeType)
                clipData = ClipData.newRawUri(file.name, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            // Secondary Intent: ACTION_SEND for Share / Cloud Print plugins
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                clipData = ClipData.newRawUri(file.name, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(viewIntent, chooserTitle).apply {
                putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(sendIntent))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            targetContext.startActivity(chooser)
            true
        } catch (e: Exception) {
            AppLogger.w(TAG, "Failed to launch viewer/printer chooser, attempting simple SEND", e)
            try {
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val mimeType = com.example.model.ExportFormat.getMimeTypeForFileName(file.name)
                val targetContext = context.findActivity() ?: context
                val needsNewTask = targetContext !is Activity
                val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_SUBJECT, file.name)
                    clipData = ClipData.newRawUri(file.name, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = Intent.createChooser(fallbackIntent, chooserTitle).apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                targetContext.startActivity(chooser)
                true
            } catch (e2: Exception) {
                AppLogger.e(TAG, "All share intents failed", e2)
                false
            }
        }
    }

    /**
     * Prints an image file at its original aspect ratio, EXIF orientation, and crisp resolution
     * by wrapping it into a single-page PDF sized directly to the photo's natural proportions.
     */
    fun printImageFileAsOriginalPdf(
        context: Context,
        imageFile: File,
        jobName: String
    ): Boolean {
        if (!imageFile.exists() || imageFile.length() == 0L) return false
        return try {
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(imageFile.absolutePath, bounds)
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) return false

            var inSample = 1
            val maxDim = 3200
            while (rawW / inSample > maxDim * 2 || rawH / inSample > maxDim * 2) {
                inSample *= 2
            }
            val decodeOpts = android.graphics.BitmapFactory.Options().apply {
                inSampleSize = inSample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = android.graphics.BitmapFactory.decodeFile(imageFile.absolutePath, decodeOpts) ?: return false

            val exifMatrix = runCatching {
                val exif = android.media.ExifInterface(imageFile.absolutePath)
                exifOrientationMatrix(
                    exif.getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL
                    )
                )
            }.onFailure { com.example.util.AppLogger.d("PdfPrintHelper", "Operation failed", it) }.getOrNull()

            val bitmap = if (exifMatrix != null) {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, exifMatrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            // Convert pixel dimensions to PDF points preserving natural orientation & aspect ratio
            val isLandscape = bitmap.width > bitmap.height
            val longPt = 842f // A4 long side baseline in points
            val scale = longPt / maxOf(bitmap.width, bitmap.height).toFloat()
            val pageW = (bitmap.width * scale).toInt().coerceAtLeast(72)
            val pageH = (bitmap.height * scale).toInt().coerceAtLeast(72)

            val tempPdf = File(AndroidCompatUtils.sharedExportsDir(context), "share_print_${UUID.randomUUID()}.pdf")
            val doc = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
                val page = doc.startPage(pageInfo)
                page.canvas.drawColor(android.graphics.Color.WHITE)
                val destRect = android.graphics.RectF(0f, 0f, pageW.toFloat(), pageH.toFloat())
                page.canvas.drawBitmap(bitmap, null, destRect, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
                doc.finishPage(page)
                FileOutputStream(tempPdf).use { fos ->
                    doc.writeTo(fos)
                    fos.flush()
                }
            } catch (writeErr: Throwable) {
                runCatching { tempPdf.delete() }.onFailure { com.example.util.AppLogger.d("PdfPrintHelper", "Operation failed", it) }
                throw writeErr
            } finally {
                runCatching { doc.close() }.onFailure { com.example.util.AppLogger.d("PdfPrintHelper", "Operation failed", it) }
                runCatching { bitmap.recycle() }.onFailure { com.example.util.AppLogger.d("PdfPrintHelper", "Operation failed", it) }
            }

            printPdfFile(
                context = context,
                file = tempPdf,
                jobName = jobName.ifBlank { imageFile.nameWithoutExtension },
                paperSize = PaperSize.A4,
                orientation = if (isLandscape) SheetOrientation.LANDSCAPE else SheetOrientation.PORTRAIT,
                forceSimplex = true,
                dpi = 300
            )
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to print original image file ${imageFile.name}", e)
            false
        }
    }

    internal fun exifOrientationMatrix(orientation: Int): android.graphics.Matrix? =
        android.graphics.Matrix().apply {
            when (orientation) {
                android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
                android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
                android.media.ExifInterface.ORIENTATION_TRANSPOSE -> {
                    setRotate(90f)
                    postScale(-1f, 1f)
                }
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
                android.media.ExifInterface.ORIENTATION_TRANSVERSE -> {
                    setRotate(270f)
                    postScale(-1f, 1f)
                }
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(270f)
                else -> return null
            }
        }

    /**
     * Shares one or multiple staged files cleanly via Android's native Sharesheet.
     */
    fun shareMultipleOrSingleFiles(
        context: Context,
        files: List<Pair<File, String>>,
        chooserTitle: String = "Share Document"
    ): Boolean {
        val valid = files.filter { it.first.exists() && it.first.length() > 0L }
        if (valid.isEmpty()) return false
        if (valid.size == 1) {
            val (file, mime) = valid.first()
            return try {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val targetContext = context.findActivity() ?: context
                val needsNewTask = targetContext !is Activity
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = mime.ifBlank { "application/octet-stream" }
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, file.name)
                    clipData = ClipData.newRawUri(file.name, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                targetContext.startActivity(chooser)
                true
            } catch (e: Exception) {
                AppLogger.e(TAG, "Failed sharing single file", e)
                false
            }
        }
        return try {
            val uris = ArrayList<Uri>(valid.size)
            val clip = ClipData.newRawUri(
                valid.first().first.name,
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", valid.first().first)
            )
            valid.forEachIndexed { index, (file, _) ->
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                uris.add(uri)
                if (index > 0) {
                    clip.addItem(ClipData.Item(uri))
                }
            }
            val commonMime = if (valid.all { it.second.startsWith("image/") }) "image/*"
            else if (valid.all { it.second == "application/pdf" }) "application/pdf"
            else "*/*"
            val targetContext = context.findActivity() ?: context
            val needsNewTask = targetContext !is Activity
            val sendMultiple = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = commonMime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                clipData = clip
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(sendMultiple, chooserTitle).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            targetContext.startActivity(chooser)
            true
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed sharing multiple files", e)
            false
        }
    }
}
