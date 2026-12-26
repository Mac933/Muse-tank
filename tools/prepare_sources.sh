#!/usr/bin/env bash
# Fetches the original TankzorsPro sources (GPLv3) and overlays this repo's
# modernized files on top. Binary assets and bundled jars stay upstream;
# everything changed for this version lives in this repository as text.
set -euo pipefail

UPSTREAM_REPO="https://github.com/CyanogenMod13/TankzorsPro.git"
UPSTREAM_COMMIT="035e8f518d6191de63213e15a3fcb987b87455f0"

cd "$(dirname "$0")/.."
ROOT="$(pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

echo "Cloning upstream TankzorsPro @ $UPSTREAM_COMMIT"
git clone --quiet "$UPSTREAM_REPO" "$TMP/upstream"
git -C "$TMP/upstream" checkout --quiet "$UPSTREAM_COMMIT"

# Copy upstream tree (without its VCS data and heavy unrelated files),
# then restore this repo's tracked files over it.
rsync -a \
  --exclude '.git' \
  --exclude '.github' \
  --exclude '*.pptx' \
  --exclude 'libgdx.png' \
  --exclude 'preview' \
  --exclude 'editor' \
  --exclude 'binary_editor' \
  --exclude 'local.properties' \
  "$TMP/upstream/" "$ROOT/"

git -C "$ROOT" checkout -- .
echo "Sources prepared in $ROOT"

# Workaround: android-actions/setup-android@v3 (next steps) installs the
# 'tools' SDK package by default, but Google removed it from the SDK
# repository, so that step fails before Gradle runs. Pre-create a local
# 'tools' package in the SDK so sdkmanager sees it as already installed.
# Remove once the workflow pins packages: platform-tools.
if [ "${CI:-}" = "true" ] && [ -n "${ANDROID_HOME:-}" ]; then
  (
    set +e
    mkdir -p "$ANDROID_HOME/tools"
    cat > "$ANDROID_HOME/tools/source.properties" <<'EOF'
Pkg.UserSrc=false
Pkg.Revision=26.1.1
EOF
    cat > "$ANDROID_HOME/tools/package.xml" <<'EOF'
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<ns2:repository xmlns:ns2="http://schemas.android.com/repository/android/common/02" xmlns:ns3="http://schemas.android.com/repository/android/generic/01" xmlns:ns4="http://schemas.android.com/repository/android/sys-img2/01" xmlns:ns5="http://schemas.android.com/sdk/android/repo/addon2/01" xmlns:ns6="http://schemas.android.com/sdk/android/repo/repository2/01">
  <license id="android-sdk-license" type="text"/>
  <localPackage path="tools" obsolete="false">
    <type-details xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:type="ns6:genericDetailsType"/>
    <revision><major>26</major><minor>1</minor><micro>1</micro></revision>
    <display-name>Android SDK Tools</display-name>
    <uses-license ref="android-sdk-license"/>
  </localPackage>
</ns2:repository>
EOF
    echo "::notice::STAGE fake tools package created in $ANDROID_HOME"
  ) || true
fi

echo "::notice::STAGE prepare_sources done"
