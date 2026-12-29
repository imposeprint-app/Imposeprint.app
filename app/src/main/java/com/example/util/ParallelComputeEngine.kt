package com.example.util

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.Closeable
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicReference

/**
 * High-throughput, bounded all-core parallel compute engine.
 *
 * Eliminates single-core bottlenecks across PDF rendering, image binarization/deskew,
 * multi-format export (JPG/PNG/WebP/PPTX/DOCX), photo pre-compression, and full-document
 * PDF text search while strictly bounding in-flight items so older 2–3 GB RAM devices never OOM.
 */
object ParallelComputeEngine {

    /**
     * Bounded coroutine scope on Dispatchers.Default for synchronous strip-parallel pixel kernels
     * (such as binarization and luminance passes) called from blocking IO workers.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val stripScope: CoroutineScope by lazy {
        val cores = Runtime.getRuntime().availableProcessors().coerceIn(2, 12)
        CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(cores))
    }

    private val dispatcherCache = java.util.concurrent.ConcurrentHashMap<Int, CoroutineDispatcher>()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun cpuDispatcher(concurrency: Int): CoroutineDispatcher {
        val safeWorkers = concurrency.coerceIn(1, 16)
        return dispatcherCache.getOrPut(safeWorkers) {
            Dispatchers.Default.limitedParallelism(safeWorkers)
        }
    }

    fun recommendedWorkers(context: android.content.Context? = null): Int {
        return PerformanceGovernor.currentProfile(context).cpuWorkerCount
    }

    /**
     * Maps [items] in parallel across up to [concurrency] CPU cores using a bounded semaphore
     * window (preventing unbounded RAM spikes) and returns results in exact input index order.
     */
    suspend fun <T, R> mapIndexedParallelOrdered(
        items: List<T>,
        concurrency: Int = recommendedWorkers(),
        dispatcher: CoroutineDispatcher? = null,
        transform: suspend (index: Int, item: T) -> R
    ): List<R> {
        if (items.isEmpty()) return emptyList()
        val effectiveConcurrency = concurrency.coerceIn(1, items.size)
        if (effectiveConcurrency == 1) {
            return items.mapIndexed { idx, item -> transform(idx, item) }
        }
        val poolDispatcher = dispatcher ?: cpuDispatcher(effectiveConcurrency)
        val gate = Semaphore(effectiveConcurrency)
        return coroutineScope {
            items.mapIndexed { index, item ->
                async(poolDispatcher) {
                    gate.withPermit {
                        transform(index, item)
                    }
                }
            }.awaitAll()
        }
    }

    /**
     * Executes an integer range `[0, count)` in parallel across [concurrency] CPU cores with bounded
     * in-flight permits and returns results in exact `0 until count` index order.
     */
    suspend fun <R> mapRangeParallelOrdered(
        count: Int,
        concurrency: Int = recommendedWorkers(),
        dispatcher: CoroutineDispatcher? = null,
        transform: suspend (index: Int) -> R
    ): List<R> {
        if (count <= 0) return emptyList()
        return mapIndexedParallelOrdered(
            items = (0 until count).toList(),
            concurrency = concurrency,
            dispatcher = dispatcher
        ) { idx, _ -> transform(idx) }
    }

    /**
     * Splits a 2D pixel operation of [totalRows] rows into horizontal strips and executes them
     * concurrently across all CPU cores, blocking the calling worker thread until all strips finish.
     * Ideal for Sauvola/Otsu thresholding, grayscale conversion, and histogram passes.
     */
    fun forEachParallelStrips(
        totalRows: Int,
        concurrency: Int = recommendedWorkers(),
        minRowsPerStrip: Int = 64,
        stripAction: (startRow: Int, endRowExclusive: Int) -> Unit
    ) {
        if (totalRows <= 0) return
        val maxUsefulStrips = (totalRows / minRowsPerStrip.coerceAtLeast(1)).coerceAtLeast(1)
        val strips = concurrency.coerceIn(1, maxUsefulStrips)
        if (strips <= 1) {
            stripAction(0, totalRows)
            return
        }

        val rowsPerStrip = (totalRows + strips - 1) / strips
        val latch = CountDownLatch(strips - 1)
        val failure = AtomicReference<Throwable?>(null)

        // Dispatch strips 1..N-1 to worker threads and run strip 0 on the calling thread for zero-waste utilization
        for (s in 1 until strips) {
            val start = s * rowsPerStrip
            val end = minOf(totalRows, start + rowsPerStrip)
            if (start >= end) {
                latch.countDown()
                continue
            }
            stripScope.launch {
                try {
                    stripAction(start, end)
                } catch (t: Throwable) {
                    failure.compareAndSet(null, t)
                } finally {
                    latch.countDown()
                }
            }
        }

        try {
            val firstEnd = minOf(totalRows, rowsPerStrip)
            if (firstEnd > 0) {
                stripAction(0, firstEnd)
            }
        } catch (t: Throwable) {
            failure.compareAndSet(null, t)
        } finally {
            try {
                latch.await()
            } catch (ie: InterruptedException) {
                Thread.currentThread().interrupt()
                failure.compareAndSet(null, CancellationException("Parallel strip work interrupted"))
            }
        }

        failure.get()?.let { throw it }
    }
}

