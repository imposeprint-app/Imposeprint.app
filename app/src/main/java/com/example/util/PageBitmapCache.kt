package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure cache eviction & downsampling math helpers, kept Android-free for JVM unit testing.
 */
object BitmapCacheMath {
    fun computeMemoryCacheKb(maxMemoryBytes: Long, fractionDenominator: Int = 8, minKb: Int = 8 * 1024, maxKb: Int = 64 * 1024): Int {
        val rawKb = ((maxMemoryBytes / 1024L) / fractionDenominator.coerceAtLeast(2)).toInt()
        return rawKb.coerceIn(minKb, maxKb)
    }

    fun computeInSampleSize(srcWidth: Int, srcHeight: Int, reqWidth: Int, reqHeight: Int): Int {
        if (srcWidth <= 0 || srcHeight <= 0 || reqWidth <= 0 || reqHeight <= 0) return 1
        var inSampleSize = 1
        if (srcHeight > reqHeight || srcWidth > reqWidth) {
            val halfHeight = srcHeight / 2
            val halfWidth = srcWidth / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun selectFilesToEvict(
        filesByAgeOldestFirst: List<Pair<String, Long>>,
        maxBytes: Long
    ): List<String> {
        var total = filesByAgeOldestFirst.sumOf { it.second.coerceAtLeast(0L) }
        if (total <= maxBytes) return emptyList()
        val toDelete = mutableListOf<String>()
        for ((name, size) in filesByAgeOldestFirst) {
            if (total <= maxBytes) break
            toDelete.add(name)
            total -= size.coerceAtLeast(0L)
        }
        return toDelete
    }
}

/**
 * Two-tier Memory + Disk LRU Bitmap Cache for Page Weaver.
 * Prevents OutOfMemoryError on large multi-page PDFs (50-100+ pages) and Undo/Redo snapshots
 * by bounding in-memory bitmaps and spilling thumbnails/pages onto an LRU-evicted disk cache.
 */
class PageBitmapCache private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val diskCacheDir: File by lazy {
        File(appContext.cacheDir, "page_bitmap_lru").apply { if (!exists()) mkdirs() }
    }

    private val initialProfile = PerformanceGovernor.currentProfileNonBlocking()
    private val memoryCacheKb: Int = BitmapCacheMath.computeMemoryCacheKb(
        maxMemoryBytes = Runtime.getRuntime().maxMemory(),
        fractionDenominator = if (initialProfile.isLowRamDevice) 12 else 8,
        minKb = if (initialProfile.isLowRamDevice) 4 * 1024 else 8 * 1024,
        maxKb = if (initialProfile.isLowRamDevice) 24 * 1024 else 64 * 1024
    )
    private fun currentMaxDiskBytes(): Long = PerformanceGovernor.currentProfileNonBlocking().recommendedDiskCacheBytes

    private val memoryCache = object : LruCache<String, Bitmap>(memoryCacheKb) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return (bitmap.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    private val diskLock = Any()
    private var writesSinceLastPrune = 0
    private var lastPruneTimestampMs = 0L

    fun keyForPage(pageId: String, variant: String = "full"): String {
        val safeId = PrepressRenderCommons.sanitizePathSegment(pageId)
        return "${safeId}_$variant"
    }

    fun getFromMemory(key: String): Bitmap? {
        val bmp = memoryCache.get(key)
        return if (bmp != null && !bmp.isRecycled) bmp else null
    }

    fun putInMemory(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            memoryCache.put(key, bitmap)
        }
    }

    /**
     * Stores a bitmap in the memory LRU cache and asynchronously/synchronously persists a
     * compressed copy to the disk LRU cache so evicted pages or undo snapshots can be reloaded.
     */
    suspend fun put(key: String, bitmap: Bitmap, maxDimensionPx: Int = 1800, quality: Int = 88) = withContext(Dispatchers.IO) {
        if (bitmap.isRecycled) return@withContext
        memoryCache.put(key, bitmap)
        writeToDisk(key, bitmap, maxDimensionPx, quality)
    }

    /**
     * Stores a compact thumbnail variant (e.g., for Page Organiser or filmstrips) in both tiers.
     */
    suspend fun putThumbnail(pageId: String, source: Bitmap, maxDimPx: Int = 420): Bitmap? = withContext(Dispatchers.IO) {
        if (source.isRecycled) return@withContext null
        val key = keyForPage(pageId, "thumb_$maxDimPx")
        getFromMemory(key)?.let { return@withContext it }

        val maxSide = max(source.width, source.height)
        val thumb = if (maxSide > maxDimPx && maxSide > 0) {
            val scale = maxDimPx.toFloat() / maxSide.toFloat()
            runCatching {
                Bitmap.createScaledBitmap(
                    source,
                    (source.width * scale).roundToInt().coerceAtLeast(1),
                    (source.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
            }.onFailure { com.example.util.AppLogger.d("PageBitmapCache", "Operation failed", it) }.getOrDefault(source)
        } else {
            source
        }
        if (!thumb.isRecycled) {
            memoryCache.put(key, thumb)
            writeToDisk(key, thumb, maxDimPx, 82)
        }
        thumb
    }

    /**
     * Retrieves a bitmap from memory LRU first, falling back to disk LRU with optional downsampling.
     */
    suspend fun get(key: String, reqWidth: Int = 0, reqHeight: Int = 0): Bitmap? = withContext(Dispatchers.IO) {
        val isDownsampledRequest = reqWidth > 0 && reqHeight > 0
        val memKey = if (isDownsampledRequest) "${key}_${reqWidth}x${reqHeight}" else key
        getFromMemory(key)?.let { return@withContext it }
        if (isDownsampledRequest) {
            getFromMemory(memKey)?.let { return@withContext it }
        }

        val file = File(diskCacheDir, "$key.jpg")
        if (!file.exists() || file.length() <= 0L) return@withContext null

        val preferRgb565 = PerformanceGovernor.currentProfile(appContext).useRgb565Previews
        // Decode outside diskLock so multiple CPU cores decode cached thumbnails concurrently!
        val decoded = runCatching {
            val preferredCfg = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
            if (isDownsampledRequest) {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = BitmapCacheMath.computeInSampleSize(
                        boundsOpts.outWidth,
                        boundsOpts.outHeight,
                        reqWidth,
                        reqHeight
                    )
                    inPreferredConfig = preferredCfg
                }
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            } else {
                val decodeOpts = BitmapFactory.Options().apply { inPreferredConfig = preferredCfg }
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            }
        }.onFailure { com.example.util.AppLogger.d("PageBitmapCache", "Operation failed", it) }.getOrNull()

        if (decoded != null && !decoded.isRecycled) {
            val now = System.currentTimeMillis()
            if (now - file.lastModified() > 60_000L) {
                runCatching { file.setLastModified(now) }.onFailure { com.example.util.AppLogger.d("PageBitmapCache", "Operation failed", it) }
            }
            memoryCache.put(memKey, decoded)
        }
        decoded
    }

    fun remove(key: String) {
        memoryCache.remove(key)
        val variantPrefix = "${key}_"
        memoryCache.snapshot().keys
            .filter { it.startsWith(variantPrefix) }
            .forEach { memoryCache.remove(it) }
        synchronized(diskLock) {
            runCatching { File(diskCacheDir, "$key.jpg").delete() }.onFailure { com.example.util.AppLogger.d("PageBitmapCache", "Operation failed", it) }
        }
    }

    fun trimMemory(fractionToKeep: Float = 0.5f) {
        val targetKb = (memoryCacheKb * fractionToKeep.coerceIn(0f, 1f)).roundToInt()
        if (targetKb <= 0) {
            memoryCache.evictAll()
        } else {
            memoryCache.trimToSize(targetKb)
        }
    }

    fun onTrimMemory(trimLevel: Int) {
        val keepFraction = AndroidCompatUtils.resolveRecommendedMemoryTrimFraction(trimLevel)
        trimMemory(keepFraction)
    }

    fun clearAll() {
        memoryCache.evictAll()
        synchronized(diskLock) {
            diskCacheDir.listFiles()?.forEach { runCatching { it.delete() }.onFailure { com.example.util.AppLogger.d("PageBitmapCache", "Operation failed", it) } }
        }
    }

    fun memoryUsageBytes(): Long = memoryCache.size().toLong() * 1024L

    fun diskUsageBytes(): Long = synchronized(diskLock) {
        diskCacheDir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }

    private fun writeToDisk(key: String, bitmap: Bitmap, maxDimPx: Int, quality: Int) {
        runCatching {
            val outFile = File(diskCacheDir, "$key.jpg")
            // Unique temp filename allows multiple CPU cores to scale & JPEG-encode concurrently without lock contention
            val curThread = Thread.currentThread()
            val tid = if (android.os.Build.VERSION.SDK_INT >= 36) curThread.threadId() else @Suppress("DEPRECATION") curThread.id
            val tmpFile = File(diskCacheDir, "${key}_${tid}_${System.nanoTime()}.jpg.tmp")
            val maxSide = max(bitmap.width, bitmap.height)
            val toCompress = if (maxSide > maxDimPx && maxSide > 0) {
                val scale = maxDimPx.toFloat() / maxSide.toFloat()
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                    (bitmap.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }
            try {
                FileOutputStream(tmpFile).use { fos ->
                    toCompress.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(50, 96), fos)
                    fos.flush()
                }
                synchronized(diskLock) {
                    if (!tmpFile.renameTo(outFile)) {
                        tmpFile.copyTo(outFile, overwrite = true)
                        tmpFile.delete()
                    }
                    writesSinceLastPrune++
                    val now = System.currentTimeMillis()
                    if (writesSinceLastPrune >= 10 || (now - lastPruneTimestampMs) >= 4_000L) {
                        writesSinceLastPrune = 0
                        lastPruneTimestampMs = now
                        pruneDiskLruLocked()
                    }
                }
            } catch (e: Throwable) {
                runCatching { tmpFile.delete() }.onFailure { com.example.util.AppLogger.d("PageBitmapCache", "Operation failed", it) }
                throw e
            } finally {
                if (toCompress !== bitmap && !toCompress.isRecycled) {
                    toCompress.recycle()
                }
            }
        }.onFailure { com.example.util.AppLogger.d("PageBitmapCache", "Operation failed", it) }
    }

    private fun pruneDiskLruLocked() {
        val files = diskCacheDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
        val sortedByOldest = files.sortedBy { it.lastModified() }
        val toEvict = BitmapCacheMath.selectFilesToEvict(
            filesByAgeOldestFirst = sortedByOldest.map { it.name to it.length() },
            maxBytes = currentMaxDiskBytes()
        )
        if (toEvict.isNotEmpty()) {
            val evictSet = toEvict.toHashSet()
            sortedByOldest.forEach { f ->
                if (f.name in evictSet) {
                    runCatching { f.delete() }.onFailure { com.example.util.AppLogger.d("PageBitmapCache", "Operation failed", it) }
                }
            }
        }
    }

    companion object {
        @Volatile
        private var instance: PageBitmapCache? = null

        fun getInstance(context: Context): PageBitmapCache {
            return instance ?: synchronized(this) {
                instance ?: PageBitmapCache(context.applicationContext).also { instance = it }
            }
        }
    }
}
