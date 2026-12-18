package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import com.example.model.BackgroundInfographicConfig
import com.example.model.BackgroundInfographicImageFit
import com.example.model.BackgroundInfographicStyle
import com.example.model.BackgroundInfographicTarget
import com.example.model.BackgroundInfographicTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

val LocalBackgroundInfographicConfig = compositionLocalOf { BackgroundInfographicConfig.DEFAULT }

private const val CUSTOM_BG_DIR_NAME = "infographic_backgrounds"
private const val MAX_CUSTOM_BG_DIMENSION_PX = 1440
private const val TWO_PI = (2.0 * PI).toFloat()

/**
 * Lightweight single-slot in-memory cache for the active custom background ImageBitmap.
 * Eliminates disk reads & decode jank when navigating between Home, Editor, and Settings.
 */
internal object CustomInfographicBitmapCache {
    private data class Entry(val key: String, val bitmap: ImageBitmap)

    @Volatile
    private var cached: Entry? = null

    fun get(path: String, lastModified: Long): ImageBitmap? {
        val current = cached ?: return null
        return if (current.key == "$path#$lastModified") current.bitmap else null
    }

    fun put(path: String, lastModified: Long, bitmap: ImageBitmap) {
        cached = Entry("$path#$lastModified", bitmap)
    }

    fun clear() {
        cached = null
    }
}

/**
 * Returns true if [path] points to an existing readable file on disk.
 */
fun customInfographicFileExists(path: String?): Boolean {
    if (path.isNullOrBlank()) return false
    return runCatching { File(path).let { it.exists() && it.isFile && it.length() > 0L } }.getOrDefault(false)
}

/**
 * Copies, EXIF-orients, and safely downsamples a user-selected image from the Android Photo Picker
 * into private app storage using fast WebP encoding so it persists reliably and loads instantly.
 */
suspend fun importCustomInfographicImage(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val dir = File(context.filesDir, CUSTOM_BG_DIR_NAME).apply { mkdirs() }

        val exifOrientation: Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }
            }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        } else {
            ExifInterface.ORIENTATION_NORMAL
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        var sampleSize = 1
        val maxOrig = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxOrig / sampleSize > MAX_CUSTOM_BG_DIMENSION_PX) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@runCatching null

        val oriented = applyExifOrientationAndCap(decoded, exifOrientation, MAX_CUSTOM_BG_DIMENSION_PX)
        if (oriented !== decoded && !decoded.isRecycled) {
            decoded.recycle()
        }

        val outFile = File(dir, "custom_infographic_${System.currentTimeMillis()}.webp")
        try {
            val compressFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            FileOutputStream(outFile).use { fos ->
                oriented.compress(compressFormat, 88, fos)
            }
            CustomInfographicBitmapCache.put(outFile.absolutePath, outFile.lastModified(), oriented.asImageBitmap())
        } catch (e: Throwable) {
            if (!oriented.isRecycled) oriented.recycle()
            throw e
        }

        dir.listFiles()?.forEach { file ->
            if (file.absolutePath != outFile.absolutePath) {
                runCatching { file.delete() }
            }
        }
        outFile.absolutePath
    }.getOrNull()
}

private fun applyExifOrientationAndCap(source: Bitmap, orientation: Int, maxDimPx: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
    }

    val maxSide = maxOf(source.width, source.height)
    if (maxSide > maxDimPx) {
        val ratio = maxDimPx.toFloat() / maxSide.toFloat()
        matrix.postScale(ratio, ratio)
    }

    if (matrix.isIdentity) return source
    return runCatching {
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }.getOrDefault(source)
}

/**
 * Deletes an imported custom background image file if it lives in app storage
 * and clears the in-memory cache.
 */
fun deleteCustomInfographicImage(path: String?) {
    CustomInfographicBitmapCache.clear()
    if (path.isNullOrBlank()) return
    runCatching {
        val file = File(path)
        if (file.exists() && file.parentFile?.name == CUSTOM_BG_DIR_NAME) {
            file.delete()
        }
    }
}

/**
 * Renders Page Weaver's configured ambient background layer (Circles, Rings, Mesh, Grid,
 * Particles, Snow, Space, Lava Lamp, or a user-imported Custom Image) with zero-recomposition
 * draw-phase animation and pre-allocated geometry.
 */
