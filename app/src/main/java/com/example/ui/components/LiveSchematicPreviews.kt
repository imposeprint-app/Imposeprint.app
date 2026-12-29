package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PaginationStyle
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.model.WatermarkPosition
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.ensureWcagContrastOver
import com.example.ui.theme.themedSettingsBorderColor
import com.example.util.tr
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SCHEMATIC_PT_PER_MM = 2.83465f

/**
 * Full-fidelity live schematic canvas rendering every active [SheetConfig] rule:
 * - Paper size & orientation aspect ratio + CMYK soft-proof tint
 * - Margins shading & inter-page gutters
 * - Safe-zone inner dashed guides scaled to safeMarginPt
 * - Bleed magenta frame, corner & gutter trim/crop marks, printer slug bar
 * - Booklet spine fold + creep shift, Mini-Zine 8-fold lines, Poster tiling overlap grid
 * - Duplex back-side X/Y offset ghost outline
 * - Live pagination numbers, sheet footer badge, original source badges, Bates numbering & watermark
 */
@Composable
fun LiveSheetSchematicCanvas(
    config: SheetConfig,
    pageCount: Int = 8,
    accent: Color = MaterialTheme.colorScheme.primary,
    highlightTab: WorkspaceRuleTab? = null,
    modifier: Modifier = Modifier
) {
    val isPoster = config.impositionOrder == ImpositionOrder.POSTER_TILING ||
        config.impositionOrder == ImpositionOrder.POSTER_TILING_ALL
    val isBooklet = config.impositionOrder == ImpositionOrder.BOOKLET
    val isMiniZine = config.impositionOrder == ImpositionOrder.MINI_ZINE_8
    val isCutAndStack = config.impositionOrder == ImpositionOrder.CUT_AND_STACK
    val isStepRepeat = config.impositionOrder == ImpositionOrder.STEP_AND_REPEAT

    val (sheetW, sheetH) = config.getEffectiveDimensions()
    val aspect = (sheetW / sheetH.coerceAtLeast(1f)).coerceIn(0.58f, 1.80f)

    val cols = when {
        isPoster -> config.posterGridCols.coerceIn(1, 4)
        isBooklet -> 2
        isMiniZine -> 4
        else -> config.effectiveCols.coerceIn(1, 4)
    }
    val rows = when {
        isPoster -> config.posterGridRows.coerceIn(1, 4)
        isBooklet -> 1
        isMiniZine -> 2
        else -> config.effectiveRows.coerceIn(1, 4)
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(aspect)
                .testTag("live_sheet_schematic_canvas")
        ) {
            val w = size.width
            val h = size.height
            val cornerPx = 8.dp.toPx()

            // 1. Paper surface (slightly warmer desaturated stock tint when CMYK Soft-Proof is active)
            val paperBg = if (config.cmykSimulationMode) Color(0xFFF3EFE6) else Color.White
            drawRoundRect(
                color = paperBg,
                cornerRadius = CornerRadius(cornerPx, cornerPx)
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.55f),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Reserve bottom strip if Printer Slug is enabled
            val slugReserve = if (config.showPrinterSlug) (h * 0.085f).coerceIn(10.dp.toPx(), 18.dp.toPx()) else 0f
            val usableH = (h - slugReserve).coerceAtLeast(12f)

            val mFrac = if (config.drawMargins) {
                ((config.marginPt / sheetW.coerceAtLeast(1f)) * 2.2f).coerceIn(0.02f, 0.24f)
            } else 0f
            val gFrac = ((config.spacingPt / sheetW.coerceAtLeast(1f)) * 2.2f).coerceIn(0f, 0.14f)

            val mx = w * mFrac
            val my = usableH * mFrac
            val gx = w * gFrac
            val gy = usableH * gFrac

            // 2. Margin frame shading (emphasized on Margins tab)
            if (config.drawMargins && mFrac > 0.005f) {
                val marginTint = accent.copy(alpha = if (highlightTab == WorkspaceRuleTab.MARGINS) 0.22f else 0.13f)
                drawRect(marginTint, Offset(0f, 0f), Size(w, my))
                drawRect(marginTint, Offset(0f, usableH - my), Size(w, my))
                drawRect(marginTint, Offset(0f, my), Size(mx, (usableH - my * 2f).coerceAtLeast(0f)))
                drawRect(marginTint, Offset(w - mx, my), Size(mx, (usableH - my * 2f).coerceAtLeast(0f)))
            }

            // 3. Bleed outer dashed guide
            if (config.showBleedGuide || config.bleedPt > 0.5f) {
                val bInset = (w * (config.bleedPt / sheetW.coerceAtLeast(1f)) * 2.5f).coerceIn(3.dp.toPx(), 14.dp.toPx())
                drawRect(
                    color = Color(0xFFEC4899).copy(alpha = 0.85f),
                    topLeft = Offset(bInset, bInset),
                    size = Size((w - bInset * 2f).coerceAtLeast(4f), (usableH - bInset * 2f).coerceAtLeast(4f)),
                    style = Stroke(
                        width = 1.3.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                    )
                )
            }

            // 4. Inner content area & cells
            val innerW = (w - mx * 2f).coerceAtLeast(10f)
            val innerH = (usableH - my * 2f).coerceAtLeast(10f)
            val cellW = ((innerW - gx * (cols - 1)) / cols).coerceAtLeast(4f)
            val cellH = ((innerH - gy * (rows - 1)) / rows).coerceAtLeast(4f)

            // Highlight inter-page gutter channels when gutter > 0
            if (gx > 1.5f && cols > 1) {
                val gutterColor = Color(0xFFF59E0B).copy(alpha = if (highlightTab == WorkspaceRuleTab.MARGINS) 0.26f else 0.14f)
                for (c in 0 until cols - 1) {
                    val gl = mx + (c + 1) * cellW + c * gx
                    drawRect(gutterColor, Offset(gl, my), Size(gx, innerH))
                }
            }
            if (gy > 1.5f && rows > 1) {
                val gutterColor = Color(0xFFF59E0B).copy(alpha = if (highlightTab == WorkspaceRuleTab.MARGINS) 0.26f else 0.14f)
                for (r in 0 until rows - 1) {
                    val gt = my + (r + 1) * cellH + r * gy
                    drawRect(gutterColor, Offset(mx, gt), Size(innerW, gy))
                }
            }

            // Booklet creep inward shift visualization
            val creepShiftPx = if (isBooklet && config.creepPt > 0.1f) {
                ((config.creepMm / 3f) * (cellW * 0.16f)).coerceIn(1.5.dp.toPx(), cellW * 0.18f)
            } else 0f

            // Duplex back-side X/Y offset ghost outline
            val hasDuplexOffset = abs(config.duplexBackOffsetXMm) > 0.05f || abs(config.duplexBackOffsetYMm) > 0.05f
            if (hasDuplexOffset) {
                val dxPx = (config.duplexBackOffsetXMm / 5f) * 8.dp.toPx()
                val dyPx = (config.duplexBackOffsetYMm / 5f) * 8.dp.toPx()
                drawRect(
                    color = Color(0xFF06B6D4).copy(alpha = 0.65f),
                    topLeft = Offset((mx + dxPx).coerceIn(1f, w - 4f), (my + dyPx).coerceIn(1f, usableH - 4f)),
                    size = Size(innerW.coerceAtMost(w - 2f), innerH.coerceAtMost(usableH - 2f)),
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 3f))
                    )
                )
            }

            val cellFillPrimary = if (config.cmykSimulationMode) Color(0xFF477899) else Color(0xFF0EA5E9)
            val cellFillAlt = if (config.cmykSimulationMode) Color(0xFFB58C45) else Color(0xFFF59E0B)
            val cellStrokePrimary = if (config.cmykSimulationMode) Color(0xFF2B5B7A) else Color(0xFF0284C7)

            val native = drawContext.canvas.nativeCanvas
            val cellLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cellStrokePrimary.toArgb()
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val microPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            val miniZineNumbers = listOf(8, 7, 6, 5, 1, 2, 3, 4)
            var idx = 0
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val baseLeft = mx + c * (cellW + gx)
                    val cl = when {
                        isBooklet && c == 0 -> baseLeft + creepShiftPx
                        isBooklet && c == 1 -> baseLeft - creepShiftPx
                        else -> baseLeft
                    }
                    val ct = my + r * (cellH + gy)
                    val cw = (cellW - creepShiftPx).coerceAtLeast(4f)
                    val ch = cellH

                    val cellAccent = when {
                        isPoster -> cellFillAlt
                        (r + c) % 2 == 0 -> cellFillPrimary
                        else -> cellFillAlt
                    }
                    drawRoundRect(
                        color = cellAccent.copy(alpha = 0.16f),
                        topLeft = Offset(cl, ct),
                        size = Size(cw, ch),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = cellAccent.copy(alpha = 0.78f),
                        topLeft = Offset(cl, ct),
                        size = Size(cw, ch),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Poster overlap / glue-tab visual band on right/bottom interior tile edges
                    if (isPoster && (c < cols - 1 || r < rows - 1)) {
                        val tabSize = (cw * 0.12f).coerceIn(2.dp.toPx(), 5.dp.toPx())
                        if (c < cols - 1) {
                            drawRect(
                                color = Color(0xFFF59E0B).copy(alpha = 0.35f),
                                topLeft = Offset(cl + cw - tabSize, ct),
                                size = Size(tabSize, ch)
                            )
                        }
                        if (r < rows - 1) {
                            drawRect(
                                color = Color(0xFFF59E0B).copy(alpha = 0.35f),
                                topLeft = Offset(cl, ct + ch - tabSize),
                                size = Size(cw, tabSize)
                            )
                        }
                    }

                    // Safe-zone inner dashed rectangle scaled to safeMarginPt
                    if (config.showSafeZoneGuide) {
                        val safeScale = (config.safeMarginMm.coerceIn(2f, 20f) / 20f)
                        val sPadX = (cw * (0.06f + safeScale * 0.14f)).coerceIn(2.dp.toPx(), cw * 0.25f)
                        val sPadY = (ch * (0.06f + safeScale * 0.14f)).coerceIn(2.dp.toPx(), ch * 0.25f)
                        drawRect(
                            color = Color(0xFF16A34A).copy(alpha = 0.85f),
                            topLeft = Offset(cl + sPadX, ct + sPadY),
                            size = Size((cw - sPadX * 2f).coerceAtLeast(2f), (ch - sPadY * 2f).coerceAtLeast(2f)),
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f))
                            )
                        )
                    }

                    // Faux document content lines inside cell for realism
                    if (cw > 18.dp.toPx() && ch > 18.dp.toPx()) {
                        val linePad = cw * 0.18f
                        val lineColor = Color(0xFF64748B).copy(alpha = 0.26f)
                        val lineY1 = ct + ch * 0.34f
                        val lineY2 = ct + ch * 0.46f
                        val lineY3 = ct + ch * 0.58f
                        drawLine(lineColor, Offset(cl + linePad, lineY1), Offset(cl + cw - linePad, lineY1), 1.4.dp.toPx())
                        drawLine(lineColor, Offset(cl + linePad, lineY2), Offset(cl + cw - linePad * 1.3f, lineY2), 1.2.dp.toPx())
                        drawLine(lineColor, Offset(cl + linePad, lineY3), Offset(cl + cw - linePad * 1.6f, lineY3), 1.2.dp.toPx())
                    }

                    // Page number label inside cell
                    val displayLabel = when {
                        isPoster -> "T${idx + 1}"
                        isBooklet -> if (c == 0) "${pageCount.coerceAtLeast(4)}" else "1"
                        isMiniZine -> "${miniZineNumbers.getOrElse(idx) { idx + 1 }}"
                        isStepRepeat -> "1"
                        isCutAndStack -> if (idx == 0) "1" else "${(pageCount / 2).coerceAtLeast(2) + idx}"
                        else -> "${idx + 1}"
                    }
                    if (cw > 12.dp.toPx() && ch > 12.dp.toPx()) {
                        cellLabelPaint.textSize = (minOf(cw, ch) * 0.26f).coerceIn(7.sp.toPx(), 13.sp.toPx())
                        cellLabelPaint.color = cellAccent.copy(alpha = 0.92f).toArgb()
                        native.drawText(
                            displayLabel,
                            cl + cw / 2f,
                            ct + ch * 0.26f + cellLabelPaint.textSize * 0.3f,
                            cellLabelPaint
                        )
                    }

                    // Original Source Page Badge (top-left pill in each cell)
                    if (config.showOriginalBadge && cw > 14.dp.toPx() && ch > 14.dp.toPx()) {
                        val badgeW = (cw * 0.32f).coerceIn(11.dp.toPx(), 20.dp.toPx())
                        val badgeH = 8.dp.toPx()
                        drawRoundRect(
                            color = Color(0xFF1E293B).copy(alpha = 0.86f),
                            topLeft = Offset(cl + 2.dp.toPx(), ct + 2.dp.toPx()),
                            size = Size(badgeW, badgeH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                        microPaint.color = Color.White.toArgb()
                        microPaint.textSize = 5.5.sp.toPx()
                        native.drawText(
                            "P${idx + 1}",
                            cl + 2.dp.toPx() + badgeW / 2f,
                            ct + 2.dp.toPx() + badgeH * 0.76f,
                            microPaint
                        )
                    }

                    // Pagination Style preview inside each cell
                    if (config.paginationStyle != PaginationStyle.NONE && cw > 14.dp.toPx() && ch > 14.dp.toPx()) {
                        val pgText = when (config.paginationStyle) {
                            PaginationStyle.NUMERIC -> displayLabel
                            PaginationStyle.PAGE_OF_TOTAL -> "$displayLabel/${pageCount.coerceAtLeast(cols * rows)}"
                            PaginationStyle.OUTER_CORNER -> displayLabel
                            PaginationStyle.NONE -> ""
                        }
                        microPaint.color = Color(0xFF0F172A).toArgb()
                        microPaint.textSize = (minOf(cw, ch) * 0.16f).coerceIn(5.5.sp.toPx(), 8.5.sp.toPx())
                        val px = when (config.paginationStyle) {
                            PaginationStyle.OUTER_CORNER -> if (c == 0) cl + cw * 0.18f else cl + cw * 0.82f
                            else -> cl + cw / 2f
                        }
                        native.drawText(pgText, px, ct + ch - 3.dp.toPx(), microPaint)
                    }

                    idx++
                }
            }

            // 5. Special fold/slit guides for Booklet & Mini-Zine
            if (isBooklet) {
                val midX = w / 2f
                drawLine(
                    color = Color(0xFF7C3AED),
                    start = Offset(midX, 2.dp.toPx()),
                    end = Offset(midX, usableH - 2.dp.toPx()),
                    strokeWidth = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                )
                // Saddle-stitch staple ticks
                val stapleLen = 5.dp.toPx()
                drawLine(Color(0xFF7C3AED), Offset(midX, usableH * 0.28f), Offset(midX, usableH * 0.28f + stapleLen), 2.5.dp.toPx())
                drawLine(Color(0xFF7C3AED), Offset(midX, usableH * 0.68f), Offset(midX, usableH * 0.68f + stapleLen), 2.5.dp.toPx())
            } else if (isMiniZine) {
                val midY = usableH / 2f
                // Center slit line (middle 2 columns)
                drawLine(
                    color = Color(0xFFEF4444),
                    start = Offset(mx + cellW + gx * 0.5f, midY),
                    end = Offset(w - mx - cellW - gx * 0.5f, midY),
                    strokeWidth = 1.8.dp.toPx()
                )
            }

            // 6. Crop & Trim Marks (corner + inter-cell ticks scaled to cropMarkLengthPt)
            if (config.showCutLines) {
                val markLen = ((config.cropMarkLengthPt / 12f) * 7.dp.toPx()).coerceIn(4.dp.toPx(), 12.dp.toPx())
                val markColor = Color(0xFF0F172A)
                val strokeW = (config.cropMarkWeightPt * 1.4f).dp.toPx().coerceIn(1.dp.toPx(), 2.2.dp.toPx())
                // Outer 4 corners
                drawLine(markColor, Offset(mx, 0f), Offset(mx, markLen), strokeW)
                drawLine(markColor, Offset(0f, my), Offset(markLen, my), strokeW)
                drawLine(markColor, Offset(w - mx, 0f), Offset(w - mx, markLen), strokeW)
                drawLine(markColor, Offset(w, my), Offset(w - markLen, my), strokeW)
                drawLine(markColor, Offset(mx, usableH), Offset(mx, usableH - markLen), strokeW)
                drawLine(markColor, Offset(0f, usableH - my), Offset(markLen, usableH - my), strokeW)
                drawLine(markColor, Offset(w - mx, usableH), Offset(w - mx, usableH - markLen), strokeW)
                drawLine(markColor, Offset(w, usableH - my), Offset(w - markLen, usableH - my), strokeW)
                // Center cut ticks between columns
                if (cols > 1) {
                    for (c in 0 until cols - 1) {
                        val cx = mx + (c + 1) * cellW + c * gx + gx / 2f
                        drawLine(markColor, Offset(cx, 0f), Offset(cx, markLen * 0.8f), strokeW)
                        drawLine(markColor, Offset(cx, usableH), Offset(cx, usableH - markLen * 0.8f), strokeW)
                    }
                }
            }

            // 7. Sheet Number footer badge
            if (config.showSheetPageNumbers) {
                val pillW = 36.dp.toPx()
                val pillH = 9.dp.toPx()
                val py = (usableH - pillH - 2.dp.toPx()).coerceAtLeast(2f)
                drawRoundRect(
                    color = accent.copy(alpha = 0.88f),
                    topLeft = Offset((w - pillW) / 2f, py),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                microPaint.color = Color.White.toArgb()
                microPaint.textSize = 5.8.sp.toPx()
                native.drawText("Sheet 1", w / 2f, py + pillH * 0.74f, microPaint)
            }

            // 8. Bates Legal Numbering stamp (bottom-right)
            if (config.showBatesNumbering) {
                val batesCode = "${config.batesPrefix}${config.batesStartNumber.toString().padStart(config.batesDigits, '0')}"
                microPaint.color = Color(0xFFB91C1C).toArgb()
                microPaint.textSize = 6.sp.toPx()
                microPaint.textAlign = Paint.Align.RIGHT
                native.drawText(batesCode, w - 4.dp.toPx(), usableH - 3.dp.toPx(), microPaint)
                microPaint.textAlign = Paint.Align.CENTER
            }

            // 9. Live Watermark Stamp overlay
            if (config.watermarkText.isNotBlank()) {
                val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color(0xFF334155).copy(alpha = config.watermarkOpacity.coerceIn(0.12f, 0.75f)).toArgb()
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = (w * 0.13f).coerceIn(9.sp.toPx(), 18.sp.toPx())
                }
                val wmText = config.watermarkText.take(18)
                native.save()
                when (config.watermarkPosition) {
                    WatermarkPosition.DIAGONAL -> {
                        native.rotate(-30f, w / 2f, usableH / 2f)
                        native.drawText(wmText, w / 2f, usableH / 2f + wmPaint.textSize * 0.35f, wmPaint)
                    }
                    WatermarkPosition.HEADER -> {
                        wmPaint.textSize = (w * 0.08f).coerceIn(7.sp.toPx(), 11.sp.toPx())
                        native.drawText(wmText, w / 2f, (my * 0.65f).coerceAtLeast(10.dp.toPx()), wmPaint)
                    }
                    WatermarkPosition.FOOTER -> {
                        wmPaint.textSize = (w * 0.08f).coerceIn(7.sp.toPx(), 11.sp.toPx())
                        native.drawText(wmText, w / 2f, usableH - 4.dp.toPx(), wmPaint)
                    }
                }
                native.restore()
            }

            // 10. Printer Slug & Job Bar at bottom
            if (config.showPrinterSlug && slugReserve > 0f) {
                drawRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(0f, usableH),
                    size = Size(w, slugReserve)
                )
                // CMYK registration color dots
                val dotR = (slugReserve * 0.22f).coerceIn(1.8.dp.toPx(), 3.dp.toPx())
                val dotY = usableH + slugReserve / 2f
                listOf(Color(0xFF06B6D4), Color(0xFFEC4899), Color(0xFFFACC15), Color.White).forEachIndexed { i, c ->
                    drawCircle(c, dotR, Offset(6.dp.toPx() + i * (dotR * 2.6f), dotY))
                }
                microPaint.color = Color.White.toArgb()
                microPaint.textSize = (slugReserve * 0.48f).coerceIn(5.sp.toPx(), 7.5.sp.toPx())
                microPaint.textAlign = Paint.Align.RIGHT
                val slugText = "${config.paperSize.name} • ${config.paperStockGsm}gsm • ${if (config.cmykSimulationMode) "CMYK" else "RGB"}"
                native.drawText(slugText, w - 5.dp.toPx(), usableH + slugReserve * 0.68f, microPaint)
                microPaint.textAlign = Paint.Align.CENTER
            }
        }
    }
}

