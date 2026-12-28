#!/usr/bin/env bash
# Auto-installer for Hyperion Control Termux TUI (hyperion_ctl.py)
# Usage (run in Termux as normal non-root user):
#   curl -fsSL https://raw.githubusercontent.com/ayankarmakar913/hyperion-manager/main/tui/install-tui.sh | bash

set -euo pipefail

RAW_URL="https://raw.githubusercontent.com/ayankarmakar913/hyperion-manager/main/tui/hyperion_ctl.py"
INSTALL_DIR="$HOME/hyperion-ctl"
TARGET="$INSTALL_DIR/hyperion_ctl.py"

if [ "$(id -u)" -eq 0 ]; then
    echo "Warning: Running this installer as root is not recommended." >&2
    echo "         Run it as your normal Termux user so ~/hyperion-ctl and pkg work properly." >&2
fi

if ! command -v curl >/dev/null 2>&1; then
    echo "Error: curl is not installed. Run (as non-root Termux user):" >&2
    echo "  pkg update && pkg install curl" >&2
    exit 1
fi

if ! command -v python3 >/dev/null 2>&1; then
    echo "Error: python3 is not installed. Run (as non-root Termux user):" >&2
    echo "  pkg update && pkg install python" >&2
    exit 1
fi

mkdir -p "$INSTALL_DIR"
TMP_FILE="$(mktemp "$INSTALL_DIR/.hyperion_ctl.XXXXXX")"
trap 'rm -f "$TMP_FILE"' EXIT

echo "Downloading hyperion_ctl.py -> $TARGET"
curl -fsSL "$RAW_URL" -o "$TMP_FILE"
chmod +x "$TMP_FILE"
mv -f "$TMP_FILE" "$TARGET"
trap - EXIT

python3 -m py_compile "$TARGET"

PREFIX_ROOT="${PREFIX:-/data/data/com.termux/files/usr}"
PREFIX_BIN="$PREFIX_ROOT/bin"
WRAPPER="$PREFIX_BIN/hyperion-ctl"
CMD_INSTALLED=""

if [ -d "$PREFIX_BIN" ] && [ -w "$PREFIX_BIN" ]; then
    cat > "$WRAPPER" <<EOF
#!$PREFIX_ROOT/bin/bash
TERMUX_PREFIX="\${PREFIX:-$PREFIX_ROOT}"
TERMUX_HOME="\${HOME:-$HOME}"
TERM_VAL="\${TERM:-xterm-256color}"
EXTRA_ARGS=""
for arg in "\$@"; do
    printf -v esc '%q' "\$arg"
    EXTRA_ARGS="\$EXTRA_ARGS \$esc"
done
exec su -c "export PATH='\$TERMUX_PREFIX/bin:/system/bin:/system/xbin:/sbin:/vendor/bin' PREFIX='\$TERMUX_PREFIX' LD_LIBRARY_PATH='\$TERMUX_PREFIX/lib' TERMINFO='\$TERMUX_PREFIX/share/terminfo' HOME='\$TERMUX_HOME' TERM='\$TERM_VAL'; exec '\$TERMUX_PREFIX/bin/python3' '$TARGET'\$EXTRA_ARGS"
EOF
    chmod 700 "$WRAPPER"
    CMD_INSTALLED="launcher ($WRAPPER)"
else
    BASHRC="$HOME/.bashrc"
    ALIAS_LINE="alias hyperion-ctl='su -c \"export PATH='\''$PREFIX_ROOT/bin:/system/bin:/system/xbin:/sbin:/vendor/bin'\'' PREFIX='\''$PREFIX_ROOT'\'' LD_LIBRARY_PATH='\''$PREFIX_ROOT/lib'\'' TERMINFO='\''$PREFIX_ROOT/share/terminfo'\'' HOME='\''$HOME'\'' TERM='\''\${TERM:-xterm-256color}'\''; exec '\''$PREFIX_ROOT/bin/python3'\'' '\''$TARGET'\''\"'"
    touch "$BASHRC"
    if ! grep -Fq "alias hyperion-ctl=" "$BASHRC"; then
        printf '\n# Hyperion Kernel Termux TUI\n%s\n' "$ALIAS_LINE" >> "$BASHRC"
    fi
    CMD_INSTALLED="alias in $BASHRC (restart Termux or run: source ~/.bashrc)"
fi

echo ""
echo "Installed Hyperion Control TUI:"
echo "  Script  : $TARGET"
echo "  Command : $CMD_INSTALLED"
echo ""
echo "Run it with:"
echo "  hyperion-ctl"
echo "or directly:"
echo "  su -c \"export PATH='$PREFIX_ROOT/bin:/system/bin:/system/xbin' PREFIX='$PREFIX_ROOT' LD_LIBRARY_PATH='$PREFIX_ROOT/lib' TERMINFO='$PREFIX_ROOT/share/terminfo' HOME='$HOME' TERM='\${TERM:-xterm-256color}'; exec '$PREFIX_ROOT/bin/python3' '$TARGET'\""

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
    echo "Optional filesystem/LUKS helpers not found."
    echo "To install them, run as your regular non-root Termux user:"
    echo "  pkg install $MISSING_PKGS"
fi