@Composable
fun PageWeaverInfographicBackdrop(
    target: BackgroundInfographicTarget,
    modifier: Modifier = Modifier,
    configOverride: BackgroundInfographicConfig? = null,
    telemetry: BackgroundInfographicTelemetry = BackgroundInfographicTelemetry.SAMPLE,
    compactThumbnail: Boolean = false
) {
    val config = (configOverride ?: LocalBackgroundInfographicConfig.current).sanitized()
    if (!config.shouldRenderOn(target)) return

    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isDark = LocalIsDarkTheme.current
    val liquidPreset = LocalLiquidGlowPreset.current
    val liquidPalette = remember(liquidPreset) { getMeshGlowPalette(liquidPreset) }
    val reducedMotion = rememberIsReducedMotionEnabled()
    val speedScale = rememberAnimationSpeedScale()

    val themeBackground = if (isLiquid) liquidPalette.baseBackground else MaterialTheme.colorScheme.background
    val customBgColor = config.tonalGlowBackgroundColor?.let { Color(it) }
    val effectiveBgColor = customBgColor ?: themeBackground
    val isEffectiveBgDark = isColorDarkForContrast(effectiveBgColor, fallbackDark = if (isLiquid) !isLightTone else isDark)

    val primaryColor = if (isLiquid) liquidPalette.primary else MaterialTheme.colorScheme.primary
    val secondaryColor = if (isLiquid) liquidPalette.secondary else MaterialTheme.colorScheme.secondary
    val tertiaryColor = if (isLiquid) liquidPalette.accent else MaterialTheme.colorScheme.tertiary
    val neutralInk = if (isEffectiveBgDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)

    val rawGlowColor = Color(config.tonalGlowColor)
    val glowHarmony = remember(rawGlowColor, effectiveBgColor, isEffectiveBgDark, config.tonalGlowIntensity) {
        computeTonalGlowHarmony(
            rawGlow = rawGlowColor,
            bgColor = effectiveBgColor,
            isBgDark = isEffectiveBgDark,
            intensity = config.tonalGlowIntensity
        )
    }

    val rawAccentA = when {
        config.tintWithTheme && config.tonalGlowEnabled ->
            androidx.compose.ui.graphics.lerp(primaryColor, glowHarmony.primaryGlow, 0.58f)
        config.tintWithTheme -> primaryColor
        else -> neutralInk
    }
    val rawAccentB = when {
        config.tintWithTheme && config.tonalGlowEnabled ->
            androidx.compose.ui.graphics.lerp(secondaryColor, glowHarmony.secondaryGlow, 0.58f)
        config.tintWithTheme -> secondaryColor
        else -> neutralInk.copy(alpha = 0.72f)
    }
    val rawAccentC = when {
        config.tintWithTheme && config.tonalGlowEnabled ->
            androidx.compose.ui.graphics.lerp(tertiaryColor, glowHarmony.coreLiftGlow, 0.50f)
        config.tintWithTheme -> tertiaryColor
        else -> neutralInk.copy(alpha = 0.54f)
    }

    val accentA = ensureInfographicContrast(rawAccentA, effectiveBgColor, neutralInk)
    val accentB = ensureInfographicContrast(rawAccentB, effectiveBgColor, neutralInk)
    val accentC = ensureInfographicContrast(rawAccentC, effectiveBgColor, neutralInk)

    val shouldAnimate = !compactThumbnail && config.animateMotion && !reducedMotion && speedScale > 0f
    val phaseState: State<Float> = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "bg_infographic_motion")
        val durationMs = (22000f * speedScale.coerceIn(0.5f, 1.5f)).toInt().coerceIn(11000, 34000)
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "bg_infographic_phase"
        )
    } else {
        remember { mutableFloatStateOf(0.28f) }
    }

    val glowPaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val glowMatrix = remember { Matrix() }
    val glowStops = remember { floatArrayOf(0f, 0.26f, 0.54f, 0.80f, 1f) }
    val glowShaders = remember(glowHarmony) {
        arrayOf(
            android.graphics.RadialGradient(
                0f, 0f, 1f,
                intArrayOf(
                    glowHarmony.primaryGlow.copy(alpha = glowHarmony.primaryAlpha).toArgb(),
                    glowHarmony.primaryGlow.copy(alpha = glowHarmony.primaryAlpha * 0.72f).toArgb(),
                    glowHarmony.primaryGlow.copy(alpha = glowHarmony.primaryAlpha * 0.34f).toArgb(),
                    glowHarmony.primaryGlow.copy(alpha = glowHarmony.primaryAlpha * 0.10f).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                glowStops,
                android.graphics.Shader.TileMode.CLAMP
            ),
            android.graphics.RadialGradient(
                0f, 0f, 1f,
                intArrayOf(
                    glowHarmony.secondaryGlow.copy(alpha = glowHarmony.secondaryAlpha).toArgb(),
                    glowHarmony.secondaryGlow.copy(alpha = glowHarmony.secondaryAlpha * 0.68f).toArgb(),
                    glowHarmony.secondaryGlow.copy(alpha = glowHarmony.secondaryAlpha * 0.30f).toArgb(),
                    glowHarmony.secondaryGlow.copy(alpha = glowHarmony.secondaryAlpha * 0.09f).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                glowStops,
                android.graphics.Shader.TileMode.CLAMP
            ),
            android.graphics.RadialGradient(
                0f, 0f, 1f,
                intArrayOf(
                    glowHarmony.coreLiftGlow.copy(alpha = glowHarmony.coreAlpha).toArgb(),
                    glowHarmony.coreLiftGlow.copy(alpha = glowHarmony.coreAlpha * 0.66f).toArgb(),
                    glowHarmony.coreLiftGlow.copy(alpha = glowHarmony.coreAlpha * 0.28f).toArgb(),
                    glowHarmony.coreLiftGlow.copy(alpha = glowHarmony.coreAlpha * 0.08f).toArgb(),
                    android.graphics.Color.TRANSPARENT
                ),
                glowStops,
                android.graphics.Shader.TileMode.CLAMP
            )
        )
    }

    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (config.tonalGlowEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        if (w <= 1f || h <= 1f) {
                            return@drawWithCache onDrawBehind { }
                        }
                        val maxDim = maxOf(w, h)
                        val washBrush = if (glowHarmony.washAlpha > 0.004f) {
                            Brush.linearGradient(
                                colors = listOf(
                                    glowHarmony.primaryGlow.copy(alpha = glowHarmony.washAlpha),
                                    Color.Transparent,
                                    glowHarmony.secondaryGlow.copy(alpha = glowHarmony.washAlpha * 0.85f)
                                ),
                                start = Offset.Zero,
                                end = Offset(w, h)
                            )
                        } else {
                            null
                        }

                        onDrawBehind {
                            if (customBgColor != null) {
                                drawRect(color = customBgColor)
                            }
                            if (config.tonalGlowIntensity > 0.005f) {
                                if (washBrush != null) {
                                    drawRect(brush = washBrush)
                                }
                                val angle = phaseState.value * TWO_PI
                                val nativeCanvas = drawContext.canvas.nativeCanvas

                                fun drawOrb(idx: Int, cx: Float, cy: Float, radius: Float) {
                                    val r = radius.coerceAtLeast(16f)
                                    val shader = glowShaders[idx]
                                    glowMatrix.setScale(r, r)
                                    glowMatrix.postTranslate(cx, cy)
                                    shader.setLocalMatrix(glowMatrix)
                                    glowPaint.shader = shader
                                    nativeCanvas.drawCircle(cx, cy, r, glowPaint)
                                }

                                // 1. Soft upper-left primary ambient glow
                                drawOrb(
                                    idx = 0,
                                    cx = w * (0.24f + 0.06f * cos(angle)),
                                    cy = h * (0.22f + 0.05f * sin(angle)),
                                    radius = maxDim * 0.68f
                                )
                                // 2. Complementary lower-right tonal balance
                                drawOrb(
                                    idx = 1,
                                    cx = w * (0.78f - 0.06f * sin(angle)),
                                    cy = h * (0.78f + 0.05f * cos(angle)),
                                    radius = maxDim * 0.72f
                                )
                                // 3. Soft inner breath lift (keeps natural tonal depth without harsh neon spots)
                                drawOrb(
                                    idx = 2,
                                    cx = w * (0.64f + 0.05f * cos(angle * 0.85f + 1.4f)),
                                    cy = h * (0.34f + 0.06f * sin(angle * 0.85f + 0.9f)),
                                    radius = maxDim * 0.50f
                                )
                            }
                        }
                    }
            )
        }

        if (config.style == BackgroundInfographicStyle.CUSTOM_IMAGE && config.hasValidCustomImage) {
            CustomImageInfographicLayer(
                config = config,
                modifier = Modifier.fillMaxSize()
            )
        } else if (config.style != BackgroundInfographicStyle.NONE && config.style != BackgroundInfographicStyle.CUSTOM_IMAGE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(config.opacity)
                    .drawWithCache {
                        if (size.width <= 1f || size.height <= 1f) {
                            return@drawWithCache onDrawBehind { }
                        }

                        val scale = config.scale
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f

                        // Pre-build style draw lambda with cached strokes/seeds; reads phaseState.value ONLY in draw phase
                        val renderer: DrawScope.(Float) -> Unit = when (config.style) {
                            BackgroundInfographicStyle.CIRCLES -> buildCirclesRenderer(size, accentA, accentB, accentC, compactThumbnail)
                            BackgroundInfographicStyle.RINGS -> buildRingsRenderer(size, accentA, accentB, accentC, compactThumbnail)
                            BackgroundInfographicStyle.MESH -> buildMeshRenderer(size, accentA, accentB, accentC, compactThumbnail)
                            BackgroundInfographicStyle.GRID -> buildGridRenderer(size, accentA, accentB, neutralInk, compactThumbnail)
                            BackgroundInfographicStyle.PARTICLES -> buildParticlesRenderer(size, accentA, accentB, accentC, compactThumbnail)
                            BackgroundInfographicStyle.SNOW -> buildSnowRenderer(size, accentA, neutralInk, isEffectiveBgDark, compactThumbnail)
                            BackgroundInfographicStyle.SPACE -> buildSpaceRenderer(size, accentA, accentB, accentC, neutralInk, compactThumbnail)
                            BackgroundInfographicStyle.LAVA_LAMP -> buildLavaLampRenderer(size, accentA, accentB, accentC, compactThumbnail)
                            else -> ({ _ -> })
                        }

                        onDrawBehind {
                            val phase = phaseState.value
                            if (scale == 1f) {
                                renderer(phase)
                            } else {
                                withTransform({
                                    scale(scaleX = scale, scaleY = scale, pivot = Offset(cx, cy))
                                }) {
                                    renderer(phase)
                                }
                            }
                        }
                    }
            )
        }
    }
}

