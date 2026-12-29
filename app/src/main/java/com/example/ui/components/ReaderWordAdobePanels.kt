package com.example.ui.components

import android.graphics.Bitmap
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PageItem
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalMaterialBlurRadius
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.Material3ExpressiveBlurBackdrop
import com.example.ui.theme.applyAndroid16DialogWindowBlur
import com.example.ui.theme.liquidFrostedPanel
import com.example.ui.theme.themedFloatingGlassTintColor
import com.example.ui.theme.themedSettingsSubCardColor
import com.example.util.DocumentOutlineEntry
import com.example.util.DocumentReadingStats
import com.example.util.PdfReaderIntelligence
import com.example.util.PdfRendererHelper
import com.example.util.PdfSearchMatch
import com.example.util.ReaderColorTheme
import com.example.util.ReaderViewMode
import com.example.util.ReflowParagraph
import com.example.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Zero-copy GPU ColorMatrix filters matching Adobe Acrobat & Microsoft Word reading themes.
 */
fun readerColorFilterForTheme(theme: ReaderColorTheme): ColorFilter? {
    return when (theme) {
        ReaderColorTheme.ORIGINAL -> null
        ReaderColorTheme.SEPIA -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.96f, 0.04f, 0.00f, 0f, 0f,
                    0.02f, 0.90f, 0.02f, 0f, -4f,
                    0.00f, 0.04f, 0.76f, 0f, -12f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        ReaderColorTheme.NIGHT -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.88f, 0f, 0f, 0f, 236f,
                    0f, -0.88f, 0f, 0f, 238f,
                    0f, 0f, -0.86f, 0f, 242f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        ReaderColorTheme.HIGH_CONTRAST -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.35f, 0f, 0f, 0f, -42f,
                    0f, 1.35f, 0f, 0f, -42f,
                    0f, 0f, 1.35f, 0f, -42f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
}

/**
 * Compact Microsoft Word & Adobe PDF Reader action strip providing instant 1-tap access to:
 * View Mode (Single / Continuous Scroll / Liquid Reflow), Color Theme (Paper / Sepia / Night / Contrast),
 * All-Core Find Search, Word Read Aloud (TTS), Outline & Bookmarks, and Bookmark Page.
 */
@Composable
fun ReaderWordAdobeToolbarStrip(
    viewMode: ReaderViewMode,
    colorTheme: ReaderColorTheme,
    isSearchOpen: Boolean,
    isReadAloudOpen: Boolean,
    isCurrentPageBookmarked: Boolean,
    bookmarkCount: Int,
    outlineCount: Int,
    onCycleViewMode: () -> Unit,
    onCycleColorTheme: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleReadAloud: () -> Unit,
    onToggleBookmarkCurrentPage: () -> Unit,
    onOpenOutlineAndStats: () -> Unit,
    hasSpeakerNotes: Boolean = false,
    commentCount: Int = 0,
    onOpenPresentationMode: () -> Unit = {},
    onOpenNotesAndComments: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeTint = MaterialTheme.colorScheme.primary
    val neutralTint = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = false,
            onClick = onOpenPresentationMode,
            shape = CircleShape,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Fullscreen,
                    contentDescription = tr("Present Slideshow"),
                    tint = activeTint,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text(tr("Present"), maxLines = 1, fontWeight = FontWeight.Medium) },
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .testTag("reader_present_chip")
        )

        val notesCountBadge = commentCount + if (hasSpeakerNotes) 1 else 0
        FilterChip(
            selected = notesCountBadge > 0,
            onClick = onOpenNotesAndComments,
            shape = CircleShape,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = tr("Notes & Comments"),
                    tint = if (notesCountBadge > 0) activeTint else neutralTint,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = {
                Text(
                    text = if (notesCountBadge > 0) "${tr("Notes")} ($notesCountBadge)" else tr("Notes"),
                    maxLines = 1,
                    fontWeight = FontWeight.Medium
                )
            },
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .testTag("reader_notes_comments_chip")
        )
        FilterChip(
            selected = viewMode != ReaderViewMode.SINGLE_PAGE,
            onClick = onCycleViewMode,
            shape = CircleShape,
            leadingIcon = {
                Icon(
                    imageVector = when (viewMode) {
                        ReaderViewMode.SINGLE_PAGE -> Icons.Default.ViewAgenda
                        ReaderViewMode.CONTINUOUS_SCROLL -> Icons.Default.Layers
                        ReaderViewMode.LIQUID_REFLOW -> Icons.Default.TextFields
                    },
                    contentDescription = tr("Reader View Mode"),
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text(tr(viewMode.label), maxLines = 1, fontWeight = FontWeight.Medium) },
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .testTag("reader_view_mode_chip")
        )

        FilterChip(
            selected = colorTheme != ReaderColorTheme.ORIGINAL,
            onClick = onCycleColorTheme,
            shape = CircleShape,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.DarkMode,
                    contentDescription = tr("Reading Theme"),
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text(tr(colorTheme.label), maxLines = 1, fontWeight = FontWeight.Medium) },
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .testTag("reader_theme_chip")
        )

        FilterChip(
            selected = isSearchOpen,
            onClick = onToggleSearch,
            shape = CircleShape,
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = tr("Find in Document"), modifier = Modifier.size(16.dp))
            },
            label = { Text(tr("Find"), maxLines = 1, fontWeight = FontWeight.Medium) },
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .testTag("reader_find_chip")
        )

        FilterChip(
            selected = isReadAloudOpen,
            onClick = onToggleReadAloud,
            shape = CircleShape,
            leadingIcon = {
                Icon(Icons.Default.PlayArrow, contentDescription = tr("Read Aloud"), modifier = Modifier.size(16.dp))
            },
            label = { Text(tr("Read Aloud"), maxLines = 1, fontWeight = FontWeight.Medium) },
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .testTag("reader_read_aloud_chip")
        )

        FilterChip(
            selected = isCurrentPageBookmarked,
            onClick = onToggleBookmarkCurrentPage,
            shape = CircleShape,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = tr("Bookmark Page"),
                    tint = if (isCurrentPageBookmarked) activeTint else neutralTint,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text(if (isCurrentPageBookmarked) tr("Saved") else tr("Bookmark"), maxLines = 1, fontWeight = FontWeight.Medium) },
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .testTag("reader_bookmark_chip")
        )

        val tocBadge = outlineCount + bookmarkCount
        FilterChip(
            selected = false,
            onClick = onOpenOutlineAndStats,
            shape = CircleShape,
            leadingIcon = {
                Icon(Icons.Default.MenuBook, contentDescription = tr("Outline & Stats"), modifier = Modifier.size(16.dp))
            },
            label = {
                Text(
                    if (tocBadge > 0) "${tr("Contents")} ($tocBadge)" else tr("Contents"),
                    maxLines = 1,
                    fontWeight = FontWeight.Medium
                )
            },
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .testTag("reader_outline_stats_chip")
        )
    }
}

