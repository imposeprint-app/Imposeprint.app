package com.example.print

import android.content.Context
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.SheetOrientation
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Reusable 1-tap Print Studio Recipe combining print quality, color, duplex, paper size,
 * orientation, and optional print-only N-Up / booklet preference.
 */
data class PrintRecipe(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val subtitle: String = "",
    val copies: Int = 1,
    val quality: PrintStationQuality = PrintStationQuality.NORMAL,
    val colorMode: PrintStationColorMode = PrintStationColorMode.COLOR,
    val duplexMode: PrintStationDuplexMode = PrintStationDuplexMode.SIMPLEX,
    val paperSize: PaperSize = PaperSize.A4,
    val orientation: SheetOrientation = SheetOrientation.AUTO,
    val layoutMode: LayoutMode? = null,
    val isBuiltIn: Boolean = false
) {
    fun summaryTag(): String {
        val parts = mutableListOf<String>()
        parts.add(quality.label)
        parts.add(if (colorMode == PrintStationColorMode.MONOCHROME) "B&W" else "Color")
        if (duplexMode != PrintStationDuplexMode.SIMPLEX) {
            parts.add(if (duplexMode == PrintStationDuplexMode.SHORT_EDGE) "2-Sided Short" else "2-Sided Long")
        }
        layoutMode?.let { parts.add(it.label) }
        if (copies > 1) parts.add("${copies}x")
        return parts.joinToString(" • ")
    }
}

object PrintRecipeStore {
    private const val PREFS_NAME = "page_weaver_print_recipes"
    private const val KEY_CUSTOM_RECIPES = "custom_recipes_json"

    val builtInRecipes: List<PrintRecipe> = listOf(
        PrintRecipe(
            id = "builtin_study_notes",
            name = "Study Notes",
            subtitle = "Ink-saver 2-up draft",
            copies = 1,
            quality = PrintStationQuality.DRAFT,
            colorMode = PrintStationColorMode.MONOCHROME,
            duplexMode = PrintStationDuplexMode.LONG_EDGE,
            paperSize = PaperSize.A4,
            orientation = SheetOrientation.LANDSCAPE,
            layoutMode = LayoutMode.TWO_IN_ONE,
            isBuiltIn = true
        ),
        PrintRecipe(
            id = "builtin_booklet",
            name = "Booklet Crisp",
            subtitle = "Short-edge flip normal",
            copies = 1,
            quality = PrintStationQuality.NORMAL,
            colorMode = PrintStationColorMode.MONOCHROME,
            duplexMode = PrintStationDuplexMode.SHORT_EDGE,
            paperSize = PaperSize.A4,
            orientation = SheetOrientation.LANDSCAPE,
            layoutMode = LayoutMode.TWO_IN_ONE,
            isBuiltIn = true
        ),
        PrintRecipe(
            id = "builtin_photo_best",
            name = "Photo & Flyers",
            subtitle = "High-DPI color output",
            copies = 1,
            quality = PrintStationQuality.BEST,
            colorMode = PrintStationColorMode.COLOR,
            duplexMode = PrintStationDuplexMode.SIMPLEX,
            paperSize = PaperSize.A4,
            orientation = SheetOrientation.AUTO,
            layoutMode = LayoutMode.ONE_IN_ONE,
            isBuiltIn = true
        ),
        PrintRecipe(
            id = "builtin_eco_single",
            name = "Quick Draft",
            subtitle = "Fast B&W single-sided",
            copies = 1,
            quality = PrintStationQuality.DRAFT,
            colorMode = PrintStationColorMode.MONOCHROME,
            duplexMode = PrintStationDuplexMode.SIMPLEX,
            paperSize = PaperSize.A4,
            orientation = SheetOrientation.AUTO,
            layoutMode = null,
            isBuiltIn = true
        )
    )

    fun loadAll(context: Context): List<PrintRecipe> {
        return loadCustom(context) + builtInRecipes
    }