private data class TonalGlowHarmony(
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val coreLiftGlow: Color,
    val primaryAlpha: Float,
    val secondaryAlpha: Float,
    val washAlpha: Float,
    val coreAlpha: Float,
    val isBgDark: Boolean
)

private fun isColorDarkForContrast(color: Color, fallbackDark: Boolean): Boolean {
    if (color.alpha <= 0.05f) return fallbackDark
    val luma = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
    return luma < 0.44f
}

private fun ensureInfographicContrast(fg: Color, bg: Color, fallbackInk: Color): Color {
    val fgLuma = 0.2126f * fg.red + 0.7152f * fg.green + 0.0722f * fg.blue
    val bgLuma = 0.2126f * bg.red + 0.7152f * bg.green + 0.0722f * bg.blue
    val diff = kotlin.math.abs(fgLuma - bgLuma)
    return if (diff < 0.18f) {
        androidx.compose.ui.graphics.lerp(fg, fallbackInk, 0.46f)
    } else {
        fg
    }
}

private fun computeTonalGlowHarmony(
    rawGlow: Color,
    bgColor: Color,
    isBgDark: Boolean,
    intensity: Float
): TonalGlowHarmony {
    val clamped = intensity.coerceIn(0f, 1f)
    val curved = clamped * (0.65f + 0.35f * clamped)

    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(
        android.graphics.Color.rgb(
            (rawGlow.red * 255f).toInt().coerceIn(0, 255),
            (rawGlow.green * 255f).toInt().coerceIn(0, 255),
            (rawGlow.blue * 255f).toInt().coerceIn(0, 255)
        ),
        hsv
    )

    // Keep low-saturation neutrals pure while gently tempering ultra-neon chromas for natural blending
    val baseSat = if (hsv[1] < 0.16f) {
        hsv[1]
    } else {
        (hsv[1] * if (isBgDark) 0.84f else 0.72f).coerceIn(0.16f, if (isBgDark) 0.80f else 0.74f)
    }
    val baseVal = if (isBgDark) {
        hsv[2].coerceIn(0.38f, 0.84f)
    } else {
        hsv[2].coerceIn(0.54f, 0.92f)
    }

    val tunedPrimary = Color.hsv(hsv[0], baseSat, baseVal)
    val analogHue = (hsv[0] + 28f) % 360f
    val analogSat = (baseSat * 0.88f).coerceIn(0f, 1f)
    val analogVal = (baseVal * 0.94f).coerceIn(0.25f, 0.95f)
    val tunedSecondary = Color.hsv(analogHue, analogSat, analogVal)

    val primaryGlow = androidx.compose.ui.graphics.lerp(tunedPrimary, bgColor, if (isBgDark) 0.16f else 0.14f)
    val secondaryGlow = androidx.compose.ui.graphics.lerp(tunedSecondary, bgColor, if (isBgDark) 0.22f else 0.18f)
    val coreLiftGlow = androidx.compose.ui.graphics.lerp(primaryGlow, Color.White, if (isBgDark) 0.26f else 0.34f)

    return TonalGlowHarmony(
        primaryGlow = primaryGlow,
        secondaryGlow = secondaryGlow,
        coreLiftGlow = coreLiftGlow,
        primaryAlpha = (if (isBgDark) 0.38f else 0.30f) * curved,
        secondaryAlpha = (if (isBgDark) 0.28f else 0.23f) * curved,
        washAlpha = (if (isBgDark) 0.18f else 0.14f) * curved,
        coreAlpha = (if (isBgDark) 0.20f else 0.16f) * curved,
        isBgDark = isBgDark
    )
}

