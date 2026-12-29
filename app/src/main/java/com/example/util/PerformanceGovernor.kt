package com.example.util

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.StatFs
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * User-configurable CPU, memory, and visual performance mode.
 * Defaults to [ALL_CORE_FAST] so heavy PDF/image/OCR pipelines utilize all CPU cores concurrently
 * while using bounded in-flight memory windows to remain safe on older 2–3 GB RAM devices.
 */
enum class DevicePerformanceTier(
    val label: String,
    val subtitle: String
) {
    ALL_CORE_FAST(
        label = "All-Core Fast",
        subtitle = "Uses all CPU cores in parallel for maximum import, export & OCR speed"
    ),
    BALANCED(
        label = "Balanced",
        subtitle = "Multi-core speed with extra battery & thermal headroom"
    ),
    LITE_ECO(
        label = "Lite (Low RAM)",
        subtitle = "Halves preview RAM (RGB_565), disables heavy shaders & trims disk cache"
    ),
    AUTO(
        label = "Auto-Detect",
        subtitle = "Adapts RAM, shaders & cache automatically while keeping multi-core speed"
    );

    companion object {
        fun fromStoredName(raw: String?): DevicePerformanceTier {
            if (raw.isNullOrBlank()) return ALL_CORE_FAST
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: ALL_CORE_FAST
        }
    }
}

/**
 * Immutable snapshot of hardware capabilities and derived engine budgets.
 */
data class HardwarePerformanceProfile(
    val selectedTier: DevicePerformanceTier,
    val cpuCores: Int,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val isLowRamDevice: Boolean,
    val freeStorageMb: Long,
    val thermalThrottled: Boolean,
    val cpuWorkerCount: Int,
    val pdfRendererPoolSize: Int,
    val useRgb565Previews: Boolean,
    val disableHeavyShaders: Boolean,
    val previewMaxEdgePx: Int,
    val recommendedDiskCacheBytes: Long,
    val recommendedMemoryCacheKb: Int
)

/**
 * Centralized hardware-aware performance governor for Android 8.0 (API 26) through Android 16 (API 36).
 * Computes multi-core concurrency budgets, low-RAM preview configurations, dynamic StatFs disk cache
 * caps, and performs safe orphan temp-file sweeping to keep older low-storage phones responsive.
 */
object PerformanceGovernor {

    private const val MB = 1024L * 1024L

    @Volatile
    private var activeTier: DevicePerformanceTier = DevicePerformanceTier.ALL_CORE_FAST

    @Volatile
    private var cachedProfile: HardwarePerformanceProfile? = null

    fun setActiveTier(tier: DevicePerformanceTier) {
        if (activeTier != tier) {
            activeTier = tier
            cachedProfile = null
        }
    }

    fun getActiveTier(): DevicePerformanceTier = activeTier

