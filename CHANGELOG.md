# ImposePrint Changelog

Sequential versioning (`0.01`, `0.02`, `0.03`, …) with held commits per release.

## [v0.98] (Current Stable)
- **Tag**: `STABLE • v0.98` (`v0.98`)
- **Summary**: Promotes ImposePrint to stable `v0.98` (`versionCode = 21`) with zero Kotlin compiler warnings, removed duplicate imports, aligned `FileProvider` paths (`scanned_pages/` and `ImposePrint/`), `ImposePrint/` backup exclusions, translated `Google ML Kit` string alignment, debug-gated `AppLogger` instrumentation across all previously silent `runCatching` and empty `catch` blocks, 48dp accessibility touch-target fixes, theme-token chrome polish, and modularization of `PageWeaverViewModel`, `PdfEditorScreen`, and `PrintStationDialog` below 2,500 lines.
- **Commits**:
  - `c980d40` — `chore(release)`: promote to `v0.98` stable (`versionCode = 21`), refresh release notes, docs & updater tests.
  - `c980c30` — `fix(audit)`: resolve all 19 Kotlin compiler warnings, remove 14 duplicate imports, enforce `48.dp` touch targets, and exclude `ImposePrint/` from backups.
  - `c980b20` — `refactor(ui)`: clean up legacy theme identifiers and dead `Color.kt` constants, replace 42 chrome hex literals with theme tokens, and split oversized ViewModel/Editor/Print files.
  - `c980a10` — `fix(storage)`: align `FileProvider` paths, update translated `Google ML Kit` strings, and log silent `runCatching`/`catch` blocks via `AppLogger`.

## [v0.97.2-beta]
- **Tag**: `BETA • v0.97.2` (`v0.97.2-beta`)
- **Summary**: Rounds and clips corners smoothly during back/return transitions in Blur mode (matching blur-off mode), speeds up spring and navigation animations across the app, replaces raw `printStackTrace()` calls with debug-gated `AppLogger`, migrates the remaining manual thread pools to coroutines, tightens `ACTION_SEND_MULTIPLE` share MIME filters, modularizes oversized UI companion files, and promotes version metadata to `0.97.2-beta` (`versionCode = 20`).
- **Commits**:
  - `c972d40` — `chore(release)`: promote to `v0.97.2-beta` (`versionCode = 20`), refresh release notes, docs & updater tests.
  - `c972c30` — `feat(motion)`: clip Blur-mode back/return corners smoothly and accelerate spring, navigation, and dialog animations.
  - `c972b20` — `refactor(runtime)`: migrate remaining manual thread pools to coroutines and adopt debug-gated `AppLogger` (`BuildConfig.DEBUG`).
  - `c972a10` — `refactor(ui)`: tighten multi-file share MIME filters and extract companion UI helper files.

## [v0.97.1-preview]
- **Tag**: `PREVIEW • v0.97.1` (`v0.97.1-preview`)
- **Summary**: Fixes landscape layout regressions across Main Editor (restored visible sheet canvas & inspector, status-bar safe edit chrome, wider Impose / Read & OCR switcher), PDF Reader & OCR (compact single-row header & more vertical canvas room), Studio Settings (pane-width category grid instead of truncated labels), and Print Crop Studio (side-by-side drag crop preview). Retires Main Workspace from the legacy bar customizer modal (leaving the customizable on-canvas editor mode intact), restyles the Home Bars modal to match with wrapping preset chips, and promotes version metadata to `0.97.1-preview` (`versionCode = 19`).
- **Commits**:
  - `c971d40` — `chore(release)`: promote to `v0.97.1-preview` (`versionCode = 19`), refresh release notes, docs & updater tests.
  - `c971c30` — `refactor(bars)`: restrict legacy bar customizer to Home Screen only with updated capsule style & wrapping preset chips; route Editor bar customization directly to the on-canvas arrange mode.
  - `c971b20` — `fix(landscape)`: add side-by-side split layout in Print Crop Studio, compact PDF Reader & OCR header/paddings, and measure Settings sidebar pane width directly.
  - `c971a10` — `fix(editor)`: prevent `PAGES_STRIP` from filling landscape `Row` width, add status bar insets to landscape edit controls, and widen mode switcher pill.

