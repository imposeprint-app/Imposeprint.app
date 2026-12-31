package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import coil3.compose.AsyncImage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import com.example.model.SheetConfig
import com.example.model.UserPreferences
import com.example.model.HomeBarItem
import com.example.ui.theme.SafePredictiveBackHandler
import com.example.ui.components.CompactSignatureWeave
import com.example.ui.components.DraftPreferencesDialog
import com.example.ui.components.PrepressGlossaryDialog
import com.example.ui.components.GlossaryCategory
import com.example.ui.components.HomePrinterCommandBar
import com.example.ui.components.PrintStationDialog
import com.example.ui.components.PrinterScannerDialog
import com.example.ui.components.ScanSourceChooserDialog
import com.example.ui.components.HomeBarCustomizerDialog
import com.example.ui.components.EmptyCollectionBadgeGraphic
import com.example.ui.components.ExpressiveHeaderBackdrop
import com.example.ui.components.ExpressiveGlassHeader
import com.example.ui.components.PageWeaverIcons
import com.example.ui.components.StudioLaunchCard
import com.example.ui.components.StudioOverviewStrip
import com.example.ui.components.ExpressiveFloatingBottomBar
import com.example.ui.components.ExpressiveLandscapeNavigationRail
import com.example.util.SheetExportFilter
import com.example.util.WifiPromptPurpose
import com.example.util.WifiRequiredPromptDialog
import com.example.util.WifiTurnOnHelper
import com.example.model.ImpositionOrder
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DraftItem
import com.example.model.RecentItem
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import com.example.ui.theme.StudioDropdownMenu
import com.example.ui.theme.StudioDropdownMenuItem
import com.example.ui.theme.studioMenuItemColors
import com.example.ui.theme.LocalIsCustomTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.ExpressiveMorphButton
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveStaggeredReveal
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.theme.LocalBackdropHazeState
import com.example.ui.theme.LocalBackgroundHazeState
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedDialogContainerColor
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.ui.theme.themedFloatingGlassTintColor
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.RecentsDraftsManager
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RecentItemCard(
    item: RecentItem,
    onOpen: () -> Unit,
    onEdit: () -> Unit = {},
    onShare: () -> Unit,
    onPrint: (() -> Unit)? = null,
    onRename: () -> Unit,
    onRemove: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    var showMenu by remember { mutableStateOf(false) }

    val formattedDate = remember(item.timestamp) {
        SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    }

    val cardInteraction = remember { MutableInteractionSource() }
    val isPressed by cardInteraction.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 16.dp else 20.dp,
        animationSpec = ExpressiveMotion.fastSpatialDp,
        label = "recent_card_corner"
    )
    val scaleValue by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1.0f,
        animationSpec = ExpressiveMotion.bouncyScale,
        label = "recent_card_scale"
    )

    val isLightTone = com.example.ui.theme.LocalIsLightCanvasTone.current
    val isM3BlurActive = com.example.ui.theme.LocalMaterialBlurEnabled.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isPressed)
    val recentCardBackdrop = when {
        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
    }
    val recentCardBorder = when {
        isM3BlurActive -> BorderStroke(1.dp, specularRim)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scaleValue)
            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius))
            .combinedClickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpen()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showMenu = true
                }
            )
            .testTag("recent_item_${item.id}")
    ) {
        // LAYER 0: Frosted Glass / Backing plate (Middle UI translucent layer driven by live sliders)
        Box(
            modifier = Modifier
                .matchParentSize()
                .zIndex(0f)
                .then(
                    if (isM3BlurActive) {
                        Modifier.android16BackdropBlur(
                            cornerRadius = cornerRadius,
                            useBackgroundOnly = true,
                            isButton = false
                        )
                    } else Modifier
                )
                .background(recentCardBackdrop, dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius))
                .border(border = recentCardBorder, shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius))
        )

        // LAYER 1: Foreground Content
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // PDF Document Icon Thumbnail
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isPureWhite) colorful.rose.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = if (isPureWhite) colorful.rose else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Info column
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = com.example.util.tr(item.divisionMethod),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "• ${item.pageCount} ${com.example.util.tr("pages")} (${item.sheetCount} ${com.example.util.tr("sheets")})",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$formattedDate • ${item.fileSizeFormatted}",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Contextual Menu (Essentials only)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = com.example.util.tr("Options"),
                            tint = colorful.sky
                        )
                    }

                    StudioDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        StudioDropdownMenuItem(
                            text = { Text(com.example.util.tr("Edit in Studio")) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = colorful.cyan) },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        StudioDropdownMenuItem(
                            text = { Text(com.example.util.tr("Open Document (PDF, Docs, PPT)")) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = colorful.sky) },
                            onClick = {
                                showMenu = false
                                onOpen()
                            }
                        )
                        if (onPrint != null) {
                            StudioDropdownMenuItem(
                                text = { Text(com.example.util.tr("Direct Print")) },
                                leadingIcon = { Icon(Icons.Default.Print, contentDescription = null, tint = colorful.emerald) },
                                onClick = {
                                    showMenu = false
                                    onPrint()
                                }
                            )
                        }
                        StudioDropdownMenuItem(
                            text = { Text(com.example.util.tr("Share")) },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = colorful.violet) },
                            onClick = {
                                showMenu = false
                                onShare()
                            }
                        )
                        StudioDropdownMenuItem(
                            text = { Text(com.example.util.tr("Rename")) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = colorful.amber) },
                            onClick = {
                                showMenu = false
                                onRename()
                            }
                        )
                        StudioDropdownMenuItem(
                            text = { Text(com.example.util.tr("Remove from Recents"), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onRemove()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DraftItemCard(
    draft: DraftItem,
    thumbFile: File?,
    onResume: () -> Unit,
    onRename: () -> Unit,
    onPrint: (() -> Unit)? = null,
    onDelete: () -> Unit,
    onEditPreferences: () -> Unit,
    onApplyDefaults: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    var showMenu by remember { mutableStateOf(false) }

    val formattedDate = remember(draft.lastModified) {
        SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(draft.lastModified))
    }

    val cardInteraction = remember { MutableInteractionSource() }
    val isPressed by cardInteraction.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 16.dp else 20.dp,
        animationSpec = ExpressiveMotion.fastSpatialDp,
        label = "draft_card_corner"
    )
    val scaleValue by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1.0f,
        animationSpec = ExpressiveMotion.bouncyScale,
        label = "draft_card_scale"
    )

    val isLightTone = com.example.ui.theme.LocalIsLightCanvasTone.current
    val isM3BlurActive = com.example.ui.theme.LocalMaterialBlurEnabled.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = isPressed)
    val draftCardBackdrop = when {
        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
    }
    val draftCardBorder = when {
        isM3BlurActive -> BorderStroke(1.dp, specularRim)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scaleValue)
            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius))
            .combinedClickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onResume()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showMenu = true
                }
            )
            .testTag("draft_item_${draft.id}")
    ) {
        // LAYER 0: Frosted Glass / Backing plate (Middle UI translucent layer driven by live sliders)
        Box(
            modifier = Modifier
                .matchParentSize()
                .zIndex(0f)
                .then(
                    if (isM3BlurActive) {
                        Modifier.android16BackdropBlur(
                            cornerRadius = cornerRadius,
                            useBackgroundOnly = true,
                            isButton = false
                        )
                    } else Modifier
                )
                .background(draftCardBackdrop, dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius))
                .border(border = draftCardBorder, shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(cornerRadius))
        )

        // LAYER 1: Foreground Content
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Thumbnail preview or fallback icon
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isPureWhite) colorful.indigo.copy(alpha = 0.12f) else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                if (thumbFile != null && thumbFile.exists()) {
                    AsyncImage(
                        model = thumbFile,
                        contentDescription = com.example.util.tr("Draft thumbnail"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = if (isPureWhite) colorful.indigo else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Info Column
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = draft.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = com.example.util.tr(draft.divisionMethod),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "• ${draft.pageCount} ${com.example.util.tr("pages")}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${com.example.util.tr("Modified")} $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Contextual Menu (Essentials only)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Options menu
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = com.example.util.tr("Draft Options"),
                            tint = colorful.violet
                        )
                    }

                    StudioDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        StudioDropdownMenuItem(
                            text = { Text(com.example.util.tr("Resume Editing")) },
                            leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = colorful.emerald) },
                            onClick = {
                                showMenu = false
                                onResume()
                            }
                        )
                        if (onPrint != null) {
                            StudioDropdownMenuItem(
                                text = { Text(com.example.util.tr("Direct Print")) },
                                leadingIcon = { Icon(Icons.Default.Print, contentDescription = null, tint = colorful.sky) },
                                onClick = {
                                    showMenu = false
                                    onPrint()
                                }
                            )
                        }
                        StudioDropdownMenuItem(
                            text = { Text(com.example.util.tr("Rename Draft")) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = colorful.amber) },
                            onClick = {
                                showMenu = false
                                onRename()
                            }
                        )
                        StudioDropdownMenuItem(
                            text = { Text(com.example.util.tr("Edit Project Specifications")) },
                            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, tint = colorful.cyan) },
                            onClick = {
                                showMenu = false
                                onEditPreferences()
                            }
                        )
                        StudioDropdownMenuItem(
                            text = { Text(com.example.util.tr("Apply Global Defaults")) },
                            leadingIcon = { Icon(Icons.Default.DoneAll, contentDescription = null, tint = colorful.violet) },
                            onClick = {
                                showMenu = false
                                onApplyDefaults()
                            }
                        )
                        StudioDropdownMenuItem(
                            text = { Text(com.example.util.tr("Delete Draft"), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExpressiveCreationOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    containerColor: Color,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "create_option_scale"
    )

    val isLightTone = com.example.ui.theme.LocalIsLightCanvasTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current

    val cardBackdropColor = when {
        isPureWhite -> Color.White
        else -> themedCardContainerColor(containerColor)
    }

    val cardTitleColor = MaterialTheme.colorScheme.onSurface

    val cardSubtitleColor = MaterialTheme.colorScheme.onSurfaceVariant

    val cardBorder = when {
        isPureWhite -> BorderStroke(1.dp, iconTint.copy(alpha = 0.35f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp))
            .clickable(interactionSource = interactionSource, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .testTag("create_option_$title")
    ) {
        // LAYER 0: Frosted Glass / Backing plate (Layer-2 Button with higher blur and contrasting shade)
        Box(
            modifier = Modifier
                .matchParentSize()
                .zIndex(0f)
                .background(cardBackdropColor, dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp))
                .border(
                    border = cardBorder,
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp)
                )
        )

        // LAYER 1: Foreground Content (Always 100% razor sharp, high contrast, completely untouched by shader/renderEffect)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = iconTint.copy(alpha = 0.15f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cardTitleColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cardSubtitleColor
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = iconTint.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

internal fun matchesCategoryFilter(divisionMethod: String, category: ProjectCategoryFilter): Boolean =
    when (category) {
        ProjectCategoryFilter.ALL -> true
        ProjectCategoryFilter.BOOKLETS -> divisionMethod.contains("Booklet", ignoreCase = true)
        ProjectCategoryFilter.GRID_N_UP ->
            divisionMethod.contains("2-in-1", ignoreCase = true) ||
                divisionMethod.contains("4-in-1", ignoreCase = true) ||
                divisionMethod.contains("6-in-1", ignoreCase = true) ||
                divisionMethod.contains("8-in-1", ignoreCase = true) ||
                divisionMethod.contains("9-in-1", ignoreCase = true) ||
                divisionMethod.contains("16-in-1", ignoreCase = true) ||
                divisionMethod.contains("Custom", ignoreCase = true) ||
                divisionMethod.contains("Grid", ignoreCase = true)
        ProjectCategoryFilter.CARDS ->
            divisionMethod.contains("Repeat", ignoreCase = true) ||
                divisionMethod.contains("Card", ignoreCase = true)
    }
