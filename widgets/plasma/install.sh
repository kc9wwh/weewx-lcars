#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PKG_DIR="$SCRIPT_DIR/org.roskos.lcarsweather"
PKG_ID="org.roskos.lcarsweather"
TARGET_DIR="$HOME/.local/share/plasma/plasmoids/$PKG_ID"

if ! command -v kpackagetool6 >/dev/null 2>&1; then
  echo "Error: kpackagetool6 not found. KDE Plasma 6 is required." >&2
  exit 1
fi

if [[ "${1:-}" == "--uninstall" ]]; then
  if [[ -d "$TARGET_DIR" ]]; then
    kpackagetool6 -t Plasma/Applet -r "$PKG_ID"
    echo "Removed $PKG_ID from $TARGET_DIR"
  else
    echo "$PKG_ID is not installed."
  fi
  exit 0
fi

if [[ -d "$TARGET_DIR" ]]; then
  echo "Upgrading $PKG_ID..."
  kpackagetool6 -t Plasma/Applet -u "$PKG_DIR"
else
  echo "Installing $PKG_ID..."
  kpackagetool6 -t Plasma/Applet -i "$PKG_DIR"
fi

cat <<'EOF'

Installed LCARS Weather Console (org.roskos.lcarsweather).

How to add it on Bazzite / KDE Plasma 6:
  - Desktop: Right-click desktop -> Enter Edit Mode -> Add Widgets -> search "LCARS Weather Console"
  - Panel:   Right-click taskbar/panel -> Enter Edit Mode -> Add Widgets -> drag "LCARS Weather Console" onto the panel
  - Preview: plasmawindowed org.roskos.lcarsweather

Right-click the widget -> Configure LCARS Weather Console... to set your weewx-lcars URL (defaults to https://wx.roskos.me).
EOF