## [v0.96]
- **Tag**: `MAINTENANCE & PERF • v0.96` (`v0.96`)
- **Summary**: Comprehensive Version 0.96 maintenance, code cleanup, rendering/PDF/theme performance optimization, and Print Queue / accessibility refinements: O(1) theme lookups and cached `ColorScheme` / `DefaultAppearance` computations; `@Immutable` palette models; pre-allocated unit `RadialGradient` shaders and batched `Path` grids in `BackgroundInfographicOverlay`; hoisted `Paint`/`RectF`/`Typeface` allocations out of per-page PDF rendering loops; row-buffered bitmap ink coverage calculation and non-allocating orientation inspection; single-open PDF inspection (`inspectPdfHeader`) and full 8-case EXIF orientation support with cleanup of failed temporary print PDFs; replacement of manual background `Executor` instances with lifecycle-aware `lifecycleScope` IO coroutines; `rememberSaveable` UI state restoration across rotations; and Print Queue fixes (unclipped `FlowRow` action pills, deduplicated Queue error banners, singular `"1 job in history"` grammar) plus 48dp minimum interactive touch targets.
- **Commits**:
  - `c960d40` — `chore(release)`: promote to `v0.96` (`versionCode = 18`), update `InAppUpdaterManager` & tests, and refresh `README.md`, `CHANGELOG.md`, `docs/`, in-app docs/release notes & GitHub CI workflows.
  - `c960c30` — `fix(print-queue)`: replace clipped Print Queue card action `Row` with wrapping `FlowRow`, deduplicate failed job banners on Queue tab/screen, and fix singular `"1 job in history"` grammar.
  - `c960b20` — `perf(render)`: cache `StudioThemeCatalog` lookups & `ColorScheme` generation, reuse `RadialGradient` shaders & `Path` grids, hoist `Paint` allocations in `PdfRendererHelper`, use row-buffered ink sampling in `PdfExporter`, and consolidate single-open PDF inspection.
  - `c960a10` — `refactor(cleanup)`: replace ad-hoc executors with `lifecycleScope`, remove dead helpers, preserve Editor/Home/Print Station state via `rememberSaveable`, delete orphaned temp print PDFs, and enforce `48.dp` minimum touch targets.

## [v0.95]
- **Tag**: `PRINT STATION • v0.95` (`v0.95`)
- **Summary**: Introduces the built-in **Floating Glass Print Station** with direct background IPP/IPPS printing & TOFU TLS certificate pinning, automatic per-printer capability scanning (duplex, color, Draft/Normal/Best DPI), live **Ink & Toner level meters**, **Paper Tray status chips**, **Busy/Sleep/Attention printer status badges**, printer error code diagnostics, remote **Cancel-Job** support in the Print Queue, and per-draft saved print settings; adds the interactive **Touch-Drag Print-Only Crop & Layout Studio** (strictly scoped to print output with accidental-close session backup); adds the **Wi-Fi Printer Scanner (eSCL)** with a **Phone Camera vs. Printer Scanner** chooser, Flatbed/ADF selection, Draft/Normal/Best DPI, **Auto-Deskew & Margin Cleanup**, and cancel confirmation; and delivers major performance optimizations plus reduced-motion-safe **bouncy spring animations** across the app.
- **Commits**:
  - `c950f60` — `chore(release)`: promote to `v0.95` (`versionCode = 17`), update `InAppUpdaterManager` version & tests, and refresh `README.md`, `CHANGELOG.md`, `docs/`, in-app docs/release notes & GitHub CI workflows.
  - `c950e50` — `perf(motion)`: offload printer/scanner discovery, sheet recomposition & scanned thumbnails off the main thread, debounce crop auto-save, parallelize eSCL port probing, fix sheet-exclusion & thread-safety bugs, and calibrate bouncy spring animations.
  - `c950d40` — `feat(print)`: add live IPP Ink & Toner level meters, Paper Tray status chips, Busy/Sleep/Attention indicators (`PrintStationTelemetryComponents`), and interactive Touch-Drag Print Crop Frame (`PrintStationCropLayoutView`).
  - `c950c30` — `feat(scanner)`: build Wi-Fi Printer Scanner (`EsclScannerManager`, `PrinterScannerDialog`) with Phone Camera vs. Printer Scanner chooser, Flatbed/ADF, Draft/Normal/Best quality, `ScanImageEnhancer` Auto-Deskew & Margin Cleanup, and cancel confirmation.
  - `c950b20` — `feat(print)`: add individual printer capability scanning, Draft/Normal/Best DPI mapping, error diagnostic `PrinterErrorCatalog`, remote IPP `Cancel-Job` in Print Queue, and TOFU TLS certificate pinning (`LocalLanTlsPinStore`).
  - `c950a10` — `feat(print)`: build Floating Glass in-app Print Station (`PrintStationDialog`, `PrintStationManager`) with direct background IPP/IPPS printing, Android print plugin handoff, and per-draft saved print settings.

