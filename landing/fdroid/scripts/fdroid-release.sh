#!/usr/bin/env bash
set -euo pipefail

# Regenerates the self-hosted F-Droid index for a GitHub release.
# Usage: ./landing/fdroid/scripts/fdroid-release.sh <versionName> <versionCode>

VERSION_NAME="${1:?versionName required}"
VERSION_CODE="${2:?versionCode required}"

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
APP_ID="com.tdvorak.nothingmodes"
APK_NAME="nothing-modes-v${VERSION_NAME}.apk"
APK_URL="https://github.com/Dvorinka/Nothing_Modes/releases/download/v${VERSION_NAME}/${APK_NAME}"

cd "$REPO_ROOT"

if ! command -v fdroid >/dev/null 2>&1; then
  echo "fdroidserver not found. Install it first:"
  echo "  pip install fdroidserver"
  exit 1
fi

mkdir -p "unsigned"

echo "Downloading release APK (arm64-v8a canonical asset)..."
curl -L --fail -o "unsigned/${APK_NAME}" "$APK_URL"
SIZE=$(stat -c%s "unsigned/${APK_NAME}" 2>/dev/null || stat -f%z "unsigned/${APK_NAME}")
if [ "$SIZE" -ge 30000000 ]; then
  echo "Release APK is ${SIZE} bytes, above the 30 MB budget" >&2
  exit 1
fi

# The APK is already release-signed. Place it where fdroid update will find it.
mkdir -p "repo"
cp "unsigned/${APK_NAME}" "repo/${APP_ID}_${VERSION_CODE}.apk"

if [ ! -f keystore.p12 ]; then
    echo "Missing stable F-Droid repo signing key (keystore.p12)."
    echo "Refusing to create a throwaway key: clients pin the repo certificate."
    exit 1
fi

# apksigner lets fdroid verify modern APKs; fall back if it cannot be found.
if command -v apksigner >/dev/null 2>&1; then
    export PATH="$(dirname "$(command -v apksigner)"):$PATH"
fi

echo "Updating F-Droid index..."
fdroid update

echo "Cleaning up downloaded APK (kept out of git)..."
rm -f "unsigned/${APK_NAME}"

echo "Done. Commit the generated index files and deploy the landing site."
