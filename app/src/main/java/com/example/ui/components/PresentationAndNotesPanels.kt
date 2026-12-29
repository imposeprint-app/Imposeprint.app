package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.CompositionLocalProvider
import com.example.model.PageComment
import com.example.model.PageItem
import com.example.ui.theme.LocalBackgroundHazeState
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalMaterialBlurRadius
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.Material3ExpressiveBlurBackdrop
import com.example.ui.theme.SafePredictiveBackHandler
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.applyAndroid16DialogWindowBlur
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.liveRoundedCornerClip
import com.example.ui.theme.predictiveBackTransform
import com.example.ui.theme.rememberPredictiveBackState
import com.example.ui.theme.themedFloatingGlassTintColor
import com.example.ui.theme.themedSettingsSubCardColor
import com.example.util.tr
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PresenterToolMode {
    NAVIGATE,
    LASER_POINTER,
    HIGHLIGHTER
}

private data class LaserTrailPoint(
    val normalizedX: Float,
    val normalizedY: Float,
    val timestampMs: Long
)

/**
 * Full-screen PowerPoint / Google Slides Presentation Mode working universally on ANY loaded
 * PDF, Word document, PowerPoint deck, or scanned document.
 *
 * Includes swipe & button slide navigation, glowing fading Laser Pointer, translucent Highlighter
 * Ink per slide, elapsed Presentation Timer, Slide Sorter grid overlay, and collapsible Speaker
 * Notes teleprompter.
 */