/**
 * All-core live document search bar (Adobe Find in Document).
 */
@Composable
fun ReaderFindInDocumentBar(
    query: String,
    isSearching: Boolean,
    matches: List<PdfSearchMatch>,
    activeMatchIndex: Int,
    onQueryChange: (String) -> Unit,
    onPreviousMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text(tr("Search text across all pages..."), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onNextMatch() }),
                    leadingIcon = {
                        if (isSearching) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reader_search_input")
                )

                val counterText = when {
                    query.isBlank() -> ""
                    isSearching -> "..."
                    matches.isEmpty() -> "0/0"
                    else -> "${activeMatchIndex.coerceIn(0, matches.lastIndex) + 1}/${matches.size}"
                }
                if (counterText.isNotEmpty()) {
                    Text(
                        text = counterText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = onPreviousMatch,
                    enabled = matches.isNotEmpty(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reader_search_prev")
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = tr("Previous Match"))
                }
                IconButton(
                    onClick = onNextMatch,
                    enabled = matches.isNotEmpty(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reader_search_next")
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = tr("Next Match"))
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reader_search_close")
                ) {
                    Icon(Icons.Default.Close, contentDescription = tr("Close Search"))
                }
            }

            val currentMatch = matches.getOrNull(activeMatchIndex)
            if (currentMatch != null) {
                Text(
                    text = "${tr("Page")} ${currentMatch.pageIndex + 1}: ${currentMatch.snippet}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Microsoft Word Read Aloud playback bar using Android native TextToSpeech with strict lifecycle cleanup.
 */
@Composable
fun ReaderReadAloudBar(
    paragraphs: List<ReflowParagraph>,
    onActivePageChange: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var ttsReady by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var activeParagraphIndex by remember(paragraphs) { mutableIntStateOf(0) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }

    val ttsRef = remember { arrayOfNulls<TextToSpeech>(1) }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                runCatching { engine?.language = Locale.getDefault() }
                ttsReady = true
            }
        }
        ttsRef[0] = engine
        onDispose {
            isPlaying = false
            runCatching {
                engine?.stop()
                engine?.shutdown()
            }
            ttsRef[0] = null
        }
    }

    fun speakParagraphAt(index: Int) {
        val engine = ttsRef[0] ?: return
        if (!ttsReady || paragraphs.isEmpty()) return
        val safeIdx = index.coerceIn(0, paragraphs.lastIndex)
        activeParagraphIndex = safeIdx
        val target = paragraphs[safeIdx]
        onActivePageChange(target.pageIndex)
        runCatching {
            engine.setSpeechRate(speechRate)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (isPlaying && safeIdx + 1 < paragraphs.size) {
                        speakParagraphAt(safeIdx + 1)
                    } else {
                        isPlaying = false
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    isPlaying = false
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                    isPlaying = false
                }
            })
            engine.speak(target.text, TextToSpeech.QUEUE_FLUSH, null, "pw_read_$safeIdx")
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (paragraphs.isEmpty()) {
                        tr("No text detected on this page — run OCR first")
                    } else {
                        paragraphs.getOrNull(activeParagraphIndex)?.text.orEmpty()
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        if (paragraphs.isNotEmpty()) {
                            val prev = (activeParagraphIndex - 1).coerceAtLeast(0)
                            if (isPlaying) speakParagraphAt(prev) else activeParagraphIndex = prev
                        }
                    },
                    enabled = paragraphs.isNotEmpty(),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = tr("Previous Paragraph"))
                }

                IconButton(
                    onClick = {
                        if (isPlaying) {
                            isPlaying = false
                            runCatching { ttsRef[0]?.stop() }
                        } else if (paragraphs.isNotEmpty() && ttsReady) {
                            isPlaying = true
                            speakParagraphAt(activeParagraphIndex)
                        }
                    },
                    enabled = paragraphs.isNotEmpty() && ttsReady,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reader_tts_play_pause")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Close else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) tr("Pause Read Aloud") else tr("Play Read Aloud")
                    )
                }

                IconButton(
                    onClick = {
                        if (paragraphs.isNotEmpty()) {
                            val next = (activeParagraphIndex + 1).coerceAtMost(paragraphs.lastIndex)
                            if (isPlaying) speakParagraphAt(next) else activeParagraphIndex = next
                        }
                    },
                    enabled = paragraphs.isNotEmpty(),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = tr("Next Paragraph"))
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clickable {
                            speechRate = when {
                                speechRate < 0.9f -> 1.0f
                                speechRate < 1.15f -> 1.25f
                                speechRate < 1.4f -> 1.5f
                                speechRate < 1.8f -> 2.0f
                                else -> 0.75f
                            }
                            if (isPlaying) speakParagraphAt(activeParagraphIndex)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = "${speechRate}x",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = {
                        isPlaying = false
                        runCatching { ttsRef[0]?.stop() }
                        onClose()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = tr("Close Read Aloud"))
                }
            }
        }
    }
}

