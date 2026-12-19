package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.pm.PackageManager
import com.example.util.ApkDownloadState
import com.example.util.GitHubRepositoryConfig
import com.example.util.InAppUpdaterManager
import com.example.util.UpdateChannel
import com.example.util.UpdateCheckResult
import com.example.util.UpdaterEndpointConfig
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

class InAppUpdaterManagerTest {

    private lateinit var tempRoot: File
    private var activeServer: HttpServer? = null

    @Before
    fun setUp() {
        InAppUpdaterManager.clearCacheForTests()
        tempRoot = Files.createTempDirectory("imposeprint_updater_test").toFile()
    }

    @After
    fun tearDown() {
        activeServer?.stop(0)
        activeServer = null
        InAppUpdaterManager.clearCacheForTests()
        tempRoot.deleteRecursively()
    }

    // -------------------------------------------------------------------------
    // Scenario 1: Fresh install defaults to Stable Build & new repo migration
    // -------------------------------------------------------------------------

    @Test
    fun scenario01_freshInstallDefaultsToStableChannelAndOfficialRepo() {
        val context = createTestContext()

        assertEquals("0.97.1-preview", InAppUpdaterManager.CURRENT_APP_VERSION)
        assertEquals("v0.97.1-preview", InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY)
        assertEquals("imposeprint-app/Imposeprint.app", GitHubRepositoryConfig.SLUG)
        assertEquals("https://github.com/imposeprint-app/Imposeprint.app.git", GitHubRepositoryConfig.GIT_URL)
        assertEquals(
            "https://api.github.com/repos/imposeprint-app/Imposeprint.app/releases",
            GitHubRepositoryConfig.RELEASES_API_URL
        )

        // Fresh install with empty SharedPreferences -> STABLE
        assertEquals(UpdateChannel.STABLE, InAppUpdaterManager.getSelectedChannel(context))
        assertEquals(UpdateChannel.STABLE, UpdateChannel.fromId(null))
        assertEquals(UpdateChannel.STABLE, UpdateChannel.fromId(""))
        assertEquals(UpdateChannel.STABLE, UpdateChannel.fromId("unknown_channel"))
        assertEquals(UpdateChannel.STABLE, UpdateChannel.fromId("stable"))
        assertEquals(UpdateChannel.BETA, UpdateChannel.fromId("beta"))
        assertEquals(UpdateChannel.BETA, UpdateChannel.fromId("pre-release"))
        assertTrue(InAppUpdaterManager.isAutoCheckEnabled(context))
        assertTrue(InAppUpdaterManager.isAutoInstallEnabled(context))
    }

    // -------------------------------------------------------------------------
    // Scenario 2: Stable release detection, pagination & highest semver
    // -------------------------------------------------------------------------

    @Test
    fun scenario02_stableReleaseDetectionFollowsPaginationAndExcludesPreReleasesAndDrafts() = runBlocking {
        val context = createTestContext()
        val sampleDigest = "a".repeat(64)
        var baseUrl = ""

        val server = startLocalServer { exchange ->
            val path = exchange.requestURI.path
            val query = exchange.requestURI.query.orEmpty()
            when {
                path == "/repos/imposeprint-app/Imposeprint.app/releases" && !query.contains("page=2") -> {
                    val page1 = """
                        [
                          {
                            "tag_name": "v1.20-draft",
                            "name": "Draft Release",
                            "draft": true,
                            "prerelease": false,
                            "published_at": "2026-12-18T10:00:00Z",
                            "assets": []
                          },
                          {
                            "tag_name": "v0.99-beta.1",
                            "name": "ImposePrint 0.99 Beta 1",
                            "draft": false,
                            "prerelease": true,
                            "published_at": "2026-12-17T10:00:00Z",
                            "assets": [
                              {
                                "name": "ImposePrint-v0.99-beta.1.apk",
                                "size": 2048,
                                "browser_download_url": "$baseUrl/downloads/ImposePrint-v0.99-beta.1.apk"
                              }
                            ]
                          },
                          {
                            "tag_name": "v0.97",
                            "name": "ImposePrint 0.97",
                            "draft": false,
                            "prerelease": false,
                            "published_at": "2026-12-15T10:00:00Z",
                            "assets": [
                              {
                                "name": "ImposePrint-v0.97.apk",
                                "size": 4096,
                                "digest": "sha256:${"b".repeat(64)}",
                                "browser_download_url": "$baseUrl/downloads/ImposePrint-v0.97.apk"
                              }
                            ]
                          }
                        ]
                    """.trimIndent()
                    exchange.responseHeaders.add(
                        "Link",
                        "<$baseUrl/repos/imposeprint-app/Imposeprint.app/releases?per_page=30&page=2>; rel=\"next\""
                    )
                    respondJson(exchange, 200, page1)
                }
                path == "/repos/imposeprint-app/Imposeprint.app/releases" && query.contains("page=2") -> {
                    val page2 = """
                        [
                          {
                            "tag_name": "v0.98",
                            "name": "ImposePrint 0.98 Stable",
                            "body": "Production fixes",
                            "draft": false,
                            "prerelease": false,
                            "published_at": "2026-12-16T10:00:00Z",
                            "html_url": "https://github.com/imposeprint-app/Imposeprint.app/releases/tag/v0.98",
                            "assets": [
                              {
                                "name": "ImposePrint-v0.98.apk",
                                "size": 8192,
                                "digest": "sha256:$sampleDigest",
                                "browser_download_url": "$baseUrl/downloads/ImposePrint-v0.98.apk"
                              }
                            ]
                          }
                        ]
                    """.trimIndent()
                    respondJson(exchange, 200, page2)
                }
                path == "/repos/imposeprint-app/Imposeprint.app/commits" -> {
                    respondJson(exchange, 200, "[]")
                }
                else -> respondJson(exchange, 404, """{"message":"Not Found"}""")
            }
        }
        baseUrl = "http://127.0.0.1:${server.address.port}"

        val endpoint = UpdaterEndpointConfig(
            apiBaseUrl = "$baseUrl/repos/imposeprint-app/Imposeprint.app",
            repoSlug = GitHubRepositoryConfig.SLUG,
            allowLoopbackHttpForTests = true
        )

        val result = InAppUpdaterManager.checkForUpdates(
            context = context,
            currentVersion = "0.96",
            channel = UpdateChannel.STABLE,
            forceRefresh = true,
            endpoint = endpoint
        )

        assertTrue("Expected UpdateAvailable on STABLE, got $result", result is UpdateCheckResult.UpdateAvailable)
        val avail = result as UpdateCheckResult.UpdateAvailable
        assertEquals(UpdateChannel.STABLE, avail.channel)
        assertEquals("v0.98", avail.latestRelease.tagName)
        assertFalse(avail.latestRelease.isPrerelease)
        assertEquals(sampleDigest, avail.latestRelease.expectedSha256)
        assertTrue(avail.latestRelease.hasValidApkAsset)
        assertEquals(1, avail.diagnostics.draftsExcluded)
    }