@Composable
private fun CustomImageInfographicLayer(
    config: BackgroundInfographicConfig,
    modifier: Modifier = Modifier
) {
    val path = config.customImagePath ?: return
    val fileStamp = remember(path) { runCatching { File(path).lastModified() }.getOrDefault(0L) }
    val cachedImmediate = remember(path, fileStamp) { CustomInfographicBitmapCache.get(path, fileStamp) }

    val imageBitmap: ImageBitmap? by produceState(
        initialValue = cachedImmediate,
        key1 = path,
        key2 = fileStamp
    ) {
        if (cachedImmediate != null) {
            value = cachedImmediate
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (!file.exists() || !file.isFile) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > MAX_CUSTOM_BG_DIMENSION_PX) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()?.also { loaded ->
                    CustomInfographicBitmapCache.put(path, fileStamp, loaded)
                }
            }.getOrNull()
        }
    }

    val bmp = imageBitmap ?: return
    val softenedFilter = remember(config.tintWithTheme) {
        if (config.tintWithTheme) {
            val desat = ColorMatrix().apply { setToSaturation(0.26f) }
            ColorFilter.colorMatrix(desat)
        } else {
            null
        }
    }

    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (config.imageFit == BackgroundInfographicImageFit.TILE) {
            val tiledBrush = remember(bmp) {
                ShaderBrush(ImageShader(bmp, TileMode.Repeated, TileMode.Repeated))
            }
            val tileScale = config.scale
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(config.opacity)
                    .drawWithCache {
                        onDrawBehind {
                            withTransform({
                                scale(scaleX = tileScale, scaleY = tileScale, pivot = Offset.Zero)
                            }) {
                                drawRect(
                                    brush = tiledBrush,
                                    size = Size(size.width / tileScale, size.height / tileScale),
                                    colorFilter = softenedFilter
                                )
                            }
                        }
                    }
            )
        } else {
            val contentScale = when (config.imageFit) {
                BackgroundInfographicImageFit.COVER -> ContentScale.Crop
                BackgroundInfographicImageFit.CONTAIN -> ContentScale.Fit
                BackgroundInfographicImageFit.TILE -> ContentScale.Crop
            }
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = contentScale,
                colorFilter = softenedFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(config.opacity)
            )
        }
    }
}

private data class AmbientSeed(
    val x: Float,
    val y: Float,
    val radiusFrac: Float,
    val driftX: Float,
    val driftY: Float,
    val freqX: Float,
    val freqY: Float,
    val phaseOffset: Float,
    val colorSlot: Int,
    val fillAlpha: Float
)

/** Deterministic fast hash in [0f, 1f) for consistent organic scatter across frames. */
private fun hash01(seed: Int): Float {
    var x = seed * 73856093 xor (seed shl 13) xor 0x5bd1e995
    x = (x xor (x ushr 15)) * 0x2c1b3c6d
    x = x xor (x ushr 12)
    return ((x and 0x7FFFFFFF) % 10000) / 10000f
}

/**
 * 1. CIRCLES: Layered soft floating translucent & hairline-rimmed circles.
 */
private fun buildCirclesRenderer(
    size: Size,
    accentA: Color,
    accentB: Color,
    accentC: Color,
    compact: Boolean
): DrawScope.(Float) -> Unit {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val rimStroke = Stroke(width = if (compact) 1.1f else 1.8f)

    val specs = listOf(
        AmbientSeed(0.18f, 0.22f, 0.24f, 0.045f, 0.035f, 1f, 1f, 0.0f, 0, 0.34f),
        AmbientSeed(0.82f, 0.18f, 0.19f, 0.040f, 0.045f, 1f, 2f, 1.3f, 1, 0.30f),
        AmbientSeed(0.68f, 0.56f, 0.27f, 0.050f, 0.030f, 1f, 1f, 2.4f, 2, 0.26f),
        AmbientSeed(0.24f, 0.72f, 0.21f, 0.035f, 0.040f, 2f, 1f, 3.7f, 1, 0.32f),
        AmbientSeed(0.50f, 0.36f, 0.13f, 0.055f, 0.050f, 1f, 2f, 4.9f, 0, 0.42f),
        AmbientSeed(0.86f, 0.80f, 0.16f, 0.040f, 0.035f, 2f, 1f, 0.8f, 0, 0.36f),
        AmbientSeed(0.12f, 0.48f, 0.11f, 0.030f, 0.045f, 1f, 1f, 2.9f, 2, 0.44f),
        AmbientSeed(0.44f, 0.86f, 0.14f, 0.045f, 0.030f, 1f, 2f, 5.1f, 1, 0.34f)
    )
    val activeSpecs = if (compact) specs.take(5) else specs

    return { phase ->
        val angle = phase * TWO_PI
        activeSpecs.forEach { s ->
            val color = when (s.colorSlot) {
                0 -> accentA
                1 -> accentB
                else -> accentC
            }
            val cx = w * (s.x + s.driftX * cos(angle * s.freqX + s.phaseOffset))
            val cy = h * (s.y + s.driftY * sin(angle * s.freqY + s.phaseOffset))
            val r = unit * s.radiusFrac
            drawCircle(color = color.copy(alpha = s.fillAlpha), radius = r, center = Offset(cx, cy))
            drawCircle(color = color.copy(alpha = (s.fillAlpha + 0.32f).coerceAtMost(0.9f)), radius = r, center = Offset(cx, cy), style = rimStroke)
        }
    }
}

