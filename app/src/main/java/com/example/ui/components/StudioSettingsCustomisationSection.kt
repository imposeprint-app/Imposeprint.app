package com.example.ui.components

import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.tactileSpringPress

import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.ExpressiveStaggeredReveal
import com.example.ui.theme.expressiveDialogMotion
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.rememberExpressiveDialogController
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.model.BarCustomizerScope
import com.example.model.DraftItem
import com.example.model.HomeBarItem
import com.example.model.ImpositionOrder
import com.example.model.LayoutMode
import com.example.model.PaperSize
import com.example.model.PrepressPresetProfile
import com.example.model.SheetConfig
import com.example.model.SheetOrientation
import com.example.model.UserPreferences
import com.example.model.WatermarkPosition
import com.example.model.WorkspaceBarItem
import com.example.ui.theme.StudioTheme
import com.example.ui.theme.StudioThemeCatalog
import com.example.util.AppThemeMode
import com.example.util.CustomThemeConfig
import com.example.util.InAppUpdaterManager
import com.example.util.StorageMetrics
import com.example.util.ThemePreferences
import com.example.util.UpdateChannel
import java.util.Locale
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin


/**
 * TAB 0: CUSTOMISATION HUB
 * Consolidates all visual, theme, glass physics, toolbar & UI scaling customisations in one place.
 */
