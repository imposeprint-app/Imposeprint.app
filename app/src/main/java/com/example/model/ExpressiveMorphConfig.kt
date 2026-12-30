package com.example.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Distinct UI regions across the Main Workspace and app that users can selectively block
 * from Material 3 Expressive dynamic shape morphing.
 */
enum class ExpressiveMorphUiSection(
    val id: String,
    val label: String,
    val description: String
) {
    TOP_BAR(
        id = "top_bar",
        label = "Top Action Bar",
        description = "Back, Edit, toolbar icons & Export button"
    ),
    MODE_SWITCHER(
        id = "mode_switcher",
        label = "Mode Switcher",
        description = "Impose Layout & Read / Edit Text pills"
    ),
    PAGES_STRIP(
        id = "pages_strip",
        label = "Pages Strip",
        description = "Pages toggle & Add Page controls"
    ),
    BOTTOM_DOCK(
        id = "bottom_dock",
        label = "Bottom Quick Dock",
        description = "Action chips, Margins & quick page tools"
    ),
    LAYOUT_TILES(
        id = "layout_tiles",
        label = "Layout & Paper Tiles",
        description = "1-in-1, 2-in-1, 4-in-1, Booklet & Paper tiles"
    ),
    EDIT_CONTROLS(
        id = "edit_controls",
        label = "Workspace Edit Controls",
        description = "Edit floating bar & Add Palette drawer buttons"
    ),
    DIALOGS_AND_OTHER(
        id = "dialogs_other",
        label = "Menus & Other Buttons",
        description = "Studio sheets, popups & secondary controls"
    );

    companion object {
        fun fromId(raw: String): ExpressiveMorphUiSection? =
            entries.firstOrNull { it.id == raw }

        fun forWorkspaceModule(moduleId: WorkspaceModuleId): ExpressiveMorphUiSection? = when (moduleId) {
            WorkspaceModuleId.TOP_HEADER -> TOP_BAR
            WorkspaceModuleId.MODE_SWITCHER -> MODE_SWITCHER
            WorkspaceModuleId.PAGES_STRIP -> PAGES_STRIP
            WorkspaceModuleId.BOTTOM_DOCK -> BOTTOM_DOCK
            WorkspaceModuleId.SHEET_CANVAS -> null
        }

        /**
         * Maps any button's [elementKey] to its owning UI section automatically so section-level
         * blocking works everywhere without fragile manual wiring.
         */
        fun inferFromElementKey(elementKey: String): ExpressiveMorphUiSection {
            val k = elementKey.lowercase()
            return when {
                k.startsWith("top_") ||
                    k.startsWith("landscape_top_") ||
                    k == "landscape_export" ||
                    k == "floating_restore_edit_btn" -> TOP_BAR

                k.startsWith("mode_") || k.startsWith("landscape_mode_") -> MODE_SWITCHER
                k.startsWith("pages_strip_") -> PAGES_STRIP
                k.startsWith("dock_tile_") -> LAYOUT_TILES
                k == "dock_margins_btn" || k.startsWith("bottom_") -> BOTTOM_DOCK
                k.startsWith("edit_bar_") || k.startsWith("palette_") -> EDIT_CONTROLS
                else -> DIALOGS_AND_OTHER
            }
        }
    }
}

/**
 * Catalog entry describing an individual UI button that users can explicitly block or allow
 * from dynamic shape morphing.
 */
data class ExpressiveMorphButtonEntry(
    val key: String,
    val label: String,
    val section: ExpressiveMorphUiSection
)

/**
 * Persistent user policy controlling Material 3 Expressive dynamic shape morphing:
 * - [enabled]: Master toggle to stop dynamic shape morphing completely across the entire app.
 * - [blockedSections]: Set of [ExpressiveMorphUiSection.id] values blocked from morphing.
 * - [blockedElementKeys]: Set of specific button/UI element keys (exact or normalized action IDs)
 *   blocked from morphing.
 */