/**
 * 2. RINGS: Concentric luminous geometric rings with gentle breathing ripple & orbital dashes.
 */
private fun buildRingsRenderer(
    size: Size,
    accentA: Color,
    accentB: Color,
    accentC: Color,
    compact: Boolean
): DrawScope.(Float) -> Unit {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val thickStroke = Stroke(width = if (compact) 1.6f else 2.6f)
    val midStroke = Stroke(width = if (compact) 1.1f else 1.7f)
    val dashStroke = Stroke(
        width = if (compact) 0.9f else 1.4f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(if (compact) 4f else 10f, if (compact) 4f else 8f), 0f)
    )

    data class RingCluster(val x: Float, val y: Float, val baseR: Float, val count: Int, val color: Color, val phaseShift: Float)
    val clusters = listOf(
        RingCluster(0.76f, 0.24f, unit * 0.12f, if (compact) 3 else 5, accentA, 0.0f),
        RingCluster(0.22f, 0.72f, unit * 0.14f, if (compact) 3 else 5, accentB, 2.1f),
        RingCluster(0.54f, 0.50f, unit * 0.09f, if (compact) 2 else 3, accentC, 4.2f)
    )

    return { phase ->
        val angle = phase * TWO_PI
        clusters.forEach { c ->
            val center = Offset(
                w * (c.x + 0.025f * cos(angle + c.phaseShift)),
                h * (c.y + 0.025f * sin(angle + c.phaseShift))
            )
            for (i in 0 until c.count) {
                val pulse = 1f + 0.045f * sin(angle * 2f + c.phaseShift - i * 0.55f)
                val radius = c.baseR * (0.75f + i * 0.62f) * pulse
                val ringAlpha = (0.85f - i * 0.14f).coerceAtLeast(0.20f)
                val stroke = when {
                    i == 0 -> thickStroke
                    i == c.count - 1 -> dashStroke
                    else -> midStroke
                }
                drawCircle(
                    color = c.color.copy(alpha = ringAlpha),
                    radius = radius,
                    center = center,
                    style = stroke
                )
            }
        }
    }
}

/**
 * 3. MESH: Soft luminous multi-node organic gradient mesh waves.
 */
private fun buildMeshRenderer(
    size: Size,
    accentA: Color,
    accentB: Color,
    accentC: Color,
    compact: Boolean
): DrawScope.(Float) -> Unit {
    val w = size.width
    val h = size.height
    val maxDim = maxOf(w, h)

    val blobs = listOf(
        AmbientSeed(0.20f, 0.24f, 0.58f, 0.14f, 0.10f, 1f, 1f, 0.0f, 0, 0.88f),
        AmbientSeed(0.82f, 0.28f, 0.54f, 0.12f, 0.12f, 1f, 1f, 1.8f, 1, 0.82f),
        AmbientSeed(0.52f, 0.62f, 0.60f, 0.14f, 0.12f, 1f, 1f, 3.3f, 2, 0.78f),
        AmbientSeed(0.22f, 0.84f, 0.48f, 0.10f, 0.10f, 1f, 1f, 4.7f, 1, 0.72f),
        AmbientSeed(0.84f, 0.82f, 0.50f, 0.12f, 0.10f, 1f, 1f, 2.6f, 0, 0.76f)
    )
    val activeBlobs = if (compact) blobs.take(3) else blobs
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val matrix = Matrix()
    val stops = floatArrayOf(0f, 0.48f, 1f)
    val blobShaders = activeBlobs.map { b ->
        val color = when (b.colorSlot) {
            0 -> accentA
            1 -> accentB
            else -> accentC
        }
        android.graphics.RadialGradient(
            0f,
            0f,
            1f,
            intArrayOf(
                color.copy(alpha = b.fillAlpha).toArgb(),
                color.copy(alpha = b.fillAlpha * 0.42f).toArgb(),
                android.graphics.Color.TRANSPARENT
            ),
            stops,
            android.graphics.Shader.TileMode.CLAMP
        )
    }

    return { phase ->
        val angle = phase * TWO_PI
        val nativeCanvas = drawContext.canvas.nativeCanvas
        for (i in activeBlobs.indices) {
            val b = activeBlobs[i]
            val cx = w * (b.x + b.driftX * cos(angle + b.phaseOffset))
            val cy = h * (b.y + b.driftY * sin(angle + b.phaseOffset))
            val radius = (maxDim * b.radiusFrac).coerceAtLeast(16f)
            val shader = blobShaders[i]
            matrix.setScale(radius, radius)
            matrix.postTranslate(cx, cy)
            shader.setLocalMatrix(matrix)
            paint.shader = shader
            nativeCanvas.drawCircle(cx, cy, radius, paint)
        }
    }
}

/**
 * 4. GRID: Precision architectural studio grid with glowing intersections and subtle wave highlight.
 */
