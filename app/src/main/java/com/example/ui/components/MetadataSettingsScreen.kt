package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Subject
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveStaggeredReveal
import com.example.ui.theme.expressiveDialogMotion
import com.example.ui.theme.rememberExpressiveDialogController
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private val QUICK_PREPRESS_KEYWORDS = listOf(
    "Booklet",
    "Print-Ready",
    "Catalog",
    "Portfolio",
    "Archive",
    "Manual",
    "Report",
    "Proof"
)

/**
 * Dedicated full-screen Material 3 screen for viewing and editing PDF Document Information
 * metadata (Title, Author, Subject, Keywords) plus privacy sanitization and global defaults.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetadataSettingsScreen(
    initialTitle: String,
    activeDocumentName: String = "",
    initialAuthor: String,
    initialKeywords: String,
    initialSubject: String = "",
    initialSanitizeMetadata: Boolean,
    isGlobalDefaultsMode: Boolean = false,
    defaultAuthor: String = "",
    defaultKeywords: String = "",
    defaultSubject: String = "",
    onSaveMetadata: (
        title: String,
        author: String,
        keywords: String,
        subject: String,
        sanitizeMetadata: Boolean,
        saveAsDefaults: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current

    val backgroundColor = when {
        isPureWhite -> Color.White
        isLiquid && isLightTone -> Color(0xFFF4F8FD)
        isLiquid -> Color(0xFF070D19)
        else -> MaterialTheme.colorScheme.background
    }
    val cardColor = com.example.ui.theme.themedCardContainerColor(
        when {
            isLiquid && isLightTone -> Color.White.copy(alpha = 0.88f)
            isLiquid -> Color(0xFF10192D).copy(alpha = 0.92f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
    )
    val cardBorderColor = when {
        isPureWhite -> MaterialTheme.colorScheme.outlineVariant
        isLiquid && isLightTone -> Color.Black.copy(alpha = 0.08f)
        isLiquid -> Color.White.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val primaryAccent = when {
        isLiquid && isLightTone -> Color(0xFF0284C7)
        isLiquid -> Color(0xFF38BDF8)
        else -> colorful.primary
    }
    val textColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    var titleText by remember(initialTitle, activeDocumentName) {
        mutableStateOf(
            if (initialTitle.isNotBlank()) initialTitle else activeDocumentName
        )
    }
    var authorText by remember(initialAuthor) { mutableStateOf(initialAuthor) }
    var subjectText by remember(initialSubject) { mutableStateOf(initialSubject) }
    var keywordsText by remember(initialKeywords) { mutableStateOf(initialKeywords) }
    var sanitizeMetadata by remember(initialSanitizeMetadata) { mutableStateOf(initialSanitizeMetadata) }
    var saveAsDefaults by remember(isGlobalDefaultsMode) { mutableStateOf(isGlobalDefaultsMode) }

    val parsedKeywords = remember(keywordsText) {
        keywordsText.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
    }

    fun updateKeywordList(updatedList: List<String>) {
        keywordsText = updatedList.joinToString(", ")
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    FullScreenStudioDialog(
        onDismissRequest = onDismiss
    ) { dismissAnimated ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (!isLiquid && !isPureWhite) {
                ExpressiveHeaderBackdrop(modifier = Modifier.fillMaxSize())
            }

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Unified Floating Studio Header
            FullScreenStudioTopBar(
                title = com.example.util.tr("PDF Metadata Settings"),
                subtitle = com.example.util.tr(
                    if (isGlobalDefaultsMode) {
                        "Global defaults for generated PDF documents"
                    } else {
                        "Embedded into exported PDF document properties"
                    }
                ),
                navigationIcon = Icons.AutoMirrored.Filled.ArrowBack,
                navigationContentDescription = com.example.util.tr("Back"),
                onNavigateBack = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    dismissAnimated()
                },
                leadingBadgeIcon = Icons.Default.Description,
                leadingBadgeAccent = colorful.cyan,
                navigationTestTag = "metadata_back_button",
                actions = {
                    StudioCircleActionButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = com.example.util.tr("Reset"),
                        tint = colorful.amber,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            titleText = activeDocumentName.ifBlank { "" }
                            authorText = ""
                            subjectText = ""
                            keywordsText = ""
                            sanitizeMetadata = false
                        },
                        modifier = Modifier.testTag("metadata_reset_button")
                    )
                }
            )

            val previewCard: @Composable () -> Unit = {
                    val previewAccent by animateColorAsState(
                        targetValue = if (sanitizeMetadata) colorful.coral else primaryAccent,
                        animationSpec = ExpressiveMotion.effects,
                        label = "metadata_preview_border"
                    )
                    // 1. LIVE PDF PROPERTIES PREVIEW CARD
                    StudioGlassCard(
                        cornerRadius = 24.dp,
                        accentBorder = previewAccent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("metadata_preview_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (sanitizeMetadata) {
                                        colorful.coral.copy(alpha = 0.16f)
                                    } else {
                                        colorful.emerald.copy(alpha = 0.16f)
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (sanitizeMetadata) Icons.Default.Security else Icons.Default.Verified,
                                            contentDescription = null,
                                            tint = if (sanitizeMetadata) colorful.coral else colorful.emerald,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = com.example.util.tr(
                                            if (sanitizeMetadata) {
                                                "Privacy Sanitizer Active (Fields Stripped on Export)"
                                            } else {
                                                "PDF Document Properties Preview"
                                            }
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sanitizeMetadata) colorful.coral else textColor
                                    )
                                    Text(
                                        text = com.example.util.tr(
                                            if (sanitizeMetadata) {
                                                "All Title, Author, Keywords & Producer headers will be cleared cleanly during PDF export."
                                            } else {
                                                "Written into PDF XMP & Document Information headers"
                                            }
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.5.sp,
                                        color = subTextColor
                                    )
                                }
                            }

                            if (!sanitizeMetadata) {
                                HorizontalDivider(color = cardBorderColor)
                                MetadataPreviewRow(
                                    label = com.example.util.tr("Title"),
                                    value = titleText.trim().ifBlank { com.example.util.tr("Untitled Document") },
                                    textColor = textColor,
                                    subTextColor = subTextColor
                                )
                                MetadataPreviewRow(
                                    label = com.example.util.tr("Author"),
                                    value = authorText.trim().ifBlank { com.example.util.tr("Not specified") },
                                    textColor = textColor,
                                    subTextColor = subTextColor
                                )
                                if (subjectText.isNotBlank()) {
                                    MetadataPreviewRow(
                                        label = com.example.util.tr("Subject"),
                                        value = subjectText.trim(),
                                        textColor = textColor,
                                        subTextColor = subTextColor
                                    )
                                }
                                MetadataPreviewRow(
                                    label = com.example.util.tr("Keywords"),
                                    value = if (parsedKeywords.isEmpty()) com.example.util.tr("None") else parsedKeywords.joinToString(", "),
                                    textColor = textColor,
                                    subTextColor = subTextColor
                                )
                                MetadataPreviewRow(
                                    label = com.example.util.tr("Producer"),
                                    value = "ImposePrint PDF Engine",
                                    textColor = textColor,
                                    subTextColor = subTextColor
                                )
                            }
                        }
                    }
            }

            val inputFieldsCard: @Composable () -> Unit = {
                    // 2. DOCUMENT INFORMATION INPUT FIELDS CARD
                    StudioGlassCard(
                        cornerRadius = 24.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colorful.cyan.copy(alpha = 0.14f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = colorful.cyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = com.example.util.tr("Document Identity & Indexing"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    Text(
                                        text = com.example.util.tr("Improves PDF viewer titles, archive search, and press handoff"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.5.sp,
                                        color = subTextColor
                                    )
                                }
                            }

                            val fieldColors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textColor,
                                unfocusedTextColor = textColor,
                                focusedBorderColor = primaryAccent,
                                unfocusedBorderColor = cardBorderColor,
                                focusedLabelColor = primaryAccent,
                                unfocusedLabelColor = subTextColor
                            )

                            // Title Input
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(
                                    value = titleText,
                                    onValueChange = { titleText = it.take(120) },
                                    label = { Text(com.example.util.tr("Document Title")) },
                                    placeholder = { Text(com.example.util.tr("e.g. Q4 Product Catalog 2026")) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Title, contentDescription = null, tint = colorful.cyan)
                                    },
                                    trailingIcon = {
                                        if (titleText.isNotEmpty()) {
                                            IconButton(onClick = { titleText = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = com.example.util.tr("Clear title"), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    enabled = !sanitizeMetadata,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("metadata_title_input")
                                )

                                if (activeDocumentName.isNotBlank() && titleText.trim() != activeDocumentName.trim()) {
                                    AssistChip(
                                        onClick = { titleText = activeDocumentName },
                                        enabled = !sanitizeMetadata,
                                        leadingIcon = {
                                            Icon(Icons.Default.Sync, contentDescription = null, tint = colorful.cyan, modifier = Modifier.size(16.dp))
                                        },
                                        label = {
                                            Text(
                                                text = "${com.example.util.tr("Sync with filename")} \"$activeDocumentName\"",
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }

                            // Author Input
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(
                                    value = authorText,
                                    onValueChange = { authorText = it.take(120) },
                                    label = { Text(com.example.util.tr("Author / Creator Name")) },
                                    placeholder = { Text(com.example.util.tr("e.g. Alex Mercer • Editorial Press")) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = colorful.emerald)
                                    },
                                    trailingIcon = {
                                        if (authorText.isNotEmpty()) {
                                            IconButton(onClick = { authorText = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = com.example.util.tr("Clear author"), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    enabled = !sanitizeMetadata,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("metadata_author_input")
                                )

                                if (defaultAuthor.isNotBlank() && authorText != defaultAuthor) {
                                    AssistChip(
                                        onClick = { authorText = defaultAuthor },
                                        enabled = !sanitizeMetadata,
                                        leadingIcon = {
                                            Icon(Icons.Default.Badge, contentDescription = null, tint = colorful.emerald, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text("${com.example.util.tr("Fill saved default author")}: $defaultAuthor", fontSize = 11.5.sp) }
                                    )
                                }
                            }

                            // Subject Input
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(
                                    value = subjectText,
                                    onValueChange = { subjectText = it.take(160) },
                                    label = { Text(com.example.util.tr("Subject / Description (Optional)")) },
                                    placeholder = { Text(com.example.util.tr("e.g. Print-ready imposed edition")) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Subject, contentDescription = null, tint = colorful.violet)
                                    },
                                    singleLine = true,
                                    enabled = !sanitizeMetadata,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("metadata_subject_input")
                                )

                                if (defaultSubject.isNotBlank() && subjectText != defaultSubject) {
                                    AssistChip(
                                        onClick = { subjectText = defaultSubject },
                                        enabled = !sanitizeMetadata,
                                        leadingIcon = {
                                            Icon(Icons.Default.Subject, contentDescription = null, tint = colorful.violet, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(com.example.util.tr("Fill saved subject"), fontSize = 11.5.sp) }
                                    )
                                }
                            }

                            // Keywords Input & Live Removable Chips
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = keywordsText,
                                    onValueChange = { keywordsText = it.take(240) },
                                    label = { Text(com.example.util.tr("Keywords (Comma-separated)")) },
                                    placeholder = { Text(com.example.util.tr("e.g. Booklet, Print-Ready, Archive")) },
                                    supportingText = {
                                        Text(
                                            text = com.example.util.tr("Separate tags with commas or tap quick presets below"),
                                            fontSize = 11.sp,
                                            color = subTextColor
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.Tag, contentDescription = null, tint = colorful.amber)
                                    },
                                    trailingIcon = {
                                        if (keywordsText.isNotEmpty()) {
                                            IconButton(onClick = { keywordsText = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = com.example.util.tr("Clear keywords"), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    },
                                    maxLines = 3,
                                    enabled = !sanitizeMetadata,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("metadata_keywords_input")
                                )

                                if (defaultKeywords.isNotBlank() && keywordsText != defaultKeywords) {
                                    AssistChip(
                                        onClick = { keywordsText = defaultKeywords },
                                        enabled = !sanitizeMetadata,
                                        leadingIcon = {
                                            Icon(Icons.Default.Tag, contentDescription = null, tint = colorful.amber, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(com.example.util.tr("Apply saved default keywords"), fontSize = 11.5.sp) }
                                    )
                                }

                                AnimatedVisibility(visible = parsedKeywords.isNotEmpty() && !sanitizeMetadata) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "${com.example.util.tr("Active Keyword Tags")} (${parsedKeywords.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryAccent
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            parsedKeywords.forEach { tag ->
                                                InputChip(
                                                    selected = true,
                                                    onClick = {
                                                        updateKeywordList(parsedKeywords.filterNot { it.equals(tag, ignoreCase = true) })
                                                    },
                                                    label = { Text(com.example.util.tr(tag), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                                                    trailingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "${com.example.util.tr("Remove")} $tag",
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = com.example.util.tr("Quick Prepress Tags"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = subTextColor
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    QUICK_PREPRESS_KEYWORDS.forEach { preset ->
                                        val isPresent = parsedKeywords.any { it.equals(preset, ignoreCase = true) }
                                        FilterChip(
                                            selected = isPresent,
                                            enabled = !sanitizeMetadata,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val updated = if (isPresent) {
                                                    parsedKeywords.filterNot { it.equals(preset, ignoreCase = true) }
                                                } else {
                                                    parsedKeywords + preset
                                                }
                                                updateKeywordList(updated)
                                            },
                                            colors = com.example.ui.theme.themedFilterChipColors(colorful.amber),
                                            border = com.example.ui.theme.themedFilterChipBorder(isPresent, colorful.amber),
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (isPresent) Icons.Default.Check else Icons.Default.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            },
                                            label = { Text(com.example.util.tr(preset), fontSize = 11.5.sp, fontWeight = FontWeight.Medium) }
                                        )
                                    }
                                }
                            }
                        }
                    }
            }

            val sanitizerCard: @Composable () -> Unit = {
                    // 3. PRIVACY SANITIZER & STUDIO DEFAULTS CARD
                    StudioGlassCard(
                        cornerRadius = 24.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        sanitizeMetadata = !sanitizeMetadata
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = if (sanitizeMetadata) colorful.coral else primaryAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = com.example.util.tr("Sanitize / Strip Metadata on Export"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textColor
                                        )
                                        Text(
                                            text = com.example.util.tr("Removes Title, Author, Keywords, Subject & Creator before sharing/saving"),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = subTextColor
                                        )
                                    }
                                }
                                Switch(
                                    checked = sanitizeMetadata,
                                    onCheckedChange = { sanitizeMetadata = it },
                                    modifier = Modifier.testTag("metadata_sanitize_switch")
                                )
                            }

                            if (!isGlobalDefaultsMode) {
                                HorizontalDivider(color = cardBorderColor)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            saveAsDefaults = !saveAsDefaults
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 10.dp)
                                    ) {
                                        Text(
                                            text = com.example.util.tr("Also Save as App Defaults"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textColor
                                        )
                                        Text(
                                            text = com.example.util.tr("Auto-fill Author, Subject & Keywords on future new PDFs"),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = subTextColor
                                        )
                                    }
                                    Switch(
                                        checked = saveAsDefaults,
                                        onCheckedChange = { saveAsDefaults = it },
                                        modifier = Modifier.testTag("metadata_save_defaults_switch")
                                    )
                                }
                            }
                        }
                    }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.TopCenter
            ) {
                val isLandscapeSplit = maxWidth > maxHeight && maxWidth >= 560.dp

                if (isLandscapeSplit) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.92f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveStaggeredReveal(delayMillis = 0) { previewCard() }
                            ExpressiveStaggeredReveal(delayMillis = 65) { sanitizerCard() }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1.22f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveStaggeredReveal(delayMillis = 45) { inputFieldsCard() }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExpressiveStaggeredReveal(delayMillis = 0) { previewCard() }
                        ExpressiveStaggeredReveal(delayMillis = 55) { inputFieldsCard() }
                        ExpressiveStaggeredReveal(delayMillis = 110) { sanitizerCard() }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }

            // Floating Rounded Studio Bottom Action Dock
            val bottomFontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
            val stackBottomActions = bottomFontScale >= 1.35f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = navBarBottom + 10.dp),
                contentAlignment = Alignment.Center
            ) {
                StudioGlassCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.widthIn(max = 680.dp)
                ) {
                    val cancelBtn: @Composable (Modifier) -> Unit = { btnMod ->
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dismissAnimated()
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(textColor),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(cardBorderColor),
                            modifier = btnMod
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("metadata_cancel_button")
                        ) {
                            Text(
                                text = com.example.util.tr("Cancel"),
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    val saveBtn: @Composable (Modifier) -> Unit = { btnMod ->
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSaveMetadata(
                                    titleText.trim(),
                                    authorText.trim(),
                                    parsedKeywords.joinToString(", "),
                                    subjectText.trim(),
                                    sanitizeMetadata,
                                    saveAsDefaults || isGlobalDefaultsMode
                                )
                                dismissAnimated()
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = com.example.ui.theme.themedButtonColors(primaryAccent),
                            border = com.example.ui.theme.themedButtonBorder(primaryAccent),
                            modifier = btnMod
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("metadata_save_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = com.example.util.tr("Save Metadata"),
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (stackBottomActions) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            saveBtn(Modifier.fillMaxWidth())
                            cancelBtn(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            cancelBtn(Modifier.weight(1f))
                            saveBtn(Modifier.weight(1.5f))
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun MetadataPreviewRow(
    label: String,
    value: String,
    textColor: Color,
    subTextColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = subTextColor,
            modifier = Modifier.width(72.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
