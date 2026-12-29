package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.ExpressiveMorphSurface
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.themedCardContainerColor

@Composable
fun AddPageDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onScanPages: () -> Unit,
    onImportPdfs: () -> Unit,
    onImportImages: () -> Unit,
    onInsertBlank: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val colorful = LocalThemeColorfulPalette.current
    com.example.ui.theme.StudioDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest
    ) {
        com.example.ui.theme.StudioDropdownMenuItem(
            text = { Text(com.example.util.tr("Scan Pages (ML Kit)"), fontWeight = FontWeight.SemiBold) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.DocumentScanner,
                    contentDescription = null,
                    tint = colorful.cyan
                )
            },
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDismissRequest()
                onScanPages()
            },
            modifier = Modifier.testTag("add_page_menu_scan")
        )
        com.example.ui.theme.StudioDropdownMenuItem(
            text = { Text(com.example.util.tr("Open Files (PDF, Docs, PPT)"), fontWeight = FontWeight.SemiBold) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = colorful.rose
                )
            },
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDismissRequest()
                onImportPdfs()
            },
            modifier = Modifier.testTag("add_page_menu_pdfs")
        )
        com.example.ui.theme.StudioDropdownMenuItem(
            text = { Text(com.example.util.tr("Open Images"), fontWeight = FontWeight.SemiBold) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    tint = colorful.emerald
                )
            },
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDismissRequest()
                onImportImages()
            },
            modifier = Modifier.testTag("add_page_menu_images")
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        com.example.ui.theme.StudioDropdownMenuItem(
            text = { Text(com.example.util.tr("Insert Blank Page"), fontWeight = FontWeight.SemiBold) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.NoteAdd,
                    contentDescription = null,
                    tint = colorful.violet
                )
            },
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDismissRequest()
                onInsertBlank()
            },
            modifier = Modifier.testTag("add_page_menu_blank")
        )
    }
}

/**
 * Compact In-App Language Switcher Pill for the Editor Top Bar.
 */
@Composable
fun EditorLanguageSelectorPill(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val selectedLangTag by com.example.util.LocaleHelper.selectedLocaleTag.collectAsStateWithLifecycle()
    var showMenu by remember { mutableStateOf(false) }

    val activeLocale = remember(selectedLangTag) {
        com.example.util.LocaleHelper.SUPPORTED_LOCALES.find {
            it.tag.equals(selectedLangTag, ignoreCase = true)
        } ?: com.example.util.LocaleHelper.SUPPORTED_LOCALES.first()
    }

    Box(modifier = modifier) {
        ExpressiveMorphSurface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showMenu = true
            },
            shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(20.dp),
            color = if (isPureWhite) {
                Color.White
            } else {
                themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest)
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(
                1.dp,
                if (isPureWhite) colorful.amber.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            ),
            shadowElevation = 2.dp,
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .testTag("editor_language_switcher_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = com.example.util.tr("In-App Language (Built-In)"),
                    tint = if (isPureWhite) colorful.amber else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = activeLocale.regionBadge,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        com.example.ui.theme.StudioDropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            com.example.util.LocaleHelper.SUPPORTED_LOCALES.forEach { localeItem ->
                val isSelected = localeItem.tag.equals(selectedLangTag, ignoreCase = true)
                com.example.ui.theme.StudioDropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = localeItem.regionBadge,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                color = colorful.cyan
                            )
                            Text(
                                text = "${localeItem.nativeName} (${localeItem.englishName})",
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        }
                    },
                    isSelected = isSelected,
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colorful.emerald,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        com.example.util.LocaleHelper.setAppLocale(context, localeItem.tag)
                        showMenu = false
                    },
                    modifier = Modifier.testTag("editor_lang_option_${localeItem.tag}")
                )
            }
        }
    }
}