## [v0.90 pre-release]
- **Tag**: `PRE-RELEASE • v0.90 pre-release` (`v0.90-pre-release`)
- **Summary**: Major pre-release milestone bringing full **Multi-Format Document Import & Export** (import `.docx`, `.doc`, `.pptx`, `.ppt`, `.xlsx`, `.odt`, `.odp`, `.rtf`, `.html`, `.csv`, `.md`, `.txt`, PDFs & images; export to **PDF, JPG, PNG, WebP, DOCX, PPTX, or TXT** with scoped Quick Save), a **Compact True-Vector PDF Writer** (`VectorPdfWriter`) eliminating inflated export file sizes, **Page Rotation & Crop Matrix synchronization fixes**, **removal of legacy Classic UI & Experimental Labs** for a unified Material 3 Expressive & Liquid Glass studio, a **custom ImposePrint adaptive launcher icon, imposition icon kit, and editorial prepress illustrations**, and a comprehensive stability, RTL, backup XML, and pre-release updater audit.
- **Commits**:
  - `c900f60` — `chore(release)`: promote to `v0.90 pre-release` (`versionCode = 16`), upgrade `InAppUpdaterManager` for `pre-release`/`rc`/`beta`/`alpha` semver comparison, fix Android backup XML domains, locale formatting & RTL arrow icons, and refresh docs & GitHub CI workflows.
  - `c900e50` — `feat(icons)`: craft custom adaptive ImposePrint launcher icon, 24dp imposition icon suite, and editorial prepress hero & empty-state illustrations.
  - `c900d40` — `refactor(ui)`: remove legacy Classic UI & Experimental Labs toggles to unify the app cleanly on Material 3 Expressive & optional Liquid Glass.
  - `c900c30` — `perf(pdf)`: build `VectorPdfWriter` using PDFBox native Form XObjects, shared streams, and `DCTDecode` JPEG embedding to keep exported PDF sizes compact.
  - `c900b20` — `feat(formats)`: add multi-format document importer (`DocumentImportConverter`) and multi-format exporter (`MultiFormatExporter`) supporting PDF, JPG, PNG, WebP, DOCX, PPTX & TXT with scoped MediaStore Quick Save.
  - `c900a10` — `fix(rotation)`: synchronize page rotation normalization across sheet previews, Crop Studio, thumbnails, and vector/raster export pipelines.

## [v0.10.3]
- **Tag**: `EXPRESSIVE MODULAR • v0.10.3`
- **Summary**: Full modular Main Workspace allowing users to **reorganise, rearrange, resize (`S/M/L` + live Canvas Weight + Tablet/Landscape Inspector Width & Left/Right Swap), minimise into one-tap restore pills, and engage (spotlight)** every workspace module; **Material 3 Expressive animated touch shape-morphing** across rounded-corner Star, Circle, Square, Pentagon, Hexagon, Diamond, Clover, Starburst & Rectangle polygons on every interactive button and chip; full **Android Predictive Back** seekable gestures; and hardened first-boot tutorial persistence that never re-triggers across app launches or updates.
- **Commits**:
  - `c103d40` — `chore(release)`: tag `v0.10.3` (`versionCode = 15`), add polygon morph & workspace layout unit tests, refresh docs, and update CI release workflows.
  - `c103c30` — `feat(workspace)`: add live modular Arrange Mode, `WorkspaceModuleFrame`, `WorkspaceMinimizedTrayBar`, and full-screen `WorkspaceArrangeSheetDialog` with 4 expressive presets (`Default Studio`, `One-Hand Bottom`, `Canvas Spotlight`, `Compact Pro`).
  - `c103b20` — `feat(ui)`: build Material 3 Expressive polar rounded-polygon touch shape-morphing engine (`ExpressiveShapeMorph.kt`) wired across workspace circular buttons, Export CTA, mode switcher pills, pages pills, dock cards, action chips, and studio header buttons.
  - `c103a10` — `feat(gestures)`: add full Android Predictive Back seekable gesture support and harden first-boot interactive guides never to re-run across app updates.

