# Hyperion Manager

A lightweight, root-only Android companion app written from scratch for **Hyperion Kernel** on Xiaomi Redmi 7 / Y3 (`onclite` / `onc`, SDM632).

Focused strictly on **3 tabs** for kernel capabilities that Android Settings and standard kernel managers (SmartPack / FKM / EXKM) do not cover:

1. **Drives & Filesystems (bypass Android `vold`)**
   - Auto-detect external SD cards (`mmcblk1*`) and USB OTG disks (`sd*`)
   - Hard-block internal/protected devices (`mmcblk0*`, `dm-*`, `zram*`, `ram*`, `loop*`, `nbd*`, `mtd*`)
   - Mount / unmount (with confirmation + optional lazy `umount -l`) / format (`exFAT`, `NTFS`/`ntfs-3g`, `ext4`, `F2FS`, `BTRFS`, `HFS`/`HFS+`, `ISO9660`, `UDF`, `vfat`)
   - Safety guard: formatting refuses internal/mounted devices and requires typing `FORMAT`
   - Network shares: `CIFS`/`SMB` (masked password) and `NFS` mount/unmount
   - Helper binary checker (`ntfs-3g`, `mkfs.exfat`, `mount.cifs`, `blkid`, etc.) with Termux install guidance
2. **USB HID Gadget (`configfs`)**
   - Status view for `configfs`, `UDC`, active gadget, and `/dev/hidg0` / `/dev/hidg1`
   - Clean enable/disable for virtual USB keyboard (`hid.usb0`, 63B boot descriptor) and mouse (`hid.usb1`, 52B boot descriptor)
3. **Diagnostics**
   - Read-only `/proc/config.gz` check for Hyperion features (BakaSU, SuSFS, NoMount, DroidSpaces, WireGuard, filesystems, USB/input, TCP congestion algos) + live runtime nodes
   - Scan USB devices, unbound interfaces, network interfaces (Ethernet/Wi-Fi/WWAN), `/dev/ttyACM*`, `/dev/input/js*`, and recent `dmesg` firmware warnings

> Deliberately excludes CPU/GPU clocks, governors, I/O schedulers, zRAM, VM/sysctl, TCP congestion editing, KCAL, Backlight Dimmer, Sound Control, Adreno Idler, Boeffla Wakelock Blocker, and WireGuard tunnel setup.

## Tech Stack

- Kotlin + Jetpack Compose + Material 3 (dark theme, `minSdk 26`, `targetSdk 35`)
- [`topjohnwu/libsu`](https://github.com/topjohnwu/libsu) (`6.0.0`) for persistent root shell execution (`FLAG_MOUNT_MASTER`, works with Magisk / KernelSU / BakaSU)
- Built exclusively via GitHub Actions (`.github/workflows/build.yml`) with Gradle caching

## Building & Downloads

- Download built APKs from the **Actions** tab artifacts (or **Releases** on version tags `v*`).
- Optional release signing uses repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Without those secrets, CI builds an installable debug APK.
