package com.example.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Modular sections / docks inside the Main Workspace Editor that users can freely
 * delete, re-add from the drawer, drag to another area, or resize live from the corner handle.
 */
enum class WorkspaceModuleId(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    TOP_HEADER(
        id = "top_header",
        label = "Top Action Bar",
        shortLabel = "Top Bar",
        description = "Document title, toolbar buttons & Export action"
    ),
    MODE_SWITCHER(
        id = "mode_switcher",
        label = "Mode Switcher",
        shortLabel = "Modes",
        description = "Switch between Impose Layout and Read & Edit Text"
    ),
    PAGES_STRIP(
        id = "pages_strip",
        label = "Pages Strip",
        shortLabel = "Pages",
        description = "Page thumbnails, rotation, blank insert & Add Page"
    ),
    SHEET_CANVAS(
        id = "sheet_canvas",
        label = "Live Sheet Canvas",
        shortLabel = "Canvas",
        description = "Interactive imposed sheet preview & sheet navigator"
    ),
    BOTTOM_DOCK(
        id = "bottom_dock",
        label = "Bottom Quick Dock",
        shortLabel = "Bottom Dock",
        description = "Live schematic preview, layout tiles & quick page tools"
    );

    companion object {
        val DEFAULT_ORDER: List<WorkspaceModuleId> = listOf(
            TOP_HEADER,
            MODE_SWITCHER,
            PAGES_STRIP,
            SHEET_CANVAS,
            BOTTOM_DOCK
        )

        fun fromId(raw: String): WorkspaceModuleId? = entries.firstOrNull { it.id == raw }
    }
}

/**
 * Size tiers available for resizing any workspace module smoothly.
 */
enum class WorkspaceModuleSize(val shortLabel: String, val scaleFactor: Float) {
    COMPACT("S", 0.84f),
    NORMAL("M", 1.00f),
    EXPANDED("L", 1.18f);

    fun next(): WorkspaceModuleSize = when (this) {
        COMPACT -> NORMAL
        NORMAL -> EXPANDED
        EXPANDED -> COMPACT
    }
}

/**
 * Continuous custom dimensions for any individual workspace button or UI chip resized via corner drag.
 * When [widthDp] reaches [LABEL_REVEAL_WIDTH_DP], icon-only buttons smoothly expand to show
 * their descriptive text label!
 */
data class WorkspaceElementSize(
    val widthDp: Float,
    val heightDp: Float
) {
    val showsTextLabel: Boolean
        get() = widthDp >= LABEL_REVEAL_WIDTH_DP

    fun clamped(): WorkspaceElementSize = copy(
        widthDp = widthDp.coerceIn(MIN_WIDTH_DP, MAX_WIDTH_DP),
        heightDp = heightDp.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)
    )

    companion object {
        const val MIN_WIDTH_DP = 44f
        const val MAX_WIDTH_DP = 176f
        const val MIN_HEIGHT_DP = 42f
        const val MAX_HEIGHT_DP = 76f
        const val LABEL_REVEAL_WIDTH_DP = 82f

        val DEFAULT_ICON_BUTTON = WorkspaceElementSize(widthDp = 44f, heightDp = 44f)
        val DEFAULT_LABELED_CHIP = WorkspaceElementSize(widthDp = 104f, heightDp = 42f)
    }
}

/**
 * Curated draggable button groups that users can drag from the Edit Mode Add Menu
 * directly into the Top Bar or Bottom Dock.
 */
enum class WorkspaceButtonGroup(
    val id: String,
    val title: String,
    val subtitle: String,
    val itemIds: List<String>
) {
    PAGE_TOOLS(
        id = "group_page_tools",
        title = "Page Tools Pack",
        subtitle = "Rotate, Crop, Organise & Add Page",
        itemIds = listOf(
            WorkspaceBarItem.ROTATE.id,
            WorkspaceBarItem.CROP.id,
            WorkspaceBarItem.REORDER.id,
            WorkspaceBarItem.INSERT_BLANK.id
        )
    ),
    PREPRESS_PRO(
        id = "group_prepress_pro",
        title = "Prepress & Grid Pack",
        subtitle = "Bleed Marks, Custom Grid, Eco Savings & Metadata",
        itemIds = listOf(
            WorkspaceBarItem.BLEED_MARKS.id,
            WorkspaceBarItem.CUSTOM_GRID.id,
            WorkspaceBarItem.SAVINGS.id,
            WorkspaceBarItem.PDF_METADATA.id
        )
    ),
    OUTPUT_PRINT(
        id = "group_output_print",
        title = "Export & Print Pack",
        subtitle = "Export PDF, Direct Print & Save Draft",
        itemIds = listOf(
            WorkspaceBarItem.EXPORT.id,
            WorkspaceBarItem.DIRECT_PRINT.id,
            WorkspaceBarItem.SAVE_DRAFT.id
        )
    ),
    VIEW_HISTORY(
        id = "group_view_history",
        title = "View & Quick Nav Pack",
        subtitle = "Hide UI, Mode Switch, Settings & Scan",
        itemIds = listOf(
            WorkspaceBarItem.FOCUS_MODE.id,
            WorkspaceBarItem.MODE_SWITCH.id,
            WorkspaceBarItem.SETTINGS.id,
            WorkspaceBarItem.SCAN_PAGES.id
        )
    )
}