@Composable
internal fun CustomisationHubContent(
    currentThemeMode: AppThemeMode,
    selectedThemeId: String,
    useDynamicColors: Boolean,
    brightnessOverride: String,
    isDarkThemeActive: Boolean,
    customThemeConfig: CustomThemeConfig,
    builtInOverrides: Map<String, com.example.util.BuiltInPaletteOverride>,
    customPalettes: List<com.example.util.CustomPalettePreset>,
    activeCustomPaletteId: String?,
    backgroundInfographicConfig: com.example.model.BackgroundInfographicConfig,
    isBackgroundInfographicCardExpanded: Boolean,
    onToggleBackgroundInfographicCard: () -> Unit,
    onUpdateBackgroundInfographicConfig: (com.example.model.BackgroundInfographicConfig) -> Unit,
    initialSection: Int = 0,
    focusedSectionOnly: Boolean = false,
    infographicTelemetry: com.example.model.BackgroundInfographicTelemetry = com.example.model.BackgroundInfographicTelemetry.SAMPLE,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: String,
    onCategoryChange: (String) -> Unit,
    prefs: UserPreferences,
    onUpdateFontScale: (Float) -> Unit,
    onResetCustomBars: () -> Unit,
    hasCurrentProject: Boolean = false,
    onOpenBarCustomizer: (BarCustomizerScope) -> Unit,
    onUpdateExpressiveMorphConfig: (com.example.model.ExpressiveMorphConfig) -> Unit = {},
    onOpenShapeMorphControls: () -> Unit = {},
    onSelectBrightnessOverride: (String) -> Unit,
    materialBlurEnabled: Boolean,
    materialBlurRadius: Float,
    materialBlurTintAlpha: Float,
    onToggleMaterialBlur: (Boolean) -> Unit,
    onChangeMaterialBlurRadius: (Float) -> Unit,
    onChangeMaterialBlurTintAlpha: (Float) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectThemeId: (String) -> Unit,
    onToggleDynamicColors: (Boolean) -> Unit,
    onCustomizeBuiltInTheme: (StudioTheme) -> Unit,
    onCreateCustomPalette: (String, com.example.util.PaletteAppearanceColors, com.example.util.PaletteAppearanceColors) -> Unit,
    onSelectCustomPalette: (String) -> Unit,
    onRenameCustomPalette: (String, String) -> Unit,
    onDuplicateCustomPalette: (String) -> Unit,
    onDeleteCustomPalette: (String) -> Unit,
    onUpdateCustomPaletteAppearance: (String, Boolean, com.example.util.PaletteAppearanceColors) -> Unit,
    onOpenCustomPaletteCreator: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isLightTone = com.example.ui.theme.LocalIsLightCanvasTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val liquidTextColor = MaterialTheme.colorScheme.onSurface
    val liquidSubTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val liquidPrimaryAccent = MaterialTheme.colorScheme.primary
    val cardBg = com.example.ui.theme.themedSettingsCardColor()
    val cardBorder = com.example.ui.theme.themedSettingsBorderColor()

    var customisationSection by remember(initialSection) { mutableIntStateOf(initialSection.coerceIn(0, 5)) }
    val customisationFilters = listOf(
        0 to com.example.util.tr("All Customisation"),
        5 to com.example.util.tr("Infographics"),
        1 to com.example.util.tr("Themes & Blur"),
        2 to com.example.util.tr("Bars & UI Scale"),
        3 to com.example.util.tr("Palette Gallery"),
        4 to com.example.util.tr("Custom Builder")
    )

    val filteredThemes = remember(searchQuery, selectedCategory) {
        StudioThemeCatalog.THEMES.filter { palette ->
            val matchesCategory = selectedCategory == "All" || palette.category.equals(selectedCategory, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                palette.name.contains(searchQuery, ignoreCase = true) ||
                palette.description.contains(searchQuery, ignoreCase = true) ||
                palette.category.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (!focusedSectionOnly) {
            // Sub-category Quick Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                customisationFilters.forEach { (id, title) ->
                    val isSelected = customisationSection == id
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            customisationSection = id
                        },
                        colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                        border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.primary),
                        label = {
                            Text(
                                text = title,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            HorizontalDivider(color = cardBorder.copy(alpha = 0.55f), thickness = 0.8.dp)
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isWideCustomisation = maxWidth >= 500.dp

            val appearanceCard: @Composable () -> Unit = {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.AutoAwesome,
                            title = com.example.util.tr("Appearance & Theme Mode"),
                            subtitle = com.example.util.tr("Dark, Light & M3 Blur"),
                            accentColor = colorful.primary,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        val isFullLightSelected = !useDynamicColors && selectedThemeId.equals("pure_white_light", ignoreCase = true)
                        val isDarkQuickSelected = brightnessOverride.equals("dark", ignoreCase = true) && !isFullLightSelected

                        // Quick Featured 2-Column Mode Toggle: Dark Studio vs Full Light (White)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val studioDarkBg = Color(0xFF121824)
                            val studioDarkAccent = Color(0xFF38BDF8)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = studioDarkBg,
                                border = BorderStroke(
                                    width = if (isDarkQuickSelected) 2.dp else 1.dp,
                                    color = if (isDarkQuickSelected) studioDarkAccent else Color(0xFF334155)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 60.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectBrightnessOverride("dark")
                                        if (isFullLightSelected) {
                                            onSelectThemeId("studio_pro_dark")
                                        }
                                    }
                                    .testTag("quick_dark_studio_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF1C2433),
                                        border = BorderStroke(1.2.dp, studioDarkAccent),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.DarkMode, contentDescription = null, tint = studioDarkAccent, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = com.example.util.tr("Dark"),
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = com.example.util.tr("Obsidian Studio Pro"),
                                            color = Color(0xFF93C5FD),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = isDarkQuickSelected,
                                        enter = fadeIn(ExpressiveMotion.navigationFade) + scaleIn(animationSpec = ExpressiveMotion.bouncyScale),
                                        exit = fadeOut(androidx.compose.animation.core.tween(110)) + scaleOut()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = com.example.util.tr("Selected"),
                                            tint = studioDarkAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(
                                    width = if (isFullLightSelected) 2.dp else 1.dp,
                                    color = if (isFullLightSelected) Color(0xFF2563EB) else Color(0xFF94A3B8)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 60.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (useDynamicColors) onToggleDynamicColors(false)
                                        onSelectBrightnessOverride("light")
                                        onSelectThemeMode(AppThemeMode.PURE_WHITE_LIGHT)
                                    }
                                    .testTag("quick_full_light_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFE0ECFF),
                                        border = BorderStroke(1.2.dp, Color(0xFF2563EB)),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.LightMode, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = com.example.util.tr("Full Light (White)"),
                                            color = Color(0xFF090D16),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = com.example.util.tr("White UI + Vivid"),
                                            color = Color(0xFFBE185D),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = isFullLightSelected,
                                        enter = fadeIn(ExpressiveMotion.navigationFade) + scaleIn(animationSpec = ExpressiveMotion.bouncyScale),
                                        exit = fadeOut(androidx.compose.animation.core.tween(110)) + scaleOut()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = com.example.util.tr("Selected"),
                                            tint = Color(0xFF2563EB),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Brightness Polarity Override for adaptive themes (Material You & Studio catalog)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = com.example.util.tr("Brightness Mode"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = liquidTextColor
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "system" to com.example.util.tr("Auto"),
                                    "light" to com.example.util.tr("Light"),
                                    "dark" to com.example.util.tr("Dark")
                                ).forEach { (key, label) ->
                                    val isBrightSel = brightnessOverride.equals(key, ignoreCase = true)
                                    FilterChip(
                                        selected = isBrightSel,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectBrightnessOverride(key)
                                        },
                                        colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                        border = com.example.ui.theme.themedFilterChipBorder(isBrightSel, colorful.primary),
                                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }
                        }

                        // Material 3 Expressive App-Level Blur (Android 16/17 Style) Toggle & Embedded Live Controller
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = com.example.ui.theme.themedSettingsSubCardColor(),
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleMaterialBlur(!materialBlurEnabled)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BlurOn,
                                            contentDescription = null,
                                            tint = if (materialBlurEnabled) colorful.cyan else liquidSubTextColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = com.example.util.tr("Material 3 App Blur"),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = liquidTextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = com.example.util.tr("Frosted translucent bars, menus & sheets"),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 11.sp,
                                                color = liquidSubTextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = materialBlurEnabled,
                                        onCheckedChange = { enabled ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleMaterialBlur(enabled)
                                        },
                                        modifier = Modifier.testTag("material_blur_switch")
                                    )
                                }

                                AnimatedVisibility(
                                    visible = materialBlurEnabled,
                                    enter = expressiveSpringExpand(),
                                    exit = expressiveSpringShrink()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        HorizontalDivider(color = cardBorder)
                                        LiveBlurControllerSlidersContent(
                                            blurRadius = materialBlurRadius,
                                            blurRange = 8f..48f,
                                            defaultBlurRadius = 28f,
                                            tintAlpha = materialBlurTintAlpha,
                                            tintRange = 0.20f..0.90f,
                                            defaultTintAlpha = 0.58f,
                                            isBlurActive = true,
                                            accentColor = colorful.cyan,
                                            textColor = liquidTextColor,
                                            subTextColor = liquidSubTextColor,
                                            onBlurRadiusChange = onChangeMaterialBlurRadius,
                                            onTintAlphaChange = onChangeMaterialBlurTintAlpha
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val isSelected = !useDynamicColors &&
                                    selectedThemeId.equals(mode.themeId, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (useDynamicColors) onToggleDynamicColors(false)
                                        onSelectThemeMode(mode)
                                    },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                    border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.primary),
                                    label = {
                                        Text(
                                            text = com.example.util.tr(mode.title),
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    } else null
                                )
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            HorizontalDivider(color = cardBorder)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleDynamicColors(!useDynamicColors)
                                    }
                                    .padding(vertical = 6.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Text(
                                        text = com.example.util.tr("Material You Wallpaper Colors"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = liquidTextColor
                                    )
                                    Text(
                                        text = if (useDynamicColors) {
                                            com.example.util.tr("Synced with system wallpaper")
                                        } else {
                                            com.example.util.tr("Match device wallpaper colors")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 12.sp,
                                        color = if (useDynamicColors) liquidPrimaryAccent else liquidSubTextColor
                                    )
                                }
                                Switch(
                                    checked = useDynamicColors,
                                    onCheckedChange = { enabled ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleDynamicColors(enabled)
                                    },
                                    modifier = Modifier.testTag("dynamic_theme_switch")
                                )
                            }
                        }
                    }
                }
            }

            val backgroundInfographicsCard: @Composable () -> Unit = {
                BackgroundInfographicsCustomizerCard(
                    config = backgroundInfographicConfig,
                    isExpanded = isBackgroundInfographicCardExpanded,
                    onToggleExpand = onToggleBackgroundInfographicCard,
                    onUpdateConfig = onUpdateBackgroundInfographicConfig,
                    telemetry = infographicTelemetry
                )
            }

            // 3. MENU BARS & UI TEXT SCALING CARD
            val barsAndScaleCard: @Composable () -> Unit = {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.DashboardCustomize,
                            title = com.example.util.tr("Menu Bars & UI Text Scaling"),
                            subtitle = com.example.util.tr("Bar shortcuts & global text scale"),
                            accentColor = colorful.cyan,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = com.example.util.tr("Main Menu (Home) Bars"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = liquidTextColor
                                )
                                Text(
                                    text = "${prefs.homeTopBarActions.size} ${com.example.util.tr("top bar actions")} • ${prefs.homeBottomBarActions.size} ${com.example.util.tr("bottom bar shortcuts")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = liquidSubTextColor
                                )
                            }
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenBarCustomizer(BarCustomizerScope.HOME)
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                border = com.example.ui.theme.themedButtonBorder(colorful.cyan),
                                colors = com.example.ui.theme.themedButtonColors(colorful.cyan)
                            ) {
                                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(com.example.util.tr("Home Bars"), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }

                        if (hasCurrentProject) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = com.example.util.tr("Workspace (Editor) Layout"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = liquidTextColor
                                    )
                                    Text(
                                        text = com.example.util.tr("Customize bars & panels directly on the editor canvas"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = liquidSubTextColor
                                    )
                                }
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenBarCustomizer(BarCustomizerScope.WORKSPACE)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    border = com.example.ui.theme.themedButtonBorder(colorful.violet),
                                    colors = com.example.ui.theme.themedButtonColors(colorful.violet)
                                ) {
                                    Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(com.example.util.tr("Edit Canvas"), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                }
                            }
                        } else {
                            Text(
                                text = com.example.util.tr("Open a project to customize Main Editor bars & panels directly on the canvas."),
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = liquidSubTextColor
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onResetCustomBars()
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.amber),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.amber),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(com.example.util.tr("Reset All Custom Bars to Default"), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }

                        HorizontalDivider(color = cardBorder)

                        // Dynamic Material 3 Expressive Shapes Control (Global Stop + Block Specific UI & Buttons)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = com.example.util.tr("Expressive Dynamic Shapes"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = liquidTextColor
                                    )
                                    val morphCfg = prefs.expressiveMorphConfig
                                    Text(
                                        text = when {
                                            !morphCfg.enabled -> com.example.util.tr("Stopped globally across all UI")
                                            morphCfg.blockedRuleCount > 0 -> "${com.example.util.tr("Morphs tapped items")} • ${morphCfg.blockedRuleCount} ${com.example.util.tr("blocked")}"
                                            else -> com.example.util.tr("Morphs only the UI elements you interact with")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = liquidSubTextColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = prefs.expressiveMorphConfig.enabled,
                                    onCheckedChange = { enabled ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onUpdateExpressiveMorphConfig(prefs.expressiveMorphConfig.setGlobalEnabled(enabled))
                                    },
                                    modifier = Modifier.testTag("settings_expressive_shapes_switch")
                                )
                            }

                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenShapeMorphControls()
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                border = com.example.ui.theme.themedButtonBorder(colorful.primary),
                                colors = com.example.ui.theme.themedButtonColors(colorful.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_manage_blocked_shapes_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = com.example.util.tr("Block Specific UI & Buttons"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        HorizontalDivider(color = cardBorder)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = com.example.util.tr("UI Text & Control Scale"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = liquidTextColor
                                    )
                                    Text(
                                        text = com.example.util.tr("0.50× – 2.50× scaling (tap badge to reset)"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = liquidSubTextColor
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = liquidPrimaryAccent.copy(alpha = 0.14f),
                                    modifier = Modifier.clickable { onUpdateFontScale(1.0f) }
                                ) {
                                    Text(
                                        text = "${String.format(Locale.US, "%.2f", prefs.uiFontScale)}× (${(prefs.uiFontScale * 100).roundToInt()}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = liquidPrimaryAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            val fontScaleInactiveTrack = (MaterialTheme.colorScheme.onSurface).copy(alpha = 0.22f)
                            Slider(
                                value = prefs.uiFontScale.coerceIn(0.5f, 2.5f),
                                onValueChange = { newVal ->
                                    val rounded = ((newVal * 20).roundToInt() / 20f).coerceIn(0.5f, 2.5f)
                                    onUpdateFontScale(rounded)
                                },
                                valueRange = 0.5f..2.5f,
                                steps = 39,
                                colors = SliderDefaults.colors(
                                    thumbColor = liquidPrimaryAccent,
                                    activeTrackColor = liquidPrimaryAccent,
                                    inactiveTrackColor = fontScaleInactiveTrack
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ui_font_scale_slider")
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0.75f to "0.75×", 1.00f to "1.0× Default", 1.25f to "1.25×", 1.50f to "1.5×", 2.00f to "2.0×").forEach { (scale, label) ->
                                    val isSelected = kotlin.math.abs(prefs.uiFontScale - scale) < 0.02f
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onUpdateFontScale(scale) },
                                        colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                        border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.primary),
                                        label = { Text(label, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. CURATED STUDIO PALETTES HEADER & LAZY ROWS
            val gridColumns = if (maxWidth >= 560.dp) 3 else 2
            val chunkedThemes = remember(filteredThemes, gridColumns) { filteredThemes.chunked(gridColumns) }
            val contentWidthModifier = Modifier
                .fillMaxWidth()
                .then(if (!isWideCustomisation) Modifier.widthIn(max = 680.dp) else Modifier)

            val palettesGalleryHeaderCard: @Composable () -> Unit = {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.ColorLens,
                            title = com.example.util.tr("Curated Studio Palettes"),
                            subtitle = "${filteredThemes.size} ${com.example.util.tr("Light & Dark themes • Tap Edit to customize any palette")}",
                            accentColor = colorful.magenta,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        // Quick Light / Dark & Blur controls directly inside Palette Gallery
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                "system" to com.example.util.tr("Auto"),
                                "light" to com.example.util.tr("Light"),
                                "dark" to com.example.util.tr("Dark")
                            ).forEach { (key, label) ->
                                val sel = brightnessOverride.equals(key, ignoreCase = true)
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectBrightnessOverride(key)
                                    },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                    border = com.example.ui.theme.themedFilterChipBorder(sel, colorful.primary),
                                    label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                            FilterChip(
                                selected = materialBlurEnabled,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleMaterialBlur(!materialBlurEnabled)
                                },
                                colors = com.example.ui.theme.themedFilterChipColors(colorful.cyan),
                                border = com.example.ui.theme.themedFilterChipBorder(materialBlurEnabled, colorful.cyan),
                                leadingIcon = {
                                    Icon(Icons.Default.BlurOn, contentDescription = null, modifier = Modifier.size(15.dp))
                                },
                                label = {
                                    Text(
                                        text = if (materialBlurEnabled) com.example.util.tr("Blur On") else com.example.util.tr("Blur Off"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("palette_gallery_blur_chip")
                            )
                        }

                        // Quick Custom Palettes Shelf inside Gallery
                        if (customPalettes.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = com.example.util.tr("Your Custom Palettes"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colorful.primary
                                    )
                                    TextButton(
                                        onClick = onOpenCustomPaletteCreator,
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text(com.example.util.tr("Create / Edit"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isAnyCustomActive = !useDynamicColors && (selectedThemeId.equals("custom", ignoreCase = true) || selectedThemeId.startsWith("custom:", ignoreCase = true))
                                    customPalettes.forEach { preset ->
                                        val isCustomSel = isAnyCustomActive && activeCustomPaletteId == preset.id
                                        FilterChip(
                                            selected = isCustomSel,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (useDynamicColors) onToggleDynamicColors(false)
                                                onSelectCustomPalette(preset.id)
                                            },
                                            colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                            border = com.example.ui.theme.themedFilterChipBorder(isCustomSel, colorful.primary),
                                            leadingIcon = {
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(preset.light.primary)))
                                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(preset.dark.primary)))
                                                }
                                            },
                                            label = { Text(preset.name, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = {
                                Text(
                                    com.example.util.tr("Search palettes (e.g. OLED, Paper, Nord)..."),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(Icons.Default.Clear, contentDescription = com.example.util.tr("Clear"), modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_search_field")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StudioThemeCatalog.CATEGORIES.forEach { category ->
                                val isSelected = selectedCategory == category
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCategoryChange(category)
                                    },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                    border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.primary),
                                    label = {
                                        Text(
                                            text = com.example.util.tr(category),
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 5. CUSTOM PALETTE CREATOR & MANAGER
            val customBuilderCard: @Composable () -> Unit = {
                CustomPaletteCreatorAndManager(
                    customPalettes = customPalettes,
                    activeCustomPaletteId = activeCustomPaletteId,
                    isCustomThemeSelected = !useDynamicColors && (selectedThemeId.equals("custom", ignoreCase = true) || selectedThemeId.startsWith("custom:", ignoreCase = true)),
                    isAppDarkNow = isDarkThemeActive,
                    onCreatePalette = onCreateCustomPalette,
                    onSelectPalette = onSelectCustomPalette,
                    onRenamePalette = onRenameCustomPalette,
                    onDuplicatePalette = onDuplicateCustomPalette,
                    onDeletePalette = onDeleteCustomPalette,
                    onUpdatePaletteAppearance = onUpdateCustomPaletteAppearance,
                    onSwitchAppPolarity = { wantDark ->
                        onSelectBrightnessOverride(if (wantDark) "dark" else "light")
                    }
                )
            }

            val customReducedMotion = rememberIsReducedMotionEnabled()
            val customSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()
            AnimatedContent(
                targetState = customisationSection,
                transitionSpec = {
                    if (customReducedMotion || customSpeedScale <= 0f) {
                        androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                    } else {
                        (fadeIn(ExpressiveMotion.scaledTween(160, customSpeedScale, false)) +
                            scaleIn(initialScale = 0.98f, animationSpec = ExpressiveMotion.scaledSpring(0.88f, 620f, customSpeedScale, false))) togetherWith
                            fadeOut(ExpressiveMotion.scaledTween(110, customSpeedScale, false)) using
                            androidx.compose.animation.SizeTransform(clip = true)
                    }
                },
                modifier = Modifier.fillMaxSize(),
                label = "customisation_section_transition"
            ) { activeSection ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item(key = "live_theme_preview_header") {
                        val previewThemeName = remember(selectedThemeId, currentThemeMode, useDynamicColors, customPalettes, activeCustomPaletteId) {
                            when {
                                useDynamicColors -> "Material You"
                                selectedThemeId.startsWith("custom:", ignoreCase = true) || selectedThemeId.equals("custom", ignoreCase = true) -> {
                                    val targetId = if (selectedThemeId.contains(":")) selectedThemeId.substringAfter(":") else activeCustomPaletteId
                                    customPalettes.find { it.id == targetId }?.name ?: currentThemeMode.title
                                }
                                else -> StudioThemeCatalog.THEMES.find { it.id.equals(selectedThemeId, ignoreCase = true) }?.name
                                    ?: currentThemeMode.title
                            }
                        }
                        Box(modifier = contentWidthModifier) {
                            LiveSettingsThemePreviewCard(
                                themeDisplayName = previewThemeName,
                                uiFontScale = prefs.uiFontScale
                            )
                        }
                    }
                    when (activeSection) {
                        0 -> {
                            item(key = "section0_top_cards") {
                                Box(modifier = contentWidthModifier) {
                                    if (isWideCustomisation) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(14.dp)
                                            ) {
                                                appearanceCard()
                                                backgroundInfographicsCard()
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(14.dp)
                                            ) {
                                                barsAndScaleCard()
                                                customBuilderCard()
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            appearanceCard()
                                            backgroundInfographicsCard()
                                            barsAndScaleCard()
                                        }
                                    }
                                }
                            }
                            item(key = "section0_palettes_header") {
                                Box(modifier = contentWidthModifier) { palettesGalleryHeaderCard() }
                            }
                            items(
                                items = chunkedThemes,
                                key = { row -> "s0_row_${row.first().id}" }
                            ) { rowThemes ->
                                Row(
                                    modifier = contentWidthModifier,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowThemes.forEach { palette ->
                                        val isSelected = !useDynamicColors &&
                                            selectedThemeId.equals(palette.id, ignoreCase = true)
                                        Box(modifier = Modifier.weight(1f)) {
                                            ThemeCard(
                                                theme = palette,
                                                isSelected = isSelected,
                                                isCustomized = builtInOverrides.containsKey(palette.id.lowercase()),
                                                overrideData = builtInOverrides[palette.id.lowercase()],
                                                onClick = {
                                                    if (useDynamicColors) onToggleDynamicColors(false)
                                                    if (palette.id.equals("custom", ignoreCase = true)) {
                                                        onOpenCustomPaletteCreator()
                                                    } else {
                                                        onSelectThemeId(palette.id)
                                                    }
                                                },
                                                onCustomizeClick = {
                                                    if (palette.id.equals("custom", ignoreCase = true)) {
                                                        onOpenCustomPaletteCreator()
                                                    } else {
                                                        onCustomizeBuiltInTheme(palette)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    repeat(gridColumns - rowThemes.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            if (!isWideCustomisation) {
                                item(key = "section0_custom_builder") {
                                    Box(modifier = contentWidthModifier) { customBuilderCard() }
                                }
                            }
                        }
                        1 -> {
                            item(key = "section1_cards") {
                                Box(modifier = contentWidthModifier) {
                                    appearanceCard()
                                }
                            }
                        }
                        2 -> {
                            item(key = "section2_bars") {
                                Box(modifier = contentWidthModifier) { barsAndScaleCard() }
                            }
                        }
                        3 -> {
                            item(key = "section3_palettes_header") {
                                Box(modifier = contentWidthModifier) { palettesGalleryHeaderCard() }
                            }
                            items(
                                items = chunkedThemes,
                                key = { row -> "s3_row_${row.first().id}" }
                            ) { rowThemes ->
                                Row(
                                    modifier = contentWidthModifier,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowThemes.forEach { palette ->
                                        val isSelected = !useDynamicColors &&
                                            selectedThemeId.equals(palette.id, ignoreCase = true)
                                        Box(modifier = Modifier.weight(1f)) {
                                            ThemeCard(
                                                theme = palette,
                                                isSelected = isSelected,
                                                isCustomized = builtInOverrides.containsKey(palette.id.lowercase()),
                                                overrideData = builtInOverrides[palette.id.lowercase()],
                                                onClick = {
                                                    if (useDynamicColors) onToggleDynamicColors(false)
                                                    if (palette.id.equals("custom", ignoreCase = true)) {
                                                        onOpenCustomPaletteCreator()
                                                    } else {
                                                        onSelectThemeId(palette.id)
                                                    }
                                                },
                                                onCustomizeClick = {
                                                    if (palette.id.equals("custom", ignoreCase = true)) {
                                                        onOpenCustomPaletteCreator()
                                                    } else {
                                                        onCustomizeBuiltInTheme(palette)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    repeat(gridColumns - rowThemes.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        4 -> {
                            item(key = "section4_custom_builder") {
                                Box(modifier = contentWidthModifier) { customBuilderCard() }
                            }
                        }
                        5 -> {
                            item(key = "section5_infographics") {
                                Box(modifier = contentWidthModifier) {
                                    BackgroundInfographicsCustomizerCard(
                                        config = backgroundInfographicConfig,
                                        isExpanded = true,
                                        onToggleExpand = onToggleBackgroundInfographicCard,
                                        onUpdateConfig = onUpdateBackgroundInfographicConfig,
                                        telemetry = infographicTelemetry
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
internal fun ThemeCard(
    theme: StudioTheme,
    isSelected: Boolean,
    isCustomized: Boolean = false,
    overrideData: com.example.util.BuiltInPaletteOverride? = null,
    onClick: () -> Unit,
    onCustomizeClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isDarkActive = com.example.ui.theme.LocalIsDarkTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val cardTextColor = MaterialTheme.colorScheme.onSurface
    val cardSubTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cardPrimaryAccent = MaterialTheme.colorScheme.primary
    val themePreviewBg = com.example.ui.theme.themedSettingsCardColor()
    val cardReducedMotion = rememberIsReducedMotionEnabled()
    val cardSpeedScale = com.example.ui.theme.rememberAnimationSpeedScale()

    val lightColors = remember(theme.id, overrideData) {
        overrideData?.light ?: StudioThemeCatalog.defaultAppearanceFor(theme, isDark = false)
    }
    val darkColors = remember(theme.id, overrideData) {
        overrideData?.dark ?: StudioThemeCatalog.defaultAppearanceFor(theme, isDark = true)
    }
    val displayedPrimary = Color(if (isDarkActive) darkColors.primary else lightColors.primary)
    val displayedSecondary = Color(if (isDarkActive) darkColors.secondary else lightColors.secondary)
    val displayedBgDot = Color(if (isDarkActive) darkColors.background else lightColors.background)

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) cardPrimaryAccent else com.example.ui.theme.themedSettingsBorderColor(),
        animationSpec = ExpressiveMotion.scaledTween(180, cardSpeedScale, cardReducedMotion),
        label = "theme_card_border"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.dp else 1.dp,
        animationSpec = ExpressiveMotion.scaledSpring(0.58f, 680f, cardSpeedScale, cardReducedMotion),
        label = "theme_card_border_w"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = themePreviewBg,
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 104.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("theme_card_${theme.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(displayedPrimary))
                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(displayedSecondary))
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(displayedBgDot)
                            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCustomizeClick()
                            }
                            .testTag("customize_theme_btn_${theme.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = com.example.util.tr("Customize Palette"),
                            tint = cardPrimaryAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    AnimatedVisibility(
                        visible = isSelected,
                        enter = fadeIn(ExpressiveMotion.navigationFade) + scaleIn(animationSpec = ExpressiveMotion.bouncyScale),
                        exit = fadeOut(androidx.compose.animation.core.tween(110)) + scaleOut()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = cardPrimaryAccent,
                            modifier = Modifier.size(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = com.example.util.tr("Selected"),
                                    tint = cardPrimaryAccent.bestContrastingForeground(),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = com.example.util.tr(theme.name),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isSelected) cardPrimaryAccent else cardTextColor
                )
                Text(
                    text = if (isCustomized) com.example.util.tr("Customized") else com.example.util.tr(theme.category),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isCustomized) cardPrimaryAccent else cardSubTextColor
                )
            }
        }
    }
}