/**
 * Dynamic compact miniature live schematic badge used in the bottom dock preview button,
 * Settings Hub cards, and Prepress Profile items. Dynamically reflects the exact active layout,
 * Poster grid, Booklet fold spine, Mini-Zine 4×2, margins, bleed, and trim marks!
 */
@Composable
fun CompactLiveSchematicThumbnail(
    config: SheetConfig,
    width: Dp = 48.dp,
    height: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val isPoster = config.impositionOrder == ImpositionOrder.POSTER_TILING ||
        config.impositionOrder == ImpositionOrder.POSTER_TILING_ALL
    val isBooklet = config.impositionOrder == ImpositionOrder.BOOKLET
    val isMiniZine = config.impositionOrder == ImpositionOrder.MINI_ZINE_8

    val cols = when {
        isPoster -> config.posterGridCols.coerceIn(1, 4)
        isBooklet -> 2
        isMiniZine -> 4
        else -> config.effectiveCols.coerceIn(1, 4)
    }
    val rows = when {
        isPoster -> config.posterGridRows.coerceIn(1, 4)
        isBooklet -> 1
        isMiniZine -> 2
        else -> config.effectiveRows.coerceIn(1, 3)
    }

    Canvas(modifier = modifier.size(width = width, height = height)) {
        val w = size.width
        val h = size.height
        val pad = if (config.drawMargins && config.marginPt > 1f) 3.dp.toPx() else 1.5.dp.toPx()
        val gap = if (config.spacingPt > 2f) 2.5.dp.toPx() else 1.5.dp.toPx()

        // Bleed micro-border if enabled
        if (config.showBleedGuide || config.bleedPt > 0.5f) {
            drawRoundRect(
                color = Color(0xFFEC4899).copy(alpha = 0.85f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 2f)))
            )
        }

        val innerW = (w - pad * 2f).coerceAtLeast(6f)
        val innerH = (h - pad * 2f).coerceAtLeast(6f)
        val cellW = ((innerW - gap * (cols - 1)) / cols).coerceAtLeast(3f)
        val cellH = ((innerH - gap * (rows - 1)) / rows).coerceAtLeast(3f)

        val native = drawContext.canvas.nativeCanvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var idx = 0
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cl = pad + c * (cellW + gap)
                val ct = pad + r * (cellH + gap)
                val isFirst = (r + c) % 2 == 0
                val fill = when {
                    isPoster -> Color(0xFFFDE68A)
                    isFirst -> Color(0xFF93C5FD)
                    else -> Color(0xFFFDE68A)
                }
                val stroke = when {
                    isPoster -> Color(0xFFD97706)
                    isFirst -> Color(0xFF2563EB)
                    else -> Color(0xFFD97706)
                }
                val txtColor = if (isFirst && !isPoster) Color(0xFF1E3A8A) else Color(0xFF92400E)

                drawRoundRect(
                    color = fill,
                    topLeft = Offset(cl, ct),
                    size = Size(cellW, cellH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawRoundRect(
                    color = stroke,
                    topLeft = Offset(cl, ct),
                    size = Size(cellW, cellH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = 0.9.dp.toPx())
                )

                if (cellW >= 9.dp.toPx() && cellH >= 10.dp.toPx()) {
                    paint.color = txtColor.toArgb()
                    paint.textSize = (minOf(cellW, cellH) * 0.56f).coerceIn(6.sp.toPx(), 10.sp.toPx())
                    val lbl = when {
                        isBooklet -> if (c == 0) "4" else "1"
                        isPoster -> "${idx + 1}"
                        else -> "${idx + 1}"
                    }
                    native.drawText(lbl, cl + cellW / 2f, ct + cellH / 2f + paint.textSize * 0.36f, paint)
                }
                idx++
            }
        }

        // Booklet spine indicator
        if (isBooklet) {
            drawLine(
                color = Color(0xFF7C3AED),
                start = Offset(w / 2f, 0f),
                end = Offset(w / 2f, h),
                strokeWidth = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 2f))
            )
        }

        // Tiny trim corner ticks when cut lines are enabled
        if (config.showCutLines) {
            val tick = 3.dp.toPx()
            val tc = Color(0xFF0F172A)
            drawLine(tc, Offset(0f, 0f), Offset(tick, 0f), 1.dp.toPx())
            drawLine(tc, Offset(0f, 0f), Offset(0f, tick), 1.dp.toPx())
            drawLine(tc, Offset(w, h), Offset(w - tick, h), 1.dp.toPx())
            drawLine(tc, Offset(w, h), Offset(w, h - tick), 1.dp.toPx())
        }
    }
}

