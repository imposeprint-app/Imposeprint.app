# Third-Party Licenses & Acknowledgements — ImposePrint (v0.98)

This document acknowledges the external runtime libraries, build toolchains, and CI/CD actions used to build and release **ImposePrint** (`v0.98`), developed through AI-generated implementations using **Google AI Studio** from human-provided prompts and instructions.

> **Important Notice on Ownership & Terms:** External libraries, SDKs, and CI tools listed below remain the intellectual property of their respective authors and maintainers under each component's own license or terms of service. Inclusion of these dependencies does **not** assign ownership of third-party software, Google's AI models, or AI-generated outputs to the project initiator. See also [DISCLAIMER.md](../DISCLAIMER.md), [SECURITY.md](../SECURITY.md), and [CI & Release Documentation](CI_AND_RELEASE.md).

## 1. Included App Libraries & Dependencies (Bundled / Used by APK)

| Library | Version | Author / Maintainer | Applicable Upstream License / Terms | Role in Application |
| :--- | :--- | :--- | :--- | :--- |
| Kotlin & Jetpack Compose Compiler | `2.4.21` | JetBrains s.r.o. & Kotlin Foundation | Apache License 2.0 | Language toolchain & Compose compiler |
| AndroidX Core KTX | `1.18.0` | Google LLC / AOSP | Apache License 2.0 | Core Android compatibility & FileProvider |
| AndroidX Lifecycle (Runtime & ViewModel Compose) | `2.10.0` | Google LLC / AOSP | Apache License 2.0 | Lifecycle-aware coroutines & state |
| AndroidX Activity Compose | `1.13.0` | Google LLC / AOSP | Apache License 2.0 | Edge-to-edge, SAF pickers & BackHandler |
| Jetpack Compose BOM & Material 3 (incl. Window Size Class) | `2026.04.01` | Google LLC / AOSP | Apache License 2.0 | Declarative UI, adaptive layouts & M3 tokens |
| Material Icons Core | `1.7.8` | Google LLC / AOSP | Apache License 2.0 | Standard Material vector iconography |
| Navigation Compose | `2.9.7` | Google LLC / AOSP | Apache License 2.0 | Navigation infrastructure |
| Coil Compose | `3.4.0` | Coil Contributors | Apache License 2.0 | Asynchronous image decoding & caching |
| Haze (`haze`, `haze-blur`, `haze-glass`) | `2.2.0` | Chris Banes & Haze Contributors | Apache License 2.0 | Live blur & glass backdrop effects |
| PDFBox-Android | `2.0.27.0` | Tom Roush & Apache Software Foundation | Apache License 2.0 | Vector PDF parsing & imposition writing |
| Google ML Kit Text Recognition | `16.0.1` | Google LLC | Apache License 2.0 | Offline optical character recognition |
| Google ML Kit Document Scanner (Play Services) | `16.0.0` | Google LLC | Google APIs / Android SDK Terms of Service | Camera document scan & perspective cleanup |
| JUnit 4 (Unit Tests only) | `4.13.2` | JUnit Team | Eclipse Public License 1.0 | Local JVM unit test framework |

## 2. Build Toolchain & GitHub Actions CI/CD (Not Bundled in APK)

These tools run only during compilation, testing, packaging, and GitHub release publishing. They are **not** shipped inside the compiled Android APK.

| Tool / Action | Version | Author / Maintainer | Applicable Upstream License / Terms | Role in CI / Release Pipeline |
| :--- | :--- | :--- | :--- | :--- |
| Gradle | `9.3.1` | Gradle Inc. | Apache License 2.0 | Build automation & task caching |
| Android Gradle Plugin (AGP) | `9.1.1` | Google LLC | Apache License 2.0 | Android compilation, R8 shrinking & packaging |
| Android SDK Platform & Build-Tools | API `37` / `36.0.0` | Google LLC | Android SDK License Agreement | Android compile SDK, `zipalign` & `apksigner` |
| Eclipse Temurin JDK | `21` | Eclipse Foundation (Adoptium) | GPLv2 with Classpath Exception | Java runtime for Gradle, Kotlin & `keytool` |
| `actions/checkout` | `v6` | GitHub Inc. | MIT License | Repository checkout in CI |
| `actions/setup-java` | `v5` | GitHub Inc. | MIT License | Provision JDK 21 on runner |
| `actions/cache` | `v6` | GitHub Inc. | MIT License | Cache missing Android SDK platform package |
| `actions/upload-artifact` | `v6` | GitHub Inc. | MIT License | Upload CI APK artifact (`build-apk.yml`) |
| `softprops/action-gh-release` | `v3` | Doug Tangren & Contributors | MIT License | Publish GitHub Release & release assets |
| `gradle/actions/setup-gradle` (core action) | `v6` | Gradle Inc. | MIT License | Gradle setup & build-time summary reporting |
| `gradle-actions-caching` (Enhanced Caching) | bundled with `setup-gradle@v6` | Gradle Inc. | **Proprietary** (Gradle Terms of Use incl. Safe Harbor clause) | Fine-grained, deduplicated Gradle cache (free for public repos; Free Preview on private repos; MIT `cache-provider: basic` available as fallback) |

- **Enhanced Caching Notice:** `gradle-actions-caching` is closed-source proprietary software governed by Gradle's Terms of Use. It is currently free for public repositories and in Free Preview for private repositories. Gradle claims no ownership over cached code or artifacts (Safe Harbor clause). Our workflows include `.github/scripts/check-gradle-cache-policy.sh` to warn when the repo is private and halt before `setup-gradle@v6` runs if official documentation indicates Enhanced Caching is no longer free for public repositories.
- Upstream license texts and service terms remain governed by their respective maintainers and organizations.
- Google AI Studio and underlying AI models remain subject to Google's applicable terms and policies.
