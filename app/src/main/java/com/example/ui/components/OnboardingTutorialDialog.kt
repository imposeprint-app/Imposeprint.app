package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.SheetConfig
import com.example.ui.theme.LiveLiquidMeshBackground
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalLiquidBlurRadius
import com.example.ui.theme.LocalLiquidGlowIntensity
import com.example.ui.theme.LocalLiquidGlowPreset
import com.example.ui.theme.LocalLiquidTiltOffset
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalMaterialBlurRadius
import com.example.ui.theme.LocalMaterialBlurTintAlpha
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.LocalBackdropHazeState
import com.example.ui.theme.LocalBackgroundHazeState
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.PredictiveBackMath
import com.example.ui.theme.SafePredictiveBackHandler
import com.example.ui.theme.liveRoundedCornerClip
import com.example.ui.theme.predictiveBackTransform
import com.example.ui.theme.rememberPredictiveBackState
import com.example.util.tr
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class TutorialStepSpec(
    val badge: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tips: List<Pair<String, String>>
)

/**
 * Interactive 8-step Guide & Onboarding Tutorial Studio.
 * Runs automatically on first boot only (as a guaranteed inline full-screen overlay inside the main Activity window),
 * and can be replayed anytime from Studio Settings -> About (as a FullScreenStudioDialog).
 * Strictly honors Material 3 Expressive (opaque tonal surfaces) vs. Liquid Glass styling.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun OnboardingTutorialDialog(
    isFirstBoot: Boolean,
    useInlineOverlay: Boolean = false,
    onMarkShownOnce: (() -> Unit)? = null,
    onLoadSampleAndFinish: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isPureWhite = LocalIsPureWhiteTheme.current

    val latestOnMarkShownOnce by androidx.compose.runtime.rememberUpdatedState(onMarkShownOnce)
    LaunchedEffect(isFirstBoot) {
        if (isFirstBoot) {
            delay(1_200L)
            latestOnMarkShownOnce?.invoke()
        }
    }

    if (useInlineOverlay) {
        val predictiveBackState = rememberPredictiveBackState()
        val onboardingBgHazeState = rememberHazeState()
        SafePredictiveBackHandler(
            enabled = true,
            state = predictiveBackState
        ) {
            onDismiss()
        }
        val onboardingCornerProvider = remember(predictiveBackState) {
            { PredictiveBackMath.computeCornerRadiusDp(predictiveBackState.visualProgress) }
        }
        val onboardingRimColor = if (MaterialTheme.colorScheme.background.luminance() <= 0.5f || (isLiquid && !LocalIsLiquidLightTone.current)) {
            Color.White.copy(alpha = 0.24f)
        } else {
            Color.Black.copy(alpha = 0.14f)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(120f)
                .predictiveBackTransform(predictiveBackState, clipCorners = false)
                .liveRoundedCornerClip(
                    cornerDpProvider = onboardingCornerProvider,
                    rimColor = onboardingRimColor
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("onboarding_tutorial_dialog")
        ) {
            val belowHazeState = LocalBackgroundHazeState.current
            val isLightTone = LocalIsLiquidLightTone.current
            val materialBlurEnabled = LocalMaterialBlurEnabled.current
            val windowBlurReady = com.example.ui.theme.LocalWindowBlurReady.current
            val disableHeavyShaders = com.example.ui.theme.LocalDisableHeavyShaders.current
            val isBlurActive = (isLiquid || materialBlurEnabled) && belowHazeState != null && windowBlurReady && !disableHeavyShaders
            val isDarkSurface = MaterialTheme.colorScheme.background.luminance() <= 0.5f
            val materialBlurRadius = LocalMaterialBlurRadius.current.coerceIn(8f, 48f)
            val materialTintAlpha = LocalMaterialBlurTintAlpha.current.coerceIn(0.20f, 0.90f)
            val liquidBlurRadius = LocalLiquidBlurRadius.current
            val blurDp = if (isLiquid) {
                ((liquidBlurRadius / 75f) * 26f).coerceIn(12f, 28f).dp
            } else {
                materialBlurRadius.coerceAtMost(28f).dp
            }
            val veilColor = when {
                isLiquid -> if (isLightTone) Color(0xFFF1F5F9).copy(alpha = 0.44f) else Color(0xFF060B16).copy(alpha = 0.46f)
                isPureWhite -> Color(0xFFF8FAFC).copy(alpha = materialTintAlpha.coerceIn(0.46f, 0.80f))
                isDarkSurface -> Color(0xFF141B26).copy(alpha = materialTintAlpha.coerceIn(0.44f, 0.78f))
                else -> MaterialTheme.colorScheme.background.copy(alpha = materialTintAlpha.coerceIn(0.44f, 0.78f))
            }
            val onboardingBlurStyle = remember(blurDp, veilColor) {
                HazeBlurStyle {
                    blurEnabled(true)
                    backgroundColor(Color.Transparent)
                    blurRadius(blurDp)
                    noiseFactor(0f)
                    colorEffects(listOf(HazeColorEffect.tint(veilColor)))
                    fallbackColorEffect(
                        HazeColorEffect.tint(
                            veilColor.copy(alpha = (veilColor.alpha + 0.30f).coerceAtMost(0.92f))
                        )
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(0f)
                    .then(
                        if (windowBlurReady && !disableHeavyShaders && (isLiquid || materialBlurEnabled)) {
                            Modifier.hazeSource(onboardingBgHazeState, zIndex = 0f)
                        } else {
                            Modifier
                        }
                    )
            ) {
                if (isBlurActive && belowHazeState != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeBlur(
                                input = HazeInput.Sources(belowHazeState),
                                style = onboardingBlurStyle,
                                performanceMode = HazePerformanceMode.Default
                            )
                    )
                    if (isLiquid) {
                        LiveLiquidMeshBackground(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = if (isLightTone) 0.36f else 0.34f },
                            preset = LocalLiquidGlowPreset.current,
                            intensity = LocalLiquidGlowIntensity.current,
                            tiltOffset = LocalLiquidTiltOffset.current,
                            overlayAmbientOnly = true
                        )
                    } else if (!isPureWhite) {
                        ExpressiveHeaderBackdrop(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = 0.28f }
                        )
                    }
                } else if (isLiquid) {
                    LiveLiquidMeshBackground(
                        modifier = Modifier.fillMaxSize(),
                        preset = LocalLiquidGlowPreset.current,
                        intensity = LocalLiquidGlowIntensity.current,
                        tiltOffset = LocalLiquidTiltOffset.current
                    )
                } else {
                    val opaqueBackdrop = when {
                        isPureWhite -> Color.White
                        else -> MaterialTheme.colorScheme.background
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(opaqueBackdrop)
                    ) {
                        ExpressiveHeaderBackdrop(modifier = Modifier.fillMaxSize())
                    }
                }
            }

            CompositionLocalProvider(
                LocalBackgroundHazeState provides onboardingBgHazeState,
                LocalBackdropHazeState provides onboardingBgHazeState
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f)
                ) {
                    OnboardingTutorialContent(
                        isFirstBoot = isFirstBoot,
                        onLoadSampleAndFinish = onLoadSampleAndFinish,
                        onClose = onDismiss
                    )
                }
            }
        }
    } else {
        FullScreenStudioDialog(
            onDismissRequest = onDismiss,
            modifier = Modifier.testTag("onboarding_tutorial_dialog")
        ) { dismissAnimated ->
            OnboardingTutorialContent(
                isFirstBoot = isFirstBoot,
                onLoadSampleAndFinish = onLoadSampleAndFinish,
                onClose = dismissAnimated
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun OnboardingTutorialContent(
    isFirstBoot: Boolean,
    onLoadSampleAndFinish: (() -> Unit)?,
    onClose: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current

    val steps = remember {
        listOf(
            TutorialStepSpec(
                badge = "STEP 1 OF 8 • WELCOME",
                title = "Welcome to ImposePrint",
                subtitle = "Turn any PDF, gallery photos, or scanned notes into crisp print-ready booklets, 2-Up spreads, grids, posters, and mini-zines — 100% offline on your device.",
                icon = PageWeaverIcons.BookletFold,
                tips = listOf(
                    "Full Offline Prepress Engine" to "All imposition math, OCR, crop previews, and print PDF exports run locally with zero cloud uploads.",
                    "Guided Workspace Tour Included" to "When you enter the main workspace, a second hands-on tour walks you through every tool using our 8-page Sample Publication."
                )
            ),
            TutorialStepSpec(
                badge = "STEP 2 OF 8 • IMPORT & SCAN",
                title = "Four Ways to Start a Project",
                subtitle = "From the Home Studio you can import multi-page PDFs, batch-select photos, scan paper notes with AI perspective cleanup, or practice with the built-in Sample Publication.",
                icon = Icons.Default.DocumentScanner,
                tips = listOf(
                    "Mix PDFs & Photos Freely" to "Combine multiple PDF files, screenshots, and scanned pages into a single unified imposition document.",
                    "Customise Your Home Bars" to "Reorder or toggle Home Top and Bottom shortcuts anytime via Studio Settings → Bar Customizer."
                )
            ),
            TutorialStepSpec(
                badge = "STEP 3 OF 8 • PAGES & OCR",
                title = "Organise, Crop & Read Pages",
                subtitle = "Expand the Pages strip inside the workspace to reorder pages, rotate sideways scans, insert blanks for booklet padding, crop margins, or run on-device OCR text editing.",
                icon = PageWeaverIcons.FourUpGrid,
                tips = listOf(
                    "Drag-to-Reorder Strip" to "Long-press any page thumbnail in the Pages strip to smoothly drag and rearrange the exact page order.",
                    "Read & Edit Text (OCR)" to "Switch the top mode toggle from Impose Layout to Read & Edit Text to extract, inspect, and clean scanned text."
                )
            ),
            TutorialStepSpec(
                badge = "STEP 4 OF 8 • PAGE DIVISION",
                title = "Simple Page Division & Layouts",
                subtitle = "Divide pages across sheets in a single tap from the bottom Quick Tiles — save 50% to 75% paper with 2-Up Side-by-Side or 4-Up Grids, fold Booklets, or tile Posters.",
                icon = PageWeaverIcons.TwoUpSpread,
                tips = listOf(
                    "2-Up Side-by-Side Quick Tile" to "Places two sequential pages side by side on every sheet — ideal for handouts, study notes, and double-speed printing.",
                    "Booklet, Cut & Stack, Poster 1→N" to "Switch between saddle-stitch booklets, guillotine Cut & Stack, or Split 1-to-N poster grids with automatic sheet counts."
                )
            ),
            TutorialStepSpec(
                badge = "STEP 5 OF 8 • LIVE SCHEMATICS",
                title = "Live Sheet Schematics & Margins",
                subtitle = "Tap the small live preview thumbnail on the bottom-left dock (or the Sheet pill) anytime to open the Live Sheet Schematic & Rule Studio.",
                icon = PageWeaverIcons.BleedCropMarks,
                tips = listOf(
                    "Real-Time Scale Visualisation" to "Every margin, gutter spacing, bleed, safe zone, and crop-mark slider updates an accurate vector schematic immediately.",
                    "Marks, Paper Size & Creep" to "Toggle trim marks, printer slugs, duplex offsets, and page numbering badges from one unified studio."
                )
            ),
            TutorialStepSpec(
                badge = "STEP 6 OF 8 • PRO PRINTING",
                title = "Tap to Print • Long-Press to Filter",
                subtitle = "Tap any Print button to send all sheets directly, or press and hold (long-press) Print to open Quick Print Filter for Odd, Even, or custom page sequences.",
                icon = Icons.Default.Print,
                tips = listOf(
                    "Manual Duplex Made Easy" to "Print Only Odd sheets first, flip the paper stack, then print Only Even sheets in two quick taps.",
                    "Custom Sequences & Ranges" to "Type exact sheet orders like 1, 2, 5, 7, 10 or ranges like 1-3, 6 (even reverse 6-4) with live sheet validation."
                )
            ),
            TutorialStepSpec(
                badge = "STEP 7 OF 8 • EXPORT & DRAFTS",
                title = "Auto-Drafts, Clean PDFs & Savings",
                subtitle = "Every change auto-saves as a recoverable Draft on your device. Export crisp high-DPI PDFs, sanitize hidden metadata, and track how much paper and cost you save.",
                icon = Icons.Default.Save,
                tips = listOf(
                    "Zero Lost Progress" to "Resume unfinished layouts right from Home → Drafts, or re-print and share directly from Recents.",
                    "Privacy & Prepress Metadata" to "Customize PDF author/subject fields or enable one-tap metadata sanitization before sharing."
                )
            ),
            TutorialStepSpec(
                badge = "STEP 8 OF 8 • READY TO IMPOSE",
                title = "Next: Live Workspace Tour!",
                subtitle = "Switch anytime between opaque Material 3 Expressive and translucent Liquid Glass. Ready to see every workspace tool in action with the 8-page Sample Publication?",
                icon = Icons.Default.Palette,
                tips = listOf(
                    "Hands-On Sample Walkthrough" to "Tap \"Open Sample & Workspace Tour\" below to launch the 8-page Sample Publication and learn every tool and page division live.",
                    "Replay Anytime in About" to "Both the App Guide and the Workspace Sample Tour are always available under Studio Settings → About."
                )
            )
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { steps.size })
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Interactive state across the 8 tutorial steps
    var demoModeIndex by remember { mutableIntStateOf(0) } // Step 1
    var demoSourceIndex by remember { mutableIntStateOf(0) } // Step 2
    var demoPagesOrder by remember { mutableStateOf(listOf(1, 2, 3, 4)) } // Step 3
    var demoPage1Rotation by remember { mutableIntStateOf(0) } // Step 3
    var demoBlankAdded by remember { mutableStateOf(false) } // Step 3
    var demoDivisionIndex by remember { mutableIntStateOf(1) } // Step 4 (default 2-Up Side-by-Side)
    var demoMarginPt by remember { mutableFloatStateOf(16f) } // Step 5
    var demoGutterPt by remember { mutableFloatStateOf(10f) } // Step 5
    var demoShowMarks by remember { mutableStateOf(true) } // Step 5
    var demoLongPressTriggered by remember { mutableStateOf(false) } // Step 6
    var demoSelectedPrintOption by remember { mutableStateOf("Custom: 1, 2, 5, 7, 10") } // Step 6
    var demoExportFilterIndex by remember { mutableIntStateOf(0) } // Step 7

    val cardBg = when {
        isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.13f)
        isPureWhite -> Color(0xFFF6F7FB)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val innerChipBg = when {
        isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.18f)
        isPureWhite -> Color.White
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val titleColor = when {
        isLiquid -> if (isLightTone) Color(0xFF0F172A) else Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subColor = when {
        isLiquid -> if (isLightTone) Color(0xFF475569) else Color.White.copy(alpha = 0.78f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = when {
        isLiquid -> if (isLightTone) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.20f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val stepAccents = listOf(
        colorful.primary,
        colorful.cyan,
        colorful.indigo,
        colorful.emerald,
        colorful.violet,
        colorful.amber,
        colorful.cyan,
        colorful.primary
    )
    val currentAccent = stepAccents[pagerState.currentPage % stepAccents.size]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) {
        FullScreenStudioTopBar(
            title = tr(if (isFirstBoot) "Interactive Guide" else "Tutorial Walkthrough"),
            subtitle = tr(
                if (isFirstBoot) "Step ${pagerState.currentPage + 1} of ${steps.size} • First-time walkthrough"
                else "Step ${pagerState.currentPage + 1} of ${steps.size} • Replaying guide"
            ),
            navigationIcon = Icons.Default.Close,
            navigationContentDescription = tr("Skip Tutorial"),
            onNavigateBack = onClose,
            leadingBadgeIcon = PageWeaverIcons.BookletFold,
            leadingBadgeAccent = currentAccent,
            navigationTestTag = "tutorial_close_button",
            actions = {
                if (pagerState.currentPage < steps.lastIndex) {
                    TextButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClose()
                        },
                        modifier = Modifier.testTag("tutorial_skip_button")
                    ) {
                        Text(
                            text = tr("Skip"),
                            fontWeight = FontWeight.Bold,
                            color = currentAccent
                        )
                    }
                }
            }
        )

        // Main swipeable 8-step pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { pageIndex ->
            val step = steps[pageIndex]
            val accent = stepAccents[pageIndex % stepAccents.size]

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (pageIndex) {
                        0 -> {
                            WeaveyGreetingBanner(
                                mood = if (isFirstBoot) WeaveyMood.HELLO else WeaveyMood.GUIDE_REPLAY,
                                badgeText = if (isFirstBoot) tr("HI, I'M IMPO!") else tr("IMPO • WELCOME BACK"),
                                headline = if (isFirstBoot) {
                                    tr("Hi there! I'm Impo — welcome to ImposePrint!")
                                } else {
                                    tr("Hey again! Impo's here for a quick refresher!")
                                },
                                message = if (isFirstBoot) {
                                    tr("So excited to meet you! I'm your folding, layout, and print buddy — together we'll turn any PDF, photo, or scan into crisp booklets, spreads, and posters completely offline.")
                                } else {
                                    tr("Great to see you back! Let's take a quick spin through imposition layouts, live print schematics, smart print shortcuts, and the export studio whenever you need.")
                                },
                                accent = accent
                            )
                        }
                        steps.lastIndex -> {
                            WeaveyGreetingBanner(
                                mood = WeaveyMood.CELEBRATE,
                                badgeText = tr("IMPO • YOU'RE ALL SET!"),
                                headline = tr("Woohoo! You're an ImposePrint pro!"),
                                message = tr("You've got all the studio essentials down! Hop into the hands-on 8-page Sample Publication tour with me next, or head straight home to impose your own documents."),
                                accent = accent
                            )
                        }
                        else -> {
                            val stepWeaveyLines = when (pageIndex) {
                                1 -> listOf(
                                    "You can mix PDFs, camera scans, and gallery photos all inside the same project!",
                                    "No broad storage permissions needed — everything imports privately right on your phone.",
                                    "Just want to experiment first? Tap Sample anytime to practice on our 8-page magazine!"
                                )
                                2 -> listOf(
                                    "Tap the demo buttons below to see how easy it is to swap, rotate, or add blank spacer pages!",
                                    "Adding a blank page is a classic print trick for keeping cover spreads lined up cleanly.",
                                    "Need to clean dark scanner edges? Crop Studio trims pages cleanly before you impose!"
                                )
                                3 -> listOf(
                                    "Watch how an 8-page doc shrinks from 8 sheets down to just 4 or 2 — hello paper savings!",
                                    "Booklet mode automatically reorders your pages so you can fold and staple right down the middle.",
                                    "Going big? Split 1→N turns a single page into a multi-sheet tiled poster you can tape together!"
                                )
                                4 -> listOf(
                                    "Slide the Margin and Center Gutter controls below to feel how the live schematic responds!",
                                    "A little center gutter keeps your text from disappearing into the fold of a thick booklet.",
                                    "Turn on Cut Lines & Bleed Guides so every slice with a paper trimmer comes out razor-straight!"
                                )
                                5 -> listOf(
                                    "Psst — here's my favorite secret shortcut: press and hold the Print button below for half a second!",
                                    "Printing double-sided without a duplex printer? Print Only Odd sheets first, flip the stack, then print Only Even.",
                                    "Only need a few specific sheets? Type a custom sequence like 1, 2, 5, 7, 10 anytime!"
                                )
                                else -> listOf(
                                    "Every edit is auto-saved as a draft, so you'll never lose your layout if you step away!",
                                    "In the Export Studio you can pick PDF, PNG, JPEG, WebP, DOCX, HTML, or TXT with full quality controls.",
                                    "When your export finishes, I'll pop out with confetti and a full Prepress Production Receipt!"
                                )
                            }
                            WeaveyCompactStrip(
                                mood = if (isFirstBoot) WeaveyMood.HELLO else WeaveyMood.GUIDE_REPLAY,
                                message = tr(stepWeaveyLines.first()),
                                extraQuotes = stepWeaveyLines.drop(1),
                                accent = accent
                            )
                        }
                    }

                    // Step badge + title block
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tr(step.badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }

                        Text(
                            text = tr(step.title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor
                        )

                        Text(
                            text = tr(step.subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = subColor,
                            lineHeight = 21.sp
                        )
                    }

                    // Interactive Playground Card tailored to each of the 8 steps
                    Surface(
                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(24.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (pageIndex) {
                                0 -> {
                                    // Step 1: Live Imposition Layout Preview
                                    val demoConfig = remember(demoModeIndex) {
                                        when (demoModeIndex) {
                                            0 -> SheetConfig(
                                                layoutMode = LayoutMode.TWO_IN_ONE,
                                                impositionOrder = ImpositionOrder.SEQUENTIAL,
                                                drawMargins = true,
                                                marginPt = 14f,
                                                showCutLines = true
                                            )
                                            1 -> SheetConfig(
                                                layoutMode = LayoutMode.TWO_IN_ONE,
                                                impositionOrder = ImpositionOrder.BOOKLET,
                                                drawMargins = true,
                                                marginPt = 12f,
                                                showCutLines = true
                                            )
                                            2 -> SheetConfig(
                                                layoutMode = LayoutMode.FOUR_IN_ONE,
                                                impositionOrder = ImpositionOrder.SEQUENTIAL,
                                                drawMargins = true,
                                                marginPt = 12f,
                                                showCutLines = true
                                            )
                                            else -> SheetConfig(
                                                layoutMode = LayoutMode.EIGHT_IN_ONE,
                                                impositionOrder = ImpositionOrder.MINI_ZINE_8,
                                                drawMargins = false,
                                                marginPt = 6f,
                                                showCutLines = true
                                            )
                                        }
                                    }

                                    InteractivePromptHeader(
                                        text = tr("Try tapping a layout preset below:"),
                                        accent = accent
                                    )

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(172.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        LiveSheetSchematicCanvas(
                                            config = demoConfig,
                                            pageCount = 8,
                                            accent = accent,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        listOf(
                                            tr("2-Up Side-by-Side"),
                                            tr("Booklet"),
                                            tr("4-Up Grid"),
                                            tr("Mini-Zine")
                                        ).forEachIndexed { idx, label ->
                                            TutorialChoiceChip(
                                                label = label,
                                                selected = demoModeIndex == idx,
                                                accent = accent,
                                                innerChipBg = innerChipBg,
                                                titleColor = titleColor,
                                                borderColor = borderColor,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    demoModeIndex = idx
                                                }
                                            )
                                        }
                                    }
                                }

                                1 -> {
                                    // Step 2: Interactive Source Importer Explorer
                                    InteractivePromptHeader(
                                        text = tr("Tap each import method to see how it works:"),
                                        accent = accent
                                    )

                                    val sources = listOf(
                                        Triple(Icons.Default.Description, tr("Import PDF"), tr("Loads single or multiple PDFs directly at crisp vector print resolution with zero re-compression.")),
                                        Triple(Icons.Default.Image, tr("Photos"), tr("Uses Android's zero-permission Photo Picker to assemble notes, slides, or receipts into imposed sheets.")),
                                        Triple(Icons.Default.DocumentScanner, tr("AI Scan"), tr("Built-in ML Kit Document Scanner auto-detects paper edges, fixes perspective, and cleans shadows.")),
                                        Triple(PageWeaverIcons.SamplePublication, tr("Sample"), tr("Loads our ready-made 8-page Sample Publication so you can test divisions and margins risk-free."))
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        sources.forEachIndexed { idx, (icon, label, _) ->
                                            val selected = demoSourceIndex == idx
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else innerChipBg,
                                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else borderColor),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 42.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        demoSourceIndex = idx
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = null,
                                                        tint = if (selected) accent else subColor,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else titleColor
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    val selectedSource = sources[demoSourceIndex.coerceIn(0, sources.lastIndex)]
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = innerChipBg,
                                        border = BorderStroke(1.dp, borderColor),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = selectedSource.first,
                                                    contentDescription = null,
                                                    tint = accent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(
                                                    text = selectedSource.second,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = titleColor
                                                )
                                                Text(
                                                    text = selectedSource.third,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = subColor,
                                                    lineHeight = 18.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                2 -> {
                                    // Step 3: Interactive Mini Page Strip Playground
                                    InteractivePromptHeader(
                                        text = tr("Interactive mini page strip — shift, rotate or pad:"),
                                        accent = accent
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        demoPagesOrder.forEachIndexed { idx, pageNum ->
                                            val isFirst = idx == 0
                                            val isBlank = pageNum == 0
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isFirst) MaterialTheme.colorScheme.primaryContainer else innerChipBg,
                                                border = BorderStroke(
                                                    width = if (isFirst) 1.5.dp else 1.dp,
                                                    color = if (isFirst) accent else borderColor
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(82.dp)
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = if (isBlank) tr("Blank") else "P$pageNum",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (isFirst) accent else titleColor,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = when {
                                                            isBlank -> tr("Pad")
                                                            pageNum == 1 && demoPage1Rotation != 0 -> "${demoPage1Rotation}°"
                                                            else -> tr("Ready")
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = subColor
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                demoPagesOrder = demoPagesOrder.drop(1) + demoPagesOrder.first()
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(tr("Shift"), fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                demoPage1Rotation = (demoPage1Rotation + 90) % 360
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(tr("Rotate P1"), fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (demoBlankAdded) {
                                                    demoPagesOrder = listOf(1, 2, 3, 4)
                                                    demoBlankAdded = false
                                                } else {
                                                    demoPagesOrder = listOf(1, 2, 3, 0)
                                                    demoBlankAdded = true
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (demoBlankAdded) tr("Reset") else tr("Blank"), fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TutorialFeatureBadge(Icons.Default.Crop, tr("Crop Studio"), colorful.violet, innerChipBg, titleColor, borderColor, Modifier.weight(1f))
                                        TutorialFeatureBadge(Icons.Default.Description, tr("Read & Edit OCR"), colorful.cyan, innerChipBg, titleColor, borderColor, Modifier.weight(1f))
                                    }
                                }

                                3 -> {
                                    // Step 4: Interactive Simple Page Division Calculator (8-Page Sample)
                                    val divisionSpecs = listOf(
                                        Triple(
                                            tr("1-Up"),
                                            SheetConfig(layoutMode = LayoutMode.ONE_IN_ONE, impositionOrder = ImpositionOrder.SEQUENTIAL, drawMargins = true, marginPt = 10f),
                                            tr("8 pages → 8 sheets • Full single page per sheet")
                                        ),
                                        Triple(
                                            tr("2-Up Side-by-Side"),
                                            SheetConfig(layoutMode = LayoutMode.TWO_IN_ONE, impositionOrder = ImpositionOrder.SEQUENTIAL, drawMargins = true, marginPt = 12f, spacingPt = 10f, showCutLines = true),
                                            tr("8 pages → 4 sheets • Saves 50% paper (Best simple division)")
                                        ),
                                        Triple(
                                            tr("4-Up Grid"),
                                            SheetConfig(layoutMode = LayoutMode.FOUR_IN_ONE, impositionOrder = ImpositionOrder.SEQUENTIAL, drawMargins = true, marginPt = 10f, spacingPt = 8f, showCutLines = true),
                                            tr("8 pages → 2 sheets • Saves 75% paper (Compact handouts)")
                                        ),
                                        Triple(
                                            tr("Booklet"),
                                            SheetConfig(layoutMode = LayoutMode.TWO_IN_ONE, impositionOrder = ImpositionOrder.BOOKLET, drawMargins = true, marginPt = 10f, showCutLines = true),
                                            tr("8 pages → 4 saddle-stitch sides • Fold in half to read!")
                                        ),
                                        Triple(
                                            tr("Split 1→N (2×2)"),
                                            SheetConfig(layoutMode = LayoutMode.ONE_IN_ONE, impositionOrder = ImpositionOrder.POSTER_TILING, posterGridCols = 2, posterGridRows = 2, showCutLines = true),
                                            tr("1 page → 4 poster tiles • Tape together for large prints")
                                        )
                                    )
                                    val activeDiv = divisionSpecs[demoDivisionIndex.coerceIn(0, divisionSpecs.lastIndex)]

                                    InteractivePromptHeader(
                                        text = tr("Compare how an 8-page document divides across sheets:"),
                                        accent = accent
                                    )

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(158.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        LiveSheetSchematicCanvas(
                                            config = activeDiv.second,
                                            pageCount = 8,
                                            accent = accent,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = innerChipBg,
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = activeDiv.third,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        divisionSpecs.forEachIndexed { idx, (label, _, _) ->
                                            TutorialChoiceChip(
                                                label = label,
                                                selected = demoDivisionIndex == idx,
                                                accent = accent,
                                                innerChipBg = innerChipBg,
                                                titleColor = titleColor,
                                                borderColor = borderColor,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    demoDivisionIndex = idx
                                                }
                                            )
                                        }
                                    }
                                }

                                4 -> {
                                    // Step 5: Interactive Live Margin + Gutter + Marks Schematic
                                    val liveMarginConfig = remember(demoMarginPt, demoGutterPt, demoShowMarks) {
                                        SheetConfig(
                                            layoutMode = LayoutMode.TWO_IN_ONE,
                                            impositionOrder = ImpositionOrder.SEQUENTIAL,
                                            drawMargins = demoMarginPt > 0.5f,
                                            marginPt = demoMarginPt,
                                            spacingPt = demoGutterPt,
                                            showCutLines = demoShowMarks,
                                            bleedPt = if (demoShowMarks) 9f else 0f,
                                            showBleedGuide = demoShowMarks,
                                            showSafeZoneGuide = true,
                                            safeMarginPt = 10f
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(162.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        LiveSheetSchematicCanvas(
                                            config = liveMarginConfig,
                                            pageCount = 4,
                                            accent = accent,
                                            highlightTab = WorkspaceRuleTab.MARGINS,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${tr("Outer Margin:")} ${demoMarginPt.roundToInt()} pt",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = if (demoShowMarks) MaterialTheme.colorScheme.primaryContainer else innerChipBg,
                                            border = BorderStroke(1.dp, if (demoShowMarks) accent else borderColor),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    demoShowMarks = !demoShowMarks
                                                }
                                        ) {
                                            Text(
                                                text = if (demoShowMarks) tr("Marks & Bleed: ON") else tr("Marks & Bleed: OFF"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (demoShowMarks) MaterialTheme.colorScheme.onPrimaryContainer else subColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }

                                    Slider(
                                        value = demoMarginPt,
                                        onValueChange = { demoMarginPt = it },
                                        valueRange = 0f..48f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = accent,
                                            activeTrackColor = accent,
                                            inactiveTrackColor = subColor.copy(alpha = 0.28f)
                                        )
                                    )

                                    Text(
                                        text = "${tr("Center Gutter Spacing:")} ${demoGutterPt.roundToInt()} pt",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor
                                    )

                                    Slider(
                                        value = demoGutterPt,
                                        onValueChange = { demoGutterPt = it },
                                        valueRange = 0f..28f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = accent,
                                            activeTrackColor = accent,
                                            inactiveTrackColor = subColor.copy(alpha = 0.28f)
                                        )
                                    )
                                }

                                5 -> {
                                    // Step 6: Interactive Long-Press Print Gesture Sandbox
                                    InteractivePromptHeader(
                                        text = tr("Try long-pressing the Print button below:"),
                                        accent = accent
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                                            color = if (demoLongPressTriggered) MaterialTheme.colorScheme.primaryContainer else innerChipBg,
                                            border = BorderStroke(1.5.dp, accent),
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 126.dp, minHeight = 52.dp)
                                                .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp))
                                                .combinedClickable(
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        demoSelectedPrintOption = "Tap -> Print All Sheets"
                                                        demoLongPressTriggered = true
                                                    },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        demoSelectedPrintOption = "Long-Press -> Odd / Even / 1, 2, 5, 7, 10"
                                                        demoLongPressTriggered = true
                                                    }
                                                )
                                                .testTag("tutorial_demo_print_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Print,
                                                    contentDescription = tr("Try Long-Press Print"),
                                                    tint = accent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = tr("Hold Print"),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = titleColor
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (demoLongPressTriggered) tr("Quick Print Filter Unlocked!") else tr("Press & Hold 0.5s"),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (demoLongPressTriggered) accent else titleColor
                                            )
                                            Text(
                                                text = demoSelectedPrintOption,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = subColor
                                            )
                                        }
                                    }

                                    AnimatedVisibility(visible = demoLongPressTriggered) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            listOf(
                                                tr("Only Odd (1, 3, 5…)"),
                                                tr("Only Even (2, 4, 6…)"),
                                                tr("Custom: 1, 2, 5, 7, 10")
                                            ).forEach { modeLabel ->
                                                val active = demoSelectedPrintOption == modeLabel
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (active) MaterialTheme.colorScheme.secondaryContainer else innerChipBg,
                                                    border = BorderStroke(1.dp, if (active) accent else borderColor),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            demoSelectedPrintOption = modeLabel
                                                        }
                                                ) {
                                                    Text(
                                                        text = modeLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else titleColor,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                6 -> {
                                    // Step 7: Auto-Drafts, Export Filters & Paper Savings Preview
                                    InteractivePromptHeader(
                                        text = tr("Preview export options & paper savings on an 8-page 2-Up doc:"),
                                        accent = accent
                                    )

                                    val exportModes = listOf(
                                        Triple(tr("All Sheets"), "4 sheets", tr("Exports the complete imposed PDF ready for sharing, Drive, or duplex printing.")),
                                        Triple(tr("Odd Pass"), "2 sheets (#1, #3)", tr("Front-side pass for manual double-sided home printers.")),
                                        Triple(tr("Even Pass"), "2 sheets (#2, #4)", tr("Back-side pass after flipping the stack back into your printer tray."))
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        exportModes.forEachIndexed { idx, (label, _, _) ->
                                            TutorialChoiceChip(
                                                label = label,
                                                selected = demoExportFilterIndex == idx,
                                                accent = accent,
                                                innerChipBg = innerChipBg,
                                                titleColor = titleColor,
                                                borderColor = borderColor,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    demoExportFilterIndex = idx
                                                }
                                            )
                                        }
                                    }

                                    val activeExport = exportModes[demoExportFilterIndex.coerceIn(0, exportModes.lastIndex)]
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = innerChipBg,
                                        border = BorderStroke(1.dp, borderColor),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = activeExport.first,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = titleColor
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.secondaryContainer
                                                ) {
                                                    Text(
                                                        text = activeExport.second,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = activeExport.third,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = subColor,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TutorialFeatureBadge(Icons.Default.Save, tr("Auto-Drafts ON"), colorful.emerald, innerChipBg, titleColor, borderColor, Modifier.weight(1f))
                                        TutorialFeatureBadge(Icons.Default.Check, tr("50% Paper Saved"), colorful.cyan, innerChipBg, titleColor, borderColor, Modifier.weight(1f))
                                    }
                                }

                                else -> {
                                    // Step 8: Studio Themes + Next Workspace Tour Launch
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            TutorialFeatureBadge(Icons.Default.Layers, tr("M3 Expressive"), colorful.primary, innerChipBg, titleColor, borderColor, Modifier.weight(1f))
                                            TutorialFeatureBadge(Icons.Default.AutoAwesome, tr("Liquid Glass"), colorful.cyan, innerChipBg, titleColor, borderColor, Modifier.weight(1f))
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = innerChipBg,
                                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = PageWeaverIcons.SamplePublication,
                                                        contentDescription = null,
                                                        tint = accent,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Text(
                                                        text = tr("Part 2: Hands-On Workspace Tour"),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = titleColor
                                                    )
                                                    Text(
                                                        text = tr("Open the 8-page Sample Publication now to practice locating every tool and preparing a live 2-Up page division!"),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = subColor,
                                                        lineHeight = 18.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Key Tips List
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        step.tips.forEach { (tipTitle, tipBody) ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cardBg,
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = tr(tipTitle),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor
                                        )
                                        Text(
                                            text = tr(tipBody),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subColor,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Navigation Bar with animated progress dots + Back/Next/Launch Sample CTAs
        Surface(
            color = if (isLiquid) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
            border = if (isLiquid) null else BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = 12.dp,
                        bottom = navBottom + 14.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Animated pill progress indicator for all 8 steps
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.indices.forEach { idx ->
                        val active = idx == pagerState.currentPage
                        val width by animateDpAsState(
                            targetValue = if (active) 24.dp else 7.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                            label = "tutorial_dot_width"
                        )
                        val color by animateColorAsState(
                            targetValue = if (active) currentAccent else subColor.copy(alpha = 0.32f),
                            label = "tutorial_dot_color"
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color)
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                        )
                    }
                }

                val isLastStep = pagerState.currentPage == steps.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isLastStep && onLoadSampleAndFinish != null) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClose()
                            },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tutorial_go_home_button")
                        ) {
                            Text(tr("Go to Home"), fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    } else if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tutorial_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Back"), fontWeight = FontWeight.Bold)
                        }
                    } else if (onLoadSampleAndFinish != null) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onLoadSampleAndFinish()
                            },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tutorial_try_sample_button")
                        ) {
                            Text(tr("Try Sample"), fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isLastStep) {
                                if (onLoadSampleAndFinish != null) {
                                    onLoadSampleAndFinish()
                                } else {
                                    onClose()
                                }
                            } else {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag(if (isLastStep) "tutorial_finish_button" else "tutorial_next_button")
                    ) {
                        val tutReducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
                        val tutSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
                        AnimatedContent(
                            targetState = isLastStep,
                            transitionSpec = {
                                com.example.ui.theme.expressiveContentTransform(
                                    reducedMotion = tutReducedMotion,
                                    speedScale = tutSpeedScale,
                                    slideDirection = 0
                                )
                            },
                            label = "tutorial_cta_label"
                        ) { last ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = tr(
                                        when {
                                            last && onLoadSampleAndFinish != null -> "Open Sample & Workspace Tour"
                                            last -> "Done"
                                            else -> "Next"
                                        }
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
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
}

@Composable
private fun InteractivePromptHeader(
    text: String,
    accent: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
private fun TutorialChoiceChip(
    label: String,
    selected: Boolean,
    accent: Color,
    innerChipBg: Color,
    titleColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else innerChipBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else borderColor
        ),
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else titleColor
            )
        }
    }
}

@Composable
private fun TutorialFeatureBadge(
    icon: ImageVector,
    label: String,
    accent: Color,
    bgColor: Color,
    textColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.defaultMinSize(minHeight = 44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
