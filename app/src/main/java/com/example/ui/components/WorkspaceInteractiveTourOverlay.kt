package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.SheetConfig
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.SafePredictiveBackHandler
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.predictiveBackTransform
import com.example.ui.theme.rememberPredictiveBackState
import com.example.util.tr
import kotlinx.coroutines.delay

private enum class TourFocusZone {
    TOP_BAR,
    MODE_AND_PAGES,
    LIVE_PREVIEW,
    BOTTOM_DOCK_DIVISION,
    BOTTOM_DOCK_MARGINS,
    TOP_PRINT_EXPORT
}

private data class WorkspaceTourStep(
    val badge: String,
    val title: String,
    val whereToFind: String,
    val description: String,
    val icon: ImageVector,
    val focusZone: TourFocusZone,
    val callouts: List<Pair<String, String>>
)

/**
 * Interactive 6-step Main Workspace Tour Overlay.
 * Explains where every workspace tool lives and walks through preparing a simple page division
 * live on the 8-page Sample Publication.
 * Auto-launches once on first entry to the Workspace Editor, and can be replayed anytime in Settings -> About.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceInteractiveTourOverlay(
    documentName: String,
    pageCount: Int,
    sheetCount: Int,
    config: SheetConfig,
    isReplay: Boolean = false,
    onMarkShownOnce: (() -> Unit)? = null,
    onLoadSamplePublication: () -> Unit,
    onApplyLayoutDivision: (LayoutMode, ImpositionOrder) -> Unit,
    onApplyMarginsDemo: (Boolean) -> Unit,
    onOpenLiveSchematics: () -> Unit,
    onOpenQuickPrintFilter: () -> Unit,
    onFinish: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current

    val latestOnMarkShownOnce by androidx.compose.runtime.rememberUpdatedState(onMarkShownOnce)
    LaunchedEffect(isReplay) {
        if (!isReplay) {
            delay(1_200L)
            latestOnMarkShownOnce?.invoke()
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var currentStepIndex by rememberSaveable { mutableIntStateOf(0) }

    val steps = remember {
        listOf(
            WorkspaceTourStep(
                badge = "WORKSPACE 1 OF 6 • TOP HEADER",
                title = "Top Action Bar & Core Controls",
                whereToFind = "Look at the top card above",
                description = "Your core project tools live in the top bar: Settings, Focus Preview, Print, Undo/Redo, and the primary Export button.",
                icon = Icons.Default.Settings,
                focusZone = TourFocusZone.TOP_BAR,
                callouts = listOf(
                    "Gear & Eye Icons" to "Open Studio Settings or enter distraction-free Focus Preview.",
                    "Print Icon" to "Tap once to print all sheets, or long-press for Only Odd, Only Even, or Custom Sequences.",
                    "Export Button" to "Generates a crisp print-ready PDF to save, share, or send to Drive."
                )
            ),
            WorkspaceTourStep(
                badge = "WORKSPACE 2 OF 6 • MODES & PAGES",
                title = "Impose Mode, OCR & Pages Strip",
                whereToFind = "Just below the top header",
                description = "Switch between Impose Layout and Read & Edit Text (OCR), expand Pages (N) to organize pages, or tap + Add Page to append more files.",
                icon = PageWeaverIcons.FourUpGrid,
                focusZone = TourFocusZone.MODE_AND_PAGES,
                callouts = listOf(
                    "Impose Layout ↔ Read & Edit Text" to "Toggle instantly between sheet imposition and on-device OCR text inspection.",
                    "Pages (N) Dropdown" to "Tap to reveal page thumbnails — long-press to drag-reorder, rotate, crop, or insert blanks.",
                    "+ Add Page Button" to "Append PDFs, gallery photos, or ML Kit scans right into your active project."
                )
            ),
            WorkspaceTourStep(
                badge = "WORKSPACE 3 OF 6 • LIVE PREVIEW",
                title = "Live Sheet Canvas & Small Schematic Tile",
                whereToFind = "Center sheet + bottom-left preview thumbnail",
                description = "The center canvas renders your real sheets live. Tap the small live preview tile in the bottom-left dock (or the Sheet 1/N pill) to open the full Live Schematics & Rule Studio.",
                icon = PageWeaverIcons.BookletFold,
                focusZone = TourFocusZone.LIVE_PREVIEW,
                callouts = listOf(
                    "Small Bottom-Left Preview" to "Always mirrors your current layout — tap it anytime for full live margin, bleed & grid schematics.",
                    "Sheet 1/N Navigator Pill" to "Swipe or tap arrows to inspect every sheet before printing."
                )
            ),
            WorkspaceTourStep(
                badge = "WORKSPACE 4 OF 6 • SIMPLE DIVISION",
                title = "Prepare a Simple Page Division (Live!)",
                whereToFind = "Bottom Quick Tiles row",
                description = "Let's practice dividing the 8-page Sample Publication right now! Tap a division preset below and watch the Sample Publication re-impose live behind this card.",
                icon = Icons.Default.Layers,
                focusZone = TourFocusZone.BOTTOM_DOCK_DIVISION,
                callouts = listOf(
                    "Step A — Choose 2-Up Side-by-Side" to "Combines 2 sequential pages per sheet (8 pages → 4 sheets, saving 50% paper).",
                    "Step B — Try 4-Up or Booklet" to "Compare 4-Up Grid (2 sheets) or Saddle-Stitch Booklet directly on the Sample Publication."
                )
            ),
            WorkspaceTourStep(
                badge = "WORKSPACE 5 OF 6 • MARGINS & MARKS",
                title = "Add Clean Margins & Cut Lines",
                whereToFind = "Bottom row → Margins button",
                description = "After choosing your page division, tap Margins in the bottom dock to add breathing room, center gutter spacing, and trim cut lines.",
                icon = Icons.Default.Tune,
                focusZone = TourFocusZone.BOTTOM_DOCK_MARGINS,
                callouts = listOf(
                    "Margins & Gutters" to "Prevents text from getting clipped near printer edges or fold lines.",
                    "Cut Lines & Marks" to "Adds subtle trim guides so you can cleanly slice 2-Up or 4-Up sheets."
                )
            ),
            WorkspaceTourStep(
                badge = "WORKSPACE 6 OF 6 • PRINT & EXPORT",
                title = "Print All, Odd/Even, Custom or Export",
                whereToFind = "Top bar → Print & Export",
                description = "Your divided Sample Publication is ready! Tap Export for PDF, tap Print for all sheets, or long-press Print to choose Only Odd, Only Even, or a Custom Sequence like 1, 2, 5, 7, 10.",
                icon = Icons.Default.Print,
                focusZone = TourFocusZone.TOP_PRINT_EXPORT,
                callouts = listOf(
                    "Quick 3-Step Division Recipe" to "1) Pick 2-Up/4-Up tile  →  2) Set Margins  →  3) Export or Long-Press Print.",
                    "Replay Anytime" to "Re-open this Sample Workspace Tour whenever you like from Settings → About."
                )
            )
        )
    }

    val activeStep = steps[currentStepIndex.coerceIn(0, steps.lastIndex)]
    val stepAccents = listOf(
        colorful.primary,
        colorful.cyan,
        colorful.violet,
        colorful.emerald,
        colorful.amber,
        colorful.primary
    )
    val accent = stepAccents[currentStepIndex % stepAccents.size]

    val dockAtTop = activeStep.focusZone == TourFocusZone.BOTTOM_DOCK_DIVISION ||
        activeStep.focusZone == TourFocusZone.BOTTOM_DOCK_MARGINS
    val pointsUp = activeStep.focusZone == TourFocusZone.TOP_BAR ||
        activeStep.focusZone == TourFocusZone.MODE_AND_PAGES ||
        activeStep.focusZone == TourFocusZone.TOP_PRINT_EXPORT
    val pointsDown = activeStep.focusZone == TourFocusZone.BOTTOM_DOCK_DIVISION ||
        activeStep.focusZone == TourFocusZone.BOTTOM_DOCK_MARGINS ||
        activeStep.focusZone == TourFocusZone.LIVE_PREVIEW

    val tourReducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
    val tourSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
    val arrowBounce = if (tourReducedMotion || tourSpeedScale <= 0f) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "tour_arrow_bounce")
        val offsetVal by infiniteTransition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = com.example.ui.theme.ExpressiveMotion.scaledDuration(700, tourSpeedScale, false)
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "tour_arrow_offset"
        )
        offsetVal
    }

    val isM3BlurActive = !isLiquid && com.example.ui.theme.LocalMaterialBlurEnabled.current
    val tourSpecularRim = com.example.ui.theme.rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)
    val cardBg = when {
        isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.64f) else Color(0xFF0E1525).copy(alpha = 0.60f)
        else -> com.example.ui.theme.themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
    }
    val innerBg = com.example.ui.theme.themedSettingsSubCardColor()
    val titleColor = when {
        isLiquid -> if (isLightTone) Color(0xFF0F172A) else Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subColor = when {
        isLiquid -> if (isLightTone) Color(0xFF475569) else Color.White.copy(alpha = 0.80f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = when {
        isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.24f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val isSampleLoaded = documentName.contains("Sample", ignoreCase = true) && pageCount >= 4

    val predictiveBackState = rememberPredictiveBackState()
    SafePredictiveBackHandler(
        enabled = true,
        state = predictiveBackState
    ) {
        if (currentStepIndex > 0) {
            currentStepIndex = (currentStepIndex - 1).coerceAtLeast(0)
        } else {
            onFinish()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(115f)
            .background(Color.Black.copy(alpha = 0.44f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(
                top = statusTop + 12.dp,
                bottom = navBottom + 12.dp,
                start = 14.dp,
                end = 14.dp
            )
            .predictiveBackTransform(predictiveBackState, clipCorners = false)
            .testTag("workspace_interactive_tour_overlay"),
        contentAlignment = if (dockAtTop) Alignment.TopCenter else Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Directional pointer pill when highlighting top tools
            if (pointsUp) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.2.dp, accent),
                    shadowElevation = 4.dp,
                    modifier = Modifier.graphicsLayer { translationY = arrowBounce }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr(activeStep.whereToFind),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Main Coach Card
            Box(modifier = Modifier.fillMaxWidth()) {
                if (isLiquid) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .liquidFrostedPanel(cornerRadius = 26.dp)
                    )
                } else if (isM3BlurActive) {
                    com.example.ui.theme.Material3ExpressiveBlurBackdrop(
                        modifier = Modifier.matchParentSize(),
                        cornerRadius = 26.dp,
                        baseColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        accentColor = accent,
                        blurRadius = 30.dp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cardBg,
                    border = if (isLiquid || isM3BlurActive) {
                        BorderStroke(1.1.dp, tourSpecularRim)
                    } else {
                        BorderStroke(1.2.dp, borderColor)
                    },
                    shadowElevation = if (isLiquid || isM3BlurActive) 0.dp else 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        // Header row: Badge + Skip/Close
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = activeStep.icon,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = tr(activeStep.badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        letterSpacing = 0.4.sp
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onFinish()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("workspace_tour_skip_button")
                                ) {
                                    Text(
                                        text = tr("Skip"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onFinish()
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("workspace_tour_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = tr("Close Workspace Tour"),
                                        tint = subColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        val tourWeaveyLines = when (currentStepIndex) {
                            0 -> if (isReplay) {
                                listOf(
                                    "Hey again! Impo here — let's take another quick spin around the live workspace! Every core action sits right up top.",
                                    "Remember: tap Print once for all sheets, or press and hold Print for Odd, Even, or Custom passes!",
                                    "Whenever you're ready to wrap up a project, the big Export button opens the full multi-format Export Studio."
                                )
                            } else {
                                listOf(
                                    "Hi! I'm Impo — welcome to your live imposition workspace! Look up top for Settings, Focus Preview, Print, Undo/Redo, and Export.",
                                    "You can preview any layout distraction-free using the Eye icon right in the top bar.",
                                    "Don't be shy about experimenting — Undo and Redo always have your back!"
                                )
                            }
                            1 -> listOf(
                                "Right below the top bar you can switch between Impose Layout and Read & Edit Text (OCR) in a single tap!",
                                "Open the Pages strip to reorder, rotate, crop, or insert blank pages anywhere in your deck.",
                                "Need more pages mid-project? Hit + Add Page to append PDFs, photos, or camera scans seamlessly."
                            )
                            2 -> listOf(
                                "This center canvas is your real live sheet! Swipe left or right to flip through every imposed sheet before printing.",
                                "Tap the small live schematic preview tile in the bottom-left dock anytime to inspect exact margins and bleed lines.",
                                "Every change you make renders immediately so there are zero print surprises!"
                            )
                            3 -> listOf(
                                "My favorite part! Tap 2-Up, 4-Up, or Booklet below and watch the 8-page Sample Publication rearrange live behind us!",
                                "2-Up Side-by-Side instantly cuts an 8-page document down to 4 sheets — 50% less paper!",
                                "Try Saddle-Stitch Booklet to see how pages automatically pair up for center folding."
                            )
                            4 -> listOf(
                                "Let's polish the print geometry! Adding clean outer margins and a center gutter keeps every edge looking crisp.",
                                "Turn on Cut Lines if you plan to slice 2-Up or 4-Up handouts cleanly after printing.",
                                "You can fine-tune exact point or millimeter values anytime inside the Rule Control Studio."
                            )
                            else -> listOf(
                                "Woohoo! You've mastered the workspace — your imposed Sample Publication is ready to print or export!",
                                "Try long-pressing the Print icon up top for Odd/Even manual duplex passes, or tap Export for PDF, images, and more.",
                                "You can invite me back for this tour anytime in Settings → About. Happy weaving!"
                            )
                        }
                        WeaveyCompactStrip(
                            mood = when {
                                currentStepIndex == steps.lastIndex -> WeaveyMood.CELEBRATE
                                isReplay -> WeaveyMood.GUIDE_REPLAY
                                else -> WeaveyMood.HELLO
                            },
                            message = tr(tourWeaveyLines.first()),
                            extraQuotes = tourWeaveyLines.drop(1),
                            accent = accent
                        )

                        // Step title & description
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = tr(activeStep.title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = titleColor
                            )
                            Text(
                                text = tr(activeStep.description),
                                style = MaterialTheme.typography.bodySmall,
                                color = subColor,
                                lineHeight = 18.sp
                            )
                        }

                        // Live active document status pill
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = innerBg,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$documentName • ${config.layoutMode.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$pageCount ${tr("pages")} → $sheetCount ${tr("sheets")} • ${if (config.drawMargins) "${config.marginPt.toInt()}pt ${tr("margin")}" else tr("0pt edge-to-edge")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (!isSampleLoaded) {
                                    TextButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onLoadSamplePublication()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("workspace_tour_load_sample_button")
                                    ) {
                                        Text(
                                            text = tr("Use Sample"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = accent
                                        )
                                    }
                                }
                            }
                        }

                        // Hands-on live controls specific to the active step!
                        when (activeStep.focusZone) {
                            TourFocusZone.LIVE_PREVIEW -> {
                                FilledTonalButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenLiveSchematics()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 46.dp)
                                        .testTag("workspace_tour_open_schematics_button")
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(tr("Open Live Schematics Preview"), fontWeight = FontWeight.Bold)
                                }
                            }

                            TourFocusZone.BOTTOM_DOCK_DIVISION -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = tr("Try dividing the Sample Publication live:"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val is1Up = config.layoutMode == LayoutMode.ONE_IN_ONE && config.impositionOrder == ImpositionOrder.SEQUENTIAL
                                        val is2UpSideBySide = config.layoutMode == LayoutMode.TWO_IN_ONE && config.impositionOrder == ImpositionOrder.SEQUENTIAL
                                        val is4Up = config.layoutMode == LayoutMode.FOUR_IN_ONE && config.impositionOrder == ImpositionOrder.SEQUENTIAL
                                        val isBooklet = config.impositionOrder == ImpositionOrder.BOOKLET

                                        listOf(
                                            Triple(tr("2-Up Side-by-Side"), is2UpSideBySide) {
                                                onApplyLayoutDivision(LayoutMode.TWO_IN_ONE, ImpositionOrder.SEQUENTIAL)
                                            },
                                            Triple(tr("4-Up Grid"), is4Up) {
                                                onApplyLayoutDivision(LayoutMode.FOUR_IN_ONE, ImpositionOrder.SEQUENTIAL)
                                            },
                                            Triple(tr("Booklet"), isBooklet) {
                                                onApplyLayoutDivision(LayoutMode.TWO_IN_ONE, ImpositionOrder.BOOKLET)
                                            },
                                            Triple(tr("1-Up Original"), is1Up) {
                                                onApplyLayoutDivision(LayoutMode.ONE_IN_ONE, ImpositionOrder.SEQUENTIAL)
                                            }
                                        ).forEach { (label, selected, action) ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else innerBg,
                                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else borderColor),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 40.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        action()
                                                    }
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else titleColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            TourFocusZone.BOTTOM_DOCK_MARGINS -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onApplyMarginsDemo(true)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 46.dp)
                                            .testTag("workspace_tour_apply_margins_button")
                                    ) {
                                        Text(tr("12pt Margin + Cut Lines"), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onApplyMarginsDemo(false)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 46.dp)
                                            .testTag("workspace_tour_reset_margins_button")
                                    ) {
                                        Text(tr("0pt Clean"), fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }

                            TourFocusZone.TOP_PRINT_EXPORT -> {
                                FilledTonalButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenQuickPrintFilter()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 46.dp)
                                        .testTag("workspace_tour_try_print_filter_button")
                                ) {
                                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(tr("Preview Odd / Even / Custom Print Popup"), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            else -> Unit
                        }

                        // Compact key callouts
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeStep.callouts.forEach { (label, detail) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 5.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Column {
                                        Text(
                                            text = tr(label),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor
                                        )
                                        Text(
                                            text = tr(detail),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subColor,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Progress dots
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            steps.indices.forEach { idx ->
                                val active = idx == currentStepIndex
                                val width by animateDpAsState(
                                    targetValue = if (active) 22.dp else 7.dp,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                                    label = "ws_tour_dot_w"
                                )
                                val color by animateColorAsState(
                                    targetValue = if (active) accent else subColor.copy(alpha = 0.30f),
                                    label = "ws_tour_dot_c"
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(7.dp)
                                        .width(width)
                                        .clip(CircleShape)
                                        .background(color)
                                        .clickable { currentStepIndex = idx }
                                )
                            }
                        }

                        // Navigation buttons
                        val isLast = currentStepIndex == steps.lastIndex
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentStepIndex > 0) {
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentStepIndex = (currentStepIndex - 1).coerceAtLeast(0)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("workspace_tour_back_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(tr("Back"), fontWeight = FontWeight.Bold)
                                }
                            }

                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isLast) {
                                        onFinish()
                                    } else {
                                        currentStepIndex = (currentStepIndex + 1).coerceAtMost(steps.lastIndex)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag(if (isLast) "workspace_tour_finish_button" else "workspace_tour_next_button")
                            ) {
                                AnimatedContent(
                                    targetState = isLast,
                                    transitionSpec = {
                                        com.example.ui.theme.expressiveContentTransform(
                                            reducedMotion = tourReducedMotion,
                                            speedScale = tourSpeedScale,
                                            slideDirection = 0
                                        )
                                    },
                                    label = "ws_tour_btn_label"
                                ) { last ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = tr(if (last) (if (isReplay) "Done" else "Start Editing") else "Next Step"),
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Icon(
                                            imageVector = if (last) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Directional pointer pill when highlighting bottom dock / quick tiles / small live preview
            if (pointsDown) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.2.dp, accent),
                    shadowElevation = 4.dp,
                    modifier = Modifier.graphicsLayer { translationY = -arrowBounce }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tr(activeStep.whereToFind),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
