package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors
import com.example.util.ApkConflictReason
import com.example.util.ApkDownloadState
import com.example.util.GitCommitEntry
import com.example.util.GitHubRepositoryConfig
import com.example.util.InAppUpdaterManager
import com.example.util.UpdateChannel
import com.example.util.UpdateCheckResult
import com.example.util.tr
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * In-App Software Updater Center for ImposePrint.
 * Supports separated Stable Build (default) and Beta / Pre-release channels on
 * imposeprint-app/Imposeprint.app with inline Download -> Verify -> Install progress,
 * SHA-256 verification, and Android package/signature conflict recovery.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    var lastRequestedSha256 by remember { mutableStateOf<String?>(null) }
    var lastRequestedChannel by remember { mutableStateOf(selectedChannel) }

    val unknownSourcesSettingsErr = tr("Unable to open Install Unknown Apps settings on this device.")
    val uninstallSettingsErr = tr("Unable to open app uninstall settings on this device.")
    val browserOpenErr = tr("Unable to open release page in browser on this device.")
    val savedToLabel = tr("Saved to")
    val installManuallyLabel = tr("Install manually from Files or enable unknown app installs.")

    fun safeStartActivity(intent: android.content.Intent, fallbackError: String) {
        runCatching { context.startActivity(intent) }
            .onFailure {
                downloadState = ApkDownloadState.Error(fallbackError)
            }
    }

    fun checkUpdates(channel: UpdateChannel = selectedChannel, forceRefresh: Boolean = true) {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        activeCheckJob?.cancel()
        isChecking = true
        downloadState = ApkDownloadState.Idle
        activeCheckJob = coroutineScope.launch {
            val result = InAppUpdaterManager.checkForUpdates(
                context = context,
                currentVersion = currentVersion,
                channel = channel,
                forceRefresh = forceRefresh
            )
            if (channel == selectedChannel) {
                updateResult = result
                isChecking = false
            }
        }
    }

    fun startOneTapUpdate(
        downloadUrl: String,
        versionTag: String,
        apkSizeBytes: Long = 0L,
        expectedSha256: String? = null,
        channel: UpdateChannel = selectedChannel
    ) {
        if (downloadState is ApkDownloadState.Downloading ||
            downloadState is ApkDownloadState.Verifying ||
            downloadState is ApkDownloadState.Installing
        ) {
            return
        }
        lastRequestedUrl = downloadUrl
        lastRequestedTag = versionTag
        lastRequestedSize = apkSizeBytes
        lastRequestedSha256 = expectedSha256
        lastRequestedChannel = channel
        activeDownloadJob?.cancel()
        downloadState = ApkDownloadState.Downloading(0, 0L, apkSizeBytes)
        activeDownloadJob = coroutineScope.launch {
            InAppUpdaterManager.downloadAndInstallApk(
                context = context,
                downloadUrl = downloadUrl,
                versionTag = versionTag,
                expectedSizeBytes = apkSizeBytes,
                expectedSha256 = expectedSha256,
                channel = channel,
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
        checkUpdates(selectedChannel, forceRefresh = false)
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
                        onClick = { checkUpdates(selectedChannel, forceRefresh = true) }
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
                    // Two-card Channel Selector (Stable Build vs Beta / Pre-release)
                    val channelTile: @Composable (UpdateChannel, Modifier) -> Unit = { channel, tileModifier ->
                        val isSelected = selectedChannel == channel
                        val chColor = if (channel == UpdateChannel.BETA) colorful.amber else colorful.emerald
                        val isM3BlurUpdate = !isLiquid && LocalMaterialBlurEnabled.current
                        Surface(
                            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                            color = when {
                                isLiquid && isSelected -> chColor.copy(alpha = if (isLightTone) 0.20f else 0.28f)
                                isLiquid -> Color.White.copy(alpha = if (isLightTone) 0.50f else 0.12f)
                                isSelected && isPureWhite && !isM3BlurUpdate -> chColor.copy(alpha = 0.15f)
                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) chColor else if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.20f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = tileModifier
                                .defaultMinSize(minHeight = 64.dp)
                                .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp))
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
                                    imageVector = if (channel == UpdateChannel.BETA) Icons.Default.Bolt else Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = if (isSelected && isLiquid && !isLightTone) Color.White else chColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = tr(channel.title),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = when {
                                            isLiquid && !isLightTone -> Color.White
                                            isSelected && isPureWhite -> chColor
                                            isSelected && !isLiquid -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> titleColor
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tr(channel.subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isLiquid && !isLightTone -> Color.White.copy(alpha = 0.78f)
                                            isSelected && !isLiquid -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                                            else -> subColor
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = chColor.copy(alpha = if (isLiquid && !isLightTone) 0.34f else 0.18f),
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = tr("Selected"),
                                                tint = if (isLiquid && !isLightTone) Color.White else chColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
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
                        val checkingMessage = when (selectedChannel) {
                            UpdateChannel.STABLE -> tr("Checking Stable Build for updates...")
                            UpdateChannel.BETA -> tr("Checking Beta / Pre-release for updates...")
                        }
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
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp,
                                        color = colorful.cyan
                                    )
                                    Text(
                                        text = checkingMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = titleColor,
                                        modifier = Modifier.testTag("updater_checking_status_text")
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
                                val formattedDate = formatReleaseDate(release.publishedAt)
                                UpdateSummaryCard(
                                    title = "${tr("Update Ready")}: ${release.tagName}",
                                    subtitle = release.releaseTitle,
                                    publishedDate = formattedDate,
                                    channel = result.channel,
                                    isUnstableWarning = result.channel == UpdateChannel.BETA || release.isPrerelease,
                                    checksumVerifiedBadge = release.expectedSha256 != null,
                                    metadataWarning = release.metadataWarning,
                                    missingAssetNotice = if (!release.hasValidApkAsset) {
                                        tr("This release does not include a downloadable APK asset.")
                                    } else null,
                                    releaseHtmlUrl = release.htmlUrl,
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
                                            startOneTapUpdate(
                                                downloadUrl = url,
                                                versionTag = release.tagName,
                                                apkSizeBytes = release.apkSize,
                                                expectedSha256 = release.expectedSha256,
                                                channel = result.channel
                                            )
                                        }
                                    },
                                    onOpenReleasePage = { url ->
                                        safeStartActivity(
                                            InAppUpdaterManager.createOpenReleasePageIntent(url),
                                            browserOpenErr
                                        )
                                    },
                                    onRetryClick = {
                                        val url = lastRequestedUrl ?: release.apkDownloadUrl
                                        if (url != null) {
                                            startOneTapUpdate(
                                                downloadUrl = url,
                                                versionTag = lastRequestedTag ?: release.tagName,
                                                apkSizeBytes = if (lastRequestedSize > 0L) lastRequestedSize else release.apkSize,
                                                expectedSha256 = lastRequestedSha256 ?: release.expectedSha256,
                                                channel = lastRequestedChannel
                                            )
                                        }
                                    },
                                    onInstallClick = { apk -> triggerInstall(apk, release.tagName) },
                                    onGrantPermission = {
                                        safeStartActivity(
                                            InAppUpdaterManager.createUnknownSourcesSettingsIntent(context),
                                            unknownSourcesSettingsErr
                                        )
                                    },
                                    onSaveApkAndOpenBrowser = { apkFile ->
                                        coroutineScope.launch {
                                            val savedPath = InAppUpdaterManager.exportApkToDownloads(context, apkFile)
                                            if (savedPath != null && downloadState is ApkDownloadState.PermissionRequired) {
                                                downloadState = ApkDownloadState.Error(
                                                    "$savedToLabel $savedPath. $installManuallyLabel"
                                                )
                                            }
                                            release.htmlUrl?.let { url ->
                                                safeStartActivity(
                                                    InAppUpdaterManager.createOpenReleasePageIntent(url),
                                                    browserOpenErr
                                                )
                                            }
                                        }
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
                                val formattedDate = latest?.let { formatReleaseDate(it.publishedAt) }.orEmpty()
                                UpdateSummaryCard(
                                    title = "${tr("Up to date")} (v$currentVersion)",
                                    subtitle = latest?.let { "${tr("Latest")} ${tr(result.channel.title)}: ${it.tagName}" }
                                        ?: "${tr("No newer build available on")} ${tr(result.channel.title)}.",
                                    publishedDate = formattedDate,
                                    channel = result.channel,
                                    isUnstableWarning = result.channel == UpdateChannel.BETA || (latest?.isPrerelease == true),
                                    checksumVerifiedBadge = latest?.expectedSha256 != null,
                                    metadataWarning = latest?.metadataWarning,
                                    missingAssetNotice = if (latest != null && !latest.hasValidApkAsset) {
                                        tr("This release does not include a downloadable APK asset.")
                                    } else null,
                                    releaseHtmlUrl = latest?.htmlUrl,
                                    notes = latest?.body.orEmpty(),
                                    commits = latest?.recentCommits.orEmpty(),
                                    highlight = false,
                                    downloadState = downloadState,
                                    actionLabel = if (latest?.apkDownloadUrl != null) {
                                        "${tr("Re-Download & Install")} (${latest.tagName})" +
                                            if (latest.apkSize > 0) " (${formatMb(latest.apkSize)})" else ""
                                    } else null,
                                    onActionClick = {
                                        val url = latest?.apkDownloadUrl
                                        if (url != null) {
                                            startOneTapUpdate(
                                                downloadUrl = url,
                                                versionTag = latest.tagName,
                                                apkSizeBytes = latest.apkSize,
                                                expectedSha256 = latest.expectedSha256,
                                                channel = result.channel
                                            )
                                        }
                                    },
                                    onOpenReleasePage = { url ->
                                        safeStartActivity(
                                            InAppUpdaterManager.createOpenReleasePageIntent(url),
                                            browserOpenErr
                                        )
                                    },
                                    onRetryClick = {
                                        val url = lastRequestedUrl ?: latest?.apkDownloadUrl
                                        if (url != null && latest != null) {
                                            startOneTapUpdate(
                                                downloadUrl = url,
                                                versionTag = lastRequestedTag ?: latest.tagName,
                                                apkSizeBytes = if (lastRequestedSize > 0L) lastRequestedSize else latest.apkSize,
                                                expectedSha256 = lastRequestedSha256 ?: latest.expectedSha256,
                                                channel = lastRequestedChannel
                                            )
                                        }
                                    },
                                    onInstallClick = { apk -> triggerInstall(apk, latest?.tagName ?: "v$currentVersion") },
                                    onGrantPermission = {
                                        safeStartActivity(
                                            InAppUpdaterManager.createUnknownSourcesSettingsIntent(context),
                                            unknownSourcesSettingsErr
                                        )
                                    },
                                    onSaveApkAndOpenBrowser = { apkFile ->
                                        coroutineScope.launch {
                                            val savedPath = InAppUpdaterManager.exportApkToDownloads(context, apkFile)
                                            if (savedPath != null) {
                                                downloadState = ApkDownloadState.Error(
                                                    "$savedToLabel $savedPath. $installManuallyLabel"
                                                )
                                            }
                                        }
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
                                    publishedDate = "",
                                    channel = result.channel,
                                    isUnstableWarning = result.channel == UpdateChannel.BETA,
                                    checksumVerifiedBadge = false,
                                    metadataWarning = result.diagnostics.skippedReasonSamples.firstOrNull(),
                                    missingAssetNotice = null,
                                    releaseHtmlUrl = result.repoHtmlUrl,
                                    notes = "",
                                    commits = result.latestCommits,
                                    highlight = false,
                                    downloadState = downloadState,
                                    actionLabel = null,
                                    onActionClick = {},
                                    onOpenReleasePage = { url ->
                                        safeStartActivity(
                                            InAppUpdaterManager.createOpenReleasePageIntent(url),
                                            browserOpenErr
                                        )
                                    },
                                    onRetryClick = {},
                                    onInstallClick = {},
                                    onGrantPermission = {},
                                    onSaveApkAndOpenBrowser = {},
                                    onResolveConflict = {}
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
                                            onClick = { checkUpdates(selectedChannel, forceRefresh = true) },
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

                    // Repository Source Info Pill
                    StudioGlassCard(
                        cornerRadius = 16.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = colorful.cyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${tr("Official Repository")}: ${GitHubRepositoryConfig.SLUG}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = subColor,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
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
                                    text = if (selectedChannel == UpdateChannel.STABLE) {
                                        tr("Notify on launch when a newer Stable Build is available")
                                    } else {
                                        tr("Notify on launch when a newer Beta / Pre-release is available (may be unstable)")
                                    },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UpdateSummaryCard(
    title: String,
    subtitle: String,
    publishedDate: String,
    channel: UpdateChannel,
    isUnstableWarning: Boolean,
    checksumVerifiedBadge: Boolean,
    metadataWarning: String?,
    missingAssetNotice: String?,
    releaseHtmlUrl: String?,
    notes: String,
    commits: List<GitCommitEntry>,
    highlight: Boolean,
    downloadState: ApkDownloadState,
    actionLabel: String?,
    onActionClick: () -> Unit,
    onOpenReleasePage: (String) -> Unit,
    onRetryClick: () -> Unit,
    onInstallClick: (java.io.File) -> Unit,
    onGrantPermission: () -> Unit,
    onSaveApkAndOpenBrowser: (java.io.File) -> Unit,
    onResolveConflict: (ApkDownloadState.PackageConflict) -> Unit
) {
    val isLiquid = com.example.ui.theme.LocalIsLiquidTheme.current
    val isLightTone = com.example.ui.theme.LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current
    val cardTitleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val cardSubColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    StudioGlassCard(
        cornerRadius = 24.dp,
        accentBorder = when {
            isUnstableWarning && highlight -> colorful.amber
            highlight -> colorful.cyan
            else -> null
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val badgeAccent = when {
                    isUnstableWarning -> colorful.amber
                    highlight -> colorful.cyan
                    else -> colorful.emerald
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = badgeAccent.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.14f),
                    border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.50f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                isUnstableWarning -> Icons.Default.Bolt
                                highlight -> Icons.Default.NewReleases
                                else -> Icons.Default.CheckCircle
                            },
                            contentDescription = null,
                            tint = if (isLiquid && !isLightTone) Color.White else badgeAccent,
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

            // Channel, Publication Date, Beta Stability & SHA-256 Metadata Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val chipColor = if (channel == UpdateChannel.BETA) colorful.amber else colorful.emerald
                Surface(
                    shape = RoundedCornerShape(50),
                    color = chipColor.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.13f),
                    border = BorderStroke(1.dp, chipColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (isUnstableWarning) {
                            "${tr(channel.title)} • ${tr("May be unstable")}"
                        } else {
                            tr(channel.title)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isLiquid && !isLightTone) Color.White else chipColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (publishedDate.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = com.example.ui.theme.themedSettingsSubCardColor(),
                        border = com.example.ui.theme.themedSettingsBorder()
                    ) {
                        Text(
                            text = "${tr("Published")}: $publishedDate",
                            style = MaterialTheme.typography.labelSmall,
                            color = cardSubColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (checksumVerifiedBadge) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colorful.cyan.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.12f),
                        border = BorderStroke(1.dp, colorful.cyan.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = tr("SHA-256 Verified"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isLiquid && !isLightTone) Color.White else colorful.cyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (!metadataWarning.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorful.amber.copy(alpha = if (isLiquid && !isLightTone) 0.20f else 0.10f),
                    border = BorderStroke(1.dp, colorful.amber.copy(alpha = 0.40f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = colorful.amber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = metadataWarning,
                            style = MaterialTheme.typography.labelSmall,
                            color = cardTitleColor
                        )
                    }
                }
            }

            if (!missingAssetNotice.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = com.example.ui.theme.themedSettingsSubCardColor(),
                    border = com.example.ui.theme.themedSettingsBorder(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = colorful.amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = missingAssetNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = cardTitleColor
                        )
                    }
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
                        text = notes.trim().take(360) + if (notes.length > 360) "…" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = cardSubColor,
                        maxLines = 7,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (commits.isNotEmpty() && downloadState is ApkDownloadState.Idle) {
                RecentCommitsSection(commits = commits)
            }

            HorizontalDivider(
                color = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
            )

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
                    } else if (!releaseHtmlUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { onOpenReleasePage(releaseHtmlUrl) },
                            colors = themedOutlinedButtonColors(),
                            border = themedOutlinedButtonBorder(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = tr("Open Release on GitHub"),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                is ApkDownloadState.Downloading -> {
                    val hasTotal = downloadState.totalBytes > 0L
                    val combinedFraction = if (hasTotal) {
                        ((downloadState.progressPercent / 100f) * 0.85f).coerceIn(0.02f, 0.85f)
                    } else null
                    val resumeHint = if (downloadState.resumedFromBytes > 0L) " • ${tr("Resumed")}" else ""
                    PipelineProgressBlock(
                        stepTitle = "${tr("1/3 • Downloading APK…")}$resumeHint",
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
                            color = cardSubColor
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
                        OutlinedButton(
                            onClick = { onSaveApkAndOpenBrowser(downloadState.apkFile) },
                            colors = themedOutlinedButtonColors(),
                            border = themedOutlinedButtonBorder(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = tr("Save APK to Downloads"),
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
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
                            color = cardTitleColor
                        )
                        if (downloadState.installedCertPrefix != null && downloadState.incomingCertPrefix != null) {
                            Text(
                                text = "${tr("Installed key")}: ${downloadState.installedCertPrefix}…\n${tr("Release key")}: ${downloadState.incomingCertPrefix}…",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = cardSubColor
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
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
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
                        if (onRetryClick != {}) {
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

private fun formatReleaseDate(publishedAt: String): String {
    if (publishedAt.isBlank()) return ""
    return publishedAt.trim().take(10)
}

private fun formatMb(bytes: Long): String {
    return String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
}