/**
 * Sharded multi-handle [PdfRenderer] pool that unlocks true multi-core PDF rendering on Android.
 *
 * Android's [PdfRenderer] only allows a single open [PdfRenderer.Page] per renderer instance,
 * which forces single-core execution when using one handle. Opening up to [poolSize] read-only
 * `ParcelFileDescriptor` + `PdfRenderer` handles on the same cached PDF file lets multiple CPU
 * cores rasterize independent pages simultaneously (2.5x–6x faster).
 */
class ShardedPdfRendererPool private constructor(
    private val slots: List<Slot>,
    val pageCount: Int
) : Closeable {

    private class Slot(
        val pfd: ParcelFileDescriptor,
        val renderer: PdfRenderer
    )

    private val lock = Any()
    private val available = ArrayDeque<Slot>(slots)
    private val gate = Semaphore(slots.size.coerceAtLeast(1))
    @Volatile
    private var closed = false

    val handleCount: Int get() = slots.size

    suspend fun <T> withPage(pageIndex: Int, block: (PdfRenderer.Page) -> T): T {
        if (closed) throw IllegalStateException("ShardedPdfRendererPool is already closed")
        return gate.withPermit {
            val slot = synchronized(lock) {
                if (closed) throw IllegalStateException("ShardedPdfRendererPool is already closed")
                available.removeFirst()
            }
            var page: PdfRenderer.Page? = null
            try {
                page = slot.renderer.openPage(pageIndex)
                block(page)
            } finally {
                try { page?.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("ParallelComputeEngine", "Ignored Throwable", ignoredEx) }
                synchronized(lock) {
                    if (!closed) {
                        available.addLast(slot)
                    }
                }
            }
        }
    }

    override fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            available.clear()
        }
        slots.forEach { slot ->
            try { slot.renderer.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("ParallelComputeEngine", "Ignored Throwable", ignoredEx) }
            try { slot.pfd.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("ParallelComputeEngine", "Ignored Throwable", ignoredEx) }
        }
    }

    companion object {
        fun open(pdfFile: File, desiredHandles: Int): ShardedPdfRendererPool? {
            if (!pdfFile.exists() || pdfFile.length() <= 0L) return null
            val targetCount = desiredHandles.coerceIn(1, 8)
            val created = mutableListOf<Slot>()
            var resolvedPageCount = 0
            try {
                for (i in 0 until targetCount) {
                    val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                    val renderer = try {
                        PdfRenderer(pfd)
                    } catch (t: Throwable) {
                        try { pfd.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("ParallelComputeEngine", "Ignored Throwable", ignoredEx) }
                        if (created.isEmpty()) throw t else break
                    }
                    if (i == 0) {
                        resolvedPageCount = renderer.pageCount
                        if (resolvedPageCount <= 0) {
                            try { renderer.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("ParallelComputeEngine", "Ignored Throwable", ignoredEx) }
                            try { pfd.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("ParallelComputeEngine", "Ignored Throwable", ignoredEx) }
                            return null
                        }
                    }
                    created.add(Slot(pfd, renderer))
                    // Never open more handles than actual pages in the document
                    if (created.size >= resolvedPageCount) break
                }
                return if (created.isNotEmpty()) {
                    ShardedPdfRendererPool(created, resolvedPageCount)
                } else {
                    null
                }
            } catch (_: Throwable) {
                created.forEach { slot ->
                    try { slot.renderer.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("ParallelComputeEngine", "Ignored Throwable", ignoredEx) }
                    try { slot.pfd.close() } catch (ignoredEx: Throwable) { com.example.util.AppLogger.d("ParallelComputeEngine", "Ignored Throwable", ignoredEx) }
                }
                return null
            }
        }
    }
}