/**
 * Adobe Liquid Mode / Microsoft Word Mobile Reflow view: reflows extracted PDF text into a
 * comfortable single-column reading stream with adjustable font size and theme-matched surfaces.
 */
@Composable
fun ReaderLiquidReflowView(
    paragraphs: List<ReflowParagraph>,
    isLoadingText: Boolean,
    colorTheme: ReaderColorTheme,
    onRunOcrForPage: () -> Unit,
    onEditParagraph: ((ReflowParagraph, Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var fontSizeSp by remember { mutableFloatStateOf(17f) }
    val bgColor = when (colorTheme) {
        ReaderColorTheme.ORIGINAL -> Color(0xFFFFFFFF)
        ReaderColorTheme.SEPIA -> Color(0xFFF6EFE0)
        ReaderColorTheme.NIGHT -> Color(0xFF121620)
        ReaderColorTheme.HIGH_CONTRAST -> Color(0xFF000000)
    }
    val fgColor = when (colorTheme) {
        ReaderColorTheme.ORIGINAL -> Color(0xFF1E293B)
        ReaderColorTheme.SEPIA -> Color(0xFF3E2F1C)
        ReaderColorTheme.NIGHT -> Color(0xFFE2E8F0)
        ReaderColorTheme.HIGH_CONTRAST -> Color(0xFFFFFF00)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Reflow Typography Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.FormatSize, contentDescription = null, tint = fgColor.copy(alpha = 0.75f), modifier = Modifier.size(18.dp))
                Text(
                    text = "${fontSizeSp.roundToInt()} sp",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = fgColor
                )
                Slider(
                    value = fontSizeSp,
                    onValueChange = { fontSizeSp = it },
                    valueRange = 13f..28f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reader_reflow_font_slider")
                )
            }
            HorizontalDivider(color = fgColor.copy(alpha = 0.14f))

            when {
                isLoadingText -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(color = fgColor)
                            Text(tr("Extracting native PDF text..."), color = fgColor.copy(alpha = 0.8f))
                        }
                    }
                }
                paragraphs.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = tr("This page appears to be a scanned image without embedded text."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = fgColor.copy(alpha = 0.85f)
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { onRunOcrForPage() }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Text(
                                        text = tr("Run OCR Scan to Reflow"),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onEditParagraph != null) {
                            item {
                                Text(
                                    text = tr("Tap any paragraph below to edit it directly"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = fgColor.copy(alpha = 0.65f),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        itemsIndexed(paragraphs) { index, para ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = fgColor.copy(alpha = 0.04f),
                                border = BorderStroke(1.dp, fgColor.copy(alpha = 0.10f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .then(
                                        if (onEditParagraph != null) {
                                            Modifier.clickable { onEditParagraph(para, index) }
                                        } else Modifier
                                    )
                                    .testTag("reflow_paragraph_$index")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = para.text,
                                        fontSize = if (para.isHeading) (fontSizeSp * 1.22f).sp else fontSizeSp.sp,
                                        lineHeight = (fontSizeSp * 1.52f).sp,
                                        fontWeight = if (para.isHeading) FontWeight.Bold else FontWeight.Normal,
                                        color = fgColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (onEditParagraph != null) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = tr("Edit paragraph"),
                                            tint = fgColor.copy(alpha = 0.48f),
                                            modifier = Modifier
                                                .padding(top = 3.dp)
                                                .size(16.dp)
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

/**
 * Adobe Acrobat-style Continuous Vertical Scroll view with lazy per-page HD rendering
 * and an interactive bottom page scrubber for long documents.
 */
@Composable
fun ReaderContinuousScrollView(
    pages: List<PageItem>,
    selectedPageIndex: Int,
    colorTheme: ReaderColorTheme,
    onPageVisible: (Int) -> Unit,
    onTapPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedPageIndex.coerceIn(0, pages.lastIndex.coerceAtLeast(0)))
    val colorFilter = remember(colorTheme) { readerColorFilterForTheme(colorTheme) }

    LaunchedEffect(selectedPageIndex) {
        val currentFirst = listState.firstVisibleItemIndex
        if (selectedPageIndex in pages.indices && kotlin.math.abs(currentFirst - selectedPageIndex) > 1) {
            listState.scrollToItem(selectedPageIndex)
        }
    }

    LaunchedEffect(listState.firstVisibleItemIndex) {
        val idx = listState.firstVisibleItemIndex
        if (idx in pages.indices) {
            onPageVisible(idx)
        }
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(pages, key = { _, p -> p.id }) { idx, page ->
                ContinuousScrollPageCard(
                    page = page,
                    pageNumber = idx + 1,
                    totalPages = pages.size,
                    colorFilter = colorFilter,
                    onClick = { onTapPage(idx) }
                )
            }
        }

        if (pages.size > 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${selectedPageIndex + 1}/${pages.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                Slider(
                    value = selectedPageIndex.toFloat(),
                    onValueChange = { target ->
                        onPageVisible(target.roundToInt().coerceIn(0, pages.lastIndex))
                    },
                    valueRange = 0f..pages.lastIndex.toFloat(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ContinuousScrollPageCard(
    page: PageItem,
    pageNumber: Int,
    totalPages: Int,
    colorFilter: ColorFilter?,
    onClick: () -> Unit
) {
    var hdBitmap by remember(page.id, page.rotationDegrees, page.cropRect) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(page.id, page.pdfFilePath, page.rotationDegrees, page.cropRect) {
        if (!page.isBlank && !page.pdfFilePath.isNullOrBlank()) {
            val rendered = withContext(Dispatchers.IO) {
                PdfRendererHelper.renderHighResPageBitmapForExport(
                    page = page,
                    maxLongEdgePx = 1500,
                    renderMode = android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                )
            }
            if (rendered != null) hdBitmap = rendered
        }
    }

    DisposableEffect(page.id, page.rotationDegrees, page.cropRect) {
        onDispose { hdBitmap = null }
    }

    val bmp = hdBitmap?.takeIf { !it.isRecycled } ?: page.effectiveBitmap
    val aspect = if (!bmp.isRecycled && bmp.height > 0) {
        (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.45f, 2.2f)
    } else 0.707f

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clickable { onClick() }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!bmp.isRecycled) {
                val imgBmp = remember(bmp) { bmp.asImageBitmap() }
                Image(
                    bitmap = imgBmp,
                    contentDescription = "${tr("Page")} $pageNumber ${tr("of")} $totalPages",
                    contentScale = ContentScale.FillBounds,
                    colorFilter = colorFilter,
                    filterQuality = FilterQuality.Medium,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = "$pageNumber / $totalPages",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/**
 * Combined Table of Contents (PDF Outline), User Bookmarks, and Live Word/Adobe Document Stats sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderOutlineBookmarksSheet(
    outline: List<DocumentOutlineEntry>,
    bookmarkedPages: Set<Int>,
    stats: DocumentReadingStats?,
    onJumpToPage: (Int) -> Unit,
    onRemoveBookmark: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isM3BlurSheet = !isLiquid && LocalMaterialBlurEnabled.current
    val sheetBlurPx = LocalMaterialBlurRadius.current.toInt().coerceIn(12, 48)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
                        .liquidFrostedPanel(cornerRadius = 24.dp, borderAlpha = 0.32f, isButton = false)
                )
            } else if (isM3BlurSheet) {
                Material3ExpressiveBlurBackdrop(
                    modifier = Modifier.matchParentSize(),
                    cornerRadius = 24.dp,
                    baseColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    accentColor = MaterialTheme.colorScheme.primary,
                    useBackgroundOnly = true
                )
            }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = tr("Document Outline, Bookmarks & Stats"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Word-style live reading stats card
            if (stats != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = themedSettingsSubCardColor(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ReaderStatPill(label = tr("Pages"), value = "${stats.pageCount}")
                        ReaderStatPill(label = tr("Words"), value = if (stats.wordCount > 0) "${stats.wordCount}" else "—")
                        ReaderStatPill(label = tr("Read Time"), value = if (stats.estimatedReadMinutes > 0) "${stats.estimatedReadMinutes}m" else "—")
                        ReaderStatPill(label = tr("Vector"), value = "${stats.vectorPageCount}/${stats.pageCount}")
                    }
                }
            }

            // Bookmarks section
            Text(
                text = "${tr("Bookmarks")} (${bookmarkedPages.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            if (bookmarkedPages.isEmpty()) {
                Text(
                    text = tr("No bookmarks yet. Tap Bookmark on any page to save your spot."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    bookmarkedPages.sorted().forEach { pageIdx ->
                        FilterChip(
                            selected = true,
                            onClick = {
                                onJumpToPage(pageIdx)
                                onDismiss()
                            },
                            label = { Text("${tr("Page")} ${pageIdx + 1}") },
                            trailingIcon = {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onRemoveBookmark(pageIdx) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = tr("Remove Bookmark"),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        )
                    }
                }
            }

            HorizontalDivider()

            // PDF Embedded Outline / Table of Contents
            Text(
                text = "${tr("Table of Contents")} (${outline.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            if (outline.isEmpty()) {
                Text(
                    text = tr("This document has no embedded PDF outline bookmarks."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(outline) { _, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onJumpToPage(entry.pageIndex)
                                    onDismiss()
                                }
                                .padding(
                                    start = (8 + entry.depth * 14).dp,
                                    end = 8.dp,
                                    top = 10.dp,
                                    bottom = 10.dp
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (entry.depth == 0) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "P.${entry.pageIndex + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
        }
    }
}

@Composable
private fun ReaderStatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
