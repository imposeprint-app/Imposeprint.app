package com.example.util

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.security.MessageDigest
import java.time.Instant
import java.util.Locale

/**
 * Centralized official GitHub repository coordinates for ImposePrint.
 */
object GitHubRepositoryConfig {
    const val OWNER = "imposeprint-app"
    const val REPO = "Imposeprint.app"
    const val SLUG = "$OWNER/$REPO"
    const val GIT_URL = "https://github.com/$SLUG.git"
    const val HTML_URL = "https://github.com/$SLUG"
    const val API_BASE_URL = "https://api.github.com/repos/$SLUG"
    const val RELEASES_API_URL = "$API_BASE_URL/releases"
    const val COMMITS_API_URL = "$API_BASE_URL/commits"
}

/**
 * Endpoint override used primarily for deterministic unit/integration testing against local HTTP servers.
 */
data class UpdaterEndpointConfig(
    val apiBaseUrl: String = GitHubRepositoryConfig.API_BASE_URL,
    val repoSlug: String = GitHubRepositoryConfig.SLUG,
    val allowLoopbackHttpForTests: Boolean = false
) {
    val releasesApiUrl: String get() = "${apiBaseUrl.trimEnd('/')}/releases"
    val commitsApiUrl: String get() = "${apiBaseUrl.trimEnd('/')}/commits"
}

/**
 * Release channels for ImposePrint.
 * Stable Build is the default channel for fresh installations.
 */
enum class UpdateChannel(
    val id: String,
    val title: String,
    val subtitle: String
) {
    STABLE(
        id = "stable",
        title = "Stable Build",
        subtitle = "Verified production releases"
    ),
    BETA(
        id = "beta",
        title = "Beta / Pre-release",
        subtitle = "Early testing builds (may be unstable)"
    );

    companion object {
        fun fromId(id: String?): UpdateChannel {
            val normalized = id?.trim()?.lowercase(Locale.US) ?: return STABLE
            return when (normalized) {
                "stable" -> STABLE
                "beta", "pre-release", "prerelease", "beta_prerelease", "nightly" -> BETA
                else -> STABLE
            }
        }
    }
}

/**
 * Represents a repository commit entry associated with a release.
 */
data class GitCommitEntry(
    val sha: String,
    val message: String,
    val author: String,
    val date: String
)

/**
 * Classification diagnostics gathered while filtering GitHub Releases.
 */
data class ReleaseFilterDiagnostics(
    val totalInspected: Int = 0,
    val draftsExcluded: Int = 0,
    val malformedMetadataExcluded: Int = 0,
    val conflictingMetadataExcluded: Int = 0,
    val skippedReasonSamples: List<String> = emptyList()
)

/**
 * Metadata for a release fetched from the official GitHub repository.
 */
data class AppReleaseInfo(
    val tagName: String,
    val releaseTitle: String,
    val body: String,
    val isPrerelease: Boolean,
    val publishedAt: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSize: Long,
    val htmlUrl: String?,
    val channel: UpdateChannel = UpdateChannel.STABLE,
    val recentCommits: List<GitCommitEntry> = emptyList(),
    val expectedSha256: String? = null,
    val hasValidApkAsset: Boolean = apkDownloadUrl != null,
    val metadataWarning: String? = null
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(
        val currentVersion: String,
        val latestRelease: AppReleaseInfo,
        val isNewer: Boolean,
        val channel: UpdateChannel,
        val fromCache: Boolean = false,
        val diagnostics: ReleaseFilterDiagnostics = ReleaseFilterDiagnostics()
    ) : UpdateCheckResult()

    data class UpToDate(
        val currentVersion: String,
        val latestRelease: AppReleaseInfo?,
        val channel: UpdateChannel,
        val fromCache: Boolean = false,
        val diagnostics: ReleaseFilterDiagnostics = ReleaseFilterDiagnostics()
    ) : UpdateCheckResult()

    data class NoReleasesYet(
        val channel: UpdateChannel,
        val message: String,
        val latestCommits: List<GitCommitEntry> = emptyList(),
        val repoHtmlUrl: String = GitHubRepositoryConfig.HTML_URL,
        val diagnostics: ReleaseFilterDiagnostics = ReleaseFilterDiagnostics()
    ) : UpdateCheckResult()

    data class Error(
        val channel: UpdateChannel,
        val message: String,
        val isRateLimited: Boolean = false,
        val retryAfterSeconds: Long? = null
    ) : UpdateCheckResult()
}

/**
 * Classifies pre-install APK conflicts to prevent Android's
 * "App not installed as package conflicts with an existing package" error.
 */
enum class ApkConflictReason {
    SIGNATURE_MISMATCH,
    VERSION_DOWNGRADE,
    PACKAGE_ID_MISMATCH,
    CORRUPT_ARCHIVE
}

/**
 * Unified state for in-app APK download, verification, and Android package installation.
 */
sealed class ApkDownloadState {
    data object Idle : ApkDownloadState()
    data class Downloading(
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val resumedFromBytes: Long = 0L
    ) : ApkDownloadState()
    data class Verifying(
        val apkFile: File,
        val progressPercent: Int = 90
    ) : ApkDownloadState()
    data class PermissionRequired(
        val apkFile: File,
        val versionTag: String
    ) : ApkDownloadState()
    data class PackageConflict(
        val apkFile: File,
        val versionTag: String,
        val reason: ApkConflictReason,
        val message: String,
        val installedCertPrefix: String? = null,
        val incomingCertPrefix: String? = null,
        val installedVersionCode: Long = 0L,
        val incomingVersionCode: Long = 0L,
        val savedDownloadLocation: String? = null
    ) : ApkDownloadState()
    data class Installing(
        val apkFile: File,
        val progressPercent: Int = 96
    ) : ApkDownloadState()
    data class ReadyToInstall(
        val apkFile: File,
        val installerLaunched: Boolean = false
    ) : ApkDownloadState()
    data class Error(val message: String) : ApkDownloadState()
}

internal sealed class ApkCompatibilityCheck {
    data object Compatible : ApkCompatibilityCheck()
    data class Conflict(
        val reason: ApkConflictReason,
        val message: String,
        val installedCertPrefix: String? = null,
        val incomingCertPrefix: String? = null,
        val installedVersionCode: Long = 0L,
        val incomingVersionCode: Long = 0L
    ) : ApkCompatibilityCheck()
}

internal sealed class ClassifiedRelease {
    data class Eligible(
        val channel: UpdateChannel,
        val release: AppReleaseInfo,
        val checksumAssetUrl: String? = null
    ) : ClassifiedRelease()

    data object ExcludedDraft : ClassifiedRelease()
    data class MalformedMetadata(val reason: String) : ClassifiedRelease()
    data class ConflictingMetadata(val reason: String) : ClassifiedRelease()
}

/**
 * In-App Updater Manager for ImposePrint.
 * Migrated to the official GitHub repository (imposeprint-app/Imposeprint.app) with separated
 * Stable Build (default) and Beta / Pre-release channels, ETag/TTL caching, pagination,
 * SHA-256 checksum & signing verification, and resumable APK downloads.
 */
object InAppUpdaterManager {

    const val CURRENT_APP_VERSION = "0.97.2-beta"
    const val CURRENT_APP_VERSION_DISPLAY = "v$CURRENT_APP_VERSION"
    val CURRENT_APP_VERSION_FILE_SAFE: String = "v${CURRENT_APP_VERSION.replace(' ', '-')}"
    private val USER_AGENT = "ImposePrint-Updater/${CURRENT_APP_VERSION.replace(' ', '-')}"

