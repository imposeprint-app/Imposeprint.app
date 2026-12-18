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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Release channels for Page Weaver.
 * Repository coordinates are kept strictly internal; Nightly is preferred by default.
 */
enum class UpdateChannel(
    val id: String,
    val title: String,
    val subtitle: String,
    internal val repoSlug: String
) {
    NIGHTLY(
        id = "nightly",
        title = "Nightly Build",
        subtitle = "Latest features & continuous builds",
        repoSlug = "adhirajsingh779-pixel/Page-Weaver-Nightly-"
    ),
    STABLE(
        id = "stable",
        title = "Stable Build",
        subtitle = "Verified production releases",
        repoSlug = "adhirajsingh779-pixel/Page-Weaver"
    );

    companion object {
        fun fromId(id: String?): UpdateChannel {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NIGHTLY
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
 * Metadata for a release fetched from the GitHub repository.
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
    val channel: UpdateChannel = UpdateChannel.NIGHTLY,
    val recentCommits: List<GitCommitEntry> = emptyList()
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(
        val currentVersion: String,
        val latestRelease: AppReleaseInfo,
        val isNewer: Boolean,
        val channel: UpdateChannel
    ) : UpdateCheckResult()

    data class UpToDate(
        val currentVersion: String,
        val latestRelease: AppReleaseInfo?,
        val channel: UpdateChannel
    ) : UpdateCheckResult()

    data class NoReleasesYet(
        val channel: UpdateChannel,
        val message: String,
        val latestCommits: List<GitCommitEntry> = emptyList(),
        val fallbackApkUrl: String? = null
    ) : UpdateCheckResult()

    data class Error(
        val channel: UpdateChannel,
        val message: String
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
        val totalBytes: Long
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

/**
 * In-App Updater Manager.
 * Picks the latest release from the configured internal GitHub repository (Nightly by default,
 * or Stable), downloads the APK in-app with main-thread progress updates, verifies package ID,
 * versionCode, and signing certificates, and launches the Android Package Installer reliably.
 */
object InAppUpdaterManager {

    const val CURRENT_APP_VERSION = "0.96"
    const val CURRENT_APP_VERSION_DISPLAY = "v$CURRENT_APP_VERSION"
    val CURRENT_APP_VERSION_FILE_SAFE: String = "v${CURRENT_APP_VERSION.replace(' ', '-')}"
    private val USER_AGENT = "ImposePrint-Updater/${CURRENT_APP_VERSION.replace(' ', '-')}"

    private const val PREFS_NAME = "updater_prefs"
    private const val KEY_UPDATE_CHANNEL = "selected_update_channel"
    private const val KEY_AUTO_CHECK_LAUNCH = "auto_check_on_launch"
    private const val KEY_AUTO_INSTALL_APK = "auto_install_apk"

    // Internal git endpoints (Nightly preferred by default)
    internal const val NIGHTLY_GIT_URL = "https://github.com/adhirajsingh779-pixel/Page-Weaver-Nightly-.git"
    internal const val STABLE_GIT_URL = "https://github.com/adhirajsingh779-pixel/Page-Weaver.git"

    fun getSelectedChannel(context: Context): UpdateChannel {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_UPDATE_CHANNEL, UpdateChannel.NIGHTLY.id)
        return UpdateChannel.fromId(saved)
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

    /**
     * Checks the internal GitHub repository for the latest release and commits on the active channel.
     */
    suspend fun checkForUpdates(
        context: Context,
        currentVersion: String = CURRENT_APP_VERSION,
        channel: UpdateChannel = getSelectedChannel(context)
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repo = channel.repoSlug
        val apiUrl = "https://api.github.com/repos/$repo/releases"
        var connection: HttpURLConnection? = null
        try {
            val recentCommits = fetchRecentCommits(repo)
            var resolvedFallbackUrl: String? = null
            var fallbackResolved = false
            fun lazyFallbackApkUrl(): String? {
                if (!fallbackResolved) {
                    resolvedFallbackUrl = resolveFallbackApkUrl(repo)
                    fallbackResolved = true
                }
                return resolvedFallbackUrl
            }

            val url = URL(apiUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12000
                readTimeout = 12000
                setRequestProperty("Accept", "application/vnd.github.v3+json")
                setRequestProperty("User-Agent", USER_AGENT)
            }

            val code = connection.responseCode
            if (code == 404) {
                return@withContext UpdateCheckResult.NoReleasesYet(
                    channel = channel,
                    message = "No formal release tags found on ${channel.title} yet.",
                    latestCommits = recentCommits,
                    fallbackApkUrl = lazyFallbackApkUrl()
                )
            }

            if (code == 403 || code == 429) {
                return@withContext UpdateCheckResult.Error(
                    channel = channel,
                    message = "GitHub API rate limit reached. Please try again in a few minutes."
                )
            }

            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error(
                    channel = channel,
                    message = "Update server returned HTTP $code."
                )
            }

            val responseText = connection.inputStream.bufferedReader().use { it.readText() }
            val releasesArray = JSONArray(responseText)

            if (releasesArray.length() == 0) {
                return@withContext UpdateCheckResult.NoReleasesYet(
                    channel = channel,
                    message = "No tagged releases published on ${channel.title} yet.",
                    latestCommits = recentCommits,
                    fallbackApkUrl = lazyFallbackApkUrl()
                )
            }

            var selectedObj: JSONObject? = null
            for (i in 0 until releasesArray.length()) {
                val candidate = releasesArray.getJSONObject(i)
                if (candidate.optBoolean("draft", false)) continue
                if (channel == UpdateChannel.STABLE && candidate.optBoolean("prerelease", false)) {
                    continue
                }
                selectedObj = candidate
                break
            }

            if (selectedObj == null) {
                return@withContext UpdateCheckResult.NoReleasesYet(
                    channel = channel,
                    message = "No published ${channel.title.lowercase()} releases yet.",
                    latestCommits = recentCommits,
                    fallbackApkUrl = lazyFallbackApkUrl()
                )
            }

            val parsedRelease = parseReleaseObject(
                obj = selectedObj,
                channel = channel,
                recentCommits = recentCommits,
                fallbackRootApkUrlProvider = {
                    lazyFallbackApkUrl() ?: "https://raw.githubusercontent.com/$repo/main/app-release.apk"
                }
            )
            val isNewer = compareVersions(
                latestReleaseTag = parsedRelease.tagName,
                currentVersion = currentVersion
            ) > 0

            if (isNewer) {
                UpdateCheckResult.UpdateAvailable(
                    currentVersion = currentVersion,
                    latestRelease = parsedRelease,
                    isNewer = true,
                    channel = channel
                )
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = currentVersion,
                    latestRelease = parsedRelease,
                    channel = channel
                )
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error(
                channel = channel,
                message = "Unable to reach the ${channel.title} update server. Check your internet connection."
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun fetchRecentCommits(repo: String): List<GitCommitEntry> {
        var conn: HttpURLConnection? = null
        return try {
            val commitsUrl = URL("https://api.github.com/repos/$repo/commits?per_page=5")
            conn = (commitsUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/vnd.github.v3+json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(body)
                val list = mutableListOf<GitCommitEntry>()
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    val sha = item.optString("sha", "").take(7)
                    val commitObj = item.optJSONObject("commit")
                    val rawMessage = commitObj?.optString("message", "") ?: ""
                    val firstLine = rawMessage.lineSequence().firstOrNull()?.trim().orEmpty()
                    val authorObj = commitObj?.optJSONObject("author")
                    val authorName = authorObj?.optString("name", "Developer") ?: "Developer"
                    val dateStr = authorObj?.optString("date", "")?.take(10) ?: ""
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
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }

    private fun resolveFallbackApkUrl(repo: String): String? {
        val candidates = listOf(
            "https://raw.githubusercontent.com/$repo/main/app-release.apk",
            "https://raw.githubusercontent.com/$repo/master/app-release.apk"
        )
        return candidates.firstOrNull { checkUrlExists(it) }
    }

    private fun checkUrlExists(urlStr: String): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = true
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            conn.responseCode in 200..399
        } catch (_: Exception) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseReleaseObject(
        obj: JSONObject,
        channel: UpdateChannel,
        recentCommits: List<GitCommitEntry>,
        fallbackRootApkUrlProvider: () -> String
    ): AppReleaseInfo {
        val tagName = obj.optString("tag_name", "v$CURRENT_APP_VERSION")
        val name = obj.optString("name", tagName)
        val body = obj.optString("body", "")
        val prerelease = obj.optBoolean("prerelease", channel == UpdateChannel.NIGHTLY)
        val publishedAt = obj.optString("published_at", "")
        val htmlUrl = obj.optString("html_url", "")

        var apkDownloadUrl: String? = null
        var apkFileName: String? = null
        var apkSize: Long = 0L

        val assetsArray = obj.optJSONArray("assets")
        if (assetsArray != null) {
            var fallbackUnsignedUrl: String? = null
            var fallbackUnsignedName: String? = null
            var fallbackUnsignedSize = 0L

            for (i in 0 until assetsArray.length()) {
                val asset = assetsArray.getJSONObject(i)
                val fileName = asset.optString("name", "")
                if (fileName.endsWith(".apk", ignoreCase = true)) {
                    val url = if (asset.has("browser_download_url") && !asset.isNull("browser_download_url")) {
                        asset.getString("browser_download_url")
                    } else null
                    val size = asset.optLong("size", 0L)
                    if (url != null) {
                        if (!fileName.contains("unsigned", ignoreCase = true)) {
                            apkDownloadUrl = url
                            apkFileName = fileName
                            apkSize = size
                            break
                        } else if (fallbackUnsignedUrl == null) {
                            fallbackUnsignedUrl = url
                            fallbackUnsignedName = fileName
                            fallbackUnsignedSize = size
                        }
                    }
                }
            }
            if (apkDownloadUrl == null && fallbackUnsignedUrl != null) {
                apkDownloadUrl = fallbackUnsignedUrl
                apkFileName = fallbackUnsignedName
                apkSize = fallbackUnsignedSize
            }
        }

        if (apkDownloadUrl == null) {
            apkDownloadUrl = fallbackRootApkUrlProvider()
            apkFileName = "app-release.apk"
        }

        return AppReleaseInfo(
            tagName = tagName,
            releaseTitle = name,
            body = body,
            isPrerelease = prerelease,
            publishedAt = publishedAt,
            apkDownloadUrl = apkDownloadUrl,
            apkFileName = apkFileName,
            apkSize = apkSize,
            htmlUrl = if (htmlUrl.isNotBlank()) htmlUrl else null,
            channel = channel,
            recentCommits = recentCommits
        )
    }

    /**
     * Downloads the APK with live main-thread progress updates, verifies package/signature compatibility,
     * checks install permission, and launches the Android Package Installer.
     */
    suspend fun downloadAndInstallApk(
        context: Context,
        downloadUrl: String,
        versionTag: String,
        expectedSizeBytes: Long = 0L,
        autoInstall: Boolean = isAutoInstallEnabled(context),
        onStateChange: (ApkDownloadState) -> Unit
    ) = withContext(Dispatchers.IO) {
        suspend fun emitState(state: ApkDownloadState) {
            withContext(Dispatchers.Main.immediate) {
                onStateChange(state)
            }
        }

        var activeConnection: HttpURLConnection? = null
        var partialFile: File? = null
        try {
            emitState(ApkDownloadState.Downloading(0, 0L, expectedSizeBytes))

            val updatesDir = File(context.cacheDir, "updates").apply {
                if (!exists()) mkdirs()
            }
            updatesDir.listFiles()?.forEach { old ->
                if (old.isFile && old.name.endsWith(".part", ignoreCase = true)) {
                    old.delete()
                }
            }
            StorageManager.pruneOldApksSync(context, maxBeforeAutoDelete = 3)

            val safeTag = versionTag.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val activePartialFile = File(updatesDir, "ImposePrint-$safeTag.apk.part")
            partialFile = activePartialFile
            val targetApkFile = File(updatesDir, "ImposePrint-$safeTag.apk")

            var currentUrl = downloadUrl
            val initialParsed = URL(currentUrl)
            if (!initialParsed.protocol.equals("https", ignoreCase = true)) {
                emitState(ApkDownloadState.Error("Blocked insecure download URL for release APK."))
                return@withContext
            }
            var redirects = 0

            val conn: HttpURLConnection
            while (true) {
                val candidate = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 15000
                    readTimeout = 25000
                    setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                    setRequestProperty("User-Agent", USER_AGENT)
                }

                val responseCode = candidate.responseCode
                if (responseCode in listOf(
                        HttpURLConnection.HTTP_MOVED_PERM,
                        HttpURLConnection.HTTP_MOVED_TEMP,
                        HttpURLConnection.HTTP_SEE_OTHER,
                        307,
                        308
                    )
                ) {
                    val location = candidate.getHeaderField("Location")
                    candidate.disconnect()
                    if (location.isNullOrBlank() || redirects >= 8) {
                        emitState(ApkDownloadState.Error("Too many redirects while fetching the release APK."))
                        return@withContext
                    }
                    val redirected = URL(URL(currentUrl), location)
                    if (!redirected.protocol.equals("https", ignoreCase = true)) {
                        emitState(ApkDownloadState.Error("Blocked insecure redirect while downloading the release APK."))
                        return@withContext
                    }
                    currentUrl = redirected.toString()
                    redirects++
                    continue
                }

                activeConnection = candidate
                conn = candidate
                break
            }

            val status = conn.responseCode
            if (status !in 200..299) {
                emitState(
                    ApkDownloadState.Error(
                        "Download failed (HTTP $status). Ensure the release APK is published and repository is accessible."
                    )
                )
                return@withContext
            }

            val resolvedTotalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: expectedSizeBytes.coerceAtLeast(0L)
            var downloadedBytes = 0L

            conn.inputStream.use { input ->
                FileOutputStream(activePartialFile).use { output ->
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
                                    totalBytes = resolvedTotalBytes
                                )
                            )
                        }
                    }
                    output.flush()
                }
            }

            if (!activePartialFile.exists() || activePartialFile.length() < 1024L) {
                activePartialFile.delete()
                emitState(ApkDownloadState.Error("Downloaded APK file is incomplete or empty."))
                return@withContext
            }

            emitState(ApkDownloadState.Downloading(100, activePartialFile.length(), activePartialFile.length()))

            val isValidArchive = activePartialFile.inputStream().use { stream ->
                val header = ByteArray(2)
                stream.read(header) == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            }

            if (!isValidArchive) {
                activePartialFile.delete()
                emitState(ApkDownloadState.Error("Downloaded file is not a valid Android APK package."))
                return@withContext
            }

            if (targetApkFile.exists()) targetApkFile.delete()
            if (!activePartialFile.renameTo(targetApkFile)) {
                activePartialFile.copyTo(targetApkFile, overwrite = true)
                activePartialFile.delete()
            }
            targetApkFile.setLastModified(System.currentTimeMillis())
            StorageManager.pruneOldApksSync(context, maxBeforeAutoDelete = 3)

            emitState(ApkDownloadState.Verifying(targetApkFile, 90))
            when (val check = verifyApkCompatibility(context, targetApkFile)) {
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
                val launchResult = withContext(Dispatchers.Main) {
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
            throw ce
        } catch (e: Exception) {
            runCatching { partialFile?.delete() }
            emitState(
                ApkDownloadState.Error(
                    "Download failed: ${e.localizedMessage ?: "Network interrupted"}"
                )
            )
        } finally {
            activeConnection?.disconnect()
        }
    }

    internal fun verifyApkCompatibility(context: Context, apkFile: File): ApkCompatibilityCheck {
        return try {
            val pm = context.packageManager
            @Suppress("DEPRECATION")
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }

            @Suppress("DEPRECATION")
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
                ?: return ApkCompatibilityCheck.Conflict(
                    reason = ApkConflictReason.CORRUPT_ARCHIVE,
                    message = "Unable to parse APK manifest. The release file may be corrupted."
                )

            if (archiveInfo.packageName != context.packageName) {
                return ApkCompatibilityCheck.Conflict(
                    reason = ApkConflictReason.PACKAGE_ID_MISMATCH,
                    message = "Package ID mismatch: downloaded APK uses '${archiveInfo.packageName}' instead of '${context.packageName}'."
                )
            }

            @Suppress("DEPRECATION")
            val installedInfo = pm.getPackageInfo(context.packageName, flags)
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

    @Suppress("DEPRECATION")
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
     * Returns null on success, or an actionable error message on failure.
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

    private val FIX_REVISION_REGEX = Regex("""(?:fix|hotfix|patch)[\s\-_.]*(\d+)""", RegexOption.IGNORE_CASE)
    private val PRERELEASE_NUM_REGEX = Regex(
        """(?:alpha|beta|nightly|pre[\s\-_]?release|prerelease|pre|rc)[\s\-_.]*(\d+)""",
        RegexOption.IGNORE_CASE
    )

    private const val STAGE_ALPHA = 1
    private const val STAGE_BETA = 2
    private const val STAGE_PRERELEASE = 3
    private const val STAGE_RC = 4
    private const val STAGE_STABLE = 5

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

        // Compare release maturity stage first so final stable releases always supersede
        // pre-releases, betas, alphas, and RCs of the same numeric version.
        val latestStage = extractReleaseStage(latestReleaseTag)
        val currentStage = extractReleaseStage(currentVersion)
        if (latestStage != currentStage) {
            return latestStage.compareTo(currentStage)
        }

        // Within the same pre-release stage, compare numbered pre-release revisions (e.g., pre-release.2 > pre-release)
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
        val lower = version.lowercase(java.util.Locale.US)
        return when {
            lower.contains("alpha") || lower.contains("snapshot") -> STAGE_ALPHA
            lower.contains("beta") || lower.contains("nightly") -> STAGE_BETA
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
