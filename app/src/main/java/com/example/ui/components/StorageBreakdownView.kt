package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExpressiveAlertDialog
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.util.StorageMetrics
import kotlin.math.roundToInt

/**
 * Visual breakdown UI component showing storage usage by file type
 * (Drafts, Exported PDFs, Processed Cache, Downloaded Update APKs) with full 'Clear All' functionality.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorageBreakdownView(
    metrics: StorageMetrics,
    onClearAll: () -> Unit,
    onClearCache: () -> Unit = {},
    onClearApks: () -> Unit = {},
    onOptimizeDrafts: () -> Unit = {},
    onClearRecents: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val liquidTextColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val liquidSubTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    var showClearAllConfirmDialog by remember { mutableStateOf(false) }
    var showClearRecentsConfirmDialog by remember { mutableStateOf(false) }
    var showClearApksConfirmDialog by remember { mutableStateOf(false) }

    // Color tokens for file types
    val draftsColor = colorful.violet
    val recentsColor = colorful.emerald
    val cacheColor = colorful.cyan
    val apksColor = colorful.amber

    val totalBytes = maxOf(1L, metrics.totalSizeBytes)
    val cacheFrac = (metrics.cacheSizeBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
    val recentsFrac = (metrics.recentsSizeBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
    val draftsFrac = (metrics.draftsSizeBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
    val apksFrac = (metrics.apkSizeBytes.toFloat() / totalBytes).coerceIn(0f, 1f)

    val reducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
    val speedScale = com.example.ui.theme.rememberAnimationSpeedScale()
    val barSpec = com.example.ui.theme.ExpressiveMotion.scaledSpring<Float>(0.70f, 420f, speedScale, reducedMotion)
    // Animated fractions for smooth rendering (instant when animations are disabled)
    val animatedCacheFrac by animateFloatAsState(targetValue = cacheFrac, animationSpec = barSpec, label = "cacheFrac")
    val animatedRecentsFrac by animateFloatAsState(targetValue = recentsFrac, animationSpec = barSpec, label = "recentsFrac")
    val animatedDraftsFrac by animateFloatAsState(targetValue = draftsFrac, animationSpec = barSpec, label = "draftsFrac")
    val animatedApksFrac by animateFloatAsState(targetValue = apksFrac, animationSpec = barSpec, label = "apksFrac")

    val (healthLabel, healthColor) = when {
        metrics.totalSizeBytes < 25 * 1024 * 1024L -> Pair(com.example.util.tr("Healthy • Optimized"), colorful.emerald)
        metrics.totalSizeBytes < 60 * 1024 * 1024L -> Pair(com.example.util.tr("Normal • Auto-Pruning Active"), colorful.cyan)
        else -> Pair(com.example.util.tr("High Usage • Action Recommended"), colorful.amber)
    }

    val heroCard: @Composable () -> Unit = {
        val storageLiquidPreset = com.example.ui.theme.LocalLiquidGlowPreset.current
        val storageLiquidPalette = remember(storageLiquidPreset) { com.example.ui.theme.getMeshGlowPalette(storageLiquidPreset) }
        // 1. Storage Overview Hero Card
        ExpressiveMorphSurface(
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp),
            color = com.example.ui.theme.themedCardContainerColor(
                if (isLiquid) {
                    Color.White.copy(alpha = if (isLightTone) 0.62f else 0.13f)
                } else MaterialTheme.colorScheme.surfaceContainer
            ),
            border = BorderStroke(1.dp, if (isPureWhite) MaterialTheme.colorScheme.outlineVariant else if (isLiquid) {
                Color.White.copy(alpha = if (isLightTone) 0.72f else 0.24f)
            } else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("storage_hero_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header with Storage Icon & Title
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorful.cyan.copy(alpha = 0.16f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Storage,
                                    contentDescription = com.example.util.tr("Storage"),
                                    tint = colorful.cyan,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = com.example.util.tr("Storage Usage Breakdown"),
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = liquidTextColor
                            )
                            Text(
                                text = com.example.util.tr("Total space used by app file types"),
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 12.5.sp,
                                color = liquidSubTextColor
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = healthColor.copy(alpha = if (isLiquid) 0.18f else 0.12f),
                        border = BorderStroke(1.dp, healthColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = healthLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = healthColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Total Footprint Highlight
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = com.example.util.tr("TOTAL DISK ALLOCATION"),
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        color = liquidSubTextColor
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = metrics.totalFormatted,
                            style = MaterialTheme.typography.headlineMedium,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isLiquid) storageLiquidPalette.primary else colorful.primary
                        )

                        Text(
                            text = "${(metrics.totalSizeBytes / (1024.0 * 1024.0)).roundToInt()} MB ${com.example.util.tr("active data")}",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.5.sp,
                            color = liquidSubTextColor
                        )
                    }
                }

                // Multi-Segment Proportion Bar
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (isLiquid) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (metrics.totalSizeBytes > 0) {
                            if (animatedDraftsFrac > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .weight(animatedDraftsFrac)
                                        .fillMaxHeight()
                                        .background(draftsColor)
                                )
                            }
                            if (animatedRecentsFrac > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .weight(animatedRecentsFrac)
                                        .fillMaxHeight()
                                        .background(recentsColor)
                                )
                            }
                            if (animatedCacheFrac > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .weight(animatedCacheFrac)
                                        .fillMaxHeight()
                                        .background(cacheColor)
                                )
                            }
                            if (animatedApksFrac > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .weight(animatedApksFrac)
                                        .fillMaxHeight()
                                        .background(apksColor)
                                )
                            }
                        }
                    }

                    // Wrapped Legend with percentages
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val draftsPct = if (metrics.totalSizeBytes > 0) (draftsFrac * 100).roundToInt() else 0
                        val recentsPct = if (metrics.totalSizeBytes > 0) (recentsFrac * 100).roundToInt() else 0
                        val cachePct = if (metrics.totalSizeBytes > 0) (cacheFrac * 100).roundToInt() else 0
                        val apksPct = if (metrics.totalSizeBytes > 0) (apksFrac * 100).roundToInt() else 0

                        StorageLegendItem(color = draftsColor, label = com.example.util.tr("Drafts"), size = metrics.draftsFormatted, pct = draftsPct)
                        StorageLegendItem(color = recentsColor, label = com.example.util.tr("PDFs"), size = metrics.recentsFormatted, pct = recentsPct)
                        StorageLegendItem(color = cacheColor, label = com.example.util.tr("Cache"), size = metrics.cacheFormatted, pct = cachePct)
                        StorageLegendItem(color = apksColor, label = com.example.util.tr("APKs"), size = metrics.apkFormatted, pct = apksPct)
                    }
                }
            }
        }
    }

    val draftsCard: @Composable () -> Unit = {
        FileTypeStorageCard(
            title = com.example.util.tr("Saved Draft Projects"),
            description = com.example.util.tr("Multi-page imposition archives & persistent page backups"),
            countLabel = "${metrics.draftsCount} ${com.example.util.tr("projects")}",
            sizeFormatted = metrics.draftsFormatted,
            fraction = draftsFrac,
            accentColor = draftsColor,
            icon = Icons.Default.Layers,
            actionLabel = com.example.util.tr("Compact Drafts"),
            actionIcon = Icons.Default.AutoFixHigh,
            onAction = onOptimizeDrafts,
            isLiquid = isLiquid,
            testTag = "storage_item_drafts"
        )
    }

    val recentsCard: @Composable () -> Unit = {
        FileTypeStorageCard(
            title = com.example.util.tr("Exported PDFs (Recents)"),
            description = com.example.util.tr("Ready-to-print booklet, step-and-repeat & sheet PDF copies"),
            countLabel = "${metrics.recentsCount} ${com.example.util.tr("files")}",
            sizeFormatted = metrics.recentsFormatted,
            fraction = recentsFrac,
            accentColor = recentsColor,
            icon = Icons.Default.Description,
            actionLabel = com.example.util.tr("Clear PDFs"),
            actionIcon = Icons.Default.DeleteSweep,
            actionEnabled = metrics.recentsCount > 0,
            onAction = { showClearRecentsConfirmDialog = true },
            isLiquid = isLiquid,
            testTag = "storage_item_recents"
        )
    }

    val cacheCard: @Composable () -> Unit = {
        FileTypeStorageCard(
            title = com.example.util.tr("Processed Prepress Cache"),
            description = com.example.util.tr("Intermediate print passes, OCR buffers & temporary imports"),
            countLabel = "${metrics.cacheFileCount} ${com.example.util.tr("temp files")}",
            sizeFormatted = metrics.cacheFormatted,
            fraction = cacheFrac,
            accentColor = cacheColor,
            icon = Icons.Default.CleaningServices,
            actionLabel = com.example.util.tr("Clear Cache"),
            actionIcon = Icons.Default.CleaningServices,
            actionEnabled = metrics.cacheSizeBytes > 0,
            onAction = onClearCache,
            isLiquid = isLiquid,
            testTag = "storage_item_cache"
        )
    }

    val apksCard: @Composable () -> Unit = {
        FileTypeStorageCard(
            title = com.example.util.tr("Downloaded Update APKs"),
            description = com.example.util.tr("Installer packages kept in cache (older APKs auto-delete at 3 files)"),
            countLabel = "${metrics.apkCount}/3 ${com.example.util.tr("APKs")} • ${com.example.util.tr("Auto-prune active")}",
            sizeFormatted = metrics.apkFormatted,
            fraction = apksFrac,
            accentColor = apksColor,
            icon = Icons.Default.SystemUpdate,
            actionLabel = com.example.util.tr("Clear APKs"),
            actionIcon = Icons.Default.DeleteSweep,
            actionEnabled = metrics.apkCount > 0 || metrics.apkSizeBytes > 0,
            onAction = { showClearApksConfirmDialog = true },
            isLiquid = isLiquid,
            testTag = "storage_item_apks"
        )
    }

    val clearAllCard: @Composable () -> Unit = {
        // 3. 'Clear All' Action Banner
        ExpressiveMorphSurface(
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
            color = if (isLiquid) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.18f) else MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, colorful.coral.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("storage_clear_all_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorful.coral.copy(alpha = 0.15f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = null,
                                tint = colorful.coral,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = com.example.util.tr("Clear All Storage & Cache"),
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorful.coral
                        )
                        Text(
                            text = com.example.util.tr("Purges temporary cache, update APKs, exported PDFs & saved drafts"),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.sp,
                            color = liquidSubTextColor
                        )
                    }
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showClearAllConfirmDialog = true
                    },
                    colors = com.example.ui.theme.themedButtonColors(colorful.coral),
                    border = com.example.ui.theme.themedButtonBorder(colorful.coral),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .testTag("storage_clear_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${com.example.util.tr("Clear All")} (${metrics.totalFormatted})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWidePane = maxWidth >= 560.dp

        if (isWidePane) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                // LEFT COLUMN: Overview Hero + Clear All Banner
                Column(
                    modifier = Modifier.weight(0.95f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    heroCard()
                    clearAllCard()
                }

                // RIGHT COLUMN: 2x2 Breakdown Grid
                Column(
                    modifier = Modifier.weight(1.15f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = com.example.util.tr("Storage by File Type"),
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = liquidTextColor
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1f)) { draftsCard() }
                        Box(modifier = Modifier.weight(1f)) { recentsCard() }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1f)) { cacheCard() }
                        Box(modifier = Modifier.weight(1f)) { apksCard() }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                heroCard()

                // 2. File-Type Breakdown Items
                Text(
                    text = com.example.util.tr("Storage by File Type"),
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = liquidTextColor
                )

                draftsCard()
                recentsCard()
                cacheCard()
                apksCard()
                clearAllCard()
            }
        }
    }

    // Confirmation Dialog for 'Clear All'
    if (showClearAllConfirmDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = { showClearAllConfirmDialog = false },
            icon = {
                Icon(Icons.Default.Warning, contentDescription = null, tint = colorful.coral, modifier = Modifier.size(32.dp))
            },
            title = {
                Text(com.example.util.tr("Clear All Storage?"), fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${com.example.util.tr("This will permanently purge all ImposePrint storage")} (${metrics.totalFormatted}):", fontSize = 13.sp, lineHeight = 19.sp)
                    Text("• ${com.example.util.tr("Processed Cache")}: ${metrics.cacheFormatted} (${metrics.cacheFileCount})", fontSize = 12.5.sp, lineHeight = 18.sp)
                    Text("• ${com.example.util.tr("Downloaded Update APKs")}: ${metrics.apkFormatted} (${metrics.apkCount})", fontSize = 12.5.sp, lineHeight = 18.sp)
                    Text("• ${com.example.util.tr("Exported PDFs")}: ${metrics.recentsFormatted} (${metrics.recentsCount})", fontSize = 12.5.sp, lineHeight = 18.sp)
                    Text("• ${com.example.util.tr("Saved Drafts")}: ${metrics.draftsFormatted} (${metrics.draftsCount})", fontSize = 12.5.sp, lineHeight = 18.sp)
                    Text(com.example.util.tr("This action cannot be undone. Are you sure you wish to proceed?"), fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, lineHeight = 18.sp, color = colorful.coral)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showClearAllConfirmDialog = false
                        onClearAll()
                    },
                    colors = com.example.ui.theme.themedButtonColors(colorful.coral),
                    border = com.example.ui.theme.themedButtonBorder(colorful.coral),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(com.example.util.tr("Yes, Clear Everything"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearAllConfirmDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(com.example.util.tr("Cancel"))
                }
            }
        )
    }

    // Confirmation Dialog for 'Clear Recents'
    if (showClearRecentsConfirmDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = { showClearRecentsConfirmDialog = false },
            icon = {
                Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = colorful.coral, modifier = Modifier.size(30.dp))
            },
            title = {
                Text(com.example.util.tr("Clear Exported PDFs?"), fontWeight = FontWeight.Bold)
            },
            text = {
                Text("${com.example.util.tr("Delete")} ${metrics.recentsCount} (${metrics.recentsFormatted})? ${com.example.util.tr("Your saved drafts and current workspace will not be affected.")}", lineHeight = 20.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showClearRecentsConfirmDialog = false
                        onClearRecents()
                    },
                    colors = com.example.ui.theme.themedButtonColors(colorful.coral),
                    border = com.example.ui.theme.themedButtonBorder(colorful.coral),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(com.example.util.tr("Delete PDFs"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearRecentsConfirmDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(com.example.util.tr("Cancel"))
                }
            }
        )
    }

    // Confirmation Dialog for 'Clear APKs'
    if (showClearApksConfirmDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = { showClearApksConfirmDialog = false },
            icon = {
                Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = apksColor, modifier = Modifier.size(30.dp))
            },
            title = {
                Text(com.example.util.tr("Clear Downloaded Update APKs?"), fontWeight = FontWeight.Bold)
            },
            text = {
                Text("${com.example.util.tr("Delete")} ${metrics.apkCount} (${metrics.apkFormatted})? ${com.example.util.tr("This frees installer cache without affecting installed app data.")}", lineHeight = 20.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showClearApksConfirmDialog = false
                        onClearApks()
                    },
                    colors = com.example.ui.theme.themedButtonColors(colorful.coral),
                    border = com.example.ui.theme.themedButtonBorder(colorful.coral),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(com.example.util.tr("Delete APKs"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearApksConfirmDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(com.example.util.tr("Cancel"))
                }
            }
        )
    }
}

@Composable
private fun StorageLegendItem(
    color: Color,
    label: String,
    size: String,
    pct: Int
) {
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$label: $size ($pct%)",
            style = MaterialTheme.typography.labelMedium,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (isLiquid) (if (isLightTone) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.88f)) else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FileTypeStorageCard(
    title: String,
    description: String,
    countLabel: String,
    sizeFormatted: String,
    fraction: Float,
    accentColor: Color,
    icon: ImageVector,
    actionLabel: String,
    actionIcon: ImageVector,
    onAction: () -> Unit,
    isLiquid: Boolean,
    testTag: String,
    actionEnabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val cardTextColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val cardSubTextColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    ExpressiveMorphSurface(
        shape = RoundedCornerShape(16.dp),
        color = com.example.ui.theme.themedCardContainerColor(
            if (isLiquid) {
                if (isLightTone) Color.Black.copy(alpha = 0.03f) else Color.White.copy(alpha = 0.05f)
            } else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, if (isPureWhite) MaterialTheme.colorScheme.outlineVariant else if (isLiquid) {
            if (isLightTone) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.1f)
        } else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val largeFontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.25f
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 14.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = cardTextColor
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = cardSubTextColor
                    )
                    if (largeFontScale) {
                        Row(
                            modifier = Modifier.padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sizeFormatted,
                                style = MaterialTheme.typography.titleSmall,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor
                            )
                            Text(
                                text = "• $countLabel",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.5.sp,
                                color = cardSubTextColor
                            )
                        }
                    }
                }

                if (!largeFontScale) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = sizeFormatted,
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor
                        )
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.5.sp,
                            color = cardSubTextColor
                        )
                    }
                }
            }

            // Progress bar showing fraction of total space
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accentColor,
                trackColor = if (isLiquid) (if (isLightTone) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.08f)) else MaterialTheme.colorScheme.surfaceVariant
            )

            // Quick Action Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAction()
                    },
                    enabled = actionEnabled,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    colors = com.example.ui.theme.themedOutlinedButtonColors(accentColor),
                    border = com.example.ui.theme.themedOutlinedButtonBorder(accentColor),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (actionEnabled) accentColor else cardSubTextColor.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = actionLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
