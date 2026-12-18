package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.model.CropRect
import com.example.model.PageItem

/**
 * Full-page, edge-to-edge single-screen crop studio powered by [FullScreenStudioDialog].
 * Uses native Android PdfRenderer for high-fidelity vector rendering of imported documents,
 * interactive multi-handle visual cropping, aspect ratio locks, rule-of-thirds guides, and instant live preview.
 */
@Composable
fun PageCropDialog(
    page: PageItem,
    pageIndex: Int,
    totalPages: Int,
    allPages: List<PageItem> = emptyList(),
    onPageSelected: (PageItem) -> Unit = {},
    onApplyCrop: (cropRect: CropRect, applyToAll: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    FullScreenStudioDialog(
        onDismissRequest = onDismiss
    ) { dismissAnimated ->
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Transparent
        ) {
            PdfPreviewCropComponent(
                page = page,
                allPagesCount = if (allPages.isNotEmpty()) allPages.size else totalPages,
                currentPageIndex = pageIndex,
                showBatchApply = totalPages > 1 || allPages.size > 1,
                onPageSelected = { idx ->
                    if (idx in allPages.indices) {
                        onPageSelected(allPages[idx])
                    }
                },
                onApplyCrop = { rect, applyAll ->
                    onApplyCrop(rect, applyAll)
                    dismissAnimated()
                },
                onCancel = { dismissAnimated() }
            )
        }
    }
}
