package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.util.tr

enum class GlossaryCategory(val label: String, val icon: ImageVector) {
    ALL("All Concepts", Icons.AutoMirrored.Filled.HelpOutline),
    IMPOSITION("Imposition & Binding", Icons.AutoMirrored.Filled.MenuBook),
    PREPRESS("Bleed & Crop Marks", Icons.Default.ContentCut),
    CALCULATIONS("Creep & Signatures", Icons.Default.Straighten),
    PAPER_DUPLEX("Paper & Duplex", Icons.Default.Layers)
}

data class GlossaryItem(
    val id: String,
    val title: String,
    val category: GlossaryCategory,
    val shortDefinition: String,
    val detailedExplanation: String,
    val formulaOrRule: String? = null,
    val icon: ImageVector
)

val PREPRESS_GLOSSARY_ITEMS = listOf(
    GlossaryItem(
        id = "saddle_stitch",
        title = "Saddle Stitch Booklet",
        category = GlossaryCategory.IMPOSITION,
        shortDefinition = "Pages folded in half and stapled along the center spine crease.",
        detailedExplanation = "In a saddle stitch imposition, sheets are nested inside one another. A 16-page booklet has Sheet 1 containing Pages 16 & 1 on the front, and 2 & 15 on the back. The total page count must always be a multiple of 4 (add blank pages if necessary).",
        formulaOrRule = "Rule: Total Pages = Multiple of 4 (e.g., 4, 8, 12, 16, 20...)",
        icon = Icons.AutoMirrored.Filled.MenuBook
    ),
    GlossaryItem(
        id = "creep",
        title = "Creep & Creep Compensation",
        category = GlossaryCategory.CALCULATIONS,
        shortDefinition = "The outward push of inner pages caused by paper thickness when folding.",
        detailedExplanation = "As folded sheets nest inside each other, the inner pages extend past the outer pages. When trimmed, the inner pages have narrower outer margins unless Creep Compensation is applied by shifting inner page content slightly inward toward the spine.",
        formulaOrRule = "Formula: Total Creep = (Total Sheets / 4) × Paper Caliper Thickness (mm)",
        icon = Icons.Default.Straighten
    ),
    GlossaryItem(
        id = "bleed",
        title = "Bleed Allowance & Trim Box",
        category = GlossaryCategory.PREPRESS,
        shortDefinition = "Artwork extending beyond the final trim cut line to prevent white edges.",
        detailedExplanation = "Commercial guillotine cutters can have slight tolerances (±0.5mm to 1mm). Bleed ensures that backgrounds, colors, and photos extend 3mm (or 0.125 inches) beyond the cut line so no unintended white slivers appear on finished edges.",
        formulaOrRule = "Standard: 3.0 mm (0.125 in) on all trimmed outer edges",
        icon = Icons.Default.ContentCut
    ),
    GlossaryItem(
        id = "crop_marks",
        title = "Crop / Cut Marks & Registration",
        category = GlossaryCategory.PREPRESS,
        shortDefinition = "Hairline guides outside the trim area showing operators where to slice.",
        detailedExplanation = "Crop marks are thin 0.25pt lines placed at sheet corners and gutters to guide manual or automated stack cutters. They are placed outside the bleed area so they are trimmed away during final finishing.",
        formulaOrRule = "Standard Offset: 3mm outside trim box • Length: 5mm",
        icon = Icons.Default.ContentCut
    ),
    GlossaryItem(
        id = "step_and_repeat",
        title = "Step & Repeat (N-Up Grid)",
        category = GlossaryCategory.IMPOSITION,
        shortDefinition = "Repeating identical or sequenced single-cut items across a parent sheet.",
        detailedExplanation = "Used for business cards, postcards, stickers, and tags. 8 or 10 cards are arranged on an A4/Letter sheet. Cut lines between items allow fast guillotine cuts to yield individual pieces with zero waste.",
        formulaOrRule = "Best for: Business Cards (10-Up on A4/Letter), Postcards (4-Up)",
        icon = Icons.Default.GridView
    ),
    GlossaryItem(
        id = "duplex_tumble",
        title = "Duplex Tumble / Flip Edge",
        category = GlossaryCategory.PAPER_DUPLEX,
        shortDefinition = "Whether duplex printing flips on the Long Edge or Short Edge.",
        detailedExplanation = "Standard portrait books and saddle-stitch booklets flip on the 'Long Edge'. Landscape flip-calendars or tent cards flip on the 'Short Edge' (also called 'Tumble' or Head-to-Toe). Selecting the correct flip edge prevents upside-down back pages.",
        formulaOrRule = "Standard Booklets: Long Edge Flip • Landscape Notepads: Short Edge Flip",
        icon = Icons.Default.Flip
    ),
    GlossaryItem(
        id = "gutter",
        title = "Gutter & Spine Gap",
        category = GlossaryCategory.PREPRESS,
        shortDefinition = "The blank spacing between adjacent page cells on an imposed sheet.",
        detailedExplanation = "Gutters provide cutting clearance between pages or accommodate spine binding margins for spiral coils, wire-o, or glue tape so text doesn't disappear into the book spine crease.",
        formulaOrRule = "Typical Saddle Stitch Gutter: 0mm (fold on center line) • Wire-O: 10-15mm",
        icon = Icons.Default.Straighten
    ),
    GlossaryItem(
        id = "grain_direction",
        title = "Paper Grain Direction",
        category = GlossaryCategory.PAPER_DUPLEX,
        shortDefinition = "The alignment of paper fibers from manufacturing.",
        detailedExplanation = "Books should always fold parallel to the paper grain (Grain Long for portrait books). Folding against the grain causes cracked spines, rough edges, and pages that refuse to lie flat when open.",
        formulaOrRule = "Rule: Fold lines MUST run parallel to the grain for smooth lay-flat opening.",
        icon = Icons.Default.Layers
    )
)

