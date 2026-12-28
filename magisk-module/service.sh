#!/system/bin/sh
# Hyperion AutoMount - service.sh
# Apply-on-boot + hotplug external drive auto-mounter + LUKS2 detector (Android 13-17)
# Works standalone OR paired with Hyperion Manager.

MODDIR="${0%/*}"
export PATH="$MODDIR/bin:/data/data/com.termux/files/usr/bin:/system/xbin:/system/bin:/sbin:/vendor/bin:$PATH"
TERMUX_LIB="/data/data/com.termux/files/usr/lib"

LOG="/data/local/tmp/hyperion-automount.log"
PIDFILE="/data/local/tmp/hyperion-automount.pid"
MOUNT_BASE="/mnt/media_rw"
LINK_BASE="/sdcard/External"
STATE_DIR="/data/local/tmp/hyperion-automount-state"
LUKS_STATE_DIR="/data/local/tmp/hyperion-luks-state"
LUKS_PROMPTED_DIR="/data/local/tmp/hyperion-luks-prompted"
STATE_JSON="/data/adb/hyperion-ctl/state.json"
APP_PKG="io.github.ayankarmakar913.hyperion"
UNLOCK_ACT="$APP_PKG/.luks.UnlockLuksActivity"
ACTION_RCV="$APP_PKG/.luks.LuksActionReceiver"
POLL_INTERVAL=3

# Prevent duplicate instances
if [ -f "$PIDFILE" ]; then
  OLD_PID="$(cat "$PIDFILE" 2>/dev/null)"
  if [ -n "$OLD_PID" ] && kill -0 "$OLD_PID" 2>/dev/null; then
    exit 0
  fi
fi
echo "$$" > "$PIDFILE"

mkdir -p "$STATE_DIR" "$LUKS_STATE_DIR" "$LUKS_PROMPTED_DIR"

log() {
  # Rotate log if > 256 KB
  if [ -f "$LOG" ] && [ "$(wc -c < "$LOG" 2>/dev/null || echo 0)" -gt 262144 ]; then
    tail -n 200 "$LOG" > "${LOG}.tmp" 2>/dev/null && mv -f "${LOG}.tmp" "$LOG"
  fi
  echo "$(date '+%Y-%m-%d %H:%M:%S') [$$] $*" >> "$LOG"
}

app_installed() {
  pm path "$APP_PKG" >/dev/null 2>&1
}

run_cryptsetup() {
  if [ -x "$MODDIR/bin/cryptsetup" ]; then
    "$MODDIR/bin/cryptsetup" "$@"
  elif [ -x "/data/data/com.termux/files/usr/bin/cryptsetup" ]; then
    LD_LIBRARY_PATH="$TERMUX_LIB${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}" \
      /data/data/com.termux/files/usr/bin/cryptsetup "$@"
  else
    cryptsetup "$@"
  fi
}

sanitize_name() {
  echo "$1" | tr -c 'A-Za-z0-9._-' '_' | sed 's/^_*//;s/_*$//'
}

fs_in_kernel() {
  grep -qw "$1" /proc/filesystems 2>/dev/null
}

is_mounted() {
  local dev="$1"
  grep -q "^${dev} " /proc/mounts 2>/dev/null
}

automount_enabled() {
  # Default enabled when state.json is missing or key is absent
  [ -f "$STATE_JSON" ] || return 0
  if grep -Eq '"automount"[[:space:]]*:[[:space:]]*false' "$STATE_JSON" 2>/dev/null; then
    return 1
  fi
  return 0
}

get_blkid_field() {
  local dev="$1" field="$2" val=""
  if command -v blkid >/dev/null 2>&1; then
    val="$(blkid -s "$field" -o value "$dev" 2>/dev/null | head -n 1)"
    if [ -z "$val" ]; then
      val="$(blkid "$dev" 2>/dev/null | sed -n "s/.*${field}=\"\([^\"]*\)\".*/\1/p" | head -n 1)"
    fi
  fi
  echo "$val"
}

install_bundled_apk_if_needed() {
  local apk="$MODDIR/apk/HyperionManager.apk"
  [ -f "$MODDIR/.install_apk" ] && [ -f "$apk" ] || return 0
  local tmp="/data/local/tmp/HyperionManager.apk"
  cp -f "$apk" "$tmp" && chmod 0644 "$tmp"
  if pm install -r "$tmp" >/dev/null 2>&1; then
    log "Installed bundled Hyperion Manager APK on boot."
    rm -f "$MODDIR/.install_apk"
    rm -rf "$MODDIR/apk"
  else
    log "WARN: Failed to install bundled Hyperion Manager APK on boot."
  fi
  rm -f "$tmp"
}