    // -------------------------------------------------------------------------
    // Scenario 3: Beta / Pre-release detection & companion .sha256 parsing
    // -------------------------------------------------------------------------

    @Test
    fun scenario03_betaPrereleaseDetectionFetchesPreReleasesAndCompanionSha256() = runBlocking {
        val context = createTestContext()
        val expectedHash = "0123456789abcdef".repeat(4)
        var baseUrl = ""

        val server = startLocalServer { exchange ->
            val path = exchange.requestURI.path
            when {
                path == "/repos/imposeprint-app/Imposeprint.app/releases" -> {
                    val payload = """
                        [
                          {
                            "tag_name": "v0.99-rc.1",
                            "name": "Draft RC",
                            "draft": true,
                            "prerelease": true,
                            "assets": []
                          },
                          {
                            "tag_name": "v0.98-beta.2",
                            "name": "ImposePrint 0.98 Beta 2",
                            "body": "Testing beta channel",
                            "draft": false,
                            "prerelease": true,
                            "published_at": "2026-12-18T08:00:00Z",
                            "assets": [
                              {
                                "name": "ImposePrint-v0.98-beta.2.apk",
                                "size": 5120,
                                "browser_download_url": "$baseUrl/downloads/ImposePrint-v0.98-beta.2.apk"
                              },
                              {
                                "name": "ImposePrint-v0.98-beta.2.apk.sha256",
                                "size": 128,
                                "browser_download_url": "$baseUrl/downloads/ImposePrint-v0.98-beta.2.apk.sha256"
                              }
                            ]
                          },
                          {
                            "tag_name": "v0.97",
                            "name": "ImposePrint 0.97",
                            "draft": false,
                            "prerelease": false,
                            "published_at": "2026-12-10T08:00:00Z",
                            "assets": []
                          }
                        ]
                    """.trimIndent()
                    respondJson(exchange, 200, payload)
                }
                path == "/downloads/ImposePrint-v0.98-beta.2.apk.sha256" -> {
                    respondText(exchange, 200, "$expectedHash  ImposePrint-v0.98-beta.2.apk\n")
                }
                path == "/repos/imposeprint-app/Imposeprint.app/commits" -> {
                    respondJson(exchange, 200, "[]")
                }
                else -> respondJson(exchange, 404, "{}")
            }
        }
        baseUrl = "http://127.0.0.1:${server.address.port}"
        val endpoint = UpdaterEndpointConfig(
            apiBaseUrl = "$baseUrl/repos/imposeprint-app/Imposeprint.app",
            repoSlug = GitHubRepositoryConfig.SLUG,
            allowLoopbackHttpForTests = true
        )

        val result = InAppUpdaterManager.checkForUpdates(
            context = context,
            currentVersion = "0.96",
            channel = UpdateChannel.BETA,
            forceRefresh = true,
            endpoint = endpoint
        )

        assertTrue("Expected UpdateAvailable on BETA, got $result", result is UpdateCheckResult.UpdateAvailable)
        val avail = result as UpdateCheckResult.UpdateAvailable
        assertEquals(UpdateChannel.BETA, avail.channel)
        assertEquals("v0.98-beta.2", avail.latestRelease.tagName)
        assertTrue(avail.latestRelease.isPrerelease)
        assertEquals(expectedHash, avail.latestRelease.expectedSha256)
    }