    fun loadCustom(context: Context): List<PrintRecipe> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CUSTOM_RECIPES, null) ?: return emptyList()
        return deserializeList(raw)
    }

    fun saveCustom(context: Context, recipe: PrintRecipe): List<PrintRecipe> {
        val existing = loadCustom(context).filterNot { it.id == recipe.id }
        val updated = listOf(recipe.copy(isBuiltIn = false)) + existing.take(15)
        persistCustom(context, updated)
        return updated + builtInRecipes
    }

    fun deleteCustom(context: Context, recipeId: String): List<PrintRecipe> {
        val updated = loadCustom(context).filterNot { it.id == recipeId }
        persistCustom(context, updated)
        return updated + builtInRecipes
    }

    private fun persistCustom(context: Context, recipes: List<PrintRecipe>) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CUSTOM_RECIPES, serializeList(recipes)).apply()
    }

    internal fun serializeList(recipes: List<PrintRecipe>): String {
        return recipes.joinToString("\n") { r ->
            listOf(
                escapeField(r.id),
                escapeField(r.name),
                escapeField(r.subtitle),
                r.copies.toString(),
                r.quality.name,
                r.colorMode.name,
                r.duplexMode.name,
                r.paperSize.name,
                r.orientation.name,
                r.layoutMode?.name ?: ""
            ).joinToString("|")
        }
    }

    internal fun deserializeList(raw: String): List<PrintRecipe> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = splitEscapedFields(line)
                if (parts.size < 10) return@mapNotNull null
                val name = unescapeField(parts[1]).trim()
                if (name.isBlank()) return@mapNotNull null
                val layoutRaw = parts[9].trim()
                PrintRecipe(
                    id = unescapeField(parts[0]).ifBlank { UUID.randomUUID().toString() },
                    name = name,
                    subtitle = unescapeField(parts[2]),
                    copies = parts[3].toIntOrNull()?.coerceIn(1, 99) ?: 1,
                    quality = PrintStationQuality.fromStoredName(parts[4]),
                    colorMode = runCatching { PrintStationColorMode.valueOf(parts[5]) }.onFailure { com.example.util.AppLogger.d("PrintRecipeAndPreflightEngine", "Operation failed", it) }
                        .getOrDefault(PrintStationColorMode.COLOR),
                    duplexMode = runCatching { PrintStationDuplexMode.valueOf(parts[6]) }.onFailure { com.example.util.AppLogger.d("PrintRecipeAndPreflightEngine", "Operation failed", it) }
                        .getOrDefault(PrintStationDuplexMode.SIMPLEX),
                    paperSize = runCatching { PaperSize.valueOf(parts[7]) }.onFailure { com.example.util.AppLogger.d("PrintRecipeAndPreflightEngine", "Operation failed", it) }
                        .getOrDefault(PaperSize.A4),
                    orientation = runCatching { SheetOrientation.valueOf(parts[8]) }.onFailure { com.example.util.AppLogger.d("PrintRecipeAndPreflightEngine", "Operation failed", it) }
                        .getOrDefault(SheetOrientation.AUTO),
                    layoutMode = layoutRaw.takeIf { it.isNotBlank() }?.let {
                        runCatching { LayoutMode.valueOf(it) }.onFailure { com.example.util.AppLogger.d("PrintRecipeAndPreflightEngine", "Operation failed", it) }.getOrNull()
                    },
                    isBuiltIn = false
                )
            }
            .toList()
    }

    private fun escapeField(value: String): String =
        value.replace("\\", "\\\\").replace("|", "\\p").replace("\n", " ")

    private fun unescapeField(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                val next = value[i + 1]
                when (next) {
                    'p' -> { sb.append('|'); i += 2 }
                    '\\' -> { sb.append('\\'); i += 2 }
                    else -> { sb.append(ch); i++ }
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    private fun splitEscapedFields(line: String): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch == '\\' && i + 1 < line.length) {
                current.append(ch).append(line[i + 1])
                i += 2
            } else if (ch == '|') {
                fields.add(current.toString())
                current.setLength(0)
                i++
            } else {
                current.append(ch)
                i++
            }
        }
        fields.add(current.toString())
        return fields
    }
}