private fun buildGridRenderer(
    size: Size,
    accentA: Color,
    accentB: Color,
    ink: Color,
    compact: Boolean
): DrawScope.(Float) -> Unit {
    val w = size.width
    val h = size.height
    val step = if (compact) (min(w, h) * 0.24f).coerceIn(10f, 18f) else (min(w, h) * 0.095f).coerceIn(32f, 58f)
    val cols = (w / step).toInt() + 1
    val rows = (h / step).toInt() + 1
    val lineStrokeW = if (compact) 0.9f else 1.1f

    // Pre-build batched major and minor grid paths once per layout size
    val minorPath = Path()
    val majorPath = Path()
    for (c in 0..cols) {
        val x = c * step
        val target = if (c % 4 == 0) majorPath else minorPath
        target.moveTo(x, 0f)
        target.lineTo(x, h)
    }
    for (r in 0..rows) {
        val y = r * step
        val target = if (r % 4 == 0) majorPath else minorPath
        target.moveTo(0f, y)
        target.lineTo(w, y)
    }
    val minorStroke = Stroke(width = lineStrokeW)
    val majorStroke = Stroke(width = lineStrokeW * 1.4f)
    val minorColor = ink.copy(alpha = 0.26f)
    val majorColor = accentA.copy(alpha = 0.56f)

    return { phase ->
        val sweepPos = (phase * 1.6f - 0.3f) * (w + h)
        drawPath(path = minorPath, color = minorColor, style = minorStroke)
        drawPath(path = majorPath, color = majorColor, style = majorStroke)

        // Intersection dots with subtle sweeping wave illumination
        val dotBaseR = if (compact) 1.5f else 2.4f
        for (c in 0..cols) {
            val x = c * step
            for (r in 0..rows) {
                val y = r * step
                val isMajor = c % 4 == 0 && r % 4 == 0
                val distToWave = kotlin.math.abs((x + y) - sweepPos)
                val waveBoost = (1f - (distToWave / (step * 4.5f))).coerceIn(0f, 1f)
                if (isMajor || waveBoost > 0.15f) {
                    val color = if (waveBoost > 0.35f) accentB else accentA
                    val alpha = (0.35f + waveBoost * 0.65f).coerceIn(0.25f, 1f)
                    drawCircle(
                        color = color.copy(alpha = alpha),
                        radius = dotBaseR * (1f + waveBoost * 0.7f),
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}

/**
 * 5. PARTICLES: Floating multi-depth particles with delicate constellation connector lines.
 */
private fun buildParticlesRenderer(
    size: Size,
    accentA: Color,
    accentB: Color,
    accentC: Color,
    compact: Boolean
): DrawScope.(Float) -> Unit {
    val w = size.width
    val h = size.height
    val count = if (compact) 14 else 36
    val connectDist = if (compact) min(w, h) * 0.36f else min(w, h) * 0.24f

    data class ParticleSeed(
        val x0: Float,
        val y0: Float,
        val speedY: Float,
        val swayAmp: Float,
        val swayPhase: Float,
        val radius: Float,
        val colorSlot: Int
    )

    val seeds = List(count) { i ->
        ParticleSeed(
            x0 = hash01(i * 17 + 3),
            y0 = hash01(i * 31 + 11),
            speedY = 0.5f + hash01(i * 43 + 7) * 1.5f,
            swayAmp = 0.025f + hash01(i * 59 + 13) * 0.045f,
            swayPhase = hash01(i * 71 + 19) * TWO_PI,
            radius = if (compact) (1.6f + hash01(i * 83 + 5) * 2.2f) else (2.4f + hash01(i * 83 + 5) * 4.6f),
            colorSlot = i % 3
        )
    }

    val xs = FloatArray(count)
    val ys = FloatArray(count)

    return { phase ->
        val angle = phase * TWO_PI
        for (i in 0 until count) {
            val s = seeds[i]
            val rawY = (s.y0 - phase * s.speedY) % 1f
            val ny = if (rawY < 0f) rawY + 1f else rawY
            val nx = (s.x0 + s.swayAmp * sin(angle + s.swayPhase)).coerceIn(0.02f, 0.98f)
            xs[i] = nx * w
            ys[i] = ny * h
        }

        // Draw subtle constellation links between nearby particles
        for (i in 0 until count) {
            for (j in i + 1 until count) {
                val dx = xs[i] - xs[j]
                val dy = ys[i] - ys[j]
                if (kotlin.math.abs(dx) < connectDist && kotlin.math.abs(dy) < connectDist) {
                    val dist = hypot(dx, dy)
                    if (dist < connectDist) {
                        val lineAlpha = (1f - dist / connectDist) * 0.45f
                        drawLine(
                            color = accentA.copy(alpha = lineAlpha),
                            start = Offset(xs[i], ys[i]),
                            end = Offset(xs[j], ys[j]),
                            strokeWidth = if (compact) 0.8f else 1.2f
                        )
                    }
                }
            }
        }

        // Draw particles with soft glow halo
        for (i in 0 until count) {
            val s = seeds[i]
            val color = when (s.colorSlot) {
                0 -> accentA
                1 -> accentB
                else -> accentC
            }
            val pos = Offset(xs[i], ys[i])
            drawCircle(color = color.copy(alpha = 0.24f), radius = s.radius * 2.1f, center = pos)
            drawCircle(color = color.copy(alpha = 0.92f), radius = s.radius, center = pos)
        }
    }
}

/**
 * 6. SNOW: Serene multi-depth falling snowflakes & soft frost bokeh drifting with wind sway.
 */
private fun buildSnowRenderer(
    size: Size,
    accentA: Color,
    neutralInk: Color,
    isDarkBg: Boolean,
    compact: Boolean
): DrawScope.(Float) -> Unit {
    val w = size.width
    val h = size.height
    val count = if (compact) 18 else 46
    val flakeColor = if (isDarkBg) Color.White else accentA.copy(alpha = 0.85f)
    val rimColor = if (isDarkBg) accentA.copy(alpha = 0.45f) else neutralInk.copy(alpha = 0.35f)

    data class FlakeSeed(
        val x0: Float,
        val y0: Float,
        val fallSpeed: Float,
        val swayAmp: Float,
        val swayPhase: Float,
        val radius: Float,
        val alpha: Float,
        val isCrystal: Boolean
    )

    val flakes = List(count) { i ->
        val depth = hash01(i * 23 + 9) // 0 = far tiny flake, 1 = near bokeh flake
        FlakeSeed(
            x0 = hash01(i * 19 + 1),
            y0 = hash01(i * 37 + 5),
            fallSpeed = 1f + (depth * 2f).toInt().toFloat(), // Integer speeds wrap seamlessly at phase = 0..1!
            swayAmp = 0.02f + depth * 0.045f,
            swayPhase = hash01(i * 61 + 17) * TWO_PI,
            radius = if (compact) (1.4f + depth * 2.4f) else (2.0f + depth * 5.6f),
            alpha = 0.36f + depth * 0.56f,
            isCrystal = i % 5 == 0 && !compact
        )
    }

    return { phase ->
        val angle = phase * TWO_PI
        flakes.forEach { f ->
            val ny = (f.y0 + phase * f.fallSpeed) % 1f
            val nx = ((f.x0 + f.swayAmp * sin(angle * f.fallSpeed + f.swayPhase)) % 1f + 1f) % 1f
            val center = Offset(nx * w, ny * h)

            // Soft bokeh halo
            drawCircle(
                color = flakeColor.copy(alpha = f.alpha * 0.28f),
                radius = f.radius * 1.9f,
                center = center
            )
            // Core flake
            drawCircle(
                color = flakeColor.copy(alpha = f.alpha),
                radius = f.radius,
                center = center
            )
            // Occasional crisp 6-point frost star cross for near flakes
            if (f.isCrystal) {
                val arm = f.radius * 1.65f
                for (k in 0..2) {
                    val rad = (k * 60f) * (PI / 180.0)
                    val dx = (arm * cos(rad)).toFloat()
                    val dy = (arm * sin(rad)).toFloat()
                    drawLine(
                        color = rimColor.copy(alpha = f.alpha * 0.85f),
                        start = Offset(center.x - dx, center.y - dy),
                        end = Offset(center.x + dx, center.y + dy),
                        strokeWidth = 1.2f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

/**
 * 7. SPACE: Deep starfield with twinkling stars, twin nebula clouds, orbital ring & shooting star glint.
 */
private fun buildSpaceRenderer(
    size: Size,
    accentA: Color,
    accentB: Color,
    accentC: Color,
    neutralInk: Color,
    compact: Boolean
): DrawScope.(Float) -> Unit {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val starCount = if (compact) 22 else 58

    data class StarSeed(
        val x: Float,
        val y: Float,
        val radius: Float,
        val twinkleFreq: Float,
        val twinkleOffset: Float,
        val isHeroStar: Boolean
    )

    val stars = List(starCount) { i ->
        val sizeRand = hash01(i * 41 + 3)
        StarSeed(
            x = hash01(i * 13 + 7) * w,
            y = hash01(i * 29 + 11) * h,
            radius = if (compact) (0.9f + sizeRand * 1.5f) else (1.1f + sizeRand * 2.6f),
            twinkleFreq = 2f + (i % 4),
            twinkleOffset = hash01(i * 53 + 19) * TWO_PI,
            isHeroStar = sizeRand > 0.82f
        )
    }

    val orbitStroke = Stroke(width = if (compact) 0.9f else 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f)))
    val nebPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val nebMatrix = Matrix()
    val nebStops = floatArrayOf(0f, 0.5f, 1f)
    val neb1Shader = android.graphics.RadialGradient(
        0f, 0f, 1f,
        intArrayOf(
            accentC.copy(alpha = 0.42f).toArgb(),
            accentA.copy(alpha = 0.16f).toArgb(),
            android.graphics.Color.TRANSPARENT
        ),
        nebStops,
        android.graphics.Shader.TileMode.CLAMP
    )
    val neb2Shader = android.graphics.RadialGradient(
        0f, 0f, 1f,
        intArrayOf(
            accentB.copy(alpha = 0.36f).toArgb(),
            accentA.copy(alpha = 0.12f).toArgb(),
            android.graphics.Color.TRANSPARENT
        ),
        nebStops,
        android.graphics.Shader.TileMode.CLAMP
    )
    val neb1R = (unit * 0.52f).coerceAtLeast(20f)
    val neb2R = (unit * 0.48f).coerceAtLeast(20f)
    val orbitR = unit * 0.44f
    val orbitCenter = Offset(w * 0.85f, h * 0.18f)

    return { phase ->
        val angle = phase * TWO_PI
        val nativeCanvas = drawContext.canvas.nativeCanvas

        // Twin subtle nebula glow clouds (reused unit RadialGradient + Matrix)
        val neb1X = w * (0.28f + 0.04f * cos(angle))
        val neb1Y = h * (0.28f + 0.03f * sin(angle))
        nebMatrix.setScale(neb1R, neb1R)
        nebMatrix.postTranslate(neb1X, neb1Y)
        neb1Shader.setLocalMatrix(nebMatrix)
        nebPaint.shader = neb1Shader
        nativeCanvas.drawCircle(neb1X, neb1Y, neb1R, nebPaint)

        val neb2X = w * (0.76f - 0.04f * sin(angle))
        val neb2Y = h * (0.72f + 0.03f * cos(angle))
        nebMatrix.setScale(neb2R, neb2R)
        nebMatrix.postTranslate(neb2X, neb2Y)
        neb2Shader.setLocalMatrix(nebMatrix)
        nebPaint.shader = neb2Shader
        nativeCanvas.drawCircle(neb2X, neb2Y, neb2R, nebPaint)

        // Subtle curved planetary orbit arc
        drawCircle(
            color = accentA.copy(alpha = 0.34f),
            radius = orbitR,
            center = orbitCenter,
            style = orbitStroke
        )
        val satAngle = angle + 2.4f
        drawCircle(
            color = accentB.copy(alpha = 0.85f),
            radius = if (compact) 2.2f else 4.2f,
            center = Offset(
                orbitCenter.x + orbitR * cos(satAngle),
                orbitCenter.y + orbitR * sin(satAngle)
            )
        )

        // Twinkling stars
        stars.forEach { st ->
            val twinkle = 0.40f + 0.60f * (0.5f + 0.5f * sin(angle * st.twinkleFreq + st.twinkleOffset))
            val pos = Offset(st.x, st.y)
            drawCircle(
                color = neutralInk.copy(alpha = twinkle),
                radius = st.radius,
                center = pos
            )
            if (st.isHeroStar) {
                val flare = st.radius * (if (compact) 2.2f else 3.2f) * (0.75f + 0.25f * twinkle)
                drawLine(
                    color = accentA.copy(alpha = twinkle * 0.72f),
                    start = Offset(st.x - flare, st.y),
                    end = Offset(st.x + flare, st.y),
                    strokeWidth = if (compact) 0.8f else 1.2f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentA.copy(alpha = twinkle * 0.72f),
                    start = Offset(st.x, st.y - flare),
                    end = Offset(st.x, st.y + flare),
                    strokeWidth = if (compact) 0.8f else 1.2f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Occasional diagonal shooting star streak (allocation-free multi-segment taper)
        if (!compact) {
            val meteorWindow = (phase * 3f) % 1f
            if (meteorWindow < 0.24f) {
                val t = meteorWindow / 0.24f
                val headX = w * (0.15f + t * 0.55f)
                val headY = h * (0.12f + t * 0.28f)
                val tailLen = unit * 0.14f
                val tailX = headX - tailLen
                val tailY = headY - tailLen * 0.5f
                val midX = (headX + tailX) * 0.5f
                val midY = (headY + tailY) * 0.5f
                val fade = sin(t * PI.toFloat())
                drawLine(
                    color = accentA.copy(alpha = fade * 0.30f),
                    start = Offset(tailX, tailY),
                    end = Offset(midX, midY),
                    strokeWidth = 1.4f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentA.copy(alpha = fade * 0.85f),
                    start = Offset(midX, midY),
                    end = Offset(headX, headY),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * 8. LAVA LAMP: Smooth, glossy rising & merging organic lava blobs with inner specular highlights.
 */
private fun buildLavaLampRenderer(
    size: Size,
    accentA: Color,
    accentB: Color,
    accentC: Color,
    compact: Boolean
): DrawScope.(Float) -> Unit {
    val w = size.width
    val h = size.height
    val unit = min(w, h)

    data class LavaBlob(
        val xCenter: Float,
        val xWobble: Float,
        val yBase: Float,
        val yTravel: Float,
        val radiusXFrac: Float,
        val radiusYFrac: Float,
        val freq: Float,
        val phaseShift: Float,
        val colorSlot: Int
    )

    val blobs = listOf(
        LavaBlob(0.28f, 0.05f, 0.52f, 0.34f, 0.22f, 0.28f, 1f, 0.0f, 0),
        LavaBlob(0.72f, 0.06f, 0.48f, 0.36f, 0.24f, 0.30f, 1f, 2.2f, 1),
        LavaBlob(0.50f, 0.08f, 0.54f, 0.32f, 0.20f, 0.26f, 2f, 4.1f, 2),
        LavaBlob(0.20f, 0.04f, 0.78f, 0.18f, 0.18f, 0.20f, 1f, 1.1f, 1),
        LavaBlob(0.78f, 0.05f, 0.22f, 0.18f, 0.17f, 0.21f, 1f, 3.5f, 0),
        LavaBlob(0.46f, 0.06f, 0.28f, 0.24f, 0.14f, 0.18f, 2f, 5.2f, 0),
        LavaBlob(0.60f, 0.05f, 0.80f, 0.16f, 0.16f, 0.19f, 1f, 0.7f, 2)
    )
    val activeBlobs = if (compact) blobs.take(4) else blobs
    val slotColors = arrayOf(accentA, accentB, accentC)
    val lavaPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val lavaMatrix = Matrix()
    val auraStops = floatArrayOf(0f, 1f)
    val bodyStops = floatArrayOf(0f, 0.55f, 1f)
    val auraShaders = Array(3) { i ->
        android.graphics.RadialGradient(
            0f, 0f, 1f,
            intArrayOf(slotColors[i].copy(alpha = 0.42f).toArgb(), android.graphics.Color.TRANSPARENT),
            auraStops,
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    val bodyShaders = Array(3) { i ->
        val c = slotColors[i]
        android.graphics.RadialGradient(
            0f, 0f, 1f,
            intArrayOf(
                c.copy(alpha = 0.92f).toArgb(),
                c.copy(alpha = 0.62f).toArgb(),
                c.copy(alpha = 0.18f).toArgb()
            ),
            bodyStops,
            android.graphics.Shader.TileMode.CLAMP
        )
    }

    return { phase ->
        val angle = phase * TWO_PI
        val nativeCanvas = drawContext.canvas.nativeCanvas
        activeBlobs.forEach { b ->
            val slot = b.colorSlot.coerceIn(0, 2)
            val cx = w * (b.xCenter + b.xWobble * sin(angle * b.freq + b.phaseShift))
            val cy = h * (b.yBase + b.yTravel * sin(angle * b.freq + b.phaseShift * 0.7f))
            // Organic stretch/squash breathing as the lava blob rises & falls
            val stretch = 1f + 0.12f * cos(angle * 2f + b.phaseShift)
            val rx = (unit * b.radiusXFrac) / stretch
            val ry = (unit * b.radiusYFrac) * stretch

            // Outer soft glow aura
            val glowR = maxOf(rx, ry) * 1.45f
            val auraShader = auraShaders[slot]
            lavaMatrix.setScale(glowR, glowR)
            lavaMatrix.postTranslate(cx, cy)
            auraShader.setLocalMatrix(lavaMatrix)
            lavaPaint.shader = auraShader
            nativeCanvas.drawCircle(cx, cy, glowR, lavaPaint)

            // Glossy organic blob body
            val bodyR = (maxOf(rx, ry) * 1.25f).coerceAtLeast(1f)
            val bodyShader = bodyShaders[slot]
            lavaMatrix.setScale(bodyR, bodyR)
            lavaMatrix.postTranslate(cx - rx * 0.22f, cy - ry * 0.22f)
            bodyShader.setLocalMatrix(lavaMatrix)
            lavaPaint.shader = bodyShader
            nativeCanvas.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, lavaPaint)

            // Subtle top-left specular highlight inside the blob
            drawOval(
                color = Color.White.copy(alpha = 0.24f),
                topLeft = Offset(cx - rx * 0.48f, cy - ry * 0.56f),
                size = Size(rx * 0.58f, ry * 0.36f)
            )
        }
    }
}