    // -------------------------------------------------------------------------
    // Scenario 4: Switching channels cleanly without affecting unrelated prefs/files
    // -------------------------------------------------------------------------

    @Test
    fun scenario04_switchingChannelsIsolatesReleasesAndPreservesAppData() = runBlocking {
        val prefs = InMemorySharedPreferences()
        val appPrefs = InMemorySharedPreferences()
        appPrefs.edit().putString("theme_palette", "obsidian_noir").apply()
        val context = createTestContext(updaterPrefs = prefs, extraPrefs = mapOf("app_settings" to appPrefs))
        val userDoc = File(context.filesDir, "user_project.pdf").apply {
            parentFile?.mkdirs()
            writeText("important_user_data")
        }

        var baseUrl = ""
        val server = startLocalServer { exchange ->
            if (exchange.requestURI.path.endsWith("/releases")) {
                respondJson(
                    exchange,
                    200,
                    """
                    [
                      {
                        "tag_name": "v0.97",
                        "name": "Stable 0.97",
                        "draft": false,
                        "prerelease": false,
                        "published_at": "2026-12-12T00:00:00Z",
                        "assets": []
                      },
                      {
                        "tag_name": "v0.98-beta.1",
                        "name": "Beta 0.98",
                        "draft": false,
                        "prerelease": true,
                        "published_at": "2026-12-18T00:00:00Z",
                        "assets": []
                      }
                    ]
                    """.trimIndent()
                )
            } else {
                respondJson(exchange, 200, "[]")
            }
        }
        baseUrl = "http://127.0.0.1:${server.address.port}"
        val endpoint = UpdaterEndpointConfig(
            apiBaseUrl = "$baseUrl/repos/imposeprint-app/Imposeprint.app",
            allowLoopbackHttpForTests = true
        )

        InAppUpdaterManager.setSelectedChannel(context, UpdateChannel.STABLE)
        val stableRes = InAppUpdaterManager.checkForUpdates(context, "0.96", forceRefresh = true, endpoint = endpoint)
        assertEquals("v0.97", (stableRes as UpdateCheckResult.UpdateAvailable).latestRelease.tagName)

        InAppUpdaterManager.setSelectedChannel(context, UpdateChannel.BETA)
        val betaRes = InAppUpdaterManager.checkForUpdates(context, "0.96", forceRefresh = false, endpoint = endpoint)
        assertEquals("v0.98-beta.1", (betaRes as UpdateCheckResult.UpdateAvailable).latestRelease.tagName)

        InAppUpdaterManager.setSelectedChannel(context, UpdateChannel.STABLE)
        val backToStable = InAppUpdaterManager.checkForUpdates(context, "0.96", forceRefresh = false, endpoint = endpoint)
        assertEquals("v0.97", (backToStable as UpdateCheckResult.UpdateAvailable).latestRelease.tagName)

        assertEquals("obsidian_noir", appPrefs.getString("theme_palette", null))
        assertTrue(userDoc.exists())
        assertEquals("important_user_data", userDoc.readText())
    }

    // -------------------------------------------------------------------------
    // Scenario 5: Selected channel persists across simulated app restarts
    // -------------------------------------------------------------------------

    @Test
    fun scenario05_channelSelectionPersistsAcrossRestarts() {
        val sharedStore = InMemorySharedPreferences()

        val launch1 = createTestContext(updaterPrefs = sharedStore)
        assertEquals(UpdateChannel.STABLE, InAppUpdaterManager.getSelectedChannel(launch1))
        InAppUpdaterManager.setSelectedChannel(launch1, UpdateChannel.BETA)

        val launch2 = createTestContext(updaterPrefs = sharedStore)
        assertEquals(UpdateChannel.BETA, InAppUpdaterManager.getSelectedChannel(launch2))

        InAppUpdaterManager.setSelectedChannel(launch2, UpdateChannel.STABLE)
        val launch3 = createTestContext(updaterPrefs = sharedStore)
        assertEquals(UpdateChannel.STABLE, InAppUpdaterManager.getSelectedChannel(launch3))
    }

    // -------------------------------------------------------------------------
    // Scenario 6: App update preserves existing prefs & migrates legacy "nightly"
    // -------------------------------------------------------------------------

