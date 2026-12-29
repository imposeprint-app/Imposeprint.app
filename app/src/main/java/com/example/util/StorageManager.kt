package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.model.DraftItem
import com.example.model.RecentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.roundToInt

data class StorageMetrics(
    val cacheSizeBytes: Long = 0L,
    val recentsSizeBytes: Long = 0L,
    val draftsSizeBytes: Long = 0L,
    val apkSizeBytes: Long = 0L,
    val totalSizeBytes: Long = 0L,
    val cacheFileCount: Int = 0,
    val recentsCount: Int = 0,
    val draftsCount: Int = 0,
    val apkCount: Int = 0
) {
    val cacheFormatted: String get() = formatBytes(cacheSizeBytes)
    val recentsFormatted: String get() = formatBytes(recentsSizeBytes)
    val draftsFormatted: String get() = formatBytes(draftsSizeBytes)
    val apkFormatted: String get() = formatBytes(apkSizeBytes)
    val totalFormatted: String get() = formatBytes(totalSizeBytes)

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes <= 0) return "0 KB"
            val kb = bytes / 1024.0
            val mb = kb / 1024.0
            val gb = mb / 1024.0
            return when {
                gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
                mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
                else -> String.format(Locale.US, "%d KB", kb.roundToInt().coerceAtLeast(1))
            }
        }
    }
}

object StorageManager {

    private val _storageMetrics = MutableStateFlow(StorageMetrics())
    val storageMetrics: StateFlow<StorageMetrics> = _storageMetrics

    suspend fun refreshMetrics(context: Context, recents: List<RecentItem>, drafts: List<DraftItem>): StorageMetrics =
        withContext(Dispatchers.IO) {
            pruneOldApksSync(context, maxBeforeAutoDelete = 3)
            val cacheDir = context.cacheDir
            val updatesDir = cacheDir?.let { File(it, "updates") }
            val apkFiles = updatesDir?.listFiles()?.filter { it.isFile && it.name.endsWith(".apk", ignoreCase = true) } ?: emptyList()
            val apkSize = apkFiles.sumOf { it.length() }
            val updatesDirSize = getDirectorySize(updatesDir)
            val cacheSize = (getDirectorySize(cacheDir) - updatesDirSize).coerceAtLeast(0L)
            val cacheCount = cacheDir?.listFiles()?.count { it.name != "updates" } ?: 0

            val recentsDir = File(context.filesDir, "recents_storage")
            val draftsDir = File(context.filesDir, "drafts_storage")

            val recentsSize = getDirectorySize(recentsDir)
            val draftsSize = getDirectorySize(draftsDir)
            val totalSize = cacheSize + apkSize + recentsSize + draftsSize

            val metrics = StorageMetrics(
                cacheSizeBytes = cacheSize,
                recentsSizeBytes = recentsSize,
                draftsSizeBytes = draftsSize,
                apkSizeBytes = apkSize,
                totalSizeBytes = totalSize,
                cacheFileCount = cacheCount,
                recentsCount = recents.size,
                draftsCount = drafts.size,
                apkCount = apkFiles.size
            )
            _storageMetrics.value = metrics
            metrics
        }