    /**
     * Pure JVM-testable profile solver. Guarantees multi-core execution (> 1 worker on multi-core CPUs)
     * while enforcing bounded in-flight RAM and dynamic storage ceilings on older devices.
     */
    fun resolveHardwareProfile(
        selectedTier: DevicePerformanceTier,
        cpuCores: Int,
        totalRamMb: Long,
        availableRamMb: Long,
        isLowRamDevice: Boolean,
        freeStorageMb: Long,
        thermalThrottled: Boolean = false,
        maxHeapBytes: Long = Runtime.getRuntime().maxMemory()
    ): HardwarePerformanceProfile {
        val safeCores = cpuCores.coerceAtLeast(1)
        val isConstrainedRam = isLowRamDevice || totalRamMb in 1L..3200L || maxHeapBytes <= 192L * MB
        val isMidRam = !isConstrainedRam && totalRamMb in 3201L..4600L

        val rawWorkers = when (selectedTier) {
            DevicePerformanceTier.ALL_CORE_FAST -> {
                if (thermalThrottled && safeCores > 2) {
                    max(2, (safeCores * 3) / 4)
                } else {
                    safeCores
                }
            }
            DevicePerformanceTier.BALANCED -> {
                if (safeCores <= 2) safeCores else (safeCores - 1).coerceIn(2, 8)
            }
            DevicePerformanceTier.LITE_ECO -> {
                if (safeCores <= 2) safeCores else max(2, safeCores / 2).coerceAtMost(4)
            }
            DevicePerformanceTier.AUTO -> {
                when {
                    thermalThrottled && safeCores > 2 -> max(2, safeCores / 2)
                    isConstrainedRam -> min(safeCores, 4).coerceAtLeast(min(2, safeCores))
                    else -> safeCores
                }
            }
        }
        val cpuWorkers = rawWorkers.coerceIn(1, 12)

        // Sharded PdfRenderer pool size: uses multiple concurrent native PDFium handles on multi-core CPUs,
        // bounded conservatively only on extreme sub-2GB RAM devices so parallel renders never OOM.
        val ramPdfPoolCap = when {
            isLowRamDevice || totalRamMb in 1L..2048L -> 3
            isConstrainedRam -> 4
            else -> 6
        }
        val pdfPoolSize = min(cpuWorkers, ramPdfPoolCap).coerceAtLeast(min(2, safeCores))

        val useRgb565 = when (selectedTier) {
            DevicePerformanceTier.LITE_ECO -> true
            DevicePerformanceTier.ALL_CORE_FAST -> isConstrainedRam
            DevicePerformanceTier.BALANCED -> isConstrainedRam || isMidRam
            DevicePerformanceTier.AUTO -> isConstrainedRam || isMidRam
        }

        val disableShaders = when (selectedTier) {
            DevicePerformanceTier.LITE_ECO -> true
            DevicePerformanceTier.AUTO -> isConstrainedRam || thermalThrottled
            DevicePerformanceTier.BALANCED -> isLowRamDevice || thermalThrottled
            DevicePerformanceTier.ALL_CORE_FAST -> isLowRamDevice
        }

        val previewMaxEdge = when {
            selectedTier == DevicePerformanceTier.LITE_ECO || isLowRamDevice -> 1080
            isConstrainedRam -> 1280
            isMidRam -> 1440
            else -> 1680
        }

        val diskCacheBytes = computeDynamicDiskCacheBytes(
            freeStorageMb = freeStorageMb,
            selectedTier = selectedTier
        )

        val memFraction = when {
            selectedTier == DevicePerformanceTier.LITE_ECO || isLowRamDevice -> 10
            isConstrainedRam -> 9
            else -> 7
        }
        val memCacheKb = BitmapCacheMath.computeMemoryCacheKb(
            maxMemoryBytes = maxHeapBytes,
            fractionDenominator = memFraction,
            minKb = 6 * 1024,
            maxKb = if (isConstrainedRam) 24 * 1024 else 64 * 1024
        )

        return HardwarePerformanceProfile(
            selectedTier = selectedTier,
            cpuCores = safeCores,
            totalRamMb = totalRamMb.coerceAtLeast(0L),
            availableRamMb = availableRamMb.coerceAtLeast(0L),
            isLowRamDevice = isLowRamDevice,
            freeStorageMb = freeStorageMb.coerceAtLeast(0L),
            thermalThrottled = thermalThrottled,
            cpuWorkerCount = cpuWorkers,
            pdfRendererPoolSize = pdfPoolSize,
            useRgb565Previews = useRgb565,
            disableHeavyShaders = disableShaders,
            previewMaxEdgePx = previewMaxEdge,
            recommendedDiskCacheBytes = diskCacheBytes,
            recommendedMemoryCacheKb = memCacheKb
        )
    }

    /**
     * Scales the disk bitmap LRU cache proportionally to free device storage (`StatFs`) so older
     * 16 GB / 32 GB phones never run out of space.
     */
    fun computeDynamicDiskCacheBytes(
        freeStorageMb: Long,
        selectedTier: DevicePerformanceTier = DevicePerformanceTier.ALL_CORE_FAST
    ): Long {
        val safeFreeMb = freeStorageMb.coerceAtLeast(0L)
        val tierCapMb = when (selectedTier) {
            DevicePerformanceTier.LITE_ECO -> 16L
            DevicePerformanceTier.BALANCED -> 32L
            DevicePerformanceTier.AUTO -> 36L
            DevicePerformanceTier.ALL_CORE_FAST -> 48L
        }
        val proportionalMb = when {
            safeFreeMb <= 256L -> 6L
            safeFreeMb <= 1024L -> 12L
            else -> (safeFreeMb * 3L) / 100L // 3% of available storage
        }
        return proportionalMb.coerceIn(6L, tierCapMb) * MB
    }

