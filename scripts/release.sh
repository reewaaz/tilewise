#!/usr/bin/env bash
# Build, verify and publish a Tilewise release to GitHub Releases.
# Mirrors scripts/release.ps1. Requires an authenticated `gh` CLI and a configured release keystore
# (keystore.properties in the repo root, or TILEWISE_KEYSTORE* environment variables).
set -euo pipefail

SKIP_BUILD=0
SKIP_TESTS=0
REPO="reewaaz/tilewise"
for arg in "$@"; do
  case "$arg" in
    --skip-build) SKIP_BUILD=1 ;;
    --skip-tests) SKIP_TESTS=1 ;;
    --repo=*) REPO="${arg#*=}" ;;
    *) echo "Unknown option: $arg" >&2; exit 2 ;;
  esac
done

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

VERSION="$(grep -m1 'versionName = ' app/build.gradle.kts | sed -E 's/.*"([^"]+)".*/\1/')"
VERSION_CODE="$(grep -m1 'versionCode = ' app/build.gradle.kts | sed -E 's/[^0-9]*([0-9]+).*/\1/')"
TAG="v$VERSION"
ASSET="tilewise-$VERSION.apk"
echo "Tilewise $VERSION (versionCode $VERSION_CODE) -> $REPO $TAG"

if [ "$SKIP_BUILD" -eq 0 ]; then
  TASKS=(":app:assembleRelease")
  if [ "$SKIP_TESTS" -eq 0 ]; then TASKS=(":app:testDebugUnitTest" ":app:lintDebug" "${TASKS[@]}"); fi
  echo "Running ./gradlew ${TASKS[*]}"
  ./gradlew "${TASKS[@]}"
fi

APK="app/build/outputs/apk/release/app-release.apk"
[ -f "$APK" ] || { echo "Release APK not found at $APK. Run without --skip-build first." >&2; exit 1; }
if [ ! -f keystore.properties ] && [ -z "${TILEWISE_KEYSTORE:-}" ]; then
  echo "No release keystore configured. Create keystore.properties or set TILEWISE_KEYSTORE* environment variables first." >&2
  exit 1
fi

STAGE="$(mktemp -d)"
trap 'rm -rf "$STAGE"' EXIT
cp "$APK" "$STAGE/$ASSET"
SHA="$(sha256sum "$STAGE/$ASSET" | cut -d ' ' -f 1)"
SIZE="$(stat -c%s "$STAGE/$ASSET" 2>/dev/null || stat -f%z "$STAGE/$ASSET")"
COMMIT="$(git rev-parse --short HEAD 2>/dev/null || echo local)"

NOTES="release-notes/$TAG.md"
[ -f "$NOTES" ] || { printf 'Tilewise %s\n\nBuilt from commit %s.\n' "$VERSION" "$COMMIT" > "$STAGE/notes-src.md"; NOTES="$STAGE/notes-src.md"; }
{
  cat "$NOTES"
  printf '\n\n---\nAPK: `%s`  \nSize: %s bytes  \nSHA-256: `%s`  \nBuilt from commit %s.\n' "$ASSET" "$SIZE" "$SHA" "$COMMIT"
} > "$STAGE/release-body.md"

if gh release view "$TAG" --repo "$REPO" >/dev/null 2>&1; then
  echo "Release $TAG exists; replacing APK and notes."
  gh release upload "$TAG" "$STAGE/$ASSET" --repo "$REPO" --clobber
  gh release edit "$TAG" --repo "$REPO" --notes-file "$STAGE/release-body.md" --latest
else
  gh release create "$TAG" "$STAGE/$ASSET" --repo "$REPO" --title "Tilewise $VERSION" --notes-file "$STAGE/release-body.md" --latest
fi

echo ""
echo "Published $TAG : https://github.com/$REPO/releases/tag/$TAG"
echo "APK     : $ASSET ($SIZE bytes)"
echo "SHA-256 : $SHA"