    @Test
    fun scenario06_preservesPreferencesOnUpgradeAndMigratesLegacyNightly() {
        val prefs = InMemorySharedPreferences()
        prefs.edit()
            .putString("selected_update_channel", "nightly")
            .putBoolean("auto_check_on_launch", false)
            .putBoolean("auto_install_apk", false)
            .apply()

        val ctx = createTestContext(updaterPrefs = prefs)
        assertEquals(UpdateChannel.BETA, InAppUpdaterManager.getSelectedChannel(ctx))
        // Persisted preference migrated from legacy "nightly" -> "beta"
        assertEquals("beta", prefs.getString("selected_update_channel", null))
        assertFalse(InAppUpdaterManager.isAutoCheckEnabled(ctx))
        assertFalse(InAppUpdaterManager.isAutoInstallEnabled(ctx))

        // Invalid corrupted preference safely falls back to STABLE
        prefs.edit().putString("selected_update_channel", "corrupted_channel").apply()
        assertEquals(UpdateChannel.STABLE, InAppUpdaterManager.getSelectedChannel(ctx))
    }

    // -------------------------------------------------------------------------
    // Scenario 7: Startup auto-check respects toggle, channel & deduplication
    // -------------------------------------------------------------------------

    @Test
    fun scenario07_startupAutoCheckRespectsChannelToggleAndDeduplicatesNotifications() = runBlocking {
        val prefs = InMemorySharedPreferences()
        val ctx = createTestContext(updaterPrefs = prefs)
        val betaOnlyServer = startLocalServer { exchange ->
            if (exchange.requestURI.path.endsWith("/releases")) {
                respondJson(
                    exchange,
                    200,
                    """
                    [
                      {
                        "tag_name": "v0.98-beta.1",
                        "name": "Beta 0.98",
                        "draft": false,
                        "prerelease": true,
                        "published_at": "2026-12-18T00:00:00Z",
                        "assets": []
                      }
                    ]
                    """.trimIndent()
                )
            } else {
                respondJson(exchange, 200, "[]")
            }
        }
        val betaOnlyEndpoint = UpdaterEndpointConfig(
            apiBaseUrl = "http://127.0.0.1:${betaOnlyServer.address.port}/repos/imposeprint-app/Imposeprint.app",
            allowLoopbackHttpForTests = true
        )

        // Stable user must NOT be notified about a Beta release
        InAppUpdaterManager.setSelectedChannel(ctx, UpdateChannel.STABLE)
        assertNull(
            InAppUpdaterManager.checkForStartupUpdateNotification(ctx, "0.96", betaOnlyEndpoint)
        )

        // Disabled auto-check must return null even on Beta channel
        InAppUpdaterManager.setSelectedChannel(ctx, UpdateChannel.BETA)
        InAppUpdaterManager.setAutoCheckEnabled(ctx, false)
        assertNull(
            InAppUpdaterManager.checkForStartupUpdateNotification(ctx, "0.96", betaOnlyEndpoint)
        )

        // Enabled auto-check notifies ONCE for v0.98-beta.1, then deduplicates
        InAppUpdaterManager.setAutoCheckEnabled(ctx, true)
        val firstNotif = InAppUpdaterManager.checkForStartupUpdateNotification(ctx, "0.96", betaOnlyEndpoint)
        assertNotNull(firstNotif)
        assertEquals("v0.98-beta.1", firstNotif?.latestRelease?.tagName)
        assertNull(
            "Same release tag should not repeatedly notify on next startup",
            InAppUpdaterManager.checkForStartupUpdateNotification(ctx, "0.96", betaOnlyEndpoint)
        )

        // Offline startup check returns null cleanly without crashing
        val closedPort = allocateUnusedPort()
        InAppUpdaterManager.clearCacheForTests()
        assertNull(
            InAppUpdaterManager.checkForStartupUpdateNotification(
                ctx,
                "0.96",
                UpdaterEndpointConfig(
                    apiBaseUrl = "http://127.0.0.1:$closedPort/repos/imposeprint-app/Imposeprint.app",
                    allowLoopbackHttpForTests = true
                )
            )
        )
    }

    // -------------------------------------------------------------------------
    // Scenario 8: Release without APK asset never fabricates raw main fallback
    // -------------------------------------------------------------------------

    @Test
    fun scenario08_releaseWithoutApkAssetReturnsHasValidApkAssetFalse() = runBlocking {
        val ctx = createTestContext()
        val server = startLocalServer { exchange ->
            if (exchange.requestURI.path.endsWith("/releases")) {
                respondJson(
                    exchange,
                    200,
                    """
                    [
                      {
                        "tag_name": "v0.99",
                        "name": "ImposePrint 0.99 Source Only",
                        "draft": false,
                        "prerelease": false,
                        "html_url": "https://github.com/imposeprint-app/Imposeprint.app/releases/tag/v0.99",
                        "assets": [
                          {
                            "name": "ImposePrint-v0.99-checksums.txt",
                            "size": 64,
                            "browser_download_url": "https://github.com/imposeprint-app/Imposeprint.app/releases/download/v0.99/ImposePrint-v0.99-checksums.txt"
                          }
                        ]
                      }
                    ]
                    """.trimIndent()
                )
            } else {
                respondJson(exchange, 200, "[]")
            }
        }
        val endpoint = UpdaterEndpointConfig(
            apiBaseUrl = "http://127.0.0.1:${server.address.port}/repos/imposeprint-app/Imposeprint.app",
            allowLoopbackHttpForTests = true
        )

        val result = InAppUpdaterManager.checkForUpdates(ctx, "0.96", UpdateChannel.STABLE, true, endpoint)
        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        val release = (result as UpdateCheckResult.UpdateAvailable).latestRelease
        assertFalse(release.hasValidApkAsset)
        assertNull(release.apkDownloadUrl)
        assertEquals("https://github.com/imposeprint-app/Imposeprint.app/releases/tag/v0.99", release.htmlUrl)
    }