@Composable
fun PresentationSlideshowDialog(
    pages: List<PageItem>,
    initialPageIndex: Int,
    documentName: String,
    onUpdateSpeakerNotes: (pageId: String, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    if (pages.isEmpty()) return

    var currentIndex by remember(pages.size) {
        mutableIntStateOf(initialPageIndex.coerceIn(0, pages.lastIndex))
    }
    var toolMode by remember { mutableStateOf(PresenterToolMode.NAVIGATE) }
    var showHud by remember { mutableStateOf(true) }
    var showNotesTeleprompter by remember { mutableStateOf(false) }
    var showSlideSorter by remember { mutableStateOf(false) }
    var editingNotesInline by remember { mutableStateOf(false) }

    // Live elapsed presentation timer
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(true) }
    LaunchedEffect(timerRunning) {
        while (timerRunning) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    // Laser pointer decaying trail
    val laserTrail = remember { mutableStateListOf<LaserTrailPoint>() }
    var laserClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(toolMode) {
        while (toolMode == PresenterToolMode.LASER_POINTER) {
            val now = System.currentTimeMillis()
            laserClockMs = now
            laserTrail.removeAll { now - it.timestampMs > 520L }
            delay(24L)
        }
        laserTrail.clear()
    }

    // Per-slide normalized highlighter strokes
    val slideHighlights = remember { mutableStateMapOf<Int, MutableList<List<Offset>>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    var swipeAccumulator by remember { mutableFloatStateOf(0f) }

    val safeIndex = currentIndex.coerceIn(0, pages.lastIndex)
    val currentPage = pages[safeIndex]
    var draftNotes by remember(currentPage.id, currentPage.speakerNotes) {
        mutableStateOf(currentPage.speakerNotes)
    }

    val timerLabel = remember(elapsedSeconds) {
        String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
    }

    val predictiveBackState = rememberPredictiveBackState()
    val internalBackState = rememberPredictiveBackState()
    val presenterReducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
    val presenterSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
    val hasInternalBackOverlay = showSlideSorter || editingNotesInline

    LaunchedEffect(hasInternalBackOverlay) {
        if (hasInternalBackOverlay) {
            predictiveBackState.reset()
        } else {
            internalBackState.reset()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.SideEffect {
            val dialogWindow = (dialogView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
            runCatching { dialogWindow?.setDimAmount(0f) }
        }

        SafePredictiveBackHandler(
            enabled = true,
            state = if (hasInternalBackOverlay) internalBackState else predictiveBackState
        ) {
            when {
                showSlideSorter -> showSlideSorter = false
                editingNotesInline -> editingNotesInline = false
                else -> onDismiss()
            }
        }

        val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
        val isHudBlurActive = LocalIsLiquidTheme.current || LocalMaterialBlurEnabled.current
        val stageHazeState = rememberHazeState()
        val theaterBg = Color(0xFF0A0D14)
        val hudSurface = Color(0xFF141926).copy(alpha = if (isHudBlurActive) 0.56f else 0.92f)
        val laserColor = Color(0xFFFF3B5C)
        val highlightColor = Color(0xFFFACC15)

        val slideshowCornerProvider = remember(predictiveBackState) {
            { com.example.ui.theme.PredictiveBackMath.computeCornerRadiusDp(predictiveBackState.visualProgress) }
        }
        CompositionLocalProvider(LocalBackgroundHazeState provides stageHazeState) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .predictiveBackTransform(predictiveBackState, clipCorners = false)
                .liveRoundedCornerClip(
                    cornerDpProvider = slideshowCornerProvider,
                    rimColor = Color.White.copy(alpha = 0.22f)
                )
                .background(theaterBg)
                .testTag("presentation_slideshow_root")
        ) {
            // --- Main Slide Stage ---
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(stageHazeState, zIndex = 0f)
                    .onSizeChanged { stageSize = it }
                    .pointerInput(toolMode, pages.size, safeIndex) {
                        when (toolMode) {
                            PresenterToolMode.NAVIGATE -> {
                                detectHorizontalDragGestures(
                                    onDragStart = { swipeAccumulator = 0f },
                                    onHorizontalDrag = { _, dragAmount -> swipeAccumulator += dragAmount },
                                    onDragEnd = {
                                        if (swipeAccumulator < -70f && safeIndex < pages.lastIndex) {
                                            currentIndex = safeIndex + 1
                                        } else if (swipeAccumulator > 70f && safeIndex > 0) {
                                            currentIndex = safeIndex - 1
                                        }
                                        swipeAccumulator = 0f
                                    }
                                )
                            }
                            PresenterToolMode.LASER_POINTER -> {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val w = stageSize.width.coerceAtLeast(1).toFloat()
                                        val h = stageSize.height.coerceAtLeast(1).toFloat()
                                        val now = System.currentTimeMillis()
                                        laserClockMs = now
                                        laserTrail.add(LaserTrailPoint(offset.x / w, offset.y / h, now))
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val w = stageSize.width.coerceAtLeast(1).toFloat()
                                        val h = stageSize.height.coerceAtLeast(1).toFloat()
                                        val now = System.currentTimeMillis()
                                        laserClockMs = now
                                        laserTrail.add(
                                            LaserTrailPoint(
                                                (change.position.x / w).coerceIn(0f, 1f),
                                                (change.position.y / h).coerceIn(0f, 1f),
                                                now
                                            )
                                        )
                                        if (laserTrail.size > 48) {
                                            laserTrail.removeAt(0)
                                        }
                                    }
                                )
                            }
                            PresenterToolMode.HIGHLIGHTER -> {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val w = stageSize.width.coerceAtLeast(1).toFloat()
                                        val h = stageSize.height.coerceAtLeast(1).toFloat()
                                        activeStroke = listOf(Offset(offset.x / w, offset.y / h))
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val w = stageSize.width.coerceAtLeast(1).toFloat()
                                        val h = stageSize.height.coerceAtLeast(1).toFloat()
                                        activeStroke = activeStroke + Offset(
                                            (change.position.x / w).coerceIn(0f, 1f),
                                            (change.position.y / h).coerceIn(0f, 1f)
                                        )
                                    },
                                    onDragEnd = {
                                        if (activeStroke.size >= 2) {
                                            val list = slideHighlights.getOrPut(safeIndex) { mutableListOf() }
                                            list.add(activeStroke)
                                        }
                                        activeStroke = emptyList()
                                    },
                                    onDragCancel = { activeStroke = emptyList() }
                                )
                            }
                        }
                    }
                    .pointerInput(toolMode) {
                        if (toolMode == PresenterToolMode.NAVIGATE) {
                            detectTapGestures(
                                onTap = { showHud = !showHud }
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = safeIndex,
                    transitionSpec = {
                        if (presenterReducedMotion || presenterSpeedScale <= 0f) {
                            androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                        } else {
                            (fadeIn(com.example.ui.theme.ExpressiveMotion.scaledTween(140, presenterSpeedScale, false)) togetherWith
                                fadeOut(com.example.ui.theme.ExpressiveMotion.scaledTween(110, presenterSpeedScale, false))) using
                                androidx.compose.animation.SizeTransform(clip = true)
                        }
                    },
                    label = "slide_stage_transition",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = safeInsets.calculateTopPadding() + 56.dp,
                            bottom = safeInsets.calculateBottomPadding() + if (showNotesTeleprompter) 196.dp else 78.dp,
                            start = 12.dp,
                            end = 12.dp
                        )
                ) { idx ->
                    val page = pages[idx]
                    val bmp = page.effectiveBitmap
                    val aspect = (bmp.width.coerceAtLeast(1).toFloat() / bmp.height.coerceAtLeast(1).toFloat())
                        .coerceIn(0.25f, 4.0f)
                    androidx.compose.foundation.layout.BoxWithConstraints(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val stageAspect = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
                        val cardModifier = if (stageAspect > aspect) {
                            Modifier.fillMaxHeight().aspectRatio(aspect)
                        } else {
                            Modifier.fillMaxWidth().aspectRatio(aspect)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            shadowElevation = 12.dp,
                            modifier = cardModifier
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "${tr("Slide")} ${idx + 1}: ${page.displayTitle}",
                                contentScale = ContentScale.Fit,
                                filterQuality = FilterQuality.High,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Live Highlighter & Glowing Laser Pointer Overlay
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Draw saved + active highlighter strokes for this slide
                    val strokesForSlide = slideHighlights[safeIndex].orEmpty()
                    val allStrokes = if (activeStroke.size >= 2) strokesForSlide + listOf(activeStroke) else strokesForSlide
                    for (stroke in allStrokes) {
                        if (stroke.size < 2) continue
                        val path = Path().apply {
                            moveTo(stroke.first().x * w, stroke.first().y * h)
                            for (i in 1 until stroke.size) {
                                lineTo(stroke[i].x * w, stroke[i].y * h)
                            }
                        }
                        drawPath(
                            path = path,
                            color = highlightColor.copy(alpha = 0.42f),
                            style = Stroke(width = 24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    // Draw glowing fading laser pointer trail
                    val now = laserClockMs
                    if (laserTrail.isNotEmpty()) {
                        for (i in 1 until laserTrail.size) {
                            val p0 = laserTrail[i - 1]
                            val p1 = laserTrail[i]
                            val ageFrac = ((now - p1.timestampMs).toFloat() / 520f).coerceIn(0f, 1f)
                            val alpha = (1f - ageFrac) * 0.75f
                            if (alpha > 0.02f) {
                                drawLine(
                                    color = laserColor.copy(alpha = alpha),
                                    start = Offset(p0.normalizedX * w, p0.normalizedY * h),
                                    end = Offset(p1.normalizedX * w, p1.normalizedY * h),
                                    strokeWidth = 10f * (1f - ageFrac * 0.5f),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        val head = laserTrail.last()
                        val headCenter = Offset(head.normalizedX * w, head.normalizedY * h)
                        drawCircle(color = laserColor.copy(alpha = 0.28f), radius = 26f, center = headCenter)
                        drawCircle(color = laserColor.copy(alpha = 0.85f), radius = 12f, center = headCenter)
                        drawCircle(color = Color.White, radius = 5f, center = headCenter)
                    }
                }
            }

            // --- Top Presenter HUD Bar ---
            AnimatedVisibility(
                visible = showHud,
                enter = if (presenterReducedMotion || presenterSpeedScale <= 0f) androidx.compose.animation.EnterTransition.None
                    else fadeIn(com.example.ui.theme.ExpressiveMotion.scaledTween(130, presenterSpeedScale, false)) +
                        slideInVertically(com.example.ui.theme.ExpressiveMotion.scaledSpring(0.86f, 620f, presenterSpeedScale, false)) { -it },
                exit = if (presenterReducedMotion || presenterSpeedScale <= 0f) androidx.compose.animation.ExitTransition.None
                    else fadeOut(com.example.ui.theme.ExpressiveMotion.scaledTween(105, presenterSpeedScale, false)) +
                        slideOutVertically(com.example.ui.theme.ExpressiveMotion.scaledTween(120, presenterSpeedScale, false)) { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = safeInsets.calculateTopPadding() + 8.dp, start = 12.dp, end = 12.dp)
            ) {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = hudSurface,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = if (isHudBlurActive) 0.24f else 0.14f)),
                    modifier = Modifier
                        .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp))
                        .then(
                            if (isHudBlurActive) {
                                Modifier.android16BackdropBlur(
                                    cornerRadius = 18.dp,
                                    useBackgroundOnly = true
                                )
                            } else Modifier
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("presentation_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = tr("Exit Presentation"),
                                    tint = Color.White
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = documentName.ifBlank { tr("Presentation") },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${tr("Slide")} ${safeIndex + 1} / ${pages.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.75f)
                                )
                            }
                        }

                        // Elapsed Timer Chip (tap to pause/resume, long-action reset via icon)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (timerRunning) Color(0xFF10B981).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, if (timerRunning) Color(0xFF10B981).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.2f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { timerRunning = !timerRunning }
                                    .testTag("presentation_timer_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (timerRunning) Color(0xFF10B981) else Color(0xFFF59E0B))
                                    )
                                    Text(
                                        text = timerLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }
                            IconButton(
                                onClick = { elapsedSeconds = 0 },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("presentation_timer_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = tr("Reset Presentation Timer"),
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // --- Collapsible Speaker Notes Teleprompter + Bottom Controls ---
            AnimatedVisibility(
                visible = showHud,
                enter = if (presenterReducedMotion || presenterSpeedScale <= 0f) androidx.compose.animation.EnterTransition.None
                    else fadeIn(com.example.ui.theme.ExpressiveMotion.scaledTween(130, presenterSpeedScale, false)) +
                        slideInVertically(com.example.ui.theme.ExpressiveMotion.scaledSpring(0.86f, 620f, presenterSpeedScale, false)) { it },
                exit = if (presenterReducedMotion || presenterSpeedScale <= 0f) androidx.compose.animation.ExitTransition.None
                    else fadeOut(com.example.ui.theme.ExpressiveMotion.scaledTween(105, presenterSpeedScale, false)) +
                        slideOutVertically(com.example.ui.theme.ExpressiveMotion.scaledTween(120, presenterSpeedScale, false)) { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = safeInsets.calculateBottomPadding() + 8.dp, start = 12.dp, end = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimatedVisibility(
                        visible = showNotesTeleprompter,
                        enter = if (presenterReducedMotion || presenterSpeedScale <= 0f) androidx.compose.animation.EnterTransition.None
                            else com.example.ui.theme.expressiveSpringExpand(false, presenterSpeedScale),
                        exit = if (presenterReducedMotion || presenterSpeedScale <= 0f) androidx.compose.animation.ExitTransition.None
                            else com.example.ui.theme.expressiveSpringShrink(false, presenterSpeedScale)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = hudSurface,
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (isHudBlurActive) {
                                        Modifier.android16BackdropBlur(
                                            cornerRadius = 16.dp,
                                            useBackgroundOnly = true
                                        )
                                    } else Modifier
                                )
                                .testTag("presentation_notes_teleprompter")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${tr("Speaker Notes")} • ${tr("Slide")} ${safeIndex + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF38BDF8)
                                    )
                                    TextButton(
                                        onClick = {
                                            if (editingNotesInline) {
                                                onUpdateSpeakerNotes(currentPage.id, draftNotes.trim())
                                                editingNotesInline = false
                                            } else {
                                                editingNotesInline = true
                                            }
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .testTag("presentation_notes_edit_button")
                                    ) {
                                        Text(
                                            text = if (editingNotesInline) tr("Save Notes") else tr("Edit"),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (editingNotesInline) {
                                    OutlinedTextField(
                                        value = draftNotes,
                                        onValueChange = { draftNotes = it },
                                        placeholder = {
                                            Text(
                                                tr("Add presenter cues for this slide..."),
                                                color = Color.White.copy(alpha = 0.5f)
                                            )
                                        },
                                        maxLines = 4,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("presentation_notes_input")
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 110.dp)
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        Text(
                                            text = currentPage.speakerNotes.ifBlank {
                                                tr("No speaker notes on this slide yet. Tap Edit to add presenter cues.")
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            lineHeight = 20.sp,
                                            color = if (currentPage.speakerNotes.isNotBlank()) Color.White else Color.White.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Control Dock
                    Surface(
                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
                        color = hudSurface,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = if (isHudBlurActive) 0.24f else 0.14f)),
                        modifier = Modifier
                            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp))
                            .then(
                                if (isHudBlurActive) {
                                    Modifier.android16BackdropBlur(
                                        cornerRadius = 20.dp,
                                        useBackgroundOnly = true
                                    )
                                } else Modifier
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Prev / Next slide controls
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (safeIndex > 0) currentIndex = safeIndex - 1 },
                                    enabled = safeIndex > 0,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("presentation_prev_slide_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = tr("Previous Slide"),
                                        tint = if (safeIndex > 0) Color.White else Color.White.copy(alpha = 0.3f)
                                    )
                                }
                                IconButton(
                                    onClick = { if (safeIndex < pages.lastIndex) currentIndex = safeIndex + 1 },
                                    enabled = safeIndex < pages.lastIndex,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("presentation_next_slide_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = tr("Next Slide"),
                                        tint = if (safeIndex < pages.lastIndex) Color.White else Color.White.copy(alpha = 0.3f)
                                    )
                                }
                            }

                            // Laser Pointer, Highlighter, Clear Ink, Notes, Slide Sorter
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                PresenterDockIconButton(
                                    selected = toolMode == PresenterToolMode.LASER_POINTER,
                                    activeColor = laserColor,
                                    contentDescription = tr("Laser Pointer"),
                                    icon = Icons.Default.AutoAwesome,
                                    testTag = "presentation_laser_button",
                                    onClick = {
                                        toolMode = if (toolMode == PresenterToolMode.LASER_POINTER) {
                                            PresenterToolMode.NAVIGATE
                                        } else {
                                            PresenterToolMode.LASER_POINTER
                                        }
                                    }
                                )
                                PresenterDockIconButton(
                                    selected = toolMode == PresenterToolMode.HIGHLIGHTER,
                                    activeColor = highlightColor,
                                    contentDescription = tr("Highlighter Ink"),
                                    icon = Icons.Default.Edit,
                                    testTag = "presentation_highlighter_button",
                                    onClick = {
                                        toolMode = if (toolMode == PresenterToolMode.HIGHLIGHTER) {
                                            PresenterToolMode.NAVIGATE
                                        } else {
                                            PresenterToolMode.HIGHLIGHTER
                                        }
                                    }
                                )
                                if (!slideHighlights[safeIndex].isNullOrEmpty()) {
                                    PresenterDockIconButton(
                                        selected = false,
                                        activeColor = Color(0xFFEF4444),
                                        contentDescription = tr("Clear Slide Highlights"),
                                        icon = Icons.Default.Delete,
                                        testTag = "presentation_clear_ink_button",
                                        onClick = { slideHighlights.remove(safeIndex) }
                                    )
                                }
                                PresenterDockIconButton(
                                    selected = showNotesTeleprompter,
                                    activeColor = Color(0xFF38BDF8),
                                    contentDescription = tr("Speaker Notes Teleprompter"),
                                    icon = Icons.Default.Description,
                                    testTag = "presentation_notes_toggle_button",
                                    onClick = { showNotesTeleprompter = !showNotesTeleprompter }
                                )
                                PresenterDockIconButton(
                                    selected = showSlideSorter,
                                    activeColor = Color(0xFFA78BFA),
                                    contentDescription = tr("Slide Sorter Grid"),
                                    icon = Icons.Default.Layers,
                                    testTag = "presentation_slide_sorter_button",
                                    onClick = { showSlideSorter = !showSlideSorter }
                                )
                            }
                        }
                    }
                }
            }

            // --- Slide Sorter Overlay ---
            AnimatedVisibility(
                visible = showSlideSorter,
                enter = if (presenterReducedMotion || presenterSpeedScale <= 0f) androidx.compose.animation.EnterTransition.None
                    else fadeIn(com.example.ui.theme.ExpressiveMotion.scaledTween(140, presenterSpeedScale, false)),
                exit = if (presenterReducedMotion || presenterSpeedScale <= 0f) androidx.compose.animation.ExitTransition.None
                    else fadeOut(com.example.ui.theme.ExpressiveMotion.scaledTween(110, presenterSpeedScale, false)),
                modifier = Modifier.fillMaxSize()
            ) {
                Surface(
                    color = Color(0xFF0A0D14).copy(alpha = if (isHudBlurActive) 0.78f else 0.96f),
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isHudBlurActive) {
                                Modifier.android16BackdropBlur(
                                    cornerRadius = 0.dp,
                                    useBackgroundOnly = true
                                )
                            } else Modifier
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = safeInsets.calculateTopPadding() + 12.dp,
                                bottom = safeInsets.calculateBottomPadding() + 12.dp,
                                start = 16.dp,
                                end = 16.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${tr("Slide Sorter")} (${pages.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            IconButton(
                                onClick = { showSlideSorter = false },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("presentation_sorter_close_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = tr("Close Slide Sorter"), tint = Color.White)
                            }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 140.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            itemsIndexed(pages, key = { idx, p -> "${p.id}_$idx" }) { idx, page ->
                                val isCurrent = idx == safeIndex
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (isCurrent) 2.5.dp else 1.dp,
                                            color = if (isCurrent) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .background(Color(0xFF141926))
                                        .clickable {
                                            currentIndex = idx
                                            showSlideSorter = false
                                        }
                                        .padding(6.dp)
                                        .testTag("presentation_sorter_item_$idx"),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1.45f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White)
                                    ) {
                                        Image(
                                            bitmap = page.effectiveBitmap.asImageBitmap(),
                                            contentDescription = "${tr("Slide")} ${idx + 1}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrent) Color(0xFF38BDF8) else Color.White
                                        )
                                        if (page.speakerNotes.isNotBlank()) {
                                            Text(
                                                text = tr("Notes"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF10B981),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun PresenterDockIconButton(
    selected: Boolean,
    activeColor: Color,
    contentDescription: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) activeColor.copy(alpha = 0.28f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, activeColor.copy(alpha = 0.8f)) else null,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) activeColor else Color.White.copy(alpha = 0.86f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Universal Google Docs-style Comments & PowerPoint/Google Slides Speaker Notes Bottom Sheet.
 * Works on ANY loaded PDF, Word doc, PowerPoint slide deck, or scanned page, and round-trips
 * directly into exported DOCX (`word/comments.xml`) and PPTX (`ppt/notesSlides/notesSlideN.xml`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderNotesAndCommentsSheet(
    page: PageItem,
    pageNumber: Int,
    totalPages: Int,
    onUpdateSpeakerNotes: (String) -> Unit,
    onAddComment: (text: String, author: String) -> Unit,
    onToggleResolveComment: (commentId: String) -> Unit,
    onDeleteComment: (commentId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorful = LocalThemeColorfulPalette.current
    val isLiquid = LocalIsLiquidTheme.current
    val isM3BlurSheet = !isLiquid && LocalMaterialBlurEnabled.current
    val sheetBlurPx = LocalMaterialBlurRadius.current.toInt().coerceIn(12, 48)
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Speaker Notes, 1 = Comments
    var notesDraft by remember(page.id, page.speakerNotes) { mutableStateOf(page.speakerNotes) }
    var newCommentText by remember { mutableStateOf("") }
    var notesSavedBanner by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    val sheetShape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(
        topStart = 28.dp,
        topEnd = 28.dp,
        bottomEnd = 0.dp,
        bottomStart = 0.dp
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = when {
            isLiquid -> Color.Transparent
            isM3BlurSheet -> themedFloatingGlassTintColor(
                MaterialTheme.colorScheme.surfaceContainerLow,
                isFloatingBar = false
            )
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        tonalElevation = if (isLiquid || isM3BlurSheet) 0.dp else 6.dp
    ) {
        val sheetView = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.SideEffect {
            val sheetWindow = (sheetView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
            applyAndroid16DialogWindowBlur(
                window = sheetWindow,
                enabled = isLiquid || isM3BlurSheet,
                blurRadiusPx = sheetBlurPx
            )
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            if (isLiquid) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(sheetShape)
                        .liquidFrostedPanel(cornerRadius = 28.dp, borderAlpha = 0.32f, isButton = false)
                )
            } else if (isM3BlurSheet) {
                Material3ExpressiveBlurBackdrop(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(sheetShape),
                    cornerRadius = 28.dp,
                    baseColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    accentColor = colorful.primary,
                    useBackgroundOnly = true
                )
            }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Notes & Comments"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${tr("Page")} $pageNumber / $totalPages • ${page.displayTitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("notes_sheet_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = tr("Close Notes & Comments"))
                }
            }

            TabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = {
                        Text(
                            if (page.speakerNotes.isNotBlank()) "${tr("Speaker Notes")} •" else tr("Speaker Notes"),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("notes_tab_speaker_notes")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = {
                        Text(
                            if (page.comments.isNotEmpty()) "${tr("Comments")} (${page.comments.size})" else tr("Comments"),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("notes_tab_comments")
                )
            }

            if (activeTab == 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorful.cyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colorful.cyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = tr("Slide Deck Notes Sync"),
                            tint = colorful.cyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr("Appears in Presentation Mode and exports natively to PPTX Speaker Notes."),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = {
                        notesDraft = it
                        notesSavedBanner = false
                    },
                    label = { Text(tr("Presenter cues & talking points")) },
                    placeholder = { Text(tr("Write key talking points, reminders, or slide timing cues...")) },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("speaker_notes_text_field")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (notesDraft.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                notesDraft = ""
                                onUpdateSpeakerNotes("")
                                notesSavedBanner = true
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("speaker_notes_clear_button")
                        ) {
                            Text(tr("Clear"))
                        }
                    }
                    Button(
                        onClick = {
                            onUpdateSpeakerNotes(notesDraft.trim())
                            notesSavedBanner = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("speaker_notes_save_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (notesSavedBanner) tr("Saved to Slide") else tr("Save Speaker Notes"))
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorful.emerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colorful.emerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = tr("Document Comments (DOCX)"),
                            tint = colorful.emerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr("Exports as real editable inline comments in .docx documents."),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Add new comment composer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newCommentText,
                        onValueChange = { newCommentText = it },
                        placeholder = { Text(tr("Add a review comment...")) },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_comment_text_field")
                    )
                    FilledTonalButton(
                        onClick = {
                            val trimmed = newCommentText.trim()
                            if (trimmed.isNotEmpty()) {
                                onAddComment(trimmed, "You")
                                newCommentText = ""
                            }
                        },
                        enabled = newCommentText.isNotBlank(),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("add_comment_submit_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = tr("Add Comment"), modifier = Modifier.size(18.dp))
                    }
                }

                HorizontalDivider()

                if (page.comments.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tr("No comments on this page yet."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(page.comments, key = { it.id }) { comment ->
                            CommentThreadCard(
                                comment = comment,
                                formattedTime = dateFormatter.format(Date(comment.timestampMs)),
                                onToggleResolve = { onToggleResolveComment(comment.id) },
                                onDelete = { onDeleteComment(comment.id) }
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
private fun CommentThreadCard(
    comment: PageComment,
    formattedTime: String,
    onToggleResolve: () -> Unit,
    onDelete: () -> Unit
) {
    val colorful = LocalThemeColorfulPalette.current
    val isGlassCard = LocalIsLiquidTheme.current || LocalMaterialBlurEnabled.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            comment.isResolved -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (isGlassCard) 0.55f else 1f)
            isGlassCard -> themedSettingsSubCardColor()
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            1.dp,
            if (comment.isResolved) {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            } else {
                colorful.amber.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("comment_card_${comment.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (comment.isResolved) colorful.emerald.copy(alpha = 0.2f) else colorful.amber.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = comment.author.take(1).uppercase(Locale.getDefault()).ifBlank { "Y" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (comment.isResolved) colorful.emerald else colorful.amber
                        )
                    }
                    Column {
                        Text(
                            text = comment.author.ifBlank { tr("You") },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = comment.isResolved,
                        onClick = onToggleResolve,
                        leadingIcon = {
                            Icon(
                                imageVector = if (comment.isResolved) Icons.Default.Check else Icons.Default.Visibility,
                                contentDescription = if (comment.isResolved) tr("Reopen Comment") else tr("Resolve Comment"),
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (comment.isResolved) tr("Resolved") else tr("Resolve"),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("comment_resolve_${comment.id}")
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("comment_delete_${comment.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = tr("Delete Comment"),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Text(
                text = comment.text,
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = if (comment.isResolved) TextDecoration.LineThrough else TextDecoration.None,
                color = if (comment.isResolved) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}