    internal const val PREFS_NAME = "updater_prefs"
    internal const val KEY_UPDATE_CHANNEL = "selected_update_channel"
    internal const val KEY_AUTO_CHECK_LAUNCH = "auto_check_on_launch"
    internal const val KEY_AUTO_INSTALL_APK = "auto_install_apk"
    private const val KEY_LAST_NOTIFIED_PREFIX = "last_notified_tag_"
    private const val KEY_CACHE_PAGES_PREFIX = "cached_releases_json_"
    private const val KEY_CACHE_ETAG_PREFIX = "cached_releases_etag_"
    private const val KEY_CACHE_TS_PREFIX = "cached_releases_ts_"

    private const val CACHE_TTL_MS = 60_000L
    private const val MAX_RELEASE_PAGES = 5
    private const val RELEASES_PER_PAGE = 30
    private const val MAX_CHECKSUM_ASSET_BYTES = 32 * 1024

    val DEFAULT_ENDPOINT = UpdaterEndpointConfig()

    private data class CachedFeedEntry(
        val rawPagesJson: List<String>,
        val etag: String?,
        val fetchedAtMs: Long
    )

    private val memoryCache = LinkedHashMap<String, CachedFeedEntry>()
    private val cacheLock = Any()

    // -------------------------------------------------------------------------
    // Preferences & Channel Persistence (Stable default on fresh installs)
    // -------------------------------------------------------------------------

