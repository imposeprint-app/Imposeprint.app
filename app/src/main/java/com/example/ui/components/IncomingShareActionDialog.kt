package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.theme.ContrastEngine
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalMaterialBlurEnabled
import com.example.ui.theme.expressiveDialogMotion
import com.example.ui.theme.predictiveBackTransform
import com.example.ui.theme.android16BackdropBlur
import com.example.ui.theme.bestContrastingForeground
import com.example.ui.theme.computeStudioAdaptiveMetrics
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedSettingsBorderColor
import com.example.ui.theme.themedSettingsSubCardColor
import com.example.util.IncomingShareHelper
import com.example.util.PdfPrintHelper
import com.example.util.StagedIncomingFile
import com.example.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Responsive Material 3 Expressive chooser shown when another app shares or opens files
 * into Page Weaver via Android Sharesheet (ACTION_SEND / SEND_MULTIPLE / VIEW).
 */
@Composable
fun IncomingShareActionDialog(
    stagedFiles: List<StagedIncomingFile>,
    isStaging: Boolean,
    onImportToPageViewer: (List<StagedIncomingFile>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isBlurActive = isLiquid || LocalMaterialBlurEnabled.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)

    val dialogMotion = com.example.ui.theme.rememberExpressiveDialogController()
    val predictiveBackState = com.example.ui.theme.rememberPredictiveBackState()
    val dismissAnimated: () -> Unit = { dialogMotion.dismiss(onDismiss) }
    val dismissFromBackGesture: () -> Unit = { dialogMotion.dismissFromPredictiveBack(onDismiss) }

    com.example.ui.theme.SafePredictiveBackHandler(
        enabled = true,
        state = predictiveBackState
    ) {
        dismissFromBackGesture()
    }

    val cardBase = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
    val effectiveCardBg = if (isBlurActive) cardBase.copy(alpha = 0.88f) else MaterialTheme.colorScheme.surfaceContainerHigh
    val titleInk = MaterialTheme.colorScheme.onSurface
    val subInk = MaterialTheme.colorScheme.onSurfaceVariant

    val primaryFile = stagedFiles.firstOrNull()
    val previewBitmap by produceState<Bitmap?>(initialValue = null, primaryFile) {
        value = if (primaryFile == null) null else withContext(Dispatchers.IO) {
            renderPreviewThumbnail(primaryFile)
        }
    }

    val printFailedMsg = tr("Could not open system print dialog for this file.")
    val shareFailedMsg = tr("Unable to open Android Share Sheet.")

    val baseScrimAlpha = if (isBlurActive) 0.36f else 0.52f
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val scrimAlpha = (baseScrimAlpha *
                    dialogMotion.alpha.value.coerceIn(0f, 1f) *
                    com.example.ui.theme.PredictiveBackMath.computeScrimAlphaMultiplier(predictiveBackState.visualProgress))
                    .coerceIn(0f, 0.65f)
                if (scrimAlpha > 0.005f) {
                    drawRect(Color.Black.copy(alpha = scrimAlpha))
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = dismissAnimated
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .zIndex(50f),
        contentAlignment = Alignment.Center
    ) {
        val containerMaxHeight = maxHeight
        val adaptive = computeStudioAdaptiveMetrics(maxWidth, maxHeight)
        val useSplit = adaptive.supportsSplitPane && !isStaging && stagedFiles.isNotEmpty()
        val cardMaxWidth = if (useSplit) adaptive.dialogMaxWidth.coerceAtLeast(560.dp) else 460.dp
        val cardShape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(28.dp)

        Box(
            modifier = Modifier
                .padding(horizontal = if (adaptive.isSmallPhoneLandscape) 12.dp else 18.dp, vertical = 10.dp)
                .widthIn(max = cardMaxWidth)
                .fillMaxWidth()
                .heightIn(max = (maxHeight * adaptive.dialogMaxHeightFraction).coerceAtLeast(220.dp))
                .expressiveDialogMotion(dialogMotion, clipRoundedCorners = false)
                .predictiveBackTransform(predictiveBackState, clipCorners = false)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            if (isBlurActive) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(cardShape)
                        .android16BackdropBlur(cornerRadius = 28.dp, shape = cardShape, useBackgroundOnly = true)
                )
            }
            Surface(
                shape = cardShape,
                color = effectiveCardBg,
                border = BorderStroke(
                    width = 1.dp,
                    brush = if (isBlurActive) specularRim else androidx.compose.ui.graphics.SolidColor(themedSettingsBorderColor())
                ),
                shadowElevation = if (isBlurActive) 0.dp else 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("incoming_share_action_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (adaptive.isCompactHeight) 16.dp else 20.dp,
                            vertical = if (adaptive.isCompactHeight) 14.dp else 18.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (adaptive.isCompactHeight) 10.dp else 14.dp)
                ) {
                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Shared File Received"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = titleInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (stagedFiles.size > 1) {
                                    "${stagedFiles.size} ${tr("files ready to weave, print, or share")}"
                                } else {
                                    tr("Choose how to handle this document")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = subInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            onClick = dismissAnimated,
                            shape = CircleShape,
                            color = themedSettingsSubCardColor(),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .testTag("incoming_share_close_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = tr("Close"),
                                    tint = titleInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (isStaging) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = tr("Preparing shared file…"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = subInk
                                )
                            }
                        }
                    } else if (stagedFiles.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tr("Could not read the shared file."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(
                                onClick = dismissAnimated,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(tr("Close"))
                            }
                        }
                    } else if (useSplit) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = (containerMaxHeight * 0.68f).coerceAtLeast(180.dp)),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Left pane: File visual preview + dimensions
                            val safePrimary = primaryFile ?: stagedFiles.first()
                            Column(
                                modifier = Modifier
                                    .weight(0.42f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                IncomingFilePreviewTile(
                                    primaryFile = safePrimary,
                                    previewBitmap = previewBitmap,
                                    totalCount = stagedFiles.size,
                                    compact = true
                                )
                            }

                            // Right pane: Metadata summary + Primary Actions
                            Column(
                                modifier = Modifier
                                    .weight(0.58f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StagedFilesMetadataList(stagedFiles = stagedFiles)
                                IncomingShareActionButtons(
                                    stagedFiles = stagedFiles,
                                    compact = adaptive.isCompactHeight,
                                    onImportToPageViewer = { onImportToPageViewer(stagedFiles) },
                                    onPrintOriginal = {
                                        val ok = IncomingShareHelper.printStagedFilesOriginal(context, stagedFiles)
                                        if (!ok) {
                                            Toast.makeText(context, printFailedMsg, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onReShare = {
                                        val ok = PdfPrintHelper.shareMultipleOrSingleFiles(
                                            context = context,
                                            files = stagedFiles.map { it.file to it.mimeType },
                                            chooserTitle = primaryFile?.displayName ?: "Share"
                                        )
                                        if (!ok) {
                                            Toast.makeText(context, shareFailedMsg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val safePrimary = primaryFile ?: stagedFiles.first()
                            IncomingFilePreviewTile(
                                primaryFile = safePrimary,
                                previewBitmap = previewBitmap,
                                totalCount = stagedFiles.size,
                                compact = adaptive.isCompactHeight
                            )
                            StagedFilesMetadataList(stagedFiles = stagedFiles)
                            IncomingShareActionButtons(
                                stagedFiles = stagedFiles,
                                compact = adaptive.isCompactHeight,
                                onImportToPageViewer = { onImportToPageViewer(stagedFiles) },
                                onPrintOriginal = {
                                    val ok = IncomingShareHelper.printStagedFilesOriginal(context, stagedFiles)
                                    if (!ok) {
                                        Toast.makeText(context, printFailedMsg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onReShare = {
                                    val ok = PdfPrintHelper.shareMultipleOrSingleFiles(
                                        context = context,
                                        files = stagedFiles.map { it.file to it.mimeType },
                                        chooserTitle = primaryFile?.displayName ?: "Share"
                                    )
                                    if (!ok) {
                                        Toast.makeText(context, shareFailedMsg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomingFilePreviewTile(
    primaryFile: StagedIncomingFile,
    previewBitmap: Bitmap?,
    totalCount: Int,
    compact: Boolean
) {
    val subCardBg = themedSettingsSubCardColor()
    val borderColor = themedSettingsBorderColor()
    val aspect = if (primaryFile.pixelWidth > 0 && primaryFile.pixelHeight > 0) {
        (primaryFile.pixelWidth.toFloat() / primaryFile.pixelHeight.toFloat()).coerceIn(0.45f, 2.2f)
    } else {
        1.25f
    }

    Surface(
        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(18.dp),
        color = subCardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (compact) 84.dp else 118.dp, max = if (compact) 140.dp else 185.dp)
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            val currentBitmap = previewBitmap
            if (currentBitmap != null) {
                Image(
                    bitmap = currentBitmap.asImageBitmap(),
                    contentDescription = primaryFile.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Icon(
                    imageVector = when {
                        primaryFile.isPdf -> Icons.Default.PictureAsPdf
                        primaryFile.isImage -> Icons.Default.Image
                        else -> Icons.Default.Description
                    },
                    contentDescription = primaryFile.displayName,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
            }

            if (totalCount > 1) {
                val badgeBg = MaterialTheme.colorScheme.primary
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    Text(
                        text = "+${totalCount - 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeBg.bestContrastingForeground(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StagedFilesMetadataList(stagedFiles: List<StagedIncomingFile>) {
    val subCardBg = themedSettingsSubCardColor()
    val borderColor = themedSettingsBorderColor()
    val titleInk = MaterialTheme.colorScheme.onSurface
    val subInk = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = subCardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            stagedFiles.take(3).forEach { file ->
                val details = buildList {
                    if (file.isPdf && file.pageCount > 0) {
                        add("${file.pageCount} ${if (file.pageCount == 1) tr("page") else tr("pages")}")
                    }
                    if (file.pixelWidth > 0 && file.pixelHeight > 0) {
                        add("${file.pixelWidth}×${file.pixelHeight}")
                    }
                    add(IncomingShareHelper.formatReadableFileSize(file.sizeBytes))
                }.joinToString(" • ")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when {
                            file.isPdf -> Icons.Default.PictureAsPdf
                            file.isImage -> Icons.Default.Image
                            else -> Icons.Default.Description
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = titleInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = details,
                            style = MaterialTheme.typography.labelSmall,
                            color = subInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (stagedFiles.size > 3) {
                Text(
                    text = "+${stagedFiles.size - 3} ${tr("more files")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = subInk
                )
            }
        }
    }
}

@Composable
private fun IncomingShareActionButtons(
    stagedFiles: List<StagedIncomingFile>,
    compact: Boolean,
    onImportToPageViewer: () -> Unit,
    onPrintOriginal: () -> Unit,
    onReShare: () -> Unit
) {
    val primaryBg = MaterialTheme.colorScheme.primary
    val onPrimaryInk = primaryBg.bestContrastingForeground()
    val tonalBg = MaterialTheme.colorScheme.secondaryContainer
    val onTonalInk = tonalBg.bestContrastingForeground()
    val canDirectPrint = stagedFiles.any { it.isPdf || it.isImage }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
    ) {
        Button(
            onClick = onImportToPageViewer,
            colors = ButtonDefaults.buttonColors(
                containerColor = primaryBg,
                contentColor = onPrimaryInk
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("incoming_share_import_btn")
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = tr("Import to Page Viewer"),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (canDirectPrint) {
                FilledTonalButton(
                    onClick = onPrintOriginal,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = tonalBg,
                        contentColor = onTonalInk
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("incoming_share_print_original_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Print,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr("Print Original"),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedButton(
                onClick = onReShare,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("incoming_share_reshare_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr("Share"),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun renderPreviewThumbnail(staged: StagedIncomingFile): Bitmap? {
    return runCatching {
        if (staged.isPdf) {
            ParcelFileDescriptor.open(staged.file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    renderer.openPage(0).use { page ->
                        val maxSide = 480
                        val scale = maxSide.toFloat() / maxOf(page.width, page.height).coerceAtLeast(1)
                        val w = (page.width * scale).toInt().coerceIn(32, maxSide)
                        val h = (page.height * scale).toInt().coerceIn(32, maxSide)
                        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    }
                }
            }
        } else if (staged.isImage) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(staged.file.absolutePath, bounds)
            val maxDim = 480
            var sample = 1
            while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
                sample *= 2
            }
            val decoded = BitmapFactory.decodeFile(
                staged.file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return null
            val rotation = runCatching {
                val exif = android.media.ExifInterface(staged.file.absolutePath)
                when (exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)) {
                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }.getOrDefault(0f)
            if (rotation != 0f) {
                val m = android.graphics.Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
        } else {
            null
        }
    }.getOrNull()
}