    // -------------------------------------------------------------------------
    // Scenario 9: Missing or malformed tags & invalid JSON handled safely
    // -------------------------------------------------------------------------

    @Test
    fun scenario09_malformedTagsMissingFieldsAndInvalidJsonHandledGracefully() = runBlocking {
        val ctx = createTestContext()
        val server = startLocalServer { exchange ->
            val path = exchange.requestURI.path
            when {
                path == "/bad-tags/releases" -> respondJson(
                    exchange,
                    200,
                    """
                    [
                      { "tag_name": "", "prerelease": false, "draft": false },
                      { "tag_name": "latest", "prerelease": false, "draft": false },
                      { "tag_name": "v0.99", "draft": false }
                    ]
                    """.trimIndent()
                )
                path == "/corrupt-json/releases" -> respondText(exchange, 200, "{not valid json!!!")
                else -> respondJson(exchange, 200, "[]")
            }
        }
        val base = "http://127.0.0.1:${server.address.port}"

        val resMalformed = InAppUpdaterManager.checkForUpdates(
            ctx,
            "0.96",
            UpdateChannel.STABLE,
            true,
            UpdaterEndpointConfig("$base/bad-tags", allowLoopbackHttpForTests = true)
        )
        assertTrue("Expected NoReleasesYet, got $resMalformed", resMalformed is UpdateCheckResult.NoReleasesYet)
        val noRel = resMalformed as UpdateCheckResult.NoReleasesYet
        assertEquals(3, noRel.diagnostics.malformedMetadataExcluded)

        val resCorrupt = InAppUpdaterManager.checkForUpdates(
            ctx,
            "0.96",
            UpdateChannel.STABLE,
            true,
            UpdaterEndpointConfig("$base/corrupt-json", allowLoopbackHttpForTests = true)
        )
        assertTrue(resCorrupt is UpdateCheckResult.Error)
    }

    // -------------------------------------------------------------------------
    // Scenario 10: Conflicting release metadata excluded from Stable Build
    // -------------------------------------------------------------------------

    @Test
    fun scenario10_conflictingReleaseMetadataExcludedFromStableChannel() = runBlocking {
        val ctx = createTestContext()
        val server = startLocalServer { exchange ->
            if (exchange.requestURI.path.endsWith("/releases")) {
                respondJson(
                    exchange,
                    200,
                    """
                    [
                      {
                        "tag_name": "v0.98-beta.1",
                        "name": "Mislabelled Beta",
                        "draft": false,
                        "prerelease": false,
                        "assets": []
                      },
                      {
                        "tag_name": "v0.98-rc.1",
                        "name": "Mislabelled RC",
                        "draft": false,
                        "prerelease": false,
                        "assets": []
                      },
                      {
                        "tag_name": "v0.99",
                        "name": "GitHub Pre-release Without Suffix",
                        "draft": false,
                        "prerelease": true,
                        "assets": []
                      }
                    ]
                    """.trimIndent()
                )
            } else {
                respondJson(exchange, 200, "[]")
            }
        }
        val endpoint = UpdaterEndpointConfig(
            apiBaseUrl = "http://127.0.0.1:${server.address.port}/repos/imposeprint-app/Imposeprint.app",
            allowLoopbackHttpForTests = true
        )

        val stableResult = InAppUpdaterManager.checkForUpdates(ctx, "0.96", UpdateChannel.STABLE, true, endpoint)
        assertTrue(stableResult is UpdateCheckResult.NoReleasesYet)
        val diag = (stableResult as UpdateCheckResult.NoReleasesYet).diagnostics
        assertEquals(2, diag.conflictingMetadataExcluded)

        val betaResult = InAppUpdaterManager.checkForUpdates(ctx, "0.96", UpdateChannel.BETA, true, endpoint)
        assertTrue(betaResult is UpdateCheckResult.UpdateAvailable)
        val betaRelease = (betaResult as UpdateCheckResult.UpdateAvailable).latestRelease
        assertEquals("v0.99", betaRelease.tagName)
        assertNotNull(betaRelease.metadataWarning)
    }

    // -------------------------------------------------------------------------
    // Scenario 11: Unavailable network returns clean UpdateCheckResult.Error
    // -------------------------------------------------------------------------

    @Test
    fun scenario11_unavailableNetworkReturnsFriendlyError() = runBlocking {
        val ctx = createTestContext()
        val deadPort = allocateUnusedPort()
        val endpoint = UpdaterEndpointConfig(
            apiBaseUrl = "http://127.0.0.1:$deadPort/repos/imposeprint-app/Imposeprint.app",
            allowLoopbackHttpForTests = true
        )

        val result = InAppUpdaterManager.checkForUpdates(ctx, "0.96", UpdateChannel.STABLE, true, endpoint)
        assertTrue("Expected UpdateCheckResult.Error, got $result", result is UpdateCheckResult.Error)
        assertFalse((result as UpdateCheckResult.Error).isRateLimited)
    }

