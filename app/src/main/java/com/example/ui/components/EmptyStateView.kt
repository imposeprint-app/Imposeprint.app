package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ExpressiveStaggeredReveal
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.liquidMagneticMotion
import com.example.ui.theme.rememberIsReducedMotionEnabled
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedOutlinedButtonBorder
import com.example.ui.theme.themedOutlinedButtonColors

/**
 * EmptyStateView replaces the congested multi-control sheet layout when no
 * pages have been imported yet, offering a clean, welcoming graphic, clear
 * onboarding benefits, and prominent "Import Document" action.
 */
@Composable
fun EmptyStateView(
    onImportDocument: () -> Unit,
    onLoadSample: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(if (isLiquid) Color.Transparent else MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Welcoming Graphic: Editorial layered imposition studio illustration
            ExpressiveStaggeredReveal(delayMillis = 20, initialOffsetYDp = 20f) {
                EmptyStudioImpositionArtwork(
                    modifier = Modifier
                        .size(width = 248.dp, height = 186.dp)
                        .padding(bottom = 12.dp)
                )
            }

            // Welcoming Title & Subtitle
            ExpressiveStaggeredReveal(delayMillis = 70, initialOffsetYDp = 16f) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = com.example.util.tr("Professional Document Imposition"),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = com.example.util.tr("Effortlessly compose PDFs and images into professional N-up print sheets, booklets, and folded signatures with interactive cropping and margin controls."),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            val colorful = LocalThemeColorfulPalette.current

            // Primary & Secondary CTAs with tactile magnetic spring press
            ExpressiveStaggeredReveal(delayMillis = 120, initialOffsetYDp = 16f) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(
                        onClick = onImportDocument,
                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(24.dp),
                        colors = themedButtonColors(colorful.primary),
                        border = themedButtonBorder(colorful.primary),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp, pressedElevation = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .heightIn(min = 52.dp)
                            .liquidMagneticMotion()
                            .testTag("import_document_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = com.example.util.tr("Import Document"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onLoadSample,
                        shape = dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(24.dp),
                        colors = themedOutlinedButtonColors(colorful.secondary),
                        border = themedOutlinedButtonBorder(colorful.secondary),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .heightIn(min = 48.dp)
                            .liquidMagneticMotion()
                            .testTag("load_sample_button")
                    ) {
                        Icon(
                            imageVector = PageWeaverIcons.SamplePublication,
                            contentDescription = null,
                            tint = if (isLiquid && !isLightTone) Color.White else colorful.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = com.example.util.tr("Explore with Sample Booklet"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isLiquid && !isLightTone) Color.White else colorful.secondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Feature Highlights Pills
            ExpressiveStaggeredReveal(delayMillis = 170, initialOffsetYDp = 12f) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    FeaturePill(icon = PageWeaverIcons.BookletFold, label = "Booklets", tint = colorful.cyan)
                    FeaturePill(icon = PageWeaverIcons.FourUpGrid, label = "2-Up / 4-Up", tint = colorful.emerald)
                    FeaturePill(icon = PageWeaverIcons.BleedCropMarks, label = "Crop & Rotate", tint = colorful.amber)
                    FeaturePill(icon = Icons.Default.Print, label = "PDF Export", tint = colorful.violet)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}



@Composable
private fun FeaturePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = false)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isLiquid) {
            Color.White.copy(alpha = if (isLightTone) 0.56f else 0.16f)
        } else {
            themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
        },
        border = if (isLiquid) {
            BorderStroke(1.dp, specularRim)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        },
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isLiquid && !isLightTone) Color.White else tint,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = com.example.util.tr(label),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