handle_luks_partition() {
  local dev="$1" uuid="$2"
  local base_dev="${dev##*/}"
  local key="$uuid"
  [ -z "$key" ] && key="$base_dev"

  # Already unlocked/tracked?
  if [ -f "${LUKS_STATE_DIR}/${key}" ]; then
    local mapped_name
    mapped_name="$(cut -d'|' -f3 "${LUKS_STATE_DIR}/${key}" 2>/dev/null)"
    if [ -n "$mapped_name" ] && [ -e "/dev/mapper/${mapped_name}" ]; then
      return 0
    fi
    rm -f "${LUKS_STATE_DIR}/${key}"
  fi

  # Already prompted for this plug-in session?
  if [ -f "${LUKS_PROMPTED_DIR}/${key}" ]; then
    local prev_dev
    prev_dev="$(cut -d'|' -f1 "${LUKS_PROMPTED_DIR}/${key}" 2>/dev/null)"
    if [ "$prev_dev" = "$dev" ] || [ -b "$prev_dev" ]; then
      return 0
    fi
  fi

  echo "${dev}|${uuid}" > "${LUKS_PROMPTED_DIR}/${key}"

  if app_installed; then
    log "LUKS DETECTED $dev uuid=${uuid:-unknown} -> prompting Hyperion Manager"
    if ! am start -n "$UNLOCK_ACT" \
        --es device "$dev" \
        --es uuid "$uuid" \
        -f 0x10000000 >/dev/null 2>&1; then
      log "LUKS am start blocked/failed for $dev; sending notification broadcast"
    fi
    am broadcast -n "$ACTION_RCV" \
      -a "${APP_PKG}.ACTION_LUKS_DETECTED" \
      --es device "$dev" \
      --es uuid "$uuid" >/dev/null 2>&1 || true
  else
    log "LUKS DETECTED $dev uuid=${uuid:-unknown} (Hyperion Manager not installed; standalone mode)"
    cmd notification post -S bigtext -t "Encrypted Drive Detected" "hyperion_luks_${key}" \
      "LUKS2 partition $base_dev detected. Unlock with hyperion-ctl or Termux cryptsetup, or install Hyperion Manager." \
      >/dev/null 2>&1 || true
  fi
}

mount_partition() {
  local dev="$1"
  local base_dev="${dev##*/}"

  if is_mounted "$dev"; then
    return 0
  fi

  local fstype label uuid name mnt_opts mnt_dir link_path
  fstype="$(get_blkid_field "$dev" TYPE)"
  [ -z "$fstype" ] && return 0

  case "$fstype" in
    crypto_LUKS|crypt_LUKS)
      uuid="$(get_blkid_field "$dev" UUID)"
      handle_luks_partition "$dev" "$uuid"
      return 0
      ;;
  esac

  # Leave vfat/exfat to Android vold, and skip network/swap
  case "$fstype" in
    vfat|fat|fat16|fat32|msdos|exfat|cifs|smbfs|nfs|nfs4|swap)
      return 0
      ;;
  esac

  case "$fstype" in
    ntfs)
      fs_in_kernel ntfs || { log "SKIP $dev: ntfs not in /proc/filesystems"; return 0; }
      mnt_opts="rw,noatime,umask=0000,utf8"
      ;;
    ext4)
      fs_in_kernel ext4 || return 0
      mnt_opts="rw,noatime,nodev,nosuid"
      ;;
    f2fs)
      fs_in_kernel f2fs || return 0
      mnt_opts="rw,noatime,nodev,nosuid"
      ;;
    btrfs)
      fs_in_kernel btrfs || { log "SKIP $dev: btrfs not in /proc/filesystems"; return 0; }
      mnt_opts="rw,noatime,compress=zstd"
      ;;
    hfs)
      fs_in_kernel hfs || { log "SKIP $dev: hfs not in /proc/filesystems"; return 0; }
      mnt_opts="ro,noatime"
      ;;
    hfsplus)
      fs_in_kernel hfsplus || { log "SKIP $dev: hfsplus not in /proc/filesystems"; return 0; }
      mnt_opts="ro,noatime"
      ;;
    iso9660)
      fs_in_kernel iso9660 || { log "SKIP $dev: iso9660 not in /proc/filesystems"; return 0; }
      mnt_opts="ro,noatime"
      ;;
    udf)
      fs_in_kernel udf || { log "SKIP $dev: udf not in /proc/filesystems"; return 0; }
      mnt_opts="ro,noatime"
      ;;
    squashfs)
      fs_in_kernel squashfs || { log "SKIP $dev: squashfs not in /proc/filesystems"; return 0; }
      mnt_opts="ro,noatime"
      ;;
    *)
      return 0
      ;;
  esac

  label="$(get_blkid_field "$dev" LABEL)"
  name="$(sanitize_name "$label")"
  [ -z "$name" ] && name="$base_dev"

  mnt_dir="${MOUNT_BASE}/${name}"
  link_path="${LINK_BASE}/${name}"

  if [ -d "$mnt_dir" ] && grep -q " ${mnt_dir} " /proc/mounts 2>/dev/null; then
    name="${base_dev}"
    mnt_dir="${MOUNT_BASE}/${name}"
    link_path="${LINK_BASE}/${name}"
  fi

  mkdir -p "$mnt_dir" "$LINK_BASE"

  if mount -t "$fstype" -o "$mnt_opts" "$dev" "$mnt_dir" 2>>"$LOG"; then
    ln -sfn "$mnt_dir" "$link_path" 2>/dev/null || true
    echo "${dev}|${mnt_dir}|${link_path}|${fstype}" > "${STATE_DIR}/${base_dev}"
    log "MOUNTED $dev ($fstype) -> $mnt_dir [link: $link_path] opts=$mnt_opts"
  else
    case "$fstype" in
      ntfs|ext4|f2fs|btrfs)
        if mount -t "$fstype" -o "ro,noatime" "$dev" "$mnt_dir" 2>>"$LOG"; then
          ln -sfn "$mnt_dir" "$link_path" 2>/dev/null || true
          echo "${dev}|${mnt_dir}|${link_path}|${fstype}" > "${STATE_DIR}/${base_dev}"
          log "MOUNTED (ro fallback) $dev ($fstype) -> $mnt_dir [link: $link_path]"
          return 0
        fi
        ;;
    esac
    rmdir "$mnt_dir" 2>/dev/null || true
    log "FAILED $dev ($fstype) -> $mnt_dir"
  fi
}

