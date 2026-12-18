package com.example

import com.example.model.HomeBarItem
import com.example.model.WorkspaceBarItem
import com.example.ui.navigation.AppNavigationRoute
import com.example.ui.navigation.EditorActionCallbacks
import com.example.ui.navigation.EditorActionRouter
import com.example.ui.navigation.HomeActionCallbacks
import com.example.ui.navigation.HomeActionRouter
import com.example.util.BitmapCacheMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreArchitectureTest {

    @Test
    fun memoryCacheSize_respectsBoundsAndHeapFraction() {
        // 256 MB heap -> 1/8 = 32 MB = 32768 KB
        val mid = BitmapCacheMath.computeMemoryCacheKb(256L * 1024L * 1024L)
        assertEquals(32 * 1024, mid)

        // Very small 32 MB heap clamps at 8 MB floor
        val low = BitmapCacheMath.computeMemoryCacheKb(32L * 1024L * 1024L)
        assertEquals(8 * 1024, low)

        // Huge 2 GB heap clamps at 64 MB ceiling
        val high = BitmapCacheMath.computeMemoryCacheKb(2048L * 1024L * 1024L)
        assertEquals(64 * 1024, high)
    }

    @Test
    fun inSampleSize_computesPowerOfTwoDownsampling() {
        assertEquals(1, BitmapCacheMath.computeInSampleSize(400, 600, 420, 420))
        assertEquals(2, BitmapCacheMath.computeInSampleSize(800, 1000, 400, 400))
        assertEquals(4, BitmapCacheMath.computeInSampleSize(1600, 2000, 400, 400))
        assertEquals(8, BitmapCacheMath.computeInSampleSize(3200, 4000, 400, 400))
        assertEquals(1, BitmapCacheMath.computeInSampleSize(0, 0, 400, 400))
    }

    @Test
    fun diskEviction_removesOldestFilesUntilUnderCap() {
        val files = listOf(
            "oldest.jpg" to 20L,
            "second.jpg" to 25L,
            "third.jpg" to 30L,
            "newest.jpg" to 15L
        )
        // Total = 90, cap = 50 -> must evict oldest (20) + second (25) => remaining 45 <= 50
        val evicted = BitmapCacheMath.selectFilesToEvict(files, maxBytes = 50L)
        assertEquals(listOf("oldest.jpg", "second.jpg"), evicted)

        // Already under cap -> empty
        assertTrue(BitmapCacheMath.selectFilesToEvict(files, maxBytes = 100L).isEmpty())
    }

    @Test
    fun homeActionRouter_dispatchesAllKnownActionsAndRejectsUnknown() {
        val fired = mutableListOf<String>()
        val callbacks = HomeActionCallbacks(
            onSelectRecents = { fired.add("recents") },
            onSelectDrafts = { fired.add("drafts") },
            onOpenCreate = { fired.add("create") },
            onOpenSettings = { fired.add("settings") },
            onStartSearch = { fired.add("search") },
            onOpenFilter = { fired.add("filter") },
            onDirectPrint = { fired.add("print") },
            onOpenHandbook = { fired.add("handbook") },
            onOpenStorage = { fired.add("storage") },
            onScanDocument = { fired.add("scan") },
            onImportDocument = { fired.add("pdf") },
            onImportImages = { fired.add("photos") },
            onLoadSample = { fired.add("sample") },
            onStartBlankDocument = { fired.add("blank") },
            onOpenBarCustomizer = { fired.add("bars") }
        )

        HomeBarItem.values().forEach { item ->
            assertNotNull("Expected spec for ${item.id}", HomeActionRouter.specFor(item.id))
            assertTrue("Expected dispatch=true for ${item.id}", HomeActionRouter.dispatch(item.id, callbacks))
        }
        assertEquals(HomeBarItem.values().size, fired.size)

        assertNull(HomeActionRouter.specFor("non_existent_action"))
        assertFalse(HomeActionRouter.dispatch("non_existent_action", callbacks))
    }

    @Test
    fun editorActionRouter_routesBleedOrganiserCropGridMetadataDirectly() {
        val fired = mutableListOf<String>()
        val callbacks = EditorActionCallbacks(
            onOpenBleedMarks = { fired.add("bleed") },
            onOpenOrganiser = { fired.add("organise") },
            onOpenCrop = { fired.add("crop") },
            onOpenCustomGrid = { fired.add("grid") },
            onOpenPdfMetadata = { fired.add("metadata") },
            onOpenSettings = { fired.add("settings") }
        )

        assertTrue(EditorActionRouter.dispatch(WorkspaceBarItem.BLEED_MARKS.id, callbacks))
        assertTrue(EditorActionRouter.dispatch(WorkspaceBarItem.REORDER.id, callbacks))
        assertTrue(EditorActionRouter.dispatch(WorkspaceBarItem.CROP.id, callbacks))
        assertTrue(EditorActionRouter.dispatch(WorkspaceBarItem.CUSTOM_GRID.id, callbacks))
        assertTrue(EditorActionRouter.dispatch(WorkspaceBarItem.PDF_METADATA.id, callbacks))
        assertTrue(EditorActionRouter.dispatch(WorkspaceBarItem.SETTINGS.id, callbacks))
        assertFalse(EditorActionRouter.dispatch("unknown_editor_action", callbacks))

        assertEquals(listOf("bleed", "organise", "crop", "grid", "metadata", "settings"), fired)
    }

    @Test
    fun navigationRoutes_areDistinctNonBlankStrings() {
        assertTrue(AppNavigationRoute.HOME.isNotBlank())
        assertTrue(AppNavigationRoute.EDITOR.isNotBlank())
        assertTrue(AppNavigationRoute.HOME != AppNavigationRoute.EDITOR)
    }
}
