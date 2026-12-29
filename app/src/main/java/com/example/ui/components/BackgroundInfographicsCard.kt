package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import com.example.ui.theme.toArgbLong
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BackgroundInfographicConfig
import com.example.model.BackgroundInfographicImageFit
import com.example.model.BackgroundInfographicScope
import com.example.model.BackgroundInfographicStyle
import com.example.model.BackgroundInfographicTarget
import com.example.model.BackgroundInfographicTelemetry
import com.example.ui.theme.LiveLiquidMeshBackground
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalLiquidGlowIntensity
import com.example.ui.theme.LocalLiquidGlowPreset
import com.example.ui.theme.PageWeaverInfographicBackdrop
import com.example.ui.theme.StudioMonoFontFamily
import com.example.ui.theme.customInfographicFileExists
import com.example.ui.theme.deleteCustomInfographicImage
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.getMeshGlowPalette
import com.example.ui.theme.importCustomInfographicImage
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedFilterChipBorder
import com.example.ui.theme.themedFilterChipColors
import com.example.util.AndroidCompatUtils
import com.example.util.LocaleHelper
import com.example.util.tr
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Intuitive, zero-jank Material 3 Studio card for configuring Page Weaver's background infographics
 * with visual mini-preview style tiles, 1-tap contrast presets, smooth live sliders, and custom
 * infographic photo import.
 */
