package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.SheetConfig
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.LocalIsCustomTheme
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.tr
import java.io.File
import kotlin.random.Random

/**
 * FreshOffThePressCelebrationDialog:
 * Celebratory, interactive share & completion dialog appearing when an imposition PDF finishes compiling.
 * Strictly adheres to the app's global Material 3 dynamic color scheme, with adaptive landscape rearranging.
 */
@Composable
fun FreshOffThePressCelebrationDialog(
    fileName: String,
    sheetCount: Int,
    pageCount: Int,
    config: SheetConfig,
    exportedUri: Uri? = null,
    exportedFile: File? = null,
    onOpenPdf: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onPrint: (() -> Unit)? = null,
    onSaveToDrive: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    // Animation 1: Publication slide out from press tray
    val bookletSlideY = remember { Animatable(-80f) }
    // Animation 2: Wax seal stamp scale bounce
    val sealScale = remember { Animatable(0f) }
    // Animation 3: Confetti burst expansion
    val confettiProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        coroutineScope {
            // 1. Slide book down onto press tray with calibrated spring bounce
            launch {
                bookletSlideY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.56f, stiffness = 360f)
                )
            }
            // 2. Stamp wax seal as booklet lands
            launch {
                delay(130)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                sealScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.44f, stiffness = 580f)
                )
            }
            // 3. Burst CMYK confetti right on wax seal impact
            launch {
                delay(180)
                confettiProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(1050, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    FullScreenStudioDialog(onDismissRequest = onDismiss) { dismissAnimated ->
        val isPureWhite = LocalIsPureWhiteTheme.current
        val isCustom = LocalIsCustomTheme.current
        val isLiquid = LocalIsLiquidTheme.current
        val isLightTone = LocalIsLiquidLightTone.current
        val colorful = LocalThemeColorfulPalette.current
        val heroTitleColor = when {
            isLiquid && !isLightTone -> Color.White
            isLiquid && isLightTone -> Color(0xFF0F172A)
            else -> MaterialTheme.colorScheme.onSurface
        }
        val heroSubColor = when {
            isLiquid && !isLightTone -> Color.White.copy(alpha = 0.80f)
            isLiquid && isLightTone -> Color(0xFF334155)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        val exportFormatLabel = remember(fileName) {
            fileName.substringAfterLast('.', "PDF").uppercase().take(8).ifBlank { "PDF" }
        }
        val sheetsSaved = (pageCount - sheetCount).coerceAtLeast(0)
        val weaveyExportMessage = remember(exportFormatLabel, sheetsSaved, config.impositionOrder, sheetCount) {
            val layoutHighlight = when (config.impositionOrder) {
                com.example.model.ImpositionOrder.BOOKLET ->
                    "Your saddle-stitch booklet signature is perfectly paired — just print double-sided, fold down the center, and staple!"
                com.example.model.ImpositionOrder.MINI_ZINE_8 ->
                    "Your 8-panel pocket Mini-Zine is laid out and ready to fold into a tiny handmade zine!"
                com.example.model.ImpositionOrder.POSTER_TILING ->
                    "Your multi-sheet poster tiles are aligned with precision — print, trim, and assemble your wall-sized print!"
                else ->
                    "Your $exportFormatLabel file is verified, sharp, and ready to open, print, or share right away."
            }
            if (sheetsSaved > 0) {
                val unit = if (sheetsSaved == 1) "sheet" else "sheets"
                "Amazing job — we saved $sheetsSaved $unit of paper across $sheetCount output ${if (sheetCount == 1) "sheet" else "sheets"}! $layoutHighlight"
            } else {
                "Fresh off the press and sealed with care! $layoutHighlight"
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Confetti particle overlay
            if (confettiProgress.value > 0f) {
                CmykConfettiCanvas(
                    progress = confettiProgress.value,
                    modifier = Modifier.fillMaxSize()
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isLandscape = maxWidth > maxHeight

                    if (isLandscape) {
                        // LANDSCAPE MODE: 2-Column Responsive Layout
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            // Top Bar with Close button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colorful.emerald.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, colorful.emerald.copy(alpha = 0.6f)),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Verified,
                                                contentDescription = null,
                                                tint = colorful.emerald,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = tr("Fresh Off the Press!"),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = heroTitleColor
                                    )
                                }

                                StudioCircleActionButton(
                                    icon = Icons.Default.Close,
                                    contentDescription = tr("Close"),
                                    tint = if (isPureWhite) colorful.coral else heroTitleColor,
                                    onClick = dismissAnimated,
                                    modifier = Modifier.testTag("close_celebration_dialog")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                // Left Side: Weavey Celebration + Press Tray Bed & Publication
                                Column(
                                    modifier = Modifier
                                        .weight(0.92f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    WeaveyGreetingBanner(
                                        mood = WeaveyMood.CELEBRATE,
                                        badgeText = tr("IMPO • EXPORT COMPLETE"),
                                        headline = tr("Woohoo! Fresh off the press!"),
                                        message = tr(weaveyExportMessage),
                                        accent = colorful.emerald
                                    )

                                    PressTrayStage(
                                        bookletSlideY = bookletSlideY.value,
                                        sealScale = sealScale.value
                                    )
                                }

                                // Right Side: Prepress Production Receipt & Action Buttons
                                Column(
                                    modifier = Modifier
                                        .weight(1.08f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PrepressReceiptCard(
                                        fileName = fileName,
                                        pageCount = pageCount,
                                        sheetCount = sheetCount,
                                        config = config
                                    )

                                    CelebrationActionButtons(
                                        onOpenPdf = onOpenPdf,
                                        onShare = onShare,
                                        onPrint = onPrint,
                                        onSaveToDrive = onSaveToDrive,
                                        onDismiss = dismissAnimated
                                    )
                                }
                            }
                        }
                    } else {
                        // PORTRAIT MODE: Clean Single-Column Vertical Flow
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Top Close
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                StudioCircleActionButton(
                                    icon = Icons.Default.Close,
                                    contentDescription = tr("Close"),
                                    tint = if (isPureWhite) colorful.coral else heroTitleColor,
                                    onClick = dismissAnimated,
                                    modifier = Modifier.testTag("close_celebration_dialog")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Weavey celebrating the completed export
                            WeaveyGreetingBanner(
                                mood = WeaveyMood.CELEBRATE,
                                badgeText = tr("IMPO • EXPORT COMPLETE"),
                                headline = tr("Woohoo! Fresh off the press!"),
                                message = tr(weaveyExportMessage),
                                accent = colorful.emerald,
                                modifier = Modifier.widthIn(max = 560.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Animated Offset Press Tray Stage
                            PressTrayStage(
                                bookletSlideY = bookletSlideY.value,
                                sealScale = sealScale.value
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = tr("Fresh Off the Press!"),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = heroTitleColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tr("Imposition signature successfully synthesized & verified."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = heroSubColor,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Prepress Production Receipt
                            PrepressReceiptCard(
                                fileName = fileName,
                                pageCount = pageCount,
                                sheetCount = sheetCount,
                                config = config
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            // Action Buttons (Open, Share, Print, Drive, Done)
                            CelebrationActionButtons(
                                onOpenPdf = onOpenPdf,
                                onShare = onShare,
                                onPrint = onPrint,
                                onSaveToDrive = onSaveToDrive,
                                onDismiss = dismissAnimated
                            )
                        }
                    }
                }
            }
        }
    }

@Composable
private fun PressTrayStage(
    bookletSlideY: Float,
    sealScale: Float
) {
    val isPureWhite = LocalIsPureWhiteTheme.current
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp),
        contentAlignment = Alignment.Center
    ) {
        // Press Tray Bed
        Surface(
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
            color = if (isPureWhite) Color.White else themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(160.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Subtle calibration grid lines + corner registration marks on press tray
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 24.dp.toPx()
                    var y = step
                    while (y < size.height) {
                        drawLine(
                            color = outlineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        y += step
                    }
                    val pad = 12.dp.toPx()
                    val tick = 9.dp.toPx()
                    val markColor = Color(0xFF2563EB).copy(alpha = 0.40f)
                    val markW = 1.4.dp.toPx()
                    // Corner registration ticks
                    drawLine(markColor, Offset(pad, pad), Offset(pad + tick, pad), markW)
                    drawLine(markColor, Offset(pad, pad), Offset(pad, pad + tick), markW)
                    drawLine(markColor, Offset(size.width - pad, pad), Offset(size.width - pad - tick, pad), markW)
                    drawLine(markColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + tick), markW)
                    drawLine(markColor, Offset(pad, size.height - pad), Offset(pad + tick, size.height - pad), markW)
                    drawLine(markColor, Offset(pad, size.height - pad), Offset(pad, size.height - pad - tick), markW)
                    drawLine(markColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - tick, size.height - pad), markW)
                    drawLine(markColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - tick), markW)
                }
            }
        }

        // Bound publication sliding out
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = 16.dp,
            border = BorderStroke(1.2.dp, Color(0xFF2563EB).copy(alpha = 0.25f)),
            modifier = Modifier
                .width(178.dp)
                .height(128.dp)
                .graphicsLayer {
                    translationY = bookletSlideY
                    rotationZ = -2.5f // Natural realistic paper tilt on delivery tray
                }
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(11.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PageWeaverBrandIcon(size = 22.dp, cornerRadius = 6.dp)
                            Text(
                                text = tr("PAGE WEAVER"),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.4.sp
                            )
                        }
                        Icon(
                            imageVector = PageWeaverIcons.BookletFold,
                            contentDescription = null,
                            tint = Color(0xFF0891B2),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    // Miniature imposed spread graphic on printed proof
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF1D4ED8).copy(alpha = 0.14f))
                                .padding(6.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF2563EB))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f))
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0891B2).copy(alpha = 0.14f))
                                .padding(6.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.68f)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF0891B2))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Golden Wax Seal Stamp "PRINT READY"
        Surface(
            shape = CircleShape,
            color = Color(0xFFF59E0B), // Golden wax
            shadowElevation = 18.dp,
            border = BorderStroke(2.dp, Color(0xFFFEF3C7)),
            modifier = Modifier
                .size(72.dp)
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 10.dp)
                .scale(sealScale)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFFFDE68A), Color(0xFFD97706))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = tr("Verified Print Ready"),
                        tint = Color(0xFF78350F),
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tr("PRINT READY"),
                        color = Color(0xFF78350F),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 7.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PrepressReceiptCard(
    fileName: String,
    pageCount: Int,
    sheetCount: Int,
    config: SheetConfig
) {
    val colorful = LocalThemeColorfulPalette.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainer)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = tr("FILE SPECIFICATION"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val rawFormatBadgeLabel = remember(fileName) {
                    val lower = fileName.lowercase()
                    when {
                        lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "JPEG Image"
                        lower.endsWith(".png") -> "PNG Image"
                        lower.endsWith(".webp") -> "WebP Image"
                        lower.endsWith(".docx") -> "DOCX Document (DOCX)"
                        lower.endsWith(".pptx") -> "Slide Deck (PPTX)"
                        lower.endsWith(".txt") -> "Plain Text (TXT)"
                        lower.endsWith(".zip") -> "Image Bundle (ZIP)"
                        else -> "Lossless Vector PDF"
                    }
                }
                Text(
                    text = tr(rawFormatBadgeLabel),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorful.cyan
                )
            }

            Text(
                text = fileName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ReceiptRow(tr("Original Pages"), "$pageCount ${tr("pages")}")
            ReceiptRow(tr("Physical Sheets"), "$sheetCount ${tr("sheets")} (${config.paperSize.name})")
            ReceiptRow(tr("Layout Method"), "${tr(config.layoutMode.label)} • ${tr(config.impositionOrder.label)}")
            ReceiptRow(tr("Paper Spec"), "${config.paperSize.name} • ${config.paperStockGsm} gsm")

            val paperSaved = (pageCount - sheetCount).coerceAtLeast(0)
            if (paperSaved > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colorful.emerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colorful.emerald.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Eco,
                            contentDescription = null,
                            tint = colorful.emerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${tr("Saved")} $paperSaved ${tr(if (paperSaved > 1) "physical sheets of paper!" else "physical sheet of paper!")}",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CelebrationActionButtons(
    onOpenPdf: (() -> Unit)?,
    onShare: (() -> Unit)?,
    onPrint: (() -> Unit)?,
    onSaveToDrive: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val actionFontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    val stackSecondaryActions = actionFontScale >= 1.25f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (onOpenPdf != null) {
            ExpressiveMorphSurface(
                onClick = onOpenPdf,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                border = themedButtonBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("celebration_open_pdf_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("Open Exported File"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val shareButton: @Composable (Modifier) -> Unit = { btnMod ->
            if (onShare != null) {
                ExpressiveMorphSurface(
                    onClick = onShare,
                    shape = RoundedCornerShape(12.dp),
                    color = if (isPureWhite) colorful.cyan.copy(alpha = 0.12f) else themedCardContainerColor(MaterialTheme.colorScheme.secondaryContainer),
                    contentColor = if (isPureWhite) colorful.cyan else MaterialTheme.colorScheme.onSecondaryContainer,
                    border = themedOutlinedButtonBorder(),
                    modifier = btnMod
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("celebration_share_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = colorful.cyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Share"), fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        val printButton: @Composable (Modifier) -> Unit = { btnMod ->
            if (onPrint != null) {
                ExpressiveMorphSurface(
                    onClick = onPrint,
                    shape = RoundedCornerShape(12.dp),
                    color = if (isPureWhite) colorful.amber.copy(alpha = 0.12f) else themedCardContainerColor(MaterialTheme.colorScheme.secondaryContainer),
                    contentColor = if (isPureWhite) colorful.amber else MaterialTheme.colorScheme.onSecondaryContainer,
                    border = themedOutlinedButtonBorder(),
                    modifier = btnMod
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("celebration_print_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, tint = colorful.amber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Print"), fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        val driveButton: @Composable (Modifier) -> Unit = { btnMod ->
            if (onSaveToDrive != null) {
                ExpressiveMorphSurface(
                    onClick = onSaveToDrive,
                    shape = RoundedCornerShape(12.dp),
                    color = if (isPureWhite) colorful.emerald.copy(alpha = 0.12f) else themedCardContainerColor(MaterialTheme.colorScheme.tertiaryContainer),
                    contentColor = if (isPureWhite) colorful.emerald else MaterialTheme.colorScheme.onTertiaryContainer,
                    border = themedOutlinedButtonBorder(),
                    modifier = btnMod
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("celebration_drive_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = colorful.emerald, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Drive / Files"), fontWeight = FontWeight.Bold, fontSize = 12.5.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (stackSecondaryActions) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onShare != null) shareButton(Modifier.weight(1f))
                if (onPrint != null) printButton(Modifier.weight(1f))
            }
            if (onSaveToDrive != null) {
                driveButton(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onShare != null) shareButton(Modifier.weight(1f))
                if (onPrint != null) printButton(Modifier.weight(1f))
                if (onSaveToDrive != null) driveButton(Modifier.weight(1f))
            }
        }

        OutlinedButton(
            onClick = onDismiss,
            colors = themedOutlinedButtonColors(),
            border = themedOutlinedButtonBorder(),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = tr("Done & Return to Workbench"),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    if (fontScale >= 1.38f) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )
            Text(
                text = value,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )
        }
    }
}

/**
 * High performance CMYK confetti burst on Canvas.
 */
@Composable
private fun CmykConfettiCanvas(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val particles = remember {
        val cmykPalette = listOf(
            Color(0xFF00A4E4), // Cyan
            Color(0xFFEC008C), // Magenta
            Color(0xFFFFEE00), // Yellow
            Color(0xFF231F20), // Key Black
            Color(0xFFF59E0B)  // Gold leaf
        )
        List(40) { index ->
            val angle = Random(index * 13).nextFloat() * 2f * Math.PI.toFloat()
            val speed = Random(index * 29).nextFloat() * 320f + 120f
            val size = Random(index * 47).nextFloat() * 7f + 5f
            val color = cmykPalette[index % cmykPalette.size]
            val rotSpeed = Random(index * 71).nextFloat() * 8f - 4f
            Particle(angle, speed, size, color, rotSpeed)
        }
    }

    Canvas(modifier = modifier) {
        val centerX = size.width / 2f
        val centerY = size.height * 0.35f

        for ((idx, p) in particles.withIndex()) {
            val dist = p.speed * progress
            val x = centerX + kotlin.math.cos(p.angle) * dist
            val y = centerY + kotlin.math.sin(p.angle) * dist + (progress * progress * 240f)
            val alpha = (1f - progress * 0.85f).coerceIn(0f, 1f)
            val particleSize = p.size * (1f - progress * 0.25f)

            if (idx % 2 == 0) {
                withTransform({
                    rotate(degrees = p.rotSpeed * 95f * progress, pivot = Offset(x, y))
                }) {
                    drawRoundRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(x - particleSize, y - particleSize * 0.5f),
                        size = androidx.compose.ui.geometry.Size(particleSize * 2.1f, particleSize),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                    )
                }
            } else {
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = particleSize,
                    center = Offset(x, y)
                )
            }
        }
    }
}

private data class Particle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val rotSpeed: Float
)
