package com.example

import android.app.Activity
import android.content.ComponentCallbacks2
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.ui.PageWeaverApp
import com.example.ui.theme.AppTheme
import com.example.ui.theme.LocalIsLightSystemBars
import com.example.ui.theme.ProvideAdaptiveLayoutMetrics
import com.example.util.IncomingShareHelper
import com.example.util.PageBitmapCache
import com.example.util.StagedIncomingFile
import com.example.util.ThemePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
class MainActivity : ComponentActivity() {

    private val stagedShareFiles = MutableStateFlow<List<StagedIncomingFile>>(emptyList())
    private val isStagingShareFiles = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { window.isNavigationBarContrastEnforced = false }
        }
        com.example.util.LocaleHelper.init(this)
        val themePrefs = ThemePreferences.getInstance(this)
        val userPrefsManager = com.example.util.UserPreferencesManager.getInstance(this)
        com.example.util.PdfPrintHelper.currentActivity = this
        // Warm hardware governor and sweep orphaned temp caches without blocking UI startup
        val appCtx = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                com.example.util.PerformanceGovernor.currentProfile(appCtx, forceRefresh = true)
                com.example.util.PerformanceGovernor.sweepOrphanedTempCaches(appCtx)
            }
        }

        // Only capture incoming share intents on initial creation (not configuration-change recreation)
        if (savedInstanceState == null) {
            handleIncomingShareIntent(intent)
        }

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val dynamicThemeEnabled by themePrefs.dynamicThemeEnabled.collectAsStateWithLifecycle()
            val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle()
            val selectedThemeId by themePrefs.selectedThemeId.collectAsStateWithLifecycle()
            val brightnessOverride by themePrefs.brightnessOverride.collectAsStateWithLifecycle()
            val materialBlurEnabled by themePrefs.materialBlurEnabled.collectAsStateWithLifecycle()
            val materialBlurRadius by themePrefs.materialBlurRadius.collectAsStateWithLifecycle()
            val materialBlurTintAlpha by themePrefs.materialBlurTintAlpha.collectAsStateWithLifecycle()
            val customThemeConfig by themePrefs.customThemeConfig.collectAsStateWithLifecycle()
            val builtInOverrides by themePrefs.builtInPaletteOverrides.collectAsStateWithLifecycle()
            val customPalettes by themePrefs.customPalettes.collectAsStateWithLifecycle()
            val activeCustomPaletteId by themePrefs.activeCustomPaletteId.collectAsStateWithLifecycle()
            val themeRevision by themePrefs.themeRevision.collectAsStateWithLifecycle()
            val liquidGlowPreset by themePrefs.liquidGlowPreset.collectAsStateWithLifecycle()
            val liquidGlowIntensity by themePrefs.liquidGlowIntensity.collectAsStateWithLifecycle()
            val liquidGlowIsDynamic by themePrefs.liquidGlowIsDynamic.collectAsStateWithLifecycle()
            val liquidParallaxIntensity by themePrefs.liquidParallaxIntensity.collectAsStateWithLifecycle()
            val liquidBlurRadius by themePrefs.liquidBlurRadius.collectAsStateWithLifecycle()
            val liquidGlassOpacity by themePrefs.liquidGlassOpacity.collectAsStateWithLifecycle()
            val backgroundInfographicConfig by themePrefs.backgroundInfographicConfig.collectAsStateWithLifecycle()
            val userPreferences by userPrefsManager.userPreferences.collectAsStateWithLifecycle()

            ProvideAdaptiveLayoutMetrics(windowSizeClass = windowSizeClass) {
                AppTheme(
                    themeMode = themeMode,
                    themeId = selectedThemeId,
                    customConfig = customThemeConfig,
                    builtInOverrides = builtInOverrides,
                    customPalettes = customPalettes,
                    activeCustomPaletteId = activeCustomPaletteId,
                    themeRevision = themeRevision,
                    glowPreset = liquidGlowPreset,
                    glowIntensity = liquidGlowIntensity,
                    isDynamicGlow = liquidGlowIsDynamic,
                    parallaxIntensity = liquidParallaxIntensity,
                    blurRadius = liquidBlurRadius,
                    glassOpacity = liquidGlassOpacity,
                    brightnessOverride = brightnessOverride,
                    materialBlurEnabled = materialBlurEnabled,
                    materialBlurRadius = materialBlurRadius,
                    materialBlurTintAlpha = materialBlurTintAlpha,
                    backgroundInfographicConfig = backgroundInfographicConfig,
                    animationsEnabled = userPreferences.animationsEnabled,
                    animationSpeedScale = userPreferences.animationSpeedScale,
                    dynamicColor = dynamicThemeEnabled
                ) {
                    SystemBarsAppearanceSync()
                    IncomingShareAppContent(
                        windowSizeClass = windowSizeClass,
                        stagedShareFilesFlow = stagedShareFiles,
                        isStagingShareFilesFlow = isStagingShareFiles,
                        onDismissIncomingShare = {
                            stagedShareFiles.value = emptyList()
                            isStagingShareFiles.value = false
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        val uris: List<Uri> = IncomingShareHelper.extractIncomingUris(intent)
        if (uris.isEmpty()) return
        // Stage immediately before temporary read URI permission grants expire
        isStagingShareFiles.value = true
        stagedShareFiles.value = emptyList()
        val appCtx = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            val staged = IncomingShareHelper.stageIncomingUris(appCtx, uris)
            stagedShareFiles.value = staged
            isStagingShareFiles.value = false
        }
    }

    override fun onResume() {
        super.onResume()
        com.example.util.PdfPrintHelper.currentActivity = this
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        runCatching {
            PageBitmapCache.getInstance(applicationContext).onTrimMemory(level)
        }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onLowMemory() {
        super.onLowMemory()
        runCatching {
            PageBitmapCache.getInstance(applicationContext)
                .onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
        }
    }

    override fun onDestroy() {
        if (com.example.util.PdfPrintHelper.currentActivity == this) {
            com.example.util.PdfPrintHelper.currentActivity = null
        }
        super.onDestroy()
    }
}

@Composable
private fun SystemBarsAppearanceSync() {
    val isLightSystemBars = LocalIsLightSystemBars.current
    val view = LocalView.current
    if (!view.isInEditMode) {
        var lastAppliedLightBars by remember(view) { mutableStateOf<Boolean?>(null) }
        LaunchedEffect(isLightSystemBars, view) {
            if (lastAppliedLightBars == isLightSystemBars) return@LaunchedEffect
            lastAppliedLightBars = isLightSystemBars
            val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
            runCatching {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLightSystemBars
                controller.isAppearanceLightNavigationBars = isLightSystemBars
            }
        }
    }
}

@Composable
private fun IncomingShareAppContent(
    windowSizeClass: androidx.compose.material3.windowsizeclass.WindowSizeClass,
    stagedShareFilesFlow: MutableStateFlow<List<StagedIncomingFile>>,
    isStagingShareFilesFlow: MutableStateFlow<Boolean>,
    onDismissIncomingShare: () -> Unit
) {
    val incomingStaged by stagedShareFilesFlow.collectAsStateWithLifecycle()
    val isStagingIncoming by isStagingShareFilesFlow.collectAsStateWithLifecycle()
    PageWeaverApp(
        windowSizeClass = windowSizeClass,
        incomingStagedFiles = incomingStaged,
        isStagingIncomingShare = isStagingIncoming,
        onDismissIncomingShare = onDismissIncomingShare
    )
}