/**
 * Inline Bleed & Marks visual diagnostics strip: shows live CMYK ink gamut comparison,
 * Booklet Creep Spine shift diagram, and Duplex Front/Back registration crosshair.
 */
@Composable
fun BleedMarksMicroPreviewStrip(
    config: SheetConfig,
    titleColor: Color,
    subColor: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val chipBg = if (isLiquid) {
        Color.White.copy(alpha = if (isLightTone) 0.52f else 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val chipBorder = themedSettingsBorderColor()
    val readableAccent = accent.ensureWcagContrastOver(
        MaterialTheme.colorScheme.surface,
        ContrastEngine.WCAG_NORMAL_TEXT_AA
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Duplex Alignment Mini-Preview
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = chipBg,
            border = BorderStroke(1.dp, chipBorder),
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = tr("Duplex Shift"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Canvas(modifier = Modifier.size(width = 58.dp, height = 36.dp)) {
                    val w = size.width
                    val h = size.height
                    // Front sheet
                    drawRoundRect(
                        color = Color(0xFF0EA5E9).copy(alpha = 0.25f),
                        topLeft = Offset(8.dp.toPx(), 4.dp.toPx()),
                        size = Size(w - 16.dp.toPx(), h - 8.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color(0xFF0284C7),
                        topLeft = Offset(8.dp.toPx(), 4.dp.toPx()),
                        size = Size(w - 16.dp.toPx(), h - 8.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        style = Stroke(1.dp.toPx())
                    )
                    // Back sheet shifted by duplexBackOffsetXMm
                    val shiftX = (config.duplexBackOffsetXMm / 5f) * 7.dp.toPx()
                    drawRoundRect(
                        color = Color(0xFFEC4899),
                        topLeft = Offset((8.dp.toPx() + shiftX).coerceIn(1f, w - 18.dp.toPx()), 4.dp.toPx()),
                        size = Size(w - 16.dp.toPx(), h - 8.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        style = Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f)))
                    )
                }
                Text(
                    text = "${String.format(Locale.US, "%+.1f", config.duplexBackOffsetXMm)} mm",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = readableAccent,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 2. Booklet Creep Mini-Preview
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = chipBg,
            border = BorderStroke(1.dp, chipBorder),
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = tr("Spine Creep"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Canvas(modifier = Modifier.size(width = 58.dp, height = 36.dp)) {
                    val w = size.width
                    val h = size.height
                    val creepFrac = (config.creepMm / 3f).coerceIn(0f, 1f)
                    val cx = w / 2f
                    // Outer & inner folded leaves
                    for (layer in 0..2) {
                        val inset = layer * 2.5.dp.toPx()
                        val extend = layer * creepFrac * 5.dp.toPx()
                        val y = 8.dp.toPx() + layer * 7.dp.toPx()
                        drawLine(
                            color = if (layer == 2) accent else Color(0xFF64748B),
                            start = Offset(6.dp.toPx() - extend * 0.4f, y),
                            end = Offset(w - 6.dp.toPx() + extend * 0.4f, y),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    // Center spine fold line
                    drawLine(
                        color = Color(0xFF7C3AED),
                        start = Offset(cx, 2.dp.toPx()),
                        end = Offset(cx, h - 2.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 2f))
                    )
                }
                Text(
                    text = "${String.format(Locale.US, "%.2f", config.creepMm)} mm",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = readableAccent,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 3. Color Gamut Preview (CMYK vs RGB)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = chipBg,
            border = BorderStroke(1.dp, chipBorder),
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (config.cmykSimulationMode) "CMYK Ink" else "sRGB Vivid",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(36.dp)
                ) {
                    val swatches = if (config.cmykSimulationMode) {
                        listOf(Color(0xFF2B8CB0), Color(0xFFB8457F), Color(0xFFD4B53B), Color(0xFF2A2A2D))
                    } else {
                        listOf(Color(0xFF00D4FF), Color(0xFFFF1E8E), Color(0xFFFFE600), Color(0xFF0F172A))
                    }
                    swatches.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                    }
                }
                Text(
                    text = if (config.cmykSimulationMode) tr("Proof ON") else tr("Standard"),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = if (config.cmykSimulationMode) readableAccent else subColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Inline Paper & Rules visual preview strip: shows live GSM Spine Thickness cross-section
 * and Odd Final Page expansion diagram.
 */
@Composable
fun PaperRulesMicroPreviewStrip(
    config: SheetConfig,
    pageCount: Int,
    titleColor: Color,
    subColor: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val chipBg = if (isLiquid) {
        Color.White.copy(alpha = if (isLightTone) 0.52f else 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val chipBorder = themedSettingsBorderColor()
    val readableAccent = accent.ensureWcagContrastOver(
        MaterialTheme.colorScheme.surface,
        ContrastEngine.WCAG_NORMAL_TEXT_AA
    )
    val emeraldReadable = LocalThemeColorfulPalette.current.emerald.ensureWcagContrastOver(
        MaterialTheme.colorScheme.surface,
        ContrastEngine.WCAG_NORMAL_TEXT_AA
    )
    val spineMm = config.calculateSpineThicknessMm(pageCount.coerceAtLeast(2))

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Spine Thickness Cross-Section Preview
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = chipBg,
            border = BorderStroke(1.dp, chipBorder),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Canvas(modifier = Modifier.size(width = 34.dp, height = 38.dp)) {
                    val spineW = ((config.paperStockGsm / 160f) * 14.dp.toPx()).coerceIn(5.dp.toPx(), 16.dp.toPx())
                    val left = (size.width - spineW) / 2f
                    // Book block cross-section
                    drawRoundRect(
                        color = accent.copy(alpha = 0.25f),
                        topLeft = Offset(left, 3.dp.toPx()),
                        size = Size(spineW, size.height - 6.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(left, 3.dp.toPx()),
                        size = Size(spineW, size.height - 6.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        style = Stroke(1.3.dp.toPx())
                    )
                    // Sheet lines
                    val sheets = 4
                    for (i in 1 until sheets) {
                        val x = left + (spineW * i / sheets)
                        drawLine(accent.copy(alpha = 0.6f), Offset(x, 5.dp.toPx()), Offset(x, size.height - 5.dp.toPx()), 0.8.dp.toPx())
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${config.paperStockGsm} GSM",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor
                    )
                    Text(
                        text = "${tr("Spine")}: ${String.format(Locale.US, "%.1f", spineMm)} mm",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        color = readableAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${pageCount.coerceAtLeast(2)} ${tr("pages")}",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = subColor
                    )
                }
            }
        }

        // Odd Final Page Fit Preview
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = chipBg,
            border = BorderStroke(1.dp, chipBorder),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Canvas(modifier = Modifier.size(width = 40.dp, height = 30.dp)) {
                    drawRoundRect(
                        color = Color.White,
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        color = chipBorder,
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(1.dp.toPx())
                    )
                    if (config.expandOddFinalPage) {
                        drawRoundRect(
                            color = Color(0xFF10B981).copy(alpha = 0.28f),
                            topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                            size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFF10B981),
                            topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                            size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                            style = Stroke(1.dp.toPx())
                        )
                    } else {
                        val halfW = (size.width - 8.dp.toPx()) / 2f
                        drawRoundRect(
                            color = accent.copy(alpha = 0.28f),
                            topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                            size = Size(halfW, size.height - 6.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                        drawRoundRect(
                            color = subColor.copy(alpha = 0.35f),
                            topLeft = Offset(5.dp.toPx() + halfW, 3.dp.toPx()),
                            size = Size(halfW, size.height - 6.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                            style = Stroke(0.9.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 2f)))
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Odd Last Page"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (config.expandOddFinalPage) {
                            if (config.rotateExpandedOddPage) tr("Full + Rotate") else tr("Full Sheet")
                        } else tr("Half + Blank"),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        color = if (config.expandOddFinalPage) emeraldReadable else subColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Live Theme, Surface & Typography Preview card for Studio Settings -> Customisation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveSettingsThemePreviewCard(
    themeDisplayName: String,
    uiFontScale: Float,
    isLiquidTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val isPureWhite = LocalIsPureWhiteTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current

    val surfaceBg = when {
        isLiquidTheme -> Color.White.copy(alpha = if (isLightTone) 0.56f else 0.14f)
        isPureWhite -> Color.White
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val textColor = if (isLiquidTheme && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquidTheme && !isLightTone) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
        color = surfaceBg,
        border = BorderStroke(
            1.dp,
            com.example.ui.theme.themedSettingsBorderColor()
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_live_theme_preview")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = colorful.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = tr("Live Theme & Scale Preview"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = textColor
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (isLiquidTheme) tr("Liquid Glass") else tr("M3 Expressive"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            // Miniature live app preview card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isLiquidTheme) {
                    Color.White.copy(alpha = if (isLightTone) 0.65f else 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = themeDisplayName,
                            fontSize = (14.5f * uiFontScale.coerceIn(0.85f, 1.25f)).sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${tr("Text Scale")} ${(uiFontScale * 100).roundToInt()}% • ${tr("Live Studio Chrome")}",
                            fontSize = (11f * uiFontScale.coerceIn(0.85f, 1.20f)).sp,
                            color = subColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary,
                            MaterialTheme.colorScheme.tertiary
                        ).forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Live Units, Language & Paper Cost Estimator Preview Card for Studio Settings -> App Settings.
 */
@Composable
fun LiveAppUnitsCostPreviewCard(
    unit: String,
    currencySymbol: String,
    costPerSheet: Float,
    autoDraftEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current

    val surfaceBg = if (isLiquid) {
        Color.White.copy(alpha = if (isLightTone) 0.56f else 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val textColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.74f) else MaterialTheme.colorScheme.onSurfaceVariant

    val sampleMargin = when (unit) {
        "in" -> "0.39 in"
        "pt" -> "28.3 pt"
        else -> "10.0 mm"
    }
    val sampleSheetCost = String.format(Locale.US, "%s%.2f", currencySymbol, costPerSheet * 10f)

    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
        color = surfaceBg,
        border = BorderStroke(
            1.dp,
            com.example.ui.theme.themedSettingsBorderColor()
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_live_units_preview")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Straighten,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "${tr("Ruler Preview")}: $sampleMargin",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = textColor
                    )
                    Text(
                        text = "${tr("10 Sheets Est.")}: $sampleSheetCost • ${if (autoDraftEnabled) tr("Auto-Draft ON") else tr("Manual Save")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = subColor
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = unit.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}


