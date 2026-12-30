package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Commit
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalIsLightCanvasTone
import com.example.ui.theme.LocalIsPureWhiteTheme
import com.example.ui.theme.LocalThemeColorfulPalette
import com.example.ui.theme.rememberUnifiedSpecularRim
import com.example.ui.theme.themedButtonBorder
import com.example.ui.theme.themedButtonColors
import com.example.ui.theme.themedCardContainerColor
import com.example.ui.theme.themedDialogContainerColor
import com.example.util.tr

data class ReleaseCommit(
    val hash: String,
    val scope: String,
    val message: String
)

data class ReleaseFeature(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val isNew: Boolean = true
)

data class VersionReleaseInfo(
    val versionTag: String,
    val releaseTitle: String,
    val badge: String,
    val summary: String,
    val commits: List<ReleaseCommit>,
    val features: List<ReleaseFeature>
)

val RELEASE_HISTORY = listOf(
    VersionReleaseInfo(
        versionTag = "v0.98",
        releaseTitle = "ImposePrint v0.98 Stable",
        badge = "STABLE • v0.98",
        summary = "Stable v0.98 release completing the studio cleanup, FileProvider path and localization alignment, full runCatching/catch AppLogger instrumentation, zero Kotlin compiler warnings, 48dp touch-target accessibility fixes, modularized editor/print/ViewModel files, and theme-token chrome polish",
        commits = listOf(
            ReleaseCommit(
                hash = "c980d40",
                scope = "release",
                message = "chore(release): promote to v0.98 stable (versionCode 21) and refresh release notes, docs & updater tests"
            ),
            ReleaseCommit(
                hash = "c980c30",
                scope = "quality",
                message = "fix(audit): resolve all 19 Kotlin compiler warnings, remove 14 duplicate imports, enforce 48dp touch targets, and exclude ImposePrint/ from backups"
            ),
            ReleaseCommit(
                hash = "c980b20",
                scope = "cleanup",
                message = "refactor(ui): remove leftover legacy theme names and unused Color constants, replace 42 chrome hex literals with theme tokens, and split oversized ViewModel/Editor/Print files"
            ),
            ReleaseCommit(
                hash = "c980a10",
                scope = "hardening",
                message = "fix(storage): align FileProvider scanned_pages and ImposePrint paths, update translated Google ML Kit strings, and log all silent runCatching/catch blocks via AppLogger"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Zero Warnings & Full Audit Pass",
                description = "Eliminated all Kotlin compiler warnings (deprecated APIs, AutoMirrored icons, redundant checks, and unreachable branches), removed duplicate imports, and enforced 48dp touch targets on remaining crop and scanner controls.",
                icon = Icons.Default.AutoAwesome,
                isNew = true
            ),
            ReleaseFeature(
                title = "Modular Architecture & Theme Tokens",
                description = "Split PageWeaverViewModel, PdfEditorScreen, and PrintStationDialog below 2,500 lines, removed leftover legacy theme identifiers and dead Color constants, and moved generic UI chrome colors to Material 3 theme tokens.",
                icon = Icons.Default.Layers,
                isNew = true
            ),
            ReleaseFeature(
                title = "Storage, Logging & Backup Hardening",
                description = "Aligned FileProvider paths for scanned pages and internal export fallbacks, excluded ImposePrint/ from Auto Backup, aligned translated Google ML Kit labels, and logged every previously silent runCatching/catch path through AppLogger.",
                icon = Icons.Default.Tune,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.97.2-beta",
        releaseTitle = "ImposePrint v0.97.2 Beta",
        badge = "BETA • v0.97.2",
        summary = "Smooth rounded corners on back/return transitions in Blur mode, faster and snappier animations across navigation and controls, debug-gated structured logging, coroutine migration for remaining thread pools, tightened multi-file share filters, and modularized UI components",
        commits = listOf(
            ReleaseCommit(
                hash = "c972d40",
                scope = "release",
                message = "chore(release): promote to v0.97.2-beta (versionCode 20) and refresh release notes, docs & updater tests"
            ),
            ReleaseCommit(
                hash = "c972c30",
                scope = "motion",
                message = "feat(motion): round and clip corners smoothly during back/return transitions in Blur mode and speed up springs, navigation, and control animations"
            ),
            ReleaseCommit(
                hash = "c972b20",
                scope = "concurrency",
                message = "refactor(runtime): migrate remaining manual thread pools to coroutines and replace raw stack traces with debug-gated AppLogger"
            ),
            ReleaseCommit(
                hash = "c972a10",
                scope = "cleanup",
                message = "refactor(ui): tighten multi-file share MIME filters and split oversized UI files into focused companion modules"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Smooth Rounded Blur-Mode Back Corners",
                description = "Eliminated sharp rectangular edges when backing out or returning to previous screens with Blur enabled, matching the rounded geometry of blur-off mode.",
                icon = Icons.Default.Layers,
                isNew = true
            ),
            ReleaseFeature(
                title = "Faster, Snappier Animations",
                description = "Tuned spring stiffness and transition durations across navigation, dialogs, settings, and interactive controls for noticeably quicker response while honoring reduced-motion settings.",
                icon = Icons.Default.AutoAwesome,
                isNew = true
            ),
            ReleaseFeature(
                title = "Under-the-Hood Hardening & Modularity",
                description = "Moved remaining print and strip-rendering worker pools to coroutines, replaced raw stack traces with debug-only logging, tightened share intent filters, and split large UI helper files.",
                icon = Icons.Default.Tune,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.97.1-preview",
        releaseTitle = "ImposePrint v0.97.1 Release Preview",
        badge = "PREVIEW • v0.97.1",
        summary = "Major landscape layout overhaul across Main Editor, PDF Reader & OCR, Studio Settings, and Print Crop Studio; retired legacy workspace tab from the Home Bars modal while keeping the customizable on-canvas editor mode; restyled Home Bars customizer to match the new capsule aesthetic",
        commits = listOf(
            ReleaseCommit(
                hash = "c971d40",
                scope = "release",
                message = "chore(release): promote to v0.97.1-preview (versionCode 19) and refresh release notes, docs & updater tests"
            ),
            ReleaseCommit(
                hash = "c971c30",
                scope = "home-bars",
                message = "refactor(bars): keep legacy bar customizer for Home Screen only with updated capsule style & wrapping preset chips; route Main Editor bar editing directly to the on-canvas customizer"
            ),
            ReleaseCommit(
                hash = "c971b20",
                scope = "landscape",
                message = "fix(landscape): switch Print Crop Studio to side-by-side split pane, compact PDF Reader & OCR header/cards, and size Settings sidebar grid by pane width"
            ),
            ReleaseCommit(
                hash = "c971a10",
                scope = "editor",
                message = "fix(editor): prevent PAGES_STRIP from crushing the landscape sheet canvas & inspector to 0dp, add statusBar insets for on-canvas edit controls, and widen Read & OCR switcher pill"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Fixed Landscape Main Editor Canvas & Edit Controls",
                description = "Resolved the blank canvas issue in landscape mode, kept the Top Bar drag pill and delete badge safely below the status bar, and widened the Impose / Read & OCR switcher pill.",
                icon = Icons.Default.Layers,
                isNew = true
            ),
            ReleaseFeature(
                title = "Landscape PDF Reader, Settings & Print Crop",
                description = "Unified the PDF Reader & OCR landscape header into a compact single row, switched Print Crop & Layout to a side-by-side preview pane, and fixed truncated Settings sidebar categories.",
                icon = Icons.Default.GridOn,
                isNew = true
            ),
            ReleaseFeature(
                title = "Home-Only Capsule Bar Customizer",
                description = "Removed Main Workspace from the legacy bar customizer dialog so the Main Editor uses only the more customizable on-canvas arrange mode, and restyled Home Bars to match with unclipped wrapping presets.",
                icon = Icons.Default.Tune,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.96",
        releaseTitle = "ImposePrint v0.96",
        badge = "MAINTENANCE & PERF • v0.96",
        summary = "Comprehensive v0.96 code cleanup, rendering/PDF/theme performance optimizations, Print Queue layout & grammar fixes, lifecycle-safe coroutines, state restoration across rotation, and 48dp accessibility touch-target compliance",
        commits = listOf(
            ReleaseCommit(
                hash = "c960e50",
                scope = "docs",
                message = "docs(legal): add transparent AI-generated software disclosure, ownership roles, disclaimer, SECURITY.md & third-party notices across GitHub & in-app Legal/About screens"
            ),
            ReleaseCommit(
                hash = "c960d40",
                scope = "release",
                message = "chore(release): promote to v0.96 (versionCode 18), refresh docs, tests, changelog & GitHub release workflows"
            ),
            ReleaseCommit(
                hash = "c960c30",
                scope = "print",
                message = "fix(print-queue): wrap action pills with FlowRow to prevent clipping, deduplicate failed job error banner, and fix singular '1 job in history' grammar"
            ),
            ReleaseCommit(
                hash = "c960b20",
                scope = "perf",
                message = "perf(render): cache StudioTheme lookups & ColorSchemes, reuse RadialGradient shaders & grid Paths, hoist PDF Paint allocations, use row-buffered ink sampling, and consolidate single-open PDF inspection"
            ),
            ReleaseCommit(
                hash = "c960a10",
                scope = "cleanup",
                message = "refactor(lifecycle): replace manual Executors with lifecycleScope, preserve UI state with rememberSaveable, clean temporary print PDFs on failure, and enforce 48dp minimum touch targets"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Transparent AI Disclosure, Disclaimer & Security Info",
                description = "Updated About and Legal & Security screens plus README.md, DISCLAIMER.md, SECURITY.md, and Third-Party Notices to disclose AI generation via Google AI Studio, disclaimers, and independent security inspection.",
                icon = Icons.Default.Security,
                isNew = true
            ),
            ReleaseFeature(
                title = "Rendering, Theme & PDF Performance Optimization",
                description = "O(1) theme lookup & cached ColorSchemes, @Immutable palette configs, pre-allocated RadialGradient shaders & batched grid Paths, hoisted PDF/print Paint objects, row-buffered ink coverage reads, and single-open PDF header inspection.",
                icon = Icons.Default.Speed,
                isNew = true
            ),
            ReleaseFeature(
                title = "Print Queue Layout, Banner & Grammar Fixes",
                description = "Wrapped Print Queue action pills cleanly with FlowRow so Share and Delete stay accessible on narrow screens, suppressed duplicate queue error banners, and fixed '1 job in history' singular formatting.",
                icon = Icons.Default.Tune,
                isNew = true
            ),
            ReleaseFeature(
                title = "Code Cleanup, Rotation State & 48dp Accessibility",
                description = "Removed dead helpers and ad-hoc Executors in favor of lifecycle-aware coroutines, added rememberSaveable state preservation across rotations, fixed EXIF transpose/transverse matrix handling, and enforced 48dp touch targets.",
                icon = Icons.Default.CheckCircle,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.95",
        releaseTitle = "ImposePrint v0.95",
        badge = "PRINT STATION • v0.95",
        summary = "Built-In Floating Glass Print Station with direct background IPP/IPPS printing & TLS certificate pinning, live Ink/Toner & Paper Tray telemetry + Busy/Sleep indicators, Touch-Drag Print-Only Crop & Layout Studio, Wi-Fi Printer Scanner (eSCL) with Auto-Deskew & Margin Cleanup, performance speedups, and bouncy spring animations",
        commits = listOf(
            ReleaseCommit(
                hash = "c950f60",
                scope = "release",
                message = "chore(release): promote to v0.95 (versionCode 17) and refresh in-app guides, changelog, README & GitHub release workflows"
            ),
            ReleaseCommit(
                hash = "c950e50",
                scope = "perf",
                message = "perf(motion): offload discovery, sheet recomposition & thumbnails off the main thread, debounce crop auto-save, parallelize eSCL port probes, and calibrate bouncy spring animations"
            ),
            ReleaseCommit(
                hash = "c950d40",
                scope = "telemetry",
                message = "feat(print): add live IPP Ink & Toner level meters, Paper Tray status chips, Busy/Sleep/Attention indicators, and Touch-Drag Print-Only Crop Frame"
            ),
            ReleaseCommit(
                hash = "c950c30",
                scope = "scanner",
                message = "feat(scanner): build Wi-Fi Printer Scanner (eSCL) with Phone Camera vs. Printer Scanner chooser, Flatbed/ADF, Draft/Normal/Best DPI, Auto-Deskew & Margin Cleanup, and cancel confirmation"
            ),
            ReleaseCommit(
                hash = "c950b20",
                scope = "security",
                message = "feat(print): add per-printer capability scanning, Draft/Normal/Best DPI mapping, brand-specific printer error catalog, remote Cancel-Job in Print Queue, and TOFU TLS certificate pinning"
            ),
            ReleaseCommit(
                hash = "c950a10",
                scope = "print",
                message = "feat(print): launch Floating Glass in-app Print Station with direct background IPP/IPPS dispatch, installed Android print plugin handoff, and per-draft saved print settings"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Built-In Print Station & Live Telemetry",
                description = "Print directly in the background over secure IPP/IPPS with TLS pinning or hand off to installed print plugins. Automatically scans each printer's duplex, color, Draft/Normal/Best DPI, live Ink/Toner levels, Paper Trays, Busy/Sleep status, and brand-specific error codes — saving print settings individually per draft.",
                icon = Icons.Default.AutoAwesome,
                isNew = true
            ),
            ReleaseFeature(
                title = "Touch-Drag Print-Only Crop & Layout Studio",
                description = "Drag corners, edges, or the entire crop frame directly on a live page preview with rule-of-thirds guides, layout overrides, and accidental-close recovery — scoped strictly to print output without altering your main editor draft.",
                icon = Icons.Default.Tune,
                isNew = true
            ),
            ReleaseFeature(
                title = "Wi-Fi Printer Scanner (eSCL) + Auto-Clean",
                description = "Choose between Phone Camera (ML Kit AI) and Wi-Fi Printer Scanner right from the editor. Scan from Flatbed or ADF in Draft/Normal/Best quality with automatic deskewing, lid-shadow margin cleanup, and cancel confirmation.",
                icon = Icons.Default.Layers,
                isNew = true
            ),
            ReleaseFeature(
                title = "Faster Startup, Smooth Dragging & Bouncy Springs",
                description = "Moved printer/scanner discovery, sheet recomposition, and thumbnail decoding off the main thread, parallelized scanner probing, fixed sheet-exclusion state resets, and calibrated lively bouncy spring physics respecting Reduce Animations.",
                icon = Icons.Default.Speed,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.90 pre-release",
        releaseTitle = "ImposePrint v0.90 pre-release",
        badge = "PRE-RELEASE • v0.90",
        summary = "Multi-format Office, Slide, Text & Image import/export (PDF, JPG, PNG, WebP, DOCX, PPTX, TXT), True-Vector Compact PDF Writer eliminating inflated file sizes, Page Rotation & Crop Accuracy Fixes, Unified Material 3 Expressive & Liquid Glass Studio (Legacy Classic UI Removed), Custom Adaptive Brand Icon & Imposition Icons Kit, and Pre-Release Updater Hardening",
        commits = listOf(
            ReleaseCommit(
                hash = "c900f60",
                scope = "release",
                message = "chore(release): promote to v0.90 pre-release (versionCode 16), add pre-release semver comparator, fix backup XML/locale/RTL issues, refresh docs & GitHub release workflow"
            ),
            ReleaseCommit(
                hash = "c900e50",
                scope = "brand",
                message = "feat(icons): craft custom adaptive ImposePrint launcher icon, 24dp imposition icon kit, and editorial prepress hero & empty-state illustrations"
            ),
            ReleaseCommit(
                hash = "c900d40",
                scope = "ui",
                message = "refactor(ui): remove legacy Classic UI and Experimental Labs toggles to unify the app on Material 3 Expressive & optional Liquid Glass"
            ),
            ReleaseCommit(
                hash = "c900c30",
                scope = "pdf",
                message = "perf(pdf): introduce true-vector VectorPdfWriter using PDFBox Form XObjects & native DCTDecode JPEG streams to eliminate inflated exported PDF sizes"
            ),
            ReleaseCommit(
                hash = "c900b20",
                scope = "formats",
                message = "feat(formats): add multi-format import (.docx, .doc, .pptx, .ppt, .xlsx, .odt, .odp, .rtf, .html, .csv, .md, .txt) and multi-format export (PDF, JPG, PNG, WebP, DOCX, PPTX, TXT) with scoped Quick Save"
            ),
            ReleaseCommit(
                hash = "c900a10",
                scope = "rotation",
                message = "fix(rotation): synchronize page rotation normalization across sheet previews, Crop Studio, thumbnails, and vector/raster export pipelines"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Multi-Format Document Import & Export Studio",
                description = "Import DOCX (.docx/.doc), Slide Decks (.pptx/.ppt), Spreadsheets (.xlsx), OpenDocument, RTF, HTML, CSV, Markdown, TXT, PDFs & images — and export imposed sheets to PDF, JPG, PNG, WebP, DOCX, PPTX, or TXT with zero-permission Quick Save.",
                icon = PageWeaverIcons.SamplePublication,
                isNew = true
            ),
            ReleaseFeature(
                title = "True-Vector Compact PDF Engine",
                description = "PDFBox Form XObject vector imposition preserves original fonts, crisp vector paths, and shared streams so exported PDFs stay compact instead of ballooning in file size.",
                icon = Icons.Default.Speed,
                isNew = true
            ),
            ReleaseFeature(
                title = "Unified ImposePrint Icon Kit & Brand Identity",
                description = "Custom adaptive launcher icon paired with a bespoke 24dp imposition icon suite (1-Up through 16-Up, Booklet, Mini-Zine, Cut-Stack, Step & Repeat, Poster Split) and editorial prepress artwork.",
                icon = PageWeaverIcons.FourUpGrid,
                isNew = true
            ),
            ReleaseFeature(
                title = "Rotation Fixes, Streamlined UI & Stability Audit",
                description = "Fixed page rotation matrix consistency across preview/crop/export, removed legacy Classic UI chrome, added pre-release updater semver support, and resolved Android backup XML & locale formatting bugs.",
                icon = Icons.Default.CheckCircle,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.10.3",
        releaseTitle = "ImposePrint v0.10.3",
        badge = "EXPRESSIVE MODULAR • v0.10.3",
        summary = "Full Modular Main Workspace (Reorganise, Rearrange, Resize, Minimise & Engage every module + Layout Studio Presets), Material 3 Expressive Animated Touch Shape-Morphing across Star/Circle/Square/Pentagon/Hexagon/Diamond/Clover/Rectangle polygons, Android Predictive Back Gestures, and First-Boot Tour Update Guard",
        commits = listOf(
            ReleaseCommit(
                hash = "c103d40",
                scope = "release",
                message = "chore(release): tag v0.10.3 (versionCode 15) with modular workspace unit tests, polygon morph tests, refreshed docs, and GitHub release workflow"
            ),
            ReleaseCommit(
                hash = "c103c30",
                scope = "workspace",
                message = "feat(workspace): add live modular Reorganise, Rearrange, Resize (S/M/L + Canvas Weight + Landscape Inspector Swap), Minimise Restore Tray, Engage Spotlight, and Workspace Layout Studio"
            ),
            ReleaseCommit(
                hash = "c103b20",
                scope = "expressive",
                message = "feat(ui): build Material 3 Expressive polar rounded-polygon touch shape-morphing engine (Star, Circle, Square, Pentagon, Hexagon, Diamond, Clover, Starburst, Rectangle) across all workspace & studio buttons"
            ),
            ReleaseCommit(
                hash = "c103a10",
                scope = "navigation",
                message = "feat(gestures): add full Android Predictive Back seekable gesture support and harden first-boot interactive guides never to re-run across app updates"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Reorganise, Resize, Minimise & Engage Everything",
                description = "Tap the Arrange button in the Main Workspace (or long-press for Workspace Layout Studio) to move panels up/down, resize S/M/L density & canvas proportions, minimise into restore pills, or Engage any module to spotlight it.",
                icon = Icons.Default.GridOn,
                isNew = true
            ),
            ReleaseFeature(
                title = "Material 3 Expressive Touch Shape-Morphing",
                description = "Every interactive workspace button, chip, and studio action springs and morphs smoothly across rounded-corner Star, Circle, Square, Pentagon, Hexagon, Diamond, Clover, Starburst & Rectangle polygons on touch.",
                icon = Icons.Default.AutoAwesome,
                isNew = true
            ),
            ReleaseFeature(
                title = "Android Predictive Back & First-Boot Guard",
                description = "Smooth seekable Predictive Back gestures across every screen and dialog, plus hardened triple-backed first-boot flags so tutorials never re-trigger on launch or app updates.",
                icon = Icons.Default.CheckCircle,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.10.2",
        releaseTitle = "ImposePrint v0.10.2",
        badge = "QOL UPDATE • v0.10.2",
        summary = "First-Boot Interactive Guide & Tutorial Studio, Replay Tutorial Option in About, and Long-Press Print Quick Filter Popup (Only Odd, Only Even & Custom Page Sequences like 1, 2, 5, 7, 10)",
        commits = listOf(
            ReleaseCommit(
                hash = "c102d40",
                scope = "release",
                message = "chore(release): tag v0.10.2 (versionCode 14) with refreshed changelog, documentation, unit tests, and GitHub release workflow"
            ),
            ReleaseCommit(
                hash = "c102c31",
                scope = "print",
                message = "feat(print): add long-press Quick Print Filter popup across all Editor Print buttons supporting Only Odd, Only Even, and custom sequences (e.g. 1, 2, 5, 7, 10 or ranges)"
            ),
            ReleaseCommit(
                hash = "c102b20",
                scope = "about",
                message = "feat(about): add Replay Interactive Tutorial card inside Studio Settings -> About & Updates with search support"
            ),
            ReleaseCommit(
                hash = "c102a10",
                scope = "onboarding",
                message = "feat(onboarding): add 5-step interactive full-screen guide & tutorial running strictly once on first boot with live imposition & margin playgrounds"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "First-Boot Interactive Guide & Tutorial",
                description = "A 5-step interactive walkthrough with live imposition switching, a margin & bleed slider, and a long-press Print sandbox that launches strictly once on first boot.",
                icon = Icons.Default.AutoAwesome,
                isNew = true
            ),
            ReleaseFeature(
                title = "Replay Tutorial Anytime in About",
                description = "Added a dedicated Interactive Guide & Tutorial card inside Studio Settings → About & Updates so you can revisit the walkthrough whenever needed.",
                icon = Icons.Default.Book,
                isNew = true
            ),
            ReleaseFeature(
                title = "Long-Press Print Quick Filter (Odd, Even & Custom Sequence)",
                description = "Press and hold any Print button in the Editor to pop up Quick Print Filter: print Only Odd sheets, Only Even sheets, or any custom sequence such as 1, 2, 5, 7, 10 or 1-3, 6.",
                icon = Icons.Default.Tune,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.10 fix 1",
        releaseTitle = "ImposePrint v0.10 fix 1",
        badge = "FIX 1 • v0.10",
        summary = "2-Up Side-by-Side Quick Tile, Clickable Bottom Live Schematic Preview & Sheet Pill, Comprehensive Live Visual Previews Across Rule Studios & Settings, M3 Expressive Grouped Settings Hub with Search, and Fix-Aware Updater Versioning",
        commits = listOf(
            ReleaseCommit(
                hash = "c10x412",
                scope = "release",
                message = "chore(release): bump release version to v0.10 fix 1 (versionCode 13), add fix-revision comparison to InAppUpdaterManager, and refresh release notes & CI workflows"
            ),
            ReleaseCommit(
                hash = "c10x308",
                scope = "settings",
                message = "feat(settings): redesign Studio Settings into a Material 3 Expressive segmented grouped hub with live schematic hero card, instant search, and strict Liquid Glass vs. M3 separation"
            ),
            ReleaseCommit(
                hash = "c10x204",
                scope = "preview",
                message = "feat(preview): add live visual schematic previews across Margins, Spacing, Bleed, Paper, Scaling, Creep, Orientation, Stamps, and Settings"
            ),
            ReleaseCommit(
                hash = "c10x101",
                scope = "editor",
                message = "feat(editor): add dedicated 2-Up Side-by-Side quick tile and make the bottom miniature live preview & Sheet pill open the Live Sheet Schematic & Rule Studio"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "2-Up Side-by-Side Quick Tile",
                description = "Added a dedicated, clearly labeled 2-Up (Side-by-Side) quick tile right in the bottom imposition dock for instant side-by-side sheet spreads.",
                icon = Icons.Default.GridOn,
                isNew = true
            ),
            ReleaseFeature(
                title = "Clickable Bottom Live Schematic Preview",
                description = "Tap the small live sheet preview box in the bottom dock (or the Sheet pill above it) to open the full Live Sheet Schematic & Rule Control Studio directly.",
                icon = Icons.Default.Layers,
                isNew = true
            ),
            ReleaseFeature(
                title = "Live Visual Previews Everywhere",
                description = "Added interactive, live-updating schematic previews for Margins, Spacing, Bleed & Crop Marks, Paper Size, Scaling, Creep, Orientation, Page Stamps, and Settings cards.",
                icon = Icons.Default.Tune,
                isNew = true
            ),
            ReleaseFeature(
                title = "Redesigned M3 Expressive Grouped Settings Hub",
                description = "Upgraded Main Settings into a segmented grouped Material 3 Expressive hub with a live schematic hero card, instant keyword search, and strict opaque M3 vs. Liquid Glass styling.",
                icon = Icons.Default.Palette,
                isNew = true
            ),
            ReleaseFeature(
                title = "Hotfix-Aware In-App Updater",
                description = "Enhanced version comparison in Software Update Center to parse fix/hotfix/patch revisions (e.g. v0.10-fix-1 > 0.10) cleanly across Stable Build and Beta / Pre-release channels.",
                icon = Icons.Default.SystemUpdate,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.10",
        releaseTitle = "ImposePrint v0.10 — Major Upgrade",
        badge = "MAJOR UPGRADE • v0.10",
        summary = "Full-Screen Studio Architecture, Redesigned Page Organiser & Crop Studio, List-First Settings & Direct Workspace Rule Studios, Strict Material 3 Expressive vs. Liquid Glass Separation, LRU Thumbnail Cache, and Room + DataStore Persistence",
        commits = listOf(
            ReleaseCommit(
                hash = "c10g712",
                scope = "release",
                message = "chore(release): tag and publish v0.10 Major Upgrade with refreshed release notes, changelog, documentation, and CI publishing workflow"
            ),
            ReleaseCommit(
                hash = "c10f648",
                scope = "theme",
                message = "fix(theme): enforce strict zero-translucency opaque Material 3 Expressive tonal surfaces and clean borders while keeping frosted glass strictly in Liquid Glass mode"
            ),
            ReleaseCommit(
                hash = "c10e534",
                scope = "ui",
                message = "refactor(ui): deduplicate Home/Editor action bars, unify 48dp Material-ripple circular studio buttons, remove redundant portrait OCR chrome, and polish accessibility"
            ),
            ReleaseCommit(
                hash = "c10d420",
                scope = "perf",
                message = "perf(core): add disk-backed LRU page thumbnail cache, replace static Activity reference in PdfPrintHelper with WeakReference, and harden large-PDF memory stability"
            ),
            ReleaseCommit(
                hash = "c10c318",
                scope = "storage",
                message = "feat(storage): migrate structured drafts/recents and preferences to Room/SQLite + Jetpack DataStore with process-death workspace restoration"
            ),
            ReleaseCommit(
                hash = "c10b214",
                scope = "settings",
                message = "feat(settings): convert Studio Settings to a list-first category hub and wire workspace buttons directly to full-screen rule-control studios"
            ),
            ReleaseCommit(
                hash = "c10a104",
                scope = "studio",
                message = "feat(studio): redesign Page Organiser and Crop Studio in Material 3 Expressive & Liquid Glass and migrate all studios and dialogs to edge-to-edge full-screen shells"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Full-Screen Edge-to-Edge Studio Architecture",
                description = "Every organiser, crop editor, settings screen, print wizard, export studio, metadata editor, storage hub, bar customizer, updater, and documentation view now opens full-screen respecting system bars and safe insets.",
                icon = Icons.Default.Layers,
                isNew = true
            ),
            ReleaseFeature(
                title = "Redesigned Page Organiser, Crop Studio & Direct Rule Controls",
                description = "Reimagined Page Organiser and Crop Studio in Material 3 Expressive & Liquid Glass, list-first Studio Settings with live summaries, and direct full-screen rule studios (Margins, Spacing, Bleed, Paper, Scaling, Creep, Orientation).",
                icon = Icons.Default.Tune,
                isNew = true
            ),
            ReleaseFeature(
                title = "Strict Material 3 Expressive vs. Liquid Glass Purity",
                description = "100% opaque Material 3 Expressive tonal surfaces and crisp outlineVariant borders everywhere in M3 mode, keeping frosted translucency, specular rims, and live mesh backdrops strictly inside Liquid Glass.",
                icon = Icons.Default.Palette,
                isNew = true
            ),
            ReleaseFeature(
                title = "Disk-Backed LRU Thumbnail Cache & Memory Hardening",
                description = "Eliminates high-memory raw bitmap pressure on large PDFs via disk-backed LRU thumbnail caching, and removes static Activity leak risks in PdfPrintHelper with WeakReference safety.",
                icon = Icons.Default.Speed,
                isNew = true
            ),
            ReleaseFeature(
                title = "Room/SQLite + DataStore & Process-Death Restoration",
                description = "Migrated structured drafts/recents and app preferences off synchronous SharedPreferences to Room + Jetpack DataStore with automatic active workspace restoration.",
                icon = Icons.Default.Security,
                isNew = true
            ),
            ReleaseFeature(
                title = "Unified Controls & UI Deduplication",
                description = "Deduplicated Home/Editor action routing, unified 48dp Material-ripple circular studio buttons, removed redundant portrait OCR chrome, and modularized oversized UI files.",
                icon = Icons.Default.CheckCircle,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.09",
        releaseTitle = "ImposePrint v0.09",
        badge = "RELEASE • v0.09",
        summary = "Material 3 Expressive & Liquid Glass Home + Editor UIs, Expressive Spring Motion Physics, Crisp Print-DPI PDF Export & Hybrid Deskew/Binarize OCR",
        commits = listOf(
            ReleaseCommit(
                hash = "c09k942",
                scope = "motion",
                message = "feat(motion): refine Material 3 Expressive & Liquid Glass motion with calibrated spring physics, draw-phase tactile feedback, gliding pills, drag-to-reorder thumbnails, and reduced-motion support"
            ),
            ReleaseCommit(
                hash = "c09j918",
                scope = "ui",
                message = "fix(ui): verify and wire every bar customisation, imposition mode, Poster Grid configurator, paper/orientation picker, and workspace tool across all new UIs"
            ),
            ReleaseCommit(
                hash = "c09i846",
                scope = "editor",
                message = "feat(editor): add optional Material 3 Expressive & Liquid Glass Editor UI with floating header card, mode switcher, collapsible page strip, sheet pager pill, Swap button, and 2-row tool dock"
            ),
            ReleaseCommit(
                hash = "c09h804",
                scope = "settings",
                message = "feat(settings): preserve Classic Home & Editor UIs and add Experimental tab in Studio Settings to toggle new UIs independently"
            ),
            ReleaseCommit(
                hash = "c09g715",
                scope = "a11y",
                message = "fix(a11y): improve large-text and button spacing across Analyse OCR, Software Update Center, and Release Notes & Commits, and refresh docs"
            ),
            ReleaseCommit(
                hash = "c09f609",
                scope = "ui",
                message = "feat(ui): redesign Home Studio with Material 3 Expressive & Liquid Glass themes, hero banner, live stats sparkline, and one-tap switcher"
            ),
            ReleaseCommit(
                hash = "c09e504",
                scope = "pdf",
                message = "fix(pdf): fix post-OCR PDF blur with print-DPI export rasterization, 2600px HD OCR reader preview, and vector-PDF/text-edit draft persistence"
            ),
            ReleaseCommit(
                hash = "c09d418",
                scope = "ocr",
                message = "feat(ocr): add native DocumentImageProcessor with Otsu + Bradley integral-image thresholding and projection-profile deskewing"
            ),
            ReleaseCommit(
                hash = "c09c312",
                scope = "ocr",
                message = "feat(ocr): implement hybrid PDFBox vector coalescing, 3072px overlapping HD tiles, rotation recovery, and telemetry controls"
            ),
            ReleaseCommit(
                hash = "c09b205",
                scope = "export",
                message = "fix(export): fix marks toggles, Portrait/Landscape split layout, and ML Kit fallback compatibility across devices"
            ),
            ReleaseCommit(
                hash = "c09a102",
                scope = "impact",
                message = "feat(impact): enhance Print Impact & sustainability savings engine and bump release to v0.09"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Expressive Motion & Natural Spring Physics",
                description = "Calibrated weight hierarchy across controls, gliding capsule indicators, tactile glass press highlights, continuous long-press drag-to-reorder page thumbnails, heavy-panel docks, and full system reduced-motion support.",
                icon = Icons.Default.Speed,
                isNew = true
            ),
            ReleaseFeature(
                title = "Material 3 Expressive & Liquid Glass Home + Editor UIs",
                description = "Redesigned Home Studio and Editor Studio in Material 3 Expressive (default) and Liquid Glass modes with full bar customisation, live Poster Grid sizing, and floating Swap.",
                icon = Icons.Default.Palette,
                isNew = true
            ),
            ReleaseFeature(
                title = "Crisp Print-DPI PDF Export & HD OCR Reader",
                description = "Eliminates PDF blur after OCR using high-resolution RENDER_MODE_FOR_PRINT rasterization, 2600px HD reader previews, and lossless vector-PDF/text-edit draft saves.",
                icon = Icons.Default.Layers,
                isNew = true
            ),
            ReleaseFeature(
                title = "Native Deskew, Adaptive Binarization & Hybrid OCR",
                description = "Coarse-to-fine projection-profile deskewing ([-15°..+15°]), Otsu + Bradley 2D integral-image thresholding, hybrid PDFBox vector coalescing, and 3072px overlapping HD tiles.",
                icon = Icons.Default.AutoAwesome,
                isNew = true
            ),
            ReleaseFeature(
                title = "Large-Text Spacing & Button Accessibility",
                description = "Adaptive wrapping, full-width vertical button stacks, wider release dialog, and generous padding across Analyse OCR, Software Update Center, and Release Notes.",
                icon = Icons.Default.CheckCircle,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.08 beta",
        releaseTitle = "ImposePrint v0.08 Beta",
        badge = "BETA • v0.08",
        summary = "Stability & Concurrency Hardening, Performance Optimization Engine, Safe PDF Export/Resource Cleanup & Bug Fixes",
        commits = listOf(
            ReleaseCommit(
                hash = "c08d421",
                scope = "stability",
                message = "fix(core): eliminate undo-after-clearAll bitmap recycle crash, sync cropped orientation transforms, and serialize worker state commits"
            ),
            ReleaseCommit(
                hash = "c08c312",
                scope = "pdf",
                message = "fix(pdf): enforce finally resource cleanup across renderers, use temp-file atomic PDFBox post-processing, and guard empty exports"
            ),
            ReleaseCommit(
                hash = "c08b208",
                scope = "perf",
                message = "perf(ui): optimize AGSL shaders, Compose draw loops, bulk auto-trim pixel scans, LazyColumn settings, and async startup"
            ),
            ReleaseCommit(
                hash = "c08a104",
                scope = "deps",
                message = "chore(build): upgrade to Kotlin 2.4.21, Java 21, Compose BOM 2026.04.01, Material 3 1.4.0, and accelerate Gradle builds"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Stability & Concurrency Hardening",
                description = "Fixed undo-after-Clear-All bitmap recycling crashes, synced rotated crop previews, eliminated ViewModel race conditions and stuck loading spinners, and moved scanner file imports off the main thread.",
                icon = Icons.Default.Security,
                isNew = true
            ),
            ReleaseFeature(
                title = "Bulletproof PDF Resource & Export Pipeline",
                description = "Added strict try/finally cleanup across PdfRenderer pages and documents, atomic temp-file PDFBox encryption/metadata saves, sanitized export filenames, and stream validation.",
                icon = Icons.Default.Layers,
                isNew = true
            ),
            ReleaseFeature(
                title = "Render & Startup Performance Engine",
                description = "Cached Paint/DashPathEffect instances, converted Customisation hub to LazyColumn, switched auto-trim margins to bulk pixel reads, and moved drafts indexing onto background I/O.",
                icon = Icons.Default.Speed,
                isNew = true
            ),
            ReleaseFeature(
                title = "Kotlin 2.4.21, Material 3 1.4.0 & Motion Physics",
                description = "Updated core toolchain to Kotlin 2.4.21 and Material 3 1.4.0, refined spring crop transitions and settings panels, and tuned Gradle configuration/caching for faster builds.",
                icon = Icons.Default.AutoAwesome,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.07",
        releaseTitle = "ImposePrint v0.07 Release",
        badge = "RELEASE • v0.07",
        summary = "Landscape Studio Reimagination across Workspace, Crop, Export, Reader/OCR, Settings, Storage, Home, Metadata, Print, Organiser & Bar Customizer",
        commits = listOf(
            ReleaseCommit(
                hash = "c07d410",
                scope = "landscape",
                message = "feat(landscape): reimagine Workspace, Crop Studio, Export, OCR Reader, Settings, Storage, Metadata, Print, Organiser & Home Bar Customizer into multi-pane studio layouts"
            ),
            ReleaseCommit(
                hash = "c07c305",
                scope = "i18n",
                message = "fix(i18n): add full 10-language localization coverage for all landscape controls and v0.07 release notes"
            ),
            ReleaseCommit(
                hash = "c07b201",
                scope = "theme",
                message = "fix(theme): refine Full Light white-theme contrast and pure OLED black mode across dialogs and buttons"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Landscape Multi-Pane Studio Workspace",
                description = "3-column editor layout with collapsible page strip and tabbed inspector rail, plus horizontal safe-drawing insets around cutouts and navigation bars.",
                icon = Icons.Default.GridOn,
                isNew = true
            ),
            ReleaseFeature(
                title = "Landscape Crop, OCR, Export & Print Studios",
                description = "Full-width split-pane studios for Crop, Export, Direct Print, Print Savings, and OCR Reader with pinned primary actions.",
                icon = Icons.Default.Layers,
                isNew = true
            ),
            ReleaseFeature(
                title = "Landscape Settings, Storage & Bar Customizer",
                description = "Left navigation rail in Studio Settings, 2-column Metadata, Storage, Home Create, and Home Bar Customizer panes, plus denser Page Organiser grids.",
                icon = Icons.Default.Tune,
                isNew = true
            ),
            ReleaseFeature(
                title = "OLED Black & Full Light Contrast Polish",
                description = "Enhanced pure OLED black (#000000) and Full Light (#FFFFFF) contrast across cards, sheets, and buttons in both portrait and landscape.",
                icon = Icons.Default.Palette,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.06",
        releaseTitle = "ImposePrint v0.06 Release",
        badge = "RELEASE • v0.06",
        summary = "Full Dark (OLED Black) & Full Light Modes, Complete 10-Language Localization, PDF Metadata Settings, Persistent SAF Backup/Restore, 9-Color Custom Studio & Day/Night Icon",
        commits = listOf(
            ReleaseCommit(
                hash = "c06e501",
                scope = "icon",
                message = "feat(icon): adapt launcher icon colors dynamically to system dark and light mode"
            ),
            ReleaseCommit(
                hash = "c06d418",
                scope = "i18n",
                message = "fix(i18n): localize every visible app string across all 10 languages with Arabic RTL layout"
            ),
            ReleaseCommit(
                hash = "c06c309",
                scope = "theme",
                message = "feat(theme): add Full Dark (pure #000000) and Full Light (pure #FFFFFF) modes, universal theme propagation, and 9-color Custom Theme studio"
            ),
            ReleaseCommit(
                hash = "c06b204",
                scope = "backup",
                message = "fix(backup): persist external SAF folder backup/restore visibility across app data clears"
            ),
            ReleaseCommit(
                hash = "c06a101",
                scope = "metadata",
                message = "feat(metadata): add dedicated PDF Metadata Settings screen for Title, Author, Keywords, and Subject"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Full Dark (Black) & Full Light (White) Modes",
                description = "True OLED pure black (#000000) cards, dialogs, and buttons with colorful icons, crisp pure white (#FFFFFF) light mode, and consistent theme application across every screen.",
                icon = Icons.Default.Palette,
                isNew = true
            ),
            ReleaseFeature(
                title = "Complete 10-Language Localization & RTL",
                description = "Localized every visible label, dialog, and setting across all 10 in-app languages including Arabic RTL layout without altering the device OS locale.",
                icon = Icons.Default.Tune,
                isNew = true
            ),
            ReleaseFeature(
                title = "9-Color Custom Theme Studio & Day/Night Icon",
                description = "Customize 9 distinct theme color slots including button/card containers and icon accents, paired with a launcher icon that follows system dark and light mode.",
                icon = Icons.Default.AutoAwesome,
                isNew = true
            ),
            ReleaseFeature(
                title = "PDF Metadata Settings & Data-Clear Safe Backups",
                description = "Define default PDF Title, Author, Keywords, and Subject for generated documents, and keep external folder settings backups discoverable even after clearing app data.",
                icon = Icons.Default.Security,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.05",
        releaseTitle = "ImposePrint v0.05 Release",
        badge = "RELEASE • v0.05",
        summary = "Material You Default, External Settings Backup/Restore, APK Auto-Prune (3), Reimagined Organiser, Borderless OCR & Prepress Polish",
        commits = listOf(
            ReleaseCommit(
                hash = "c05f412",
                scope = "ocr",
                message = "feat(ocr): preserve original page look with seamless borderless background-matched text editing and Export rendering"
            ),
            ReleaseCommit(
                hash = "c05e328",
                scope = "workspace",
                message = "feat(workspace): add Scan/PDF/Image/Blank menu to Add Page, set new 6-item default top bar, remove Edit Pages, and draw 8-piece 8-Up icon"
            ),
            ReleaseCommit(
                hash = "c05d219",
                scope = "organiser",
                message = "refactor(ui): reimagine Page Organiser cards, Customize Bars preview/layout, Tonal Glow controls, and Storage APK controls"
            ),
            ReleaseCommit(
                hash = "c05c114",
                scope = "settings",
                message = "feat(settings): add SAF external folder settings Backup & Restore, Storage APK 3-limit auto-cleanup, and Currency Cost Calculator sync"
            ),
            ReleaseCommit(
                hash = "c05b008",
                scope = "defaults",
                message = "fix(defaults): enable Material You wallpaper theme + Expand Final Page by default, fix Tonal Glow -> Material You toggle, and turn guides OFF by default"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Material You Wallpaper Default & Tonal Glow Toggle Fix",
                description = "Dynamic Material You wallpaper theming is now the default and switches cleanly from Tonal Glow. Prepress margins, gutter, bleed, safe zone, and trim marks default to OFF while Expand Final Page stays ON.",
                icon = Icons.Default.Palette,
                isNew = true
            ),
            ReleaseFeature(
                title = "External Folder Backup & Restore + Storage APK Auto-Prune",
                description = "Back up and restore all settings, themes, custom bars, and language to any external folder via Storage Access Framework, plus clearer Storage controls with a dedicated Downloaded APKs cleaner that auto-prunes at 3 APKs.",
                icon = Icons.Default.Download,
                isNew = true
            ),
            ReleaseFeature(
                title = "Reimagined Organiser, Customize Bars & Tonal Glow Box",
                description = "3-zone Page Organiser cards with bottom action controls, full live-preview Customize Bars editor, properly sized Tonal Glow customizer, 8-piece 8-Up icon, and a clean Scan / PDF / Image / Blank Add Page menu.",
                icon = Icons.Default.GridOn,
                isNew = true
            ),
            ReleaseFeature(
                title = "Seamless Borderless OCR Text Editing & Currency Cost Fix",
                description = "OCR editing now matches each block's sampled page background and serif/sans style without harsh white boxes, and the Print Cost Calculator respects the selected country currency.",
                icon = Icons.Default.AutoAwesome,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.04",
        releaseTitle = "ImposePrint v0.04 Release",
        badge = "RELEASE • v0.04",
        summary = "Simplified 3-Step Updater Progress Bar, Android 11+/MIUI Installer Fix, and Encrypted CI Signing",
        commits = listOf(
            ReleaseCommit(
                hash = "c04a309",
                scope = "updater",
                message = "fix(updater): add Android 11+ package <queries>, unwrap Activity launcher, and emit progress on Main thread"
            ),
            ReleaseCommit(
                hash = "c04a204",
                scope = "ui",
                message = "refactor(updater): simplify InAppUpdateDialog with unified inline Download -> Verify -> Install progress bar"
            ),
            ReleaseCommit(
                hash = "c04a102",
                scope = "security",
                message = "chore(ci): switch GitHub Actions APK signing to encrypted repository secrets and ignore keystores in git"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Simplified Updater with 3-Step Inline Progress",
                description = "Single-card update flow showing live combined progress across Downloading APK (1/3), Verifying Signature (2/3), and Launching Installer (3/3) right where you tap.",
                icon = Icons.Default.Download,
                isNew = true
            ),
            ReleaseFeature(
                title = "Android 11+ & MIUI/HyperOS Installer Fix",
                description = "Added APK installer <queries> in AndroidManifest.xml and direct Activity/ACTION_INSTALL_PACKAGE launching so Install taps never fail silently.",
                icon = Icons.Default.SystemUpdate,
                isNew = true
            ),
            ReleaseFeature(
                title = "Encrypted CI Release Signing",
                description = "Moved GitHub release signing to encrypted repository secrets via apksigner and excluded keystores from version control.",
                icon = Icons.Default.Security,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.03",
        releaseTitle = "ImposePrint v0.03 Release",
        badge = "RELEASE • v0.03",
        summary = "Updater Permission & Package Conflict Recovery, Restored Custom Bars & Settings, and Concise Documentation",
        commits = listOf(
            ReleaseCommit(
                hash = "c03a408",
                scope = "updater",
                message = "fix(updater): add REQUEST_INSTALL_PACKAGES, pre-install APK/cert verification, and conflict recovery"
            ),
            ReleaseCommit(
                hash = "c03a302",
                scope = "bars",
                message = "fix(ui): restore Home & Editor custom bars and expose all hidden Studio Settings controls"
            ),
            ReleaseCommit(
                hash = "c03a205",
                scope = "docs",
                message = "docs(release): shorten README, User Guide, FOSS Notices, and Changelog for v0.03"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Package Conflict Detection & Auto-Install Permission Flow",
                description = "Verifies package ID, versionCode, and signing certificate before install, prompts for Android's 'Install unknown apps' permission with auto-resume, and lets users save mismatched APKs to Downloads before clean uninstall.",
                icon = Icons.Default.Download,
                isNew = true
            ),
            ReleaseFeature(
                title = "Restored Custom Bars & Full Studio Settings Controls",
                description = "Restored Home & Editor bar layout customization (pill shape, opacity, item labels, Landscape Navigation Rail) and all exposed Imposition & Customisation controls.",
                icon = Icons.Default.Tune,
                isNew = true
            ),
            ReleaseFeature(
                title = "Streamlined Docs & v0.03 Tag Support",
                description = "Concise, scannable in-app and repository documentation plus flexible version parsing supporting both v0.03 and 0.03v tags.",
                icon = Icons.Default.Book,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.02",
        releaseTitle = "ImposePrint v0.02 Release",
        badge = "RELEASE • v0.02",
        summary = "Automatic In-App GitHub APK Updater & Installer, 5-Category Studio Settings Split, and SurfaceSync Frame Optimization",
        commits = listOf(
            ReleaseCommit(
                hash = "c02a401",
                scope = "updater",
                message = "feat(updater): download latest GitHub release APK in-app with live progress and auto-install via FileProvider"
            ),
            ReleaseCommit(
                hash = "c02a318",
                scope = "release",
                message = "chore(release): adopt sequential 0.01, 0.02 versioning with structured per-release commit logs and notes"
            ),
            ReleaseCommit(
                hash = "c02a209",
                scope = "settings",
                message = "refactor(settings): split Main Settings into separate App Settings and Imposition Settings categories (5 tabs total)"
            ),
            ReleaseCommit(
                hash = "c02a114",
                scope = "perf",
                message = "fix(ui): resolve SurfaceSyncGroup 1000ms transaction timeout by memoizing ColorScheme and stabilizing Tonal Glow phases"
            ),
            ReleaseCommit(
                hash = "c02a052",
                scope = "clean",
                message = "refactor(core): deep scan cleanup removing 3,100+ lines of duplicate controls and silent 2x vector crop rendering"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "Automatic In-App GitHub Release Downloader & Installer",
                description = "Fetches the latest release and commit history from the active GitHub channel (Stable Build default or Beta / Pre-release), streams the APK in-app with a live progress bar, verifies the archive header, and automatically launches the Android package installer.",
                icon = Icons.Default.Download,
                isNew = true
            ),
            ReleaseFeature(
                title = "5-Category Studio Settings Architecture",
                description = "Reorganized Studio Settings into 5 focused categories: Customisation, App Settings, Imposition Settings, Storage, and About — each with independent save and reset controls.",
                icon = Icons.Default.Tune,
                isNew = true
            ),
            ReleaseFeature(
                title = "Zero-Jank SurfaceSync & Compose Frame Rendering",
                description = "Eliminated 60fps root CompositionLocalProvider recompositions in Theme.kt and stabilized Tonal Glow shader previews to prevent SurfaceSyncGroup frame timeouts.",
                icon = Icons.Default.Speed,
                isNew = true
            ),
            ReleaseFeature(
                title = "Silent 2× High-Resolution Vector Crop Engine",
                description = "Renders crisp 2× vector PDF bitmaps automatically under the hood in Crop Studio without cluttering the interface with manual resolution toggles.",
                icon = Icons.Default.AutoAwesome,
                isNew = true
            ),
            ReleaseFeature(
                title = "Sequential Versioning (0.01 → 0.02) & Commit Ledger",
                description = "Every release tracks structured commit hashes, scopes, and release notes directly inside the app and repository.",
                icon = Icons.Default.Commit,
                isNew = true
            )
        )
    ),
    VersionReleaseInfo(
        versionTag = "v0.01",
        releaseTitle = "ImposePrint v0.01 Initial Release",
        badge = "INITIAL • v0.01",
        summary = "3-Tier Tonal Glow Optical Depth, 14 Imposition Layouts & ML Kit AI Document Scanner",
        commits = listOf(
            ReleaseCommit(
                hash = "c01e402",
                scope = "channels",
                message = "feat(updater): configure Stable Build (default) and Beta / Pre-release GitHub release channels"
            ),
            ReleaseCommit(
                hash = "c01d319",
                scope = "theme",
                message = "feat(theme): implement 3-tier Tonal Glow optical depth with live blur radius and glass opacity sliders"
            ),
            ReleaseCommit(
                hash = "c01b204",
                scope = "scanner",
                message = "feat(scan): integrate Google ML Kit Document Scanner (SCANNER_MODE_FULL) and on-device Neural OCR"
            ),
            ReleaseCommit(
                hash = "c01a100",
                scope = "engine",
                message = "feat(imposition): initial N-up grid, saddle-stitch booklet, 8-page mini-zine, and prepress bleed/trim mark engine"
            )
        ),
        features = listOf(
            ReleaseFeature(
                title = "3-Tier Tonal Glow Optical Depth & Live Sliders",
                description = "Live animated tonal glow background (Layer 0), translucent frosted middle UI panels (Layer 1), and high-contrast interactive controls (Layer 2) with real-time Blur Radius and Glass Opacity sliders.",
                icon = Icons.Default.Palette,
                isNew = false
            ),
            ReleaseFeature(
                title = "14 Imposition & Prepress Layouts",
                description = "Supports 1-Up, 2-Up, 4-Up, 8-Up, 16-Up, N×M Custom Grid, Saddle-Stitch Booklet, 4-Page & 8-Page Mini-Zines, Step-and-Repeat, Gang-Up, Cut-Stack, and Presentation Handouts with bleed & trim marks.",
                icon = Icons.Default.GridOn,
                isNew = false
            ),
            ReleaseFeature(
                title = "Google ML Kit AI Scanner & Neural OCR",
                description = "On-device AI document scanning with perspective correction, shadow removal, and searchable text recognition.",
                icon = Icons.Default.Layers,
                isNew = false
            ),
            ReleaseFeature(
                title = "Dual Update Channels (Stable Default & Beta / Pre-release)",
                description = "Separated GitHub release channels for Stable Build (default) and Beta / Pre-release testing builds.",
                icon = Icons.Default.SystemUpdate,
                isNew = false
            ),
            ReleaseFeature(
                title = "Google AI Studio & Third-Party Notices",
                description = "Developed through AI via Google AI Studio from human-provided prompts, with upstream acknowledgements for integrated external libraries.",
                icon = Icons.Default.Security,
                isNew = false
            ),
            ReleaseFeature(
                title = "Comprehensive Offline User Guide & Prepress Glossary",
                description = "Built-in manual covering signature folding, creep compensation, bleed geometry, and imposition workflows.",
                icon = Icons.Default.Book,
                isNew = false
            )
        )
    )
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTabIdx by remember { mutableIntStateOf(0) }
    val currentRelease = RELEASE_HISTORY[selectedTabIdx]
    val isLightTone = LocalIsLightCanvasTone.current
    val isPureWhite = LocalIsPureWhiteTheme.current
    val colorful = LocalThemeColorfulPalette.current
    val isLargeText = LocalDensity.current.fontScale >= 1.25f
    val specularRim = rememberUnifiedSpecularRim(isLightTone = isLightTone, strong = true)

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    FullScreenStudioDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag("whats_new_dialog")
    ) { dismissAnimated ->
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            FullScreenStudioTopBar(
                title = tr("Release Notes & Commits"),
                subtitle = tr("Sequential release history (0.01 → 0.98) & commit log"),
                navigationIcon = Icons.Default.Close,
                navigationContentDescription = tr("Close"),
                onNavigateBack = dismissAnimated,
                leadingBadgeIcon = Icons.Default.AutoAwesome,
                leadingBadgeAccent = colorful.amber,
                navigationTestTag = "whats_new_close_button"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // Version Tabs
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isPureWhite) Color.White else themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PrimaryScrollableTabRow(
                        selectedTabIndex = selectedTabIdx,
                        edgePadding = 8.dp,
                        containerColor = Color.Transparent,
                        contentColor = colorful.primary,
                        divider = {}
                    ) {
                        RELEASE_HISTORY.forEachIndexed { index, release ->
                            Tab(
                                selected = selectedTabIdx == index,
                                onClick = { selectedTabIdx = index },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                text = {
                                    Text(
                                        text = release.versionTag,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selectedTabIdx == index) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                // Release Header Banner (FlowRow prevents badge from crushing title/summary at large text)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        selectedTabIdx == 0 && !isPureWhite -> MaterialTheme.colorScheme.primaryContainer
                        selectedTabIdx == 0 && isPureWhite -> colorful.primary.copy(alpha = 0.1f)
                        else -> themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (selectedTabIdx == 0) colorful.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PageWeaverBrandIcon(size = 40.dp, cornerRadius = 11.dp)
                            FlowRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr(currentRelease.releaseTitle),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedTabIdx == 0 && !isPureWhite) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selectedTabIdx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = tr(currentRelease.badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (selectedTabIdx == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = tr(currentRelease.summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selectedTabIdx == 0 && !isPureWhite) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Scrollable Commits + Release Features
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Commits Ledger Card for this Release
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, colorful.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Commit,
                                        contentDescription = null,
                                        tint = colorful.cyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${tr("Commits Held in")} ${currentRelease.versionTag} (${currentRelease.commits.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = colorful.cyan
                                    )
                                }
                                currentRelease.commits.forEachIndexed { idx, commit ->
                                    if (isLargeText) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = colorful.primary.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = commit.hash,
                                                    fontFamily = FontFamily.Monospace,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colorful.primary,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                            Text(
                                                text = commit.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (idx < currentRelease.commits.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                            )
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = colorful.primary.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = commit.hash,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colorful.primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                )
                                            }
                                            Text(
                                                text = commit.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Feature Release Notes
                    items(currentRelease.features) { feat ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = themedCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val featAccent = if (feat.isNew) colorful.emerald else colorful.secondary
                                Surface(
                                    shape = CircleShape,
                                    color = featAccent.copy(alpha = 0.15f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = feat.icon,
                                            contentDescription = null,
                                            tint = featAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        itemVerticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tr(feat.title),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (feat.isNew) {
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = MaterialTheme.colorScheme.tertiaryContainer
                                            ) {
                                                Text(
                                                    text = currentRelease.versionTag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Black,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = tr(feat.description),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Footer Action Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = navBarBottom + 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = dismissAnimated,
                        colors = themedButtonColors(),
                        border = themedButtonBorder(),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                        modifier = Modifier
                            .then(if (isLargeText) Modifier.fillMaxWidth() else Modifier)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("whats_new_got_it_button")
                    ) {
                        Text(
                            text = tr("Got It"),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
