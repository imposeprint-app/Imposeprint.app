package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.PageWeaverDatabase
import com.example.model.CropRect
import com.example.model.DraftItem
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.PaperSize
import com.example.model.RecentItem
import com.example.model.SavedPageDraft
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.model.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CountDownLatch
import kotlin.math.roundToInt
import java.util.UUID

class RecentsDraftsManager(private val context: Context) {

    private val database = PageWeaverDatabase.getInstance(context)
    private val recentsPrefs = context.getSharedPreferences("pageweaver_recents", Context.MODE_PRIVATE)
    private val draftsPrefs = context.getSharedPreferences("pageweaver_drafts", Context.MODE_PRIVATE)
    private val draftsDir by lazy { File(context.filesDir, "drafts_storage").apply { if (!exists()) mkdirs() } }
    private val recentsDir by lazy { File(context.filesDir, "recents_storage").apply { if (!exists()) mkdirs() } }

    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val initialLoadLatch = CountDownLatch(1)
    private val recentsLock = Any()
    private val draftsLock = Any()
    @Volatile
    private var hasRecentsMutation = false
    @Volatile
    private var hasDraftsMutation = false

    private val _recents = MutableStateFlow<List<RecentItem>>(emptyList())
    val recents: StateFlow<List<RecentItem>> = _recents

    private val _drafts = MutableStateFlow<List<DraftItem>>(emptyList())
    val drafts: StateFlow<List<DraftItem>> = _drafts

    init {
        ioScope.launch {
            try {
                loadRecents()
                loadDrafts()
            } finally {
                initialLoadLatch.countDown()
            }
        }
    }

