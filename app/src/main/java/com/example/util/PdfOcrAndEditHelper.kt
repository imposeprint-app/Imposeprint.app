package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import com.example.model.PageItem
import com.example.model.PdfEditableTextBlock
import com.google.mlkit.common.sdkinternal.MlKitContext
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object PdfOcrAndEditHelper {

    @Volatile
    private var isPdfBoxInitialized = false

    @Volatile
    private var isMlKitInitialized = false

    fun initIfNeeded(context: Context) {
        val appCtx = context.applicationContext ?: context
        if (!isPdfBoxInitialized) {
            try {
                PDFBoxResourceLoader.init(appCtx)
                isPdfBoxInitialized = true
            } catch (e: Throwable) {
                AppLogger.w("PdfOcrAndEditHelper", "PDFBox init error", e)
            }
        }
        if (!isMlKitInitialized) {
            try {
                MlKitContext.getInstance()
                isMlKitInitialized = true
            } catch (_: Throwable) {
                try {
                    val method = MlKitContext::class.java.getDeclaredMethod("zza", Context::class.java)
                    method.isAccessible = true
                    method.invoke(null, appCtx)
                    isMlKitInitialized = true
                } catch (ignoredEx: Throwable) {
            // Fallback: lazy provider initializes ML Kit on first client creation
            com.example.util.AppLogger.d("PdfOcrAndEditHelper", "Ignored Throwable", ignoredEx)
        }
            }
        }
    }

    /**
     * Backwards-compatible entry point returning editable text blocks with Auto Smart hybrid OCR.
     */
    suspend fun recognizePageText(
        context: Context,
        page: PageItem
    ): List<PdfEditableTextBlock> = recognizePageDetailed(context, page, OcrScanMode.AUTO_HYBRID).blocks

    /**
     * Multi-stage high-accuracy document text & layout recognizer:
     * 1. Lossless PDFBox Unicode + typography extraction (when backed by a PDF with selectable text)
     * 2. High-DPI raster rendering (~2600px) for PDF scans rather than low-DPI UI thumbnails
     * 3. Adaptive ML Kit Vision pipeline:
     *    - Pass 1: Clean High-Res (<=3072px, small screenshots upscaled)
     *    - Pass 2: Illumination/Shadow-Flattened + Percentile-Stretched + Unsharp-Masked enhance pass
     *    - Pass 3: Overlapping HD strip tiling for dense/multi-column/small typography
     *    - Pass 4: Auto-orientation recovery (90/270/180 deg) if upright passes fail
     * 4. Confidence-weighted line fusion & local-paper/ink color sampling
     * 5. Local illumination-normalized layout fallback if native ML Kit cannot load
     */
    suspend fun recognizePageDetailed(
        context: Context,
        page: PageItem,
        scanMode: OcrScanMode = OcrScanMode.AUTO_HYBRID,
        enableDeskew: Boolean = true,
        enableBinarize: Boolean = true
    ): OcrRecognitionReport = withContext(Dispatchers.Default) {
        initIfNeeded(context)

        val previewBitmap = page.effectiveBitmap

        // Stage 1: Exact Vector PDF Code Extraction (strictly preferred for all text-based PDFs).
        // ML Kit Vision OCR is reserved strictly for image-based / scanned PDFs and photos
        // where no readable embedded Unicode PDF text exists.
        if (page.pdfFilePath != null) {
            val vectorLines = extractPdfBoxCandidateLines(page)
            if (vectorLines.isNotEmpty()) {
                val safeSampleBmp = OcrImageEnhancer.prepareSafeOcrBitmap(
                    source = previewBitmap,
                    maxDimLimit = 1400,
                    minShortDim = 128
                ) ?: previewBitmap
                return@withContext try {
                    val vectorBlocks = materializeEditableBlocks(vectorLines, safeSampleBmp, page)
                    OcrRecognitionReport(
                        blocks = vectorBlocks,
                        engineUsed = OcrEngineTier.PDF_VECTOR,
                        avgConfidence = 1.0f,
                        enhancementApplied = false,
                        tilePassesRun = 1,
                        fullText = OcrImageEnhancer.formatRecognizedTextParagraphs(vectorBlocks)
                    )
                } finally {
                    if (safeSampleBmp !== previewBitmap && !safeSampleBmp.isRecycled) {
                        try { safeSampleBmp.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfOcrAndEditHelper", "Ignored Throwable", ignoredEx) }
                    }
                }
            }
            if (scanMode == OcrScanMode.PDF_VECTOR_ONLY) {
                return@withContext OcrRecognitionReport(
                    blocks = emptyList(),
                    engineUsed = OcrEngineTier.PDF_VECTOR,
                    avgConfidence = 0f,
                    fullText = ""
                )
            }
        }

        val (ocrSourceRaw, ownsOcrSourceRaw) = acquireHighResBitmapForOcr(page, previewBitmap)
        val safeBitmap = OcrImageEnhancer.prepareSafeOcrBitmap(ocrSourceRaw)
        if (safeBitmap == null) {
            if (ownsOcrSourceRaw && ocrSourceRaw !== previewBitmap && !ocrSourceRaw.isRecycled) {
                try { ocrSourceRaw.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfOcrAndEditHelper", "Ignored Throwable", ignoredEx) }
            }
            return@withContext OcrRecognitionReport(
                blocks = emptyList(),
                engineUsed = OcrEngineTier.LOCAL_CONTRAST_FALLBACK,
                avgConfidence = 0f
            )
        }

        try {
            // Stage 2: High-Resolution Multi-Pass Vision OCR Pipeline (Image-Based PDFs & Photos)
            val ocrResult = runSmartMlKitPipeline(safeBitmap, scanMode, enableDeskew, enableBinarize)

            val combinedCandidates = ocrResult.lines
            if (combinedCandidates.isNotEmpty()) {
                val finalBlocks = materializeEditableBlocks(combinedCandidates, safeBitmap, page)
                val finalMetrics = OcrImageEnhancer.evaluateOcrPass(combinedCandidates)
                return@withContext OcrRecognitionReport(
                    blocks = finalBlocks,
                    engineUsed = ocrResult.tier,
                    avgConfidence = finalMetrics.avgConfidence.coerceIn(0f, 1f),
                    recoveredRotationDeg = ocrResult.recoveredRotationDeg,
                    enhancementApplied = ocrResult.enhancementApplied,
                    tilePassesRun = ocrResult.tilePassesRun,
                    fullText = OcrImageEnhancer.formatRecognizedTextParagraphs(finalBlocks),
                    deskewAngleDeg = ocrResult.deskewAngleDeg,
                    binarizationApplied = ocrResult.binarizationApplied
                )
            }

            // Stage 3: Offline Local Contrast Fallback
            val fallbackBlocks = detectContrastTextLineBlocks(safeBitmap)
            OcrRecognitionReport(
                blocks = fallbackBlocks,
                engineUsed = OcrEngineTier.LOCAL_CONTRAST_FALLBACK,
                avgConfidence = if (fallbackBlocks.isNotEmpty()) 0.45f else 0f,
                enhancementApplied = true,
                tilePassesRun = 1,
                fullText = OcrImageEnhancer.formatRecognizedTextParagraphs(fallbackBlocks),
                binarizationApplied = true
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("PdfOcrAndEditHelper", "OCR extraction error", t)
            val emergencyVector = if (page.pdfFilePath != null) extractPdfBoxCandidateLines(page) else emptyList()
            if (emergencyVector.isNotEmpty()) {
                val blocks = materializeEditableBlocks(emergencyVector, safeBitmap, page)
                OcrRecognitionReport(
                    blocks = blocks,
                    engineUsed = OcrEngineTier.PDF_VECTOR,
                    avgConfidence = 1.0f,
                    fullText = OcrImageEnhancer.formatRecognizedTextParagraphs(blocks)
                )
            } else {
                val fallback = detectContrastTextLineBlocks(safeBitmap)
                OcrRecognitionReport(
                    blocks = fallback,
                    engineUsed = OcrEngineTier.LOCAL_CONTRAST_FALLBACK,
                    avgConfidence = if (fallback.isNotEmpty()) 0.45f else 0f,
                    fullText = OcrImageEnhancer.formatRecognizedTextParagraphs(fallback)
                )
            }
        } finally {
            if (safeBitmap !== ocrSourceRaw && safeBitmap !== previewBitmap && !safeBitmap.isRecycled) {
                try { safeBitmap.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfOcrAndEditHelper", "Ignored Throwable", ignoredEx) }
            }
            if (ownsOcrSourceRaw && ocrSourceRaw !== previewBitmap && !ocrSourceRaw.isRecycled) {
                try { ocrSourceRaw.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfOcrAndEditHelper", "Ignored Throwable", ignoredEx) }
            }
        }
    }

    private fun acquireHighResBitmapForOcr(page: PageItem, previewBitmap: Bitmap): Pair<Bitmap, Boolean> {
        val pdfPath = page.pdfFilePath ?: return previewBitmap to false
        val pdfFile = File(pdfPath)
        if (!pdfFile.exists() || !pdfFile.canRead()) return previewBitmap to false

        val minPreviewDim = min(previewBitmap.width, previewBitmap.height)
        val maxPreviewDim = max(previewBitmap.width, previewBitmap.height)
        if (maxPreviewDim >= 2200 && minPreviewDim >= 1400) {
            return previewBitmap to false
        }

        val pageW = if (page.pdfPageWidthPt > 0) page.pdfPageWidthPt else 595
        val pageH = if (page.pdfPageHeightPt > 0) page.pdfPageHeightPt else 842
        val targetDensity = OcrImageEnhancer.computeOptimalPdfOcrDensity(pageW, pageH)

        return try {
            val rendered = PdfRendererHelper.renderPageWithPdfRenderer(
                pdfFile = pdfFile,
                pageIndex = page.originalPageIndex,
                densityMultiplier = targetDensity,
                rotationDegrees = page.rotationDegrees
            ) ?: return previewBitmap to false

            val orientedBmp = rendered.first
            val crop = page.cropRect
            if (crop != null && !crop.isFull) {
                val cropped = PdfRendererHelper.cropBitmap(orientedBmp, crop)
                if (cropped !== orientedBmp && !orientedBmp.isRecycled) {
                    try { orientedBmp.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfOcrAndEditHelper", "Ignored Throwable", ignoredEx) }
                }
                cropped to true
            } else {
                orientedBmp to true
            }
        } catch (_: Throwable) {
            previewBitmap to false
        }
    }

    private data class PipelineExecutionResult(
        val lines: List<OcrCandidateLine>,
        val tier: OcrEngineTier,
        val recoveredRotationDeg: Int = 0,
        val enhancementApplied: Boolean = false,
        val tilePassesRun: Int = 1,
        val deskewAngleDeg: Float = 0f,
        val binarizationApplied: Boolean = false
    )

    private suspend fun runSmartMlKitPipeline(
        safeBitmap: Bitmap,
        scanMode: OcrScanMode,
        enableDeskew: Boolean,
        enableBinarize: Boolean
    ): PipelineExecutionResult {
        val recognizer = try {
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        } catch (t: Throwable) {
            AppLogger.w("PdfOcrAndEditHelper", "OCR pipeline error", t)
            return PipelineExecutionResult(emptyList(), OcrEngineTier.LOCAL_CONTRAST_FALLBACK)
        }

        val preprocessed = DocumentImageProcessor.preparePreprocessedBitmaps(
            source = safeBitmap,
            enableDeskew = enableDeskew,
            enableBinarize = enableBinarize
        )
        val deskewedBase = preprocessed.deskewedBitmap ?: safeBitmap
        val deskewTransform = preprocessed.deskewTransform
        val binarizedBitmap = preprocessed.binarizedBitmap

        fun projectToSource(lines: List<OcrCandidateLine>): List<OcrCandidateLine> {
            if (deskewTransform == null) return lines
            return lines.map { line ->
                val unskewed = DocumentImageProcessor.unskewNormalizedBox(
                    left = line.nLeft,
                    top = line.nTop,
                    right = line.nRight,
                    bottom = line.nBottom,
                    transform = deskewTransform
                )
                line.copy(
                    nLeft = unskewed.left,
                    nTop = unskewed.top,
                    nRight = unskewed.right,
                    nBottom = unskewed.bottom
                )
            }
        }

        var enhancedBitmap: Bitmap? = null
        try {
            var passCount = 1
            // Pass 1: Deskewed High-Res Recognition
            val pass1Raw = recognizeSingleBitmap(recognizer, deskewedBase, rotationDeg = 0, sourceTag = "HD OCR")
            val pass1Lines = projectToSource(pass1Raw)
            val m1 = OcrImageEnhancer.evaluateOcrPass(pass1Lines)

            // Pass 2 (Thresholded / Binarized): Always run when binarization produced a mask and
            // confidence isn't near-perfect or Deep HD is requested so crisp B&W glyphs compete directly
            val binarizedLines = if (binarizedBitmap != null && (scanMode == OcrScanMode.DEEP_HD || m1.avgConfidence < 0.94f || m1.alnumCharCount < 50)) {
                passCount++
                projectToSource(
                    recognizeSingleBitmap(recognizer, binarizedBitmap, rotationDeg = 0, sourceTag = "Binarized OCR")
                )
            } else {
                emptyList()
            }

            val baseFused = OcrImageEnhancer.fuseOcrCandidateLines(pass1Lines + binarizedLines)
            val mBase = OcrImageEnhancer.evaluateOcrPass(baseFused)

            val needsExtendedEnhancement = scanMode == OcrScanMode.DEEP_HD ||
                mBase.alnumCharCount < 35 ||
                mBase.avgConfidence < 0.87f ||
                mBase.garbleRatio > 0.12f ||
                mBase.minRelativeLineHeight < 0.016f

            if (!needsExtendedEnhancement) {
                return PipelineExecutionResult(
                    lines = baseFused,
                    tier = if (deskewTransform != null || binarizedLines.isNotEmpty()) OcrEngineTier.MLKIT_ENHANCED_TILED else OcrEngineTier.MLKIT_HD,
                    enhancementApplied = deskewTransform != null || binarizedLines.isNotEmpty(),
                    tilePassesRun = passCount,
                    deskewAngleDeg = deskewTransform?.correctionAngleDeg ?: 0f,
                    binarizationApplied = binarizedLines.isNotEmpty()
                )
            }

            // Pass 3: Illumination-Flattened + Contrast-Stretched + Unsharp-Masked Pass
            enhancedBitmap = OcrImageEnhancer.enhanceDocumentBitmap(deskewedBase, highContrastBinarize = false)
            val pass3Lines = if (enhancedBitmap != null) {
                passCount++
                projectToSource(
                    recognizeSingleBitmap(recognizer, enhancedBitmap, rotationDeg = 0, sourceTag = "Enhanced OCR")
                )
            } else {
                emptyList()
            }

            val combinedBase = OcrImageEnhancer.fuseOcrCandidateLines(baseFused + pass3Lines)
            val mEnhanced = OcrImageEnhancer.evaluateOcrPass(combinedBase)

            // Pass 4: Overlapping High-Resolution Strip Tiling on small typography & dense layouts
            val shouldRunTiled = scanMode == OcrScanMode.DEEP_HD ||
                mEnhanced.avgConfidence < 0.85f ||
                mEnhanced.minRelativeLineHeight < 0.022f ||
                (max(deskewedBase.width, deskewedBase.height) >= 1450 && mEnhanced.alnumCharCount < 180)

            val tiledCandidates = mutableListOf<OcrCandidateLine>()
            val tileSource = enhancedBitmap ?: binarizedBitmap ?: deskewedBase
            if (shouldRunTiled) {
                val tiles = OcrImageEnhancer.createOverlappingBandTiles(
                    width = tileSource.width,
                    height = tileSource.height,
                    denseMode = scanMode == OcrScanMode.DEEP_HD || mEnhanced.minRelativeLineHeight < 0.016f
                )
                for (tile in tiles) {
                    val tileBmp = OcrImageEnhancer.cropBitmapToTile(tileSource, tile) ?: continue
                    try {
                        passCount++
                        val rawTileLines = recognizeSingleBitmap(
                            recognizer = recognizer,
                            bitmap = tileBmp,
                            rotationDeg = 0,
                            sourceTag = "HD Tiled"
                        )
                        val mappedTileLines = rawTileLines.map { tl ->
                            val touchesInternal =
                                (tile.touchesInternalTopCut && tl.nTop < 0.03f) ||
                                (tile.touchesInternalBottomCut && tl.nBottom > 0.97f) ||
                                (tile.touchesInternalLeftCut && tl.nLeft < 0.03f) ||
                                (tile.touchesInternalRightCut && tl.nRight > 0.97f)
                            tl.copy(
                                nLeft = (tile.leftFrac + tl.nLeft * tile.widthFrac).coerceIn(0f, 1f),
                                nTop = (tile.topFrac + tl.nTop * tile.heightFrac).coerceIn(0f, 1f),
                                nRight = (tile.leftFrac + tl.nRight * tile.widthFrac).coerceIn(0f, 1f),
                                nBottom = (tile.topFrac + tl.nBottom * tile.heightFrac).coerceIn(0f, 1f),
                                clippedOnInternalEdge = touchesInternal
                            )
                        }
                        tiledCandidates.addAll(projectToSource(mappedTileLines))
                    } finally {
                        if (tileBmp !== tileSource && !tileBmp.isRecycled) {
                            try { tileBmp.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfOcrAndEditHelper", "Ignored Throwable", ignoredEx) }
                        }
                    }
                }
            }

            val bestUpright = OcrImageEnhancer.fuseOcrCandidateLines(
                combinedBase + tiledCandidates
            )
            val mBest = OcrImageEnhancer.evaluateOcrPass(bestUpright)

            // Pass 5: Auto-Orientation Recovery (90/270/180 deg) if sideways camera scan
            if (mBest.alnumCharCount < 10 || (mBest.lineCount <= 2 && mBest.avgConfidence < 0.56f)) {
                val rotSource = binarizedBitmap ?: enhancedBitmap ?: deskewedBase
                var bestRotDeg = 0
                var bestRotScore = mBest.alnumCharCount * mBest.avgConfidence.coerceAtLeast(0.2f)
                var bestRotLines = bestUpright

                for (rot in intArrayOf(90, 270, 180)) {
                    passCount++
                    val rotatedLines = recognizeSingleBitmap(
                        recognizer = recognizer,
                        bitmap = rotSource,
                        rotationDeg = rot,
                        sourceTag = "OCR ${rot}°"
                    )
                    val rm = OcrImageEnhancer.evaluateOcrPass(rotatedLines)
                    val rotScore = rm.alnumCharCount * rm.avgConfidence.coerceAtLeast(0.2f)
                    if (rm.alnumCharCount >= 12 && rotScore > bestRotScore * 1.35f) {
                        bestRotScore = rotScore
                        bestRotDeg = rot
                        val unrotated = rotatedLines.map { cl ->
                            val restored = OcrImageEnhancer.inverseRotateNormalizedBox(
                                left = cl.nLeft,
                                top = cl.nTop,
                                right = cl.nRight,
                                bottom = cl.nBottom,
                                appliedRotationDegrees = rot
                            )
                            cl.copy(
                                nLeft = restored.left,
                                nTop = restored.top,
                                nRight = restored.right,
                                nBottom = restored.bottom,
                                rotationDegrees = com.example.model.normalizeRotationDegrees(-rot)
                            )
                        }
                        bestRotLines = projectToSource(unrotated)
                    }
                }
                if (bestRotDeg != 0) {
                    return PipelineExecutionResult(
                        lines = OcrImageEnhancer.sortReadingOrder(bestRotLines),
                        tier = OcrEngineTier.MLKIT_ROTATION_RECOVERED,
                        recoveredRotationDeg = bestRotDeg,
                        enhancementApplied = true,
                        tilePassesRun = passCount,
                        deskewAngleDeg = deskewTransform?.correctionAngleDeg ?: 0f,
                        binarizationApplied = preprocessed.binarizationApplied
                    )
                }
            }

            val tier = if (tiledCandidates.isNotEmpty() || enhancedBitmap != null || preprocessed.binarizationApplied || deskewTransform != null) {
                OcrEngineTier.MLKIT_ENHANCED_TILED
            } else {
                OcrEngineTier.MLKIT_HD
            }

            return PipelineExecutionResult(
                lines = bestUpright,
                tier = tier,
                recoveredRotationDeg = 0,
                enhancementApplied = enhancedBitmap != null || preprocessed.binarizationApplied || deskewTransform != null,
                tilePassesRun = passCount,
                deskewAngleDeg = deskewTransform?.correctionAngleDeg ?: 0f,
                binarizationApplied = preprocessed.binarizationApplied
            )
        } finally {
            try { recognizer.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfOcrAndEditHelper", "Ignored Throwable", ignoredEx) }
            if (enhancedBitmap != null && enhancedBitmap !== safeBitmap && enhancedBitmap !== deskewedBase && !enhancedBitmap.isRecycled) {
                try { enhancedBitmap.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfOcrAndEditHelper", "Ignored Throwable", ignoredEx) }
            }
            if (preprocessed.binarizedBitmap != null && preprocessed.binarizedBitmap !== safeBitmap && !preprocessed.binarizedBitmap.isRecycled) {
                try { preprocessed.binarizedBitmap.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfOcrAndEditHelper", "Ignored Throwable", ignoredEx) }
            }
            if (preprocessed.deskewedBitmap != null && preprocessed.deskewedBitmap !== safeBitmap && !preprocessed.deskewedBitmap.isRecycled) {
                try { preprocessed.deskewedBitmap.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfOcrAndEditHelper", "Ignored Throwable", ignoredEx) }
            }
        }
    }

    private suspend fun recognizeSingleBitmap(
        recognizer: com.google.mlkit.vision.text.TextRecognizer,
        bitmap: Bitmap,
        rotationDeg: Int,
        sourceTag: String
    ): List<OcrCandidateLine> {
        return try {
            val image = InputImage.fromBitmap(bitmap, rotationDeg)
            val visionText: Text? = withTimeoutOrNull(14_000L) {
                suspendCancellableCoroutine { cont ->
                    recognizer.process(image)
                        .addOnSuccessListener { text: Text ->
                            if (cont.isActive) cont.resume(text)
                        }
                        .addOnFailureListener { exc ->
                            AppLogger.w("PdfOcrAndEditHelper", "ML Kit OCR failure", exc)
                            if (cont.isActive) cont.resume(null)
                        }
                        .addOnCanceledListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }
            }
            if (visionText == null) return emptyList()

            val rotNormalized = ((rotationDeg % 360) + 360) % 360
            val rotatedSpaceW = (if (rotNormalized == 90 || rotNormalized == 270) bitmap.height else bitmap.width)
                .toFloat().coerceAtLeast(1f)
            val rotatedSpaceH = (if (rotNormalized == 90 || rotNormalized == 270) bitmap.width else bitmap.height)
                .toFloat().coerceAtLeast(1f)

            val out = mutableListOf<OcrCandidateLine>()
            for (block in visionText.textBlocks) {
                for (line in block.lines) {
                    val lineText = line.text.trim()
                    if (lineText.isEmpty()) continue
                    val box = line.boundingBox ?: continue
                    val nLeft = (box.left / rotatedSpaceW).coerceIn(0f, 1f)
                    val nTop = (box.top / rotatedSpaceH).coerceIn(0f, 1f)
                    val nRight = (box.right / rotatedSpaceW).coerceIn(0f, 1f)
                    val nBottom = (box.bottom / rotatedSpaceH).coerceIn(0f, 1f)
                    if (nRight <= nLeft || nBottom <= nTop) continue

                    val lineConfidence = extractLineConfidence(line)
                    out.add(
                        OcrCandidateLine(
                            text = lineText,
                            nLeft = nLeft,
                            nTop = nTop,
                            nRight = nRight,
                            nBottom = nBottom,
                            confidence = lineConfidence,
                            sourceTag = sourceTag
                        )
                    )
                }
            }
            out
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLogger.w("PdfOcrAndEditHelper", "OCR text extraction error", t)
            emptyList()
        }
    }

    private fun extractLineConfidence(line: Text.Line): Float {
        val elemConfs = line.elements.mapNotNull { elem ->
            val c = elem.confidence
            if (c.isNaN() || c < 0f) null else c.coerceIn(0f, 1f)
        }
        if (elemConfs.isNotEmpty()) {
            return (elemConfs.sum() / elemConfs.size).coerceIn(0f, 1f)
        }
        val lineConf = line.confidence
        return if (lineConf.isNaN() || lineConf <= 0f) 0.80f else lineConf.coerceIn(0f, 1f)
    }

    private fun extractPdfBoxCandidateLines(page: PageItem): List<OcrCandidateLine> {
        val pdfPath = page.pdfFilePath ?: return emptyList()
        val pdfFile = File(pdfPath)
        if (!pdfFile.exists() || !pdfFile.canRead()) return emptyList()

        return try {
            PDDocument.load(pdfFile).use { document ->
                if (document.numberOfPages <= 0) return emptyList()
                val pageIndex = page.originalPageIndex.coerceIn(0, document.numberOfPages - 1)
                val pdPage = document.getPage(pageIndex)
                val mediaBox = pdPage.mediaBox
                val cropBox = pdPage.cropBox ?: mediaBox
                val pdfRotation = ((pdPage.rotation % 360) + 360) % 360
                val cropW = (if (pdfRotation == 90 || pdfRotation == 270) cropBox.height else cropBox.width).coerceAtLeast(1f)
                val cropH = (if (pdfRotation == 90 || pdfRotation == 270) cropBox.width else cropBox.height).coerceAtLeast(1f)
                // Offset of CropBox inside MediaBox in PDFBox's visually rotated top-down coordinate space
                val (cropOffX, cropOffY) = when (pdfRotation) {
                    90 -> Pair(
                        cropBox.lowerLeftY - mediaBox.lowerLeftY,
                        cropBox.lowerLeftX - mediaBox.lowerLeftX
                    )
                    180 -> Pair(
                        mediaBox.upperRightX - cropBox.upperRightX,
                        cropBox.lowerLeftY - mediaBox.lowerLeftY
                    )
                    270 -> Pair(
                        mediaBox.upperRightY - cropBox.upperRightY,
                        mediaBox.upperRightX - cropBox.upperRightX
                    )
                    else -> Pair(
                        cropBox.lowerLeftX - mediaBox.lowerLeftX,
                        mediaBox.upperRightY - cropBox.upperRightY
                    )
                }
                val userRot = com.example.model.normalizeRotationDegrees(page.rotationDegrees)

                val rawSpans = mutableListOf<RawPdfSpan>()
                val stripper = object : PDFTextStripper() {
                    @Throws(IOException::class)
                    override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                        val cleanText = text?.trim().orEmpty()
                        if (cleanText.isEmpty() || textPositions.isNullOrEmpty()) return

                        // Split chunks if a single PDFTextStripper callback spans a huge column gap
                        val segments = mutableListOf<Pair<StringBuilder, MutableList<TextPosition>>>()
                        var currSb = StringBuilder()
                        var currPos = mutableListOf<TextPosition>()
                        var prevRightX = Float.NaN

                        for (pos in textPositions) {
                            val ch = pos.unicode ?: ""
                            if (!prevRightX.isNaN()) {
                                val gap = pos.xDirAdj - prevRightX
                                val splitThreshold = max(pos.fontSizeInPt * 1.8f, cropW * 0.045f)
                                if (gap > splitThreshold && currPos.isNotEmpty() && currSb.toString().trim().isNotEmpty()) {
                                    segments.add(currSb to currPos)
                                    currSb = StringBuilder()
                                    currPos = mutableListOf()
                                }
                            }
                            currSb.append(ch)
                            currPos.add(pos)
                            prevRightX = pos.xDirAdj + pos.widthDirAdj
                        }
                        if (currPos.isNotEmpty() && currSb.toString().trim().isNotEmpty()) {
                            segments.add(currSb to currPos)
                        }

                        for ((segTextBuilder, segPositions) in segments) {
                            val segText = segTextBuilder.toString().trim()
                            if (segText.isEmpty()) continue
                            var minX = Float.MAX_VALUE
                            var minY = Float.MAX_VALUE
                            var maxX = Float.MIN_VALUE
                            var maxY = Float.MIN_VALUE
                            var fontSizeSum = 0f
                            var isBoldFont = false
                            var isItalicFont = false
                            var isSerifFont = false
                            var firstFontName: String? = null

                            for (pos in segPositions) {
                                val rawFontPt = pos.fontSizeInPt
                                val matrixScaleY = kotlin.math.abs(pos.textMatrix?.scalingFactorY ?: 1f)
                                val glyphBoxPt = if (pos.heightDir > 1.5f) (pos.heightDir / 0.78f) else 0f
                                val resolvedFontPt = when {
                                    rawFontPt in 3.5f..144f -> rawFontPt
                                    pos.fontSize > 0.5f && matrixScaleY > 0.1f && (pos.fontSize * matrixScaleY) in 3.5f..144f ->
                                        pos.fontSize * matrixScaleY
                                    glyphBoxPt >= 3.5f -> glyphBoxPt.coerceIn(3.5f, 144f)
                                    else -> 11f
                                }

                                val x = pos.xDirAdj - cropOffX
                                val hPt = pos.heightDir.coerceAtLeast(resolvedFontPt * 0.78f)
                                val yTop = (pos.yDirAdj - cropOffY) - hPt
                                val xRight = x + pos.widthDirAdj
                                val yBottom = (pos.yDirAdj - cropOffY) + (resolvedFontPt * 0.22f)

                                if (x < minX) minX = x
                                if (yTop < minY) minY = yTop
                                if (xRight > maxX) maxX = xRight
                                if (yBottom > maxY) maxY = yBottom
                                fontSizeSum += resolvedFontPt

                                val fontNameRaw = pos.font?.name.orEmpty()
                                if (firstFontName == null && fontNameRaw.isNotBlank()) {
                                    firstFontName = fontNameRaw
                                }
                                val fn = fontNameRaw.lowercase()
                                if ("bold" in fn || "black" in fn || "heavy" in fn || "semibold" in fn) {
                                    isBoldFont = true
                                }
                                if ("italic" in fn || "oblique" in fn || fn.endsWith("it")) {
                                    isItalicFont = true
                                }
                                if ("times" in fn || "serif" in fn || "garamond" in fn || "georgia" in fn || "palatino" in fn || "cambria" in fn) {
                                    isSerifFont = true
                                }
                            }

                            val remapped = OcrImageEnhancer.remapNormalizedBox(
                                left = (minX / cropW).coerceIn(0f, 1f),
                                top = (minY / cropH).coerceIn(0f, 1f),
                                right = (maxX / cropW).coerceIn(0f, 1f),
                                bottom = (maxY / cropH).coerceIn(0f, 1f),
                                pageRotationDegrees = userRot,
                                cropRect = page.cropRect
                            ) ?: continue

                            val avgFontPt = (fontSizeSum / segPositions.size).coerceIn(4f, 120f)
                            rawSpans.add(
                                RawPdfSpan(
                                    text = segText,
                                    nLeft = remapped.left,
                                    nTop = remapped.top,
                                    nRight = remapped.right,
                                    nBottom = remapped.bottom,
                                    fontSizePt = avgFontPt,
                                    isBold = isBoldFont,
                                    isItalic = isItalicFont,
                                    isSerif = isSerifFont,
                                    fontName = firstFontName,
                                    rotationDegrees = userRot
                                )
                            )
                        }
                    }
                }
                stripper.sortByPosition = true
                stripper.startPage = pageIndex + 1
                stripper.endPage = pageIndex + 1
                stripper.getText(document)

                if (!OcrImageEnhancer.isReadableUnicodeYield(rawSpans)) {
                    return emptyList()
                }
                OcrImageEnhancer.coalescePdfSpans(rawSpans)
            }
        } catch (t: Throwable) {
            AppLogger.w("PdfOcrAndEditHelper", "Vector text extraction error", t)
            emptyList()
        }
    }

    private fun materializeEditableBlocks(
        lines: List<OcrCandidateLine>,
        safeBitmap: Bitmap,
        page: PageItem
    ): List<PdfEditableTextBlock> {
        val bmpW = safeBitmap.width
        val bmpH = safeBitmap.height
        val pageHeightPt = if (page.pdfPageHeightPt > 0 && page.pdfPageWidthPt > 0) {
            val baseH = if (page.rotationDegrees % 180 != 0) page.pdfPageWidthPt.toFloat() else page.pdfPageHeightPt.toFloat()
            baseH * (page.cropRect?.heightFrac ?: 1f)
        } else {
            842f * (page.cropRect?.heightFrac ?: 1f)
        }

        return lines.mapNotNull { line ->
            if (line.nRight <= line.nLeft || line.nBottom <= line.nTop) return@mapNotNull null
            val box = Rect(
                (line.nLeft * bmpW).roundToInt().coerceIn(0, max(0, bmpW - 1)),
                (line.nTop * bmpH).roundToInt().coerceIn(0, max(0, bmpH - 1)),
                (line.nRight * bmpW).roundToInt().coerceIn(1, bmpW),
                (line.nBottom * bmpH).roundToInt().coerceIn(1, bmpH)
            )
            val (bgHex, inkHex) = sampleBoxColors(safeBitmap, box)
            val lineRot = com.example.model.normalizeRotationDegrees(line.rotationDegrees)
            val isSideways = lineRot == 90 || lineRot == 270
            val estimatedPt = if (line.fontSizePt > 0f) {
                line.fontSizePt
            } else {
                val thicknessFrac = if (isSideways) (line.nRight - line.nLeft) else (line.nBottom - line.nTop)
                (thicknessFrac * pageHeightPt * 0.85f).coerceIn(7f, 56f)
            }
            PdfEditableTextBlock(
                id = UUID.randomUUID().toString(),
                text = line.text,
                normalizedLeft = line.nLeft.coerceIn(0f, 1f),
                normalizedTop = line.nTop.coerceIn(0f, 1f),
                normalizedRight = line.nRight.coerceIn(0f, 1f),
                normalizedBottom = line.nBottom.coerceIn(0f, 1f),
                fontSizePt = estimatedPt,
                isBold = line.isBold,
                isItalic = line.isItalic,
                fontName = line.fontName,
                textColorHex = inkHex,
                backgroundColorHex = bgHex,
                isSerif = line.isSerif,
                confidence = line.confidence.coerceIn(0f, 1f),
                sourceTag = line.sourceTag,
                rotationDegrees = lineRot
            )
        }
    }

    /**
     * Upgraded illumination-aware software contrast segmentation fallback for devices
     * where ML Kit native VisionKit JNI libraries are unavailable.
     */
    private fun detectContrastTextLineBlocks(bitmap: Bitmap): List<PdfEditableTextBlock> {
        val enhanced = DocumentImageProcessor.binarizeBitmapNative(bitmap)
            ?: OcrImageEnhancer.enhanceDocumentBitmap(bitmap, highContrastBinarize = true)
            ?: bitmap
        return try {
            val w = enhanced.width
            val h = enhanced.height
            if (w < 32 || h < 32) return emptyList()

            val stepX = (w / 220).coerceAtLeast(1)
            val stepY = (h / 300).coerceAtLeast(1)

            val pixels = IntArray(w * h)
            enhanced.getPixels(pixels, 0, w, 0, 0, w, h)

            val rowInkCounts = IntArray(h)
            val rowMinX = IntArray(h) { w }
            val rowMaxX = IntArray(h) { 0 }

            for (y in 0 until h step stepY) {
                var inkPixels = 0
                var minX = w
                var maxX = 0
                val rowOff = y * w
                for (x in (w / 30) until (w * 29 / 30) step stepX) {
                    val lum = pixels[rowOff + x] and 0xFF
                    if (lum < 175) {
                        inkPixels++
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                    }
                }
                for (fillY in y until min(h, y + stepY)) {
                    rowInkCounts[fillY] = inkPixels
                    rowMinX[fillY] = minX
                    rowMaxX[fillY] = maxX
                }
            }

            val minInkThreshold = ((w / stepX) * 0.025f).roundToInt().coerceAtLeast(2)
            val minLineHeight = (h * 0.008f).roundToInt().coerceAtLeast(5)
            val maxLineHeight = (h * 0.12f).roundToInt().coerceAtLeast(24)

            val blocks = mutableListOf<PdfEditableTextBlock>()
            var lineStart = -1

            for (y in 0..h) {
                val hasInk = y < h && rowInkCounts[y] >= minInkThreshold
                if (hasInk) {
                    if (lineStart == -1) lineStart = y
                } else if (lineStart != -1) {
                    val lineH = y - lineStart
                    if (lineH in minLineHeight..maxLineHeight && blocks.size < 64) {
                        // Split horizontal column segments inside the detected line band
                        val segments = findHorizontalInkSegments(
                            pixels = pixels,
                            w = w,
                            yStart = lineStart,
                            yEnd = y,
                            gapThresholdPx = max((lineH * 2.2f).roundToInt(), w / 28)
                        )
                        for ((segL, segR) in segments) {
                            if (segR - segL < w * 0.04f || blocks.size >= 64) continue
                            val box = Rect(
                                (segL - 4).coerceAtLeast(0),
                                (lineStart - 2).coerceAtLeast(0),
                                (segR + 4).coerceAtMost(w),
                                (y + 2).coerceAtMost(h)
                            )
                            val (bgHex, inkHex) = sampleBoxColors(bitmap, box)
                            val estimatedFontSize = (box.height() * (72f / 150f)).coerceIn(9f, 36f)
                            blocks.add(
                                PdfEditableTextBlock(
                                    id = UUID.randomUUID().toString(),
                                    text = "Detected Line ${blocks.size + 1} (Tap to Edit)",
                                    normalizedLeft = (box.left.toFloat() / w).coerceIn(0f, 0.96f),
                                    normalizedTop = (box.top.toFloat() / h).coerceIn(0f, 0.96f),
                                    normalizedRight = (box.right.toFloat() / w).coerceIn(0.04f, 1f),
                                    normalizedBottom = (box.bottom.toFloat() / h).coerceIn(0.02f, 1f),
                                    fontSizePt = estimatedFontSize,
                                    textColorHex = inkHex,
                                    backgroundColorHex = bgHex,
                                    confidence = 0.45f,
                                    sourceTag = "Layout"
                                )
                            )
                        }
                    }
                    lineStart = -1
                }
            }
            blocks
        } catch (t: Throwable) {
            AppLogger.w("PdfOcrAndEditHelper", "Fallback text extraction error", t)
            emptyList()
        } finally {
            if (enhanced !== bitmap && !enhanced.isRecycled) {
                try { enhanced.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("PdfOcrAndEditHelper", "Ignored Throwable", ignoredEx) }
            }
        }
    }

    private fun findHorizontalInkSegments(
        pixels: IntArray,
        w: Int,
        yStart: Int,
        yEnd: Int,
        gapThresholdPx: Int
    ): List<Pair<Int, Int>> {
        val step = max(1, w / 260)
        val colHasInk = BooleanArray(w)
        val yMidStep = max(1, (yEnd - yStart) / 8)
        for (x in 0 until w step step) {
            var hit = false
            var y = yStart
            while (y < yEnd) {
                if ((pixels[y * w + x] and 0xFF) < 175) {
                    hit = true
                    break
                }
                y += yMidStep
            }
            if (hit) {
                for (dx in x until min(w, x + step)) {
                    colHasInk[dx] = true
                }
            }
        }

        val out = mutableListOf<Pair<Int, Int>>()
        var segStart = -1
        var lastInkX = -1
        for (x in 0 until w) {
            if (colHasInk[x]) {
                if (segStart == -1) segStart = x
                lastInkX = x
            } else if (segStart != -1 && (x - lastInkX) >= gapThresholdPx) {
                out.add(segStart to lastInkX)
                segStart = -1
            }
        }
        if (segStart != -1) {
            out.add(segStart to lastInkX)
        }
        return out
    }

    /**
     * Samples median-bright paper tone around the box perimeter and deepest contrasting ink
     * inside the box so edited replacements match dark-on-light or light-on-dark surfaces cleanly.
     */
    private fun sampleBoxColors(bitmap: Bitmap, box: Rect): Pair<String, String> {
        return try {
            val maxW = bitmap.width - 1
            val maxH = bitmap.height - 1
            if (maxW <= 0 || maxH <= 0) return "#FFFFFF" to "#000000"

            val samplePoints = mutableListOf<Int>()
            val pad = 3
            val x1 = (box.left - pad).coerceIn(0, maxW)
            val x2 = (box.right + pad).coerceIn(0, maxW)
            val y1 = (box.top - pad).coerceIn(0, maxH)
            val y2 = (box.bottom + pad).coerceIn(0, maxH)

            val stepX = ((x2 - x1) / 6).coerceAtLeast(1)
            for (x in x1..x2 step stepX) {
                samplePoints.add(bitmap.getPixel(x, y1))
                samplePoints.add(bitmap.getPixel(x, y2))
            }
            val midY = ((box.top + box.bottom) / 2).coerceIn(0, maxH)
            samplePoints.add(bitmap.getPixel(x1, midY))
            samplePoints.add(bitmap.getPixel(x2, midY))

            // Use median-percentile perimeter color to avoid outlier dark border lines or speckles
            val sortedBg = samplePoints.sortedBy { px ->
                0.299 * android.graphics.Color.red(px) +
                    0.587 * android.graphics.Color.green(px) +
                    0.114 * android.graphics.Color.blue(px)
            }
            val bgPixel = if (sortedBg.isNotEmpty()) {
                sortedBg[(sortedBg.size * 0.72f).toInt().coerceIn(0, sortedBg.lastIndex)]
            } else {
                android.graphics.Color.WHITE
            }

            val bgLuminance = 0.299 * android.graphics.Color.red(bgPixel) +
                0.587 * android.graphics.Color.green(bgPixel) +
                0.114 * android.graphics.Color.blue(bgPixel)

            val innerStepX = (box.width() / 10).coerceAtLeast(1)
            val innerStepY = (box.height() / 5).coerceAtLeast(1)
            var bestInk = if (bgLuminance > 128) android.graphics.Color.rgb(22, 24, 29) else android.graphics.Color.WHITE
            var maxContrast = 0.0
            for (y in box.top.coerceIn(0, maxH)..box.bottom.coerceIn(0, maxH) step innerStepY) {
                for (x in box.left.coerceIn(0, maxW)..box.right.coerceIn(0, maxW) step innerStepX) {
                    val px = bitmap.getPixel(x, y)
                    val lum = 0.299 * android.graphics.Color.red(px) +
                        0.587 * android.graphics.Color.green(px) +
                        0.114 * android.graphics.Color.blue(px)
                    val diff = abs(bgLuminance - lum)
                    if (diff > maxContrast && diff > 40.0) {
                        maxContrast = diff
                        bestInk = px
                    }
                }
            }

            val bgHex = String.format("#%06X", 0xFFFFFF and bgPixel)
            val inkHex = String.format("#%06X", 0xFFFFFF and bestInk)
            bgHex to inkHex
        } catch (_: Exception) {
            "#FFFFFF" to "#111827"
        }
    }
}