    // -------------------------------------------------------------------------
    // Scenario 12: GitHub API rate limit (403/429) & ETag 304 caching
    // -------------------------------------------------------------------------

    @Test
    fun scenario12_rateLimiting403And429PlusEtag304Cache() = runBlocking {
        val ctx = createTestContext()
        val callCounter = AtomicInteger(0)
        val lastIfNoneMatch = AtomicReference<String?>(null)

        val server = startLocalServer { exchange ->
            val path = exchange.requestURI.path
            when {
                path == "/rate-403/releases" -> {
                    exchange.responseHeaders.add("Retry-After", "90")
                    respondJson(exchange, 403, """{"message":"API rate limit exceeded"}""")
                }
                path == "/rate-429/releases" -> {
                    val resetEpoch = (System.currentTimeMillis() / 1000L) + 120L
                    exchange.responseHeaders.add("X-RateLimit-Reset", resetEpoch.toString())
                    respondJson(exchange, 429, """{"message":"secondary rate limit"}""")
                }
                path == "/etag-repo/releases" -> {
                    lastIfNoneMatch.set(exchange.requestHeaders.getFirst("If-None-Match"))
                    val count = callCounter.incrementAndGet()
                    if (count == 1) {
                        exchange.responseHeaders.add("ETag", "\"etag-v097\"")
                        respondJson(
                            exchange,
                            200,
                            """
                            [
                              {
                                "tag_name": "v0.97",
                                "name": "Cached 0.97",
                                "draft": false,
                                "prerelease": false,
                                "published_at": "2026-12-18T00:00:00Z",
                                "assets": []
                              }
                            ]
                            """.trimIndent()
                        )
                    } else {
                        exchange.sendResponseHeaders(304, -1)
                        exchange.close()
                    }
                }
                else -> respondJson(exchange, 200, "[]")
            }
        }
        val base = "http://127.0.0.1:${server.address.port}"

        val r403 = InAppUpdaterManager.checkForUpdates(
            ctx,
            "0.96",
            UpdateChannel.STABLE,
            true,
            UpdaterEndpointConfig("$base/rate-403", allowLoopbackHttpForTests = true)
        ) as UpdateCheckResult.Error
        assertTrue(r403.isRateLimited)
        assertEquals(90L, r403.retryAfterSeconds)

        val r429 = InAppUpdaterManager.checkForUpdates(
            ctx,
            "0.96",
            UpdateChannel.STABLE,
            true,
            UpdaterEndpointConfig("$base/rate-429", allowLoopbackHttpForTests = true)
        ) as UpdateCheckResult.Error
        assertTrue(r429.isRateLimited)
        assertTrue((r429.retryAfterSeconds ?: 0L) in 1L..125L)

        val etagEndpoint = UpdaterEndpointConfig("$base/etag-repo", allowLoopbackHttpForTests = true)
        val first = InAppUpdaterManager.checkForUpdates(ctx, "0.96", UpdateChannel.STABLE, true, etagEndpoint)
        assertFalse((first as UpdateCheckResult.UpdateAvailable).fromCache)

        val second = InAppUpdaterManager.checkForUpdates(ctx, "0.96", UpdateChannel.STABLE, true, etagEndpoint)
        assertEquals("\"etag-v097\"", lastIfNoneMatch.get())
        assertTrue((second as UpdateCheckResult.UpdateAvailable).fromCache)
        assertEquals("v0.97", second.latestRelease.tagName)
    }

    // -------------------------------------------------------------------------
    // Scenario 13: Download interruption recovery (Range 206), SHA-256 & safety
    // -------------------------------------------------------------------------