enum class PreflightSeverity {
    OK,
    WARNING,
    ALERT
}

enum class PreflightQuickAction {
    NONE,
    SWITCH_MONOCHROME,
    OPEN_MANUAL_DUPLEX,
    SCAN_CAPABILITIES
}

data class PreflightIssue(
    val id: String,
    val severity: PreflightSeverity,
    val title: String,
    val detail: String,
    val actionLabel: String? = null,
    val quickAction: PreflightQuickAction = PreflightQuickAction.NONE
)

data class PrintPreflightReport(
    val issues: List<PreflightIssue>
) {
    val highestSeverity: PreflightSeverity
        get() = when {
            issues.any { it.severity == PreflightSeverity.ALERT } -> PreflightSeverity.ALERT
            issues.any { it.severity == PreflightSeverity.WARNING } -> PreflightSeverity.WARNING
            else -> PreflightSeverity.OK
        }

    val isAllClear: Boolean get() = issues.isEmpty()
}

/**
 * Real-time Pre-Flight Inspector that cross-checks the active document layout, selected print options,
 * and live printer IPP telemetry before committing ink and paper.
 */
object PrintPreflightEngine {
    fun evaluate(
        sheetCount: Int,
        sourcePageCount: Int,
        impositionOrder: ImpositionOrder,
        paperSize: PaperSize,
        colorMode: PrintStationColorMode,
        duplexMode: PrintStationDuplexMode,
        printer: PrintStationPrinter,
        capabilities: IppPrinterCapabilities?
    ): PrintPreflightReport {
        val issues = mutableListOf<PreflightIssue>()

        // 1. Booklet signature padding check
        if (impositionOrder == ImpositionOrder.BOOKLET && sourcePageCount > 0) {
            val remainder = sourcePageCount % 4
            if (remainder != 0) {
                val missing = 4 - remainder
                issues.add(
                    PreflightIssue(
                        id = "booklet_padding",
                        severity = PreflightSeverity.WARNING,
                        title = "Booklet pads $missing blank page${if (missing == 1) "" else "s"}",
                        detail = "Saddle-stitch booklets print in multiples of 4 ($sourcePageCount pages currently)."
                    )
                )
            }
        }

        // 2. Printer live status & hardware telemetry (only when direct Wi-Fi printer is active)
        if (!printer.isSystemPluginBackend && capabilities != null && capabilities.isScanned) {
            when (capabilities.liveStatus) {
                PrinterLiveStatus.OFFLINE -> issues.add(
                    PreflightIssue(
                        id = "printer_offline",
                        severity = PreflightSeverity.ALERT,
                        title = "${printer.name} appears offline",
                        detail = "Check Wi-Fi connection and power before printing.",
                        actionLabel = "Re-scan",
                        quickAction = PreflightQuickAction.SCAN_CAPABILITIES
                    )
                )
                PrinterLiveStatus.ATTENTION -> issues.add(
                    PreflightIssue(
                        id = "printer_attention",
                        severity = PreflightSeverity.ALERT,
                        title = "Printer needs attention",
                        detail = capabilities.stateReasons
                            .filterNot { it.equals("none", ignoreCase = true) }
                            .take(2)
                            .joinToString(", ")
                            .ifBlank { "Check paper tray, ink, or cover on ${printer.name}." }
                    )
                )
                PrinterLiveStatus.SLEEP -> issues.add(
                    PreflightIssue(
                        id = "printer_sleep",
                        severity = PreflightSeverity.WARNING,
                        title = "Printer is sleeping",
                        detail = "First sheet may take an extra 10–15 seconds while the printer wakes up."
                    )
                )
                else -> Unit
            }

            // 3. Ink supply telemetry
            val emptyInks = capabilities.inkSupplies.filter { it.isEmpty }
            val lowInks = capabilities.inkSupplies.filter { it.isLow }
            if (emptyInks.isNotEmpty()) {
                val names = emptyInks.joinToString(", ") { it.name.ifBlank { it.compactLabel } }
                issues.add(
                    PreflightIssue(
                        id = "ink_empty",
                        severity = PreflightSeverity.ALERT,
                        title = "Ink empty: $names",
                        detail = "Refill or replace empty ink before printing to avoid missing output."
                    )
                )
            } else if (lowInks.isNotEmpty()) {
                val names = lowInks.joinToString(", ") { "${it.name.ifBlank { it.compactLabel }} (${it.displayLevel})" }
                issues.add(
                    PreflightIssue(
                        id = "ink_low",
                        severity = PreflightSeverity.WARNING,
                        title = "Low ink: $names",
                        detail = "Consider Draft or B&W Ink Saver if you have a large print run."
                    )
                )
            }

            // 4. Paper tray empty / low telemetry
            val emptyTrays = capabilities.paperTrays.filter { it.isEmpty }
            if (emptyTrays.isNotEmpty()) {
                issues.add(
                    PreflightIssue(
                        id = "tray_empty",
                        severity = PreflightSeverity.ALERT,
                        title = "Paper tray empty",
                        detail = "Load ${paperSize.name} paper into ${emptyTrays.first().name} before printing."
                    )
                )
            }

            // 5. Paper size vs loaded tray media check
            if (capabilities.mediaReady.isNotEmpty()) {
                val expectedToken = when (paperSize) {
                    PaperSize.A4 -> "a4"
                    PaperSize.A3 -> "a3"
                    PaperSize.LETTER -> "letter"
                    PaperSize.LEGAL -> "legal"
                    PaperSize.TABLOID -> "tabloid"
                }
                val loadedMatches = capabilities.mediaReady.any { it.contains(expectedToken, ignoreCase = true) }
                if (!loadedMatches) {
                    val loadedReadable = capabilities.mediaReady.first()
                        .substringBefore('_')
                        .replace('-', ' ')
                        .uppercase()
                    issues.add(
                        PreflightIssue(
                            id = "paper_mismatch",
                            severity = PreflightSeverity.WARNING,
                            title = "Tray reports $loadedReadable (Job is ${paperSize.name})",
                            detail = "Verify the loaded sheet size matches ${paperSize.name} so nothing gets clipped."
                        )
                    )
                }
            }

            // 6. Monochrome-only printer with Color mode selected
            if (!capabilities.supportsColor && colorMode == PrintStationColorMode.COLOR) {
                issues.add(
                    PreflightIssue(
                        id = "mono_printer_color_job",
                        severity = PreflightSeverity.WARNING,
                        title = "Monochrome printer detected",
                        detail = "Switching to Black & White saves transfer size and ensures crisp grayscale contrast.",
                        actionLabel = "Use B&W",
                        quickAction = PreflightQuickAction.SWITCH_MONOCHROME
                    )
                )
            }

            // 7. Simplex printer with 2-sided or multi-sheet booklet -> recommend Guided Manual Duplex!
            if (capabilities.duplexKnownUnsupported && sheetCount >= 2 &&
                (duplexMode != PrintStationDuplexMode.SIMPLEX || impositionOrder == ImpositionOrder.BOOKLET)
            ) {
                issues.add(
                    PreflightIssue(
                        id = "simplex_manual_duplex",
                        severity = PreflightSeverity.WARNING,
                        title = "Single-sided printer: Use Guided Flip",
                        detail = "${printer.name} does not have auto-duplex. Use Guided Manual 2-Sided to print fronts first, flip, then print backs.",
                        actionLabel = "Guided Flip",
                        quickAction = PreflightQuickAction.OPEN_MANUAL_DUPLEX
                    )
                )
            }
        }

        return PrintPreflightReport(issues)
    }
}
