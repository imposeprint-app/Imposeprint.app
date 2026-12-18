package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.components.PageWeaverIcons

enum class HomeBarItemCategory(val label: String) {
    NAVIGATION("Navigation"),
    PREPRESS("Prepress & Tools"),
    CREATION("Quick Create"),
    SYSTEM("System & Controls")
}

/**
 * All configurable action items and shortcuts available for the Main Menu Top Bar and Bottom Bar.
 */
enum class HomeBarItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: HomeBarItemCategory,
    val isTopBarAllowed: Boolean = true,
    val isBottomBarAllowed: Boolean = true
) {
    SEARCH(
        id = "search",
        title = "Search Projects",
        subtitle = "Instant live search filter across recents and saved drafts",
        category = HomeBarItemCategory.NAVIGATION,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    FILTER_SORT(
        id = "filter_sort",
        title = "Filter & Sort",
        subtitle = "Dropdown menu for categories (Booklets, N-Up) and sort orders",
        category = HomeBarItemCategory.NAVIGATION,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    DIRECT_PRINT(
        id = "direct_print",
        title = "Direct Print",
        subtitle = "One-tap direct print dialog for latest document or sample",
        category = HomeBarItemCategory.PREPRESS,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    HANDBOOK(
        id = "handbook",
        title = "Prepress Handbook",
        subtitle = "Terminology, paper sizes, and imposition binding glossary",
        category = HomeBarItemCategory.PREPRESS,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    STORAGE(
        id = "storage",
        title = "Storage Breakdown",
        subtitle = "View and clean PDF render cache, thumbnails, and temp files",
        category = HomeBarItemCategory.SYSTEM,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    SCAN_PAGES(
        id = "scan",
        title = "Scan Document",
        subtitle = "Camera document capture with auto-crop and image enhancement",
        category = HomeBarItemCategory.CREATION,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    IMPORT_PDF(
        id = "import_pdf",
        title = "Import PDF",
        subtitle = "File picker to load an external PDF into the imposition editor",
        category = HomeBarItemCategory.CREATION,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    IMPORT_PHOTOS(
        id = "import_photos",
        title = "Import Photos",
        subtitle = "Select multiple photos from gallery to compose publication pages",
        category = HomeBarItemCategory.CREATION,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    TRY_SAMPLE(
        id = "try_sample",
        title = "Sample Booklet",
        subtitle = "Instantly load the pre-configured sample booklet project",
        category = HomeBarItemCategory.CREATION,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    BLANK_DOC(
        id = "blank_doc",
        title = "Blank Canvas",
        subtitle = "Start a fresh imposition document with clean blank pages",
        category = HomeBarItemCategory.CREATION,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    CUSTOMIZE_BARS(
        id = "customize_bars",
        title = "Customize Bars",
        subtitle = "Manage shortcuts and tools in the top bar and bottom bar",
        category = HomeBarItemCategory.SYSTEM,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    SETTINGS(
        id = "settings",
        title = "Studio Settings",
        subtitle = "Color themes, default layout mode, eco mode, and units",
        category = HomeBarItemCategory.SYSTEM,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    // Bottom bar navigation items:
    TAB_RECENTS(
        id = "tab_recents",
        title = "Recents Tab",
        subtitle = "Switch view to exported PDF imposition publications",
        category = HomeBarItemCategory.NAVIGATION,
        isTopBarAllowed = false,
        isBottomBarAllowed = true
    ),
    NEW_PROJECT_FAB(
        id = "new_project_fab",
        title = "New Project (+)",
        subtitle = "Center action button to open the full New Project creation sheet",
        category = HomeBarItemCategory.CREATION,
        isTopBarAllowed = false,
        isBottomBarAllowed = true
    ),
    TAB_DRAFTS(
        id = "tab_drafts",
        title = "Drafts Tab",
        subtitle = "Switch view to in-progress auto-saved project drafts",
        category = HomeBarItemCategory.NAVIGATION,
        isTopBarAllowed = false,
        isBottomBarAllowed = true
    );

    fun getIcon(): ImageVector = when (this) {
        SEARCH -> Icons.Default.Search
        FILTER_SORT -> Icons.Default.FilterList
        DIRECT_PRINT -> Icons.Default.Print
        HANDBOOK -> Icons.AutoMirrored.Filled.MenuBook
        STORAGE -> Icons.Default.Storage
        SCAN_PAGES -> Icons.Default.CameraAlt
        IMPORT_PDF -> Icons.Default.PictureAsPdf
        IMPORT_PHOTOS -> Icons.Default.Image
        TRY_SAMPLE -> PageWeaverIcons.SamplePublication
        BLANK_DOC -> Icons.AutoMirrored.Filled.NoteAdd
        CUSTOMIZE_BARS -> Icons.Default.Dashboard
        SETTINGS -> Icons.Default.Tune
        TAB_RECENTS -> Icons.Default.History
        NEW_PROJECT_FAB -> Icons.Default.Add
        TAB_DRAFTS -> Icons.Default.Drafts
    }

    companion object {
        fun fromId(id: String): HomeBarItem? = values().firstOrNull { it.id == id }

        val DEFAULT_TOP_BAR: List<String> = listOf(
            SEARCH.id,
            SETTINGS.id
        )

        val DEFAULT_BOTTOM_BAR: List<String> = listOf(
            TAB_RECENTS.id,
            NEW_PROJECT_FAB.id,
            TAB_DRAFTS.id
        )

        val ALL_TOP_BAR_OPTIONS: List<HomeBarItem> = values().filter { it.isTopBarAllowed }
        val ALL_BOTTOM_BAR_OPTIONS: List<HomeBarItem> = values().filter { it.isBottomBarAllowed }
    }
}