/**
 * One-tap Material 3 Expressive workspace layout presets.
 */
enum class WorkspaceLayoutPreset(val title: String, val subtitle: String) {
    DEFAULT_STUDIO("Default Studio", "Balanced top header, canvas & bottom dock"),
    ONE_HAND_BOTTOM("One-Hand Bottom", "Canvas on top, controls & header near thumb"),
    CANVAS_MAX("Canvas Spotlight", "Maximised sheet viewport, compact trays"),
    COMPACT_PRO("Compact Pro", "Dense S-sized toolbars for maximum preview")
}

/**
 * Persistent modular layout configuration for the Main Workspace.
 * Tracks panel/dock order, deleted/hidden panels, panel sizes, per-button corner-resized dimensions,
 * canvas proportion, and wide-screen inspector preferences.
 */
data class WorkspaceLayoutConfig(
    val moduleOrder: List<WorkspaceModuleId> = WorkspaceModuleId.DEFAULT_ORDER,
    val minimizedModules: Set<WorkspaceModuleId> = emptySet(),
    val engagedModule: WorkspaceModuleId? = null,
    val moduleSizes: Map<WorkspaceModuleId, WorkspaceModuleSize> = emptyMap(),
    val elementSizes: Map<String, WorkspaceElementSize> = emptyMap(),
    val canvasWeight: Float = 1.0f,
    val inspectorWidthDp: Float = 320f,
    val inspectorOnLeft: Boolean = false
) {
    fun sizeOf(id: WorkspaceModuleId): WorkspaceModuleSize =
        moduleSizes[id] ?: WorkspaceModuleSize.NORMAL

    fun elementSizeOf(elementKey: String): WorkspaceElementSize? =
        elementSizes[elementKey]

    fun resizeElement(
        elementKey: String,
        deltaWidthDp: Float,
        deltaHeightDp: Float,
        baseSize: WorkspaceElementSize
    ): WorkspaceLayoutConfig {
        val current = elementSizes[elementKey] ?: baseSize
        val updated = WorkspaceElementSize(
            widthDp = current.widthDp + deltaWidthDp,
            heightDp = current.heightDp + deltaHeightDp
        ).clamped()
        val nextMap = elementSizes.toMutableMap()
        nextMap[elementKey] = updated
        return copy(elementSizes = nextMap)
    }

    fun setElementSize(elementKey: String, size: WorkspaceElementSize): WorkspaceLayoutConfig {
        val nextMap = elementSizes.toMutableMap()
        nextMap[elementKey] = size.clamped()
        return copy(elementSizes = nextMap)
    }

    fun clearElementSize(elementKey: String): WorkspaceLayoutConfig {
        if (elementKey !in elementSizes) return this
        val nextMap = elementSizes.toMutableMap()
        nextMap.remove(elementKey)
        return copy(elementSizes = nextMap)
    }

    fun isMinimized(id: WorkspaceModuleId): Boolean {
        if (engagedModule != null) {
            return id != engagedModule && id != WorkspaceModuleId.SHEET_CANVAS
        }
        return id in minimizedModules
    }

    fun isExplicitlyMinimized(id: WorkspaceModuleId): Boolean = id in minimizedModules

    fun isEngaged(id: WorkspaceModuleId): Boolean = engagedModule == id

    fun normalizedOrder(): List<WorkspaceModuleId> {
        val seen = LinkedHashSet<WorkspaceModuleId>()
        moduleOrder.forEach { seen.add(it) }
        WorkspaceModuleId.DEFAULT_ORDER.forEach { seen.add(it) }
        return seen.toList()
    }

    fun moveModuleUp(id: WorkspaceModuleId): WorkspaceLayoutConfig {
        val list = normalizedOrder().toMutableList()
        val idx = list.indexOf(id)
        if (idx <= 0) return this
        list.removeAt(idx)
        list.add(idx - 1, id)
        return copy(moduleOrder = list)
    }

    fun moveModuleDown(id: WorkspaceModuleId): WorkspaceLayoutConfig {
        val list = normalizedOrder().toMutableList()
        val idx = list.indexOf(id)
        if (idx < 0 || idx >= list.lastIndex) return this
        list.removeAt(idx)
        list.add(idx + 1, id)
        return copy(moduleOrder = list)
    }

    /**
     * Moves [id] directly to [targetIndex] in the workspace vertical layout (used by drag-and-drop).
     * Also ensures the module is visible if dropped from the Add Palette.
     */
    fun moveModuleToIndex(id: WorkspaceModuleId, targetIndex: Int): WorkspaceLayoutConfig {
        val list = normalizedOrder().toMutableList()
        val currentIdx = list.indexOf(id)
        if (currentIdx >= 0) {
            list.removeAt(currentIdx)
        }
        val clampedIdx = targetIndex.coerceIn(0, list.size)
        list.add(clampedIdx, id)
        return copy(
            moduleOrder = list,
            minimizedModules = minimizedModules - id,
            engagedModule = if (engagedModule != null && engagedModule != id) null else engagedModule
        )
    }

    fun toggleMinimized(id: WorkspaceModuleId): WorkspaceLayoutConfig {
        if (id !in minimizedModules && minimizedModules.size >= WorkspaceModuleId.entries.size - 1) {
            return this
        }
        val nextMinimized = minimizedModules.toMutableSet()
        if (id in nextMinimized) {
            nextMinimized.remove(id)
        } else {
            nextMinimized.add(id)
        }
        val nextEngaged = if (engagedModule == id && id in nextMinimized) null else engagedModule
        return copy(minimizedModules = nextMinimized, engagedModule = nextEngaged)
    }

    fun deleteModule(id: WorkspaceModuleId): WorkspaceLayoutConfig {
        if (id in minimizedModules) return this
        return toggleMinimized(id)
    }

    fun restoreModule(id: WorkspaceModuleId): WorkspaceLayoutConfig {
        val nextMinimized = minimizedModules - id
        val nextEngaged = if (engagedModule != null && engagedModule != id) null else engagedModule
        return copy(minimizedModules = nextMinimized, engagedModule = nextEngaged)
    }

    fun toggleEngaged(id: WorkspaceModuleId): WorkspaceLayoutConfig {
        return if (engagedModule == id) {
            copy(engagedModule = null)
        } else {
            copy(
                engagedModule = id,
                minimizedModules = minimizedModules - id
            )
        }
    }

    fun cycleSize(id: WorkspaceModuleId): WorkspaceLayoutConfig {
        val nextMap = moduleSizes.toMutableMap()
        nextMap[id] = sizeOf(id).next()
        return copy(moduleSizes = nextMap)
    }

    fun setSize(id: WorkspaceModuleId, size: WorkspaceModuleSize): WorkspaceLayoutConfig {
        val nextMap = moduleSizes.toMutableMap()
        nextMap[id] = size
        return copy(moduleSizes = nextMap)
    }

    fun adjustCanvasWeight(newWeight: Float): WorkspaceLayoutConfig =
        copy(canvasWeight = newWeight.coerceIn(0.65f, 2.20f))

    fun adjustInspectorWidth(newWidthDp: Float): WorkspaceLayoutConfig =
        copy(inspectorWidthDp = newWidthDp.coerceIn(240f, 440f))

    fun toggleInspectorSide(): WorkspaceLayoutConfig =
        copy(inspectorOnLeft = !inspectorOnLeft)

    fun toJsonObject(): JSONObject {
        return JSONObject().apply {
            val orderArr = JSONArray()
            normalizedOrder().forEach { orderArr.put(it.id) }
            put("moduleOrder", orderArr)

            val minArr = JSONArray()
            minimizedModules.forEach { minArr.put(it.id) }
            put("minimizedModules", minArr)

            if (engagedModule != null) {
                put("engagedModule", engagedModule.id)
            }

            val sizesObj = JSONObject()
            moduleSizes.forEach { (k, v) -> sizesObj.put(k.id, v.name) }
            put("moduleSizes", sizesObj)

            val elemObj = JSONObject()
            elementSizes.forEach { (k, v) ->
                elemObj.put(
                    k,
                    JSONObject().apply {
                        put("w", v.widthDp.toDouble())
                        put("h", v.heightDp.toDouble())
                    }
                )
            }
            put("elementSizes", elemObj)

            put("canvasWeight", canvasWeight.toDouble())
            put("inspectorWidthDp", inspectorWidthDp.toDouble())
            put("inspectorOnLeft", inspectorOnLeft)
        }
    }

    companion object {
        val DEFAULT = WorkspaceLayoutConfig()

        fun fromPreset(preset: WorkspaceLayoutPreset): WorkspaceLayoutConfig = when (preset) {
            WorkspaceLayoutPreset.DEFAULT_STUDIO -> DEFAULT

            WorkspaceLayoutPreset.ONE_HAND_BOTTOM -> WorkspaceLayoutConfig(
                moduleOrder = listOf(
                    WorkspaceModuleId.SHEET_CANVAS,
                    WorkspaceModuleId.PAGES_STRIP,
                    WorkspaceModuleId.MODE_SWITCHER,
                    WorkspaceModuleId.BOTTOM_DOCK,
                    WorkspaceModuleId.TOP_HEADER
                ),
                minimizedModules = emptySet(),
                engagedModule = null,
                moduleSizes = mapOf(
                    WorkspaceModuleId.TOP_HEADER to WorkspaceModuleSize.COMPACT,
                    WorkspaceModuleId.SHEET_CANVAS to WorkspaceModuleSize.EXPANDED
                ),
                canvasWeight = 1.35f
            )

            WorkspaceLayoutPreset.CANVAS_MAX -> WorkspaceLayoutConfig(
                moduleOrder = WorkspaceModuleId.DEFAULT_ORDER,
                minimizedModules = setOf(
                    WorkspaceModuleId.MODE_SWITCHER,
                    WorkspaceModuleId.PAGES_STRIP
                ),
                engagedModule = WorkspaceModuleId.SHEET_CANVAS,
                moduleSizes = mapOf(
                    WorkspaceModuleId.SHEET_CANVAS to WorkspaceModuleSize.EXPANDED,
                    WorkspaceModuleId.BOTTOM_DOCK to WorkspaceModuleSize.COMPACT
                ),
                canvasWeight = 1.65f
            )

            WorkspaceLayoutPreset.COMPACT_PRO -> WorkspaceLayoutConfig(
                moduleOrder = WorkspaceModuleId.DEFAULT_ORDER,
                minimizedModules = emptySet(),
                engagedModule = null,
                moduleSizes = WorkspaceModuleId.entries.associateWith {
                    if (it == WorkspaceModuleId.SHEET_CANVAS) WorkspaceModuleSize.EXPANDED else WorkspaceModuleSize.COMPACT
                },
                canvasWeight = 1.40f,
                inspectorWidthDp = 280f
            )
        }

        fun fromJsonObject(obj: JSONObject?): WorkspaceLayoutConfig {
            if (obj == null) return DEFAULT
            return runCatching {
                val order = mutableListOf<WorkspaceModuleId>()
                obj.optJSONArray("moduleOrder")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        WorkspaceModuleId.fromId(arr.optString(i))?.let { order.add(it) }
                    }
                }

                val minimized = mutableSetOf<WorkspaceModuleId>()
                obj.optJSONArray("minimizedModules")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        WorkspaceModuleId.fromId(arr.optString(i))?.let { minimized.add(it) }
                    }
                }
                if (minimized.size >= WorkspaceModuleId.entries.size) {
                    minimized.remove(WorkspaceModuleId.SHEET_CANVAS)
                }

                val engaged = obj.optString("engagedModule", "").takeIf { it.isNotBlank() }
                    ?.let { WorkspaceModuleId.fromId(it) }

                val sizes = mutableMapOf<WorkspaceModuleId, WorkspaceModuleSize>()
                obj.optJSONObject("moduleSizes")?.let { sizesObj ->
                    val keys = sizesObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val mod = WorkspaceModuleId.fromId(k)
                        val sz = runCatching { WorkspaceModuleSize.valueOf(sizesObj.optString(k)) }.onFailure { com.example.util.AppLogger.d("WorkspaceLayoutState", "Operation failed", it) }.getOrNull()
                        if (mod != null && sz != null) {
                            sizes[mod] = sz
                        }
                    }
                }

                val elemSizes = mutableMapOf<String, WorkspaceElementSize>()
                obj.optJSONObject("elementSizes")?.let { elemObj ->
                    val keys = elemObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val entry = elemObj.optJSONObject(k)
                        if (entry != null) {
                            val w = entry.optDouble("w", WorkspaceElementSize.DEFAULT_ICON_BUTTON.widthDp.toDouble()).toFloat()
                            val h = entry.optDouble("h", WorkspaceElementSize.DEFAULT_ICON_BUTTON.heightDp.toDouble()).toFloat()
                            elemSizes[k] = WorkspaceElementSize(w, h).clamped()
                        }
                    }
                }

                WorkspaceLayoutConfig(
                    moduleOrder = if (order.isEmpty()) WorkspaceModuleId.DEFAULT_ORDER else order,
                    minimizedModules = minimized,
                    engagedModule = engaged,
                    moduleSizes = sizes,
                    elementSizes = elemSizes,
                    canvasWeight = obj.optDouble("canvasWeight", 1.0).toFloat().coerceIn(0.65f, 2.20f),
                    inspectorWidthDp = obj.optDouble("inspectorWidthDp", 320.0).toFloat().coerceIn(240f, 440f),
                    inspectorOnLeft = obj.optBoolean("inspectorOnLeft", false)
                )
            }.onFailure { com.example.util.AppLogger.d("WorkspaceLayoutState", "Operation failed", it) }.getOrDefault(DEFAULT)
        }
    }
}