## [v0.10.2]
- **Tag**: `QOL UPDATE • v0.10.2`
- **Summary**: First-boot interactive 5-step Guide & Tutorial studio (persisted so it runs strictly once on first launch) featuring live imposition, margin, and long-press print playgrounds; dedicated **Replay Tutorial** option inside **Studio Settings → About & Updates**; and a compact **Quick Print Filter** popup triggered by long-pressing any Editor Print button to print **Only Odd**, **Only Even**, or any **Custom Sequence** (e.g., `1, 2, 5, 7, 10` or `1-3, 6`).
- **Commits**:
  - `c102d40` — `chore(release)`: tag `v0.10.2` (`versionCode = 14`), update updater/sequence parser unit tests, refresh docs, and update CI release workflows.
  - `c102c31` — `feat(print)`: wire long-press **Quick Print Filter** popup (`QuickPrintSequencePopup` + `PrintSequenceParser`) across all Editor Print buttons for Only Odd, Only Even, and custom page/sheet sequences.
  - `c102b20` — `feat(about)`: add **Replay Tutorial** card in Studio Settings → About & Updates with search keywords.
  - `c102a10` — `feat(onboarding)`: build 5-step interactive `OnboardingTutorialDialog` and persist first-boot completion flag in `UserPreferencesManager` so it runs only on first boot.

## [v0.10 fix 1]
- **Tag**: `FIX 1 • v0.10`
- **Summary**: Dedicated **2-Up Side-by-Side** quick tile in the bottom imposition dock; clickable miniature live preview box and Sheet pill opening the full **Live Sheet Schematic & Rule Studio**; rich live visual previews across Margins, Spacing, Bleed & Marks, Paper, Scaling, Creep, Orientation, Stamps, and Settings; redesigned Material 3 Expressive segmented grouped Settings Hub with live schematic hero card and instant search; and hotfix-aware `fix N` version comparison in the In-App Updater.
- **Commits**:
  - `c10x412` — `chore(release)`: bump app version to `v0.10 fix 1` (`versionCode = 13`), add `fix`/`hotfix`/`patch` revision comparison to `InAppUpdaterManager`, and update release notes, docs, and CI publishing workflows.
  - `c10x308` — `feat(settings)`: redesign Main Settings into a Material 3 Expressive segmented grouped hub with live schematic hero card, instant search, and strict Liquid Glass vs. opaque M3 Expressive separation.
  - `c10x204` — `feat(preview)`: add real-time live visual schematic previews across Margins, Spacing, Bleed & Marks, Paper, Scaling, Creep, Orientation, Stamps, and Settings cards.
  - `c10x101` — `feat(editor)`: add dedicated 2-Up Side-by-Side quick tile and wire the miniature bottom live preview & Sheet pill to open the Live Sheet Schematic & Rule Control Studio.

## [v0.10] — Major Upgrade
- **Tag**: `MAJOR UPGRADE`
- **Summary**: Full-screen edge-to-edge studio architecture across every organiser, crop editor, settings screen, and configuration panel; redesigned Page Organiser and Crop Studio in Material 3 Expressive & Liquid Glass; list-first Studio Settings hub with direct workspace rule-control studios (Margins, Spacing, Bleed & Marks, Paper, Scaling, Creep, Orientation); strict separation between 100% opaque Material 3 Expressive surfaces and Liquid Glass translucency; disk-backed LRU page thumbnail caching; `WeakReference` print safety; Room/SQLite + Jetpack DataStore persistence with process-death state restoration; and unified, deduplicated UI controls.
- **Commits**:
  - `c10g712` — `chore(release)`: tag and publish `v0.10` Major Upgrade with refreshed changelog, in-app release notes, documentation, and CI publishing workflow.
  - `c10f648` — `fix(theme)`: enforce strict zero-translucency opaque Material 3 Expressive tonal surfaces and clean `outlineVariant` borders while keeping frosted glass & specular rims strictly in Liquid Glass mode.
  - `c10e534` — `refactor(ui)`: deduplicate Home/Editor action routing, unify 48dp Material-ripple circular studio buttons, remove redundant portrait OCR chrome, and polish accessibility & empty states.
  - `c10d420` — `perf(core)`: introduce disk-backed LRU page thumbnail cache (`PageThumbnailCache` / `PageThumbnailHelper`), replace static `Activity` reference in `PdfPrintHelper` with `WeakReference`, and improve large-PDF memory stability.
  - `c10c318` — `feat(storage)`: migrate structured drafts/recents and preferences to Room/SQLite + Jetpack DataStore with process-death workspace restoration.
  - `c10b214` — `feat(settings)`: convert Studio Settings to a list-first category overview → detail experience and wire workspace rule buttons directly to full-screen rule-control studios.
  - `c10a104` — `feat(studio)`: redesign Page Organiser and Crop Studio in Material 3 Expressive & Liquid Glass and migrate all editors, settings, and dialogs to full-screen edge-to-edge studio shells.