/**
 * Accessible Prepress Glossary & Quick Guide Studio.
 * High-contrast, scalable text, search filter, and category pills inside the unified Studio shell.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrepressGlossaryDialog(
    initialCategory: GlossaryCategory = GlossaryCategory.ALL,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedItemId by remember { mutableStateOf<String?>(null) }
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val filteredItems = remember(selectedCategory, searchQuery) {
        PREPRESS_GLOSSARY_ITEMS.filter { item ->
            val matchesCategory = selectedCategory == GlossaryCategory.ALL || item.category == selectedCategory
            val matchesQuery = searchQuery.isBlank() ||
                    item.title.contains(searchQuery, ignoreCase = true) ||
                    item.shortDefinition.contains(searchQuery, ignoreCase = true) ||
                    item.detailedExplanation.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }

    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current

    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    FullScreenStudioDialog(
        onDismissRequest = onDismiss
    ) { dismissAnimated ->
        Column(modifier = Modifier.fillMaxSize()) {
            // Unified Floating Studio Header
            FullScreenStudioTopBar(
                title = tr("Prepress Handbook & Glossary"),
                subtitle = tr("Accessible Guide to Imposition, Bleed & Binding"),
                navigationIcon = Icons.Default.Close,
                navigationContentDescription = tr("Close Handbook"),
                onNavigateBack = dismissAnimated,
                leadingBadgeIcon = Icons.AutoMirrored.Filled.HelpOutline,
                leadingBadgeAccent = colorful.amber,
                navigationTestTag = "glossary_close_button"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(modifier = Modifier.height(6.dp))

                    // Unified Search Field
                    val fieldBg = com.example.ui.theme.themedSettingsSubCardColor()
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                tr("Search prepress concepts (e.g. Creep, Bleed, Saddle)..."),
                                fontSize = 13.sp,
                                color = subColor
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = if (isLiquid && !isLightTone) Color.White else colorful.cyan,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = tr("Clear search"),
                                        tint = colorful.coral,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = titleColor,
                            unfocusedTextColor = titleColor,
                            focusedContainerColor = fieldBg,
                            unfocusedContainerColor = fieldBg,
                            focusedBorderColor = colorful.cyan,
                            unfocusedBorderColor = dividerColor,
                            cursorColor = colorful.cyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Category Filter Chips (Horizontally scrollable for large text scalability)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlossaryCategory.entries.forEach { cat ->
                            val isSelected = selectedCategory == cat
                            val catAccent = when (cat) {
                                GlossaryCategory.IMPOSITION -> colorful.cyan
                                GlossaryCategory.PREPRESS -> colorful.amber
                                GlossaryCategory.CALCULATIONS -> colorful.emerald
                                GlossaryCategory.PAPER_DUPLEX -> colorful.violet
                                GlossaryCategory.ALL -> colorful.primary
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedCategory = cat
                                },
                                label = {
                                    Text(
                                        text = tr(cat.label),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        cat.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) catAccent else subColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                colors = themedFilterChipColors(accent = catAccent),
                                border = themedFilterChipBorder(isSelected, accent = catAccent),
                                modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Glossary Items List
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(top = 2.dp, bottom = navBarInset + 20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (filteredItems.isEmpty()) {
                            item {
                                StudioGlassCard(cornerRadius = 22.dp) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = tr("No matching prepress concepts found."),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = subColor
                                        )
                                    }
                                }
                            }
                        } else {
                            items(filteredItems, key = { it.id }) { item ->
                                val isExpanded = expandedItemId == item.id
                                val catAccent = when (item.category) {
                                    GlossaryCategory.IMPOSITION -> colorful.cyan
                                    GlossaryCategory.PREPRESS -> colorful.amber
                                    GlossaryCategory.CALCULATIONS -> colorful.emerald
                                    GlossaryCategory.PAPER_DUPLEX -> colorful.violet
                                    GlossaryCategory.ALL -> colorful.primary
                                }
                                val chevronRotation by animateFloatAsState(
                                    targetValue = if (isExpanded) 180f else 0f,
                                    animationSpec = ExpressiveMotion.fastSpatial,
                                    label = "glossary_chevron_${item.id}"
                                )

                                StudioGlassCard(
                                    cornerRadius = 22.dp,
                                    accentBorder = if (isExpanded) catAccent else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            expandedItemId = if (isExpanded) null else item.id
                                        }
                                        .animateContentSize(spring())
                                        .testTag("glossary_card_${item.id}")
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(13.dp),
                                                    color = catAccent.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.15f),
                                                    border = BorderStroke(1.dp, catAccent.copy(alpha = 0.50f)),
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = item.icon,
                                                            contentDescription = null,
                                                            tint = if (isLiquid && !isLightTone) Color.White else catAccent,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }

                                                Column {
                                                    Text(
                                                        text = tr(item.title),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = titleColor
                                                    )
                                                    Text(
                                                        text = tr(item.category.label),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = catAccent,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }

                                            Icon(
                                                imageVector = Icons.Default.ExpandMore,
                                                contentDescription = tr(if (isExpanded) "Collapse details" else "Expand details"),
                                                tint = subColor,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .graphicsLayer { rotationZ = chevronRotation }
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Text(
                                            text = tr(item.shortDefinition),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = subColor,
                                            lineHeight = 20.sp
                                        )

                                        AnimatedVisibility(visible = isExpanded) {
                                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                                HorizontalDivider(
                                                    color = dividerColor,
                                                    modifier = Modifier.padding(vertical = 8.dp)
                                                )

                                                Text(
                                                    text = tr(item.detailedExplanation),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = titleColor,
                                                    lineHeight = 19.sp
                                                )

                                                item.formulaOrRule?.let { formula ->
                                                    Spacer(modifier = Modifier.height(10.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = catAccent.copy(alpha = if (isLiquid && !isLightTone) 0.22f else 0.12f),
                                                        border = BorderStroke(1.dp, catAccent.copy(alpha = 0.50f)),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.AutoAwesome,
                                                                contentDescription = null,
                                                                tint = if (isLiquid && !isLightTone) Color.White else catAccent,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Text(
                                                                text = tr(formula),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = titleColor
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
        }
    }
}