    fun getDirectorySize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var size = 0L
        try {
            dir.walkTopDown().forEach { f ->
                if (f.isFile) {
                    size += f.length()
                }
            }
        } catch (e: Exception) {
            AppLogger.d("StorageManager", "Failed to compute directory size for ${dir.name}", e)
        }
        return size
    }

    /**
     * Automatically prunes stale temporary files from cacheDir.
     * Keeps cache size within safe limits (target < 25 MB).
     */
    suspend fun autoPruneCache(context: Context) = withContext(Dispatchers.IO) {
        val cacheDir = context.cacheDir ?: return@withContext
        val files = cacheDir.listFiles() ?: return@withContext

        val now = System.currentTimeMillis()
        val staleAgeMs = 12 * 60 * 60 * 1000L // 12 hours

        // Phase 1: Delete stale temporary files
        for (f in files) {
            if (f.isFile) {
                val name = f.name
                val isTempPattern = name.startsWith("print_pass_") ||
                        name.startsWith("export_") ||
                        name.startsWith("pdf_proc_") ||
                        name.startsWith("extracted_") ||
                        name.startsWith("sample_publication_") ||
                        name.startsWith("page_pdf_") ||
                        name.endsWith(".tmp")

                val isOld = (now - f.lastModified()) > staleAgeMs
                if (isTempPattern && isOld) {
                    try { f.delete() } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("StorageManager", "Ignored Exception", ignoredEx) }
                }
            }
        }

        // Phase 2: If total cache > 35 MB, prune oldest temporary files until < 20 MB
        val currentSize = getDirectorySize(cacheDir)
        val maxTargetBytes = 35 * 1024 * 1024L
        val pruneDownToBytes = 20 * 1024 * 1024L

        if (currentSize > maxTargetBytes) {
            val remainingFiles = cacheDir.listFiles()
                ?.filter { it.isFile && (it.name.startsWith("print_pass_") || it.name.startsWith("export_") || it.name.startsWith("imported_") || it.name.startsWith("page_pdf_")) }
                ?.sortedBy { it.lastModified() } ?: emptyList()

            var freedSize = currentSize
            val importedPdfGraceMs = 12 * 60 * 60 * 1000L
            for (f in remainingFiles) {
                if (freedSize <= pruneDownToBytes) break
                val ageMs = now - f.lastModified()
                // Protect active session imported vector PDFs for 12 hours, and disposable temp files for 5 minutes
                val minGraceMs = if (f.name.startsWith("imported_")) importedPdfGraceMs else 5 * 60 * 1000L
                if (ageMs < minGraceMs) continue
                val len = f.length()
                if (f.delete()) {
                    freedSize -= len
                }
            }
        }
        pruneOldApksSync(context, maxBeforeAutoDelete = 3)
    }

    /**
     * Auto-deletes downloaded update APKs whenever the count reaches 3 (or more),
     * keeping only the latest APK so old installers don't accumulate on storage.
     */
    fun pruneOldApksSync(context: Context, maxBeforeAutoDelete: Int = 3): Long {
        val updatesDir = context.cacheDir?.let { File(it, "updates") } ?: return 0L
        if (!updatesDir.exists()) return 0L
        val apkFiles = updatesDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".apk", ignoreCase = true) }
            ?.sortedBy { it.lastModified() }
            ?: emptyList()
        if (apkFiles.size < maxBeforeAutoDelete) return 0L

        var freed = 0L
        // Keep only the most recent APK once count reaches 3
        val toDelete = apkFiles.dropLast(1)
        for (f in toDelete) {
            val len = f.length()
            if (runCatching { f.delete() }.onFailure { com.example.util.AppLogger.d("StorageManager", "Operation failed", it) }.getOrDefault(false)) {
                freed += len
            }
        }
        return freed
    }

    /**
     * Deletes all downloaded update APKs and partial download buffers from cacheDir/updates.
     */
    suspend fun clearDownloadedApks(context: Context): Long = withContext(Dispatchers.IO) {
        val updatesDir = context.cacheDir?.let { File(it, "updates") } ?: return@withContext 0L
        if (!updatesDir.exists()) return@withContext 0L
        val initialSize = getDirectorySize(updatesDir)
        updatesDir.listFiles()?.forEach { f ->
            runCatching {
                if (f.isDirectory) f.deleteRecursively() else f.delete()
            }.onFailure { com.example.util.AppLogger.d("StorageManager", "Operation failed", it) }
        }
        (initialSize - getDirectorySize(updatesDir)).coerceAtLeast(0L)
    }

    /**
     * Wipes all temporary cache files (print passes, exports, temporary imported PDFs).
     * Does NOT affect downloaded update APKs, saved drafts, or exported recents.
     */
    suspend fun clearTemporaryCache(context: Context): Long = withContext(Dispatchers.IO) {
        val cacheDir = context.cacheDir ?: return@withContext 0L
        val updatesDir = File(cacheDir, "updates")
        val initialSize = (getDirectorySize(cacheDir) - getDirectorySize(updatesDir)).coerceAtLeast(0L)
        val files = cacheDir.listFiles() ?: return@withContext 0L
        for (f in files) {
            if (f.name == "updates") continue
            try {
                if (f.isDirectory) {
                    f.deleteRecursively()
                } else {
                    f.delete()
                }
            } catch (e: Exception) {
                AppLogger.d("StorageManager", "Failed to delete temp cache entry ${f.name}", e)
            }
        }
        val remainingSize = (getDirectorySize(cacheDir) - getDirectorySize(updatesDir)).coerceAtLeast(0L)
        (initialSize - remainingSize).coerceAtLeast(0L)
    }

    /**
     * Cleans up orphaned files in recents_storage that do not correspond to any valid recent item.
     */
    suspend fun cleanOrphanedRecents(context: Context, validRecents: List<RecentItem>): Long = withContext(Dispatchers.IO) {
        val recentsDir = File(context.filesDir, "recents_storage")
        if (!recentsDir.exists()) return@withContext 0L
        val validPaths = validRecents.map { it.filePath }.toSet()

        var freed = 0L
        val files = recentsDir.listFiles() ?: return@withContext 0L
        for (f in files) {
            if (f.isFile && !validPaths.contains(f.absolutePath)) {
                val len = f.length()
                if (f.delete()) {
                    freed += len
                }
            }
        }
        freed
    }

    /**
     * Cleans up orphaned draft directories and orphan page files inside active draft directories.
     */
    suspend fun cleanOrphanedDraftFiles(context: Context, activeDrafts: List<DraftItem>): Long = withContext(Dispatchers.IO) {
        val draftsDir = File(context.filesDir, "drafts_storage")
        if (!draftsDir.exists()) return@withContext 0L

        var freed = 0L
        val activeDraftMap = activeDrafts.associateBy { it.id }
        val folders = draftsDir.listFiles() ?: return@withContext 0L

        for (folder in folders) {
            if (folder.isDirectory) {
                val draft = activeDraftMap[folder.name]
                if (draft == null) {
                    // Entire draft folder is orphaned
                    val size = getDirectorySize(folder)
                    if (folder.deleteRecursively()) {
                        freed += size
                    }
                } else {
                    // Preserve active page images, backing vector PDFs, and draft thumbnail inside the draft folder
                    val validFileNames = buildSet {
                        draft.pages.forEach { page ->
                            if (page.imageFileName.isNotBlank()) add(page.imageFileName)
                            page.pdfFilePath?.takeIf { it.isNotBlank() }?.let { path ->
                                add(File(path).name)
                            }
                        }
                        draft.thumbnailFileName?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                    val pageFiles = folder.listFiles() ?: continue
                    for (pf in pageFiles) {
                        if (pf.isFile && !validFileNames.contains(pf.name)) {
                            val len = pf.length()
                            if (pf.delete()) {
                                freed += len
                            }
                        }
                    }
                }
            }
        }
        freed
    }

    /**
     * Optimizes draft preview images: downscales legacy high-res draft page JPEGs to max 1400px at 75% quality,
     * while preserving full-resolution source images for image-only drafts that have no backing vector PDF.
     */
    suspend fun compactDraftImages(context: Context): Long = withContext(Dispatchers.IO) {
        val draftsDir = File(context.filesDir, "drafts_storage")
        if (!draftsDir.exists()) return@withContext 0L

        var freed = 0L
        val folders = draftsDir.listFiles() ?: return@withContext 0L
        for (folder in folders) {
            if (folder.isDirectory) {
                val files = folder.listFiles() ?: continue
                // Never downscale image-only drafts that rely on their saved JPEGs as high-res export buffers
                val hasBackingPdf = files.any { it.isFile && it.name.endsWith(".pdf", ignoreCase = true) && it.length() > 0L }
                if (!hasBackingPdf) continue
                for (f in files) {
                    if (f.isFile && f.name.endsWith(".jpg", ignoreCase = true) && f.length() > 600 * 1024L) {
                        var bmp: Bitmap? = null
                        var scaled: Bitmap? = null
                        val tmpFile = File(folder, "${f.name}.compact.tmp")
                        try {
                            val oldSize = f.length()
                            bmp = BitmapFactory.decodeFile(f.absolutePath)
                            if (bmp != null) {
                                val maxDim = maxOf(bmp.width, bmp.height)
                                if (maxDim > 1400) {
                                    val scale = 1400f / maxDim
                                    val targetW = (bmp.width * scale).roundToInt().coerceAtLeast(1)
                                    val targetH = (bmp.height * scale).roundToInt().coerceAtLeast(1)
                                    scaled = Bitmap.createScaledBitmap(bmp, targetW, targetH, true)
                                    val compressed = FileOutputStream(tmpFile).use { out ->
                                        scaled.compress(Bitmap.CompressFormat.JPEG, 75, out)
                                    }
                                    if (compressed && tmpFile.exists() && tmpFile.length() > 0L) {
                                        if (tmpFile.renameTo(f) || runCatching { tmpFile.copyTo(f, overwrite = true); tmpFile.delete(); true }.onFailure { com.example.util.AppLogger.d("StorageManager", "Operation failed", it) }.getOrDefault(false)) {
                                            val newSize = f.length()
                                            if (newSize < oldSize) {
                                                freed += (oldSize - newSize)
                                            }
                                        }
                                    }
                                }
                            }
                        } catch (_: Throwable) {
                            runCatching { tmpFile.delete() }.onFailure { com.example.util.AppLogger.d("StorageManager", "Operation failed", it) }
                        } finally {
                            if (scaled != null && scaled !== bmp && !scaled.isRecycled) {
                                scaled.recycle()
                            }
                            if (bmp != null && !bmp.isRecycled) {
                                bmp.recycle()
                            }
                            if (tmpFile.exists()) {
                                runCatching { tmpFile.delete() }.onFailure { com.example.util.AppLogger.d("StorageManager", "Operation failed", it) }
                            }
                        }
                    }
                }
            }
        }
        freed
    }

    /**
     * Wipes all storage: temporary cache, recent exports, and drafts storage.
     * Returns total bytes freed.
     */
    suspend fun clearAllStorage(context: Context, recentsDraftsManager: RecentsDraftsManager): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        freed += clearTemporaryCache(context)
        freed += clearDownloadedApks(context)

        val recentsDir = File(context.filesDir, "recents_storage")
        freed += getDirectorySize(recentsDir)
        recentsDraftsManager.clearAllRecents()

        val draftsDir = File(context.filesDir, "drafts_storage")
        freed += getDirectorySize(draftsDir)
        recentsDraftsManager.clearAllDrafts()

        refreshMetrics(context, emptyList(), emptyList())
        freed
    }
}