## [v0.09]
- **Summary**: Material 3 Expressive (default) & Liquid Glass (optional) Home + Editor UIs, Experimental Settings tab preserving Classic UIs, calibrated spring motion physics with drag-to-reorder page thumbnails and reduced-motion support, crisp print-DPI PDF export & HD OCR reader (eliminating post-OCR blur), multi-pass hybrid OCR with native deskewing & adaptive binarization, enhanced Print Impact Studio, and large-text accessibility fixes.
- **Commits**:
  - `c09k942` — `feat(motion)`: refine Material 3 Expressive & Liquid Glass motion with calibrated spring physics, draw-phase tactile feedback, gliding active pills, continuous long-press drag-to-reorder page thumbnails, and system reduced-motion support.
  - `c09j918` — `fix(ui)`: verify and wire every bar customisation, imposition mode, Poster Grid configurator, paper/orientation picker, and workspace tool across all new UIs.
  - `c09i846` — `feat(editor)`: add optional Material 3 Expressive & Liquid Glass Editor Studio UI with floating header card, mode switcher, collapsible page strip, sheet pager pill, floating Swap action, and 2-row bottom tool dock.
  - `c09h804` — `feat(settings)`: preserve Classic Home & Editor UIs and add an Experimental tab in Studio Settings to toggle the new Home and Editor UIs independently.
  - `c09g715` — `fix(a11y)`: fix text & button spacing for large font scales across Analyse OCR, Software Update Center, and Release Notes & Commits, and refresh release documentation.
  - `c09f609` — `feat(ui)`: redesign Home Studio with Material 3 Expressive & Liquid Glass themes, custom hero banner, live stats sparkline, floating capsule dock, and one-tap theme switcher.
  - `c09e504` — `fix(pdf)`: fix post-OCR PDF blur with print-DPI export rasterization (`RENDER_MODE_FOR_PRINT`), 2600px HD OCR reader display, and lossless vector-PDF/text-edit draft persistence.
  - `c09d418` — `feat(ocr)`: add native `DocumentImageProcessor` with Otsu + Bradley integral-image thresholding and projection-profile deskewing.
  - `c09c312` — `feat(ocr)`: implement hybrid PDFBox vector coalescing, `3072px` overlapping HD tiles, rotation recovery, and telemetry controls.
  - `c09b205` — `fix(export)`: fix marks toggles, Portrait/Landscape split layout, and ML Kit fallback compatibility across devices.
  - `c09a102` — `feat(impact)`: enhance Print Impact & sustainability savings engine and bump release to `v0.09`.

## [v0.08 beta]
- **Summary**: Stability & concurrency hardening, performance optimization engine, safe PDF export/resource cleanup, Kotlin `2.4.21` / Material 3 `1.4.0` upgrade, and bug fixes.
- **Commits**:
  - `c08d421` — `fix(core)`: eliminate undo-after-Clear-All bitmap recycle crash, sync cropped orientation transforms, and serialize worker state commits.
  - `c08c312` — `fix(pdf)`: enforce `finally` resource cleanup across renderers, use temp-file atomic PDFBox post-processing, and guard empty exports.
  - `c08b208` — `perf(ui)`: optimize AGSL shaders, Compose draw loops, bulk auto-trim pixel scans, `LazyColumn` settings, and async startup.
  - `c08a104` — `chore(build)`: upgrade to Kotlin `2.4.21`, Java 21, Compose BOM `2026.04.01`, Material 3 `1.4.0`, and accelerate Gradle builds.

## [v0.07]
- **Summary**: Complete Landscape Studio reimagination across Workspace, Crop Studio, Export, OCR Reader, Settings, Storage, Metadata, Print, Page Organiser, Home Create, and Bar Customizer, plus Full Light contrast fixes and pure OLED black refinements.
- **Commits**:
  - `c07d410` — `feat(landscape)`: reimagine Workspace, Crop Studio, Export, OCR Reader, Settings, Storage, Metadata, Print, Organiser & Home Bar Customizer into multi-pane studio layouts.
  - `c07c305` — `fix(i18n)`: add full 10-language localization coverage for all landscape controls and v0.07 release notes.
  - `c07b201` — `fix(theme)`: refine Full Light white-theme contrast and pure OLED black mode across dialogs and buttons.

