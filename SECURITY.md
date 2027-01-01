# Security Policy & Independent Inspection

## AI-Generated Software Disclosure

This application was created using AI-generated code and implementations. Its development was guided entirely through human-provided prompts, instructions and feature requirements. The project initiator did not manually write the application's code.

AI-generated software can contain errors, vulnerabilities, unexpected behaviour and compatibility issues. Although the application may undergo testing and improvements, its correctness and security cannot be guaranteed.

No manual line-by-line security audit by professional security engineers is claimed or guaranteed.

## Welcome to Independent Security Inspection

Users, security researchers, and reviewers are explicitly welcome to inspect this application and its artifacts independently:

- **Scan the APK** using antivirus or endpoint protection software.
- **Submit the APK** to reputable malware-analysis services (such as VirusTotal or similar analyzers).
- **Inspect the GitHub source code** in this repository.
- **Examine application permissions and dependencies** in `app/src/main/AndroidManifest.xml`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, and [Third-Party Licenses & Acknowledgements](docs/THIRD_PARTY_LICENSES.md).
- **Inspect CI/CD build and release automation** in `.github/workflows/`, `.github/scripts/check-gradle-cache-policy.sh`, and [CI & Release Pipeline Documentation](docs/CI_AND_RELEASE.md) (all release signing credentials are stored exclusively in GitHub Actions Secrets, never in this repository).
- **Conduct independent static, dynamic, or network security reviews.**

## Reporting Security or Suspicious Behavior Issues

If anything suspicious, potentially malicious, or unexpected is discovered in the source code, build artifacts, permissions, or runtime behaviour, please report it directly to the project initiator through the official GitHub repository:

- Open an issue or report in the official GitHub repository: `https://github.com/imposeprint-app/Imposeprint.app` (the active official ImposePrint repository).

All legitimate reports should be investigated and addressed by guiding follow-up fixes or updates as appropriate.