    @Test
    fun scenario13_downloadInterruptionResumesWithRangeAndEnforcesSha256AndChannelSafety() = runBlocking {
        val ctx = createTestContext()
        val payload = ByteArray(2048) { idx -> (idx * 31 + 7).toByte() }
        // Valid ZIP magic header 'PK\u0003\u0004'
        payload[0] = 0x50
        payload[1] = 0x4B
        payload[2] = 0x03
        payload[3] = 0x04
        val validSha256 = sha256Hex(payload)
        val attemptCount = AtomicInteger(0)
        val observedRangeHeader = AtomicReference<String?>(null)

        val server = startLocalServer { exchange ->
            if (exchange.requestURI.path == "/apk/ImposePrint-v0.98.apk") {
                val attempt = attemptCount.incrementAndGet()
                val rangeHeader = exchange.requestHeaders.getFirst("Range")
                observedRangeHeader.set(rangeHeader)
                if (attempt == 1) {
                    // Advertise full Content-Length but abort mid-stream after 512 bytes
                    exchange.responseHeaders.add("Content-Type", "application/vnd.android.package-archive")
                    exchange.sendResponseHeaders(200, payload.size.toLong())
                    exchange.responseBody.use { out ->
                        out.write(payload, 0, 512)
                        out.flush()
                    }
                } else {
                    val startOffset = rangeHeader
                        ?.removePrefix("bytes=")
                        ?.substringBefore("-")
                        ?.toIntOrNull()
                        ?: 0
                    val remaining = payload.copyOfRange(startOffset, payload.size)
                    exchange.responseHeaders.add(
                        "Content-Range",
                        "bytes $startOffset-${payload.size - 1}/${payload.size}"
                    )
                    exchange.sendResponseHeaders(206, remaining.size.toLong())
                    exchange.responseBody.use { out ->
                        out.write(remaining)
                    }
                }
            } else {
                respondText(exchange, 404, "missing")
            }
        }
        val apkUrl = "http://127.0.0.1:${server.address.port}/apk/ImposePrint-v0.98.apk"

        // 13a. Interrupted first attempt preserves .part file
        val statesAttempt1 = mutableListOf<ApkDownloadState>()
        InAppUpdaterManager.downloadAndInstallApk(
            context = ctx,
            downloadUrl = apkUrl,
            versionTag = "v0.98",
            expectedSizeBytes = payload.size.toLong(),
            expectedSha256 = validSha256,
            channel = UpdateChannel.STABLE,
            autoInstall = false,
            allowLoopbackHttpForTests = true,
            uiDispatcher = Dispatchers.Unconfined
        ) { statesAttempt1.add(it) }

        assertTrue(statesAttempt1.lastOrNull() is ApkDownloadState.Error)
        val partFile = File(ctx.cacheDir, "updates/ImposePrint-v0.98.apk.part")
        assertTrue("Partial file should be retained for resume", partFile.exists())
        assertEquals(512L, partFile.length())

        // 13b. Second attempt sends Range: bytes=512-, resumes via 206, validates SHA-256, finishes cleanly
        val statesAttempt2 = mutableListOf<ApkDownloadState>()
        InAppUpdaterManager.downloadAndInstallApk(
            context = ctx,
            downloadUrl = apkUrl,
            versionTag = "v0.98",
            expectedSizeBytes = payload.size.toLong(),
            expectedSha256 = validSha256,
            channel = UpdateChannel.STABLE,
            autoInstall = false,
            allowLoopbackHttpForTests = true,
            uiDispatcher = Dispatchers.Unconfined
        ) { statesAttempt2.add(it) }

        assertEquals("bytes=512-", observedRangeHeader.get())
        val downloadingStates = statesAttempt2.filterIsInstance<ApkDownloadState.Downloading>()
        assertTrue(downloadingStates.any { it.resumedFromBytes == 512L })
        val finalState = statesAttempt2.lastOrNull()
        assertTrue("Expected ReadyToInstall after resume, got $finalState", finalState is ApkDownloadState.ReadyToInstall)
        val finalApk = (finalState as ApkDownloadState.ReadyToInstall).apkFile
        assertEquals(payload.size.toLong(), finalApk.length())
        assertFalse(partFile.exists())

        // 13c. Wrong SHA-256 rejects file safely
        val statesBadHash = mutableListOf<ApkDownloadState>()
        InAppUpdaterManager.downloadAndInstallApk(
            context = ctx,
            downloadUrl = apkUrl,
            versionTag = "v0.98-hashcheck",
            expectedSizeBytes = payload.size.toLong(),
            expectedSha256 = "f".repeat(64),
            channel = UpdateChannel.STABLE,
            autoInstall = false,
            allowLoopbackHttpForTests = true,
            uiDispatcher = Dispatchers.Unconfined
        ) { statesBadHash.add(it) }

        val badHashFinal = statesBadHash.lastOrNull() as? ApkDownloadState.Error
        assertNotNull(badHashFinal)
        assertTrue(badHashFinal!!.message.contains("SHA-256 mismatch"))

        // 13d. Pre-release tag blocked on Stable channel
        val statesBlocked = mutableListOf<ApkDownloadState>()
        InAppUpdaterManager.downloadAndInstallApk(
            context = ctx,
            downloadUrl = apkUrl,
            versionTag = "v0.99-beta.1",
            expectedSizeBytes = payload.size.toLong(),
            expectedSha256 = validSha256,
            channel = UpdateChannel.STABLE,
            autoInstall = false,
            allowLoopbackHttpForTests = true,
            uiDispatcher = Dispatchers.Unconfined
        ) { statesBlocked.add(it) }

        val blockedErr = statesBlocked.lastOrNull() as? ApkDownloadState.Error
        assertNotNull(blockedErr)
        assertTrue(blockedErr!!.message.contains("Blocked pre-release"))
    }

    // -------------------------------------------------------------------------
    // Scenario 14: Version parsing & semantic comparison rules
    // -------------------------------------------------------------------------

