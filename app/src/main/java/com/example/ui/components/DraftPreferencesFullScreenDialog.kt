package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DraftItem
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.SheetConfig
import com.example.model.UserPreferences
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.tr

/**
 * Full-Screen Studio for editing an individual saved draft's imposition specifications from the Home Screen.
 * Respects system bars, safe insets, Material 3 Expressive opaque surfaces, and Liquid Glass translucency.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DraftPreferencesDialog(
    draft: DraftItem,
    globalPreferences: UserPreferences,
    onSaveConfig: (String, SheetConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var config by remember(draft.config) { mutableStateOf(draft.config) }
    val colorful = LocalThemeColorfulPalette.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    FullScreenStudioDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("draft_preferences_fullscreen_dialog")
    ) { dismissAnimated ->
        Column(modifier = Modifier.fillMaxSize()) {
            FullScreenStudioTopBar(
                title = tr("Draft Layout Settings"),
                subtitle = draft.title,
                navigationIcon = Icons.Default.Close,
                navigationContentDescription = tr("Close"),
                onNavigateBack = dismissAnimated,
                leadingBadgeIcon = Icons.Default.Tune,
                leadingBadgeAccent = colorful.cyan,
                navigationTestTag = "draft_prefs_close_btn"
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
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    StudioGlassCard(cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = tr("Grid Mode"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorful.cyan
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LayoutMode.entries.forEach { mode ->
                                    val isSelected = config.layoutMode == mode
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { config = config.copy(layoutMode = mode) },
                                        colors = themedFilterChipColors(colorful.cyan),
                                        border = themedFilterChipBorder(isSelected, colorful.cyan),
                                        label = { Text(tr(mode.label), fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                    }

                    StudioGlassCard(cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = tr("Imposition Order"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorful.indigo
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ImpositionOrder.entries.forEach { order ->
                                    val isSelected = config.impositionOrder == order
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { config = config.copy(impositionOrder = order) },
                                        colors = themedFilterChipColors(colorful.indigo),
                                        border = themedFilterChipBorder(isSelected, colorful.indigo),
                                        label = { Text(tr(order.label), fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                    }

                    StudioGlassCard(cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = tr("Paper Size"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colorful.emerald
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PaperSize.entries.forEach { size ->
                                    val isSelected = config.paperSize == size
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { config = config.copy(paperSize = size) },
                                        colors = themedFilterChipColors(colorful.emerald),
                                        border = themedFilterChipBorder(isSelected, colorful.emerald),
                                        label = { Text(size.name, fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { config = globalPreferences.applyToSheetConfig(config) },
                        border = themedOutlinedButtonBorder(colorful.primary),
                        colors = themedOutlinedButtonColors(colorful.primary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("draft_prefs_sync_defaults_btn")
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Sync with Global Studio Defaults"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = navBarBottom + 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = dismissAnimated,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(tr("Cancel"))
                }
                Button(
                    onClick = {
                        onSaveConfig(draft.id, config)
                        dismissAnimated()
                    },
                    border = themedButtonBorder(colorful.primary),
                    colors = themedButtonColors(colorful.primary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("draft_prefs_save_btn")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("Save Draft Specs"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
