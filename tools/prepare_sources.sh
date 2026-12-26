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

# Temporary CI diagnostics: marker proving this step ran and CI can push.
# Remove once the build is green.
if [ "${CI:-}" = "true" ]; then
  (
    set +e
    HEAD_SHA="$(git -C "$ROOT" rev-parse HEAD)"
    echo "prepare_sources completed at $(date -u +%FT%TZ) for $HEAD_SHA" > "$ROOT/ci-failure.txt"
    git -C "$ROOT" config user.email 'ci@muse-tank.local'
    git -C "$ROOT" config user.name 'CI diagnostics'
    git -C "$ROOT" checkout -B ci-logs
    git -C "$ROOT" add -f ci-failure.txt
    git -C "$ROOT" commit -qm 'CI marker: prepare_sources completed'
    git -C "$ROOT" push -f origin ci-logs
    git -C "$ROOT" checkout -f "$HEAD_SHA"
  ) || true
fi