    private fun awaitInitialLoad() {
        try {
            initialLoadLatch.await()
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    suspend fun awaitInitialized() = withContext(Dispatchers.IO) {
        awaitInitialLoad()
    }

    // ==========================================
    // RECENTS
    // ==========================================

    fun loadRecents() {
        try {
            val dbItems = database.getAllRecents()
            if (dbItems.isNotEmpty()) {
                synchronized(recentsLock) {
                    if (!hasRecentsMutation) _recents.value = dbItems
                }
                return
            }
            // One-time migration from legacy SharedPreferences JSON blob into SQLite
            val legacyJson = recentsPrefs.getString("recents_list", null)
            if (!legacyJson.isNullOrBlank() && legacyJson != "[]") {
                val array = JSONArray(legacyJson)
                val list = mutableListOf<RecentItem>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val filePath = obj.optString("filePath")
                    list.add(
                        RecentItem(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            fileName = obj.optString("fileName", "Document.pdf"),
                            filePath = filePath,
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                            divisionMethod = obj.optString("divisionMethod", "Sequential"),
                            pageCount = obj.optInt("pageCount", 1),
                            sheetCount = obj.optInt("sheetCount", 1),
                            fileSizeFormatted = obj.optString("fileSizeFormatted", "1.2 MB")
                        )
                    )
                }
                val sorted = list.sortedByDescending { it.timestamp }
                synchronized(recentsLock) {
                    if (!hasRecentsMutation) {
                        database.replaceAllRecents(sorted)
                        recentsPrefs.edit().remove("recents_list").apply()
                        _recents.value = sorted
                    }
                }
            } else {
                synchronized(recentsLock) {
                    if (!hasRecentsMutation) _recents.value = emptyList()
                }
            }
        } catch (e: Exception) {
            AppLogger.w("RecentsDraftsManager", "Failed to load recents", e)
            synchronized(recentsLock) {
                if (!hasRecentsMutation) _recents.value = emptyList()
            }
        }
    }

    private fun persistRecents(list: List<RecentItem>) {
        synchronized(recentsLock) {
            hasRecentsMutation = true
            _recents.value = list
        }
        scheduleRecentsDbSync()
    }

    private fun updateRecentsAtomically(transform: (List<RecentItem>) -> List<RecentItem>): List<RecentItem> {
        val updated = synchronized(recentsLock) {
            hasRecentsMutation = true
            val next = transform(_recents.value)
            _recents.value = next
            next
        }
        scheduleRecentsDbSync()
        return updated
    }

    private fun scheduleRecentsDbSync() {
        ioScope.launch {
            synchronized(recentsLock) {
                try {
                    database.replaceAllRecents(_recents.value)
                } catch (e: Exception) {
                    AppLogger.w("RecentsDraftsManager", "Failed to save recents", e)
                }
            }
        }
    }

    suspend fun addRecent(
        fileName: String,
        sourceFile: File,
        divisionMethod: String,
        pageCount: Int,
        sheetCount: Int
    ): RecentItem = withContext(Dispatchers.IO) {
        awaitInitialLoad()
        val safeName = PrepressRenderCommons.sanitizeFileName(fileName, fallback = "Exported_Document.pdf")

        val targetFile = File(recentsDir, "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}_${safeName}")
        val tmpFile = File(recentsDir, "${targetFile.name}.tmp")
        var copiedSuccessfully = false
        try {
            sourceFile.copyTo(tmpFile, overwrite = true)
            if (tmpFile.exists() && tmpFile.length() > 0L) {
                copiedSuccessfully = tmpFile.renameTo(targetFile) || run {
                    tmpFile.copyTo(targetFile, overwrite = true)
                    tmpFile.delete()
                    targetFile.exists() && targetFile.length() > 0L
                }
            }
        } catch (_: Throwable) {
            copiedSuccessfully = false
        } finally {
            if (!copiedSuccessfully) {
                try { if (tmpFile.exists()) tmpFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("RecentsDraftsManager", "Ignored Exception", ignoredEx) }
                try { if (targetFile.exists()) targetFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("RecentsDraftsManager", "Ignored Exception", ignoredEx) }
            } else {
                try { if (tmpFile.exists()) tmpFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("RecentsDraftsManager", "Ignored Exception", ignoredEx) }
            }
        }

        val resolvedFile = if (copiedSuccessfully && targetFile.exists() && targetFile.length() > 0L) {
            targetFile
        } else {
            sourceFile
        }
        val sizeBytes = resolvedFile.length()
        val formattedSize = StorageMetrics.formatBytes(sizeBytes)

        val item = RecentItem(
            id = UUID.randomUUID().toString(),
            fileName = safeName,
            filePath = resolvedFile.absolutePath,
            timestamp = System.currentTimeMillis(),
            divisionMethod = divisionMethod,
            pageCount = pageCount,
            sheetCount = sheetCount,
            fileSizeFormatted = formattedSize
        )

        val resolvedCanonical = runCatching { resolvedFile.canonicalPath }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrDefault(resolvedFile.absolutePath)
        val sourceCanonical = runCatching { sourceFile.canonicalPath }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrDefault(sourceFile.absolutePath)
        val filesToDelete = mutableListOf<String>()

        updateRecentsAtomically { current ->
            current.filter { it.fileName == safeName }.forEach { oldItem ->
                filesToDelete.add(oldItem.filePath)
            }
            val allFiltered = (current.filterNot { it.fileName == safeName } + item)
                .sortedByDescending { it.timestamp }
            val kept = allFiltered.take(8).toMutableList()
            allFiltered.drop(8).forEach { droppedItem ->
                filesToDelete.add(droppedItem.filePath)
            }

            // Enforce 35MB storage cap for recents directory
            var totalSize = StorageManager.getDirectorySize(recentsDir)
            val maxTargetBytes = 35 * 1024 * 1024L
            while (totalSize > maxTargetBytes && kept.size > 2) {
                val oldest = kept.removeAt(kept.lastIndex)
                val f = File(oldest.filePath)
                if (f.exists() && f.parentFile == recentsDir) {
                    totalSize -= f.length()
                    filesToDelete.add(oldest.filePath)
                }
            }
            kept
        }

        // Delete superseded and evicted recent files only after the new file and state are safely committed
        filesToDelete.distinct().forEach { path ->
            try {
                val f = File(path)
                val candCanonical = runCatching { f.canonicalPath }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrDefault(f.absolutePath)
                if (f.exists() &&
                    f.parentFile == recentsDir &&
                    candCanonical != resolvedCanonical &&
                    candCanonical != sourceCanonical
                ) {
                    f.delete()
                }
            } catch (e: Exception) {
                AppLogger.d("RecentsDraftsManager", "Failed to delete duplicate recent file", e)
            }
        }

        item
    }

    fun clearAllRecents() {
        val removed = synchronized(recentsLock) {
            val prev = _recents.value
            hasRecentsMutation = true
            _recents.value = emptyList()
            prev
        }
        scheduleRecentsDbSync()
        for (item in removed) {
            try {
                val f = File(item.filePath)
                if (f.exists() && f.parentFile == recentsDir) {
                    f.delete()
                }
            } catch (e: Exception) {
                AppLogger.d("RecentsDraftsManager", "Failed to delete recent file during clearAllRecents", e)
            }
        }
        recentsDir.listFiles()?.forEach {
            try { it.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("RecentsDraftsManager", "Ignored Exception", ignoredEx) }
        }
    }

    fun purgeOrphanedRecents() {
        val validPaths = _recents.value.map { it.filePath }.toSet()
        val files = recentsDir.listFiles() ?: return
        for (f in files) {
            if (f.isFile && !validPaths.contains(f.absolutePath)) {
                try { f.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("RecentsDraftsManager", "Ignored Exception", ignoredEx) }
            }
        }
    }

    fun removeRecent(id: String) {
        var removedItem: RecentItem? = null
        updateRecentsAtomically { current ->
            val index = current.indexOfFirst { it.id == id }
            if (index == -1) return@updateRecentsAtomically current
            val mutable = current.toMutableList()
            removedItem = mutable.removeAt(index)
            mutable
        }
        removedItem?.let { item ->
            try {
                val f = File(item.filePath)
                if (f.exists() && f.parentFile == recentsDir) {
                    f.delete()
                }
            } catch (e: Exception) {
                AppLogger.d("RecentsDraftsManager", "Failed to delete removed recent file", e)
            }
        }
    }

    fun renameRecent(id: String, newName: String) {
        updateRecentsAtomically { current ->
            current.map { item ->
                if (item.id == id) {
                    val existingExt = item.fileName.substringAfterLast('.', "pdf")
                        .lowercase(Locale.US)
                        .ifBlank { "pdf" }
                    val sanitizedInput = PrepressRenderCommons.sanitizeFileName(newName, fallback = "")
                    val strippedNew = com.example.model.ExportFormat.stripKnownExtension(sanitizedInput)
                        .trim()
                        .ifBlank { "Document" }
                    val hasKnownExtension = !strippedNew.equals(sanitizedInput, ignoreCase = true)
                    val cleanName = if (hasKnownExtension) sanitizedInput else "$strippedNew.$existingExt"
                    item.copy(fileName = cleanName)
                } else item
            }
        }
    }

    fun openRecentFile(context: Context, item: RecentItem): Boolean {
        val file = File(item.filePath)
        if (!file.exists()) return false
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val mimeType = com.example.model.ExportFormat.getMimeTypeForFileName(item.fileName.ifBlank { file.name })
            val activity = AndroidCompatUtils.findActivity(context)?.takeUnless { it.isFinishing || it.isDestroyed }
            val launcherContext = activity ?: context.applicationContext
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                clipData = android.content.ClipData.newRawUri(item.fileName.ifBlank { file.name }, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (activity == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, LocaleHelper.translate("Open File")).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (activity == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launcherContext.startActivity(chooser)
            true
        } catch (_: Exception) {
            PdfPrintHelper.shareOrViewPdfFile(context, file, item.fileName.ifBlank { file.name })
        }
    }

    fun shareRecentFile(context: Context, item: RecentItem) {
        try {
            val file = File(item.filePath)
            if (file.exists()) {
                PdfPrintHelper.sharePdfFile(context, file, item.fileName)
            }
        } catch (e: Exception) {
            AppLogger.w("RecentsDraftsManager", "Failed to share recent file ${item.fileName}", e)
        }
    }

    fun printRecentFile(context: Context, item: RecentItem): Boolean {
        return try {
            val file = File(item.filePath)
            if (!file.exists()) return false
            val isPdf = file.name.endsWith(".pdf", ignoreCase = true) ||
                item.fileName.endsWith(".pdf", ignoreCase = true)
            if (isPdf) {
                PdfPrintHelper.printPdfFile(
                    context = context,
                    file = file,
                    jobName = com.example.model.ExportFormat.stripKnownExtension(item.fileName),
                    paperSize = com.example.model.PaperSize.A4,
                    orientation = com.example.model.SheetOrientation.AUTO
                )
            } else {
                PdfPrintHelper.shareOrViewPdfFile(context, file, "Print ${item.fileName}")
            }
        } catch (_: Exception) {
            false
        }
    }

    // ==========================================
    // DRAFTS
    // ==========================================

    fun loadDrafts() {
        try {
            val dbDrafts = database.getAllDrafts(::parseConfigFromJson)
            if (dbDrafts.isNotEmpty()) {
                synchronized(draftsLock) {
                    if (!hasDraftsMutation) _drafts.value = dbDrafts
                }
                return
            }
            // One-time migration from legacy SharedPreferences JSON blob into SQLite
            val legacyJson = draftsPrefs.getString("drafts_list", null)
            if (!legacyJson.isNullOrBlank() && legacyJson != "[]") {
                val array = JSONArray(legacyJson)
                val list = mutableListOf<DraftItem>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val id = obj.optString("id")
                    val title = obj.optString("title", "Untitled Draft")
                    val lastModified = obj.optLong("lastModified", System.currentTimeMillis())
                    val pageCount = obj.optInt("pageCount", 0)
                    val sheetCount = obj.optInt("sheetCount", 0)
                    val divisionMethod = obj.optString("divisionMethod", "1-in-1")
                    val thumbName = if (obj.has("thumbnailFileName") && !obj.isNull("thumbnailFileName")) obj.getString("thumbnailFileName") else null

                    val configObj = obj.optJSONObject("config")
                    val config = parseConfigFromJson(configObj)

                    val pagesArray = obj.optJSONArray("pages") ?: JSONArray()
                    val pagesList = mutableListOf<SavedPageDraft>()
                    for (p in 0 until pagesArray.length()) {
                        val pObj = pagesArray.getJSONObject(p)
                        val cropObj = pObj.optJSONObject("cropRect")
                        val cropRect = if (cropObj != null) {
                            val cL = UserPreferencesManager.sanitizeFiniteFloat(cropObj.optDouble("left", 0.0), 0f, 0f, 1f)
                            val cT = UserPreferencesManager.sanitizeFiniteFloat(cropObj.optDouble("top", 0.0), 0f, 0f, 1f)
                            val cR = UserPreferencesManager.sanitizeFiniteFloat(cropObj.optDouble("right", 1.0), 1f, cL, 1f)
                            val cB = UserPreferencesManager.sanitizeFiniteFloat(cropObj.optDouble("bottom", 1.0), 1f, cT, 1f)
                            CropRect(left = cL, top = cT, right = cR, bottom = cB)
                        } else null

                        val pdfPath = if (pObj.has("pdfFilePath") && !pObj.isNull("pdfFilePath")) {
                            pObj.optString("pdfFilePath").takeIf { it.isNotBlank() }
                        } else null
                        val editsArray = pObj.optJSONArray("textEdits")
                        val textEdits = mutableListOf<com.example.model.PdfEditableTextBlock>()
                        if (editsArray != null) {
                            for (eIdx in 0 until editsArray.length()) {
                                val eObj = editsArray.getJSONObject(eIdx)
                                val eL = UserPreferencesManager.sanitizeFiniteFloat(eObj.optDouble("normalizedLeft", 0.0), 0f, 0f, 1f)
                                val eT = UserPreferencesManager.sanitizeFiniteFloat(eObj.optDouble("normalizedTop", 0.0), 0f, 0f, 1f)
                                val eR = UserPreferencesManager.sanitizeFiniteFloat(eObj.optDouble("normalizedRight", 1.0), 1f, eL, 1f)
                                val eB = UserPreferencesManager.sanitizeFiniteFloat(eObj.optDouble("normalizedBottom", 1.0), 1f, eT, 1f)
                                textEdits.add(
                                    com.example.model.PdfEditableTextBlock(
                                        id = eObj.optString("id", UUID.randomUUID().toString()),
                                        text = eObj.optString("text", ""),
                                        normalizedLeft = eL,
                                        normalizedTop = eT,
                                        normalizedRight = eR,
                                        normalizedBottom = eB,
                                        fontSizePt = UserPreferencesManager.sanitizeFiniteFloat(eObj.optDouble("fontSizePt", 12.0), 12f, 4f, 144f),
                                        isBold = eObj.optBoolean("isBold", false),
                                        isItalic = eObj.optBoolean("isItalic", false),
                                        fontName = if (eObj.has("fontName") && !eObj.isNull("fontName")) eObj.optString("fontName") else null,
                                        textColorHex = eObj.optString("textColorHex", "#000000"),
                                        backgroundColorHex = eObj.optString("backgroundColorHex", "#FFFFFF"),
                                        isSerif = eObj.optBoolean("isSerif", false),
                                        confidence = UserPreferencesManager.sanitizeFiniteFloat(eObj.optDouble("confidence", 1.0), 1f, 0f, 1f),
                                        sourceTag = eObj.optString("sourceTag", "OCR"),
                                        rotationDegrees = com.example.model.normalizeRotationDegrees(eObj.optInt("rotationDegrees", 0))
                                    )
                                )
                            }
                        }

                        pagesList.add(
                            SavedPageDraft(
                                id = pObj.optString("id", UUID.randomUUID().toString()),
                                sourceName = pObj.optString("sourceName", "Page"),
                                originalPageIndex = pObj.optInt("originalPageIndex", p),
                                imageFileName = pObj.optString("imageFileName", ""),
                                rotationDegrees = pObj.optInt("rotationDegrees", 0),
                                isBlank = pObj.optBoolean("isBlank", false),
                                cropRect = cropRect,
                                pdfFilePath = pdfPath,
                                pdfPageWidthPt = pObj.optInt("pdfPageWidthPt", 595),
                                pdfPageHeightPt = pObj.optInt("pdfPageHeightPt", 842),
                                textEdits = textEdits
                            )
                        )
                    }

                    list.add(
                        DraftItem(
                            id = id,
                            title = title,
                            lastModified = lastModified,
                            pageCount = pageCount,
                            sheetCount = sheetCount,
                            divisionMethod = divisionMethod,
                            config = config,
                            pages = pagesList,
                            thumbnailFileName = thumbName
                        )
                    )
                }
                val sorted = list.sortedByDescending { it.lastModified }
                synchronized(draftsLock) {
                    if (!hasDraftsMutation) {
                        database.replaceAllDrafts(sorted, ::serializeConfigToJson)
                        draftsPrefs.edit().remove("drafts_list").apply()
                        _drafts.value = sorted
                    }
                }
            } else {
                synchronized(draftsLock) {
                    if (!hasDraftsMutation) _drafts.value = emptyList()
                }
            }
        } catch (e: Exception) {
            AppLogger.w("RecentsDraftsManager", "Failed to load drafts", e)
            synchronized(draftsLock) {
                if (!hasDraftsMutation) _drafts.value = emptyList()
            }
        }
    }

    private fun persistDrafts(list: List<DraftItem>) {
        synchronized(draftsLock) {
            hasDraftsMutation = true
            _drafts.value = list
        }
        scheduleDraftsDbSync()
    }

    private fun updateDraftsAtomically(transform: (List<DraftItem>) -> List<DraftItem>): List<DraftItem> {
        val updated = synchronized(draftsLock) {
            hasDraftsMutation = true
            val next = transform(_drafts.value)
            _drafts.value = next
            next
        }
        scheduleDraftsDbSync()
        return updated
    }

    private fun scheduleDraftsDbSync() {
        ioScope.launch {
            synchronized(draftsLock) {
                try {
                    database.replaceAllDrafts(_drafts.value, ::serializeConfigToJson)
                } catch (e: Exception) {
                    AppLogger.w("RecentsDraftsManager", "Failed to save drafts", e)
                }
            }
        }
    }

    suspend fun saveDraft(
        existingDraftId: String?,
        title: String,
        pages: List<PageItem>,
        config: SheetConfig,
        sheetCount: Int
    ): DraftItem = withContext(Dispatchers.IO) {
        awaitInitialLoad()
        val draftId = existingDraftId ?: UUID.randomUUID().toString()
        val draftFolder = File(draftsDir, draftId).apply { if (!exists()) mkdirs() }

        val savedPages = mutableListOf<SavedPageDraft>()
        var thumbFileName: String? = null

        val copiedSourcePdfs = HashMap<String, String>()
        val validDraftFiles = HashSet<String>()

        pages.forEachIndexed { index, item ->
            val imgFileName = "page_${index}_${item.id}.jpg"
            val file = File(draftFolder, imgFileName)
            validDraftFiles.add(imgFileName)

            val shouldWriteImage = !file.exists() || item.pdfFilePath.isNullOrBlank() || item.textEdits.isNotEmpty()
            val exportBmp = item.exportBaseBitmap
            if (shouldWriteImage && !item.isBlank && !exportBmp.isRecycled) {
                val tmpFile = File(draftFolder, "$imgFileName.tmp")
                var scaled: Bitmap? = null
                try {
                    // Preserve full high-resolution workspace buffer for image-only pages without a backing vector PDF
                    val isImageOnly = item.pdfFilePath.isNullOrBlank()
                    val maxAllowedDim = if (isImageOnly) {
                        com.example.model.ExportOptions.PDF_HIGH_RES_MAX_LONG_EDGE_PX
                    } else {
                        2000
                    }
                    val jpegQ = if (isImageOnly) 98 else 90
                    val maxDim = maxOf(exportBmp.width, exportBmp.height)
                    val scaleFactor = if (maxDim > maxAllowedDim) maxAllowedDim.toFloat() / maxDim else 1f
                    scaled = if (scaleFactor < 1f) {
                        val targetW = (exportBmp.width * scaleFactor).roundToInt().coerceAtLeast(1)
                        val targetH = (exportBmp.height * scaleFactor).roundToInt().coerceAtLeast(1)
                        Bitmap.createScaledBitmap(exportBmp, targetW, targetH, true)
                    } else exportBmp

                    FileOutputStream(tmpFile).use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, jpegQ, out)
                    }
                    if (!tmpFile.renameTo(file)) {
                        tmpFile.copyTo(file, overwrite = true)
                        tmpFile.delete()
                    }
                } catch (_: Throwable) {
                    try { if (tmpFile.exists()) tmpFile.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("RecentsDraftsManager", "Ignored Exception", ignoredEx) }
                } finally {
                    if (scaled != null && scaled !== exportBmp && !scaled.isRecycled) {
                        try { scaled.recycle() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("RecentsDraftsManager", "Ignored Exception", ignoredEx) }
                    }
                }
            }

            // Copy backing vector PDF into the draft folder once per unique source so cache cleanup never causes blur
            var persistentPdfPath: String? = null
            val rawPdfPath = item.pdfFilePath
            if (!rawPdfPath.isNullOrBlank()) {
                val cachedTarget = copiedSourcePdfs[rawPdfPath]
                if (cachedTarget != null) {
                    persistentPdfPath = cachedTarget
                    validDraftFiles.add(File(cachedTarget).name)
                } else {
                    val srcFile = File(rawPdfPath)
                    if (srcFile.exists() && srcFile.length() > 0L) {
                        if (srcFile.parentFile == draftFolder) {
                            persistentPdfPath = srcFile.absolutePath
                            copiedSourcePdfs[rawPdfPath] = persistentPdfPath
                            validDraftFiles.add(srcFile.name)
                        } else {
                            val pdfName = "source_${copiedSourcePdfs.size}_${PrepressRenderCommons.sanitizePathSegment(srcFile.name)}"
                            val destPdf = File(draftFolder, pdfName)
                            try {
                                if (!destPdf.exists() || destPdf.length() != srcFile.length()) {
                                    srcFile.copyTo(destPdf, overwrite = true)
                                }
                                persistentPdfPath = destPdf.absolutePath
                                copiedSourcePdfs[rawPdfPath] = persistentPdfPath
                                validDraftFiles.add(pdfName)
                            } catch (_: Exception) {
                                persistentPdfPath = rawPdfPath
                            }
                        }
                    }
                }
            }

            if (thumbFileName == null && !item.isBlank) {
                thumbFileName = imgFileName
            }

            savedPages.add(
                SavedPageDraft(
                    id = item.id,
                    sourceName = item.sourceName,
                    originalPageIndex = item.originalPageIndex,
                    imageFileName = imgFileName,
                    rotationDegrees = item.rotationDegrees,
                    isBlank = item.isBlank,
                    cropRect = item.cropRect,
                    pdfFilePath = persistentPdfPath,
                    pdfPageWidthPt = item.pdfPageWidthPt,
                    pdfPageHeightPt = item.pdfPageHeightPt,
                    textEdits = item.textEdits,
                    speakerNotes = item.speakerNotes,
                    comments = item.comments
                )
            )
        }

