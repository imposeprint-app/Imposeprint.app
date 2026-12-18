package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.HomeBarItem
import com.example.model.WorkspaceBarItem
import com.example.ui.components.PageWeaverIcons

/**
 * Canonical Navigation Compose route IDs for Page Weaver.
 */
object AppNavigationRoute {
    const val HOME = "home_studio"
    const val EDITOR = "pdf_editor_studio"
}

/**
 * Single source of truth for Home bar action metadata & routing across
 * Material 3 Expressive, Liquid Glass, Portrait, and Landscape rails.
 */
data class HomeBarActionSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val isStrongHaptic: Boolean = false,
    val unselectedIcon: ImageVector = icon
)

data class HomeActionCallbacks(
    val onSelectRecents: () -> Unit = {},
    val onSelectDrafts: () -> Unit = {},
    val onOpenCreate: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onStartSearch: () -> Unit = {},
    val onOpenFilter: () -> Unit = {},
    val onDirectPrint: () -> Unit = {},
    val onOpenHandbook: () -> Unit = {},
    val onOpenStorage: () -> Unit = {},
    val onScanDocument: () -> Unit = {},
    val onImportDocument: () -> Unit = {},
    val onImportImages: () -> Unit = {},
    val onLoadSample: () -> Unit = {},
    val onStartBlankDocument: () -> Unit = {},
    val onOpenBarCustomizer: () -> Unit = {}
)

object HomeActionRouter {
    fun specFor(actionId: String): HomeBarActionSpec? = when (actionId) {
        HomeBarItem.TAB_RECENTS.id -> HomeBarActionSpec(actionId, "Recents", Icons.Filled.Home, "nav_tab_Recents", unselectedIcon = Icons.Outlined.Home)
        HomeBarItem.TAB_DRAFTS.id -> HomeBarActionSpec(actionId, "Drafts", PageWeaverIcons.FourUpGrid, "nav_tab_Drafts", unselectedIcon = PageWeaverIcons.FourUpGridOutlined)
        HomeBarItem.NEW_PROJECT_FAB.id -> HomeBarActionSpec(actionId, "Create", Icons.Default.Add, "floating_new_file_button", isStrongHaptic = true)
        HomeBarItem.SETTINGS.id -> HomeBarActionSpec(actionId, "Settings", Icons.Filled.Settings, "home_settings_button", unselectedIcon = Icons.Outlined.Settings)
        HomeBarItem.SEARCH.id -> HomeBarActionSpec(actionId, "Search", Icons.Default.Search, "home_bottom_search_button")
        HomeBarItem.FILTER_SORT.id -> HomeBarActionSpec(actionId, "Filter", Icons.Default.FilterList, "home_bottom_filter_button")
        HomeBarItem.DIRECT_PRINT.id -> HomeBarActionSpec(actionId, "Print", Icons.Filled.Print, "home_bottom_print_button")
        HomeBarItem.HANDBOOK.id -> HomeBarActionSpec(actionId, "Handbook", Icons.AutoMirrored.Filled.MenuBook, "home_bottom_handbook_button")
        HomeBarItem.STORAGE.id -> HomeBarActionSpec(actionId, "Storage", Icons.Default.Storage, "home_bottom_storage_button")
        HomeBarItem.SCAN_PAGES.id -> HomeBarActionSpec(actionId, "Scan", Icons.Filled.CameraAlt, "home_bottom_scan_button", isStrongHaptic = true)
        HomeBarItem.IMPORT_PDF.id -> HomeBarActionSpec(actionId, "PDF", Icons.Filled.PictureAsPdf, "home_bottom_pdf_button")
        HomeBarItem.IMPORT_PHOTOS.id -> HomeBarActionSpec(actionId, "Photos", Icons.Filled.Image, "home_bottom_photos_button")
        HomeBarItem.TRY_SAMPLE.id -> HomeBarActionSpec(actionId, "Sample", PageWeaverIcons.SamplePublication, "home_bottom_sample_button", isStrongHaptic = true)
        HomeBarItem.BLANK_DOC.id -> HomeBarActionSpec(actionId, "Blank", Icons.AutoMirrored.Filled.NoteAdd, "home_bottom_blank_button")
        HomeBarItem.CUSTOMIZE_BARS.id -> HomeBarActionSpec(actionId, "Bars", Icons.Filled.Dashboard, "home_bottom_customize_button", isStrongHaptic = true)
        else -> null
    }

