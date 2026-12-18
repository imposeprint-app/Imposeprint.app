package com.example.ui.components

import com.example.ui.theme.liquidFrostedPanel

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Commit
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LocalIsCustomTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedDialogContainerColor
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.ApkConflictReason
import com.example.util.ApkDownloadState
import com.example.util.GitCommitEntry
import com.example.util.InAppUpdaterManager
import com.example.util.UpdateChannel
import com.example.util.UpdateCheckResult
import com.example.util.tr
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Simplified In-App Software Updater Center.
 * Places the unified Download -> Verify -> Install progress bar inline right where the user taps,
 * handles Android 11+/MIUI permission and installer intents cleanly, and recovers from package conflicts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppUpdateDialog(
    currentVersion: String = InAppUpdaterManager.CURRENT_APP_VERSION,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedChannel by remember {
        mutableStateOf(InAppUpdaterManager.getSelectedChannel(context))
    }
    var autoCheckOnLaunch by remember {
        mutableStateOf(InAppUpdaterManager.isAutoCheckEnabled(context))
    }

    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var isChecking by remember { mutableStateOf(false) }
    var downloadState by remember { mutableStateOf<ApkDownloadState>(ApkDownloadState.Idle) }
    var activeDownloadJob by remember { mutableStateOf<Job?>(null) }
    var activeCheckJob by remember { mutableStateOf<Job?>(null) }
    var lastRequestedUrl by remember { mutableStateOf<String?>(null) }
    var lastRequestedTag by remember { mutableStateOf<String?>(null) }
    var lastRequestedSize by remember { mutableStateOf(0L) }

    val unknownSourcesSettingsErr = tr("Unable to open Install Unknown Apps settings on this device.")
    val uninstallSettingsErr = tr("Unable to open app uninstall settings on this device.")

    fun safeStartActivity(intent: android.content.Intent, fallbackError: String) {
        runCatching { context.startActivity(intent) }
            .onFailure {
                downloadState = ApkDownloadState.Error(fallbackError)
            }
    }

    fun checkUpdates(channel: UpdateChannel = selectedChannel) {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        activeCheckJob?.cancel()
        isChecking = true
        downloadState = ApkDownloadState.Idle
        activeCheckJob = coroutineScope.launch {
            val result = InAppUpdaterManager.checkForUpdates(
                context = context,
                currentVersion = currentVersion,
                channel = channel
            )
            if (channel == selectedChannel) {
                updateResult = result
                isChecking = false
            }
        }
    }

    fun startOneTapUpdate(downloadUrl: String, versionTag: String, apkSizeBytes: Long = 0L) {
        if (downloadState is ApkDownloadState.Downloading ||
            downloadState is ApkDownloadState.Verifying ||
            downloadState is ApkDownloadState.Installing
        ) {
            return
        }
        lastRequestedUrl = downloadUrl
        lastRequestedTag = versionTag
        lastRequestedSize = apkSizeBytes
        activeDownloadJob?.cancel()
        downloadState = ApkDownloadState.Downloading(0, 0L, apkSizeBytes)
        activeDownloadJob = coroutineScope.launch {
            InAppUpdaterManager.downloadAndInstallApk(
                context = context,
                downloadUrl = downloadUrl,
                versionTag = versionTag,
                expectedSizeBytes = apkSizeBytes,
                autoInstall = true,
                onStateChange = { state ->
                    downloadState = state
                }
            )
        }
    }

    fun triggerInstall(apkFile: java.io.File, versionTag: String) {
        if (!InAppUpdaterManager.canRequestPackageInstalls(context)) {
            downloadState = ApkDownloadState.PermissionRequired(apkFile, versionTag)
            return
        }
        downloadState = ApkDownloadState.Installing(apkFile, 97)
        val errorMsg = InAppUpdaterManager.installApkFileWithError(context, apkFile)
        downloadState = if (errorMsg == null) {
            ApkDownloadState.ReadyToInstall(apkFile, installerLaunched = true)
        } else {
            ApkDownloadState.Error(errorMsg)
        }
    }

    val latestDownloadState by rememberUpdatedState(downloadState)
    val latestTriggerInstall by rememberUpdatedState(::triggerInstall)

    // Auto-resume installation when returning from Android "Install unknown apps" Settings
    // Keyed strictly on lifecycleOwner so download progress updates never re-register the observer.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val pending = latestDownloadState
                if (pending is ApkDownloadState.PermissionRequired &&
                    InAppUpdaterManager.canRequestPackageInstalls(context)
                ) {
                    latestTriggerInstall(pending.apkFile, pending.versionTag)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activeDownloadJob?.cancel()
            activeCheckJob?.cancel()
        }
    }

    LaunchedEffect(selectedChannel) {
        checkUpdates(selectedChannel)
    }

    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val isLargeText = LocalDensity.current.fontScale >= 1.25f

    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    FullScreenStudioDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("in_app_update_dialog")
    ) { dismissAnimated ->
        Column(modifier = Modifier.fillMaxSize()) {
            // Unified Pinned Floating Studio Header
            FullScreenStudioTopBar(
                title = tr("App Updater"),
                subtitle = "${tr("Installed")}: v$currentVersion • ${tr(selectedChannel.title)}",
                navigationIcon = Icons.Default.Close,
                navigationContentDescription = tr("Close"),
                onNavigateBack = dismissAnimated,
                leadingBadgeIcon = Icons.Default.SystemUpdate,
                leadingBadgeAccent = colorful.cyan,
                navigationTestTag = "in_app_update_close_button",
                actions = {
                    StudioCircleActionButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = tr("Refresh Updates"),
                        enabled = !isChecking && downloadState !is ApkDownloadState.Downloading,
                        tint = if (isLiquid && !isLightTone) Color.White else colorful.cyan,
                        onClick = { checkUpdates(selectedChannel) }
                    )
                }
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
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = navBarBottom + 20.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Channel Selector (Nightly vs Stable — stacks vertically on large text for clean breathing room)
                    val channelTile: @Composable (UpdateChannel, Modifier) -> Unit = { channel, tileModifier ->
                        val isSelected = selectedChannel == channel
                        val chColor = if (channel == UpdateChannel.NIGHTLY) colorful.amber else colorful.emerald
                        val isM3BlurUpdate = !isLiquid && LocalMaterialBlurEnabled.current
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = when {
                                isLiquid && isSelected -> chColor.copy(alpha = if (isLightTone) 0.18f else 0.26f)
                                isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.50f else 0.12f)
                                isSelected && isPureWhite && !isM3BlurUpdate -> chColor.copy(alpha = 0.14f)
                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) chColor else if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.20f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = tileModifier
                                .defaultMinSize(minHeight = 52.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .then(
                                    if (!isSelected && (isLiquid || isM3BlurUpdate)) {
                                        Modifier.android16BackdropBlur(
                                            cornerRadius = 18.dp,
                                            useBackgroundOnly = true
                                        )
                                    } else Modifier
                                )
                                .clickable {
                                    if (selectedChannel != channel) {
                                        selectedChannel = channel
                                        InAppUpdaterManager.setSelectedChannel(context, channel)
                                    }
                                }
                                .testTag("update_channel_${channel.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (channel == UpdateChannel.NIGHTLY) Icons.Default.Bolt else Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = if (isSelected && isLiquid && !isLightTone) Color.White else chColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tr(channel.title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isLiquid && !isLightTone -> Color.White
                                        isSelected && isPureWhite -> chColor
                                        isSelected && !isLiquid -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> titleColor
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = tr("Selected"),
                                        tint = if (isLiquid && !isLightTone) Color.White else chColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isLargeText) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UpdateChannel.entries.forEach { channel ->
                                channelTile(channel, Modifier.fillMaxWidth())
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UpdateChannel.entries.forEach { channel ->
                                channelTile(channel, Modifier.weight(1f))
                            }
                        }
                    }

                    // Main Update & Progress Card
                    if (isChecking) {
                        StudioGlassCard(
                            cornerRadius = 22.dp,
                            accentBorder = colorful.cyan,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = colorful.cyan)
                                    Text(
                                        text = "${tr("Checking")} ${tr(selectedChannel.title)} ${tr("for updates…")}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = titleColor
                                    )
                                }
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    } else {
                    when (val result = updateResult) {
                        is UpdateCheckResult.UpdateAvailable -> {
                            val release = result.latestRelease
                            UpdateSummaryCard(
                                title = "${tr("Update Ready")}: ${release.tagName}",
                                subtitle = release.releaseTitle,
                                notes = release.body,
                                commits = release.recentCommits,
                                highlight = true,
                                downloadState = downloadState,
                                actionLabel = if (release.apkDownloadUrl != null) {
                                    "${tr("Download & Install")} ${release.tagName}" +
                                        if (release.apkSize > 0) " (${formatMb(release.apkSize)})" else ""
                                } else null,
                                onActionClick = {
                                    val url = release.apkDownloadUrl
                                    if (url != null) {
                                        startOneTapUpdate(url, release.tagName, release.apkSize)
                                    }
                                },
                                onRetryClick = {
                                    val url = lastRequestedUrl ?: release.apkDownloadUrl
                                    if (url != null) {
                                        startOneTapUpdate(url, lastRequestedTag ?: release.tagName, release.apkSize)
                                    }
                                },
                                onInstallClick = { apk -> triggerInstall(apk, release.tagName) },
                                onGrantPermission = {
                                    safeStartActivity(
                                        InAppUpdaterManager.createUnknownSourcesSettingsIntent(context),
                                        unknownSourcesSettingsErr
                                    )
                                },
                                onResolveConflict = { conflict ->
                                    coroutineScope.launch {
                                        val savedPath = conflict.savedDownloadLocation
                                            ?: InAppUpdaterManager.exportApkToDownloads(context, conflict.apkFile)
                                        if (savedPath != null) {
                                            downloadState = conflict.copy(savedDownloadLocation = savedPath)
                                        }
                                        safeStartActivity(
                                            InAppUpdaterManager.createUninstallCurrentAppIntent(context),
                                            uninstallSettingsErr
                                        )
                                    }
                                }
                            )
                        }
                        is UpdateCheckResult.UpToDate -> {
                            val latest = result.latestRelease
                            UpdateSummaryCard(
                                title = "${tr("Up to date")} (v$currentVersion)",
                                subtitle = latest?.let { "${tr("Latest")} ${tr(result.channel.title)}: ${it.tagName}" }
                                    ?: "${tr("No newer build available on")} ${tr(result.channel.title)}.",
                                notes = latest?.body.orEmpty(),
                                commits = latest?.recentCommits.orEmpty(),
                                highlight = false,
                                downloadState = downloadState,
                                actionLabel = if (latest?.apkDownloadUrl != null) {
                                    "${tr("Re-Download & Install")} (${latest.tagName})"
                                } else null,
                                onActionClick = {
                                    val url = latest?.apkDownloadUrl
                                    if (url != null) {
                                        startOneTapUpdate(url, latest.tagName, latest.apkSize)
                                    }
                                },
                                onRetryClick = {
                                    val url = lastRequestedUrl ?: latest?.apkDownloadUrl
                                    if (url != null && latest != null) {
                                        startOneTapUpdate(url, lastRequestedTag ?: latest.tagName, latest.apkSize)
                                    }
                                },
                                onInstallClick = { apk -> triggerInstall(apk, latest?.tagName ?: "v$currentVersion") },
                                onGrantPermission = {
                                    safeStartActivity(
                                        InAppUpdaterManager.createUnknownSourcesSettingsIntent(context),
                                        unknownSourcesSettingsErr
                                    )
                                },
                                onResolveConflict = { conflict ->
                                    coroutineScope.launch {
                                        val savedPath = conflict.savedDownloadLocation
                                            ?: InAppUpdaterManager.exportApkToDownloads(context, conflict.apkFile)
                                        if (savedPath != null) {
                                            downloadState = conflict.copy(savedDownloadLocation = savedPath)
                                        }
                                        safeStartActivity(
                                            InAppUpdaterManager.createUninstallCurrentAppIntent(context),
                                            uninstallSettingsErr
                                        )
                                    }
                                }
                            )
                        }
                        is UpdateCheckResult.NoReleasesYet -> {
                            UpdateSummaryCard(
                                title = "${tr(result.channel.title)} ${tr("Status")}",
                                subtitle = result.message,
                                notes = "",
                                commits = result.latestCommits,
                                highlight = false,
                                downloadState = downloadState,
                                actionLabel = if (result.fallbackApkUrl != null) tr("Download & Install Build APK") else null,
                                onActionClick = {
                                    val url = result.fallbackApkUrl
                                    if (url != null) {
                                        startOneTapUpdate(url, "v$currentVersion-${result.channel.id}", 0L)
                                    }
                                },
                                onRetryClick = {
                                    val url = lastRequestedUrl ?: result.fallbackApkUrl
                                    if (url != null) {
                                        startOneTapUpdate(url, lastRequestedTag ?: "v$currentVersion-${result.channel.id}", 0L)
                                    }
                                },
                                onInstallClick = { apk -> triggerInstall(apk, "v$currentVersion") },
                                onGrantPermission = {
                                    safeStartActivity(
                                        InAppUpdaterManager.createUnknownSourcesSettingsIntent(context),
                                        unknownSourcesSettingsErr
                                    )
                                },
                                onResolveConflict = { conflict ->
                                    coroutineScope.launch {
                                        val savedPath = conflict.savedDownloadLocation
                                            ?: InAppUpdaterManager.exportApkToDownloads(context, conflict.apkFile)
                                        if (savedPath != null) {
                                            downloadState = conflict.copy(savedDownloadLocation = savedPath)
                                        }
                                        safeStartActivity(
                                            InAppUpdaterManager.createUninstallCurrentAppIntent(context),
                                            uninstallSettingsErr
                                        )
                                    }
                                }
                            )
                        }
                        is UpdateCheckResult.Error -> {
                            StudioGlassCard(
                                cornerRadius = 22.dp,
                                accentBorder = MaterialTheme.colorScheme.error,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        Text(
                                            text = result.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = titleColor
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { checkUpdates(selectedChannel) },
                                        colors = themedOutlinedButtonColors(),
                                        border = themedOutlinedButtonBorder(),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 52.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, tint = colorful.cyan, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = tr("Retry Check"),
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        null -> {}
                    }
                }

                // Auto-check setting row
                StudioGlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = tr("Auto-check on startup"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )
                            Text(
                                text = "${tr("Notify when a newer build is available")} (${tr(selectedChannel.title)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = subColor
                            )
                        }
                        Switch(
                            checked = autoCheckOnLaunch,
                            onCheckedChange = {
                                autoCheckOnLaunch = it
                                InAppUpdaterManager.setAutoCheckEnabled(context, it)
                            },
                            modifier = Modifier.testTag("switch_auto_check_updates")
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun UpdateSummaryCard(
    title: String,
    subtitle: String,
    notes: String,
    commits: List<GitCommitEntry>,
    highlight: Boolean,
    downloadState: ApkDownloadState,
    actionLabel: String?,
    onActionClick: () -> Unit,
    onRetryClick: () -> Unit,
    onInstallClick: (java.io.File) -> Unit,
    onGrantPermission: () -> Unit,
    onResolveConflict: (ApkDownloadState.PackageConflict) -> Unit
) {
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val cardTitleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val cardSubColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    StudioGlassCard(
        cornerRadius = 24.dp,
        accentBorder = if (highlight) colorful.cyan else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = (if (highlight) colorful.cyan else colorful.emerald).copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.14f),
                    border = BorderStroke(1.dp, (if (highlight) colorful.cyan else colorful.emerald).copy(alpha = 0.50f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (highlight) Icons.Default.NewReleases else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (isLiquid && !isLightTone) Color.White else (if (highlight) colorful.cyan else colorful.emerald),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = cardTitleColor
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = cardSubColor,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = com.example.ui.theme.themedSettingsSubCardColor(),
                    border = com.example.ui.theme.themedSettingsBorder(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = notes.trim().take(280) + if (notes.length > 280) "…" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = cardSubColor,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (commits.isNotEmpty() && downloadState is ApkDownloadState.Idle) {
                RecentCommitsSection(commits = commits)
            }

            HorizontalDivider(color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            // Inline Download -> Verify -> Install Progress & Action Area (always visible right here)
            when (downloadState) {
                ApkDownloadState.Idle -> {
                    if (actionLabel != null) {
                        Button(
                            onClick = onActionClick,
                            colors = themedButtonColors(),
                            border = themedButtonBorder(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("download_and_install_update_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = actionLabel,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                is ApkDownloadState.Downloading -> {
                    val hasTotal = downloadState.totalBytes > 0L
                    val combinedFraction = if (hasTotal) {
                        ((downloadState.progressPercent / 100f) * 0.85f).coerceIn(0.02f, 0.85f)
                    } else null
                    PipelineProgressBlock(
                        stepTitle = tr("1/3 • Downloading APK…"),
                        detail = if (hasTotal) {
                            "${downloadState.progressPercent}% (${formatMb(downloadState.downloadedBytes)} / ${formatMb(downloadState.totalBytes)})"
                        } else {
                            "${formatMb(downloadState.downloadedBytes)} ${tr("downloaded")}"
                        },
                        progressFraction = combinedFraction
                    )
                }
                is ApkDownloadState.Verifying -> {
                    PipelineProgressBlock(
                        stepTitle = tr("2/3 • Verifying APK & Signature…"),
                        detail = "${downloadState.progressPercent}%",
                        progressFraction = 0.90f
                    )
                }
                is ApkDownloadState.Installing -> {
                    PipelineProgressBlock(
                        stepTitle = tr("3/3 • Launching System Installer…"),
                        detail = "${downloadState.progressPercent}%",
                        progressFraction = 0.97f
                    )
                }
                is ApkDownloadState.PermissionRequired -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PipelineProgressBlock(
                            stepTitle = tr("3/3 • Install Permission Needed"),
                            detail = "95%",
                            progressFraction = 0.95f
                        )
                        Text(
                            text = tr("Enable \"Allow from this source\" in Settings — installation will resume automatically when you return."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onGrantPermission,
                            colors = themedButtonColors(),
                            border = themedButtonBorder(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = tr("Allow App Installs"),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                is ApkDownloadState.PackageConflict -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                text = when (downloadState.reason) {
                                    ApkConflictReason.SIGNATURE_MISMATCH -> tr("Package Signature Conflict")
                                    ApkConflictReason.VERSION_DOWNGRADE -> tr("Older Version Conflict")
                                    ApkConflictReason.PACKAGE_ID_MISMATCH -> tr("Package ID Mismatch")
                                    ApkConflictReason.CORRUPT_ARCHIVE -> tr("Corrupt APK Package")
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = downloadState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (downloadState.installedCertPrefix != null && downloadState.incomingCertPrefix != null) {
                            Text(
                                text = "${tr("Installed key")}: ${downloadState.installedCertPrefix}…\n${tr("Release key")}: ${downloadState.incomingCertPrefix}…",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (downloadState.savedDownloadLocation != null) {
                            Text(
                                text = "${tr("Saved to")} ${downloadState.savedDownloadLocation}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (downloadState.reason == ApkConflictReason.SIGNATURE_MISMATCH ||
                            downloadState.reason == ApkConflictReason.VERSION_DOWNGRADE
                        ) {
                            Button(
                                onClick = { onResolveConflict(downloadState) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                                border = null,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = tr("Save APK & Uninstall Old Build"),
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                is ApkDownloadState.ReadyToInstall -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PipelineProgressBlock(
                            stepTitle = if (downloadState.installerLaunched) {
                                tr("3/3 • System Installer Opened")
                            } else {
                                tr("3/3 • Ready to Install")
                            },
                            detail = "100%",
                            progressFraction = 1f
                        )
                        Button(
                            onClick = { onInstallClick(downloadState.apkFile) },
                            colors = themedButtonColors(),
                            border = themedButtonBorder(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (downloadState.installerLaunched) tr("Open Installer Again") else tr("Install Update Now"),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                is ApkDownloadState.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                text = downloadState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedButton(
                            onClick = onRetryClick,
                            colors = themedOutlinedButtonColors(),
                            border = themedOutlinedButtonBorder(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = colorful.cyan, modifier = Modifier.size(18.dp))
                                Text(
                                    text = tr("Retry Download & Install"),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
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
private fun PipelineProgressBlock(
    stepTitle: String,
    detail: String,
    progressFraction: Float?
) {
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val detailColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val isLargeText = LocalDensity.current.fontScale >= 1.25f
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isLargeText) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stepTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = detailColor
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stepTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = detailColor
                )
            }
        }
        if (progressFraction != null) {
            LinearProgressIndicator(
                progress = { progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
private fun RecentCommitsSection(commits: List<GitCommitEntry>) {
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val isLargeText = LocalDensity.current.fontScale >= 1.25f
    val commitTextColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val commitAccent = if (isLiquid && !isLightTone) LocalThemeColorfulPalette.current.cyan else MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.52f else 0.09f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = when {
            isLiquid && !isLightTone -> BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            else -> null
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Commit,
                    contentDescription = null,
                    tint = commitAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = tr("Recent Commits"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = commitAccent
                )
            }
            commits.take(3).forEachIndexed { idx, commit ->
                if (isLargeText) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = commitAccent.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = commit.sha,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = commitAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = commit.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = commitTextColor,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (idx < commits.take(3).lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = commitAccent.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = commit.sha,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = commitAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = commit.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = commitTextColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

private fun formatMb(bytes: Long): String {
    return String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
}
