#!/usr/bin/env bash
# Installer for Hyperion Control Termux TUI (Bubble Tea / Go)
# Usage (run in Termux as normal non-root user):
#   curl -fsSL https://raw.githubusercontent.com/ayankarmakar913/hyperion-manager/main/tui-go/install.sh | bash

set -euo pipefail

REPO_TARBALL="https://github.com/ayankarmakar913/hyperion-manager/archive/refs/heads/main.tar.gz"
INSTALL_DIR="$HOME/hyperion-ctl"
BIN_PATH="$INSTALL_DIR/hyperion-tui"

if [ "$(id -u)" -eq 0 ]; then
    echo "Warning: Running this installer as root is not recommended." >&2
    echo "         Run it as your normal Termux user so ~/hyperion-ctl and pkg work properly." >&2
fi

for tool in curl tar go; do
    if ! command -v "$tool" >/dev/null 2>&1; then
        pkg_name="$tool"
        [ "$tool" = "go" ] && pkg_name="golang"
        echo "Error: '$tool' is not installed. Run (as non-root Termux user):" >&2
        echo "  pkg update && pkg install $pkg_name" >&2
        exit 1
    fi
done

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

echo "Downloading hyperion-manager (tui-go)..."
curl -fsSL "$REPO_TARBALL" | tar -xz -C "$TMP_DIR"
SRC_DIR="$(find "$TMP_DIR" -maxdepth 2 -type d -name tui-go | head -n 1)"
if [ -z "$SRC_DIR" ] || [ ! -f "$SRC_DIR/go.mod" ]; then
    echo "Error: tui-go directory not found in downloaded archive." >&2
    exit 1
fi

mkdir -p "$INSTALL_DIR"
echo "Building hyperion-tui ($(go version | awk '{print $3, $4}'))..."
(
    cd "$SRC_DIR"
    go build -trimpath -ldflags="-s -w" -o "$TMP_DIR/hyperion-tui" ./cmd/hyperion-tui
)
chmod 755 "$TMP_DIR/hyperion-tui"
mv -f "$TMP_DIR/hyperion-tui" "$BIN_PATH"

PREFIX_ROOT="${PREFIX:-/data/data/com.termux/files/usr}"
PREFIX_BIN="$PREFIX_ROOT/bin"
WRAPPER="$PREFIX_BIN/hyperion-ctl"

if [ -d "$PREFIX_BIN" ] && [ -w "$PREFIX_BIN" ]; then
    cat > "$WRAPPER" <<WEOF
#!$PREFIX_ROOT/bin/bash
TERMUX_PREFIX="\${PREFIX:-$PREFIX_ROOT}"
TERMUX_HOME="\${HOME:-$HOME}"
export PATH="\$TERMUX_PREFIX/bin:/system/bin:/system/xbin:/sbin:/vendor/bin"
export PREFIX="\$TERMUX_PREFIX"
export LD_LIBRARY_PATH="\$TERMUX_PREFIX/lib\${LD_LIBRARY_PATH:+:\$LD_LIBRARY_PATH}"
export TERMINFO="\$TERMUX_PREFIX/share/terminfo"
export HOME="\$TERMUX_HOME"
export TERM="\${TERM:-xterm-256color}"
exec "\$TERMUX_HOME/hyperion-ctl/hyperion-tui" "\$@"
WEOF
    chmod 700 "$WRAPPER"
    CMD_INSTALLED="launcher ($WRAPPER)"
else
    CMD_INSTALLED="binary only ($BIN_PATH)"
fi

echo ""
echo "Installed Hyperion Bubble Tea TUI:"
echo "  Binary  : $BIN_PATH"
echo "  Command : $CMD_INSTALLED"
echo "  Run     : hyperion-ctl"

MISSING_PKGS=""
check_helper() {
    local bin="$1" pkg="$2"
    if ! command -v "$bin" >/dev/null 2>&1; then
        case " $MISSING_PKGS " in
            *" $pkg "*) ;;
            *) MISSING_PKGS="${MISSING_PKGS:+$MISSING_PKGS }$pkg" ;;
        esac
    fi
}

check_helper "ntfs-3g"    "ntfs-3g"
check_helper "mkfs.exfat" "exfatprogs"
check_helper "mkfs.vfat"  "dosfstools"
check_helper "mkfs.ext4"  "e2fsprogs"
check_helper "blkid"      "util-linux"
check_helper "mount.cifs" "cifs-utils"
check_helper "cryptsetup" "cryptsetup"

if [ -n "$MISSING_PKGS" ]; then
    echo ""
    echo "Optional filesystem/LUKS helpers not found. Install in non-root Termux:"
    echo "  pkg install $MISSING_PKGS"
fi
