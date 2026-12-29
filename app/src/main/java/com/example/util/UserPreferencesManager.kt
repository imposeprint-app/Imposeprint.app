package com.example.util

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import com.example.data.PageWeaverDatabase
import com.example.model.ExpressiveMorphConfig
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.SheetOrientation
import com.example.model.UserPreferences
import com.example.model.WatermarkPosition
import com.example.model.WorkspaceLayoutConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

class UserPreferencesManager(private val context: Context) {
    private val database = PageWeaverDatabase.getInstance(context)
    private val prefs: SharedPreferences = context.getSharedPreferences("pageweaver_user_preferences", Context.MODE_PRIVATE)
    private val firstBootPrefs: SharedPreferences = context.getSharedPreferences(FIRST_BOOT_PREFS_NAME, Context.MODE_PRIVATE)
    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val writeLock = Any()
    @Volatile
    private var hasLocalMutation = false

    private val _userPreferences = MutableStateFlow(UserPreferences.DEFAULT)
    val userPreferences: StateFlow<UserPreferences> = _userPreferences

    init {
        ioScope.launch {
            val loaded = loadPreferences()
            synchronized(writeLock) {
                if (!hasLocalMutation) {
                    _userPreferences.value = loaded
                    PerformanceGovernor.setActiveTier(loaded.performanceTier)
                }
            }
        }
    }

    fun getPreferences(): UserPreferences = _userPreferences.value