    /**
     * Zero-IPC / zero-disk-syscall profile accessor safe for Main-thread initialization and
     * Compose composition. Returns the cached hardware profile once warmed on IO, or computes
     * an immediate in-memory heap/CPU profile without touching ActivityManager, StatFs, or PowerManager.
     */
    fun currentProfileNonBlocking(): HardwarePerformanceProfile {
        cachedProfile?.let { if (it.selectedTier == activeTier) return it }
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val maxHeap = Runtime.getRuntime().maxMemory()
        val estTotalRamMb = (maxHeap / MB) * 4L
        return resolveHardwareProfile(
            selectedTier = activeTier,
            cpuCores = cores,
            totalRamMb = estTotalRamMb,
            availableRamMb = estTotalRamMb / 2L,
            isLowRamDevice = false,
            freeStorageMb = 2048L,
            thermalThrottled = false,
            maxHeapBytes = maxHeap
        )
    }

    fun currentProfile(context: Context? = null, forceRefresh: Boolean = false): HardwarePerformanceProfile {
        if (!forceRefresh) {
            cachedProfile?.let { if (it.selectedTier == activeTier) return it }
        }
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val maxHeap = Runtime.getRuntime().maxMemory()

        var totalRamMb = (maxHeap / MB) * 4L
        var availRamMb = totalRamMb / 2L
        var isLowRam = false
        var freeStorageMb = 2048L
        var thermalThrottled = false

        if (context != null) {
            val appCtx = context.applicationContext
            runCatching {
                val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                if (am != null) {
                    isLowRam = am.isLowRamDevice
                    val memInfo = ActivityManager.MemoryInfo()
                    am.getMemoryInfo(memInfo)
                    if (memInfo.totalMem > 0L) {
                        totalRamMb = memInfo.totalMem / MB
                    }
                    if (memInfo.availMem > 0L) {
                        availRamMb = memInfo.availMem / MB
                    }
                }
            }.onFailure { com.example.util.AppLogger.d("PerformanceGovernor", "Operation failed", it) }
            runCatching {
                val stat = StatFs(appCtx.cacheDir.absolutePath)
                freeStorageMb = stat.availableBytes / MB
            }.onFailure { com.example.util.AppLogger.d("PerformanceGovernor", "Operation failed", it) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    val status = pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE
                    thermalThrottled = status >= PowerManager.THERMAL_STATUS_SEVERE
                }.onFailure { com.example.util.AppLogger.d("PerformanceGovernor", "Operation failed", it) }
            }
        }

        return resolveHardwareProfile(
            selectedTier = activeTier,
            cpuCores = cores,
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            isLowRamDevice = isLowRam,
            freeStorageMb = freeStorageMb,
            thermalThrottled = thermalThrottled,
            maxHeapBytes = maxHeap
        ).also { cachedProfile = it }
    }

    /**
     * Sweeps orphaned temporary import/export/print artifacts in [Context.getCacheDir] without touching
     * any file in [protectedPaths] or recently modified within [minAgeMs]. Returns bytes reclaimed.
     */
    fun sweepOrphanedTempCaches(
        context: Context,
        protectedPaths: Set<String> = emptySet(),
        minAgeMs: Long = 20L * 60L * 1000L // 20 minutes grace window for active sessions
    ): Long {
        val cacheDir = context.applicationContext.cacheDir ?: return 0L
        val now = System.currentTimeMillis()
        val tempPrefixes = listOf(
            "temp_pdf_export_",
            "saf_export_",
            "qsave_",
            "export_",
            "print_pass_",
            "imported_",
            "imported_img_",
            "converted_doc_",
            "crop_source_",
            "sample_publication_"
        )
        val normalizedProtected = protectedPaths.mapNotNull { path ->
            runCatching { File(path).canonicalPath }.onFailure { com.example.util.AppLogger.d("PerformanceGovernor", "Operation failed", it) }.getOrNull()
        }.toHashSet()

        var freedBytes = 0L
        val entries = cacheDir.listFiles() ?: return 0L
        for (file in entries) {
            if (!file.isFile) continue
            val name = file.name
            if (tempPrefixes.none { name.startsWith(it) }) continue
            val canonical = runCatching { file.canonicalPath }.onFailure { com.example.util.AppLogger.d("PerformanceGovernor", "Operation failed", it) }.getOrNull()
            if (canonical != null && canonical in normalizedProtected) continue
            val ageMs = now - file.lastModified()
            if (minAgeMs > 0L && ageMs < minAgeMs) continue
            val len = file.length().coerceAtLeast(0L)
            if (runCatching { file.delete() }.onFailure { com.example.util.AppLogger.d("PerformanceGovernor", "Operation failed", it) }.getOrDefault(false)) {
                freedBytes += len
            }
        }
        return freedBytes
    }
}
