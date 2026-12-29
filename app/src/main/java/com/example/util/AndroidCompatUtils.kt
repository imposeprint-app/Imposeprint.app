package com.example.util

import android.app.Activity
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/**
 * Centralized Android 8.0 (API 26) through Android 16 (API 36+) compatibility,
 * safe launcher/intent dispatch, and memory-tier scaling utilities.
 */
object AndroidCompatUtils {

    const val MIN_SUPPORTED_API: Int = Build.VERSION_CODES.O // Android 8.0 (API 26)

    fun supportsScopedMediaStore(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt >= Build.VERSION_CODES.Q

    fun supportsWebpLossyLosslessApi(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt >= Build.VERSION_CODES.R

    fun supportsDynamicColor(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt >= Build.VERSION_CODES.S

    fun supportsHardwareBlur(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt >= Build.VERSION_CODES.S

    fun supportsAgslShaders(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt >= Build.VERSION_CODES.TIRAMISU

    fun supportsPredictiveBack(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt >= Build.VERSION_CODES.TIRAMISU

    /**
     * Maps Android [ComponentCallbacks2] trim memory levels (API 26–36) to the fraction of
     * in-memory bitmap cache that should be retained.
     * Works identically on Android 8–13 (running/background levels) and Android 14–16
     * (where TRIM_MEMORY_UI_HIDDEN and TRIM_MEMORY_BACKGROUND are the primary callbacks).
     */
    @Suppress("DEPRECATION")
    fun resolveRecommendedMemoryTrimFraction(trimLevel: Int): Float = when {
        trimLevel >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> 0.0f
        trimLevel >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> 0.15f
        trimLevel >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> 0.25f
        trimLevel >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> 0.35f
        trimLevel >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> 0.10f
        trimLevel >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> 0.30f
        trimLevel >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> 0.50f
        else -> 0.75f
    }

    /**
     * Selects a high-resolution sheet rasterization ceiling safe for the device's heap tier.
     * Keeps full 4500px print quality on modern devices while preventing OOM retries on
     * older Android 8–10 budget devices with constrained RAM.
     */
    fun resolveMaxRasterEdgeForHeap(maxHeapBytes: Long, isLowRamDevice: Boolean): Int {
        if (isLowRamDevice || maxHeapBytes <= 192L * 1024L * 1024L) return 3200
        if (maxHeapBytes <= 320L * 1024L * 1024L) return 3800
        return 4500
    }

    /**
     * Pure collision-free file naming helper for Android 8–9 app-scoped Quick Save.
     */
    fun buildUniqueFileName(
        existingNames: Set<String>,
        baseName: String,
        extension: String
    ): String {
        val cleanBase = PrepressRenderCommons.sanitizeFileName(baseName, fallback = "ImposePrint_Document")
        val cleanExt = extension.trim().trimStart('.').ifBlank { "pdf" }
        val candidate = "$cleanBase.$cleanExt"
        if (existingNames.none { it.equals(candidate, ignoreCase = true) }) {
            return candidate
        }
        var index = 1
        while (index < 10_000) {
            val numbered = "${cleanBase}_$index.$cleanExt"
            if (existingNames.none { it.equals(numbered, ignoreCase = true) }) {
                return numbered
            }
            index++
        }
        return "${cleanBase}_${System.currentTimeMillis()}.$cleanExt"
    }

    fun resolveUniqueFile(dir: File, baseName: String, extension: String): File {
        val existing = dir.listFiles()?.map { it.name }?.toSet().orEmpty()
        val uniqueName = buildUniqueFileName(existing, baseName, extension)
        return File(dir, uniqueName)
    }

    fun isLowRamDevice(context: Context): Boolean {
        val am = runCatching {
            context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        }.onFailure { com.example.util.AppLogger.d("AndroidCompatUtils", "Operation failed", it) }.getOrNull()
        return am?.isLowRamDevice == true
    }

    fun findActivity(context: Context): Activity? {
        var ctx: Context? = context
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
        return null
    }

    fun isActivityAlive(context: Context): Boolean {
        val activity = findActivity(context) ?: return true
        return !activity.isFinishing && !activity.isDestroyed
    }

    fun sharedExportsDir(context: Context): File =
        File(context.cacheDir, "shared_exports").apply { if (!exists()) mkdirs() }

    fun safeFileProviderUri(context: Context, file: File): Uri? {
        return runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }.onFailure {
            AppLogger.d("AndroidCompatUtils", "Failed creating FileProvider URI for ${file.name}", it)
        }.getOrNull()
    }

    /**
     * Launches an ActivityResultLauncher safely across Android 8–16 OEM ROMs.
     * Prevents uncaught ActivityNotFoundException / SecurityException / IllegalStateException
     * crashes when a stripped device lacks a document or photo picker handler, or when
     * invoked during Activity teardown.
     */
    fun safeLaunchActivityResult(
        context: Context,
        fallbackMessage: String = "No compatible file picker found on this device.",
        onError: ((String) -> Unit)? = null,
        launchBlock: () -> Unit
    ): Boolean {
        if (!isActivityAlive(context)) return false
        return try {
            launchBlock()
            true
        } catch (_: ActivityNotFoundException) {
            val localized = LocaleHelper.translate(fallbackMessage)
            onError?.invoke(localized) ?: showShortToastSafe(context, localized)
            false
        } catch (_: SecurityException) {
            val localized = LocaleHelper.translate("Storage picker permission was denied by the system.")
            onError?.invoke(localized) ?: showShortToastSafe(context, localized)
            false
        } catch (_: IllegalStateException) {
            false
        } catch (_: Throwable) {
            val localized = LocaleHelper.translate(fallbackMessage)
            onError?.invoke(localized) ?: showShortToastSafe(context, localized)
            false
        }
    }

    fun safeStartActivity(
        context: Context,
        intent: Intent,
        chooserTitle: String? = null,
        fallbackMessage: String? = null
    ): Boolean {
        return try {
            val activity = findActivity(context)?.takeUnless { it.isFinishing || it.isDestroyed }
            val launcherContext = activity ?: context.applicationContext
            val targetIntent = if (chooserTitle != null) {
                Intent.createChooser(intent, chooserTitle)
            } else {
                intent
            }
            if (activity == null) {
                targetIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launcherContext.startActivity(targetIntent)
            true
        } catch (_: Throwable) {
            if (!fallbackMessage.isNullOrBlank()) {
                showShortToastSafe(context, LocaleHelper.translate(fallbackMessage))
            }
            false
        }
    }

    private fun showShortToastSafe(context: Context, message: String) {
        runCatching {
            Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
        }.onFailure { com.example.util.AppLogger.d("AndroidCompatUtils", "Operation failed", it) }
    }
}
