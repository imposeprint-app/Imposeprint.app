package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.view.KeyEvent
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.navigation.AppNavigationRoute
import com.example.ui.theme.ExpressiveMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.model.UserPreferences
import com.example.ui.components.OnboardingTutorialDialog
import com.example.ui.components.SignatureWeaveDialog
import com.example.ui.components.StudioSettingsDialog
import com.example.ui.components.HomeBarCustomizerDialog
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.components.SmartCopyStudioDialog
import com.example.model.BarCustomizerScope
import com.example.ui.theme.LocalBackdropHazeState
import com.example.ui.theme.LocalBackgroundHazeState
import com.example.util.InAppUpdaterManager
import com.example.util.ThemePreferences
import com.example.util.UpdateCheckResult
import com.example.util.UserPreferencesManager
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun PageWeaverApp(
    windowSizeClass: WindowSizeClass? = null,
    viewModel: PageWeaverViewModel = viewModel(),
    incomingStagedFiles: List<com.example.util.StagedIncomingFile> = emptyList(),
    isStagingIncomingShare: Boolean = false,
    onDismissIncomingShare: () -> Unit = {}
) {
    val context = LocalContext.current
    val themePrefs = remember { ThemePreferences.getInstance(context) }
    val isDynamicTheme by themePrefs.dynamicThemeEnabled.collectAsStateWithLifecycle()
    val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle()
    val selectedThemeId by themePrefs.selectedThemeId.collectAsStateWithLifecycle()

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val recents by viewModel.recents.collectAsStateWithLifecycle()
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val pages by viewModel.pages.collectAsStateWithLifecycle()
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val storageMetrics by viewModel.storageMetrics.collectAsStateWithLifecycle()

    val userPrefsManager = remember { UserPreferencesManager.getInstance(context) }
    val fastOnboardingDone = remember { userPrefsManager.hasCompletedOnboardingTutorialFast() }
    var onboardingCheckResolved by remember { mutableStateOf(fastOnboardingDone == true) }
    var showFirstBootTutorial by remember { mutableStateOf(false) }
    LaunchedEffect(fastOnboardingDone) {
        if (fastOnboardingDone == true) {
            onboardingCheckResolved = true
            return@LaunchedEffect
        }
        val completed = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            userPrefsManager.hasCompletedOnboardingTutorial()
        }
        showFirstBootTutorial = !completed
        onboardingCheckResolved = true
    }
    var pendingReplayWorkspaceTutorial by remember { mutableStateOf(false) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var settingsInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var settingsOpenDirect by rememberSaveable { mutableStateOf(false) }
    var settingsCustomisationSection by rememberSaveable { mutableIntStateOf(0) }
    var showBarCustomizerSheet by rememberSaveable { mutableStateOf(false) }
    var barCustomizerInitialScope by rememberSaveable { mutableStateOf(BarCustomizerScope.HOME) }
    var showAutoUpdateDialog by rememberSaveable { mutableStateOf(false) }
    var startupAvailableUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }
    var showSmartCopyStudio by rememberSaveable { mutableStateOf(false) }
    var smartCopyCameraUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val focusRequester = remember { FocusRequester() }

    // Multi-file import launcher (PDFs) - starts a clean new document
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.startNewDocumentWithUris(context, uris)
        }
    }

    // Zero-permission Android Photo Picker (Pictures/Photos) - starts a clean new document
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.startNewDocumentWithUris(context, uris)
        }
    }

    // Fallback zero-permission Photo Picker for appending pages into current editor document
    val editorImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.importScannedUris(context, uris, isNewDocument = false)
        }
    }

    // Fallback zero-permission Photo Picker for Smart Copy Studio
    val smartCopyImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            smartCopyCameraUris = smartCopyCameraUris + uris
        }
    }

    val requestPrintNotificationPermission = com.example.ui.components.rememberPrintNotificationPermissionRequester()

    // Tiered ML Kit Document Scanner options built lazily on demand rather than eagerly every composition:
    // 0: SCANNER_MODE_FULL (ML-powered stain removal + filters + auto-crop)
    // 1: SCANNER_MODE_BASE_WITH_FILTER (auto-crop + filters, no heavy ML download required)
    // 2: SCANNER_MODE_BASE (lightweight auto-crop + perspective correction for low-RAM / older GMS devices)
    fun buildScannerOptions(tierIndex: Int): GmsDocumentScannerOptions? {
        val mode = when (tierIndex) {
            0 -> GmsDocumentScannerOptions.SCANNER_MODE_FULL
            1 -> GmsDocumentScannerOptions.SCANNER_MODE_BASE_WITH_FILTER
            2 -> GmsDocumentScannerOptions.SCANNER_MODE_BASE
            else -> return null
        }
        return GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(50)
            .setResultFormats(
                GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                GmsDocumentScannerOptions.RESULT_FORMAT_PDF
            )
            .setScannerMode(mode)
            .build()
    }

    fun extractScannedUris(intent: android.content.Intent?): List<Uri> {
        if (intent == null) return emptyList()
        val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(intent)
        val pageUris = runCatching { scanResult?.pages?.mapNotNull { it.imageUri } }.onFailure { com.example.util.AppLogger.d("PageWeaverApp", "Operation failed", it) }.getOrNull().orEmpty()
        val pdfUri = runCatching { scanResult?.pdf?.uri }.onFailure { com.example.util.AppLogger.d("PageWeaverApp", "Operation failed", it) }.getOrNull()
        return when {
            pageUris.isNotEmpty() -> pageUris
            pdfUri != null -> listOf(pdfUri)
            else -> intent.data?.let { listOf(it) } ?: emptyList()
        }
    }

    // ML Kit Document Scanner launcher for Home (Starts new document)
    val homeScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            try {
                val rawUris = extractScannedUris(result.data)
                if (rawUris.isNotEmpty()) {
                    viewModel.importScannedUris(context, rawUris, isNewDocument = true)
                }
            } catch (e: Exception) {
                com.example.util.AppLogger.w("PageWeaverApp", "Home scan import failed", e)
                Toast.makeText(
                    context,
                    com.example.util.LocaleHelper.translate("Could not process scanned pages. Please try again."),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // ML Kit Document Scanner launcher for Editor (Appends/imports pages into current document)
    val editorScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            try {
                val rawUris = extractScannedUris(result.data)
                if (rawUris.isNotEmpty()) {
                    viewModel.importScannedUris(context, rawUris, isNewDocument = false)
                }
            } catch (e: Exception) {
                com.example.util.AppLogger.w("PageWeaverApp", "Editor scan import failed", e)
                Toast.makeText(
                    context,
                    com.example.util.LocaleHelper.translate("Could not process scanned pages. Please try again."),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // ML Kit Document Scanner launcher for Smart Copy Studio
    val smartCopyScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            runCatching {
                val rawUris = extractScannedUris(result.data)
                if (rawUris.isNotEmpty()) {
                    smartCopyCameraUris = smartCopyCameraUris + rawUris
                }
            }.onFailure { com.example.util.AppLogger.d("PageWeaverApp", "Operation failed", it) }
        }
    }

    fun launchGmsScannerWithFallback(
        isNewDoc: Boolean,
        forSmartCopy: Boolean = false,
        attemptIndex: Int = 0
    ) {
        val activity = context.findActivity()?.takeUnless { it.isFinishing || it.isDestroyed } ?: return
        val options = buildScannerOptions(attemptIndex)
        if (options == null) {
            Toast.makeText(
                context,
                com.example.util.LocaleHelper.translate("Opening image selector (Document Scanner module unavailable on this device)"),
                Toast.LENGTH_SHORT
            ).show()
            com.example.util.AndroidCompatUtils.safeLaunchActivityResult(
                context = context,
                fallbackMessage = "No image picker available on this device."
            ) {
                when {
                    forSmartCopy -> smartCopyImagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    isNewDoc -> imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    else -> editorImagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            }
            return
        }
        try {
            val scanner = GmsDocumentScanning.getClient(options)
            scanner.getStartScanIntent(activity)
                .addOnSuccessListener { intentSender ->
                    if (activity.isFinishing || activity.isDestroyed) return@addOnSuccessListener
                    val launched = com.example.util.AndroidCompatUtils.safeLaunchActivityResult(context) {
                        val request = IntentSenderRequest.Builder(intentSender).build()
                        when {
                            forSmartCopy -> smartCopyScanLauncher.launch(request)
                            isNewDoc -> homeScanLauncher.launch(request)
                            else -> editorScanLauncher.launch(request)
                        }
                    }
                    if (!launched) {
                        launchGmsScannerWithFallback(isNewDoc, forSmartCopy, attemptIndex + 1)
                    }
                }
                .addOnFailureListener { e ->
                    com.example.util.AppLogger.w("PageWeaverApp", "Document scanner intent failed", e)
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        launchGmsScannerWithFallback(isNewDoc, forSmartCopy, attemptIndex + 1)
                    }
                }
        } catch (e: Exception) {
            com.example.util.AppLogger.w("PageWeaverApp", "Document scanner launch failed", e)
            launchGmsScannerWithFallback(isNewDoc, forSmartCopy, attemptIndex + 1)
        }
    }

    val launchScannerForNewDoc = {
        launchGmsScannerWithFallback(isNewDoc = true)
    }

    val launchScannerForEditor = {
        launchGmsScannerWithFallback(isNewDoc = false)
    }

    val launchScannerForSmartCopy = {
        launchGmsScannerWithFallback(isNewDoc = true, forSmartCopy = true)
    }

    val currentDensity = LocalDensity.current
    val customDensity = remember(currentDensity, userPreferences.uiFontScale) {
        Density(
            density = currentDensity.density,
            fontScale = (currentDensity.fontScale * userPreferences.uiFontScale).coerceIn(0.5f, 2.5f)
        )
    }

    LaunchedEffect(Unit) {
        androidx.compose.runtime.withFrameNanos { }
        androidx.compose.runtime.withFrameNanos { }
        try {
            focusRequester.requestFocus()
        } catch (ignoredEx: Exception) { com.example.util.AppLogger.d("PageWeaverApp", "Ignored Exception", ignoredEx) }
    }

    LaunchedEffect(onboardingCheckResolved, showFirstBootTutorial, showAutoUpdateDialog) {
        if (onboardingCheckResolved && !showFirstBootTutorial && !showAutoUpdateDialog) {
            kotlinx.coroutines.delay(1500L)
            val available = InAppUpdaterManager.checkForStartupUpdateNotification(context)
            if (available != null) {
                startupAvailableUpdate = available
            }
        }
    }

    CompositionLocalProvider(
        LocalDensity provides customDensity,
        com.example.ui.theme.LocalExpressiveMorphPolicy provides userPreferences.expressiveMorphConfig
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onKeyEvent false
                if (currentScreen != AppScreen.EDITOR) return@onKeyEvent false
                val isCtrlOrCmd = keyEvent.isCtrlPressed || keyEvent.isMetaPressed
                val nativeCode = keyEvent.key.nativeKeyCode

                if (isCtrlOrCmd) {
                    when (nativeCode) {
                        KeyEvent.KEYCODE_Z -> {
                            if (keyEvent.isShiftPressed) {
                                if (viewModel.canRedo.value) {
                                    viewModel.redo()
                                    true
                                } else false
                            } else {
                                if (viewModel.canUndo.value) {
                                    viewModel.undo()
                                    true
                                } else false
                            }
                        }
                        KeyEvent.KEYCODE_Y -> {
                            if (viewModel.canRedo.value) {
                                viewModel.redo()
                                true
                            } else false
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        // Type-safe Navigation Compose host (Home Studio <-> PDF Editor Studio)
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()

        LaunchedEffect(currentScreen) {
            val targetRoute = when (currentScreen) {
                AppScreen.HOME -> AppNavigationRoute.HOME
                AppScreen.EDITOR -> AppNavigationRoute.EDITOR
            }
            val activeRoute = navController.currentDestination?.route
            if (activeRoute != targetRoute) {
                runCatching {
                    if (targetRoute == AppNavigationRoute.HOME) {
                        val popped = navController.popBackStack(AppNavigationRoute.HOME, inclusive = false)
                        if (!popped) {
                            navController.navigate(AppNavigationRoute.HOME) {
                                launchSingleTop = true
                            }
                        }
                    } else {
                        navController.navigate(AppNavigationRoute.EDITOR) {
                            launchSingleTop = true
                        }
                    }
                }.onFailure { com.example.util.AppLogger.d("PageWeaverApp", "Operation failed", it) }
            }
        }

        var previousNavRoute by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(backStackEntry?.destination?.route) {
            val route = backStackEntry?.destination?.route
            if (previousNavRoute == AppNavigationRoute.EDITOR &&
                route == AppNavigationRoute.HOME &&
                currentScreen == AppScreen.EDITOR
            ) {
                viewModel.navigateToHome()
            }
            previousNavRoute = route
        }

        val navReducedMotion = com.example.ui.theme.rememberIsReducedMotionEnabled()
        val navSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
        val overlayHost = com.example.ui.theme.rememberStudioOverlayHost()
        val appRootHazeState = rememberHazeState()
        val appTopMostHazeState = rememberHazeState()
        val windowBlurReady = com.example.ui.theme.LocalWindowBlurReady.current
        val disableHeavyShaders = com.example.ui.theme.LocalDisableHeavyShaders.current
        val appBlurAllowed = windowBlurReady && !disableHeavyShaders &&
            (com.example.ui.theme.LocalMaterialBlurEnabled.current)
        val needsTopMostHaze = appBlurAllowed &&
            (isLoading || showFirstBootTutorial || isStagingIncomingShare || incomingStagedFiles.isNotEmpty())
        val needsRootOverlayHaze = appBlurAllowed && overlayHost.entries.isNotEmpty()

        CompositionLocalProvider(
            com.example.ui.theme.LocalStudioOverlayHost provides overlayHost
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (needsTopMostHaze) Modifier.hazeSource(appTopMostHazeState) else Modifier)
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (needsRootOverlayHaze) Modifier.hazeSource(appRootHazeState) else Modifier)
        ) {
        NavHost(
            navController = navController,
            startDestination = AppNavigationRoute.HOME,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                if (navReducedMotion || navSpeedScale <= 0f) {
                    androidx.compose.animation.EnterTransition.None
                } else {
                    slideInHorizontally(
                        animationSpec = com.example.ui.theme.ExpressiveMotion.scaledSpring(0.86f, 700f, navSpeedScale, false)
                    ) { width -> width / 6 } +
                        fadeIn(
                            animationSpec = com.example.ui.theme.ExpressiveMotion.scaledTween(140, navSpeedScale, false)
                        ) +
                        scaleIn(
                            initialScale = 0.97f,
                            animationSpec = com.example.ui.theme.ExpressiveMotion.scaledSpring(0.88f, 720f, navSpeedScale, false)
                        )
                }
            },
            exitTransition = {
                if (navReducedMotion || navSpeedScale <= 0f) {
                    androidx.compose.animation.ExitTransition.None
                } else {
                    scaleOut(
                        targetScale = 0.97f,
                        animationSpec = com.example.ui.theme.ExpressiveMotion.scaledTween(130, navSpeedScale, false)
                    ) + fadeOut(
                        animationSpec = com.example.ui.theme.ExpressiveMotion.scaledTween(110, navSpeedScale, false)
                    )
                }
            },
            popEnterTransition = {
                if (navReducedMotion || navSpeedScale <= 0f) {
                    androidx.compose.animation.EnterTransition.None
                } else {
                    scaleIn(
                        initialScale = 0.97f,
                        animationSpec = com.example.ui.theme.ExpressiveMotion.scaledSpring(0.88f, 720f, navSpeedScale, false)
                    ) + fadeIn(
                        animationSpec = com.example.ui.theme.ExpressiveMotion.scaledTween(135, navSpeedScale, false)
                    )
                }
            },
            popExitTransition = {
                if (navReducedMotion || navSpeedScale <= 0f) {
                    androidx.compose.animation.ExitTransition.None
                } else {
                    slideOutHorizontally(
                        animationSpec = com.example.ui.theme.ExpressiveMotion.scaledTween(140, navSpeedScale, false)
                    ) { width -> width / 6 } +
                        scaleOut(
                            targetScale = 0.96f,
                            animationSpec = com.example.ui.theme.ExpressiveMotion.scaledTween(140, navSpeedScale, false)
                        ) + fadeOut(
                            animationSpec = com.example.ui.theme.ExpressiveMotion.scaledTween(110, navSpeedScale, false)
                        )
                }
            }
        ) {
            composable(AppNavigationRoute.HOME) {
                HomeScreen(
                    recents = recents,
                    drafts = drafts,
                    userPreferences = userPreferences,
                    onImportDocument = {
                        com.example.util.AndroidCompatUtils.safeLaunchActivityResult(
                            context = context,
                            fallbackMessage = "No document picker available on this device."
                        ) {
                            pdfPickerLauncher.launch(com.example.util.DocumentImportConverter.SUPPORTED_DOCUMENT_MIME_TYPES)
                        }
                    },
                    onImportImages = {
                        com.example.util.AndroidCompatUtils.safeLaunchActivityResult(
                            context = context,
                            fallbackMessage = "No image picker available on this device."
                        ) {
                            imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    },
                    onScanDocumentUris = { uris ->
                        viewModel.importScannedUris(context, uris, isNewDocument = true)
                    },
                    onScanDocument = {
                        launchScannerForNewDoc()
                    },
                    onOpenSmartCopy = {
                        showSmartCopyStudio = true
                    },
                    onPrepareDraftSpoolPdf = { draft, filter, colorMode, selectedSheets, paperOverride, orientOverride, qualityPreset, cropRect, layoutOverride, orderOverride, marginOverride, spacingOverride, cutLinesOverride ->
                        viewModel.prepareDraftSpoolPdf(
                            context = context,
                            draft = draft,
                            filter = filter,
                            colorMode = colorMode,
                            selectedOneBasedSheets = selectedSheets,
                            paperSizeOverride = paperOverride,
                            orientationOverride = orientOverride,
                            qualityPreset = qualityPreset,
                            printCropRect = cropRect,
                            layoutModeOverride = layoutOverride,
                            impositionOrderOverride = orderOverride,
                            marginPtOverride = marginOverride,
                            spacingPtOverride = spacingOverride,
                            showCutLinesOverride = cutLinesOverride
                        )
                    },
                    onStartBlankDocument = {
                        viewModel.startBlankDocument()
                    },
                    onLoadSample = {
                        viewModel.loadSampleDocument()
                    },
                    onOpenRecent = { item ->
                        viewModel.openRecent(context, item)
                    },
                    onEditRecent = { item ->
                        viewModel.editRecentInEditor(context, item)
                    },
                    onShareRecent = { item ->
                        viewModel.shareRecent(context, item)
                    },
                    onPrintRecent = { item ->
                        requestPrintNotificationPermission {
                            viewModel.printRecent(context, item)
                        }
                    },
                    onPrintRecentWithFilter = { item, filter ->
                        requestPrintNotificationPermission {
                            viewModel.printRecentWithFilter(context, item, filter)
                        }
                    },
                    onShareRecentWithFilter = { item, filter ->
                        viewModel.shareRecentWithFilter(context, item, filter)
                    },
                    onPrintDraftWithFilter = { draft, filter ->
                        requestPrintNotificationPermission {
                            viewModel.printDraftWithFilter(context, draft, filter)
                        }
                    },
                    onShareDraftWithFilter = { draft, filter ->
                        viewModel.shareDraftWithFilter(context, draft, filter)
                    },
                    onRenameRecent = { id, newName ->
                        viewModel.renameRecent(id, newName)
                    },
                    onRemoveRecent = { id ->
                        viewModel.removeRecent(id)
                    },
                    onResumeDraft = { draft ->
                        viewModel.resumeDraft(draft)
                    },
                    onRenameDraft = { id, newTitle ->
                        viewModel.renameDraft(id, newTitle)
                    },
                    onDeleteDraft = { id ->
                        viewModel.deleteDraft(id)
                    },
                    onSaveUserPreferences = { p, cur, all ->
                        viewModel.saveUserPreferences(p, cur, all)
                    },
                    onUpdateDraftConfig = { id, cfg ->
                        viewModel.updateDraftConfig(id, cfg)
                    },
                    onApplyUserPreferencesToDraft = { draft ->
                        viewModel.updateDraftConfig(draft.id, userPreferences.applyToSheetConfig(draft.config))
                    },
                    onOpenSettings = {
                        settingsInitialTab = 0
                        settingsOpenDirect = false
                        settingsCustomisationSection = 0
                        showSettingsSheet = true
                    },
                    onOpenBackgroundInfographics = {
                        settingsInitialTab = 0
                        settingsOpenDirect = true
                        settingsCustomisationSection = 5
                        showSettingsSheet = true
                    },
                    onOpenStorage = {
                        settingsInitialTab = 3
                        settingsOpenDirect = true
                        settingsCustomisationSection = 0
                        showSettingsSheet = true
                    },
                    onOpenBarCustomizer = {
                        barCustomizerInitialScope = BarCustomizerScope.HOME
                        showBarCustomizerSheet = true
                    }
                )
            }
            composable(AppNavigationRoute.EDITOR) {
                PdfEditorScreen(
                    viewModel = viewModel,
                    windowSizeClass = windowSizeClass,
                    onBackToHome = {
                        viewModel.navigateToHome()
                    },
                    onLaunchScanner = launchScannerForEditor,
                    onOpenSmartCopy = { showSmartCopyStudio = true },
                    forceShowWorkspaceTutorial = pendingReplayWorkspaceTutorial,
                    onWorkspaceTutorialConsumed = {
                        pendingReplayWorkspaceTutorial = false
                    }
                )
            }
        }
        }

        overlayHost.entries.forEachIndexed { index, entry ->
            androidx.compose.runtime.key(entry.token) {
                val belowHazeState = if (index == 0) {
                    appRootHazeState
                } else {
                    overlayHost.entries[index - 1].layerHazeState
                }
                com.example.ui.components.StudioOverlaySlot(
                    entry = entry,
                    belowHazeState = belowHazeState,
                    isTopmost = index == overlayHost.entries.lastIndex
                )
            }
        }
        }

        // 1-Tap Smart Copy Studio (Scan -> Auto-Clean -> Print) accessible from Home & Editor
        if (showSmartCopyStudio) {
            SmartCopyStudioDialog(
                incomingCameraUris = smartCopyCameraUris,
                onConsumeIncomingCameraUris = { smartCopyCameraUris = emptyList() },
                onLaunchPhoneCamera = launchScannerForSmartCopy,
                onOpenInEditor = { uris ->
                    showSmartCopyStudio = false
                    viewModel.importScannedUris(context, uris, isNewDocument = currentScreen == AppScreen.HOME)
                },
                onDismiss = { showSmartCopyStudio = false }
            )
        }

        // Global Loading Overlay (Signature Weave Animation with real-time backdrop blur)
        if (isLoading) {
            CompositionLocalProvider(
                LocalBackdropHazeState provides appTopMostHazeState,
                LocalBackgroundHazeState provides appTopMostHazeState
            ) {
                SignatureWeaveDialog(
                    message = com.example.util.tr("Weaving Pages…"),
                    subtitle = com.example.util.tr("Processing imposition layout & prepress metrics"),
                    useInlineOverlay = true,
                    onDismissRequest = null
                )
            }
        }

        // Top Settings Dialog / Surface (Themes, Defaults & Prepress)
        if (showSettingsSheet) {
            val studioInfographicTelemetry = remember(recents, drafts) {
                val totalDocs = recents.size + drafts.size
                val totalPages = recents.sumOf { it.pageCount } + drafts.sumOf { it.pageCount }
                val totalSheets = recents.sumOf { it.sheetCount } + drafts.sumOf { it.sheetCount }
                val savedPct = if (totalPages > 0 && totalSheets > 0 && totalPages > totalSheets) {
                    (((totalPages - totalSheets).toFloat() / totalPages.toFloat()) * 100f).toInt().coerceIn(1, 95)
                } else {
                    0
                }
                com.example.model.BackgroundInfographicTelemetry(
                    totalDocs = totalDocs,
                    totalPages = totalPages,
                    totalSheets = totalSheets,
                    paperSavedPercent = savedPct
                )
            }
            StudioSettingsDialog(
                currentThemeMode = themeMode,
                selectedThemeId = selectedThemeId,
                isDynamicTheme = isDynamicTheme,
                userPreferences = userPreferences,
                hasCurrentProject = currentScreen == AppScreen.EDITOR,
                draftsCount = drafts.size,
                initialTab = settingsInitialTab,
                openDirectToTab = settingsOpenDirect,
                initialCustomisationSection = settingsCustomisationSection,
                infographicTelemetry = studioInfographicTelemetry,
                storageMetrics = storageMetrics,
                onSelectThemeMode = { themePrefs.setThemeMode(it) },
                onSelectThemeId = { themePrefs.setThemeId(it) },
                onToggleDynamicTheme = { themePrefs.setDynamicThemeEnabled(it) },
                onSavePreferences = { newPrefs, applyToCurrent, applyToAllDrafts ->
                    viewModel.saveUserPreferences(
                        newPreferences = newPrefs,
                        applyToCurrent = applyToCurrent,
                        applyToAllDrafts = applyToAllDrafts
                    )
                },
                onClearTemporaryCache = { viewModel.clearTemporaryCache() },
                onOptimizeStorage = { viewModel.optimizeStorage() },
                onClearAllRecents = { viewModel.clearAllRecentExports() },
                onClearAllDrafts = { viewModel.clearAllDrafts() },
                onClearDownloadedApks = { viewModel.clearDownloadedApks() },
                onClearAllStorage = { viewModel.clearAllStorage() },
                onOpenBarCustomizer = { scope ->
                    showSettingsSheet = false
                    barCustomizerInitialScope = scope
                    showBarCustomizerSheet = true
                },
                onReplayWorkspaceTutorial = {
                    showSettingsSheet = false
                    pendingReplayWorkspaceTutorial = true
                    viewModel.loadSampleDocument()
                },
                onDismiss = { showSettingsSheet = false }
            )
        }

        // Home Menu Top Bar and Bottom Bar Customizer Sheet
        if (showBarCustomizerSheet) {
            HomeBarCustomizerDialog(
                userPreferences = userPreferences,
                initialScope = barCustomizerInitialScope,
                onSavePreferences = { newPrefs ->
                    viewModel.saveUserPreferences(
                        newPreferences = newPrefs,
                        applyToCurrent = false,
                        applyToAllDrafts = false
                    )
                },
                onDismissRequest = { showBarCustomizerSheet = false }
            )
        }

        startupAvailableUpdate?.let { available ->
            val release = available.latestRelease
            val channel = available.channel
            com.example.ui.theme.ExpressiveAlertDialog(
                onDismissRequest = { startupAvailableUpdate = null },
                title = {
                    androidx.compose.material3.Text(
                        text = com.example.util.tr("Update Available") + " • ${release.tagName}"
                    )
                },
                text = {
                    androidx.compose.material3.Text(
                        text = if (channel == com.example.util.UpdateChannel.STABLE) {
                            "${com.example.util.tr("A new Stable Build release is available")}: ${release.releaseTitle}"
                        } else {
                            "${com.example.util.tr("A new Beta / Pre-release build is available (may be unstable)")}: ${release.releaseTitle}"
                        }
                    )
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            startupAvailableUpdate = null
                            showAutoUpdateDialog = true
                        }
                    ) {
                        androidx.compose.material3.Text(com.example.util.tr("View & Install"))
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(
                        onClick = { startupAvailableUpdate = null }
                    ) {
                        androidx.compose.material3.Text(com.example.util.tr("Later"))
                    }
                }
            )
        }

        if (showAutoUpdateDialog) {
            InAppUpdateDialog(
                onDismiss = { showAutoUpdateDialog = false }
            )
        }

        // First-Boot Interactive Guide & Tutorial (rendered inline inside Activity window so it strictly shows on first boot only)
        if (showFirstBootTutorial) {
            CompositionLocalProvider(
                LocalBackdropHazeState provides appTopMostHazeState,
                LocalBackgroundHazeState provides appTopMostHazeState
            ) {
                OnboardingTutorialDialog(
                    isFirstBoot = true,
                    useInlineOverlay = true,
                    onMarkShownOnce = {
                        userPrefsManager.markOnboardingTutorialCompleted()
                    },
                    onLoadSampleAndFinish = {
                        userPrefsManager.markOnboardingTutorialCompleted()
                        showFirstBootTutorial = false
                        pendingReplayWorkspaceTutorial = true
                        viewModel.loadSampleDocument()
                    },
                        onDismiss = {
                            userPrefsManager.markOnboardingTutorialCompleted()
                            showFirstBootTutorial = false
                        }
                    )
                }
            }

            // Android Sharesheet / Open-With Action Chooser
            if (isStagingIncomingShare || incomingStagedFiles.isNotEmpty()) {
                CompositionLocalProvider(
                    LocalBackdropHazeState provides appTopMostHazeState,
                    LocalBackgroundHazeState provides appTopMostHazeState
                ) {
                    com.example.ui.components.IncomingShareActionDialog(
                        stagedFiles = incomingStagedFiles,
                        isStaging = isStagingIncomingShare,
                        onImportToPageViewer = { staged ->
                            val uris = staged.map { item ->
                                com.example.util.AndroidCompatUtils.safeFileProviderUri(context, item.file)
                                    ?: item.fileUri
                            }
                            onDismissIncomingShare()
                            if (uris.isNotEmpty()) {
                                viewModel.startNewDocumentWithUris(context, uris)
                            }
                        },
                        onDismiss = onDismissIncomingShare
                    )
                }
            }
        }
    }
}
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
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