@Composable
fun BackgroundInfographicsCustomizerCard(
    config: BackgroundInfographicConfig,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onUpdateConfig: (BackgroundInfographicConfig) -> Unit,
    telemetry: BackgroundInfographicTelemetry = BackgroundInfographicTelemetry.SAMPLE,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val liquidPreset = LocalLiquidGlowPreset.current
    val liquidPalette = remember(liquidPreset) { getMeshGlowPalette(liquidPreset) }
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)

    // Local draft state keeps sliders at 120fps without writing SharedPreferences or recomposing root AppTheme on every drag tick
    var draftConfig by remember { mutableStateOf(config) }
    LaunchedEffect(config) {
        draftConfig = config
    }

    val latestDraft by rememberUpdatedState(draftConfig)
    val latestCommitted by rememberUpdatedState(config)
    val latestOnUpdateConfig by rememberUpdatedState(onUpdateConfig)
    DisposableEffect(Unit) {
        onDispose {
            val clean = latestDraft.sanitized()
            if (clean != latestCommitted.sanitized()) {
                latestOnUpdateConfig(clean)
            }
        }
    }

    fun commitConfig(next: BackgroundInfographicConfig) {
        val clean = next.sanitized()
        draftConfig = clean
        onUpdateConfig(clean)
    }

    var showCustomGlowBgPicker by remember { mutableStateOf(false) }
    var showCustomGlowColorPicker by remember { mutableStateOf(false) }

    var isImportingImage by remember { mutableStateOf(false) }
    val hasExistingCustomImage = remember(draftConfig.customImagePath) {
        customInfographicFileExists(draftConfig.customImagePath)
    }

    val customInfographicPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isImportingImage = true
            scope.launch {
                val savedPath = importCustomInfographicImage(context, uri)
                isImportingImage = false
                if (savedPath != null) {
                    commitConfig(
                        draftConfig.copy(
                            style = BackgroundInfographicStyle.CUSTOM_IMAGE,
                            customImagePath = savedPath,
                            opacity = if (draftConfig.style == BackgroundInfographicStyle.NONE) {
                                BackgroundInfographicConfig.DEFAULT_OPACITY
                            } else {
                                draftConfig.opacity
                            }
                        )
                    )
                    Toast.makeText(
                        context,
                        LocaleHelper.translate("Custom infographic applied to background"),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        LocaleHelper.translate("Could not load selected infographic image"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val launchImagePicker: () -> Unit = {
        AndroidCompatUtils.safeLaunchActivityResult(
            context = context,
            fallbackMessage = "No photo picker available on this device."
        ) {
            customInfographicPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    val cardBg = com.example.ui.theme.themedSettingsCardColor()
    val cardBorder = if (isLiquid) {
        BorderStroke(1.dp, specularRim)
    } else {
        com.example.ui.theme.themedSettingsBorder()
    }
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = (if (isLiquid) liquidPalette.primary else MaterialTheme.colorScheme.primary)
        .let { raw ->
            with(com.example.ui.theme.ContrastEngine) {
                raw.copy(alpha = 1f).let { c ->
                    val bg = MaterialTheme.colorScheme.surface
                    if (wcagContrastRatio(c.toArgbLong(), bg.toArgbLong()) >= WCAG_NORMAL_TEXT_AA) c
                    else MaterialTheme.colorScheme.primary
                }
            }
        }
    val inactiveTrack = (if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.20f)
    val previewBg = if (isLiquid) liquidPalette.baseBackground else MaterialTheme.colorScheme.background

    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
        color = cardBg,
        border = cardBorder,
        modifier = modifier
            .fillMaxWidth()
            .testTag("background_infographics_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row (tappable to expand/collapse)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleExpand()
                    }
                    .padding(horizontal = 2.dp, vertical = 2.dp)
                    .testTag("background_infographics_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Dashboard,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr("Background Infographics"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        val badgeText = when {
                            draftConfig.hasRenderablePattern && draftConfig.tonalGlowEnabled ->
                                "${tr(draftConfig.style.shortLabel)} + Glow"
                            draftConfig.tonalGlowEnabled -> tr("Live Tonal Glow")
                            else -> tr(draftConfig.style.shortLabel)
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (draftConfig.isEnabled) accentColor.copy(alpha = 0.16f)
                            else com.example.ui.theme.themedSettingsSubCardColor()
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = StudioMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (draftConfig.isEnabled) accentColor else subColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = tr("Tap a visual preset or upload your own infographic to ImposePrint's backdrop"),
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = tr(if (isExpanded) "Collapse Background Infographics" else "Expand Background Infographics"),
                    tint = subColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expressiveSpringExpand(),
                exit = expressiveSpringShrink()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Live Interactive Preview Box with 1-tap Turn Off badge
                    val effectivePreviewBg = draftConfig.tonalGlowBackgroundColor?.let { Color(it) } ?: previewBg
                    val previewBgIsDark = effectivePreviewBg.luminance() < 0.44f
                    val previewPillBg = (if (previewBgIsDark) Color(0xFF0F172A) else Color.White).copy(alpha = 0.84f)
                    val previewPillText = if (previewBgIsDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                    val previewPillSub = if (previewBgIsDark) Color(0xFFCBD5E1) else Color(0xFF475569)
                    val activeGlowPreviewColor = Color(draftConfig.tonalGlowColor)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(effectivePreviewBg)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.34f),
                                RoundedCornerShape(16.dp)
                            )
                            .testTag("background_infographic_preview")
                    ) {
                        if (isLiquid && draftConfig.tonalGlowBackgroundColor == null) {
                            LiveLiquidMeshBackground(
                                modifier = Modifier.fillMaxSize(),
                                preset = liquidPreset,
                                intensity = LocalLiquidGlowIntensity.current
                            )
                        }
                        PageWeaverInfographicBackdrop(
                            target = BackgroundInfographicTarget.PREVIEW,
                            configOverride = draftConfig,
                            telemetry = telemetry,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Top-right 1-tap Turn Off pill when active
                        if (draftConfig.isEnabled) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        commitConfig(
                                            draftConfig.copy(
                                                style = BackgroundInfographicStyle.NONE,
                                                tonalGlowEnabled = false
                                            )
                                        )
                                    }
                                    .testTag("infographic_quick_off_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = previewPillBg,
                                    border = BorderStroke(1.dp, previewPillText.copy(alpha = 0.16f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = null,
                                            tint = previewPillSub,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = tr("Off"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = previewPillText
                                        )
                                    }
                                }
                            }
                        }

                        // Sample foreground glass pill to verify contrast and readability in real time
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = previewPillBg,
                                border = BorderStroke(1.dp, previewPillText.copy(alpha = 0.14f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (draftConfig.tonalGlowEnabled) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(activeGlowPreviewColor)
                                                .border(0.8.dp, previewPillText.copy(alpha = 0.35f), CircleShape)
                                        )
                                    }
                                    val previewPrimaryTitle = when {
                                        draftConfig.hasRenderablePattern -> tr(draftConfig.style.label)
                                        draftConfig.tonalGlowEnabled -> tr("Live Tonal Glow")
                                        else -> tr(draftConfig.style.label)
                                    }
                                    Text(
                                        text = previewPrimaryTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = previewPillText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (draftConfig.isEnabled) {
                                        val metricText = buildString {
                                            if (draftConfig.hasRenderablePattern) {
                                                append("${(draftConfig.opacity * 100).roundToInt()}%")
                                            }
                                            if (draftConfig.tonalGlowEnabled) {
                                                if (isNotEmpty()) append(" · ")
                                                append("Glow ${(draftConfig.tonalGlowIntensity * 100).roundToInt()}%")
                                            }
                                            append(" · ${tr(draftConfig.scope.label)}")
                                        }
                                        Text(
                                            text = metricText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily),
                                            color = previewPillSub,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Visual Mini-Preview Style Gallery
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = tr("Choose Visual Style"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = subColor
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BackgroundInfographicStyle.entries.forEach { style ->
                                val isSelected = draftConfig.style == style
                                InfographicStyleThumbnailTile(
                                    style = style,
                                    isSelected = isSelected,
                                    previewBg = previewBg,
                                    accentColor = accentColor,
                                    titleColor = titleColor,
                                    subColor = subColor,
                                    hasCustomImage = hasExistingCustomImage,
                                    customImagePath = draftConfig.customImagePath,
                                    tintWithTheme = draftConfig.tintWithTheme,
                                    telemetry = telemetry,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (style == BackgroundInfographicStyle.CUSTOM_IMAGE && !hasExistingCustomImage) {
                                            launchImagePicker()
                                        } else {
                                            commitConfig(draftConfig.copy(style = style))
                                        }
                                    }
                                )
                            }
                        }
                        Text(
                            text = tr(draftConfig.style.description),
                            style = MaterialTheme.typography.bodySmall,
                            color = subColor
                        )
                    }

                    // 3. Upload / Manage Custom Infographic Image Action
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                launchImagePicker()
                            },
                            enabled = !isImportingImage,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("upload_custom_infographic_button")
                        ) {
                            if (isImportingImage) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr(
                                    when {
                                        isImportingImage -> "Optimizing Infographic…"
                                        hasExistingCustomImage -> "Change Custom Infographic"
                                        else -> "Upload Custom Infographic"
                                    }
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (hasExistingCustomImage) {
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    deleteCustomInfographicImage(draftConfig.customImagePath)
                                    val fallbackStyle = if (draftConfig.style == BackgroundInfographicStyle.CUSTOM_IMAGE) {
                                        BackgroundInfographicStyle.NONE
                                    } else {
                                        draftConfig.style
                                    }
                                    commitConfig(
                                        draftConfig.copy(
                                            style = fallbackStyle,
                                            customImagePath = null
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("remove_custom_infographic_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = tr("Remove custom infographic"),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // 4. Built-In Live Tonal Glow Customizer
                    val glowPreviewTint = Color(draftConfig.tonalGlowColor)
                    val glowReadableTint = with(com.example.ui.theme.ContrastEngine) {
                        val bg = MaterialTheme.colorScheme.surface
                        if (wcagContrastRatio(glowPreviewTint.toArgbLong(), bg.toArgbLong()) >= WCAG_NORMAL_TEXT_AA) glowPreviewTint
                        else accentColor
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = com.example.ui.theme.themedSettingsSubCardColor(),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (draftConfig.tonalGlowEnabled) {
                                glowPreviewTint.copy(alpha = 0.42f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("infographic_tonal_glow_section")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Header + Reset + Enable Switch
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        commitConfig(draftConfig.copy(tonalGlowEnabled = !draftConfig.tonalGlowEnabled))
                                    }
                                    .padding(horizontal = 2.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = glowPreviewTint.copy(alpha = if (draftConfig.tonalGlowEnabled) 0.20f else 0.10f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (draftConfig.tonalGlowEnabled) glowReadableTint else subColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Live Tonal Glow"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tr("Ambient tonal blend behind infographics"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subColor,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                TextButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showCustomGlowBgPicker = false
                                        showCustomGlowColorPicker = false
                                        commitConfig(draftConfig.resetTonalGlowAppearance())
                                    },
                                    enabled = draftConfig.hasCustomTonalGlowAppearance,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("infographic_tonal_glow_reset_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = tr("Reset"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Switch(
                                    checked = draftConfig.tonalGlowEnabled,
                                    onCheckedChange = { enabled ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        commitConfig(draftConfig.copy(tonalGlowEnabled = enabled))
                                    },
                                    modifier = Modifier.testTag("infographic_tonal_glow_switch")
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f))

                            // Independent Background Colour Picker
                            val currentBgHex = draftConfig.tonalGlowBackgroundColor?.let { formatRgbHex(it) } ?: tr("Auto")
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr("Background Colour"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = titleColor
                                    )
                                    Text(
                                        text = currentBgHex,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = StudioMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = subColor
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .testTag("infographic_glow_bg_swatches"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val isAutoBg = draftConfig.tonalGlowBackgroundColor == null
                                    FilterChip(
                                        selected = isAutoBg,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showCustomGlowBgPicker = false
                                            commitConfig(
                                                draftConfig.copy(
                                                    tonalGlowEnabled = true,
                                                    tonalGlowBackgroundColor = null
                                                )
                                            )
                                        },
                                        label = { Text(tr("Auto"), style = MaterialTheme.typography.labelSmall) },
                                        colors = themedFilterChipColors(accentColor),
                                        border = themedFilterChipBorder(isAutoBg, accentColor),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("infographic_glow_bg_auto")
                                    )

                                    LIVE_GLOW_BG_SWATCHES.forEachIndexed { idx, argb ->
                                        val selectedGlowBg = draftConfig.tonalGlowBackgroundColor
                                        val selected = selectedGlowBg != null &&
                                            (selectedGlowBg or 0xFF000000L) == argb
                                        TonalColorSwatchDot(
                                            argb = argb,
                                            selected = selected,
                                            accentColor = accentColor,
                                            contentDescription = "Background colour ${formatRgbHex(argb)}",
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                commitConfig(
                                                    draftConfig.copy(
                                                        tonalGlowEnabled = true,
                                                        tonalGlowBackgroundColor = argb
                                                    )
                                                )
                                            },
                                            modifier = Modifier.testTag("infographic_glow_bg_swatch_$idx")
                                        )
                                    }

                                    FilterChip(
                                        selected = showCustomGlowBgPicker,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showCustomGlowBgPicker = !showCustomGlowBgPicker
                                            if (draftConfig.tonalGlowBackgroundColor == null) {
                                                commitConfig(
                                                    draftConfig.copy(
                                                        tonalGlowEnabled = true,
                                                        tonalGlowBackgroundColor = if (isLightTone) 0xFFF4F7FCL else 0xFF0F172AL
                                                    )
                                                )
                                            }
                                        },
                                        label = { Text(tr("Custom"), style = MaterialTheme.typography.labelSmall) },
                                        colors = themedFilterChipColors(accentColor),
                                        border = themedFilterChipBorder(showCustomGlowBgPicker, accentColor),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("infographic_glow_bg_custom_toggle")
                                    )
                                }

                                AnimatedVisibility(visible = showCustomGlowBgPicker) {
                                    InlineLiveHsvColorEditor(
                                        argb = draftConfig.tonalGlowBackgroundColor
                                            ?: if (isLightTone) 0xFFF4F7FCL else 0xFF0F172AL,
                                        accentColor = accentColor,
                                        titleColor = titleColor,
                                        subColor = subColor,
                                        inactiveTrack = inactiveTrack,
                                        onLiveColorChange = { nextArgb ->
                                            draftConfig = draftConfig.copy(
                                                tonalGlowEnabled = true,
                                                tonalGlowBackgroundColor = nextArgb
                                            )
                                        },
                                        onCommitColor = { nextArgb ->
                                            commitConfig(
                                                draftConfig.copy(
                                                    tonalGlowEnabled = true,
                                                    tonalGlowBackgroundColor = nextArgb
                                                )
                                            )
                                        }
                                    )
                                }
                            }

                            // Independent Glow Colour Picker
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr("Glow Colour"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = titleColor
                                    )
                                    Text(
                                        text = formatRgbHex(draftConfig.tonalGlowColor),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = StudioMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = glowReadableTint
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .testTag("infographic_glow_color_swatches"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LIVE_GLOW_COLOR_SWATCHES.forEachIndexed { idx, argb ->
                                        val selected = (draftConfig.tonalGlowColor or 0xFF000000L) == argb
                                        TonalColorSwatchDot(
                                            argb = argb,
                                            selected = selected,
                                            accentColor = accentColor,
                                            contentDescription = "Glow colour ${formatRgbHex(argb)}",
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                commitConfig(
                                                    draftConfig.copy(
                                                        tonalGlowEnabled = true,
                                                        tonalGlowColor = argb
                                                    )
                                                )
                                            },
                                            modifier = Modifier.testTag("infographic_glow_color_swatch_$idx")
                                        )
                                    }

                                    FilterChip(
                                        selected = showCustomGlowColorPicker,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showCustomGlowColorPicker = !showCustomGlowColorPicker
                                        },
                                        label = { Text(tr("Custom"), style = MaterialTheme.typography.labelSmall) },
                                        colors = themedFilterChipColors(accentColor),
                                        border = themedFilterChipBorder(showCustomGlowColorPicker, accentColor),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("infographic_glow_color_custom_toggle")
                                    )
                                }

                                AnimatedVisibility(visible = showCustomGlowColorPicker) {
                                    InlineLiveHsvColorEditor(
                                        argb = draftConfig.tonalGlowColor,
                                        accentColor = accentColor,
                                        titleColor = titleColor,
                                        subColor = subColor,
                                        inactiveTrack = inactiveTrack,
                                        onLiveColorChange = { nextArgb ->
                                            draftConfig = draftConfig.copy(
                                                tonalGlowEnabled = true,
                                                tonalGlowColor = nextArgb
                                            )
                                        },
                                        onCommitColor = { nextArgb ->
                                            commitConfig(
                                                draftConfig.copy(
                                                    tonalGlowEnabled = true,
                                                    tonalGlowColor = nextArgb
                                                )
                                            )
                                        }
                                    )
                                }
                            }

                            // Glow Intensity Presets + Smooth Live Slider
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr("Glow Intensity"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = titleColor
                                    )
                                    Text(
                                        text = "${(draftConfig.tonalGlowIntensity * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = StudioMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = glowReadableTint
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        0.25f to "Subtle",
                                        0.45f to "Balanced",
                                        0.75f to "Rich"
                                    ).forEach { (presetIntensity, label) ->
                                        val selected = abs(draftConfig.tonalGlowIntensity - presetIntensity) < 0.03f
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                commitConfig(
                                                    draftConfig.copy(
                                                        tonalGlowEnabled = true,
                                                        tonalGlowIntensity = presetIntensity
                                                    )
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tr(label),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            },
                                            colors = themedFilterChipColors(accentColor),
                                            border = themedFilterChipBorder(selected, accentColor),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }

                                Slider(
                                    value = draftConfig.tonalGlowIntensity,
                                    onValueChange = { nextVal ->
                                        draftConfig = draftConfig.copy(
                                            tonalGlowEnabled = if (nextVal > 0.01f) true else draftConfig.tonalGlowEnabled,
                                            tonalGlowIntensity = nextVal
                                        )
                                    },
                                    onValueChangeFinished = { commitConfig(draftConfig) },
                                    valueRange = BackgroundInfographicConfig.MIN_TONAL_GLOW_INTENSITY..BackgroundInfographicConfig.MAX_TONAL_GLOW_INTENSITY,
                                    colors = SliderDefaults.colors(
                                        thumbColor = glowPreviewTint,
                                        activeTrackColor = glowPreviewTint,
                                        inactiveTrackColor = inactiveTrack
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("infographic_tonal_glow_intensity_slider")
                                )
                            }
                        }
                    }

                    // 5. Fine-Tuning Controls (pattern-specific sliders + universal placement/motion)
                    AnimatedVisibility(visible = draftConfig.isEnabled) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.26f))

                            if (draftConfig.hasRenderablePattern) {
                                // Quick Look Intensity Presets + Opacity Slider
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tr("Background Visibility"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = titleColor
                                        )
                                        Text(
                                            text = "${(draftConfig.opacity * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = StudioMonoFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = accentColor
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(
                                            0.16f to "Subtle",
                                            0.30f to "Balanced",
                                            0.48f to "Bold"
                                        ).forEach { (presetAlpha, label) ->
                                            val selected = abs(draftConfig.opacity - presetAlpha) < 0.025f
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    commitConfig(draftConfig.copy(opacity = presetAlpha))
                                                },
                                                label = {
                                                    Text(
                                                        text = tr(label),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1
                                                    )
                                                },
                                                colors = themedFilterChipColors(accentColor),
                                                border = themedFilterChipBorder(selected, accentColor),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                            )
                                        }
                                    }
                                    Slider(
                                        value = draftConfig.opacity,
                                        onValueChange = { draftConfig = draftConfig.copy(opacity = it) },
                                        onValueChangeFinished = { commitConfig(draftConfig) },
                                        valueRange = BackgroundInfographicConfig.MIN_OPACITY..BackgroundInfographicConfig.MAX_OPACITY,
                                        colors = SliderDefaults.colors(
                                            thumbColor = accentColor,
                                            activeTrackColor = accentColor,
                                            inactiveTrackColor = inactiveTrack
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("infographic_opacity_slider")
                                    )
                                }
                            }

                            // Placement Scope (applies to infographics & Live Tonal Glow)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = tr("Show On"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subColor
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BackgroundInfographicScope.entries.forEach { targetScope ->
                                        val isSelected = draftConfig.scope == targetScope
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                commitConfig(draftConfig.copy(scope = targetScope))
                                            },
                                            label = {
                                                Text(
                                                    text = tr(targetScope.label),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = themedFilterChipColors(accentColor),
                                            border = themedFilterChipBorder(isSelected, accentColor),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("infographic_scope_${targetScope.id}")
                                        )
                                    }
                                }
                            }

                            // Custom Image Placement Fit Mode
                            if (draftConfig.style == BackgroundInfographicStyle.CUSTOM_IMAGE && draftConfig.hasValidCustomImage) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = tr("Image Placement"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = subColor
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        BackgroundInfographicImageFit.entries.forEach { fit ->
                                            val isSelected = draftConfig.imageFit == fit
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    commitConfig(draftConfig.copy(imageFit = fit))
                                                },
                                                label = {
                                                    Text(
                                                        text = tr(fit.label),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1
                                                    )
                                                },
                                                colors = themedFilterChipColors(accentColor),
                                                border = themedFilterChipBorder(isSelected, accentColor),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("infographic_fit_${fit.id}")
                                            )
                                        }
                                    }
                                }
                            }

                            // Scale Slider (applies to Vector presets AND Tiled Custom Image)
                            if (draftConfig.hasRenderablePattern &&
                                (draftConfig.style != BackgroundInfographicStyle.CUSTOM_IMAGE ||
                                    draftConfig.imageFit == BackgroundInfographicImageFit.TILE)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tr(
                                                if (draftConfig.style == BackgroundInfographicStyle.CUSTOM_IMAGE) {
                                                    "Tile Scale"
                                                } else {
                                                    "Graphic Scale"
                                                }
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = titleColor
                                        )
                                        Text(
                                            text = "${(draftConfig.scale * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = StudioMonoFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = accentColor
                                        )
                                    }
                                    Slider(
                                        value = draftConfig.scale,
                                        onValueChange = { draftConfig = draftConfig.copy(scale = it) },
                                        onValueChangeFinished = { commitConfig(draftConfig) },
                                        valueRange = BackgroundInfographicConfig.MIN_SCALE..BackgroundInfographicConfig.MAX_SCALE,
                                        colors = SliderDefaults.colors(
                                            thumbColor = accentColor,
                                            activeTrackColor = accentColor,
                                            inactiveTrackColor = inactiveTrack
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("infographic_scale_slider")
                                    )
                                }
                            }

                            // Theme Color Harmony Switch
                            if (draftConfig.hasRenderablePattern) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            commitConfig(draftConfig.copy(tintWithTheme = !draftConfig.tintWithTheme))
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp)
                                    ) {
                                        Text(
                                            text = tr(
                                                if (draftConfig.style == BackgroundInfographicStyle.CUSTOM_IMAGE) {
                                                    "Soften Image Colors"
                                                } else {
                                                    "Adapt to Theme Accent"
                                                }
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = titleColor
                                        )
                                        Text(
                                            text = tr(
                                                if (draftConfig.style == BackgroundInfographicStyle.CUSTOM_IMAGE) {
                                                    "Gently desaturates busy charts so foreground cards stay readable"
                                                } else {
                                                    "Uses your active theme accent instead of neutral monochrome lines"
                                                }
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subColor
                                        )
                                    }
                                    Switch(
                                        checked = draftConfig.tintWithTheme,
                                        onCheckedChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            commitConfig(draftConfig.copy(tintWithTheme = it))
                                        },
                                        modifier = Modifier.testTag("infographic_tint_switch")
                                    )
                                }
                            }

                            // Ambient Motion Switch (applies to procedural visual styles and Live Tonal Glow)
                            if (draftConfig.style != BackgroundInfographicStyle.CUSTOM_IMAGE || draftConfig.tonalGlowEnabled) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            commitConfig(draftConfig.copy(animateMotion = !draftConfig.animateMotion))
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp)
                                    ) {
                                        Text(
                                            text = tr("Animate Motion"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = titleColor
                                        )
                                        Text(
                                            text = tr("Gently animates background shapes, stars, and ambient motion"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subColor
                                        )
                                    }
                                    Switch(
                                        checked = draftConfig.animateMotion,
                                        onCheckedChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            commitConfig(draftConfig.copy(animateMotion = it))
                                        },
                                        modifier = Modifier.testTag("infographic_animate_motion_switch")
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

/**
 * Tactile visual mini-preview tile showing an actual miniature render of each infographic style.
 */
@Composable
private fun InfographicStyleThumbnailTile(
    style: BackgroundInfographicStyle,
    isSelected: Boolean,
    previewBg: Color,
    accentColor: Color,
    titleColor: Color,
    subColor: Color,
    hasCustomImage: Boolean,
    customImagePath: String?,
    tintWithTheme: Boolean,
    telemetry: BackgroundInfographicTelemetry,
    onClick: () -> Unit
) {
    val tileShape = RoundedCornerShape(14.dp)
    val borderStroke = if (isSelected) {
        BorderStroke(1.8.dp, accentColor)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.34f))
    }

    Surface(
        shape = tileShape,
        color = if (isSelected) accentColor.copy(alpha = 0.12f) else previewBg.copy(alpha = 0.65f),
        border = borderStroke,
        modifier = Modifier
            .width(86.dp)
            .defaultMinSize(minHeight = 88.dp)
            .clip(tileShape)
            .clickable(onClick = onClick)
            .testTag("infographic_style_${style.id}")
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(previewBg)
                    .border(
                        0.8.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f),
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    style == BackgroundInfographicStyle.NONE -> {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = subColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    style == BackgroundInfographicStyle.CUSTOM_IMAGE && !hasCustomImage -> {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    else -> {
                        val thumbConfig = remember(style, customImagePath, tintWithTheme) {
                            BackgroundInfographicConfig(
                                style = style,
                                opacity = 0.68f,
                                scale = 1.0f,
                                tintWithTheme = tintWithTheme,
                                customImagePath = customImagePath,
                                animateMotion = false
                            )
                        }
                        PageWeaverInfographicBackdrop(
                            target = BackgroundInfographicTarget.PREVIEW,
                            configOverride = thumbConfig,
                            telemetry = telemetry,
                            compactThumbnail = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = tr(style.shortLabel),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (isSelected) accentColor else titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private val LIVE_GLOW_BG_SWATCHES = listOf(
    0xFFFFFFFFL,
    0xFFF4F7FCL,
    0xFFEEF7F4L,
    0xFFFFF8EEL,
    0xFFF5F2FFL,
    0xFFFEF2F4L,
    0xFF1E293BL,
    0xFF0F172AL,
    0xFF071A1CL,
    0xFF140E26L,
    0xFF1B0E17L,
    0xFF05080FL,
    0xFF000000L
)

private val LIVE_GLOW_COLOR_SWATCHES = listOf(
    0xFF4F6DF5L, // Cobalt
    0xFF38BDF8L, // Sky
    0xFF14B8A6L, // Teal
    0xFF10B981L, // Emerald
    0xFF6366F1L, // Indigo
    0xFF8B5CF6L, // Violet
    0xFFF43F5EL, // Rose
    0xFFFB7185L, // Coral
    0xFFF59E0BL, // Amber
    0xFF65A30DL, // Sage
    0xFF94A3B8L  // Cool Slate
)

private fun formatRgbHex(argb: Long): String {
    return String.format("#%06X", (argb.toInt() and 0x00FFFFFF))
}

@Composable
private fun TonalColorSwatchDot(
    argb: Long,
    selected: Boolean,
    accentColor: Color,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swatchColor = Color(argb)
    val checkTint = if (swatchColor.luminance() > 0.56f) Color(0xFF0F172A) else Color.White
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(
                    width = if (selected) 2.2.dp else 1.dp,
                    color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = contentDescription,
                    tint = checkTint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun InlineLiveHsvColorEditor(
    argb: Long,
    accentColor: Color,
    titleColor: Color,
    subColor: Color,
    inactiveTrack: Color,
    onLiveColorChange: (Long) -> Unit,
    onCommitColor: (Long) -> Unit
) {
    val initialHsv = remember { FloatArray(3) }
    var hue by remember {
        android.graphics.Color.colorToHSV(argb.toInt(), initialHsv)
        mutableFloatStateOf(initialHsv[0])
    }
    var saturation by remember {
        android.graphics.Color.colorToHSV(argb.toInt(), initialHsv)
        mutableFloatStateOf(initialHsv[1])
    }
    var brightness by remember {
        android.graphics.Color.colorToHSV(argb.toInt(), initialHsv)
        mutableFloatStateOf(initialHsv[2])
    }
    var hexInput by remember { mutableStateOf(formatRgbHex(argb).removePrefix("#")) }

    LaunchedEffect(argb) {
        val currentComputed = (android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness)).toLong() and 0xFFFFFFFFL) or 0xFF000000L
        val normalizedArg = (argb or 0xFF000000L)
        if (currentComputed != normalizedArg) {
            val fresh = FloatArray(3)
            android.graphics.Color.colorToHSV(normalizedArg.toInt(), fresh)
            hue = fresh[0]
            saturation = fresh[1]
            brightness = fresh[2]
            hexInput = formatRgbHex(normalizedArg).removePrefix("#")
        }
    }

    fun currentPackedArgb(): Long {
        val colorInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness))
        return (colorInt.toLong() and 0xFFFFFFFFL) or 0xFF000000L
    }

    val hueGradient = remember {
        Brush.horizontalGradient(
            listOf(
                Color.Red,
                Color.Yellow,
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Hue Spectrum Bar + Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(tr("Hue"), style = MaterialTheme.typography.labelSmall, color = subColor)
                    Text("${hue.roundToInt()}°", style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily), color = titleColor)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(hueGradient)
                )
                Slider(
                    value = hue,
                    onValueChange = { nextHue ->
                        hue = nextHue
                        val packed = currentPackedArgb()
                        hexInput = formatRgbHex(packed).removePrefix("#")
                        onLiveColorChange(packed)
                    },
                    onValueChangeFinished = { onCommitColor(currentPackedArgb()) },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.hsv(hue, 0.9f, 0.95f),
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Saturation & Brightness Sliders
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("Saturation"), style = MaterialTheme.typography.labelSmall, color = subColor)
                        Text("${(saturation * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily), color = titleColor)
                    }
                    Slider(
                        value = saturation,
                        onValueChange = { nextSat ->
                            saturation = nextSat
                            val packed = currentPackedArgb()
                            hexInput = formatRgbHex(packed).removePrefix("#")
                            onLiveColorChange(packed)
                        },
                        onValueChangeFinished = { onCommitColor(currentPackedArgb()) },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = inactiveTrack
                        )
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("Brightness"), style = MaterialTheme.typography.labelSmall, color = subColor)
                        Text("${(brightness * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMonoFontFamily), color = titleColor)
                    }
                    Slider(
                        value = brightness,
                        onValueChange = { nextVal ->
                            brightness = nextVal
                            val packed = currentPackedArgb()
                            hexInput = formatRgbHex(packed).removePrefix("#")
                            onLiveColorChange(packed)
                        },
                        onValueChangeFinished = { onCommitColor(currentPackedArgb()) },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = inactiveTrack
                        )
                    )
                }
            }

            // Live Hex Entry
            OutlinedTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val cleaned = raw.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
                    hexInput = cleaned
                    if (cleaned.length == 6) {
                        val parsed = cleaned.toLongOrNull(16)
                        if (parsed != null) {
                            val packed = parsed or 0xFF000000L
                            val fresh = FloatArray(3)
                            android.graphics.Color.colorToHSV(packed.toInt(), fresh)
                            hue = fresh[0]
                            saturation = fresh[1]
                            brightness = fresh[2]
                            onCommitColor(packed)
                        }
                    }
                },
                label = { Text(tr("Hex Color"), style = MaterialTheme.typography.labelSmall) },
                prefix = { Text("#", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = StudioMonoFontFamily)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = StudioMonoFontFamily),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