    @Test
    fun scenario14_versionComparisonPreReleasesFixRevisionsAndSuffixes() {
        assertTrue(InAppUpdaterManager.hasValidVersionNumber("v0.96"))
        assertTrue(InAppUpdaterManager.hasValidVersionNumber("v0.97-beta.1"))
        assertFalse(InAppUpdaterManager.hasValidVersionNumber("latest"))
        assertFalse(InAppUpdaterManager.hasValidVersionNumber(""))

        assertTrue(InAppUpdaterManager.compareVersions("v0.97", "0.96") > 0)
        assertTrue(InAppUpdaterManager.compareVersions("v1.00", "0.96") > 0)
        assertTrue(InAppUpdaterManager.compareVersions("v0.97", "v0.97-beta.1") > 0)
        assertTrue(InAppUpdaterManager.compareVersions("v0.97-beta.2", "v0.97-beta.1") > 0)
        assertTrue(InAppUpdaterManager.compareVersions("v0.97-rc1", "v0.97-beta.3") > 0)
        assertTrue(InAppUpdaterManager.compareVersions("v0.96-fix-1", "0.96") > 0)
        assertEquals(0, InAppUpdaterManager.compareVersions("0.96v", "v0.96"))
        assertTrue(InAppUpdaterManager.compareVersions("0.97v", "v0.97-pre-release") > 0)
        assertTrue(InAppUpdaterManager.compareVersions("v0.90-pre-release", "0.10.3") > 0)
    }

    // -------------------------------------------------------------------------
    // Test Helpers (InMemorySharedPreferences, Test ContextWrapper, HttpServer)
    // -------------------------------------------------------------------------

    private fun startLocalServer(
        handler: (com.sun.net.httpserver.HttpExchange) -> Unit
    ): HttpServer {
        val server = HttpServer.create(InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0)
        server.createContext("/") { exchange -> handler(exchange) }
        server.start()
        activeServer = server
        return server
    }

    private fun respondJson(
        exchange: com.sun.net.httpserver.HttpExchange,
        status: Int,
        json: String
    ) {
        val bytes = json.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
        exchange.sendResponseHeaders(status, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    private fun respondText(
        exchange: com.sun.net.httpserver.HttpExchange,
        status: Int,
        text: String
    ) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "text/plain; charset=utf-8")
        exchange.sendResponseHeaders(status, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    private fun allocateUnusedPort(): Int {
        val sock = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val port = sock.localPort
        sock.close()
        return port
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun createTestContext(
        updaterPrefs: SharedPreferences = InMemorySharedPreferences(),
        extraPrefs: Map<String, SharedPreferences> = emptyMap()
    ): Context {
        val instanceDir = File(tempRoot, "ctx_${System.nanoTime()}").apply { mkdirs() }
        val cacheDirFile = File(instanceDir, "cache").apply { mkdirs() }
        val filesDirFile = File(instanceDir, "files").apply { mkdirs() }
        val prefsMap = HashMap<String, SharedPreferences>().apply {
            put("updater_prefs", updaterPrefs)
            putAll(extraPrefs)
        }
        return object : ContextWrapper(null) {
            override fun getPackageName(): String = "com.aistudio.pageweaver.vzkqyp"
            override fun getCacheDir(): File = cacheDirFile
            override fun getFilesDir(): File = filesDirFile
            override fun getApplicationContext(): Context = this
            override fun getPackageManager(): PackageManager {
                throw UnsupportedOperationException("No PackageManager in pure JVM unit test")
            }

            override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
                return prefsMap.getOrPut(name) { InMemorySharedPreferences() }
            }
        }
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = LinkedHashMap<String, Any?>()
        private val listeners = LinkedHashSet<SharedPreferences.OnSharedPreferenceChangeListener>()

        override fun getAll(): MutableMap<String, *> = LinkedHashMap(data)
        override fun getString(key: String?, defValue: String?): String? = (data[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = LinkedHashMap<String, Any?>()
            private val removed = LinkedHashSet<String>()
            private var clearAll = false

            override fun putString(key: String, value: String?) = apply {
                if (value == null) removed.add(key) else pending[key] = value
            }
            override fun putStringSet(key: String, values: MutableSet<String>?) = apply {
                if (values == null) removed.add(key) else pending[key] = values.toSet()
            }
            override fun putInt(key: String, value: Int) = apply { pending[key] = value }
            override fun putLong(key: String, value: Long) = apply { pending[key] = value }
            override fun putFloat(key: String, value: Float) = apply { pending[key] = value }
            override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }
            override fun remove(key: String) = apply { removed.add(key); pending.remove(key) }
            override fun clear() = apply { clearAll = true; pending.clear(); removed.clear() }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                if (clearAll) data.clear()
                removed.forEach { data.remove(it) }
                pending.forEach { (k, v) -> data[k] = v }
                val changedKeys = (removed + pending.keys).toList()
                listeners.forEach { listener ->
                    changedKeys.forEach { k -> listener.onSharedPreferenceChanged(this@InMemorySharedPreferences, k) }
                }
            }
        }

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
            listeners.add(listener)
        }

        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
            listeners.remove(listener)
        }
    }
}
