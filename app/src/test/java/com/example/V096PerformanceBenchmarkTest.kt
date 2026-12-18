package com.example

import android.graphics.Bitmap
import com.example.model.CropRect
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PageItem
import com.example.model.SheetConfig
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.StudioThemeCatalog
import com.example.ui.theme.generateColorSchemeFromAppearance
import com.example.util.PdfExporter
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Repeatable JVM micro-benchmark & performance regression suite for ImposePrint v0.96.
 * Measures pure JVM throughput of theme lookup, WCAG adaptation, ColorScheme generation,
 * and multi-mode sheet imposition (without emulator/Android graphics hardware).
 */
class V096PerformanceBenchmarkTest {

    private fun createDummyBitmap(): Bitmap {
        val unsafeField = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe")
        unsafeField.isAccessible = true
        val unsafe = unsafeField.get(null)
        val allocateInstance = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        return allocateInstance.invoke(unsafe, Bitmap::class.java) as Bitmap
    }

    @Test
    fun benchmarkThemeCatalogLookupAndSchemeGeneration() {
        val ids = StudioThemeCatalog.THEMES.map { it.id } + listOf("liquid_os", "pure_black_dark", "unknown_fallback")

        // Warmup
        repeat(50) {
            val t = StudioThemeCatalog.findThemeById(ids[it % ids.size])
            val app = StudioThemeCatalog.defaultAppearanceFor(t, isDark = it % 2 == 0)
            generateColorSchemeFromAppearance(app, isDark = it % 2 == 0)
        }

        val lookupStartNs = System.nanoTime()
        var foundCount = 0
        repeat(20_000) { i ->
            val theme = StudioThemeCatalog.findThemeById(ids[i % ids.size])
            if (theme.id.isNotEmpty()) foundCount++
        }
        val lookupMs = (System.nanoTime() - lookupStartNs) / 1_000_000.0

        val schemeStartNs = System.nanoTime()
        var validSchemes = 0
        repeat(3) {
            for (theme in StudioThemeCatalog.THEMES) {
                for (isDark in listOf(false, true)) {
                    val appearance = StudioThemeCatalog.defaultAppearanceFor(theme, isDark)
                    val scheme = generateColorSchemeFromAppearance(appearance, isDark)
                    if (scheme.primary != scheme.background) validSchemes++
                }
            }
        }
        val schemeMs = (System.nanoTime() - schemeStartNs) / 1_000_000.0

        println("[v0.96-BENCH] ThemeCatalog 20k findThemeById: ${"%.2f".format(lookupMs)} ms (found=$foundCount)")
        println("[v0.96-BENCH] DefaultAppearance + ColorScheme (${validSchemes} full passes): ${"%.2f".format(schemeMs)} ms")
        assertTrue(foundCount == 20_000)
        assertTrue(validSchemes > 0)
    }

    @Test
    fun benchmarkWcagContrastBatchAdaptation() {
        val pastelBg = 0xFFDFFAF3L
        val cardBg = 0xFFF0FDFAL
        val sampleFgs = longArrayOf(0xFFFFFFFFL, 0xFF93C5FDL, 0xFFE2E8F0L, 0xFF7DD3FCL, 0xFF0F172AL)

        // Warmup
        repeat(100) { i ->
            ContrastEngine.adaptColorForContrastArgb(sampleFgs[i % sampleFgs.size], pastelBg, ContrastEngine.WCAG_NORMAL_TEXT_AA)
        }

        val startNs = System.nanoTime()
        var passed = 0
        repeat(2_000) { i ->
            val adapted = ContrastEngine.adaptColorForContrastArgb(
                fgArgb = sampleFgs[i % sampleFgs.size],
                bgArgb = if (i % 2 == 0) pastelBg else cardBg,
                minRatio = ContrastEngine.WCAG_NORMAL_TEXT_AA
            )
            if (adapted != 0L) passed++
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        println("[v0.96-BENCH] WCAG ContrastEngine 2k adaptColorForContrastArgb: ${"%.2f".format(elapsedMs)} ms")
        assertTrue(passed == 2_000)
    }

    @Test
    fun benchmarkImpositionComposeSheets200Pages() {
        val dummyBmp = createDummyBitmap()
        val pages = (0 until 199).map { idx ->
            PageItem(
                id = "bench_p_$idx",
                sourceName = "BenchDoc",
                originalPageIndex = idx,
                bitmap = dummyBmp,
                cropRect = if (idx % 5 == 0) CropRect(0.05f, 0.05f, 0.95f, 0.95f) else null,
                pdfPageWidthPt = 595,
                pdfPageHeightPt = 842
            )
        }
        val configs = listOf(
            SheetConfig(layoutMode = LayoutMode.TWO_IN_ONE, impositionOrder = ImpositionOrder.SEQUENTIAL, expandOddFinalPage = true),
            SheetConfig(layoutMode = LayoutMode.FOUR_IN_ONE, impositionOrder = ImpositionOrder.SEQUENTIAL, expandOddFinalPage = true),
            SheetConfig(layoutMode = LayoutMode.TWO_IN_ONE, impositionOrder = ImpositionOrder.BOOKLET, creepPt = 2f),
            SheetConfig(layoutMode = LayoutMode.FOUR_IN_ONE, impositionOrder = ImpositionOrder.CUT_AND_STACK),
            SheetConfig(layoutMode = LayoutMode.EIGHT_IN_ONE, impositionOrder = ImpositionOrder.MINI_ZINE_8)
        )

        // Warmup
        configs.forEach { PdfExporter.composeSheets(pages, it) }

        val startNs = System.nanoTime()
        var totalSheets = 0
        repeat(20) {
            for (cfg in configs) {
                totalSheets += PdfExporter.composeSheets(pages, cfg).size
            }
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        println("[v0.96-BENCH] ComposeSheets 100x (~20k page slots): ${"%.2f".format(elapsedMs)} ms (sheets=$totalSheets)")
        assertTrue(totalSheets > 0)
    }
}
