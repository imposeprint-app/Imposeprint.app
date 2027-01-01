#!/usr/bin/env bash
set -euo pipefail

# Checks repository visibility (Private = Free Preview warning) and performs a
# best-effort check of gradle/actions documentation to flag if Enhanced Caching
# stops being free for public repositories BEFORE setup-gradle runs.

REPO_PRIVATE="${REPO_PRIVATE:-false}"
REPO_FULL_NAME="${GITHUB_REPOSITORY:-unknown/repo}"
SUMMARY_FILE="${GITHUB_STEP_SUMMARY:-/dev/null}"
POLICY_URLS=(
  "https://raw.githubusercontent.com/gradle/actions/main/README.md"
  "https://raw.githubusercontent.com/gradle/actions/main/docs/setup-gradle.md"
)
DOCS_HUMAN_URL="https://github.com/gradle/actions/blob/main/docs/setup-gradle.md"

{
  echo "### Gradle Enhanced Caching Policy Check"
  echo "- **Repository:** \`${REPO_FULL_NAME}\`"
} >> "$SUMMARY_FILE"

if [ "$REPO_PRIVATE" = "true" ]; then
  MSG="This repository is currently PRIVATE. gradle/actions/setup-gradle@v6 Enhanced Caching runs on Gradle's Free Preview tier on private repos and could become paid or usage-limited in the future. Switch to cache-provider: basic (MIT open-source, always free) if you want zero billing risk."
  echo "::warning title=Enhanced Caching: Private Repo (Free Preview)::${MSG}"
  {
    echo "- **Visibility:** \`private\`"
    echo "- **Tier:** Free Preview (may change in the future)"
    echo "- **Recommendation:** Review Gradle Enhanced Caching terms or switch \`cache-provider\` to \`basic\`."
  } >> "$SUMMARY_FILE"
else
  {
    echo "- **Visibility:** \`public\`"
    echo "- **Expected Tier:** Free for public repositories"
  } >> "$SUMMARY_FILE"
fi

# Best-effort live documentation check (no formal Gradle pricing API exists).
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

FETCHED_FILES=()
IDX=0
for URL in "${POLICY_URLS[@]}"; do
  IDX=$((IDX + 1))
  OUT="${TMP_DIR}/doc_${IDX}.md"
  if curl -fsSL --max-time 8 --retry 1 "$URL" -o "$OUT" 2>/dev/null; then
    if [ -s "$OUT" ]; then
      FETCHED_FILES+=("$OUT")
    fi
  fi
done

if [ "${#FETCHED_FILES[@]}" -eq 0 ]; then
  echo "::warning title=Enhanced Caching Policy Check Skipped::Could not fetch gradle/actions docs (network or rate-limit issue). Verify Enhanced Caching pricing manually at ${DOCS_HUMAN_URL}."
  echo "- **Pricing Check:** Skipped (official docs unreachable this run; verify manually at [gradle/actions docs](${DOCS_HUMAN_URL}))." >> "$SUMMARY_FILE"
  exit 0
fi

# Pass fetched file paths via argv so shell quoting can never break Python.
CHECK_RESULT=0
python3 - "${FETCHED_FILES[@]}" <<'PY' || CHECK_RESULT=$?
import re, sys

chunks = []
for path in sys.argv[1:]:
    with open(path, "r", encoding="utf-8", errors="ignore") as f:
        chunks.append(f.read())

raw = "\n".join(chunks)
text = re.sub(r"\s+", " ", raw).lower()

mentions_enhanced = ("enhanced caching" in text) or ("gradle-actions-caching" in text) or ("cache-provider" in text)
if not mentions_enhanced:
    # Docs structure changed significantly; don't silently assume free.
    print("CHANGED_DOCS")
    sys.exit(2)

# Explicit signals that Enhanced Caching is no longer free on public repositories.
paid_patterns = [
    r"no longer free",
    r"enhanced caching.{0,120}(requires a paid|is now paid|paid plan required|subscription required|billing required|no longer free)",
    r"gradle-actions-caching.{0,120}(requires a paid|is now paid|paid plan required|subscription required|billing required|no longer free)",
    r"public repositor(?:y|ies).{0,80}(no longer free|now paid|paid plan|requires a paid|subscription required|billing required|charge)",
]
for pat in paid_patterns:
    if re.search(pat, text):
        print(f"PAID_SIGNAL:{pat}")
        sys.exit(10)

# Still explicitly free for public repositories?
free_public_patterns = [
    r"free for (?:all )?public",
    r"public repositor(?:y|ies)[^.]{0,60}\bfree\b",
]
has_free_public = any(re.search(pat, text) for pat in free_public_patterns)

if has_free_public:
    print("FREE_PUBLIC_CONFIRMED")
    sys.exit(0)

# Docs still mention Enhanced Caching, but free-for-public wording disappeared.
print("FREE_PUBLIC_UNCONFIRMED")
sys.exit(3)
PY

case "$CHECK_RESULT" in
  0)
    echo "Enhanced Caching pricing check: official docs still indicate free for public repositories."
    echo "- **Pricing Check:** Passed — official docs still indicate Enhanced Caching is free for public repos." >> "$SUMMARY_FILE"
    ;;
  10)
    ERR="Gradle Enhanced Caching documentation indicates it may now require a paid plan or billing, even on public repositories. Stopping build BEFORE running setup-gradle@v6 to avoid unexpected charges. Review ${DOCS_HUMAN_URL} and consider switching cache-provider to 'basic' (MIT open-source, always free) or another caching action."
    echo "::error title=Enhanced Caching May Have Gone Paid::${ERR}"
    {
      echo "- **Pricing Check:** **STOPPED** — paid/billing wording detected in official docs."
      echo "- **Action Required:** Review [gradle/actions docs](${DOCS_HUMAN_URL}) and switch to \`cache-provider: basic\` or an alternative before re-enabling Enhanced Caching."
    } >> "$SUMMARY_FILE"
    exit 1
    ;;
  2)
    echo "::warning title=Enhanced Caching Docs Changed::Could not locate Enhanced Caching pricing wording in fetched gradle/actions docs (structure may have changed). Check ${DOCS_HUMAN_URL} manually."
    echo "- **Pricing Check:** Warning — fetched docs changed structure; verify manually at [gradle/actions docs](${DOCS_HUMAN_URL})." >> "$SUMMARY_FILE"
    ;;
  3)
    ERR="Could not confirm 'free for public repositories' wording for Enhanced Caching in gradle/actions docs. Stopping build BEFORE running setup-gradle@v6 so you can verify pricing at ${DOCS_HUMAN_URL} and decide whether to switch to cache-provider: basic."
    echo "::error title=Enhanced Caching Free Tier Unconfirmed::${ERR}"
    {
      echo "- **Pricing Check:** **STOPPED** — 'free for public repositories' wording was not found in official docs."
      echo "- **Action Required:** Verify pricing at [gradle/actions docs](${DOCS_HUMAN_URL}) or switch to \`cache-provider: basic\`."
    } >> "$SUMMARY_FILE"
    exit 1
    ;;
  *)
    echo "::warning title=Enhanced Caching Check Error::Policy check exited with unexpected code ${CHECK_RESULT}; verify ${DOCS_HUMAN_URL} manually."
    echo "- **Pricing Check:** Warning — unexpected exit code \`${CHECK_RESULT}\`; verify manually at [gradle/actions docs](${DOCS_HUMAN_URL})." >> "$SUMMARY_FILE"
    ;;
esac
