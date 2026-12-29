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
 * TAB 1: APP SETTINGS (Separate Category)
 * Dedicated exclusively to general application behavior:
 * - In-App Language & Localization
 * - Default Measurement Units (mm, in, pt) & Auto-Save Drafts
 * - Paper Cost & Eco Estimator (Currency & Cost per physical sheet)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppSettingsContent(
    prefs: UserPreferences,
    focusedSection: Int = 0,
    backupStatusMessage: String?,
    backupStatusIsError: Boolean,
    onBackupToFolder: () -> Unit,
    onRestoreFromFolder: () -> Unit,
    onRestoreFromFile: () -> Unit,
    onOpenMetadataSettings: () -> Unit,
    onUpdatePrefs: (UserPreferences) -> Unit,
    hasCurrentProject: Boolean = false,
    onOpenBarCustomizer: (BarCustomizerScope) -> Unit,
    onResetCustomBars: () -> Unit,
    onSave: () -> Unit,
    onResetAppSettings: () -> Unit
) {
    val isLightTone = com.example.ui.theme.LocalIsLightCanvasTone.current
    val isPureWhite = com.example.ui.theme.LocalIsPureWhiteTheme.current
    val colorful = com.example.ui.theme.LocalThemeColorfulPalette.current
    val liquidTextColor = MaterialTheme.colorScheme.onSurface
    val liquidSubTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val liquidPrimaryAccent = MaterialTheme.colorScheme.primary
    val appSliderInactiveTrack = (MaterialTheme.colorScheme.onSurface).copy(alpha = 0.22f)
    val liquidSurfaceBg = com.example.ui.theme.themedSettingsCardColor()
    val liquidBorderStroke = com.example.ui.theme.themedSettingsBorderColor()
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isWideApp = maxWidth >= 560.dp

            val backupRestoreCard: @Composable () -> Unit = {
                SettingsBackupRestoreCard(
                    lastFolderLabel = prefs.lastExternalBackupFolderLabel,
                    backupStatusMessage = backupStatusMessage,
                    backupStatusIsError = backupStatusIsError,
                    onBackupToFolder = onBackupToFolder,
                    onRestoreFromFolder = onRestoreFromFolder,
                    onRestoreFromFile = onRestoreFromFile,
                    accentColor = liquidPrimaryAccent,
                    textColor = liquidTextColor,
                    subTextColor = liquidSubTextColor,
                    surfaceBg = liquidSurfaceBg,
                    borderStroke = liquidBorderStroke
                )
            }

            val languageCard: @Composable () -> Unit = {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("language_localization_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val localContext = LocalContext.current
                        val currentLocaleTag by com.example.util.LocaleHelper.selectedLocaleTag.collectAsStateWithLifecycle()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                SettingsSectionHeader(
                                    icon = Icons.Default.Language,
                                    title = com.example.util.tr("In-App Language"),
                                    subtitle = com.example.util.tr("Changes language inside the app only"),
                                    accentColor = liquidPrimaryAccent,
                                    textColor = liquidTextColor,
                                    subTextColor = liquidSubTextColor
                                )
                            }
                            SettingsValueBadge(
                                text = currentLocaleTag.uppercase(Locale.US),
                                accentColor = liquidPrimaryAccent
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            com.example.util.LocaleHelper.SUPPORTED_LOCALES.forEach { loc ->
                                val isSelected = currentLocaleTag.equals(loc.tag, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        com.example.util.LocaleHelper.setAppLocale(localContext, loc.tag)
                                    },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.primary),
                                    border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.primary),
                                    label = {
                                        Text(
                                            text = "${loc.nativeName} (${loc.regionBadge})",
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

            val workspaceUnitsCard: @Composable () -> Unit = {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.SettingsApplications,
                            title = com.example.util.tr("Workspace Behavior & Units"),
                            subtitle = com.example.util.tr("Ruler measurement system & background session persistence"),
                            accentColor = colorful.emerald,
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
                                    text = com.example.util.tr("Default Measurement Unit"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = liquidTextColor
                                )
                                Text(
                                    text = com.example.util.tr("Used across rulers, margins & bleed readouts"),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = liquidSubTextColor
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("mm" to "mm", "in" to "in", "pt" to "pt").forEach { (unit, label) ->
                                    val isSelected = prefs.defaultMeasurementUnit == unit
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onUpdatePrefs(prefs.copy(defaultMeasurementUnit = unit)) },
                                        colors = com.example.ui.theme.themedFilterChipColors(colorful.emerald),
                                        border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.emerald),
                                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = liquidBorderStroke)

                        SettingsSwitchRow(
                            title = com.example.util.tr("Auto-Save Workspace Drafts"),
                            subtitle = com.example.util.tr("Automatically preserve imposition progress when switching apps"),
                            checked = prefs.autoDraftEnabled,
                            onCheckedChange = { onUpdatePrefs(prefs.copy(autoDraftEnabled = it)) },
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )
                    }
                }
            }

            val customBarsQuickCard: @Composable () -> Unit = {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.DashboardCustomize,
                            title = com.example.util.tr("Custom Toolbars & UI Scale"),
                            subtitle = com.example.util.tr("Configure pinned Home & Editor bar actions and text size"),
                            accentColor = colorful.cyan,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenBarCustomizer(BarCustomizerScope.HOME) },
                                shape = RoundedCornerShape(10.dp),
                                border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.cyan),
                                colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.cyan),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${com.example.util.tr("Home Bars")} (${prefs.homeTopBarActions.size + prefs.homeBottomBarActions.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            if (hasCurrentProject) {
                                OutlinedButton(
                                    onClick = { onOpenBarCustomizer(BarCustomizerScope.WORKSPACE) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.violet),
                                    colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.violet),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(com.example.util.tr("Edit Canvas"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onResetCustomBars,
                            shape = RoundedCornerShape(10.dp),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.amber),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.amber),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(com.example.util.tr("Reset All Custom Bars to Default"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider(color = liquidBorderStroke)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = com.example.util.tr("UI Text & Control Scale"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = liquidTextColor
                            )
                            SettingsValueBadge(
                                text = "${String.format(Locale.US, "%.2f", prefs.uiFontScale)}×",
                                accentColor = liquidPrimaryAccent
                            )
                        }

                        Slider(
                            value = prefs.uiFontScale.coerceIn(0.5f, 2.5f),
                            onValueChange = { newVal ->
                                val rounded = ((newVal * 20).roundToInt() / 20f).coerceIn(0.5f, 2.5f)
                                onUpdatePrefs(prefs.copy(uiFontScale = rounded))
                            },
                            valueRange = 0.5f..2.5f,
                            steps = 39,
                            colors = SliderDefaults.colors(
                                thumbColor = liquidPrimaryAccent,
                                activeTrackColor = liquidPrimaryAccent,
                                inactiveTrackColor = appSliderInactiveTrack
                            )
                        )
                    }
                }
            }

            val paperCostCard: @Composable () -> Unit = {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.Eco,
                            title = com.example.util.tr("Paper Cost & Country Currency"),
                            subtitle = com.example.util.tr("Select your country currency & sheet cost for the Print Savings calculator"),
                            accentColor = colorful.emerald,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )

                        Text(
                            text = com.example.util.tr("Quick Country Currency Presets"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorful.emerald
                        )

                        var costText by remember(prefs.defaultCurrencySymbol, prefs.defaultCostPerSheet) {
                            mutableStateOf(String.format(Locale.US, "%.2f", prefs.defaultCostPerSheet))
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            UserPreferences.COUNTRY_CURRENCIES.forEach { option ->
                                val isSelected = prefs.defaultCurrencySymbol == option.currencySymbol
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val updated = prefs.copy(
                                            defaultCurrencySymbol = option.currencySymbol,
                                            defaultCostPerSheet = option.defaultSheetCost
                                        )
                                        costText = String.format(Locale.US, "%.2f", option.defaultSheetCost)
                                        onUpdatePrefs(updated)
                                    },
                                    colors = com.example.ui.theme.themedFilterChipColors(colorful.emerald),
                                    border = com.example.ui.theme.themedFilterChipBorder(isSelected, colorful.emerald),
                                    label = {
                                        Text(
                                            text = "${option.countryCode} (${option.currencySymbol})",
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = prefs.defaultCurrencySymbol,
                                onValueChange = { if (it.length <= 4) onUpdatePrefs(prefs.copy(defaultCurrencySymbol = it)) },
                                label = { Text(com.example.util.tr("Currency")) },
                                singleLine = true,
                                modifier = Modifier.width(108.dp)
                            )

                            OutlinedTextField(
                                value = costText,
                                onValueChange = {
                                    costText = it
                                    it.toFloatOrNull()?.let { valid ->
                                        onUpdatePrefs(prefs.copy(defaultCostPerSheet = valid.coerceAtLeast(0f)))
                                    }
                                },
                                label = { Text(com.example.util.tr("Cost per Physical Sheet")) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            val defaultMetadataLinkCard: @Composable () -> Unit = {
                Surface(
                    shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
                    color = liquidSurfaceBg,
                    border = BorderStroke(1.dp, liquidBorderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Default.Description,
                            title = com.example.util.tr("Default PDF Metadata"),
                            subtitle = com.example.util.tr("Pre-fill Author, Subject & Keywords on newly exported PDFs"),
                            accentColor = colorful.indigo,
                            textColor = liquidTextColor,
                            subTextColor = liquidSubTextColor
                        )
                        OutlinedButton(
                            onClick = onOpenMetadataSettings,
                            shape = RoundedCornerShape(12.dp),
                            border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.indigo),
                            colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.indigo),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("app_settings_metadata_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(com.example.util.tr("Open PDF Metadata Settings"), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
            }

            when (focusedSection) {
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        ) {
                            languageCard()
                        }
                    }
                }
                2 -> {
                    if (isWideApp) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                LiveAppUnitsCostPreviewCard(
                                    unit = prefs.defaultMeasurementUnit,
                                    currencySymbol = prefs.defaultCurrencySymbol,
                                    costPerSheet = prefs.defaultCostPerSheet,
                                    autoDraftEnabled = prefs.autoDraftEnabled
                                )
                                workspaceUnitsCard()
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                paperCostCard()
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                LiveAppUnitsCostPreviewCard(
                                    unit = prefs.defaultMeasurementUnit,
                                    currencySymbol = prefs.defaultCurrencySymbol,
                                    costPerSheet = prefs.defaultCostPerSheet,
                                    autoDraftEnabled = prefs.autoDraftEnabled
                                )
                                workspaceUnitsCard()
                                paperCostCard()
                            }
                        }
                    }
                }
                3 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        ) {
                            defaultMetadataLinkCard()
                        }
                    }
                }
                else -> {
                    if (isWideApp) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                LiveAppUnitsCostPreviewCard(
                                    unit = prefs.defaultMeasurementUnit,
                                    currencySymbol = prefs.defaultCurrencySymbol,
                                    costPerSheet = prefs.defaultCostPerSheet,
                                    autoDraftEnabled = prefs.autoDraftEnabled
                                )
                                backupRestoreCard()
                                languageCard()
                                defaultMetadataLinkCard()
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                workspaceUnitsCard()
                                paperCostCard()
                                customBarsQuickCard()
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                LiveAppUnitsCostPreviewCard(
                                    unit = prefs.defaultMeasurementUnit,
                                    currencySymbol = prefs.defaultCurrencySymbol,
                                    costPerSheet = prefs.defaultCostPerSheet,
                                    autoDraftEnabled = prefs.autoDraftEnabled
                                )
                                backupRestoreCard()
                                languageCard()
                                workspaceUnitsCard()
                                customBarsQuickCard()
                                paperCostCard()
                                defaultMetadataLinkCard()
                            }
                        }
                    }
                }
            }
        }

        // PINNED STICKY BOTTOM BAR FOR APP SETTINGS (only when editing units/drafts/cost)
        if (focusedSection == 0 || focusedSection == 2) {
            Surface(
                color = when {
                    isPureWhite -> Color.White
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(1.dp, liquidBorderStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onResetAppSettings,
                        border = com.example.ui.theme.themedOutlinedButtonBorder(colorful.amber),
                        colors = com.example.ui.theme.themedOutlinedButtonColors(colorful.amber),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(com.example.util.tr("Reset"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    Button(
                        onClick = onSave,
                        modifier = Modifier
                            .weight(1.4f)
                            .defaultMinSize(minHeight = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = com.example.ui.theme.themedButtonBorder(liquidPrimaryAccent),
                        colors = com.example.ui.theme.themedButtonColors(liquidPrimaryAccent)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(com.example.util.tr("Save Settings"), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
