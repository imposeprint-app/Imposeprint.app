package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.util.DevicePerformanceTier
import com.example.util.PageBitmapCache
import com.example.util.PerformanceGovernor
import com.example.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Multi-Core CPU Engine & Device Storage Health card shown in Studio Settings.
 * Displays real-time CPU core count, active parallel worker threads, available RAM,
 * free disk quota, lets users pick All-Core Fast / Balanced / Lite Eco / Auto,
 * and includes a one-tap orphaned temp-file + bitmap cache sweep.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerformanceEngineCard(
    selectedTier: DevicePerformanceTier,
    onSelectTier: (DevicePerformanceTier) -> Unit,
    onCacheCleaned: () -> Unit = {},
    accentColor: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    subTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    surfaceBg: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    borderStroke: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profile by remember(selectedTier) {
        PerformanceGovernor.setActiveTier(selectedTier)
        mutableStateOf(PerformanceGovernor.currentProfile(context, forceRefresh = true))
    }
    var cleanupStatus by remember { mutableStateOf<String?>(null) }
    val cleanedPrefix = tr("Cleaned")
    val cacheCleanText = tr("Cache clean")

    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
        color = surfaceBg,
        border = BorderStroke(1.dp, borderStroke),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Multi-Core CPU & Memory Engine"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "${profile.cpuCores} ${tr("CPU cores")} • ${profile.cpuWorkerCount} ${tr("active workers")} • ${profile.availableRamMb} MB ${tr("free RAM")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = subTextColor
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DevicePerformanceTier.entries.forEach { tier ->
                    FilterChip(
                        selected = selectedTier == tier,
                        onClick = {
                            PerformanceGovernor.setActiveTier(tier)
                            profile = PerformanceGovernor.currentProfile(context, forceRefresh = true)
                            onSelectTier(tier)
                        },
                        label = {
                            Text(
                                text = tr(tier.label),
                                fontWeight = if (selectedTier == tier) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("perf_tier_${tier.name.lowercase()}")
                    )
                }
            }

            Text(
                text = tr(selectedTier.subtitle) +
                    " • ${tr("Preview")}: ${if (profile.useRgb565Previews) "RGB565 (50% RAM)" else "ARGB8888"}" +
                    " • ${tr("Cache cap")}: ${profile.recommendedDiskCacheBytes / (1024L * 1024L)} MB",
                style = MaterialTheme.typography.labelSmall,
                color = subTextColor
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = null,
                        tint = subTextColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = cleanupStatus ?: "${tr("Free storage")}: ${profile.freeStorageMb} MB",
                        style = MaterialTheme.typography.labelMedium,
                        color = subTextColor
                    )
                }

                FilledTonalButton(
                    onClick = {
                        scope.launch {
                            val freedBytes = withContext(Dispatchers.IO) {
                                PageBitmapCache.getInstance(context).clearAll()
                                PerformanceGovernor.sweepOrphanedTempCaches(
                                    context = context,
                                    protectedPaths = emptySet(),
                                    minAgeMs = 0L
                                )
                            }
                            profile = PerformanceGovernor.currentProfile(context, forceRefresh = true)
                            val freedKb = (freedBytes / 1024L).coerceAtLeast(0L)
                            cleanupStatus = if (freedKb > 0L) {
                                "$cleanedPrefix ${if (freedKb >= 1024L) "${freedKb / 1024L} MB" else "$freedKb KB"}"
                            } else {
                                cacheCleanText
                            }
                            onCacheCleaned()
                        }
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("settings_clean_temp_cache_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "  ${tr("Clean Cache")}",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