    private fun loadPreferences(): UserPreferences {
        val dbJson = runCatching { database.getPreferenceString(KEY_PREFERENCES_JSON) }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }.getOrNull()
        val rawJson = dbJson ?: prefs.getString(KEY_PREFERENCES_JSON, null)
        if (rawJson != null) {
            try {
                val obj = JSONObject(rawJson)
                val parsed = parseUserPreferences(obj)
                if (dbJson == null) {
                    // One-time migration from legacy SharedPreferences into SQLite
                    runCatching { database.putPreferenceString(KEY_PREFERENCES_JSON, rawJson) }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }
                    prefs.edit().remove(KEY_PREFERENCES_JSON).apply()
                }
                val migratedFlag = runCatching { database.getPreferenceString(KEY_V005_DEFAULTS_MIGRATED) }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }.getOrNull() == "true" ||
                    prefs.getBoolean(KEY_V005_DEFAULTS_MIGRATED, false)
                if (!migratedFlag) {
                    val migrated = parsed.copy(
                        defaultDrawMargins = false,
                        defaultMarginPt = 0f,
                        defaultSpacingPt = 0f,
                        defaultShowCutLines = false,
                        defaultExpandOddFinalPage = true,
                        defaultBleedPt = 0f,
                        defaultSafeMarginPt = 0f,
                        defaultShowSafeZoneGuide = false,
                        defaultShowBleedGuide = false,
                        workspaceTopBarActions = com.example.model.WorkspaceBarItem.DEFAULT_TOP_BAR,
                        workspaceBottomBarActions = parsed.workspaceBottomBarActions.filterNot { it == "edit_pages" }
                    )
                    runCatching { database.putPreferenceString(KEY_V005_DEFAULTS_MIGRATED, "true") }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }
                    prefs.edit().putBoolean(KEY_V005_DEFAULTS_MIGRATED, true).apply()
                    savePreferences(migrated)
                    return migrated
                }
                return parsed
            } catch (e: Exception) {
                AppLogger.w("UserPreferencesManager", "Failed to parse stored preferences", e)
            }
        }
        runCatching { database.putPreferenceString(KEY_V005_DEFAULTS_MIGRATED, "true") }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }
        prefs.edit().putBoolean(KEY_V005_DEFAULTS_MIGRATED, true).apply()
        return UserPreferences.DEFAULT
    }

    private fun parseUserPreferences(obj: JSONObject): UserPreferences {
        val countryCurrencyDefault = UserPreferences.currencyForCountry(java.util.Locale.getDefault().country)
        return UserPreferences(
            defaultLayoutMode = try {
                LayoutMode.valueOf(obj.optString("defaultLayoutMode", LayoutMode.TWO_IN_ONE.name))
            } catch (_: Exception) { LayoutMode.TWO_IN_ONE },
            defaultImpositionOrder = try {
                ImpositionOrder.valueOf(obj.optString("defaultImpositionOrder", ImpositionOrder.SEQUENTIAL.name))
            } catch (_: Exception) { ImpositionOrder.SEQUENTIAL },
            defaultPaperSize = try {
                PaperSize.valueOf(obj.optString("defaultPaperSize", PaperSize.A4.name))
            } catch (_: Exception) { PaperSize.A4 },
            defaultOrientation = try {
                SheetOrientation.valueOf(obj.optString("defaultOrientation", SheetOrientation.AUTO.name))
            } catch (_: Exception) { SheetOrientation.AUTO },
            defaultDrawMargins = obj.optBoolean("defaultDrawMargins", false),
            defaultMarginPt = sanitizeFiniteFloat(obj.optDouble("defaultMarginPt", 0.0), 0f, 0f, 144f),
            defaultSpacingPt = sanitizeFiniteFloat(obj.optDouble("defaultSpacingPt", 0.0), 0f, 0f, 144f),
            defaultShowCutLines = obj.optBoolean("defaultShowCutLines", false),
            defaultShowSheetPageNumbers = obj.optBoolean("defaultShowSheetPageNumbers", false),
            defaultShowOriginalBadge = obj.optBoolean("defaultShowOriginalBadge", false),
            defaultExpandOddFinalPage = obj.optBoolean("defaultExpandOddFinalPage", true),
            defaultRotateExpandedOddPage = obj.optBoolean("defaultRotateExpandedOddPage", true),
            defaultBleedPt = sanitizeFiniteFloat(obj.optDouble("defaultBleedPt", 0.0), 0f, 0f, 72f),
            defaultCropMarkOffsetPt = sanitizeFiniteFloat(obj.optDouble("defaultCropMarkOffsetPt", 4.0), 4f, 0f, 72f),
            defaultCropMarkLengthPt = sanitizeFiniteFloat(obj.optDouble("defaultCropMarkLengthPt", 12.0), 12f, 2f, 72f),
            defaultCropMarkWeightPt = sanitizeFiniteFloat(obj.optDouble("defaultCropMarkWeightPt", 0.75), 0.75f, 0.25f, 6f),
            defaultSafeMarginPt = sanitizeFiniteFloat(obj.optDouble("defaultSafeMarginPt", 0.0), 0f, 0f, 144f),
            defaultShowSafeZoneGuide = obj.optBoolean("defaultShowSafeZoneGuide", false),
            defaultShowBleedGuide = obj.optBoolean("defaultShowBleedGuide", false),
            defaultShowPrinterSlug = obj.optBoolean("defaultShowPrinterSlug", false),
            defaultWatermarkText = obj.optString("defaultWatermarkText", ""),
            defaultWatermarkOpacity = sanitizeFiniteFloat(obj.optDouble("defaultWatermarkOpacity", 0.20), 0.20f, 0.05f, 1f),
            defaultWatermarkPosition = try {
                WatermarkPosition.valueOf(obj.optString("defaultWatermarkPosition", WatermarkPosition.DIAGONAL.name))
            } catch (_: Exception) {
                WatermarkPosition.DIAGONAL
            },
            defaultCostPerSheet = sanitizeFiniteFloat(obj.optDouble("defaultCostPerSheet", 0.05), 0.05f, 0f, 10000f),
            defaultCurrencySymbol = obj.optString("defaultCurrencySymbol", countryCurrencyDefault).ifBlank { countryCurrencyDefault },
            defaultMeasurementUnit = obj.optString("defaultMeasurementUnit", "mm").let { unit ->
                if (unit in SUPPORTED_MEASUREMENT_UNITS) unit else "mm"
            },
            autoDraftEnabled = obj.optBoolean("autoDraftEnabled", true),
            uiFontScale = sanitizeFiniteFloat(obj.optDouble("uiFontScale", 1.0), 1.0f, 0.5f, 2.5f),
            homeTopBarActions = run {
                val list = mutableListOf<String>()
                val arr = obj.optJSONArray("homeTopBarActions")
                if (arr != null) {
                    for (i in 0 until arr.length()) list.add(arr.getString(i))
                    val legacyClutteredDefault = listOf("search", "filter_sort", "direct_print", "handbook", "storage", "settings")
                    if (list == legacyClutteredDefault) {
                        com.example.model.HomeBarItem.DEFAULT_TOP_BAR
                    } else {
                        list
                    }
                } else {
                    com.example.model.HomeBarItem.DEFAULT_TOP_BAR
                }
            },
            homeBottomBarActions = run {
                val list = mutableListOf<String>()
                val arr = obj.optJSONArray("homeBottomBarActions")
                if (arr != null) {
                    for (i in 0 until arr.length()) list.add(arr.getString(i))
                    list
                } else {
                    com.example.model.HomeBarItem.DEFAULT_BOTTOM_BAR
                }
            },
            workspaceTopBarActions = run {
                val list = mutableListOf<String>()
                val arr = obj.optJSONArray("workspaceTopBarActions")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val id = arr.getString(i)
                        if (id != "edit_pages") list.add(id)
                    }
                    if (list.isEmpty()) com.example.model.WorkspaceBarItem.DEFAULT_TOP_BAR else list
                } else {
                    com.example.model.WorkspaceBarItem.DEFAULT_TOP_BAR
                }
            },
            workspaceBottomBarActions = run {
                val list = mutableListOf<String>()
                val arr = obj.optJSONArray("workspaceBottomBarActions")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val id = arr.getString(i)
                        if (id != "edit_pages") list.add(id)
                    }
                    list
                } else {
                    com.example.model.WorkspaceBarItem.DEFAULT_BOTTOM_BAR
                }
            },
            lastExternalBackupFolderLabel = obj.optString("lastExternalBackupFolderLabel", ""),
            defaultPdfAuthor = obj.optString("defaultPdfAuthor", ""),
            defaultPdfKeywords = obj.optString("defaultPdfKeywords", ""),
            defaultPdfSubject = obj.optString("defaultPdfSubject", ""),
            defaultSanitizeMetadata = obj.optBoolean("defaultSanitizeMetadata", false),
            workspaceLayoutConfig = WorkspaceLayoutConfig.fromJsonObject(obj.optJSONObject("workspaceLayoutConfig")),
            expressiveMorphConfig = ExpressiveMorphConfig.fromJsonObject(obj.optJSONObject("expressiveMorphConfig")),
            performanceTier = try {
                DevicePerformanceTier.valueOf(obj.optString("performanceTier", DevicePerformanceTier.ALL_CORE_FAST.name))
            } catch (_: Exception) {
                DevicePerformanceTier.ALL_CORE_FAST
            },
            animationsEnabled = obj.optBoolean("animationsEnabled", true),
            animationSpeedScale = sanitizeFiniteFloat(obj.optDouble("animationSpeedScale", 1.0), 1.0f, 0.5f, 1.5f)
        )
    }

    private fun toJsonObject(preferences: UserPreferences): JSONObject {
        return JSONObject().apply {
            put("defaultLayoutMode", preferences.defaultLayoutMode.name)
            put("defaultImpositionOrder", preferences.defaultImpositionOrder.name)
            put("defaultPaperSize", preferences.defaultPaperSize.name)
            put("defaultOrientation", preferences.defaultOrientation.name)
            put("defaultDrawMargins", preferences.defaultDrawMargins)
            put("defaultMarginPt", preferences.defaultMarginPt.toDouble())
            put("defaultSpacingPt", preferences.defaultSpacingPt.toDouble())
            put("defaultShowCutLines", preferences.defaultShowCutLines)
            put("defaultShowSheetPageNumbers", preferences.defaultShowSheetPageNumbers)
            put("defaultShowOriginalBadge", preferences.defaultShowOriginalBadge)
            put("defaultExpandOddFinalPage", preferences.defaultExpandOddFinalPage)
            put("defaultRotateExpandedOddPage", preferences.defaultRotateExpandedOddPage)
            put("defaultBleedPt", preferences.defaultBleedPt.toDouble())
            put("defaultCropMarkOffsetPt", preferences.defaultCropMarkOffsetPt.toDouble())
            put("defaultCropMarkLengthPt", preferences.defaultCropMarkLengthPt.toDouble())
            put("defaultCropMarkWeightPt", preferences.defaultCropMarkWeightPt.toDouble())
            put("defaultSafeMarginPt", preferences.defaultSafeMarginPt.toDouble())
            put("defaultShowSafeZoneGuide", preferences.defaultShowSafeZoneGuide)
            put("defaultShowBleedGuide", preferences.defaultShowBleedGuide)
            put("defaultShowPrinterSlug", preferences.defaultShowPrinterSlug)
            put("defaultWatermarkText", preferences.defaultWatermarkText)
            put("defaultWatermarkOpacity", preferences.defaultWatermarkOpacity.toDouble())
            put("defaultWatermarkPosition", preferences.defaultWatermarkPosition.name)
            put("defaultCostPerSheet", preferences.defaultCostPerSheet.toDouble())
            put("defaultCurrencySymbol", preferences.defaultCurrencySymbol)
            put("defaultMeasurementUnit", preferences.defaultMeasurementUnit)
            put("autoDraftEnabled", preferences.autoDraftEnabled)
            put("uiFontScale", preferences.uiFontScale.toDouble())

            val topArr = org.json.JSONArray()
            preferences.homeTopBarActions.forEach { topArr.put(it) }
            put("homeTopBarActions", topArr)

            val bottomArr = org.json.JSONArray()
            preferences.homeBottomBarActions.forEach { bottomArr.put(it) }
            put("homeBottomBarActions", bottomArr)

            val wsTopArr = org.json.JSONArray()
            preferences.workspaceTopBarActions.filterNot { it == "edit_pages" }.forEach { wsTopArr.put(it) }
            put("workspaceTopBarActions", wsTopArr)

            val wsBottomArr = org.json.JSONArray()
            preferences.workspaceBottomBarActions.filterNot { it == "edit_pages" }.forEach { wsBottomArr.put(it) }
            put("workspaceBottomBarActions", wsBottomArr)
            put("lastExternalBackupFolderLabel", preferences.lastExternalBackupFolderLabel)
            put("defaultPdfAuthor", preferences.defaultPdfAuthor)
            put("defaultPdfKeywords", preferences.defaultPdfKeywords)
            put("defaultPdfSubject", preferences.defaultPdfSubject)
            put("defaultSanitizeMetadata", preferences.defaultSanitizeMetadata)
            put("workspaceLayoutConfig", preferences.workspaceLayoutConfig.toJsonObject())
            put("expressiveMorphConfig", preferences.expressiveMorphConfig.toJsonObject())
            put("performanceTier", preferences.performanceTier.name)
            put("animationsEnabled", preferences.animationsEnabled)
            put("animationSpeedScale", preferences.animationSpeedScale.toDouble())
        }
    }

    fun savePreferences(preferences: UserPreferences) {
        try {
            val cleaned = preferences.copy(
                workspaceTopBarActions = preferences.workspaceTopBarActions.filterNot { it == "edit_pages" },
                workspaceBottomBarActions = preferences.workspaceBottomBarActions.filterNot { it == "edit_pages" }
            )
            synchronized(writeLock) {
                hasLocalMutation = true
                _userPreferences.value = cleaned
                PerformanceGovernor.setActiveTier(cleaned.performanceTier)
            }
            ioScope.launch {
                synchronized(writeLock) {
                    runCatching {
                        val latestSerialized = toJsonObject(_userPreferences.value).toString()
                        database.putPreferenceString(KEY_PREFERENCES_JSON, latestSerialized)
                    }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }
                }
            }
        } catch (e: Exception) {
            AppLogger.w("UserPreferencesManager", "Failed to save preferences", e)
        }
    }

    /**
     * Exports all app settings, theme/tonal glow configuration, and selected in-app language as formatted JSON.
     */
    fun exportFullBackupJson(themePrefs: ThemePreferences, appLocaleTag: String): String {
        val root = JSONObject().apply {
            put("backupVersion", 1)
            put("appName", "ImposePrint")
            put("appVersion", InAppUpdaterManager.CURRENT_APP_VERSION)
            put("exportedAtMs", System.currentTimeMillis())
            put("appLocaleTag", appLocaleTag)
            put("userPreferences", toJsonObject(_userPreferences.value))
            put("themePreferences", themePrefs.exportToJson())
        }
        return root.toString(2)
    }

    /**
     * Restores app settings, theme configuration, and language from an exported JSON backup.
     */
    fun importFullBackupJson(
        rawJson: String,
        themePrefs: ThemePreferences,
        appContext: Context
    ): Result<UserPreferences> {
        return try {
            val root = JSONObject(rawJson)
            if (!isRecognizedBackupJson(root)) {
                return Result.failure(IllegalArgumentException("Not a valid ImposePrint settings backup file"))
            }
            val prefsObj = root.optJSONObject("userPreferences") ?: root
            val restoredPrefs = parseUserPreferences(prefsObj)
            savePreferences(restoredPrefs)

            root.optJSONObject("themePreferences")?.let { themeObj ->
                themePrefs.importFromJson(themeObj)
            }
            val localeTag = root.optString("appLocaleTag", "")
            if (localeTag.isNotBlank()) {
                LocaleHelper.setAppLocale(appContext, localeTag)
            }
            Result.success(restoredPrefs)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun resetToDefaults(): UserPreferences {
        val defaults = UserPreferences.DEFAULT
        savePreferences(defaults)
        return defaults
    }

    /**
     * Detects whether this installation was updated over an existing install (lastUpdateTime > firstInstallTime).
     * Tutorials must only auto-launch on a true first boot, never after an app update.
     */
    private fun isUpdatedAppInstall(): Boolean {
        return runCatching {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            isUpdateInstallTimestamps(
                firstInstallTimeMs = pkgInfo.firstInstallTime,
                lastUpdateTimeMs = pkgInfo.lastUpdateTime
            )
        }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }.getOrDefault(false)
    }

    private fun onboardingSentinelFile(): File = File(context.filesDir, SENTINEL_APP_TUTORIAL_DONE)

    private fun workspaceSentinelFile(): File = File(context.filesDir, SENTINEL_WORKSPACE_TUTORIAL_DONE)

    /**
     * Fast, zero-SQLite / zero-IPC check suitable for first-frame Compose state initialization.
     * Returns `true` when completion is already confirmed in SharedPreferences, or `null` when
     * full verification (sentinel file, SQLite, PackageManager update check) should run on IO.
     */
    fun hasCompletedOnboardingTutorialFast(): Boolean? {
        if (firstBootPrefs.getBoolean(KEY_FIRST_BOOT_TUTORIAL_DONE, false)) {
            return true
        }
        if (prefs.getBoolean(KEY_LEGACY_ONBOARDING_V1, false) ||
            prefs.getBoolean(KEY_LEGACY_ONBOARDING_V2, false)
        ) {
            return true
        }
        return null
    }

    /**
     * Synchronously checks whether the first-boot interactive app tutorial has already completed
     * or should be skipped (e.g., on an app update).
     * Triple-backed by dedicated SharedPreferences (.commit()), sentinel file, and SQLite.
     */
    fun hasCompletedOnboardingTutorial(): Boolean {
        if (firstBootPrefs.getBoolean(KEY_FIRST_BOOT_TUTORIAL_DONE, false)) {
            return true
        }
        if (onboardingSentinelFile().exists()) {
            firstBootPrefs.edit().putBoolean(KEY_FIRST_BOOT_TUTORIAL_DONE, true).commit()
            return true
        }
        if (prefs.getBoolean(KEY_LEGACY_ONBOARDING_V1, false) ||
            prefs.getBoolean(KEY_LEGACY_ONBOARDING_V2, false)
        ) {
            markOnboardingTutorialCompleted()
            return true
        }
        val dbDone = runCatching {
            database.getPreferenceString(KEY_FIRST_BOOT_TUTORIAL_DONE) == "true" ||
                database.getPreferenceString(KEY_LEGACY_ONBOARDING_V1) == "true" ||
                database.getPreferenceString(KEY_LEGACY_ONBOARDING_V2) == "true"
        }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }.getOrDefault(false)
        if (dbDone) {
            markOnboardingTutorialCompleted()
            return true
        }
        // Never auto-show first-boot tutorial when updating an existing app installation
        if (isUpdatedAppInstall()) {
            markOnboardingTutorialCompleted()
            return true
        }
        return false
    }

    /**
     * Marks the first-boot interactive app tutorial as permanently completed so it never auto-launches
     * on subsequent boots or future app updates.
     */
    fun markOnboardingTutorialCompleted() {
        firstBootPrefs.edit().putBoolean(KEY_FIRST_BOOT_TUTORIAL_DONE, true).commit()
        prefs.edit()
            .putBoolean(KEY_LEGACY_ONBOARDING_V1, true)
            .putBoolean(KEY_LEGACY_ONBOARDING_V2, true)
            .commit()
        runCatching { onboardingSentinelFile().createNewFile() }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }
        ioScope.launch {
            synchronized(writeLock) {
                runCatching {
                    database.putPreferenceString(KEY_FIRST_BOOT_TUTORIAL_DONE, "true")
                }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }
            }
        }
    }

    /**
     * Synchronously checks whether the first-entry main workspace interactive tour has already completed
     * or should be skipped (e.g., on an app update).
     */
    fun hasCompletedWorkspaceTutorial(): Boolean {
        if (firstBootPrefs.getBoolean(KEY_WORKSPACE_TUTORIAL_DONE, false)) {
            return true
        }
        if (workspaceSentinelFile().exists()) {
            firstBootPrefs.edit().putBoolean(KEY_WORKSPACE_TUTORIAL_DONE, true).commit()
            return true
        }
        if (prefs.getBoolean(KEY_LEGACY_WORKSPACE_V1, false)) {
            markWorkspaceTutorialCompleted()
            return true
        }
        val dbDone = runCatching {
            database.getPreferenceString(KEY_WORKSPACE_TUTORIAL_DONE) == "true" ||
                database.getPreferenceString(KEY_LEGACY_WORKSPACE_V1) == "true"
        }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }.getOrDefault(false)
        if (dbDone) {
            markWorkspaceTutorialCompleted()
            return true
        }
        // Never auto-show workspace tour on an app update
        if (isUpdatedAppInstall()) {
            markWorkspaceTutorialCompleted()
            return true
        }
        return false
    }

    /**
     * Marks the first-entry workspace interactive tour as permanently completed so it only auto-runs once
     * and never re-runs on future launches or updates.
     */
    fun markWorkspaceTutorialCompleted() {
        firstBootPrefs.edit().putBoolean(KEY_WORKSPACE_TUTORIAL_DONE, true).commit()
        prefs.edit().putBoolean(KEY_LEGACY_WORKSPACE_V1, true).commit()
        runCatching { workspaceSentinelFile().createNewFile() }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }
        ioScope.launch {
            synchronized(writeLock) {
                runCatching {
                    database.putPreferenceString(KEY_WORKSPACE_TUTORIAL_DONE, "true")
                }.onFailure { com.example.util.AppLogger.d("UserPreferencesManager", "Operation failed", it) }
            }
        }
    }

    companion object {
        private const val FIRST_BOOT_PREFS_NAME = "pageweaver_first_boot_flags"
        private const val KEY_PREFERENCES_JSON = "user_preferences_json"
        private const val KEY_V005_DEFAULTS_MIGRATED = "v005_defaults_migrated"

        // Permanent, unversioned completion keys (never rename across app updates)
        private const val KEY_FIRST_BOOT_TUTORIAL_DONE = "app_first_boot_tutorial_done"
        private const val KEY_WORKSPACE_TUTORIAL_DONE = "workspace_first_entry_tutorial_done"

        // Legacy keys checked for backwards compatibility across updates
        private const val KEY_LEGACY_ONBOARDING_V1 = "onboarding_tutorial_completed_v1"
        private const val KEY_LEGACY_ONBOARDING_V2 = "onboarding_tutorial_completed_v2"
        private const val KEY_LEGACY_WORKSPACE_V1 = "workspace_tutorial_completed_v1"

        private const val SENTINEL_APP_TUTORIAL_DONE = ".pw_app_tutorial_done"
        private const val SENTINEL_WORKSPACE_TUTORIAL_DONE = ".pw_workspace_tutorial_done"
        private const val UPDATE_TIMESTAMP_TOLERANCE_MS = 5_000L
        private val SUPPORTED_MEASUREMENT_UNITS = setOf("mm", "in", "pt")

        internal fun sanitizeFiniteFloat(value: Double, default: Float, min: Float, max: Float): Float {
            if (!value.isFinite()) return default.coerceIn(min, max)
            val f = value.toFloat()
            if (!f.isFinite()) return default.coerceIn(min, max)
            return f.coerceIn(min, max)
        }

        internal fun isRecognizedBackupJson(root: JSONObject): Boolean {
            return root.has("userPreferences") ||
                root.has("themePreferences") ||
                root.has("backupVersion") ||
                root.has("defaultLayoutMode") ||
                root.has("defaultPaperSize") ||
                root.has("defaultImpositionOrder")
        }

        internal fun isUpdateInstallTimestamps(firstInstallTimeMs: Long, lastUpdateTimeMs: Long): Boolean {
            return firstInstallTimeMs > 0L && (lastUpdateTimeMs - firstInstallTimeMs) > UPDATE_TIMESTAMP_TOLERANCE_MS
        }

        @Volatile
        private var instance: UserPreferencesManager? = null

        fun getInstance(context: Context): UserPreferencesManager {
            return instance ?: synchronized(this) {
                instance ?: UserPreferencesManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