## [v0.06]
- **Summary**: Full Dark (OLED black `#000000`) & Full Light (`#FFFFFF`) modes with colorful icons/buttons, complete 10-language in-app localization & Arabic RTL, PDF Metadata Settings screen, data-clear persistent SAF folder backup/restore, expanded 9-color Custom Theme studio, and day/night adaptive launcher icon.
- **Commits**:
  - `c06e501` — `feat(icon)`: adapt launcher icon colors dynamically to system dark and light mode.
  - `c06d418` — `fix(i18n)`: localize every visible app string across all 10 languages with Arabic RTL layout.
  - `c06c309` — `feat(theme)`: add Full Dark (pure `#000000`) and Full Light (pure `#FFFFFF`) modes, universal theme propagation, and 9-color Custom Theme studio.
  - `c06b204` — `fix(backup)`: persist external SAF folder backup/restore visibility across app data clears.
  - `c06a101` — `feat(metadata)`: add dedicated PDF Metadata Settings screen for Title, Author, Keywords, and Subject.

## [v0.05]
- **Summary**: Material You default + Tonal Glow switch fix, external folder settings backup/restore, APK storage auto-prune (limit 3), reimagined Page Organiser & Customize Bars, borderless background-matched OCR, Add Page menu, new workspace top bar defaults, and 8-piece 8-Up icon.
- **Commits**:
  - `c05f412` — `feat(ocr)`: preserve original page look with seamless borderless background-matched text editing and Export rendering.
  - `c05e328` — `feat(workspace)`: add Scan/PDF/Image/Blank menu to Add Page, set new 6-item default top bar, remove Edit Pages, and draw 8-piece 8-Up icon.
  - `c05d219` — `refactor(ui)`: reimagine Page Organiser cards, Customize Bars preview/layout, Tonal Glow controls, and Storage APK controls.
  - `c05c114` — `feat(settings)`: add SAF external folder settings Backup & Restore, Storage APK 3-limit auto-cleanup, and Currency Cost Calculator sync.
  - `c05b008` — `fix(defaults)`: enable Material You wallpaper theme + Expand Final Page by default, fix Tonal Glow -> Material You toggle, and turn guides OFF by default.

## [v0.04]
- **Summary**: Simplified 3-step inline updater progress bar, Android 11+/MIUI package installer fix, and encrypted GitHub Secrets APK signing.
- **Commits**:
  - `c04a309` — `fix(updater)`: add Android 11+ `<queries>`, unwrap Activity launcher, and emit progress on Main thread.
  - `c04a204` — `refactor(updater)`: simplify `InAppUpdateDialog` with unified inline Download → Verify → Install progress bar.
  - `c04a102` — `chore(ci)`: switch GitHub Actions APK signing to encrypted secrets and ignore keystores in git.

## [v0.03]
- **Summary**: In-app updater permission & package conflict recovery, restored custom Home/Editor bars & full settings controls, and streamlined documentation.
- **Commits**:
  - `c03a408` — `fix(updater)`: add `REQUEST_INSTALL_PACKAGES`, pre-install APK/cert verification, and Downloads + clean-uninstall conflict recovery.
  - `c03a302` — `fix(ui)`: restore Home & Editor custom bars, Landscape Navigation Rail, and all hidden Studio Settings options.
  - `c03a205` — `docs(release)`: shorten repository and in-app docs for `v0.03`.

## [v0.02]
- **Summary**: Automatic in-app GitHub APK updater, 5-category Studio Settings split (`Customisation`, `App Settings`, `Imposition Settings`, `Storage`, `About`), and `SurfaceSyncGroup` optimization.
- **Commits**: `c02a401` (`updater`), `c02a318` (`release`), `c02a209` (`settings`), `c02a114` (`perf`), `c02a052` (`core`).

## [v0.01]
- **Summary**: Initial release with 3-tier Tonal Glow UI, 14 imposition layouts, ML Kit AI Scanner & Neural OCR, and dual update channels.
- **Commits**: `c01e402` (`channels`), `c01d319` (`theme`), `c01b204` (`scanner`), `c01a100` (`imposition`).
