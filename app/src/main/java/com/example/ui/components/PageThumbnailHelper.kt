package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.model.PageItem
import com.example.util.PageBitmapCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads and caches a downsampled page thumbnail via [PageBitmapCache] (memory + disk LRU),
 * keyed by page id, rotation, and crop state so edits invalidate immediately without
 * uploading full-resolution bitmaps to the GPU on every scroll frame.
 */
@Composable
fun rememberCachedPageThumbnail(
    page: PageItem,
    maxDimPx: Int = 360
): ImageBitmap? {
    val context = LocalContext.current
    val cache = remember(context) { PageBitmapCache.getInstance(context) }
    val cropKey = page.cropRect?.let {
        "${it.leftPercent}_${it.topPercent}_${it.rightPercent}_${it.bottomPercent}"
    } ?: "full"
    val cacheKey = remember(page.id, page.rotationDegrees, cropKey, maxDimPx) {
        "${page.id}_r${page.rotationDegrees}_c$cropKey"
    }
    val memoryKey = remember(cacheKey, maxDimPx) {
        cache.keyForPage(cacheKey, "thumb_$maxDimPx")
    }

    val immediateMemoryBmp = remember(memoryKey) {
        cache.getFromMemory(memoryKey)?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    val loadedImageBitmap by produceState<ImageBitmap?>(
        initialValue = immediateMemoryBmp,
        key1 = memoryKey,
        key2 = page.isBlank,
        key3 = page.croppedBitmap
    ) {
        if (page.isBlank || page.bitmap.isRecycled) {
            value = null
            return@produceState
        }
        cache.getFromMemory(memoryKey)?.takeIf { !it.isRecycled }?.let { cached ->
            value = cached.asImageBitmap()
            return@produceState
        }
        val resolved: Bitmap? = withContext(Dispatchers.IO) {
            cache.get(memoryKey, reqWidth = maxDimPx, reqHeight = maxDimPx)
                ?: run {
                    val src = page.effectiveBitmap
                    if (src.isRecycled) null
                    else cache.putThumbnail(cacheKey, src, maxDimPx)
                }
        }
        value = resolved?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    return loadedImageBitmap
}

/**
 * Renders a cached thumbnail for [page] with a subtle fade-in and lightweight placeholder
 * when decoding asynchronously, avoiding UI jank on large documents.
 */
@Composable
fun CachedPageThumbnailImage(
    page: PageItem,
    contentDescription: String,
    modifier: Modifier = Modifier,
    maxDimPx: Int = 360,
    contentScale: ContentScale = ContentScale.Fit,
    placeholderColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    val imageBmp = rememberCachedPageThumbnail(page = page, maxDimPx = maxDimPx)
    val alpha by animateFloatAsState(
        targetValue = if (imageBmp != null) 1f else 0f,
        label = "cached_thumb_alpha"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (imageBmp == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(placeholderColor)
            )
        } else {
            Image(
                bitmap = imageBmp,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.alpha = alpha }
            )
        }
    }
}
