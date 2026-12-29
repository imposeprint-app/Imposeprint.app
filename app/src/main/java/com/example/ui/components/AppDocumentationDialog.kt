package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalIsLiquidLightTone
import com.example.ui.theme.LocalIsLiquidTheme
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.util.InAppUpdaterManager
import com.example.util.tr

enum class DocTab(val label: String, val icon: ImageVector) {
    GUIDE("User Guide", Icons.Default.Book),
    LEGAL_AND_SECURITY("Legal & Security", Icons.Default.Gavel),
    ABOUT("About ${InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY}", Icons.Default.Info)
}

/**
 * Native In-App Documentation, Legal, Security & About Hub.
 * Provides accessible offline manuals, imposition references, AI-development disclosures,
 * disclaimers, independent security inspection guidance, and third-party notices.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppDocumentationDialog(
    initialTab: Int = 0,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current

    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.76f) else MaterialTheme.colorScheme.onSurfaceVariant

    FullScreenStudioDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("app_documentation_dialog")
    ) { dismissAnimated ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = bottomInset)
        ) {
            // Unified Floating Studio Header
            FullScreenStudioTopBar(
                title = tr("Documentation & Legal"),
                subtitle = "ImposePrint ${InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY}",
                navigationIcon = Icons.Default.Close,
                navigationContentDescription = tr("Close"),
                onNavigateBack = dismissAnimated,
                leadingBadgeIcon = selectedTabToIcon(selectedTab),
                leadingBadgeAccent = colorful.cyan,
                navigationTestTag = "app_documentation_close_button"
            )

            // Floating Studio Segmented Pill Bar (replaces legacy flat TabRow)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                StudioGlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.widthIn(max = 680.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DocTab.entries.forEachIndexed { index, tab ->
                            val isSelected = selectedTab == index
                            val pillAccent = when (index) {
                                0 -> colorful.cyan
                                1 -> colorful.emerald
                                else -> colorful.violet
                            }
                            Surface(
                                shape = RoundedCornerShape(15.dp),
                                color = when {
                                    isSelected && isLiquid && !isLightTone -> pillAccent.copy(alpha = 0.30f)
                                    isSelected && isLiquid -> pillAccent.copy(alpha = 0.18f)
                                    isSelected && isPureWhite -> pillAccent.copy(alpha = 0.12f)
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    else -> Color.Transparent
                                },
                                border = if (isSelected) {
                                    BorderStroke(
                                        width = 1.2.dp,
                                        color = if (isLiquid && !isLightTone) pillAccent.copy(alpha = 0.72f) else pillAccent.copy(alpha = 0.55f)
                                    )
                                } else null,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedTab = index
                                    }
                                    .testTag("doc_tab_${tab.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = null,
                                        tint = when {
                                            isSelected && isLiquid && !isLightTone -> Color.White
                                            isSelected -> pillAccent
                                            else -> subColor
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tr(tab.label),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = when {
                                            isSelected && isLiquid && !isLightTone -> Color.White
                                            isSelected && isPureWhite -> pillAccent
                                            isSelected && !isLiquid -> MaterialTheme.colorScheme.onPrimaryContainer
                                            isSelected -> titleColor
                                            else -> subColor
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tab Content Body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    when (selectedTab) {
                        0 -> UserGuideTabContent()
                        1 -> LegalAndSecurityTabContent()
                        2 -> AboutAppTabContent(onOpenLegalAndSecurity = { selectedTab = 1 })
                    }
                }
            }
        }
    }
}

private fun selectedTabToIcon(tab: Int): ImageVector = when (tab) {
    0 -> Icons.Default.Book
    1 -> Icons.Default.Gavel
    else -> Icons.Default.Info
}

@Composable
private fun UserGuideTabContent() {
    val colorful = LocalThemeColorfulPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        DocCard(
            title = "1. Multi-Format Import, Imposition & Print Layouts",
            icon = PageWeaverIcons.FourUpGrid,
            accent = colorful.cyan,
            items = listOf(
                "Documents, Slides & Images" to "Import PDFs, DOCX (.docx/.doc), Slide Decks (.pptx/.ppt), Spreadsheets (.xlsx), ODT/ODP, RTF, HTML, CSV, Markdown, TXT, gallery photos, or ML Kit scans.",
                "Booklets & Zines" to "4-page Saddle-Stitch signatures with creep compensation, plus 8-page Mini-Zine auto-inversion.",
                "N-Up & Custom Grids" to "1-Up through 16-Up presets, Split modes, Cut-Stack, Step & Repeat, and custom N×M matrices (1–8 × 1–8)."
            )
        )

        DocCard(
            title = "2. Page Organiser, Rotation & Crop Studio",
            icon = Icons.Default.Straighten,
            accent = colorful.emerald,
            items = listOf(
                "Batch Page Tools & Rotation" to "Multi-select pages to reorder, rotate accurately in 90° steps, duplicate, or delete safely with full undo support.",
                "High-Res Crop Studio" to "Non-destructive 2× vector cropping synchronized with page rotation, aspect presets, and 1-tap Apply to All."
            )
        )

        DocCard(
            title = "3. Unified Material 3 Expressive & Liquid Glass Studio",
            icon = Icons.Default.Palette,
            accent = colorful.violet,
            items = listOf(
                "One-Tap Home Theme Switcher" to "Switch cleanly between 100% opaque Material 3 Expressive (default) and frosted Liquid Glass bokeh, or customize Full Dark, Full Light, and 9-color themes in Settings.",
                "Modular Workspace & Accessibility" to "Reorganise, resize, minimise, and engage workspace panels, customize bars, scale fonts (0.5×–2.5×), and choose from 10 in-app languages."
            )
        )

        DocCard(
            title = "4. Compact Vector PDF, Multi-Format Export & Hybrid OCR",
            icon = Icons.Default.Code,
            accent = colorful.amber,
            items = listOf(
                "Compact True-Vector PDF & Multi-Format Export" to "Export compact vector PDFs (preserving original fonts & streams without bloated file sizes) or save directly to JPG, PNG, WebP, DOCX, PPTX, and TXT via Quick Save.",
                "Hybrid ML Kit Scanner & Deskew/Binarize OCR" to "Google ML Kit full scanner removes shadows and fingers, while native projection-profile deskewing and Otsu/Bradley binarization sharpen scans before hybrid OCR."
            )
        )

        DocCard(
            title = "5. Built-In Print Station & Wi-Fi Printer Scanner",
            icon = Icons.Default.AutoAwesome,
            accent = colorful.cyan,
            items = listOf(
                "Direct Wi-Fi Print Station" to "Print silently in the background via IPP/IPPS with TLS certificate pinning, live Ink/Toner & Paper Tray telemetry, Busy/Sleep indicators, per-printer Draft/Normal/Best DPI, remote Cancel-Job in Print Queue, and per-draft saved print settings.",
                "Touch-Drag Print-Only Crop & Layout" to "Drag corners, edges, or the crop frame to trim and adjust layout strictly for printed output without modifying your main editor pages.",
                "Wi-Fi Printer Scanner (eSCL)" to "Choose between Phone Camera and Wi-Fi Printer Scanner in the editor to scan Flatbed or ADF pages with automatic deskewing and scanner-lid shadow cleanup."
            )
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegalAndSecurityTabContent() {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. AI-Generated Software Disclosure
        StudioGlassCard(
            cornerRadius = 24.dp,
            accentBorder = colorful.amber
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorful.amber.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.14f),
                        border = BorderStroke(1.dp, colorful.amber.copy(alpha = 0.50f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (isLiquid && !isLightTone) Color.White else colorful.amber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = tr("AI-Generated Software Disclosure"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor
                    )
                }
                Text(
                    text = tr("This application was created using AI-generated code and implementations. Its development was guided entirely through human-provided prompts, instructions and feature requirements. The project initiator did not manually write the application's code."),
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    lineHeight = 18.sp
                )
                Text(
                    text = tr("AI-generated software can contain errors, vulnerabilities, unexpected behaviour and compatibility issues. Although the application may undergo testing and improvements, its correctness and security cannot be guaranteed."),
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    lineHeight = 18.sp
                )
            }
        }

        // 2. Ownership & Development Roles
        DocCard(
            title = "Ownership & Development Roles",
            icon = Icons.Default.Info,
            accent = colorful.violet,
            items = listOf(
                "Project Initiator" to "Provided prompts, instructions, requirements and feature ideas; defined desired functionality and design direction; and guided the AI through development and improvements. Did not manually program or write the code.",
                "Development Tool" to "Google AI Studio and the AI models used to generate the application's code and implementations based on those instructions.",
                "Third-Party Contributors" to "Authors and maintainers of external libraries, SDKs and dependencies integrated into this application.",
                "Applicable Ownership & Terms" to "Ownership of Google's AI models, AI-generated code or third-party components is not automatically attributed to the project initiator and remains governed by applicable terms."
            )
        )

        // 3. Disclaimer
        DocCard(
            title = "Disclaimer",
            icon = Icons.Default.Gavel,
            accent = colorful.amber,
            items = listOf(
                "No Guarantee Across Environments" to "The project initiator does not guarantee that the application will work flawlessly on every device, operating system, document or printer.",
                "Limitation of Responsibility" to "To the fullest extent permitted by applicable law, the project initiator disclaims responsibility for damage or loss arising from application use, including: mobile phones, tablets and other devices; documents, PDFs, images and other files; printers and connected equipment; data loss, document corruption and printing errors; software incompatibilities and unexpected application behaviour.",
                "Document Backups" to "Users should maintain backups of important documents.",
                "Statutory Rights" to "Nothing in this disclaimer excludes liability that cannot legally be excluded."
            )
        )

        // 4. Independent Security Inspection
        StudioGlassCard(
            cornerRadius = 24.dp,
            accentBorder = colorful.emerald
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorful.emerald.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.14f),
                        border = BorderStroke(1.dp, colorful.emerald.copy(alpha = 0.50f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Security,
                                contentDescription = null,
                                tint = if (isLiquid && !isLightTone) Color.White else colorful.emerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = tr("Independent Security Inspection"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor
                    )
                }
                Text(
                    text = tr("Users are explicitly welcome to scan the APK using antivirus software, submit it to reputable malware-analysis services, inspect the available GitHub source code, examine application permissions and dependencies, and conduct independent security reviews."),
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    lineHeight = 18.sp
                )
                Text(
                    text = tr("If anything suspicious, potentially malicious or unexpected is discovered, users are encouraged to report it directly to the project initiator through the official GitHub repository so all legitimate reports can be investigated."),
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    lineHeight = 18.sp
                )
                Text(
                    text = "GitHub: ${com.example.util.GitHubRepositoryConfig.HTML_URL}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = if (isLiquid && !isLightTone) Color.White else colorful.emerald
                )
            }
        }

        // 5. Third-Party Licenses & Acknowledgements
        Text(
            text = tr("Third-Party Libraries & Acknowledgements"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (isLiquid && !isLightTone) Color.White else colorful.cyan,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )
        Text(
            text = tr("External libraries listed below remain owned and licensed by their respective maintainers under their own upstream terms."),
            style = MaterialTheme.typography.bodySmall,
            color = subColor,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        listOf(
            Triple(
                "Android Jetpack & Compose",
                "Google LLC / The Android Open Source Project",
                "Upstream Apache License 2.0 • Core KTX, Lifecycle, Activity, Navigation & Material 3 UI"
            ),
            Triple(
                "Kotlin & Jetpack Compose Compiler",
                "JetBrains s.r.o. & Kotlin Foundation",
                "Upstream Apache License 2.0 • Language runtime, stdlib & Compose compiler"
            ),
            Triple(
                "Coil Compose (3.4.0)",
                "Coil Contributors",
                "Upstream Apache License 2.0 • Asynchronous image decoding and caching"
            ),
            Triple(
                "Haze (1.7.2)",
                "Chris Banes & Haze Contributors",
                "Upstream Apache License 2.0 • Live backdrop blur effects"
            ),
            Triple(
                "PDFBox-Android (2.0.27.0)",
                "Tom Roush & Apache Software Foundation",
                "Upstream Apache License 2.0 • Vector PDF parsing & imposition writing"
            ),
            Triple(
                "Google ML Kit Text Recognition (16.0.1)",
                "Google LLC",
                "Upstream Apache License 2.0 • Offline optical character recognition"
            ),
            Triple(
                "Google ML Kit Document Scanner (16.0.0)",
                "Google LLC",
                "Google APIs / Android SDK Terms • Camera document scan & perspective cleanup"
            )
        ).forEach { (libName, copyright, licenseNote) ->
            StudioGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = libName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor
                    )
                    Text(
                        text = copyright,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLiquid && !isLightTone) colorful.cyan else colorful.primary
                    )
                    Text(
                        text = tr(licenseNote),
                        fontSize = 11.5.sp,
                        color = subColor,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun AboutAppTabContent(
    onOpenLegalAndSecurity: () -> Unit = {}
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val colorful = LocalThemeColorfulPalette.current
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StudioGlassCard(cornerRadius = 24.dp, accentBorder = colorful.cyan) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr("ImposePrint"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor
                )
                Text(
                    text = "${tr("Version")} ${InAppUpdaterManager.CURRENT_APP_VERSION}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorful.cyan
                )
                Text(
                    text = tr("On-device multi-format document imposition, booklet assembly, Print Station, and ML Kit document scanning."),
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    lineHeight = 19.sp
                )
            }
        }

        // Authorship & AI Development Origin
        StudioGlassCard(
            cornerRadius = 24.dp,
            accentBorder = colorful.violet
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colorful.violet.copy(alpha = if (isLiquid && !isLightTone) 0.28f else 0.16f),
                    border = BorderStroke(1.dp, colorful.violet.copy(alpha = 0.55f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isLiquid && !isLightTone) Color.White else colorful.violet,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("Created Through AI Using Google AI Studio"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor
                    )
                    Text(
                        text = tr("This application was created using AI-generated code and implementations. Its development was guided entirely through human-provided prompts, instructions and feature requirements. The project initiator did not manually write the application's code."),
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = tr("AI-generated software can contain errors, vulnerabilities, unexpected behaviour and compatibility issues. Although the application may undergo testing and improvements, its correctness and security cannot be guaranteed."),
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = tr("Roles: Project Initiator (prompts, requirements & design direction) • Development Tool (Google AI Studio & AI models) • Third-Party Contributors (external libraries under their respective terms)."),
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Security & Disclaimer Quick Link Card
        StudioGlassCard(
            cornerRadius = 22.dp,
            accentBorder = colorful.emerald,
            modifier = Modifier
                .fillMaxWidth()
                .clip(dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape(22.dp))
                .clickable(onClick = onOpenLegalAndSecurity)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorful.emerald.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.14f),
                    border = BorderStroke(1.dp, colorful.emerald.copy(alpha = 0.50f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = if (isLiquid && !isLightTone) Color.White else colorful.emerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = tr("Legal, Disclaimer & Independent Security Inspection"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor
                    )
                    Text(
                        text = tr("Read full ownership terms, warranty disclaimer, third-party library notices, and APK/GitHub security inspection guidance."),
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        DocCard(
            title = "What's in ${InAppUpdaterManager.CURRENT_APP_VERSION_DISPLAY}",
            icon = Icons.Default.VerifiedUser,
            accent = colorful.emerald,
            items = listOf(
                "v0.97.2-beta Blur Corners, Speed & Hardening" to "Added smooth rounded corner clipping on back/return transitions in Blur mode, sped up springs and navigation animations, replaced raw stack traces with debug-only AppLogger, migrated remaining thread pools to coroutines, tightened share MIME filters, and modularized large UI helper files.",
                "v0.97.1-preview Landscape & Customizer Fixes" to "Fixed blank Main Editor landscape canvas & status bar overlap, compacted PDF Reader & OCR landscape header, added side-by-side Print Crop landscape layout, fixed truncated Settings sidebar categories, and updated the Home Bars customizer to Home Screen only with the new capsule style.",
                "v0.96 Rendering & Memory Optimizations" to "Cached tonal palette ColorSchemes and catalog lookups, hoisted PDF/print Paint & RectF allocations out of per-page loops, pre-allocated unit RadialGradient shaders & batched grid paths in Background Infographics, and replaced pixel-by-pixel ink sampling with row-buffered reads.",
                "Print Queue & Touch Target Fixes" to "Wrapped Print Queue action pills with FlowRow so Share and Delete stay unclipped on compact phones, eliminated duplicate Queue error banners, fixed singular '1 job in history' grammar, and enforced 48dp minimum touch targets across studio controls.",
                "Lifecycle & State Preservation" to "Replaced ad-hoc background executors with lifecycle-bound IO coroutines, preserved active Print Station routes, Editor sheets, and Home filters across rotation via rememberSaveable, and cleaned up orphaned temporary print PDFs.",
                "Transparent Authorship, Disclaimer & Security Info" to "Updated About, Legal & Security, and GitHub documentation to clearly disclose AI-generated development via Google AI Studio, ownership roles, warranty disclaimers, independent security inspection, and third-party notices."
            )
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun DocCard(
    title: String,
    icon: ImageVector,
    accent: Color = LocalThemeColorfulPalette.current.cyan,
    items: List<Pair<String, String>>
) {
    val isLiquid = LocalIsLiquidTheme.current
    val isLightTone = LocalIsLiquidLightTone.current
    val titleColor = if (isLiquid && !isLightTone) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isLiquid && !isLightTone) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    StudioGlassCard(cornerRadius = 22.dp) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = if (isLiquid && !isLightTone) 0.24f else 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isLiquid && !isLightTone) Color.White else accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = tr(title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor
                )
            }
            items.forEach { (heading, detail) ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "• ${tr(heading)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Text(
                        text = tr(detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }
        }
    }
}
