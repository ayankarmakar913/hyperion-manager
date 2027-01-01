# Hyperion Manager & Hyperion AutoMount

A lightweight, root-only Android companion app (**Hyperion Manager**), systemless Magisk/KernelSU/BakaSU auto-mount module (**Hyperion AutoMount**), and native Go Termux TUI (**`hyperion-ctl`**).

## Choose How You Want to Run It

Every GitHub Actions run (and `v*` release) builds **all 3 artifacts at once** so you can use them together or independently:

| Artifact | Includes | Best For |
| :--- | :--- | :--- |
| **`HyperionManager-APK`** | Standalone Android app | Using the app without any Magisk module |
| **`HyperionAutoMount-Standalone`** | Magisk module only (no APK) | Headless auto-mount + hot-unplug cleanup (works with `hyperion-ctl` or Termux) |
| **`HyperionAutoMount-Bundled`** | Magisk module + Hyperion Manager APK | One-flash setup (auto-installs the app during flash or on first boot) |

### Download the App or Module

1. Open the [Releases page](https://github.com/ayankarmakar913/hyperion-manager/releases).
   - **Stable** builds use regular releases (`v1.x.x` or higher).
   - **Beta** builds use pre-releases (`v0.x.x` or tags with `-`).
   - Built-in update checks stay locked to the channel you installed (**Stable** only checks Stable releases; **Beta** only checks Pre-releases).
2. Download the file you want (and its matching `.sha256` file if you want to verify integrity):
   - `HyperionManager-<tag>-release.apk` — install like a normal APK and grant root access when prompted.
   - `hyperion-automount-<tag>.zip` — flash in Magisk / KernelSU / BakaSU, then reboot.
   - `hyperion-automount-bundled-<tag>.zip` — flash in Magisk / KernelSU / BakaSU to install both the module and the app, then reboot.

## Hyperion Manager (5 Tabs)

1. **Home**
   - Collapsible device, OS, kernel, and root environment details.
2. **Drives & Filesystems (bypass Android `vold`)**
   - Auto-detect external SD cards (`mmcblk1*`) and USB OTG disks (`sd*`); hard-block internal devices (`mmcblk0*`, `dm-*`, `zram*`, `ram*`, `loop*`, `nbd*`, `mtd*`)
   - Mount / unmount (with confirmation + optional lazy `umount -l`) / format (`FORMAT` typed confirmation)
   - **LUKS2 Encrypted Drives:** secure stdin passphrase pop-up (`su -mm` → `cryptsetup open --key-file -`), pre-flight `cryptsetup` check, persistent **Lock & Eject** notification
   - Network shares: `CIFS`/`SMB` (masked password) and `NFS`
   - Built-in **SAF `DocumentsProvider`** synced via `/data/adb/hyperion-ctl/state.json` (`"saf_roots"`)
   - Shared **Hyperion Auto-Mount** switch synced via `/data/adb/hyperion-ctl/state.json` (`"automount"`)
3. **USB HID Gadget (`configfs`)**
   - Toggle rows for virtual keyboard (`hid.usb0`, 63B boot descriptor) and mouse (`hid.usb1`, 52B boot descriptor)
4. **Diagnostics**
   - Collapsible kernel config flags (`/proc/config.gz`), USB/network, ACM/gamepads, and firmware warning cards
5. **Settings**
   - Appearance (**Miuix**, **Liquid Glass**, **Frosted Glass**, Theme/AMOLED, Glass controls, Custom local/folder/online wallpapers, Colors), Language (38 languages with RTL support), Behavior (haptics, touch sounds, predictive back), Tools & Updates (channel-locked update check, diagnostics ZIP export, reset), and About.

> Deliberately excludes CPU/GPU clocks, governors, I/O schedulers, zRAM, VM/sysctl, TCP congestion editing, KCAL, Backlight Dimmer, Sound Control, Adreno Idler, Boeffla Wakelock Blocker, and WireGuard tunnel setup.

## Hyperion AutoMount (`magisk-module/`)

- Auto-mounts `ntfs`, `ext4`, `f2fs`, `btrfs`, `hfs`, `hfsplus`, `iso9660`, `udf`, and `squashfs` to `/mnt/media_rw/<label_or_dev>` with `/sdcard/External/<label_or_dev>` symlinks.
- Leaves `vfat` and `exfat` untouched so Android `vold` handles them normally.
- Detects `crypto_LUKS` dynamically by `blkid` `TYPE` / `UUID` (never hardcoded to a fixed block device). Prompts Hyperion Manager when installed, or posts a fallback notification in standalone mode.
- Runs automatic hot-unplug cleanup (`sync`, `umount -l`, symlink/dir removal, `cryptsetup close`).

### `cryptsetup` Bundled (No Termux Required)

Both Magisk module zips (**Standalone** and **Bundled**) include a self-contained **`arm64-v8a` `cryptsetup 2.8.6`** binary and its 11 shared libraries (`magisk-module/bin/` + `magisk-module/lib/`), so LUKS2 unlocking works out of the box even without Termux installed.

Resolution order:
1. `/data/adb/modules/hyperion-automount/bin/cryptsetup` (bundled with the module)
2. `/data/data/com.termux/files/usr/bin/cryptsetup` (fallback if using app without module)
3. `cryptsetup` in `PATH`

## Termux TUI (`tui-go/`)

A native Go Termux TUI built with [Bubble Tea](https://github.com/charmbracelet/bubbletea), [Lip Gloss](https://github.com/charmbracelet/lipgloss), and [Bubbles](https://github.com/charmbracelet/bubbles), offering all 5 tabs (`Home`, `Drives`, `USB HID`, `Diagnostics`, `Settings`) with keyboard and mouse/touch support. It shares `/data/adb/hyperion-ctl/state.json` with **Hyperion Manager**.

### Step-by-Step Install (First-Time Termux Setup)

> **Prerequisites:** A rooted Android device (Magisk, KernelSU, BakaSU, or ReSukiSU) and an internet connection for downloading Termux packages and Go modules.

1. **Install Termux**
   - Download Termux from [F-Droid](https://f-droid.org/packages/com.termux/) or [GitHub Releases](https://github.com/termux/termux-app/releases).
   - Avoid the outdated Google Play Store build — `pkg` updates and modern packages will fail there.

2. **Open Termux as your normal (non-root) user and update packages**
   - Do **not** run `su` before installing.
   ```bash
   pkg update && pkg upgrade -y
   ```
   - *Tip:* If a fresh install shows download errors or slow speeds, run `termux-change-repo`, select a closer/working mirror, and re-run `pkg update && pkg upgrade -y`.

3. **Install required dependencies**
   - The installer needs `curl`, `tar`, and `golang` to fetch and compile `tui-go/` (`go.mod` targets Go `1.27.5`, so run step 2 first to get a current toolchain):
   ```bash
   pkg install -y curl tar golang
   ```
   - *(Optional)* Grant storage access if you want easier access to `/sdcard` from Termux:
   ```bash
   termux-setup-storage
   ```

4. **Download and install the TUI**
   - Still as your normal non-root Termux user:
   ```bash
   curl -fsSL https://raw.githubusercontent.com/ayankarmakar913/hyperion-manager/main/tui-go/install.sh | bash
   ```
   - The first build downloads Go dependencies automatically, compiles the binary to `~/hyperion-ctl/hyperion-tui`, and creates the launcher script at `$PREFIX/bin/hyperion-ctl`.
   - If `hyperion-ctl` is not found immediately afterward, run `hash -r` (or close and reopen Termux), or launch `~/hyperion-ctl/hyperion-tui` directly.

5. **Install optional filesystem / LUKS2 helpers (recommended for Drives tab)**
   - Common tools from the main Termux repository:
   ```bash
   pkg install -y exfatprogs dosfstools e2fsprogs util-linux btrfs-progs
   ```
   - Enable `root-repo` first for root-only helpers (`ntfs-3g`, `cryptsetup`, `nfs-utils`):
   ```bash
   pkg install -y root-repo && pkg update
   pkg install -y ntfs-3g cryptsetup nfs-utils
   ```
   - *Notes:*
     - If you already flashed **Hyperion AutoMount**, `cryptsetup` is bundled inside the module, so installing it in Termux is optional.
     - `cifs-utils`, `f2fs-tools`, and `hfsprogs` are not currently packaged in Termux's default or `root-repo` repositories; kernel mounts (e.g., `mount -t cifs`) and Android's built-in tools are used when available.
     - The installer automatically prints a reminder for any missing optional helper packages.

6. **Launch and grant root**
   ```bash
   hyperion-ctl
   ```
   - Approve the root (`su`) prompt in Magisk / KernelSU / BakaSU / ReSukiSU on first launch.

### Updating or Uninstalling the TUI

- **Update:** Re-run the installer command from step 4.
- **Uninstall:**
  ```bash
  rm -rf ~/hyperion-ctl "$PREFIX/bin/hyperion-ctl"
  ```

### CLI Options

```bash
hyperion-ctl                 # Launch TUI (Home tab)
hyperion-ctl --tab drives    # Start on home|drives|hid|diag|settings
hyperion-ctl --no-mouse      # Disable mouse/touch events
hyperion-ctl --export-diag   # Export full diagnostics ZIP and exit
hyperion-ctl --version       # Show version
hyperion-ctl --help          # Show usage
```

### Keybindings

- **Navigation:** `1`–`5` / `Tab` / `Shift+Tab` / `←` `→` / `h` `l` switch tabs · `↑` `↓` / `j` `k` move & scroll · `PgUp` `PgDn` (`Ctrl+U` `Ctrl+D`) page · `Home` / `g` top · `End` / `G` bottom
- **Actions:** `Enter` / `Space` toggle or open · `r` refresh & re-check root · `Esc` close modal or clear filter · `q` / `Ctrl+C` quit
- **Drives tab:** `d` drive details/format · `x` / `Delete` / `Backspace` remove SAF root
- **Diagnostics tab:** `/` filter kernel config flags · `m` toggle missing/OFF only

## Signing & Builds

Built exclusively via GitHub Actions (`.github/workflows/build.yml`) with a persistent release signing keystore stored in repository secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).
