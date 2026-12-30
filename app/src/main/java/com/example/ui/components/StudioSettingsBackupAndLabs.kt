package com.example.ui.components

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.expressiveSpringExpand
import com.example.ui.theme.expressiveSpringShrink
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.util.tr

internal data class BackupFileCandidate(
    val uri: Uri,
    val displayName: String,
    val lastModifiedMs: Long
)

internal fun queryDocumentDisplayName(context: Context, uri: Uri): String? {
    val queried = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.onFailure { com.example.util.AppLogger.d("StudioSettingsBackupAndLabs", "Operation failed", it) }.getOrNull()
    return queried?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
}

internal fun findBackupJsonFilesInFolder(
    context: Context,
    treeUri: Uri
): List<BackupFileCandidate> {
    val results = mutableListOf<BackupFileCandidate>()
    val seenDocIds = hashSetOf<String>()

    fun scanDir(dirDocId: String, depth: Int) {
        val childDirs = mutableListOf<String>()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                    if (docId.isBlank() || !seenDocIds.add(docId)) continue
                    val displayName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val mimeType = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                    val lastModified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L

                    if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (depth < 1) {
                            childDirs.add(docId)
                        }
                    } else {
                        val isJsonCandidate =
                            displayName.endsWith(".json", ignoreCase = true) ||
                                displayName.contains("ImposePrint_Settings_Backup", ignoreCase = true) ||
                                displayName.contains("PageWeaver_Settings_Backup", ignoreCase = true) ||
                                mimeType.contains("json", ignoreCase = true)
                        if (isJsonCandidate) {
                            val itemUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            results.add(
                                BackupFileCandidate(
                                    uri = itemUri,
                                    displayName = displayName.ifBlank { "ImposePrint_Settings_Backup.json" },
                                    lastModifiedMs = lastModified
                                )
                            )
                        }
                    }
                }
            }
        }.onFailure { com.example.util.AppLogger.d("StudioSettingsBackupAndLabs", "Operation failed", it) }
        if (depth < 1) {
            childDirs.forEach { scanDir(it, depth + 1) }
        }
    }

    val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.onFailure { com.example.util.AppLogger.d("StudioSettingsBackupAndLabs", "Operation failed", it) }.getOrNull()
    if (!rootDocId.isNullOrBlank()) {
        scanDir(rootDocId, 0)
    }

    return results.sortedByDescending { it.lastModifiedMs }
}

@Composable
internal fun SettingsBackupRestoreCard(
    lastFolderLabel: String,
    backupStatusMessage: String?,
    backupStatusIsError: Boolean,
    onBackupToFolder: () -> Unit,
    onRestoreFromFolder: () -> Unit,
    onRestoreFromFile: () -> Unit,
    accentColor: Color,
    textColor: Color,
    subTextColor: Color,
    surfaceBg: Color,
    borderStroke: Color
) {
    val haptic = LocalHapticFeedback.current
    val colorful = LocalThemeColorfulPalette.current

    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
        color = surfaceBg,
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.38f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_backup_restore_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsSectionHeader(
                icon = Icons.Default.SettingsBackupRestore,
                title = tr("Backup & Restore Settings"),
                subtitle = if (lastFolderLabel.isNotBlank()) {
                    "${tr("Last folder")}: $lastFolderLabel • ${tr("Survives Clear Data")}"
                } else {
                    tr("Save & restore settings, themes, and custom bars to any external folder")
                },
                accentColor = accentColor,
                textColor = textColor,
                subTextColor = subTextColor
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tr("After clearing app data, tap Restore Folder to scan your external backup folder directly (or Pick File for manual selection)."),
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        color = textColor.copy(alpha = 0.88f)
                    )
                }
            }

            AnimatedVisibility(
                visible = !backupStatusMessage.isNullOrBlank(),
                enter = expressiveSpringExpand(),
                exit = expressiveSpringShrink()
            ) {
                val messageText = backupStatusMessage.orEmpty()
                val statusTint = if (backupStatusIsError) MaterialTheme.colorScheme.error else colorful.emerald
                val statusBg = if (backupStatusIsError) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    colorful.emerald.copy(alpha = 0.14f)
                }
                val statusTextColor = if (backupStatusIsError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    textColor
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusBg,
                    border = BorderStroke(1.dp, statusTint.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (backupStatusIsError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = statusTint,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = messageText,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = statusTextColor
                        )
                    }
                }
            }

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBackupToFolder()
                },
                shape = RoundedCornerShape(12.dp),
                border = themedButtonBorder(accentColor),
                colors = themedButtonColors(accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("backup_settings_folder_button")
            ) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr("Backup to Folder"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 2,
                    softWrap = true
                )
            }

            val stackRestoreButtons = LocalDensity.current.fontScale >= 1.35f
            val restoreFolderBtn: @Composable (Modifier) -> Unit = { btnMod ->
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRestoreFromFolder()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.75f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = accentColor
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = btnMod
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("restore_settings_folder_button")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr("Restore Folder"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 2,
                        softWrap = true
                    )
                }
            }
            val pickFileBtn: @Composable (Modifier) -> Unit = { btnMod ->
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRestoreFromFile()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, borderStroke),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = textColor
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = btnMod
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("restore_settings_file_button")
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr("Pick File"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 2,
                        softWrap = true
                    )
                }
            }

            if (stackRestoreButtons) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    restoreFolderBtn(Modifier.fillMaxWidth())
                    pickFileBtn(Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    restoreFolderBtn(Modifier.weight(1f))
                    pickFileBtn(Modifier.weight(1f))
                }
            }
        }
    }
}