        // Purge any orphan files inside this draft folder (e.g. from removed or reordered pages)
        draftFolder.listFiles()?.forEach { f ->
            if (f.isFile && !validDraftFiles.contains(f.name)) {
                try { f.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("RecentsDraftsManager", "Ignored Exception", ignoredEx) }
            }
        }

        val divisionMethod = "${config.layoutMode.label} ${config.impositionOrder.label}"

        val newDraft = DraftItem(
            id = draftId,
            title = title.ifBlank { "Draft ${SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date())}" },
            lastModified = System.currentTimeMillis(),
            pageCount = pages.size,
            sheetCount = sheetCount,
            divisionMethod = divisionMethod,
            config = config,
            pages = savedPages,
            thumbnailFileName = thumbFileName
        )

        updateDraftsAtomically { existing ->
            val current = existing.toMutableList()
            val index = current.indexOfFirst { it.id == draftId }
            if (index != -1) {
                current[index] = newDraft
            } else {
                current.add(0, newDraft)
            }
            current.sortedByDescending { it.lastModified }
        }
        newDraft
    }

    suspend fun restoreDraftPages(draft: DraftItem): List<PageItem> = withContext(Dispatchers.IO) {
        val draftFolder = File(draftsDir, draft.id)
        val result = mutableListOf<PageItem>()

        draft.pages.forEach { saved ->
            if (saved.isBlank) {
                result.add(
                    PdfRendererHelper.createBlankPage().copy(
                        id = saved.id,
                        rotationDegrees = saved.rotationDegrees,
                        cropRect = saved.cropRect,
                        speakerNotes = saved.speakerNotes,
                        comments = saved.comments
                    )
                )
            } else {
                val validPdfPath = saved.pdfFilePath?.takeIf { path ->
                    val f = File(path)
                    f.exists() && f.length() > 0L
                }

                val savedImgFile = File(draftFolder, saved.imageFileName)
                val savedSourceImagePath = if (validPdfPath == null && savedImgFile.exists() && savedImgFile.length() > 0L) {
                    savedImgFile.absolutePath
                } else {
                    null
                }

                // Prefer crisp vector re-render from saved backing PDF when available, falling back to saved draft image
                val bmp = (if (validPdfPath != null) {
                    PdfRendererHelper.renderPageWithPdfRenderer(
                        pdfFile = File(validPdfPath),
                        pageIndex = saved.originalPageIndex,
                        densityMultiplier = if (draft.pages.size > 16) 1.5f else 2.0f,
                        rotationDegrees = 0
                    )?.first
                } else null) ?: run {
                    if (savedImgFile.exists()) {
                        try {
                            BitmapFactory.decodeFile(savedImgFile.absolutePath)
                        } catch (_: Throwable) {
                            null
                        }
                    } else null
                }

                val decodedBmp = bmp ?: PdfRendererHelper.createBlankPage().bitmap
                var previewBmp = decodedBmp
                var highResBmp: Bitmap? = null

                if (validPdfPath == null && !decodedBmp.isRecycled &&
                    maxOf(decodedBmp.width, decodedBmp.height) > WorkspaceBitmapBufferResolver.DEFAULT_PREVIEW_MAX_EDGE_PX
                ) {
                    val (previewW, previewH) = WorkspaceBitmapBufferResolver.computePreviewTextureDimensions(
                        srcWidth = decodedBmp.width,
                        srcHeight = decodedBmp.height
                    )
                    val scaledPreview = runCatching {
                        Bitmap.createScaledBitmap(decodedBmp, previewW, previewH, true)
                    }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrNull()
                    if (scaledPreview != null && scaledPreview !== decodedBmp && !scaledPreview.isRecycled) {
                        previewBmp = scaledPreview
                        val runtime = Runtime.getRuntime()
                        val freeHeap = runtime.maxMemory() - (runtime.totalMemory() - runtime.freeMemory())
                        val estimatedBytes = decodedBmp.width.toLong() * decodedBmp.height.toLong() * 4L
                        if (freeHeap > estimatedBytes * 3L + 32L * 1024L * 1024L) {
                            highResBmp = decodedBmp
                        } else if (savedSourceImagePath != null) {
                            try { decodedBmp.recycle() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("RecentsDraftsManager", "Ignored Throwable", ignoredEx) }
                        } else {
                            highResBmp = decodedBmp
                        }
                    }
                }

                var croppedBmp: Bitmap? = null
                if (saved.cropRect != null && !saved.cropRect.isFull) {
                    val oriented = if (saved.rotationDegrees != 0) {
                        PdfRendererHelper.rotateBitmap(previewBmp, saved.rotationDegrees)
                    } else previewBmp
                    croppedBmp = PdfRendererHelper.cropBitmap(oriented, saved.cropRect)
                    if (oriented !== previewBmp && oriented !== croppedBmp && !oriented.isRecycled) {
                        oriented.recycle()
                    }
                }

                result.add(
                    PageItem(
                        id = saved.id,
                        sourceName = saved.sourceName,
                        originalPageIndex = saved.originalPageIndex,
                        bitmap = previewBmp,
                        rotationDegrees = saved.rotationDegrees,
                        isBlank = false,
                        cropRect = saved.cropRect,
                        croppedBitmap = croppedBmp,
                        pdfFilePath = validPdfPath,
                        pdfPageWidthPt = saved.pdfPageWidthPt,
                        pdfPageHeightPt = saved.pdfPageHeightPt,
                        textEdits = saved.textEdits,
                        highResBitmap = highResBmp,
                        sourceImagePath = savedSourceImagePath,
                        speakerNotes = saved.speakerNotes,
                        comments = saved.comments
                    )
                )
            }
        }
        result
    }

    fun getDraftThumbnailFile(draft: DraftItem): File? {
        val thumbName = draft.thumbnailFileName ?: return null
        val file = File(File(draftsDir, draft.id), thumbName)
        return if (file.exists()) file else null
    }

    fun deleteDraft(id: String) {
        var didRemove = false
        updateDraftsAtomically { existing ->
            val index = existing.indexOfFirst { it.id == id }
            if (index == -1) return@updateDraftsAtomically existing
            didRemove = true
            existing.toMutableList().apply { removeAt(index) }
        }
        if (didRemove) {
            try {
                val folder = File(draftsDir, id)
                if (folder.exists()) {
                    folder.deleteRecursively()
                }
            } catch (e: Exception) {
                AppLogger.d("RecentsDraftsManager", "Failed to delete draft folder $id", e)
            }
        }
    }

    fun clearAllDrafts() {
        val removed = synchronized(draftsLock) {
            val prev = _drafts.value
            hasDraftsMutation = true
            _drafts.value = emptyList()
            prev
        }
        scheduleDraftsDbSync()
        for (draft in removed) {
            try {
                val folder = File(draftsDir, draft.id)
                if (folder.exists()) {
                    folder.deleteRecursively()
                }
            } catch (e: Exception) {
                AppLogger.d("RecentsDraftsManager", "Failed to delete draft folder ${draft.id}", e)
            }
        }
        draftsDir.listFiles()?.forEach {
            try { it.deleteRecursively() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("RecentsDraftsManager", "Ignored Exception", ignoredEx) }
        }
    }

    fun purgeOrphanedDrafts() {
        val activeIds = _drafts.value.map { it.id }.toSet()
        val folders = draftsDir.listFiles() ?: return
        for (folder in folders) {
            if (folder.isDirectory && !activeIds.contains(folder.name)) {
                try { folder.deleteRecursively() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("RecentsDraftsManager", "Ignored Exception", ignoredEx) }
            }
        }
    }

    fun renameDraft(id: String, newTitle: String) {
        val clean = newTitle.trim().ifBlank { "Untitled Draft" }
        updateDraftsAtomically { current ->
            current.map {
                if (it.id == id) it.copy(
                    title = clean,
                    config = it.config.copy(documentTitle = clean),
                    lastModified = System.currentTimeMillis()
                )
                else it
            }
        }
    }

    fun updateDraftConfig(draftId: String, newConfig: SheetConfig) {
        updateDraftsAtomically { current ->
            current.map { draft ->
                if (draft.id == draftId) {
                    val updatedConfig = newConfig.copy(documentTitle = draft.title)
                    draft.copy(
                        config = updatedConfig,
                        divisionMethod = "${updatedConfig.layoutMode.label} ${updatedConfig.impositionOrder.label}",
                        lastModified = System.currentTimeMillis()
                    )
                } else draft
            }
        }
    }

    /**
     * Updates all existing saved drafts to use a newly chosen configuration or user preferences.
     */
    fun updateAllDraftsConfig(newConfig: SheetConfig) {
        updateDraftsAtomically { current ->
            current.map { draft ->
                val updatedConfig = newConfig.copy(
                    documentTitle = draft.config.documentTitle
                )
                draft.copy(
                    config = updatedConfig,
                    divisionMethod = "${updatedConfig.layoutMode.label} ${updatedConfig.impositionOrder.label}",
                    lastModified = System.currentTimeMillis()
                )
            }
        }
    }

    /**
     * Applies global user preferences to all existing old drafts.
     */
    fun applyUserPreferencesToAllDrafts(preferences: UserPreferences) {
        updateDraftsAtomically { current ->
            current.map { draft ->
                val updatedConfig = preferences.applyToSheetConfig(draft.config)
                draft.copy(
                    config = updatedConfig,
                    divisionMethod = "${updatedConfig.layoutMode.label} ${updatedConfig.impositionOrder.label}",
                    lastModified = System.currentTimeMillis()
                )
            }
        }
    }

    // JSON serialization helpers
    private fun serializeConfigToJson(config: SheetConfig): JSONObject {
        return JSONObject().apply {
            put("layoutMode", config.layoutMode.name)
            put("impositionOrder", config.impositionOrder.name)
            put("paperSize", config.paperSize.name)
            put("orientation", config.orientation.name)
            put("marginPt", config.marginPt.toDouble())
            put("spacingPt", config.spacingPt.toDouble())
            put("drawMargins", config.drawMargins)
            put("showCutLines", config.showCutLines)
            put("showSheetPageNumbers", config.showSheetPageNumbers)
            put("showOriginalBadge", config.showOriginalBadge)
            put("expandOddFinalPage", config.expandOddFinalPage)
            put("rotateExpandedOddPage", config.rotateExpandedOddPage)
            put("watermarkText", config.watermarkText)
            put("watermarkOpacity", config.watermarkOpacity.toDouble())
            put("watermarkPosition", config.watermarkPosition.name)
            put("isEcoMode", config.isEcoMode)
            put("showPrinterSlug", config.showPrinterSlug)
            put("documentTitle", config.documentTitle)
            put("bleedPt", config.bleedPt.toDouble())
            put("cropMarkOffsetPt", config.cropMarkOffsetPt.toDouble())
            put("cropMarkLengthPt", config.cropMarkLengthPt.toDouble())
            put("cropMarkWeightPt", config.cropMarkWeightPt.toDouble())
            put("safeMarginPt", config.safeMarginPt.toDouble())
            put("showSafeZoneGuide", config.showSafeZoneGuide)
            put("showBleedGuide", config.showBleedGuide)
            put("sanitizeMetadata", config.sanitizeMetadata)
            put("pdfAuthor", config.pdfAuthor)
            put("pdfKeywords", config.pdfKeywords)
            put("pdfSubject", config.pdfSubject)
            put("pdfCreator", config.pdfCreator)
            put("customCols", config.customCols)
            put("customRows", config.customRows)
            put("creepPt", config.creepPt.toDouble())
            put("cmykSimulationMode", config.cmykSimulationMode)
            put("batesPrefix", config.batesPrefix)
            put("batesStartNumber", config.batesStartNumber)
            put("batesDigits", config.batesDigits)
            put("showBatesNumbering", config.showBatesNumbering)
            put("paginationStyle", config.paginationStyle.name)
            put("paginationFontSizePt", config.paginationFontSizePt.toDouble())
            put("paperStockGsm", config.paperStockGsm)
            put("posterGridRows", config.posterGridRows)
            put("posterGridCols", config.posterGridCols)
            put("posterOverlapPt", config.posterOverlapPt.toDouble())
            if (!config.posterTargetPageId.isNullOrBlank()) {
                put("posterTargetPageId", config.posterTargetPageId)
            }
            put("duplexBackOffsetXMm", config.duplexBackOffsetXMm.toDouble())
            put("duplexBackOffsetYMm", config.duplexBackOffsetYMm.toDouble())
            put("qrStampText", config.qrStampText)
            put("signatureStampText", config.signatureStampText)
            val sheetOrientationsObj = JSONObject()
            config.perSheetOrientation.forEach { (sheetIdx, orient) ->
                sheetOrientationsObj.put(sheetIdx.toString(), orient.name)
            }
            put("perSheetOrientation", sheetOrientationsObj)
            val transformsObj = JSONObject()
            config.cellTransforms.forEach { (pageId, tf) ->
                transformsObj.put(pageId, JSONObject().apply {
                    put("scale", tf.scale.toDouble())
                    put("offsetXPt", tf.offsetXPt.toDouble())
                    put("offsetYPt", tf.offsetYPt.toDouble())
                })
            }
            put("cellTransforms", transformsObj)
            val ps = config.printSettings
            put("printSettings", JSONObject().apply {
                put("printerId", ps.printerId)
                put("presetId", ps.presetId)
                put("copies", ps.copies)
                put("isDoubleSided", ps.isDoubleSided)
                put("duplexEdgeName", ps.duplexEdgeName)
                put("isBlackAndWhite", ps.isBlackAndWhite)
                if (ps.paperSizeOverride != null) put("paperSizeOverride", ps.paperSizeOverride.name)
                if (ps.orientationOverride != null) put("orientationOverride", ps.orientationOverride.name)
                put("printQuality", ps.printQuality.name)
                put("sheetFilterName", ps.sheetFilterName)
                val excludedArr = JSONArray()
                ps.excludedSheetNumbers.sorted().forEach { excludedArr.put(it) }
                put("excludedSheetNumbers", excludedArr)
                ps.printCropRect?.takeIf { !it.isFull }?.let { cr ->
                    put("printCropRect", JSONObject().apply {
                        put("left", cr.left.toDouble())
                        put("top", cr.top.toDouble())
                        put("right", cr.right.toDouble())
                        put("bottom", cr.bottom.toDouble())
                    })
                }
                if (ps.printLayoutModeOverride != null) put("printLayoutModeOverride", ps.printLayoutModeOverride.name)
                if (ps.printImpositionOrderOverride != null) put("printImpositionOrderOverride", ps.printImpositionOrderOverride.name)
                if (ps.printMarginPtOverride != null) put("printMarginPtOverride", ps.printMarginPtOverride.toDouble())
                if (ps.printSpacingPtOverride != null) put("printSpacingPtOverride", ps.printSpacingPtOverride.toDouble())
                if (ps.printShowCutLinesOverride != null) put("printShowCutLinesOverride", ps.printShowCutLinesOverride)
                put("hasCustomSaved", ps.hasCustomSaved)
            })
        }
    }

    private fun parseConfigFromJson(obj: JSONObject?): SheetConfig {
        if (obj == null) return SheetConfig()
        return try {
            val perSheetMap = mutableMapOf<Int, SheetOrientation>()
            val sheetOrientationsObj = obj.optJSONObject("perSheetOrientation")
            if (sheetOrientationsObj != null) {
                val keys = sheetOrientationsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val idx = key.toIntOrNull()
                    if (idx != null) {
                        val orientName = sheetOrientationsObj.optString(key)
                        try {
                            perSheetMap[idx] = SheetOrientation.valueOf(orientName)
                        } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("RecentsDraftsManager", "Ignored Exception", ignoredEx) }
                    }
                }
            }

            val cellTransformsMap = mutableMapOf<String, com.example.model.CellTransform>()
            val transformsObj = obj.optJSONObject("cellTransforms")
            if (transformsObj != null) {
                val keys = transformsObj.keys()
                while (keys.hasNext()) {
                    val pageId = keys.next()
                    val tfObj = transformsObj.optJSONObject(pageId)
                    if (tfObj != null) {
                        cellTransformsMap[pageId] = com.example.model.CellTransform(
                            scale = UserPreferencesManager.sanitizeFiniteFloat(tfObj.optDouble("scale", 1.0), 1.0f, 0.25f, 4.0f),
                            offsetXPt = UserPreferencesManager.sanitizeFiniteFloat(tfObj.optDouble("offsetXPt", 0.0), 0.0f, -400f, 400f),
                            offsetYPt = UserPreferencesManager.sanitizeFiniteFloat(tfObj.optDouble("offsetYPt", 0.0), 0.0f, -400f, 400f)
                        )
                    }
                }
            }

            val parsedPaginationStyle = try {
                com.example.model.PaginationStyle.valueOf(
                    obj.optString("paginationStyle", com.example.model.PaginationStyle.NONE.name)
                )
            } catch (_: Exception) {
                com.example.model.PaginationStyle.NONE
            }

            SheetConfig(
                layoutMode = runCatching {
                    LayoutMode.valueOf(obj.optString("layoutMode", LayoutMode.TWO_IN_ONE.name))
                }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrDefault(LayoutMode.TWO_IN_ONE),
                impositionOrder = runCatching {
                    ImpositionOrder.valueOf(obj.optString("impositionOrder", ImpositionOrder.SEQUENTIAL.name))
                }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrDefault(ImpositionOrder.SEQUENTIAL),
                paperSize = runCatching {
                    PaperSize.valueOf(obj.optString("paperSize", PaperSize.A4.name))
                }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrDefault(PaperSize.A4),
                orientation = runCatching {
                    SheetOrientation.valueOf(obj.optString("orientation", SheetOrientation.LANDSCAPE.name))
                }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrDefault(SheetOrientation.LANDSCAPE),
                marginPt = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("marginPt", 18.0), 18f, 0f, 144f),
                spacingPt = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("spacingPt", 8.0), 8f, 0f, 72f),
                drawMargins = obj.optBoolean("drawMargins", true),
                showCutLines = obj.optBoolean("showCutLines", true),
                showSheetPageNumbers = obj.optBoolean("showSheetPageNumbers", true),
                showOriginalBadge = obj.optBoolean("showOriginalBadge", true),
                expandOddFinalPage = obj.optBoolean("expandOddFinalPage", true),
                rotateExpandedOddPage = obj.optBoolean("rotateExpandedOddPage", true),
                watermarkText = obj.optString("watermarkText", ""),
                watermarkOpacity = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("watermarkOpacity", 0.20), 0.20f, 0f, 1f),
                watermarkPosition = try {
                    com.example.model.WatermarkPosition.valueOf(obj.optString("watermarkPosition", com.example.model.WatermarkPosition.DIAGONAL.name))
                } catch (_: Exception) {
                    com.example.model.WatermarkPosition.DIAGONAL
                },
                isEcoMode = obj.optBoolean("isEcoMode", false),
                showPrinterSlug = obj.optBoolean("showPrinterSlug", false),
                documentTitle = obj.optString("documentTitle", "Untitled Document"),
                perSheetOrientation = perSheetMap,
                bleedPt = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("bleedPt", 8.5), 8.5f, 0f, 36f),
                cropMarkOffsetPt = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("cropMarkOffsetPt", 4.0), 4f, 0f, 36f),
                cropMarkLengthPt = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("cropMarkLengthPt", 12.0), 12f, 2f, 48f),
                cropMarkWeightPt = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("cropMarkWeightPt", 0.75), 0.75f, 0.25f, 4f),
                safeMarginPt = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("safeMarginPt", 14.0), 14f, 0f, 72f),
                showSafeZoneGuide = obj.optBoolean("showSafeZoneGuide", true),
                showBleedGuide = obj.optBoolean("showBleedGuide", true),
                customCols = obj.optInt("customCols", 2).coerceIn(1, 8),
                customRows = obj.optInt("customRows", 2).coerceIn(1, 8),
                creepPt = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("creepPt", 0.0), 0f, 0f, 20f),
                cmykSimulationMode = obj.optBoolean("cmykSimulationMode", false),
                batesPrefix = obj.optString("batesPrefix", "DOC-"),
                batesStartNumber = obj.optInt("batesStartNumber", 1).coerceAtLeast(0),
                batesDigits = obj.optInt("batesDigits", 5).coerceIn(1, 10),
                showBatesNumbering = obj.optBoolean("showBatesNumbering", false),
                paginationStyle = parsedPaginationStyle,
                paginationFontSizePt = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("paginationFontSizePt", 9.0), 9f, 5f, 36f),
                paperStockGsm = obj.optInt("paperStockGsm", 80).coerceIn(40, 400),
                cellTransforms = cellTransformsMap,
                posterGridRows = obj.optInt("posterGridRows", 2).coerceIn(1, 6),
                posterGridCols = obj.optInt("posterGridCols", 2).coerceIn(1, 6),
                posterOverlapPt = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("posterOverlapPt", 14.0), 14f, 0f, 72f),
                posterTargetPageId = obj.optString("posterTargetPageId", "").takeIf { it.isNotBlank() },
                duplexBackOffsetXMm = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("duplexBackOffsetXMm", 0.0), 0f, -25f, 25f),
                duplexBackOffsetYMm = UserPreferencesManager.sanitizeFiniteFloat(obj.optDouble("duplexBackOffsetYMm", 0.0), 0f, -25f, 25f),
                qrStampText = obj.optString("qrStampText", ""),
                signatureStampText = obj.optString("signatureStampText", ""),
                sanitizeMetadata = obj.optBoolean("sanitizeMetadata", false),
                pdfAuthor = obj.optString("pdfAuthor", ""),
                pdfKeywords = obj.optString("pdfKeywords", ""),
                pdfSubject = obj.optString("pdfSubject", ""),
                pdfCreator = obj.optString("pdfCreator", "ImposePrint"),
                printSettings = obj.optJSONObject("printSettings")?.let { psObj ->
                    val excludedSet = mutableSetOf<Int>()
                    val exArr = psObj.optJSONArray("excludedSheetNumbers")
                    if (exArr != null) {
                        for (i in 0 until exArr.length()) {
                            val num = exArr.optInt(i, -1)
                            if (num > 0) excludedSet.add(num)
                        }
                    }
                    com.example.model.DraftPrintSettings(
                        printerId = psObj.optString("printerId", "pageweaver_inapp_station").ifBlank { "pageweaver_inapp_station" },
                        presetId = psObj.optString("presetId", "PRINT_MASTER").ifBlank { "PRINT_MASTER" },
                        copies = psObj.optInt("copies", 1).coerceIn(1, 99),
                        isDoubleSided = psObj.optBoolean("isDoubleSided", true),
                        duplexEdgeName = psObj.optString("duplexEdgeName", "LONG_EDGE").ifBlank { "LONG_EDGE" },
                        isBlackAndWhite = psObj.optBoolean("isBlackAndWhite", false),
                        paperSizeOverride = psObj.optString("paperSizeOverride", "").takeIf { it.isNotBlank() }?.let { raw ->
                            runCatching { PaperSize.valueOf(raw) }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrNull()
                        },
                        orientationOverride = psObj.optString("orientationOverride", "").takeIf { it.isNotBlank() }?.let { raw ->
                            runCatching { SheetOrientation.valueOf(raw) }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrNull()
                        },
                        printQuality = runCatching {
                            com.example.model.PdfOptimizationPreset.valueOf(
                                psObj.optString("printQuality", com.example.model.PdfOptimizationPreset.PRINT_MASTER.name)
                            )
                        }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrDefault(com.example.model.PdfOptimizationPreset.PRINT_MASTER),
                        sheetFilterName = psObj.optString("sheetFilterName", "ALL").ifBlank { "ALL" },
                        excludedSheetNumbers = excludedSet,
                        printCropRect = psObj.optJSONObject("printCropRect")?.let { crObj ->
                            val l = UserPreferencesManager.sanitizeFiniteFloat(crObj.optDouble("left", 0.0), 0f, 0f, 0.90f)
                            val t = UserPreferencesManager.sanitizeFiniteFloat(crObj.optDouble("top", 0.0), 0f, 0f, 0.90f)
                            val r = UserPreferencesManager.sanitizeFiniteFloat(crObj.optDouble("right", 1.0), 1f, l + 0.05f, 1f)
                            val b = UserPreferencesManager.sanitizeFiniteFloat(crObj.optDouble("bottom", 1.0), 1f, t + 0.05f, 1f)
                            com.example.model.CropRect(l, t, r, b).takeIf { !it.isFull }
                        },
                        printLayoutModeOverride = psObj.optString("printLayoutModeOverride", "").takeIf { it.isNotBlank() }?.let { raw ->
                            runCatching { LayoutMode.valueOf(raw) }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrNull()
                        },
                        printImpositionOrderOverride = psObj.optString("printImpositionOrderOverride", "").takeIf { it.isNotBlank() }?.let { raw ->
                            runCatching { ImpositionOrder.valueOf(raw) }.onFailure { com.example.util.AppLogger.d("RecentsDraftsManager", "Operation failed", it) }.getOrNull()
                        },
                        printMarginPtOverride = if (psObj.has("printMarginPtOverride")) {
                            UserPreferencesManager.sanitizeFiniteFloat(psObj.optDouble("printMarginPtOverride", 0.0), 0f, 0f, 144f)
                        } else null,
                        printSpacingPtOverride = if (psObj.has("printSpacingPtOverride")) {
                            UserPreferencesManager.sanitizeFiniteFloat(psObj.optDouble("printSpacingPtOverride", 0.0), 0f, 0f, 72f)
                        } else null,
                        printShowCutLinesOverride = if (psObj.has("printShowCutLinesOverride")) {
                            psObj.optBoolean("printShowCutLinesOverride", false)
                        } else null,
                        hasCustomSaved = psObj.optBoolean("hasCustomSaved", false)
                    )
                } ?: com.example.model.DraftPrintSettings()
            )
        } catch (_: Exception) {
            SheetConfig()
        }
    }

    companion object {
        @Volatile
        private var instance: RecentsDraftsManager? = null

        fun getInstance(context: Context): RecentsDraftsManager {
            return instance ?: synchronized(this) {
                instance ?: RecentsDraftsManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
