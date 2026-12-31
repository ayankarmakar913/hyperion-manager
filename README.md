# Hyperion Manager & Hyperion AutoMount

A lightweight, root-only Android companion app (**Hyperion Manager**) and systemless Magisk/KernelSU/BakaSU auto-mount module (**Hyperion AutoMount**) for **Hyperion Kernel** on Xiaomi Redmi 7 / Y3 (`onclite` / `onc`, SDM632).

## Choose How You Want to Run It

Every GitHub Actions run (and `v*` release) builds **all 3 artifacts at once** so you can use them together or independently:

| Artifact | Includes | Best For |
| :--- | :--- | :--- |
| **`HyperionManager-APK`** | Standalone Android app | Using the app without any Magisk module |
| **`HyperionAutoMount-Standalone`** | Magisk module only (no APK) | Headless auto-mount + hot-unplug cleanup (works with `hyperion-ctl` or Termux) |
| **`HyperionAutoMount-Bundled`** | Magisk module + Hyperion Manager APK | One-flash setup (auto-installs the app during flash or on first boot) |

## Hyperion Manager (3 Tabs)

1. **Drives & Filesystems (bypass Android `vold`)**
   - Auto-detect external SD cards (`mmcblk1*`) and USB OTG disks (`sd*`); hard-block internal devices (`mmcblk0*`, `dm-*`, `zram*`, `ram*`, `loop*`, `nbd*`, `mtd*`)
   - Mount / unmount (with confirmation + optional lazy `umount -l`) / format (`FORMAT` typed confirmation)
   - **LUKS2 Encrypted Drives:** secure stdin passphrase pop-up (`su -mm` → `cryptsetup open --key-file -`), pre-flight `cryptsetup` check, persistent **Lock & Eject** notification
   - Network shares: `CIFS`/`SMB` (masked password) and `NFS`
   - Built-in **SAF `DocumentsProvider`** synced via `/data/adb/hyperion-ctl/state.json` (`"saf_roots"`)
   - Shared **Hyperion Auto-Mount** switch synced via `/data/adb/hyperion-ctl/state.json` (`"automount"`)
2. **USB HID Gadget (`configfs`)**
   - Clean toggle rows for virtual keyboard (`hid.usb0`, 63B boot descriptor) and mouse (`hid.usb1`, 52B boot descriptor)
3. **Diagnostics**
   - Collapsible `/proc/config.gz`, USB/network, ACM/gamepads, and firmware warning cards

> Deliberately excludes CPU/GPU clocks, governors, I/O schedulers, zRAM, VM/sysctl, TCP congestion editing, KCAL, Backlight Dimmer, Sound Control, Adreno Idler, Boeffla Wakelock Blocker, and WireGuard tunnel setup.

## Hyperion AutoMount (`magisk-module/`)

- Auto-mounts `ntfs`, `ext4`, `f2fs`, `btrfs`, `hfs`, `hfsplus`, `iso9660`, `udf`, and `squashfs` to `/mnt/media_rw/<label_or_dev>` with `/sdcard/External/<label_or_dev>` symlinks.
- Leaves `vfat` and `exfat` untouched so Android `vold` handles them normally.
- Detects `crypto_LUKS` dynamically by `blkid` `TYPE` / `UUID` (never hardcoded to `/dev/block/sdd3`). Prompts Hyperion Manager when installed, or posts a fallback notification in standalone mode.
- Runs automatic hot-unplug cleanup (`sync`, `umount -l`, symlink/dir removal, `cryptsetup close`).

### `cryptsetup` Bundled (No Termux Required)

Both Magisk module zips (**Standalone** and **Bundled**) include a self-contained **`arm64-v8a` `cryptsetup 2.8.6`** binary and its 11 shared libraries (`magisk-module/bin/` + `magisk-module/lib/`), so LUKS2 unlocking works out of the box even without Termux installed.

Resolution order:
1. `/data/adb/modules/hyperion-automount/bin/cryptsetup` (bundled with the module)
2. `/data/data/com.termux/files/usr/bin/cryptsetup` (fallback if using app without module)
3. `cryptsetup` in `PATH`

### Termux TUI — Bubble Tea (`tui-go/`)

A native Go Termux TUI built with [Bubble Tea](https://github.com/charmbracelet/bubbletea), [Lip Gloss](https://github.com/charmbracelet/lipgloss), and [Bubbles](https://github.com/charmbracelet/bubbles), offering all 5 tabs (`Home`, `Drives`, `USB HID`, `Diagnostics`, `Settings`) with keyboard and mouse/touch support. It shares `/data/adb/hyperion-ctl/state.json` with **Hyperion Manager**.

Install as your regular non-root Termux user:

```bash
pkg update && pkg install curl tar golang
curl -fsSL https://raw.githubusercontent.com/ayankarmakar913/hyperion-manager/main/tui-go/install.sh | bash
```

Optional filesystem / LUKS2 helpers (the installer reports any missing ones):

```bash
pkg install ntfs-3g exfatprogs dosfstools e2fsprogs util-linux cifs-utils cryptsetup
```

Run and CLI options:

```bash
hyperion-ctl                 # Launch TUI (Home tab)
hyperion-ctl --tab drives    # Start on home|drives|hid|diag|settings
hyperion-ctl --no-mouse      # Disable mouse/touch events
hyperion-ctl --export-diag   # Export full diagnostics ZIP and exit
hyperion-ctl --version       # Show version
```

Keybindings: `1`–`5` / `Tab` / `←` `→` switch tabs · `↑` `↓` / `j` `k` move & scroll · `Enter` / `Space` toggle or open · `d` drive details/format · `x` remove SAF root · `/` filter kernel config flags · `m` missing/OFF only · `r` refresh & re-check root · `Esc` close modal · `q` quit.

### Legacy Python Termux TUI (`tui/`)

The previous curses-based Python TUI (`tui/hyperion_ctl.py`) remains available:

```bash
curl -fsSL https://raw.githubusercontent.com/ayankarmakar913/hyperion-manager/main/tui/install-tui.sh | bash
```

## Signing & Builds

Built exclusively via GitHub Actions (`.github/workflows/build.yml`) with a persistent release signing keystore stored in repository secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).