cleanup_removed() {
  local sf line dev mnt_dir link_path fstype uuid mapper key

  for sf in "$STATE_DIR"/*; do
    [ -f "$sf" ] || continue
    line="$(cat "$sf" 2>/dev/null)"
    dev="$(echo "$line" | cut -d'|' -f1)"
    mnt_dir="$(echo "$line" | cut -d'|' -f2)"
    link_path="$(echo "$line" | cut -d'|' -f3)"
    fstype="$(echo "$line" | cut -d'|' -f4)"

    if [ ! -b "$dev" ]; then
      umount -l "$mnt_dir" 2>/dev/null || true
      rm -f "$link_path" 2>/dev/null || true
      rmdir "$mnt_dir" 2>/dev/null || true
      rm -f "$sf"
      log "UNMOUNTED (removed) $dev ($fstype) from $mnt_dir"
    fi
  done

  for sf in "$LUKS_STATE_DIR"/*; do
    [ -f "$sf" ] || continue
    key="${sf##*/}"
    line="$(cat "$sf" 2>/dev/null)"
    dev="$(echo "$line" | cut -d'|' -f1)"
    uuid="$(echo "$line" | cut -d'|' -f2)"
    mapper="$(echo "$line" | cut -d'|' -f3)"
    mnt_dir="$(echo "$line" | cut -d'|' -f4)"
    link_path="$(echo "$line" | cut -d'|' -f5)"

    if [ ! -b "$dev" ]; then
      sync 2>/dev/null || true
      [ -n "$mnt_dir" ] && umount -l "$mnt_dir" 2>/dev/null || true
      [ -n "$link_path" ] && rm -f "$link_path" 2>/dev/null || true
      [ -n "$mnt_dir" ] && rmdir "$mnt_dir" 2>/dev/null || true
      [ -n "$mapper" ] && run_cryptsetup close "$mapper" 2>/dev/null || true
      rm -f "$sf" "${LUKS_PROMPTED_DIR}/${key}"
      if app_installed; then
        am broadcast -n "$ACTION_RCV" \
          -a "${APP_PKG}.ACTION_LUKS_CLEANED" \
          --es uuid "$uuid" \
          --es mapper "$mapper" >/dev/null 2>&1 || true
      fi
      log "LUKS UNMOUNTED/CLOSED (hot-unplug) dev=$dev mapper=$mapper mnt=$mnt_dir"
    fi
  done

  for pf in "$LUKS_PROMPTED_DIR"/*; do
    [ -f "$pf" ] || continue
    dev="$(cut -d'|' -f1 "$pf" 2>/dev/null)"
    if [ -n "$dev" ] && [ ! -b "$dev" ]; then
      uuid="$(cut -d'|' -f2 "$pf" 2>/dev/null)"
      rm -f "$pf"
      if app_installed; then
        am broadcast -n "$ACTION_RCV" \
          -a "${APP_PKG}.ACTION_LUKS_CLEANED" \
          --es uuid "$uuid" >/dev/null 2>&1 || true
      fi
      log "LUKS prompt marker cleared (unplugged) $dev"
    fi
  done
}

# Wait until Android finishes booting
while [ "$(getprop sys.boot_completed)" != "1" ]; do
  sleep 2
done
sleep 5

install_bundled_apk_if_needed

log "Hyperion AutoMount v1.2.0 started (apply-on-boot + hotplug + LUKS2)"

while true; do
  if [ -f "$MODDIR/disable" ] || [ -f "$MODDIR/remove" ]; then
    log "Module disabled/removed, exiting"
    rm -f "$PIDFILE"
    exit 0
  fi

  cleanup_removed

  if automount_enabled; then
    for dev in /dev/block/mmcblk1p* /dev/block/sd[a-z][0-9]*; do
      [ -b "$dev" ] || continue
      mount_partition "$dev"
    done
  fi

  sleep "$POLL_INTERVAL"
done
