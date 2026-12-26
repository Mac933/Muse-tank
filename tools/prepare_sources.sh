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
# repository, so that step fails before Gradle runs. The action uses an
# existing cmdline-tools/16.0/bin/sdkmanager if present, so install a
# wrapper there that drops the 'tools' argument and delegates to the real
# sdkmanager. Remove once the workflow pins packages: platform-tools.
if [ "${CI:-}" = "true" ]; then
  (
    set +e
    SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
    if [ -n "$SDK_ROOT" ] && [ -x "$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager" ]; then
      mkdir -p "$SDK_ROOT/cmdline-tools/16.0/bin"
      cat > "$SDK_ROOT/cmdline-tools/16.0/bin/sdkmanager" <<'WRAPPER'
#!/bin/bash
# Drop the removed 'tools' package, delegate everything else.
args=()
for a in "$@"; do
  [ "$a" = "tools" ] || args+=("$a")
done
if [ ${#args[@]} -eq 0 ]; then
  echo "sdkmanager wrapper: nothing to install (tools package removed upstream)"
  exit 0
fi
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
exec "$SCRIPT_DIR/../../latest/bin/sdkmanager" "${args[@]}"
WRAPPER
      chmod +x "$SDK_ROOT/cmdline-tools/16.0/bin/sdkmanager"
      echo "::notice::STAGE sdkmanager wrapper installed in $SDK_ROOT"
    fi
  ) || true
fi

echo "::notice::STAGE prepare_sources done"