    fun getSelectedChannel(context: Context): UpdateChannel {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_UPDATE_CHANNEL, null) ?: return UpdateChannel.STABLE
        val resolved = UpdateChannel.fromId(raw)
        // Seamlessly migrate legacy saved "nightly" testing selection to "beta" without losing choice
        if (raw.trim().equals("nightly", ignoreCase = true) && resolved == UpdateChannel.BETA) {
            prefs.edit().putString(KEY_UPDATE_CHANNEL, UpdateChannel.BETA.id).apply()
        }
        return resolved
    }

    fun setSelectedChannel(context: Context, channel: UpdateChannel) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_UPDATE_CHANNEL, channel.id)
            .apply()
    }

    fun isAutoCheckEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_CHECK_LAUNCH, true)
    }

    fun setAutoCheckEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_CHECK_LAUNCH, enabled)
            .apply()
    }

    fun isAutoInstallEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_INSTALL_APK, true)
    }

    fun setAutoInstallEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_INSTALL_APK, enabled)
            .apply()
    }

    fun hasNotifiedRelease(context: Context, channel: UpdateChannel, tagName: String): Boolean {
        val last = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$KEY_LAST_NOTIFIED_PREFIX${channel.id}", null)
        return !last.isNullOrBlank() && last.equals(tagName.trim(), ignoreCase = true)
    }

    fun markReleaseNotified(context: Context, channel: UpdateChannel, tagName: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$KEY_LAST_NOTIFIED_PREFIX${channel.id}", tagName.trim())
            .apply()
    }

    fun clearNotifiedRelease(context: Context, channel: UpdateChannel) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("$KEY_LAST_NOTIFIED_PREFIX${channel.id}")
            .apply()
    }

    internal fun clearCacheForTests() {
        synchronized(cacheLock) {
            memoryCache.clear()
        }
    }

    // -------------------------------------------------------------------------
    // Install Permission & System Settings Intents
    // -------------------------------------------------------------------------

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createUninstallCurrentAppIntent(context: Context): Intent {
        return Intent(
            Intent.ACTION_DELETE,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createOpenReleasePageIntent(url: String = GitHubRepositoryConfig.HTML_URL): Intent {
        return Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    // -------------------------------------------------------------------------
    // Startup Automatic Update Check
    // -------------------------------------------------------------------------

    /**
     * Checks for an update on startup only if auto-check is enabled, respecting the user's saved
     * channel (never switching channels or showing Beta updates to Stable users) and avoiding
     * repeat notifications for the same release tag. Returns null when no notification is needed.
     */
    suspend fun checkForStartupUpdateNotification(
        context: Context,
        currentVersion: String = CURRENT_APP_VERSION,
        endpoint: UpdaterEndpointConfig = DEFAULT_ENDPOINT
    ): UpdateCheckResult.UpdateAvailable? {
        if (!isAutoCheckEnabled(context)) return null
        val channel = getSelectedChannel(context)
        val result = checkForUpdates(
            context = context,
            currentVersion = currentVersion,
            channel = channel,
            forceRefresh = false,
            endpoint = endpoint
        )
        if (result !is UpdateCheckResult.UpdateAvailable) return null
        if (result.channel != channel) return null
        if (channel == UpdateChannel.STABLE && result.latestRelease.isPrerelease) return null
        if (hasNotifiedRelease(context, channel, result.latestRelease.tagName)) return null
        markReleaseNotified(context, channel, result.latestRelease.tagName)
        return result
    }

    // -------------------------------------------------------------------------
    // GitHub Releases API Integration (Pagination, Caching, Rate-Limit, Classification)
    // -------------------------------------------------------------------------

    suspend fun checkForUpdates(
        context: Context,
        currentVersion: String = CURRENT_APP_VERSION,
        channel: UpdateChannel = getSelectedChannel(context),
        forceRefresh: Boolean = true,
        endpoint: UpdaterEndpointConfig = DEFAULT_ENDPOINT
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cacheKey = endpoint.apiBaseUrl
        val nowMs = System.currentTimeMillis()
        val cachedEntry = loadCachedFeed(context, cacheKey)

        if (!forceRefresh && cachedEntry != null && (nowMs - cachedEntry.fetchedAtMs) in 0L..CACHE_TTL_MS) {
            return@withContext evaluateCachedReleasePages(
                rawPages = cachedEntry.rawPagesJson,
                recentCommits = emptyList(),
                currentVersion = currentVersion,
                channel = channel,
                fromCache = true,
                endpoint = endpoint
            )
        }

        try {
            val fetchOutcome = fetchPaginatedReleasesJson(
                endpoint = endpoint,
                cachedEtag = cachedEntry?.etag,
                cachedPages = cachedEntry?.rawPagesJson
            )

            when (fetchOutcome) {
                is ReleasesFetchOutcome.NotFound -> {
                    val recentCommits = fetchRecentCommits(endpoint)
                    UpdateCheckResult.NoReleasesYet(
                        channel = channel,
                        message = "Repository releases are not published or accessible yet for ${endpoint.repoSlug}.",
                        latestCommits = recentCommits,
                        repoHtmlUrl = GitHubRepositoryConfig.HTML_URL
                    )
                }
                is ReleasesFetchOutcome.RateLimited -> {
                    UpdateCheckResult.Error(
                        channel = channel,
                        message = fetchOutcome.message,
                        isRateLimited = true,
                        retryAfterSeconds = fetchOutcome.retryAfterSeconds
                    )
                }
                is ReleasesFetchOutcome.HttpFailure -> {
                    UpdateCheckResult.Error(
                        channel = channel,
                        message = fetchOutcome.message
                    )
                }
                is ReleasesFetchOutcome.NotModified -> {
                    val pages = cachedEntry?.rawPagesJson.orEmpty()
                    saveCachedFeed(context, cacheKey, pages, cachedEntry?.etag, nowMs)
                    val recentCommits = fetchRecentCommits(endpoint)
                    evaluateCachedReleasePages(
                        rawPages = pages,
                        recentCommits = recentCommits,
                        currentVersion = currentVersion,
                        channel = channel,
                        fromCache = true,
                        endpoint = endpoint
                    )
                }
                is ReleasesFetchOutcome.Success -> {
                    saveCachedFeed(context, cacheKey, fetchOutcome.pagesJson, fetchOutcome.etag, nowMs)
                    val recentCommits = fetchRecentCommits(endpoint)
                    evaluateCachedReleasePages(
                        rawPages = fetchOutcome.pagesJson,
                        recentCommits = recentCommits,
                        currentVersion = currentVersion,
                        channel = channel,
                        fromCache = false,
                        endpoint = endpoint
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            UpdateCheckResult.Error(
                channel = channel,
                message = "Unable to reach the ${channel.title} update server (${e.javaClass.simpleName}). Check your internet connection."
            )
        }
    }

    private sealed class ReleasesFetchOutcome {
        data class Success(val pagesJson: List<String>, val etag: String?) : ReleasesFetchOutcome()
        data object NotModified : ReleasesFetchOutcome()
        data object NotFound : ReleasesFetchOutcome()
        data class RateLimited(val message: String, val retryAfterSeconds: Long?) : ReleasesFetchOutcome()
        data class HttpFailure(val message: String) : ReleasesFetchOutcome()
    }

    private fun fetchPaginatedReleasesJson(
        endpoint: UpdaterEndpointConfig,
        cachedEtag: String?,
        cachedPages: List<String>?
    ): ReleasesFetchOutcome {
        val pages = mutableListOf<String>()
        var page1Etag: String? = cachedEtag
        var nextUrl: String? = "${endpoint.releasesApiUrl}?per_page=$RELEASES_PER_PAGE&page=1"
        var pageCount = 0

        while (nextUrl != null && pageCount < MAX_RELEASE_PAGES) {
            val requestUrl = nextUrl
            if (!isAllowedUrl(requestUrl, endpoint.allowLoopbackHttpForTests)) {
                return ReleasesFetchOutcome.HttpFailure("Blocked insecure update server URL.")
            }

            var conn: HttpURLConnection? = null
            try {
                conn = (URL(requestUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 12000
                    readTimeout = 12000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", USER_AGENT)
                    if (pageCount == 0 && !cachedEtag.isNullOrBlank()) {
                        setRequestProperty("If-None-Match", cachedEtag)
                    }
                }

                val code = conn.responseCode
                if (pageCount == 0 && code == HttpURLConnection.HTTP_NOT_MODIFIED && !cachedPages.isNullOrEmpty()) {
                    return ReleasesFetchOutcome.NotModified
                }
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    return if (pages.isEmpty()) ReleasesFetchOutcome.NotFound
                    else ReleasesFetchOutcome.Success(pages, page1Etag)
                }
                if (code == 403 || code == 429) {
                    val waitSec = parseRateLimitWaitSeconds(conn)
                    val waitLabel = waitSec?.let { formatWaitDuration(it) }
                    val msg = if (waitLabel != null) {
                        "GitHub API rate limit reached. Please retry in $waitLabel."
                    } else {
                        "GitHub API rate limit reached. Please try again in a few minutes."
                    }
                    return ReleasesFetchOutcome.RateLimited(msg, waitSec)
                }
                if (code !in 200..299) {
                    return ReleasesFetchOutcome.HttpFailure("Update server returned HTTP $code.")
                }

                if (pageCount == 0) {
                    page1Etag = conn.getHeaderField("ETag")
                }

                val body = conn.inputStream.bufferedReader().use { it.readText() }
                pages.add(body)
                nextUrl = parseNextLinkHeader(conn.getHeaderField("Link"))
                pageCount++
            } finally {
                conn?.disconnect()
            }
        }

        return ReleasesFetchOutcome.Success(pages, page1Etag)
    }

    private fun evaluateCachedReleasePages(
        rawPages: List<String>,
        recentCommits: List<GitCommitEntry>,
        currentVersion: String,
        channel: UpdateChannel,
        fromCache: Boolean,
        endpoint: UpdaterEndpointConfig
    ): UpdateCheckResult {
        if (rawPages.isEmpty()) {
            return UpdateCheckResult.NoReleasesYet(
                channel = channel,
                message = "No published ${channel.title} releases found yet.",
                latestCommits = recentCommits
            )
        }

        val allEligible = mutableListOf<ClassifiedRelease.Eligible>()
        var totalInspected = 0
        var draftsExcluded = 0
        var malformedExcluded = 0
        var conflictingExcluded = 0
        val skippedReasons = mutableListOf<String>()

        for (rawPage in rawPages) {
            val root = runCatching { SimpleJsonParser.parse(rawPage) }.getOrElse {
                return UpdateCheckResult.Error(
                    channel = channel,
                    message = "Received malformed release metadata from GitHub."
                )
            }
            val arr = root.asArrOrNull()
                ?: return UpdateCheckResult.Error(
                    channel = channel,
                    message = "Unexpected response structure from GitHub Releases API."
                )

            for (elem in arr.items) {
                val obj = elem.asObjOrNull() ?: continue
                totalInspected++
                when (val classified = classifyAndParseRelease(obj, recentCommits, endpoint)) {
                    is ClassifiedRelease.ExcludedDraft -> draftsExcluded++
                    is ClassifiedRelease.MalformedMetadata -> {
                        malformedExcluded++
                        if (skippedReasons.size < 4) skippedReasons.add(classified.reason)
                    }
                    is ClassifiedRelease.ConflictingMetadata -> {
                        conflictingExcluded++
                        if (skippedReasons.size < 4) skippedReasons.add(classified.reason)
                    }
                    is ClassifiedRelease.Eligible -> {
                        if (classified.channel == channel) {
                            allEligible.add(classified)
                        }
                    }
                }
            }
        }

        val diagnostics = ReleaseFilterDiagnostics(
            totalInspected = totalInspected,
            draftsExcluded = draftsExcluded,
            malformedMetadataExcluded = malformedExcluded,
            conflictingMetadataExcluded = conflictingExcluded,
            skippedReasonSamples = skippedReasons
        )

        if (allEligible.isEmpty()) {
            val reasonHint = when {
                conflictingExcluded > 0 ->
                    "Skipped $conflictingExcluded release(s) due to conflicting channel metadata."
                malformedExcluded > 0 ->
                    "Skipped $malformedExcluded release(s) due to missing or malformed version tags."
                else ->
                    "No published ${channel.title} releases found yet."
            }
            return UpdateCheckResult.NoReleasesYet(
                channel = channel,
                message = reasonHint,
                latestCommits = recentCommits,
                repoHtmlUrl = GitHubRepositoryConfig.HTML_URL,
                diagnostics = diagnostics
            )
        }

        val (latest, latestChecksumAssetUrl) = selectHighestVersionReleaseWithChecksumUrl(allEligible)
        val enrichedLatest = enrichReleaseChecksumIfNeeded(latest, latestChecksumAssetUrl, endpoint)
        val isNewer = compareVersions(
            latestReleaseTag = enrichedLatest.tagName,
            currentVersion = currentVersion
        ) > 0

        return if (isNewer) {
            UpdateCheckResult.UpdateAvailable(
                currentVersion = currentVersion,
                latestRelease = enrichedLatest,
                isNewer = true,
                channel = channel,
                fromCache = fromCache,
                diagnostics = diagnostics
            )
        } else {
            UpdateCheckResult.UpToDate(
                currentVersion = currentVersion,
                latestRelease = enrichedLatest,
                channel = channel,
                fromCache = fromCache,
                diagnostics = diagnostics
            )
        }
    }

    internal fun classifyAndParseRelease(
        obj: JsonElementValue.Obj,
        recentCommits: List<GitCommitEntry> = emptyList(),
        endpoint: UpdaterEndpointConfig = DEFAULT_ENDPOINT
    ): ClassifiedRelease {
        if (obj.booleanOrNull("draft") == true) {
            return ClassifiedRelease.ExcludedDraft
        }

        val prereleaseFlag = obj.booleanOrNull("prerelease")
            ?: return ClassifiedRelease.MalformedMetadata("Missing boolean 'prerelease' metadata field.")

        val rawTag = obj.stringOrNull("tag_name")?.trim().orEmpty()
        if (rawTag.isBlank()) {
            return ClassifiedRelease.MalformedMetadata("Release is missing a 'tag_name'.")
        }
        if (!hasValidVersionNumber(rawTag)) {
            return ClassifiedRelease.MalformedMetadata("Release tag '$rawTag' does not contain a valid version number.")
        }

        val tagHasPreMarker = hasPrereleaseTagMarker(rawTag)

        // Conflict guard: GitHub marked prerelease=false, yet tag explicitly carries beta/alpha/rc/pre-release/nightly.
        // Never invent classification or expose a pre-release-tagged build in Stable Build.
        if (!prereleaseFlag && tagHasPreMarker) {
            return ClassifiedRelease.ConflictingMetadata(
                "Conflicting metadata on '$rawTag': GitHub marked prerelease=false while tag indicates a pre-release."
            )
        }

        val channel = if (prereleaseFlag) UpdateChannel.BETA else UpdateChannel.STABLE
        val metadataWarning = if (prereleaseFlag && !tagHasPreMarker) {
            "Marked as GitHub pre-release without a pre-release suffix in tag '$rawTag'."
        } else null

        val releaseTitle = obj.stringOrNull("name")?.takeIf { it.isNotBlank() } ?: rawTag
        val body = obj.optString("body", "")
        val publishedAt = obj.optString("published_at", obj.optString("created_at", ""))
        val htmlUrl = obj.stringOrNull("html_url")?.takeIf { it.isNotBlank() }

        val assetSelection = extractBestApkAsset(
            assetsArray = obj.arrOrNull("assets"),
            body = body,
            allowLoopbackHttp = endpoint.allowLoopbackHttpForTests
        )

        val info = AppReleaseInfo(
            tagName = rawTag,
            releaseTitle = releaseTitle,
            body = body,
            isPrerelease = prereleaseFlag,
            publishedAt = publishedAt,
            apkDownloadUrl = assetSelection.apkDownloadUrl,
            apkFileName = assetSelection.apkFileName,
            apkSize = assetSelection.apkSize,
            htmlUrl = htmlUrl,
            channel = channel,
            recentCommits = recentCommits,
            expectedSha256 = assetSelection.expectedSha256,
            hasValidApkAsset = assetSelection.apkDownloadUrl != null,
            metadataWarning = metadataWarning
        )
        return ClassifiedRelease.Eligible(
            channel = channel,
            release = info,
            checksumAssetUrl = assetSelection.checksumAssetUrl
        )
    }

    private data class SelectedApkAsset(
        val apkDownloadUrl: String?,
        val apkFileName: String?,
        val apkSize: Long,
        val expectedSha256: String?,
        val checksumAssetUrl: String?
    )

    private fun extractBestApkAsset(
        assetsArray: JsonElementValue.Arr?,
        body: String,
        allowLoopbackHttp: Boolean
    ): SelectedApkAsset {
        var signedUrl: String? = null
        var signedName: String? = null
        var signedSize = 0L
        var signedDigest: String? = null

        var unsignedUrl: String? = null
        var unsignedName: String? = null
        var unsignedSize = 0L
        var unsignedDigest: String? = null

        var checksumAssetUrl: String? = null

        if (assetsArray != null) {
            for (elem in assetsArray.items) {
                val asset = elem.asObjOrNull() ?: continue
                val fileName = asset.optString("name", "").trim()
                val downloadUrl = asset.stringOrNull("browser_download_url")?.trim()
                val validUrl = downloadUrl?.takeIf { isAllowedUrl(it, allowLoopbackHttp) } ?: continue

                if (fileName.endsWith(".sha256", ignoreCase = true) ||
                    fileName.equals("checksums.txt", ignoreCase = true) ||
                    fileName.equals("sha256sums.txt", ignoreCase = true)
                ) {
                    if (checksumAssetUrl == null) checksumAssetUrl = validUrl
                    continue
                }

                if (fileName.endsWith(".apk", ignoreCase = true)) {
                    val size = asset.optLong("size", 0L).coerceAtLeast(0L)
                    val digest = parseSha256DigestField(asset.stringOrNull("digest"))
                    if (!fileName.contains("unsigned", ignoreCase = true)) {
                        if (signedUrl == null) {
                            signedUrl = validUrl
                            signedName = fileName
                            signedSize = size
                            signedDigest = digest
                        }
                    } else if (unsignedUrl == null) {
                        unsignedUrl = validUrl
                        unsignedName = fileName
                        unsignedSize = size
                        unsignedDigest = digest
                    }
                }
            }
        }

        val chosenUrl = signedUrl ?: unsignedUrl
        val chosenName = signedName ?: unsignedName
        val chosenSize = if (signedUrl != null) signedSize else unsignedSize
        val assetDigest = if (signedUrl != null) signedDigest else unsignedDigest
        val bodyDigest = parseSha256FromReleaseBody(body)

        return SelectedApkAsset(
            apkDownloadUrl = chosenUrl,
            apkFileName = chosenName,
            apkSize = chosenSize,
            expectedSha256 = assetDigest ?: bodyDigest,
            checksumAssetUrl = if (assetDigest == null && bodyDigest == null) checksumAssetUrl else null
        )
    }

    private fun selectHighestVersionReleaseWithChecksumUrl(
        eligible: List<ClassifiedRelease.Eligible>
    ): Pair<AppReleaseInfo, String?> {
        val chosen = eligible.maxWith { a, b ->
            val cmp = compareVersions(a.release.tagName, b.release.tagName)
            if (cmp != 0) cmp
            else parseIsoTimestampEpochMs(a.release.publishedAt).compareTo(parseIsoTimestampEpochMs(b.release.publishedAt))
        }
        return chosen.release to chosen.checksumAssetUrl
    }

    private fun enrichReleaseChecksumIfNeeded(
        release: AppReleaseInfo,
        checksumAssetUrl: String?,
        endpoint: UpdaterEndpointConfig
    ): AppReleaseInfo {
        if (release.expectedSha256 != null || !release.hasValidApkAsset || checksumAssetUrl.isNullOrBlank()) {
            return release
        }
        val fetched = fetchSha256FromChecksumAsset(checksumAssetUrl, release.apkFileName, endpoint)
        return if (fetched != null) release.copy(expectedSha256 = fetched) else release
    }

    private fun fetchSha256FromChecksumAsset(
        checksumUrl: String,
        apkFileName: String?,
        endpoint: UpdaterEndpointConfig
    ): String? {
        if (!isAllowedUrl(checksumUrl, endpoint.allowLoopbackHttpForTests)) return null
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(checksumUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode !in 200..299) return null
            val bytes = conn.inputStream.use { it.readNBytes(MAX_CHECKSUM_ASSET_BYTES) }
            val text = bytes.toString(Charsets.UTF_8)
            parseSha256FromChecksumFileText(text, apkFileName)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    internal fun parseSha256FromChecksumFileText(text: String, apkFileName: String?): String? {
        val hexRegex = Regex("""\b([a-fA-F0-9]{64})\b""")
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (!apkFileName.isNullOrBlank()) {
            val matchingLine = lines.firstOrNull { it.contains(apkFileName, ignoreCase = true) }
            if (matchingLine != null) {
                hexRegex.find(matchingLine)?.groupValues?.getOrNull(1)?.let {
                    return it.lowercase(Locale.US)
                }
            }
        }
        for (line in lines) {
            hexRegex.find(line)?.groupValues?.getOrNull(1)?.let { return it.lowercase(Locale.US) }
        }
        return null
    }

    internal fun parseSha256DigestField(digest: String?): String? {
        if (digest.isNullOrBlank()) return null
        val cleaned = digest.trim().removePrefix("sha256:").removePrefix("SHA256:").trim()
        return if (SHA256_HEX_REGEX.matches(cleaned)) cleaned.lowercase(Locale.US) else null
    }

    internal fun parseSha256FromReleaseBody(body: String): String? {
        if (body.isBlank()) return null
        val labeled = BODY_SHA256_REGEX.find(body)?.groupValues?.getOrNull(1)
        if (labeled != null) return labeled.lowercase(Locale.US)
        return null
    }

    internal fun selectHighestVersionRelease(releases: List<AppReleaseInfo>): AppReleaseInfo {
        return releases.maxWith { a, b ->
            val cmp = compareVersions(a.tagName, b.tagName)
            if (cmp != 0) cmp
            else parseIsoTimestampEpochMs(a.publishedAt).compareTo(parseIsoTimestampEpochMs(b.publishedAt))
        }
    }

    private fun parseIsoTimestampEpochMs(iso: String): Long {
        if (iso.isBlank()) return 0L
        return runCatching { Instant.parse(iso.trim()).toEpochMilli() }.getOrDefault(0L)
    }

    internal fun parseNextLinkHeader(linkHeader: String?): String? {
        if (linkHeader.isNullOrBlank()) return null
        val parts = linkHeader.split(",")
        for (part in parts) {
            if (part.contains("rel=\"next\"") || part.contains("rel='next'")) {
                val start = part.indexOf('<')
                val end = part.indexOf('>')
                if (start in 0 until end) {
                    return part.substring(start + 1, end).trim()
                }
            }
        }
        return null
    }

    private fun parseRateLimitWaitSeconds(conn: HttpURLConnection): Long? {
        conn.getHeaderField("Retry-After")?.trim()?.toLongOrNull()?.let { retrySec ->
            if (retrySec > 0L) return retrySec
        }
        val resetEpochSec = conn.getHeaderField("X-RateLimit-Reset")?.trim()?.toLongOrNull()
        if (resetEpochSec != null && resetEpochSec > 0L) {
            val nowSec = System.currentTimeMillis() / 1000L
            val delta = resetEpochSec - nowSec
            if (delta > 0L) return delta
        }
        return null
    }

    private fun formatWaitDuration(seconds: Long): String {
        return when {
            seconds < 60L -> "${seconds}s"
            seconds < 3600L -> "${(seconds + 59L) / 60L}m"
            else -> "${(seconds + 3599L) / 3600L}h"
        }
    }

    private fun fetchRecentCommits(endpoint: UpdaterEndpointConfig): List<GitCommitEntry> {
        var conn: HttpURLConnection? = null
        return try {
            val commitsUrl = "${endpoint.commitsApiUrl}?per_page=5"
            if (!isAllowedUrl(commitsUrl, endpoint.allowLoopbackHttpForTests)) return emptyList()
            conn = (URL(commitsUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode !in 200..299) return emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = SimpleJsonParser.parse(body).asArrOrNull() ?: return emptyList()
            val list = mutableListOf<GitCommitEntry>()
            for (itemElem in arr.items) {
                val item = itemElem.asObjOrNull() ?: continue
                val sha = item.optString("sha", "").take(7)
                val commitObj = item.objOrNull("commit")
                val rawMessage = commitObj?.optString("message", "").orEmpty()
                val firstLine = rawMessage.lineSequence().firstOrNull()?.trim().orEmpty()
                val authorObj = commitObj?.objOrNull("author")
                val authorName = authorObj?.optString("name", "Maintainer") ?: "Maintainer"
                val dateStr = authorObj?.optString("date", "")?.take(10).orEmpty()
                if (firstLine.isNotEmpty()) {
                    list.add(
                        GitCommitEntry(
                            sha = sha,
                            message = firstLine,
                            author = authorName,
                            date = dateStr
                        )
                    )
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }

    private fun loadCachedFeed(context: Context, cacheKey: String): CachedFeedEntry? {
        synchronized(cacheLock) {
            memoryCache[cacheKey]?.let { return it }
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJoined = prefs.getString("$KEY_CACHE_PAGES_PREFIX$cacheKey", null) ?: return null
        val etag = prefs.getString("$KEY_CACHE_ETAG_PREFIX$cacheKey", null)
        val ts = prefs.getLong("$KEY_CACHE_TS_PREFIX$cacheKey", 0L)
        val parsedPages = runCatching {
            SimpleJsonParser.parse(rawJoined).asArrOrNull()?.items?.mapNotNull { it.asStringOrNull() }
        }.getOrNull() ?: return null
        val entry = CachedFeedEntry(parsedPages, etag, ts)
        synchronized(cacheLock) {
            memoryCache[cacheKey] = entry
        }
        return entry
    }

    private fun saveCachedFeed(
        context: Context,
        cacheKey: String,
        pagesJson: List<String>,
        etag: String?,
        fetchedAtMs: Long
    ) {
        val entry = CachedFeedEntry(pagesJson, etag, fetchedAtMs)
        synchronized(cacheLock) {
            memoryCache[cacheKey] = entry
        }
        val serializedPages = buildString {
            append('[')
            pagesJson.forEachIndexed { idx, p ->
                if (idx > 0) append(',')
                append('"')
                for (ch in p) {
                    when (ch) {
                        '\\' -> append("\\\\")
                        '"' -> append("\\\"")
                        '\n' -> append("\\n")
                        '\r' -> append("\\r")
                        '\t' -> append("\\t")
                        else -> append(ch)
                    }
                }
                append('"')
            }
            append(']')
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$KEY_CACHE_PAGES_PREFIX$cacheKey", serializedPages)
            .putString("$KEY_CACHE_ETAG_PREFIX$cacheKey", etag)
            .putLong("$KEY_CACHE_TS_PREFIX$cacheKey", fetchedAtMs)
            .apply()
    }

    // -------------------------------------------------------------------------
    // Resumable APK Download, SHA-256 Verification & Install Safety
    // -------------------------------------------------------------------------

    suspend fun downloadAndInstallApk(
        context: Context,
        downloadUrl: String,
        versionTag: String,
        expectedSizeBytes: Long = 0L,
        expectedSha256: String? = null,
        channel: UpdateChannel = getSelectedChannel(context),
        autoInstall: Boolean = isAutoInstallEnabled(context),
        allowLoopbackHttpForTests: Boolean = false,
        uiDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
        onStateChange: (ApkDownloadState) -> Unit
    ) = withContext(Dispatchers.IO) {
        suspend fun emitState(state: ApkDownloadState) {
            withContext(uiDispatcher) {
                onStateChange(state)
            }
        }

        // Safety gate: never install a pre-release-tagged APK on the Stable Build channel
        if (channel == UpdateChannel.STABLE && hasPrereleaseTagMarker(versionTag)) {
            emitState(
                ApkDownloadState.Error(
                    "Blocked pre-release build ($versionTag) on the Stable Build channel."
                )
            )
            return@withContext
        }

        if (!isAllowedUrl(downloadUrl, allowLoopbackHttpForTests)) {
            emitState(ApkDownloadState.Error("Blocked insecure download URL for release APK."))
            return@withContext
        }

        var activeConnection: HttpURLConnection? = null
        var partialFile: File? = null
        var partialMetaFile: File? = null
        try {
            val updatesDir = File(context.cacheDir, "updates").apply {
                if (!exists()) mkdirs()
            }
            StorageManager.pruneOldApksSync(context, maxBeforeAutoDelete = 3)

            val safeTag = versionTag.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val activePartialFile = File(updatesDir, "ImposePrint-$safeTag.apk.part")
            val activeMetaFile = File(updatesDir, "ImposePrint-$safeTag.apk.part.meta")
            partialFile = activePartialFile
            partialMetaFile = activeMetaFile
            val targetApkFile = File(updatesDir, "ImposePrint-$safeTag.apk")

            // Check if a matching interrupted download exists to resume cleanly
            var resumeOffset = 0L
            if (activePartialFile.exists() && activeMetaFile.exists()) {
                val savedUrl = runCatching { activeMetaFile.readText().trim() }.getOrDefault("")
                val len = activePartialFile.length()
                if (savedUrl == downloadUrl && len > 0L && (expectedSizeBytes <= 0L || len < expectedSizeBytes)) {
                    resumeOffset = len
                } else {
                    activePartialFile.delete()
                    activeMetaFile.delete()
                }
            } else {
                // Clean unrelated stale .part files
                updatesDir.listFiles()?.forEach { old ->
                    if (old.isFile && (old.name.endsWith(".part", true) || old.name.endsWith(".part.meta", true))) {
                        if (old != activePartialFile && old != activeMetaFile) old.delete()
                    }
                }
            }

            emitState(ApkDownloadState.Downloading(0, resumeOffset, expectedSizeBytes, resumeOffset))

            var conn = openDownloadConnectionWithRedirects(
                initialUrl = downloadUrl,
                resumeOffset = resumeOffset,
                allowLoopbackHttpForTests = allowLoopbackHttpForTests
            ) ?: run {
                emitState(ApkDownloadState.Error("Blocked redirect or too many redirects while downloading APK."))
                return@withContext
            }

            var status = conn.responseCode
            if (status == 416 && resumeOffset > 0L) {
                conn.disconnect()
                activePartialFile.delete()
                activeMetaFile.delete()
                resumeOffset = 0L
                conn = openDownloadConnectionWithRedirects(
                    initialUrl = downloadUrl,
                    resumeOffset = 0L,
                    allowLoopbackHttpForTests = allowLoopbackHttpForTests
                ) ?: run {
                    emitState(ApkDownloadState.Error("Blocked redirect while restarting interrupted download."))
                    return@withContext
                }
                status = conn.responseCode
            }

            activeConnection = conn
            if (status !in 200..299 && status != HttpURLConnection.HTTP_PARTIAL) {
                emitState(
                    ApkDownloadState.Error(
                        "Download failed (HTTP $status). Ensure the release APK asset is published and accessible."
                    )
                )
                return@withContext
            }

            val isResumed = (status == HttpURLConnection.HTTP_PARTIAL && resumeOffset > 0L)
            if (!isResumed) {
                resumeOffset = 0L
            }
            activeMetaFile.writeText(downloadUrl)

            val remainingLength = conn.contentLengthLong
            val resolvedTotalBytes = when {
                isResumed && remainingLength > 0L -> resumeOffset + remainingLength
                !isResumed && remainingLength > 0L -> remainingLength
                else -> expectedSizeBytes.coerceAtLeast(0L)
            }
            var downloadedBytes = resumeOffset

            conn.inputStream.use { input ->
                FileOutputStream(activePartialFile, isResumed).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var bytesRead: Int
                    var lastReportedPercent = -1
                    var lastEmitTimeMs = 0L

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        currentCoroutineContext().ensureActive()
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead
                        val now = System.currentTimeMillis()
                        val percent = if (resolvedTotalBytes > 0L) {
                            ((downloadedBytes * 100L) / resolvedTotalBytes).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }
                        if (percent != lastReportedPercent || (now - lastEmitTimeMs) >= 120L) {
                            lastReportedPercent = percent
                            lastEmitTimeMs = now
                            emitState(
                                ApkDownloadState.Downloading(
                                    progressPercent = percent,
                                    downloadedBytes = downloadedBytes,
                                    totalBytes = resolvedTotalBytes,
                                    resumedFromBytes = resumeOffset
                                )
                            )
                        }
                    }
                    output.flush()
                }
            }

            val finalLength = activePartialFile.length()
            val expectedTotal = if (expectedSizeBytes > 0L) expectedSizeBytes else resolvedTotalBytes
            if (!activePartialFile.exists() || finalLength == 0L || (expectedTotal <= 0L && finalLength < 22L)) {
                activePartialFile.delete()
                activeMetaFile.delete()
                emitState(ApkDownloadState.Error("Downloaded APK file is incomplete or empty."))
                return@withContext
            }

            if (expectedTotal > 0L && finalLength < expectedTotal) {
                // Stream closed cleanly before transferring all bytes — keep .part/.meta for Range resume
                emitState(
                    ApkDownloadState.Error(
                        "Download interrupted ($finalLength / $expectedTotal bytes). Tap Retry to resume."
                    )
                )
                return@withContext
            }

            if (expectedSizeBytes > 0L && finalLength > expectedSizeBytes) {
                activePartialFile.delete()
                activeMetaFile.delete()
                emitState(
                    ApkDownloadState.Error(
                        "Downloaded APK size ($finalLength bytes) does not match release asset size ($expectedSizeBytes bytes)."
                    )
                )
                return@withContext
            }

            emitState(ApkDownloadState.Downloading(100, finalLength, finalLength, resumeOffset))

            if (!hasValidZipHeader(activePartialFile)) {
                activePartialFile.delete()
                activeMetaFile.delete()
                emitState(ApkDownloadState.Error("Downloaded file is not a valid Android APK package."))
                return@withContext
            }

            if (!expectedSha256.isNullOrBlank()) {
                val actualSha = computeFileSha256(activePartialFile)
                if (!actualSha.equals(expectedSha256.trim(), ignoreCase = true)) {
                    activePartialFile.delete()
                    activeMetaFile.delete()
                    emitState(
                        ApkDownloadState.Error(
                            "APK integrity check failed (SHA-256 mismatch). The file was discarded for safety."
                        )
                    )
                    return@withContext
                }
            }

            if (targetApkFile.exists()) targetApkFile.delete()
            if (!activePartialFile.renameTo(targetApkFile)) {
                activePartialFile.copyTo(targetApkFile, overwrite = true)
                activePartialFile.delete()
            }
            activeMetaFile.delete()
            targetApkFile.setLastModified(System.currentTimeMillis())
            StorageManager.pruneOldApksSync(context, maxBeforeAutoDelete = 3)

            emitState(ApkDownloadState.Verifying(targetApkFile, 90))
            when (val check = verifyApkCompatibility(context, targetApkFile, channel)) {
                is ApkCompatibilityCheck.Conflict -> {
                    emitState(
                        ApkDownloadState.PackageConflict(
                            apkFile = targetApkFile,
                            versionTag = versionTag,
                            reason = check.reason,
                            message = check.message,
                            installedCertPrefix = check.installedCertPrefix,
                            incomingCertPrefix = check.incomingCertPrefix,
                            installedVersionCode = check.installedVersionCode,
                            incomingVersionCode = check.incomingVersionCode
                        )
                    )
                    return@withContext
                }
                ApkCompatibilityCheck.Compatible -> Unit
            }

            if (!canRequestPackageInstalls(context)) {
                emitState(ApkDownloadState.PermissionRequired(targetApkFile, versionTag))
                return@withContext
            }

            if (autoInstall) {
                emitState(ApkDownloadState.Installing(targetApkFile, 96))
                delay(150L)
                val launchResult = withContext(uiDispatcher) {
                    installApkFileWithError(context, targetApkFile)
                }
                if (launchResult == null) {
                    emitState(ApkDownloadState.ReadyToInstall(targetApkFile, installerLaunched = true))
                } else {
                    emitState(ApkDownloadState.Error(launchResult))
                }
            } else {
                emitState(ApkDownloadState.ReadyToInstall(targetApkFile, installerLaunched = false))
            }
        } catch (ce: CancellationException) {
            runCatching { partialFile?.delete() }
            runCatching { partialMetaFile?.delete() }
            throw ce
        } catch (e: Exception) {
            // Keep .part and .part.meta on network interruption so retry can resume cleanly
            emitState(
                ApkDownloadState.Error(
                    "Download interrupted: ${e.localizedMessage ?: "Network connection lost"}. Tap Retry to resume."
                )
            )
        } finally {
            activeConnection?.disconnect()
        }
    }

    private fun openDownloadConnectionWithRedirects(
        initialUrl: String,
        resumeOffset: Long,
        allowLoopbackHttpForTests: Boolean
    ): HttpURLConnection? {
        var currentUrl = initialUrl
        var redirects = 0
        while (true) {
            if (!isAllowedUrl(currentUrl, allowLoopbackHttpForTests)) return null
            val candidate = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 15000
                readTimeout = 25000
                setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                setRequestProperty("User-Agent", USER_AGENT)
                if (resumeOffset > 0L) {
                    setRequestProperty("Range", "bytes=$resumeOffset-")
                }
            }
            val code = candidate.responseCode
            if (code in listOf(
                    HttpURLConnection.HTTP_MOVED_PERM,
                    HttpURLConnection.HTTP_MOVED_TEMP,
                    HttpURLConnection.HTTP_SEE_OTHER,
                    307,
                    308
                )
            ) {
                val location = candidate.getHeaderField("Location")
                candidate.disconnect()
                if (location.isNullOrBlank() || redirects >= 8) return null
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
                continue
            }
            return candidate
        }
    }

    internal fun isAllowedUrl(urlStr: String, allowLoopbackHttp: Boolean): Boolean {
        val parsed = runCatching { URL(urlStr) }.getOrNull() ?: return false
        if (parsed.protocol.equals("https", ignoreCase = true)) return true
        if (allowLoopbackHttp && parsed.protocol.equals("http", ignoreCase = true)) {
            val host = parsed.host
            val isLoopback = host.equals("localhost", ignoreCase = true) ||
                host == "127.0.0.1" ||
                host == "::1" ||
                runCatching { InetAddress.getByName(host).isLoopbackAddress }.getOrDefault(false)
            return isLoopback
        }
        return false
    }

    internal fun hasValidZipHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return runCatching {
            file.inputStream().use { stream ->
                val header = ByteArray(2)
                stream.read(header) == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            }
        }.getOrDefault(false)
    }

    internal fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            var n: Int
            while (input.read(buf).also { n = it } != -1) {
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    internal fun verifyApkCompatibility(
        context: Context,
        apkFile: File,
        channel: UpdateChannel = UpdateChannel.STABLE
    ): ApkCompatibilityCheck {
        return try {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }

            val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            } ?: return ApkCompatibilityCheck.Conflict(
                reason = ApkConflictReason.CORRUPT_ARCHIVE,
                message = "Unable to parse APK manifest. The release file may be corrupted."
            )

            if (archiveInfo.packageName != context.packageName) {
                return ApkCompatibilityCheck.Conflict(
                    reason = ApkConflictReason.PACKAGE_ID_MISMATCH,
                    message = "Package ID mismatch: downloaded APK uses '${archiveInfo.packageName}' instead of '${context.packageName}'."
                )
            }

            val incomingVersionName = archiveInfo.versionName.orEmpty()
            if (channel == UpdateChannel.STABLE && incomingVersionName.isNotBlank() && hasPrereleaseTagMarker(incomingVersionName)) {
                return ApkCompatibilityCheck.Conflict(
                    reason = ApkConflictReason.CORRUPT_ARCHIVE,
                    message = "Blocked unintended Beta / Pre-release package ($incomingVersionName) on the Stable Build channel."
                )
            }

            val installedInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, flags)
            }
            val installedVersionCode = PackageInfoCompat.getLongVersionCode(installedInfo)
            val incomingVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo)

            if (incomingVersionCode in 1 until installedVersionCode) {
                return ApkCompatibilityCheck.Conflict(
                    reason = ApkConflictReason.VERSION_DOWNGRADE,
                    message = "Downgrade blocked by Android: downloaded build (code $incomingVersionCode) is older than installed build (code $installedVersionCode).",
                    installedVersionCode = installedVersionCode,
                    incomingVersionCode = incomingVersionCode
                )
            }

            val installedCerts = extractCertSha256Set(installedInfo)
            val incomingCerts = extractCertSha256Set(archiveInfo)

            if (installedCerts.isNotEmpty() && incomingCerts.isNotEmpty()) {
                val sharesSigningKey = installedCerts.any { it in incomingCerts }
                if (!sharesSigningKey) {
                    val installedShort = installedCerts.first().take(11)
                    val incomingShort = incomingCerts.first().take(11)
                    return ApkCompatibilityCheck.Conflict(
                        reason = ApkConflictReason.SIGNATURE_MISMATCH,
                        message = "Package signature conflict: the installed build and this release APK were signed with different keys. Save the APK to Downloads and uninstall the old build first.",
                        installedCertPrefix = installedShort,
                        incomingCertPrefix = incomingShort,
                        installedVersionCode = installedVersionCode,
                        incomingVersionCode = incomingVersionCode
                    )
                }
            }

            ApkCompatibilityCheck.Compatible
        } catch (_: Exception) {
            ApkCompatibilityCheck.Compatible
        }
    }

    private fun extractCertSha256Set(packageInfo: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = packageInfo.signingInfo
            val contents = signingInfo?.apkContentsSigners
            val history = signingInfo?.signingCertificateHistory
            when {
                contents != null && contents.isNotEmpty() -> contents.toList()
                history != null && history.isNotEmpty() -> history.toList()
                else -> emptyList()
            }
        } else {
            @Suppress("DEPRECATION")
            packageInfo.signatures?.toList().orEmpty()
        }

        val digest = MessageDigest.getInstance("SHA-256")
        return signatures.map { sig ->
            digest.digest(sig.toByteArray()).joinToString(":") { b -> "%02X".format(b) }
        }.toSet()
    }

    suspend fun exportApkToDownloads(context: Context, apkFile: File): String? = withContext(Dispatchers.IO) {
        if (!apkFile.exists()) return@withContext null
        return@withContext try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, apkFile.name)
                    put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ImposePrint")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext null
                try {
                    val outStream = resolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Unable to open Downloads output stream")
                    outStream.use { out ->
                        apkFile.inputStream().use { input ->
                            input.copyTo(out)
                        }
                        out.flush()
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    "Downloads/ImposePrint/${apkFile.name}"
                } catch (e: Exception) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw e
                }
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return@withContext null
                if (!dir.exists()) dir.mkdirs()
                val dest = File(dir, apkFile.name)
                apkFile.copyTo(dest, overwrite = true)
                dest.absolutePath
            }
        } catch (_: Exception) {
            null
        }
    }

    fun installApkFile(context: Context, apkFile: File): Boolean {
        return installApkFileWithError(context, apkFile) == null
    }

    /**
     * Launches the Android system package installer directly without fragile resolveActivity()
     * filtering (which returns null on Android 11+/MIUI without explicit package queries).
     */
    fun installApkFileWithError(context: Context, apkFile: File): String? {
        if (!apkFile.exists()) return "Update APK file is missing. Please download again."
        if (!canRequestPackageInstalls(context)) {
            return "Install permission not granted. Enable 'Allow from this source' in Settings."
        }
        return try {
            val authority = "${context.packageName}.fileprovider"
            val apkUri: Uri = FileProvider.getUriForFile(context, authority, apkFile)
            val activityContext = findActivity(context)
            val launcherContext = activityContext ?: context

            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (activityContext == null) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }

            try {
                launcherContext.startActivity(viewIntent)
                null
            } catch (_: Exception) {
                @Suppress("DEPRECATION")
                val installPkgIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                    data = apkUri
                    putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                    putExtra(Intent.EXTRA_RETURN_RESULT, false)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (activityContext == null) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                launcherContext.startActivity(installPkgIntent)
                null
            }
        } catch (e: Exception) {
            "Could not open Android installer: ${e.localizedMessage ?: "No APK installer found"}"
        }
    }

    private fun findActivity(context: Context): Activity? {
        var ctx: Context? = context
        var depth = 0
        while (ctx != null && depth < 16) {
            if (ctx is Activity) return ctx
            if (ctx is ContextWrapper) {
                val next = ctx.baseContext
                if (next == null || next === ctx) break
                ctx = next
                depth++
            } else {
                break
            }
        }
        return null
    }

    // -------------------------------------------------------------------------
    // Version Parsing & Semantic Comparison
    // -------------------------------------------------------------------------

    private val FIX_REVISION_REGEX = Regex("""(?:fix|hotfix|patch)[\s\-_.]*(\d+)""", RegexOption.IGNORE_CASE)
    private val PRERELEASE_NUM_REGEX = Regex(
        """(?:alpha|beta|nightly|pre[\s\-_]?release|prerelease|pre|rc)[\s\-_.]*(\d+)""",
        RegexOption.IGNORE_CASE
    )
    private val PRERELEASE_TAG_MARKER_REGEX = Regex(
        """(?:^|[\s\-_.])(alpha|beta|nightly|pre[\s\-_]?release|prerelease|pre|rc|dev|preview|canary)(?:[\s\-_.\d]|$)""",
        RegexOption.IGNORE_CASE
    )
    private val SHA256_HEX_REGEX = Regex("""^[a-fA-F0-9]{64}$""")
    private val BODY_SHA256_REGEX = Regex(
        """(?:sha-?256|checksum|digest)\s*[:=\s`]+\s*([a-fA-F0-9]{64})""",
        RegexOption.IGNORE_CASE
    )

    private const val STAGE_ALPHA = 1
    private const val STAGE_BETA = 2
    private const val STAGE_PRERELEASE = 3
    private const val STAGE_RC = 4
    private const val STAGE_STABLE = 5

    fun hasValidVersionNumber(tag: String): Boolean {
        val trimmed = tag.trim()
        if (trimmed.isBlank()) return false
        return VERSION_DOTTED_REGEX.containsMatchIn(trimmed) || VERSION_SINGLE_REGEX.containsMatchIn(trimmed)
    }

    fun hasPrereleaseTagMarker(tag: String): Boolean {
        return PRERELEASE_TAG_MARKER_REGEX.containsMatchIn(tag.lowercase(Locale.US))
    }

    fun compareVersions(latestReleaseTag: String, currentVersion: String): Int {
        val cleanLatest = cleanVersionString(latestReleaseTag)
        val cleanCurrent = cleanVersionString(currentVersion)

        val latestParts = cleanLatest.split(".").mapNotNull { it.toIntOrNull() }
        val currentParts = cleanCurrent.split(".").mapNotNull { it.toIntOrNull() }

        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val lVal = latestParts.getOrElse(i) { 0 }
            val cVal = currentParts.getOrElse(i) { 0 }
            if (lVal != cVal) {
                return lVal.compareTo(cVal)
            }
        }

        val latestStage = extractReleaseStage(latestReleaseTag)
        val currentStage = extractReleaseStage(currentVersion)
        if (latestStage != currentStage) {
            return latestStage.compareTo(currentStage)
        }

        if (latestStage < STAGE_STABLE) {
            val latestPreNum = extractPrereleaseRevision(latestReleaseTag)
            val currentPreNum = extractPrereleaseRevision(currentVersion)
            if (latestPreNum != currentPreNum) {
                return latestPreNum.compareTo(currentPreNum)
            }
        }

        val latestFix = extractFixRevision(latestReleaseTag)
        val currentFix = extractFixRevision(currentVersion)
        if (latestFix != currentFix) {
            return latestFix.compareTo(currentFix)
        }

        return 0
    }

    internal fun extractReleaseStage(version: String): Int {
        val lower = version.lowercase(Locale.US)
        return when {
            lower.contains("alpha") || lower.contains("snapshot") || lower.contains("canary") -> STAGE_ALPHA
            lower.contains("beta") || lower.contains("nightly") || lower.contains("dev") || lower.contains("preview") -> STAGE_BETA
            lower.contains("pre-release") || lower.contains("prerelease") ||
                lower.contains("pre release") || Regex("""[\s\-_.]pre(?:[\s\-_.\d]|$)""").containsMatchIn(lower) -> STAGE_PRERELEASE
            Regex("""(?:^|[\s\-_.])rc(?:\d|[\s\-_.]|$)""").containsMatchIn(lower) -> STAGE_RC
            else -> STAGE_STABLE
        }
    }

    internal fun extractPrereleaseRevision(version: String): Int {
        return PRERELEASE_NUM_REGEX.find(version)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
    }

    internal fun extractFixRevision(version: String): Int {
        return FIX_REVISION_REGEX.find(version)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    }

    private val VERSION_DOTTED_REGEX = Regex("""(?:^|[^0-9])v?(\d+(?:\.\d+)+)""", RegexOption.IGNORE_CASE)
    private val VERSION_SINGLE_REGEX = Regex("""(?:^|[^0-9])v?(\d+)""", RegexOption.IGNORE_CASE)

    internal fun cleanVersionString(version: String): String {
        val trimmed = version.trim()
        VERSION_DOTTED_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }
        val beforeDash = trimmed
            .removePrefix("release-")
            .removePrefix("beta-")
            .removePrefix("nightly-")
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore(" ")
        return VERSION_SINGLE_REGEX.find(beforeDash)?.groupValues?.getOrNull(1)
            ?: VERSION_SINGLE_REGEX.find(trimmed)?.groupValues?.getOrNull(1)
            ?: "0.00"
    }
}
