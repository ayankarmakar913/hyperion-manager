#!/system/bin/sh
# Hyperion AutoMount - uninstall.sh

MODDIR="${0%/*}"
export PATH="$MODDIR/bin:/data/data/com.termux/files/usr/bin:/system/xbin:/system/bin:/sbin:/vendor/bin:$PATH"
TERMUX_LIB="/data/data/com.termux/files/usr/lib"

PIDFILE="/data/local/tmp/hyperion-automount.pid"
STATE_DIR="/data/local/tmp/hyperion-automount-state"
LUKS_STATE_DIR="/data/local/tmp/hyperion-luks-state"
LUKS_PROMPTED_DIR="/data/local/tmp/hyperion-luks-prompted"
LINK_BASE="/sdcard/External"
LOG="/data/local/tmp/hyperion-automount.log"

if [ -f "$PIDFILE" ]; then
  PID="$(cat "$PIDFILE" 2>/dev/null)"
  if [ -n "$PID" ]; then
    kill "$PID" 2>/dev/null || true
  fi
  rm -f "$PIDFILE"
fi

if [ -d "$STATE_DIR" ]; then
  for sf in "$STATE_DIR"/*; do
    [ -f "$sf" ] || continue
    line="$(cat "$sf" 2>/dev/null)"
    mnt_dir="$(echo "$line" | cut -d'|' -f2)"
    link_path="$(echo "$line" | cut -d'|' -f3)"
    [ -n "$mnt_dir" ] && umount -l "$mnt_dir" 2>/dev/null || true
    [ -n "$link_path" ] && rm -f "$link_path" 2>/dev/null || true
    [ -n "$mnt_dir" ] && rmdir "$mnt_dir" 2>/dev/null || true
  done
  rm -rf "$STATE_DIR"
fi

if [ -d "$LUKS_STATE_DIR" ]; then
  for sf in "$LUKS_STATE_DIR"/*; do
    [ -f "$sf" ] || continue
    line="$(cat "$sf" 2>/dev/null)"
    mapper="$(echo "$line" | cut -d'|' -f3)"
    mnt_dir="$(echo "$line" | cut -d'|' -f4)"
    link_path="$(echo "$line" | cut -d'|' -f5)"
    [ -n "$mnt_dir" ] && umount -l "$mnt_dir" 2>/dev/null || true
    [ -n "$link_path" ] && rm -f "$link_path" 2>/dev/null || true
    [ -n "$mnt_dir" ] && rmdir "$mnt_dir" 2>/dev/null || true
    if [ -n "$mapper" ]; then
      if [ -x "/data/data/com.termux/files/usr/bin/cryptsetup" ]; then
        LD_LIBRARY_PATH="$TERMUX_LIB${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}" \
          /data/data/com.termux/files/usr/bin/cryptsetup close "$mapper" 2>/dev/null || true
      else
        cryptsetup close "$mapper" 2>/dev/null || true
      fi
    fi
  done
  rm -rf "$LUKS_STATE_DIR"
fi

rm -rf "$LUKS_PROMPTED_DIR"
rmdir "$LINK_BASE" 2>/dev/null || true
rm -f "$LOG" "${LOG}.tmp"