data class ExpressiveMorphConfig(
    val enabled: Boolean = true,
    val blockedSections: Set<String> = emptySet(),
    val blockedElementKeys: Set<String> = emptySet()
) {
    /**
     * Returns true if [elementKey] (in [explicitSection] or its inferred section) is prevented
     * from morphing into dynamic shapes.
     */
    fun isBlocked(
        elementKey: String,
        explicitSection: ExpressiveMorphUiSection? = null
    ): Boolean {
        if (!enabled) return true
        val section = explicitSection ?: ExpressiveMorphUiSection.inferFromElementKey(elementKey)
        if (section.id in blockedSections) return true
        if (elementKey in blockedElementKeys) return true
        val normalized = normalizeActionKey(elementKey)
        if (normalized in blockedElementKeys) return true
        return false
    }

    fun isSectionBlocked(section: ExpressiveMorphUiSection): Boolean =
        section.id in blockedSections

    fun isElementExplicitlyBlocked(key: String): Boolean {
        if (key in blockedElementKeys) return true
        val normalized = normalizeActionKey(key)
        return normalized in blockedElementKeys
    }

    fun setGlobalEnabled(isEnabled: Boolean): ExpressiveMorphConfig =
        copy(enabled = isEnabled)

    fun toggleGlobalEnabled(): ExpressiveMorphConfig =
        copy(enabled = !enabled)

    fun toggleSectionBlocked(section: ExpressiveMorphUiSection): ExpressiveMorphConfig {
        val next = blockedSections.toMutableSet()
        if (section.id in next) next.remove(section.id) else next.add(section.id)
        return copy(blockedSections = next)
    }

    fun toggleElementBlocked(key: String): ExpressiveMorphConfig {
        val normalized = normalizeActionKey(key)
        val next = blockedElementKeys.toMutableSet()
        val alreadyBlocked = key in next || normalized in next
        if (alreadyBlocked) {
            next.remove(key)
            next.remove(normalized)
        } else {
            next.add(normalized)
        }
        return copy(blockedElementKeys = next)
    }

    fun clearAllBlocks(): ExpressiveMorphConfig = copy(
        blockedSections = emptySet(),
        blockedElementKeys = emptySet()
    )

    val blockedRuleCount: Int
        get() = blockedSections.size + blockedElementKeys.size

    fun toJsonObject(): JSONObject {
        return JSONObject().apply {
            put("enabled", enabled)
            val secArr = JSONArray()
            blockedSections.forEach { secArr.put(it) }
            put("blockedSections", secArr)
            val keyArr = JSONArray()
            blockedElementKeys.forEach { keyArr.put(it) }
            put("blockedElementKeys", keyArr)
        }
    }

    companion object {
        val DEFAULT = ExpressiveMorphConfig()

        /**
         * Normalizes prefixed toolbar/dock keys (e.g. `top_settings`, `bottom_settings`,
         * `landscape_top_settings`) to a clean canonical button ID (`settings`) while keeping
         * unique non-bar keys intact.
         */
        fun normalizeActionKey(rawKey: String): String {
            return when {
                rawKey == "landscape_export" -> WorkspaceBarItem.EXPORT.id
                rawKey == "top_export" -> WorkspaceBarItem.EXPORT.id
                rawKey == "bottom_margins_btn" || rawKey == "dock_margins_btn" -> "margins"
                rawKey.startsWith("landscape_top_") -> rawKey.removePrefix("landscape_top_")
                rawKey.startsWith("top_undo") || rawKey.startsWith("top_redo") -> WorkspaceBarItem.UNDO_REDO.id
                rawKey.startsWith("top_") -> rawKey.removePrefix("top_")
                rawKey.startsWith("bottom_") -> rawKey.removePrefix("bottom_")
                rawKey.startsWith("palette_btn_") -> rawKey.removePrefix("palette_btn_")
                else -> rawKey
            }
        }

        /** Curated list of individual UI buttons for the Block Specific Buttons picker. */
        val CONTROLLABLE_BUTTONS: List<ExpressiveMorphButtonEntry> = listOf(
            ExpressiveMorphButtonEntry("back", "Back Button", ExpressiveMorphUiSection.TOP_BAR),
            ExpressiveMorphButtonEntry("edit", "Edit Workspace", ExpressiveMorphUiSection.TOP_BAR),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.EXPORT.id, "Export PDF", ExpressiveMorphUiSection.TOP_BAR),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.SETTINGS.id, "Settings", ExpressiveMorphUiSection.TOP_BAR),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.DIRECT_PRINT.id, "Direct Print", ExpressiveMorphUiSection.TOP_BAR),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.UNDO_REDO.id, "Undo / Redo", ExpressiveMorphUiSection.TOP_BAR),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.FOCUS_MODE.id, "Hide UI / Focus", ExpressiveMorphUiSection.TOP_BAR),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.MODE_SWITCH.id, "Switch Mode", ExpressiveMorphUiSection.TOP_BAR),
            ExpressiveMorphButtonEntry("mode_impose", "Impose Layout Tab", ExpressiveMorphUiSection.MODE_SWITCHER),
            ExpressiveMorphButtonEntry("mode_ocr", "Read & Edit Tab", ExpressiveMorphUiSection.MODE_SWITCHER),
            ExpressiveMorphButtonEntry("pages_strip_toggle", "Pages Toggle", ExpressiveMorphUiSection.PAGES_STRIP),
            ExpressiveMorphButtonEntry("pages_strip_add", "Add Page Pill", ExpressiveMorphUiSection.PAGES_STRIP),
            ExpressiveMorphButtonEntry("margins", "Margins", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.ROTATE.id, "Rotate Page", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.CROP.id, "Crop Page", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.REORDER.id, "Organise Pages", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.INSERT_BLANK.id, "Add / Blank Page", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.DUPLICATE.id, "Duplicate Page", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.DELETE.id, "Delete Page", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.CUSTOM_GRID.id, "Custom Grid", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.BLEED_MARKS.id, "Bleed & Marks", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.SAVINGS.id, "Eco Savings", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.SCAN_PAGES.id, "Scan Pages", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.PAPER_PICKER.id, "Paper Size", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.ORIENTATION.id, "Orientation", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.SAVE_DRAFT.id, "Save Draft", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.PDF_METADATA.id, "PDF Metadata", ExpressiveMorphUiSection.BOTTOM_DOCK),
            ExpressiveMorphButtonEntry(WorkspaceBarItem.NEW_DOCUMENT.id, "New Document", ExpressiveMorphUiSection.BOTTOM_DOCK)
        )

        fun fromJsonObject(obj: JSONObject?): ExpressiveMorphConfig {
            if (obj == null) return DEFAULT
            return runCatching {
                val enabled = obj.optBoolean("enabled", true)
                val sections = mutableSetOf<String>()
                obj.optJSONArray("blockedSections")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i)
                        if (s.isNotBlank()) sections.add(s)
                    }
                }
                val keys = mutableSetOf<String>()
                obj.optJSONArray("blockedElementKeys")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val k = arr.optString(i)
                        if (k.isNotBlank()) keys.add(k)
                    }
                }
                ExpressiveMorphConfig(
                    enabled = enabled,
                    blockedSections = sections,
                    blockedElementKeys = keys
                )
            }.onFailure { com.example.util.AppLogger.d("ExpressiveMorphConfig", "Operation failed", it) }.getOrDefault(DEFAULT)
        }
    }
}
