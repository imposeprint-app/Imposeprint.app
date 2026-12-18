package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.components.PageWeaverIcons

enum class BarCustomizerScope(val title: String, val subtitle: String) {
    HOME("Home Screen", "Main Menu Top Bar & Bottom Navigation"),
    WORKSPACE("Main Workspace", "Editor Top Bar & Imposition Quick Dock")
}

enum class WorkspaceBarCategory(val label: String) {
    EXPORT_OUTPUT("Export & Output"),
    NAVIGATION("Views & Display"),
    PREPRESS("Layout & Prepress"),
    PAGE_TOOLS("Page Manipulation"),
    SYSTEM("System & Settings")
}

/**
 * All customizable tools, action buttons, and dock controls available in the Main Workspace / Editor.
 */
enum class WorkspaceBarItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: WorkspaceBarCategory,
    val isTopBarAllowed: Boolean = true,
    val isBottomBarAllowed: Boolean = true
) {
    SETTINGS(
        id = "settings",
        title = "Studio Settings",
        subtitle = "Color themes, default layout mode, eco mode, and units",
        category = WorkspaceBarCategory.SYSTEM,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    FOCUS_MODE(
        id = "focus_mode",
        title = "Hide UI",
        subtitle = "Maximize sheet canvas view and hide secondary toolbars",
        category = WorkspaceBarCategory.NAVIGATION,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    DIRECT_PRINT(
        id = "direct_print",
        title = "Direct Print",
        subtitle = "One-tap direct printing via Android Print Manager",
        category = WorkspaceBarCategory.EXPORT_OUTPUT,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    UNDO_REDO(
        id = "undo_redo",
        title = "Undo / Redo",
        subtitle = "Twin action buttons to step backward or forward through changes",
        category = WorkspaceBarCategory.NAVIGATION,
        isTopBarAllowed = true,
        isBottomBarAllowed = false
    ),
    EXPORT(
        id = "export",
        title = "Export Document",
        subtitle = "High-res PDF export with crop marks, printer slugs and imposition",
        category = WorkspaceBarCategory.EXPORT_OUTPUT,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    LANGUAGE(
        id = "language",
        title = "Language",
        subtitle = "Switch in-app display language immediately",
        category = WorkspaceBarCategory.SYSTEM,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    MODE_SWITCH(
        id = "mode_switch",
        title = "Impose / OCR Switch",
        subtitle = "Toggle between visual imposition layout and OCR text extraction",
        category = WorkspaceBarCategory.NAVIGATION,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    REORDER(
        id = "reorder",
        title = "Organise Pages",
        subtitle = "Open the Page Organiser to reorder, swap, split spreads, and batch-edit pages",
        category = WorkspaceBarCategory.PAGE_TOOLS,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    SCAN_PAGES(
        id = "scan_pages",
        title = "Scan More Pages",
        subtitle = "Launch ML Kit camera scanner to capture additional pages",
        category = WorkspaceBarCategory.PAGE_TOOLS,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    BLEED_MARKS(
        id = "bleed_marks",
        title = "Bleed & Cut Marks",
        subtitle = "Configure crop lines, safe zone margins, and bleed offsets",
        category = WorkspaceBarCategory.PREPRESS,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    SAVINGS(
        id = "savings",
        title = "Paper & Eco Savings",
        subtitle = "Real-time eco impact, paper savings, and print run cost calculator",
        category = WorkspaceBarCategory.PREPRESS,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    CUSTOM_GRID(
        id = "custom_grid",
        title = "Custom Poster Grid",
        subtitle = "Configure custom NxM multi-sheet poster dimensions",
        category = WorkspaceBarCategory.PREPRESS,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    SAVE_DRAFT(
        id = "save_draft",
        title = "Save to Drafts",
        subtitle = "Save current progress as a draft in local storage",
        category = WorkspaceBarCategory.SYSTEM,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    NEW_DOCUMENT(
        id = "new_doc",
        title = "New Document",
        subtitle = "Start a fresh imposition document from file picker or camera",
        category = WorkspaceBarCategory.SYSTEM,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    LAYOUT_SHORTCUTS(
        id = "layout_shortcuts",
        title = "Layout Selector",
        subtitle = "Quick selector buttons for 1-Up, 2-Up, 4-Up, 8-Up, Booklet, and Tiling",
        category = WorkspaceBarCategory.PREPRESS,
        isTopBarAllowed = false,
        isBottomBarAllowed = true
    ),
    PAPER_PICKER(
        id = "paper_picker",
        title = "Paper Size Selector",
        subtitle = "Quick picker for standard sheet sizes (A4, Letter, Legal, A3, A5)",
        category = WorkspaceBarCategory.PREPRESS,
        isTopBarAllowed = false,
        isBottomBarAllowed = true
    ),
    ORIENTATION(
        id = "orientation",
        title = "Sheet Orientation",
        subtitle = "Toggle sheet orientation between Portrait, Landscape, and Auto",
        category = WorkspaceBarCategory.PREPRESS,
        isTopBarAllowed = false,
        isBottomBarAllowed = true
    ),
    ROTATE(
        id = "rotate",
        title = "Rotate Page",
        subtitle = "Rotate selected page 90 degrees clockwise",
        category = WorkspaceBarCategory.PAGE_TOOLS,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    CROP(
        id = "crop",
        title = "Crop Margins",
        subtitle = "Crop and trim margins for the selected page",
        category = WorkspaceBarCategory.PAGE_TOOLS,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    DUPLICATE(
        id = "duplicate",
        title = "Duplicate Page",
        subtitle = "Duplicate currently selected page into the publication",
        category = WorkspaceBarCategory.PAGE_TOOLS,
        isTopBarAllowed = false,
        isBottomBarAllowed = true
    ),
    DELETE(
        id = "delete",
        title = "Delete Page",
        subtitle = "Delete currently selected page",
        category = WorkspaceBarCategory.PAGE_TOOLS,
        isTopBarAllowed = false,
        isBottomBarAllowed = true
    ),
    INSERT_BLANK(
        id = "insert_blank",
        title = "Add Page",
        subtitle = "Open menu to scan with ML Kit, import PDFs/images, or insert a blank page",
        category = WorkspaceBarCategory.PAGE_TOOLS,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    CUSTOMIZE_BARS(
        id = "customize_bars",
        title = "Customize Bars",
        subtitle = "Open the menu & workspace bar customizer",
        category = WorkspaceBarCategory.SYSTEM,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    ),
    PDF_METADATA(
        id = "pdf_metadata",
        title = "PDF Metadata",
        subtitle = "Set document Title, Author & Keywords for generated PDFs",
        category = WorkspaceBarCategory.PREPRESS,
        isTopBarAllowed = true,
        isBottomBarAllowed = true
    );

    fun getIcon(): ImageVector = when (this) {
        EXPORT -> Icons.Default.FileUpload
        DIRECT_PRINT -> Icons.Default.Print
        UNDO_REDO -> Icons.AutoMirrored.Filled.Undo
        FOCUS_MODE -> Icons.Default.Visibility
        MODE_SWITCH -> Icons.Default.TextFields
        LANGUAGE -> Icons.Default.Translate
        SCAN_PAGES -> Icons.Default.CameraAlt
        BLEED_MARKS -> PageWeaverIcons.BleedCropMarks
        SAVINGS -> Icons.Default.Savings
        CUSTOM_GRID -> PageWeaverIcons.CustomGridMatrix
        SETTINGS -> Icons.Default.Tune
        SAVE_DRAFT -> Icons.Default.Save
        NEW_DOCUMENT -> Icons.Default.Add
        LAYOUT_SHORTCUTS -> PageWeaverIcons.FourUpGrid
        PAPER_PICKER -> Icons.Default.PictureAsPdf
        ORIENTATION -> androidx.compose.material.icons.Icons.Default.ScreenRotation
        ROTATE -> Icons.AutoMirrored.Filled.RotateRight
        CROP -> Icons.Default.Crop
        REORDER -> Icons.Default.FormatListNumbered
        DUPLICATE -> Icons.Default.ContentCopy
        DELETE -> Icons.Default.Delete
        INSERT_BLANK -> Icons.AutoMirrored.Filled.NoteAdd
        CUSTOMIZE_BARS -> Icons.Default.Dashboard
        PDF_METADATA -> Icons.Default.Description
    }

    companion object {
        fun fromId(id: String): WorkspaceBarItem? {
            if (id == "edit_pages") return null
            return values().firstOrNull { it.id == id }
        }

        val DEFAULT_TOP_BAR = listOf(
            SETTINGS.id,
            FOCUS_MODE.id,
            DIRECT_PRINT.id,
            UNDO_REDO.id,
            EXPORT.id,
            LANGUAGE.id
        )

        val DEFAULT_BOTTOM_BAR = listOf(
            LAYOUT_SHORTCUTS.id,
            PAPER_PICKER.id,
            ORIENTATION.id,
            ROTATE.id,
            CROP.id,
            REORDER.id,
            DUPLICATE.id,
            INSERT_BLANK.id,
            DELETE.id
        )
    }
}
