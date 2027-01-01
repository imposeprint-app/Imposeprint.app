# ImposePrint • v0.98 Stable

[![Release](https://img.shields.io/badge/Version-0.98%20stable-brightgreen.svg)](CHANGELOG.md)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-green.svg)](https://developer.android.com)
[![Built With](https://img.shields.io/badge/Built%20With-Google%20AI%20Studio-orange.svg)](DISCLAIMER.md)

Offline Android multi-format document imposition, **Built-In Floating Glass Print Station & Wi-Fi Printer Scanner**, **Google ML Kit** camera scanning, and vector PDF prepress studio for Android phones, foldables, and tablets.

---

## Development Origin & Ownership

This application was **developed entirely through AI using Google AI Studio** rather than traditional manual programming:

- **Project Initiator:** Provided prompts, instructions, requirements, and feature ideas; defined the application's desired functionality and design direction; and guided the AI through iterative improvements. The project initiator did **not** write the source code manually.
- **Development Tool:** **Google AI Studio** and the AI models used to generate the application's code and implementations from those instructions.
- **Third-Party Contributors:** Authors and maintainers of external libraries, SDKs, and dependencies used by the project.

Ownership and licensing of Google's AI models, AI-generated outputs, and external third-party libraries are **not** automatically attributed to the project initiator and remain governed by their respective applicable terms. See [Third-Party Licenses & Acknowledgements](docs/THIRD_PARTY_LICENSES.md) and [DISCLAIMER.md](DISCLAIMER.md).

## AI-Generated Software Disclosure

> This application was created using AI-generated code and implementations. Its development was guided entirely through human-provided prompts, instructions and feature requirements. The project initiator did not manually write the application's code.
>
> AI-generated software can contain errors, vulnerabilities, unexpected behaviour and compatibility issues. Although the application may undergo testing and improvements, its correctness and security cannot be guaranteed.

## Core Features
- **Built-In Floating Glass Print Station & Live Telemetry**: Direct background IPP/IPPS printing with TOFU TLS certificate pinning (or handoff to installed Android Print Services), per-printer capability scanning (duplex, color, Draft/Normal/Best DPI), live **Ink & Toner level meters**, **Paper Tray status chips**, **Busy/Sleep/Attention indicators**, brand-specific error diagnostics, Print Queue job cancellation & reprint/share actions, and per-draft saved print settings.
- **Wi-Fi Printer Scanner (eSCL) + Phone Camera Scanner**: Choose between **Phone Camera** (ML Kit `SCANNER_MODE_FULL`) or **Wi-Fi Printer Scanner** (Flatbed & ADF, Draft/Normal/Best DPI, automatic deskewing & scanner-lid shadow cleanup, cancel confirmation) from the editor.
- **Multi-Format Document Import & Export Studio**: Import PDFs, DOCX (`.docx`/`.doc`), Slide Decks (`.pptx`/`.ppt`), Spreadsheets (`.xlsx`), OpenDocument (`.odt`/`.odp`), RTF, HTML, CSV, Markdown, TXT, gallery photos, and scans — and export imposed sheets to **PDF, JPG, PNG, WebP, DOCX, PPTX, or TXT** with zero-permission MediaStore Quick Save (`Pictures/ImposePrint` & `Downloads/ImposePrint`).
- **True-Vector PDF Engine & Imposition Suite**: PDFBox Form XObject vector imposition (`VectorPdfWriter`) preserving fonts, vector paths, and shared streams across Saddle-Stitch booklets (creep compensation), 4/8-page Mini-Zines, `1-Up`–`16-Up` grids, `N×M` custom matrices, Cut-Stack, Step & Repeat, Poster Tiling, full-screen rule studios, **PDF Metadata Settings**, and Print Impact calculations.
- **Material 3 Expressive, Adaptive Palettes, Blur & Live Tonal Glow**: Edge-to-edge UI supporting built-in and custom palettes (independent Light/Dark variants and WCAG 2.2 adaptive foreground contrast), optional live blur, customizable Background Infographics with live Tonal Glow, small-screen & tablet landscape layouts, interactive Quick Guide, and 10 in-app languages (with Arabic RTL).
- **Hybrid OCR, Organiser & Crop Studio**: Native projection-profile deskewing + Otsu/Bradley adaptive binarization, hybrid PDFBox + HD tile OCR, synchronized rotation across previews/Crop Studio/export, disk-backed LRU thumbnail caching, and Room/SQLite + DataStore persistence.
- **In-App GitHub Updater & Release Ledger**: Separated **Stable Build** (default) and **Beta / Pre-release** channels on `imposeprint-app/Imposeprint.app` with semver comparison, startup update notification, resumable APK download → SHA-256 & signature verification → install flow, conflict recovery, and release history.

## Build
```bash
gradle assembleRelease
```
Outputs the release APK to `app/build/outputs/apk/release/app-release.apk`.

## Disclaimer Summary

The project initiator does not guarantee that this application will work flawlessly on every device, operating system, document, or printer. To the fullest extent permitted by applicable law, the project initiator disclaims responsibility for damage or loss arising from application use, including mobile phones, tablets, devices, documents, PDFs, images, files, printers, connected equipment, data loss, document corruption, printing errors, software incompatibilities, and unexpected behaviour. **Always keep backups of important documents.** Nothing in this disclaimer excludes liability that cannot legally be excluded. See [DISCLAIMER.md](DISCLAIMER.md) for the full notice.

## Independent Security Inspection & Reporting

Users are explicitly welcome to inspect this application independently:
- Scan the APK using antivirus software or submit it to reputable malware-analysis services.
- Inspect the GitHub source code, `AndroidManifest.xml` permissions, and Gradle dependencies.
- Conduct independent security reviews.

If you find anything suspicious, potentially malicious, or unexpected, please report it directly to the project initiator through the official GitHub repository. All legitimate reports will be investigated. See [SECURITY.md](SECURITY.md) for details.

## Documentation & Notices
- [User Guide](docs/USER_GUIDE.md)
- [Disclaimer & AI Disclosure](DISCLAIMER.md)
- [Security & Independent Inspection](SECURITY.md)
- [Third-Party Licenses & Acknowledgements](docs/THIRD_PARTY_LICENSES.md)
- [CI & Release Pipeline](docs/CI_AND_RELEASE.md)
- [Changelog](CHANGELOG.md)
