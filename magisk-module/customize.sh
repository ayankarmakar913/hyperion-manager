#!/system/bin/sh
# Hyperion AutoMount - customize.sh

ui_print "****************************************"
ui_print "      Hyperion AutoMount v1.2.0"
ui_print "      by ayankarmakar913"
ui_print "****************************************"
ui_print "- Systemless SD/OTG auto-mount daemon"
ui_print "- Leaves vfat/exfat to Android vold"
ui_print "- LUKS2 hotplug detect + hot-unplug cleanup"
ui_print ""

ui_print "- Detected kernel filesystems:"
SUPPORTED=""
for fs in ntfs ext4 f2fs btrfs hfs hfsplus iso9660 udf squashfs; do
  if grep -qw "$fs" /proc/filesystems 2>/dev/null; then
    SUPPORTED="$SUPPORTED $fs"
  fi
done
if [ -n "$SUPPORTED" ]; then
  ui_print "  $SUPPORTED"
else
  ui_print "  (none matched /proc/filesystems; will check at boot)"
fi

if [ -x "$MODPATH/bin/cryptsetup" ] || \
   [ -x "/data/data/com.termux/files/usr/bin/cryptsetup" ] || \
   command -v cryptsetup >/dev/null 2>&1; then
  ui_print "- cryptsetup: detected"
else
  ui_print "- cryptsetup: not found (optional, needed for LUKS2)"
  ui_print "  Install in Termux: pkg install cryptsetup"
fi

# Install bundled Hyperion Manager APK if present
BUNDLED_APK="$MODPATH/apk/HyperionManager.apk"
if [ -f "$BUNDLED_APK" ]; then
  ui_print ""
  if [ "$BOOTMODE" = "true" ]; then
    ui_print "- Installing bundled Hyperion Manager APK..."
    TMP_APK="/data/local/tmp/HyperionManager.apk"
    cp -f "$BUNDLED_APK" "$TMP_APK"
    chmod 0644 "$TMP_APK"
    if pm install -r "$TMP_APK" >/dev/null 2>&1; then
      ui_print "  Hyperion Manager installed successfully."
      rm -rf "$MODPATH/apk"
    else
      ui_print "  pm install failed; will retry on next boot."
      touch "$MODPATH/.install_apk"
    fi
    rm -f "$TMP_APK"
  else
    ui_print "- Bundled APK detected (recovery mode)."
    ui_print "  Will auto-install Hyperion Manager on first boot."
    touch "$MODPATH/.install_apk"
  fi
else
  ui_print "- Mode: Standalone module (no APK bundled)"
fi

set_perm "$MODPATH/service.sh" 0 0 0755
set_perm "$MODPATH/uninstall.sh" 0 0 0755
if [ -d "$MODPATH/bin" ]; then
  set_perm_recursive "$MODPATH/bin" 0 0 0755 0755
fi
if [ -d "$MODPATH/lib" ]; then
  set_perm_recursive "$MODPATH/lib" 0 0 0755 0644
fi

ui_print ""
ui_print "- Log file: /data/local/tmp/hyperion-automount.log"
ui_print "- Mount path: /mnt/media_rw/<label_or_dev>"
ui_print "- Shortcut:   /sdcard/External/<label_or_dev>"
ui_print "- Done! Reboot to activate."
