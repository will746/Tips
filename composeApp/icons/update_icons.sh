#!/usr/bin/env bash
set -euo pipefail

DIR="$(cd "$(dirname "$0")" && pwd)"
SRC="$DIR/app_icon.png"
APP_DIR="$(cd "$DIR/.." && pwd)"

if [[ ! -f "$SRC" ]]; then
  echo "Missing source icon: $SRC" >&2
  exit 1
fi

# 1. macOS .icns
ICONSET="$DIR/Tips.iconset"
rm -rf "$ICONSET"
mkdir -p "$ICONSET"
for size in 16 32 128 256 512; do
  sips -z "$size" "$size" "$SRC" --out "$ICONSET/icon_${size}x${size}.png" >/dev/null
  double=$((size * 2))
  sips -z "$double" "$double" "$SRC" --out "$ICONSET/icon_${size}x${size}@2x.png" >/dev/null
done
iconutil -c icns "$ICONSET" -o "$DIR/tips.icns"
rm -rf "$ICONSET"

# 2. In-app Compose resource (256x256)
RES_DIR="$APP_DIR/src/commonMain/composeResources/drawable"
mkdir -p "$RES_DIR"
sips -z 256 256 "$SRC" --out "$RES_DIR/tips_icon.png" >/dev/null

# 3. Android launcher mipmaps
mkdir -p "$APP_DIR/src/androidMain/res/mipmap-xxxhdpi" "$APP_DIR/src/androidMain/res/mipmap-xxhdpi"
sips -z 192 192 "$SRC" --out "$APP_DIR/src/androidMain/res/mipmap-xxxhdpi/ic_launcher.png" >/dev/null
sips -z 144 144 "$SRC" --out "$APP_DIR/src/androidMain/res/mipmap-xxhdpi/ic_launcher.png" >/dev/null

echo "Updated tips.icns, tips_icon.png, and Android launcher icons from $SRC"