    fun dispatch(actionId: String, callbacks: HomeActionCallbacks): Boolean {
        when (actionId) {
            HomeBarItem.TAB_RECENTS.id -> callbacks.onSelectRecents()
            HomeBarItem.TAB_DRAFTS.id -> callbacks.onSelectDrafts()
            HomeBarItem.NEW_PROJECT_FAB.id -> callbacks.onOpenCreate()
            HomeBarItem.SETTINGS.id -> callbacks.onOpenSettings()
            HomeBarItem.SEARCH.id -> callbacks.onStartSearch()
            HomeBarItem.FILTER_SORT.id -> callbacks.onOpenFilter()
            HomeBarItem.DIRECT_PRINT.id -> callbacks.onDirectPrint()
            HomeBarItem.HANDBOOK.id -> callbacks.onOpenHandbook()
            HomeBarItem.STORAGE.id -> callbacks.onOpenStorage()
            HomeBarItem.SCAN_PAGES.id -> callbacks.onScanDocument()
            HomeBarItem.IMPORT_PDF.id -> callbacks.onImportDocument()
            HomeBarItem.IMPORT_PHOTOS.id -> callbacks.onImportImages()
            HomeBarItem.TRY_SAMPLE.id -> callbacks.onLoadSample()
            HomeBarItem.BLANK_DOC.id -> callbacks.onStartBlankDocument()
            HomeBarItem.CUSTOMIZE_BARS.id -> callbacks.onOpenBarCustomizer()
            else -> return false
        }
        return true
    }
}

/**
 * Single source of truth for Workspace/Editor bar action dispatching across
 * Expressive Top Card, Expressive Landscape Top Bar, and Bottom Dock.
 */
data class EditorActionCallbacks(
    val onOpenOrganiser: () -> Unit = {},
    val onOpenCrop: () -> Unit = {},
    val onOpenBleedMarks: () -> Unit = {},
    val onOpenCustomGrid: () -> Unit = {},
    val onOpenSavings: () -> Unit = {},
    val onOpenBarCustomizer: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onToggleFocusMode: () -> Unit = {},
    val onToggleOcrMode: () -> Unit = {},
    val onScanPages: () -> Unit = {},
    val onOpenExport: () -> Unit = {},
    val onDirectPrint: () -> Unit = {},
    val onSaveDraft: () -> Unit = {},
    val onNewDocument: () -> Unit = {},
    val onRotatePage: () -> Unit = {},
    val onDuplicatePage: () -> Unit = {},
    val onDeletePage: () -> Unit = {},
    val onOpenPdfMetadata: () -> Unit = {}
)

object EditorActionRouter {
    fun dispatch(actionId: String, callbacks: EditorActionCallbacks): Boolean {
        when (actionId) {
            WorkspaceBarItem.REORDER.id -> callbacks.onOpenOrganiser()
            WorkspaceBarItem.CROP.id -> callbacks.onOpenCrop()
            WorkspaceBarItem.BLEED_MARKS.id -> callbacks.onOpenBleedMarks()
            WorkspaceBarItem.CUSTOM_GRID.id -> callbacks.onOpenCustomGrid()
            WorkspaceBarItem.SAVINGS.id -> callbacks.onOpenSavings()
            WorkspaceBarItem.CUSTOMIZE_BARS.id -> callbacks.onOpenBarCustomizer()
            WorkspaceBarItem.SETTINGS.id -> callbacks.onOpenSettings()
            WorkspaceBarItem.FOCUS_MODE.id -> callbacks.onToggleFocusMode()
            WorkspaceBarItem.MODE_SWITCH.id -> callbacks.onToggleOcrMode()
            WorkspaceBarItem.SCAN_PAGES.id -> callbacks.onScanPages()
            WorkspaceBarItem.EXPORT.id -> callbacks.onOpenExport()
            WorkspaceBarItem.DIRECT_PRINT.id -> callbacks.onDirectPrint()
            WorkspaceBarItem.SAVE_DRAFT.id -> callbacks.onSaveDraft()
            WorkspaceBarItem.NEW_DOCUMENT.id -> callbacks.onNewDocument()
            WorkspaceBarItem.ROTATE.id -> callbacks.onRotatePage()
            WorkspaceBarItem.DUPLICATE.id -> callbacks.onDuplicatePage()
            WorkspaceBarItem.DELETE.id -> callbacks.onDeletePage()
            WorkspaceBarItem.PDF_METADATA.id -> callbacks.onOpenPdfMetadata()
            else -> return false
        }
        return true
    }
}
