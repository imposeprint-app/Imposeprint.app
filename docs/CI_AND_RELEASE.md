# CI & Release Pipeline Documentation

This document describes the automated GitHub Actions build, testing, caching, and release workflows for **ImposePrint**. No secrets, passwords, tokens, or signing keys are stored in this repository or documented here.

## Workflows

### 1. `.github/workflows/build-apk.yml` — Build Android APK & Run Tests
- **Triggers:** `push` and `pull_request` on `main`/`master`, plus manual `workflow_dispatch` (with an optional `verify_release_signing` flag).
- **Concurrency:** Cancels superseded runs on the same branch/ref.
- **Permissions:** `contents: read` (least privilege).
- **Output:** Uploads a single unified APK artifact (`ImposePrint-v<versionName>.apk`) using `compression-level: 0` (APKs are already ZIP-compressed) with 14-day retention.
- **Signing fallback:** If release signing secrets are incomplete (and `verify_release_signing` is not set to `true`), packages a debug-signed fallback APK with a visible warning.

### 2. `.github/workflows/publish-release.yml` — Publish GitHub Release
- **Triggers:** Tag pushes matching `v*`, or manual `workflow_dispatch` (optional `tag_name` and `is_prerelease` inputs).
- **Concurrency:** Never cancels an in-progress release run.
- **Permissions:** `contents: write` (required to create releases and upload assets).
- **Release rules:**
  - Validates the tag version format and automatically classifies pre-release markers (`alpha`, `beta`, `rc`, `pre`, `nightly`, `dev`, `preview`, `canary`).
  - Extracts matching notes from `CHANGELOG.md` and writes `APK SHA-256: \`<hash>\`` in the format expected by the in-app updater.
  - Uploads `ImposePrint-<tag>.apk` and `ImposePrint-<tag>.apk.sha256`.
  - Fails immediately if any required signing secret is missing (never publishes a debug-signed public release).

## Performance Optimizations

1. **Single Gradle Invocation:** Runs `:app:testDebugUnitTest :app:assembleRelease` together in one Gradle call with `--no-daemon --build-cache --configuration-cache` instead of booting Gradle and the Kotlin daemon twice.
2. **Gradle Enhanced Caching (`gradle/actions/setup-gradle@v6`):** Uses `cache-provider: enhanced` for fine-grained, deduplicated Gradle cache storage and automatic stale-entry cleanup. In `build-apk.yml`, pull requests run with `cache-read-only: true` so PRs cannot overwrite the main cache.
3. **Runner-Aware CPU & Memory Tuning:** Reads the runner's CPU core count (`nproc`) and memory (`/proc/meminfo`) to size `--max-workers`, Gradle heap, and Kotlin daemon heap dynamically without altering local `gradle.properties` defaults:
   - Runners with `>= 12 GB` RAM: Gradle `-Xmx4096m` (Metaspace `768m`), Kotlin `-Xmx3072m`.
   - Smaller runners (`< 12 GB` RAM): Gradle `-Xmx3072m` (Metaspace `512m`), Kotlin `-Xmx2048m`.
4. **Dynamic Android SDK Resolution & Caching:** Reads `compileSdk` from `app/build.gradle.kts`, checks both `android-<sdk>` and `android-<sdk>.0` directories (symlinking `.0` when present), caches missing platforms via `actions/cache@v6`, reuses preinstalled `apksigner`/`zipalign` paths, and falls back to a warning if `sdkmanager` cannot locate the package so AGP can resolve it during the build.
5. **Streamlined Signing & Packaging:** Verifies keystore access and alias existence in a single `keytool` call on the happy path (running a second diagnostic call only if verification fails), writes `.sha256` files in one hash pass, and avoids re-compressing APKs during artifact upload.

## Automated Cache Visibility & Pricing Guardrail

Before `gradle/actions/setup-gradle@v6` executes, both workflows run `.github/scripts/check-gradle-cache-policy.sh`:

- **Private repository alert:** Reads `github.event.repository.private`. If the repository is set to **private**, emits a warning annotation and Job Summary notice explaining that Enhanced Caching uses Gradle's **Free Preview** tier on private repos.
- **Public-repo paid-tier guardrail:** Performs a best-effort check of Gradle's official `gradle/actions` markdown docs (`README.md` and `docs/setup-gradle.md`):
  - If explicit paid/billing wording appears, or if the "free for public repositories" confirmation disappears while Enhanced Caching is still documented, the script emits an `::error::` annotation, writes a Job Summary report, and **exits with code 1 before `setup-gradle@v6` runs**.
  - If the docs are temporarily unreachable or restructured, it emits a warning so transient network errors do not break releases.
- **Limitations:** Gradle does not publish a machine-readable pricing API; this check monitors official docs on a best-effort basis. Review Gradle release notes before upgrading `setup-gradle` major versions.
- **Always-free fallback:** Switch `cache-provider: enhanced` to `cache-provider: basic` in both workflow files to use the 100% MIT open-source wrapper over GitHub's native `actions/cache`.

## Required Repository Secrets (Names Only)

Configure these values strictly inside **GitHub Settings → Secrets and variables → Actions** — never commit keystores, passwords, or secrets into source control:

- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_KEYSTORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

The built-in `GITHUB_TOKEN` provided automatically by GitHub Actions is used by `softprops/action-gh-release@v3` to publish releases.

## Third-Party Licensing & Terms

All external libraries, JDK/SDK toolchains, GitHub Actions, and proprietary `gradle-actions-caching` terms used by this pipeline are disclosed in [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
