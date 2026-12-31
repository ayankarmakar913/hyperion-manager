package data

import (
	"archive/zip"
	"bufio"
	"bytes"
	"fmt"
	"os"
	"path/filepath"
	"regexp"
	"strconv"
	"strings"
	"time"

	"hyperion-tui/internal/config"
	"hyperion-tui/internal/root"
)

var (
	compilerParenRe = regexp.MustCompile(`(?i)\(([^)]*clang[^)]*|[^)]*gcc[^)]*)\)`)
	redactRe        = regexp.MustCompile(`(?i)(androidboot\.serialno|androidboot\.ap_serial|serialno|ro\.serialno|ro\.boot\.serialno|imei|meid|imsi|iccid|bt_mac|wifi\.mac|macaddr|auth_token|password|passwd|secret)(\s*[:=]\s*)([^\s\n]+)`)
	redactPropRe    = regexp.MustCompile(`(?i)(serial|imei|meid|imsi|iccid|android_id|mac|btaddr|wifi\.addr|phone|sim)`)
)

func parseKV(lines []string) map[string]string {
	m := make(map[string]string, len(lines))
	for _, line := range lines {
		if i := strings.IndexByte(line, '='); i > 0 {
			m[line[:i]] = strings.TrimSpace(line[i+1:])
		}
	}
	return m
}

func formatUptime(totalSec int64) string {
	if totalSec < 0 {
		totalSec = 0
	}
	days := totalSec / 86400
	hours := (totalSec % 86400) / 3600
	mins := (totalSec % 3600) / 60
	var parts []string
	if days > 0 {
		parts = append(parts, fmt.Sprintf("%dd", days))
	}
	if hours > 0 || days > 0 {
		parts = append(parts, fmt.Sprintf("%dh", hours))
	}
	parts = append(parts, fmt.Sprintf("%dm", mins))
	return strings.Join(parts, " ")
}

func LoadHomeInfo() HomeDeviceInfo {
	hasRoot := root.HasRoot()
	if !hasRoot {
		return HomeDeviceInfo{
			HasRoot:          false,
			Model:            "Root required",
			Codename:         "-",
			AndroidVersion:   "-",
			KernelRelease:    "unavailable",
			RootProvider:     "Root missing",
			AutoMountModule:  "unknown",
			KsuEnabled:       "MISS",
			SusfsEnabled:     "MISS",
			NoMountEnabled:   "MISS",
			WireGuardEnabled: "MISS",
			DmCryptEnabled:   "MISS",
			RamUsage:         "unavailable",
			DataStorage:      "unavailable",
			ActiveHidSummary: "off",
		}
	}

	script := `
echo "MFG=$(getprop ro.product.manufacturer 2>/dev/null)"
echo "MODEL=$(getprop ro.product.model 2>/dev/null)"
echo "DEVICE=$(getprop ro.product.device 2>/dev/null)"
echo "BOARD=$(getprop ro.product.board 2>/dev/null)"
echo "AND_REL=$(getprop ro.build.version.release 2>/dev/null)"
echo "AND_SDK=$(getprop ro.build.version.sdk 2>/dev/null)"
echo "PATCH=$(getprop ro.build.version.security_patch 2>/dev/null)"
echo "BUILD=$(getprop ro.build.display.id 2>/dev/null)"
echo "ABI=$(getprop ro.product.cpu.abi 2>/dev/null)"
echo "UNAME_R=$(uname -r 2>/dev/null || echo unknown)"
echo "PROC_VER=$(cat /proc/version 2>/dev/null | head -n 1)"
echo "SELINUX=$(getenforce 2>/dev/null || echo unknown)"
echo "UPTIME=$(cut -d' ' -f1 /proc/uptime 2>/dev/null || echo 0)"
mem_t=$(awk '/^MemTotal:/{print $2}' /proc/meminfo 2>/dev/null || echo 0)
mem_a=$(awk '/^MemAvailable:/{print $2}' /proc/meminfo 2>/dev/null || echo 0)
echo "MEM=$mem_t|$mem_a"
df_line=$(df -k /data 2>/dev/null | tail -n 1)
echo "DATA_DF=$df_line"
mod_ver="not installed"
if [ -f /data/adb/modules/hyperion-automount/module.prop ]; then
  mod_ver=$(grep '^version=' /data/adb/modules/hyperion-automount/module.prop | head -n 1 | cut -d= -f2)
  [ -f /data/adb/modules/hyperion-automount/disable ] && mod_ver="$mod_ver (disabled)"
fi
echo "MOD_VER=$mod_ver"
rp="unknown"
if [ -d /data/adb/ksu ]; then
  if [ -x /data/adb/ksu/bin/ksud ]; then
    kv=$(/data/adb/ksu/bin/ksud --version 2>/dev/null | head -n 1 || echo "")
    rp="KernelSU / BakaSU${kv:+ ($kv)}"
  else
    rp="KernelSU / BakaSU"
  fi
elif [ -d /data/adb/magisk ]; then
  mv=$(magisk -v 2>/dev/null || echo "")
  rp="Magisk${mv:+ ($mv)}"
elif [ -d /data/adb/ap ]; then
  rp="APatch"
fi
echo "ROOT_PROV=$rp"
h_links=""
[ -L /config/usb_gadget/g1/configs/b.1/hid.usb0 ] && h_links="kbd"
[ -L /config/usb_gadget/hyperion_hid/configs/b.1/hid.usb0 ] && h_links="kbd"
if [ -L /config/usb_gadget/g1/configs/b.1/hid.usb1 ] || [ -L /config/usb_gadget/hyperion_hid/configs/b.1/hid.usb1 ]; then
  h_links="${h_links}${h_links:+, }mouse"
fi
[ -z "$h_links" ] && h_links="off"
echo "HID_SUM=$h_links"
`
	res := root.Exec(script)
	m := parseKV(res.Out)
	cfg, _ := readKernelConfigMap()
	badge := func(key string) string {
		if cfg == nil {
			return "MISS"
		}
		switch cfg[key] {
		case "y":
			return "ON"
		case "m":
			return "MOD"
		case "n":
			return "OFF"
		default:
			return "MISS"
		}
	}

	model := strings.TrimSpace(m["MFG"] + " " + m["MODEL"])
	if model == "" {
		model = "Android Device"
	}
	codename := m["DEVICE"]
	if codename == "" {
		codename = m["BOARD"]
	}
	andVer := m["AND_REL"]
	if m["AND_SDK"] != "" {
		andVer += " (API " + m["AND_SDK"] + ")"
	}
	procVer := m["PROC_VER"]
	compiler := "unknown"
	for _, match := range compilerParenRe.FindAllStringSubmatch(procVer, -1) {
		if len(match) > 1 && !strings.Contains(match[1], "@") {
			compiler = match[1]
			break
		}
	}
	var uptimeSec int64
	if f, err := strconv.ParseFloat(m["UPTIME"], 64); err == nil {
		uptimeSec = int64(f)
	}
	ramUsage := "unavailable"
	if memParts := strings.SplitN(m["MEM"], "|", 2); len(memParts) == 2 {
		tot, _ := strconv.ParseInt(memParts[0], 10, 64)
		avail, _ := strconv.ParseInt(memParts[1], 10, 64)
		if tot > 0 {
			used := tot - avail
			if used < 0 {
				used = 0
			}
			ramUsage = fmt.Sprintf("%.0f MB / %.0f MB", float64(used)/1024.0, float64(tot)/1024.0)
		}
	}
	dataStorage := "unavailable"
	if fields := strings.Fields(m["DATA_DF"]); len(fields) >= 4 {
		totKb, err1 := strconv.ParseInt(fields[1], 10, 64)
		availKb, err2 := strconv.ParseInt(fields[3], 10, 64)
		if err1 == nil && err2 == nil && totKb > 0 {
			dataStorage = fmt.Sprintf("%.1f GB / %.1f GB", float64(availKb)/(1024*1024), float64(totKb)/(1024*1024))
		}
	}

	return HomeDeviceInfo{
		HasRoot:             true,
		Model:               model,
		Codename:            nonEmpty(codename, "unknown"),
		AndroidVersion:      nonEmpty(andVer, "unknown"),
		SecurityPatch:       nonEmpty(m["PATCH"], "unknown"),
		RomBuild:            nonEmpty(m["BUILD"], "unknown"),
		Arch:                nonEmpty(m["ABI"], "unknown"),
		SELinux:             nonEmpty(m["SELINUX"], "unknown"),
		Uptime:              formatUptime(uptimeSec),
		KernelRelease:       nonEmpty(m["UNAME_R"], "unknown"),
		KernelCompiler:      compiler,
		KernelFullVersion:   nonEmpty(procVer, "unknown"),
		RootProvider:        nonEmpty(m["ROOT_PROV"], "unknown"),
		AutoMountModule:     nonEmpty(m["MOD_VER"], "not installed"),
		KsuEnabled:          badge("CONFIG_KSU"),
		SusfsEnabled:        badge("CONFIG_KSU_SUSFS"),
		NoMountEnabled:      badge("CONFIG_NOMOUNT"),
		WireGuardEnabled:    badge("CONFIG_WIREGUARD"),
		DmCryptEnabled:      badge("CONFIG_DM_CRYPT"),
		RamUsage:            ramUsage,
		DataStorage:         dataStorage,
		ExternalMountsCount: len(GetExternalMounts()),
		ActiveHidSummary:    nonEmpty(m["HID_SUM"], "off"),
		EnabledSafCount:     len(GetSafRoots()),
		AutoMountEnabled:    GetAutoMountEnabled(),
	}
}

func nonEmpty(s, fallback string) string {
	if strings.TrimSpace(s) == "" {
		return fallback
	}
	return s
}

func redactSensitive(s string) string {
	return redactRe.ReplaceAllString(s, "$1$2<REDACTED>")
}

func captureCmd(cmd string) string {
	res := root.Exec(cmd)
	body := strings.Join(res.Out, "\n")
	if strings.TrimSpace(body) == "" {
		return fmt.Sprintf("(no output; exit=%d)", res.Code)
	}
	return body
}

// ExportDiagnosticsReport creates the same 12-file redacted ZIP bundle as the Android app.
func ExportDiagnosticsReport(settings config.Settings) (string, error) {
	now := time.Now()
	ts := now.Format("20060102-150405")
	utcISO := now.UTC().Format(time.RFC3339)
	fileName := fmt.Sprintf("hyperion-diagnostics-%s.zip", ts)
	outPath := "/sdcard/Download/" + fileName
	tmpPath := filepath.Join(os.TempDir(), fileName)
	defer os.Remove(tmpPath)

	home := LoadHomeInfo()
	diag := GetKernelDiagnostics()
	hw := GetHardwareDiagnostics()
	hid := GetHidStatus()
	helpers := CheckHelpers()

	type zipItem struct {
		name string
		body string
	}
	var items []zipItem

	// 01
	var b1 strings.Builder
	fmt.Fprintf(&b1, "=== Kernel Config Features (%d) ===\n", len(diag.ConfigEntries))
	if diag.ConfigError != "" {
		b1.WriteString(diag.ConfigError + "\n")
	} else {
		curG := ""
		for _, e := range diag.ConfigEntries {
			if e.Group != curG {
				curG = e.Group
				fmt.Fprintf(&b1, "\n[%s]\n", curG)
			}
			fmt.Fprintf(&b1, "  %s=%s\n", e.Key, e.Value)
		}
	}
	fmt.Fprintf(&b1, "\n=== Runtime Checks (%d) ===\n", len(diag.RuntimeChecks))
	for _, rc := range diag.RuntimeChecks {
		tag := "MISS"
		if rc.OK {
			tag = "OK"
		}
		fmt.Fprintf(&b1, "  [%s] %s: %s\n", tag, rc.Label, rc.Detail)
	}
	items = append(items, zipItem{"01-kernel-features.txt", b1.String()})

	// 02
	items = append(items, zipItem{"02-kernel-config.txt", captureCmd("gzip -dc /proc/config.gz 2>/dev/null || zcat /proc/config.gz 2>/dev/null || echo '(unavailable)'")})

	// 03
	var b3 strings.Builder
	b3.WriteString("=== Helper Binaries ===\n")
	for _, h := range helpers {
		tag := "MISS"
		if h.Installed() {
			tag = "OK"
		}
		fmt.Fprintf(&b3, "  [%s] %s (termux pkg: %s)\n", tag, h.Binary, h.TermuxPkg)
	}
	b3.WriteString("\n=== External Mounts ===\n")
	extM := GetExternalMounts()
	if len(extM) == 0 {
		b3.WriteString("  (none)\n")
	}
	for _, m := range extM {
		fmt.Fprintf(&b3, "  %s -> %s [%s] opts=%s\n", m.Source, m.Target, m.FSType, m.Options)
	}
	b3.WriteString("\n=== Block Devices ===\n")
	devs := DetectRemovableBlocks()
	if len(devs) == 0 {
		b3.WriteString("  (none)\n")
	}
	for _, d := range devs {
		fmt.Fprintf(&b3, "  %s size=%s fs=%s label='%s' ro=%v mounts=%v\n", d.Path, d.SizeHuman, d.FSType, d.Label, d.ReadOnly, d.Mounts)
	}
	b3.WriteString("\n=== /proc/mounts ===\n" + captureCmd("cat /proc/mounts 2>/dev/null"))
	b3.WriteString("\n\n=== /proc/partitions ===\n" + captureCmd("cat /proc/partitions 2>/dev/null"))
	b3.WriteString("\n\n=== df -h ===\n" + captureCmd("df -h 2>/dev/null"))
	b3.WriteString("\n\n=== /dev/block & mapper ===\n" + captureCmd("ls -la /dev/block /dev/block/mapper 2>/dev/null"))
	b3.WriteString("\n\n=== blkid ===\n" + captureCmd("blkid 2>/dev/null"))
	b3.WriteString("\n\n=== /mnt/media_rw & /sdcard/External ===\n" + captureCmd("ls -la /mnt/media_rw /sdcard/External 2>/dev/null"))
	items = append(items, zipItem{"03-storage-and-mounts.txt", b3.String()})

	// 04
	var b4 strings.Builder
	b4.WriteString("=== /data/adb/hyperion-ctl/state.json ===\n" + captureCmd("cat /data/adb/hyperion-ctl/state.json 2>/dev/null || echo '(missing)'"))
	b4.WriteString("\n\n=== /data/adb/modules/hyperion-automount ===\n" + captureCmd("ls -la /data/adb/modules/hyperion-automount /data/adb/modules/hyperion-automount/bin /data/adb/modules/hyperion-automount/lib 2>/dev/null || echo '(module not installed)'"))
	b4.WriteString("\n\n=== module.prop ===\n" + captureCmd("cat /data/adb/modules/hyperion-automount/module.prop 2>/dev/null || echo '(missing)'"))
	b4.WriteString("\n\n=== State dirs ===\n" + captureCmd("ls -la /data/local/tmp/hyperion-automount-state /data/local/tmp/hyperion-luks-state /data/local/tmp/hyperion-luks-prompted 2>/dev/null || true"))
	b4.WriteString("\n\n=== cryptsetup & dmsetup ===\n" + captureCmd("command -v cryptsetup 2>/dev/null; cryptsetup --version 2>/dev/null || true; dmsetup ls 2>/dev/null || true; dmsetup status 2>/dev/null || true"))
	b4.WriteString("\n\n=== /proc/crypto (aes/xts) ===\n" + captureCmd("awk 'BEGIN{RS=\"\\n\\n\"} /aes|xts/{print $0\"\\n\"}' /proc/crypto 2>/dev/null"))
	items = append(items, zipItem{"04-luks-and-state.txt", b4.String()})

	// 05
	items = append(items, zipItem{"05-automount.log", captureCmd("tail -c 262144 /data/local/tmp/hyperion-automount.log 2>/dev/null || echo '(no automount log)'")})

	// 06
	var b6 strings.Builder
	fmt.Fprintf(&b6, "=== HID Status ===\nconfigfsMounted: %v\navailableUdc: %s\nactiveGadget: %s\nisStandalone: %v\nboundUdc: %s\nfunctions: %s\nhidg0Present: %v (kbdLinked=%v, kbdNode=%s)\nhidg1Present: %v (mouseLinked=%v, mouseNode=%s)\n",
		hid.ConfigfsMounted, hid.AvailableUDC, hid.ActiveGadget, hid.IsStandalone, hid.BoundUDC,
		strings.Join(hid.Functions, ", "), hid.Hidg0Present, hid.KbdLinked, hid.KbdNode, hid.Hidg1Present, hid.MouseLinked, hid.MouseNode)
	b6.WriteString("\n=== /dev/hidg* ===\n" + captureCmd("ls -la /dev/hidg* 2>/dev/null || echo '(none)'"))
	b6.WriteString("\n\n=== /sys/class/udc ===\n" + captureCmd("ls -la /sys/class/udc 2>/dev/null || echo '(none)'"))
	b6.WriteString("\n\n=== /config/usb_gadget tree ===\n" + captureCmd("find /config/usb_gadget -maxdepth 4 -ls 2>/dev/null || echo '(unavailable)'"))
	b6.WriteString("\n\n=== USB props ===\n" + captureCmd(`for p in sys.usb.config sys.usb.state sys.usb.ffs.ready persist.sys.usb.config sys.usb.controller; do echo "$p=$(getprop $p)"; done`))
	items = append(items, zipItem{"06-usb-hid-gadget.txt", b6.String()})

	// 07
	var b7 strings.Builder
	fmt.Fprintf(&b7, "=== USB Devices (%d) ===\n", len(hw.USBDevices))
	for _, u := range hw.USBDevices {
		fmt.Fprintf(&b7, "  %s %s %s [%s]\n", u.BusID, u.VidPid, u.Name, strings.Join(u.Drivers, ","))
	}
	fmt.Fprintf(&b7, "\n=== Network Interfaces (%d) ===\n", len(hw.NetInterfaces))
	for _, n := range hw.NetInterfaces {
		fmt.Fprintf(&b7, "  %s state=%s driver=%s wifi=%v\n", n.Name, n.State, n.Driver, n.IsWifi)
	}
	fmt.Fprintf(&b7, "\n=== ACM / Gamepads ===\n  ACM: %s\n  Gamepad: %s\n", strings.Join(hw.ACMDevices, ", "), strings.Join(hw.Gamepads, ", "))
	b7.WriteString("\n=== lsusb ===\n" + captureCmd("lsusb 2>/dev/null || echo '(lsusb unavailable)'"))
	b7.WriteString("\n\n=== ip addr / route ===\n" + captureCmd("ip addr 2>/dev/null; echo '---'; ip route 2>/dev/null"))
	b7.WriteString("\n\n=== /proc/net/dev ===\n" + captureCmd("cat /proc/net/dev 2>/dev/null"))
	items = append(items, zipItem{"07-hardware-network.txt", b7.String()})

	// 08
	rawProps := captureCmd(`getprop 2>/dev/null | grep -iE '\[(ro\.product|ro\.build|ro\.board|ro\.hardware|ro\.boot\.|sys\.usb|persist\.sys\.usb|ro\.crypto|ro\.vendor\.build|ro\.treble|ro\.kernel|dalvik\.vm)' | sort`)
	var safeProps strings.Builder
	sc := bufio.NewScanner(strings.NewReader(rawProps))
	for sc.Scan() {
		if !redactPropRe.MatchString(sc.Text()) {
			safeProps.WriteString(sc.Text() + "\n")
		}
	}
	var b8 strings.Builder
	b8.WriteString("=== Root Modules ===\n" + captureCmd(`ls -la /data/adb/modules 2>/dev/null; for m in /data/adb/modules/*/module.prop; do [ -f "$m" ] && echo "--- $m ---" && cat "$m" && [ -f "${m%/*}/disable" ] && echo '(DISABLED)'; done`))
	b8.WriteString("\n\n=== /proc/filesystems ===\n" + captureCmd("cat /proc/filesystems 2>/dev/null"))
	b8.WriteString("\n\n=== /proc/cmdline (redacted) ===\n" + redactSensitive(captureCmd("cat /proc/cmdline 2>/dev/null")))
	b8.WriteString("\n\n=== Selected System Properties (sanitized) ===\n" + safeProps.String())
	items = append(items, zipItem{"08-system-props-and-modules.txt", b8.String()})

	// 09
	items = append(items, zipItem{"09-dmesg.txt", redactSensitive(captureCmd("(dmesg -T 2>/dev/null || dmesg 2>/dev/null) | tail -n 2500 | tail -c 524288"))})

	// 10
	items = append(items, zipItem{"10-logcat-hyperion.txt", redactSensitive(
		"=== logcat crash buffer (last 500 lines) ===\n" + captureCmd("logcat -d -b crash -t 500 2>/dev/null") +
			"\n\n=== Hyperion / USB / vold / AVC ===\n" + captureCmd("logcat -d -b main,system -t 2000 2>/dev/null | grep -iE 'hyperion|AndroidRuntime|DocumentsProvider|UnlockLuks|LuksAction|cryptsetup|vold|usb_gadget|hidg|avc: denied' | tail -n 800"),
	)})

	// 11
	items = append(items, zipItem{"11-selinux-and-packages.txt", redactSensitive(
		"=== Identity & Kernel ===\n" + captureCmd("id 2>/dev/null; uname -a 2>/dev/null; getenforce 2>/dev/null") +
			"\n\n=== Related Packages ===\n" + captureCmd("pm list packages 2>/dev/null | grep -iE 'hyperion|termux|magisk|ksu|bakasu|resuki|apatch|documentsui|files|mixplorer' | sort"),
	)})

	// 00 summary first
	var b0 strings.Builder
	b0.WriteString("Hyperion Manager (Termux Bubble Tea TUI) Diagnostics Bundle\n")
	b0.WriteString(strings.Repeat("=", 56) + "\n")
	fmt.Fprintf(&b0, "Generated (local): %s\nGenerated (UTC)  : %s\nTUI Version      : v%s\n\n", ts, utcISO, config.AppVersion)
	fmt.Fprintf(&b0, "[Device]\n  Model          : %s (%s)\n  Android        : %s (patch %s)\n  ROM Build      : %s\n  RAM            : %s\n  /data Storage  : %s\n  Uptime         : %s\n\n",
		home.Model, home.Codename, home.AndroidVersion, home.SecurityPatch, home.RomBuild, home.RamUsage, home.DataStorage, home.Uptime)
	fmt.Fprintf(&b0, "[Kernel & Root]\n  Release        : %s\n  Compiler       : %s\n  SELinux        : %s\n  Root Provider  : %s\n  AutoMount Mod  : %s (toggle=%v)\n  Key Flags      : KSU=%s SuSFS=%s NoMount=%s WG=%s DM_CRYPT=%s\n  External Mounts: %d\n  SAF Roots (ON) : %d\n  USB HID        : %s\n\n",
		home.KernelRelease, home.KernelCompiler, home.SELinux, home.RootProvider, home.AutoMountModule, home.AutoMountEnabled,
		home.KsuEnabled, home.SusfsEnabled, home.NoMountEnabled, home.WireGuardEnabled, home.DmCryptEnabled,
		home.ExternalMountsCount, home.EnabledSafCount, home.ActiveHidSummary)
	fmt.Fprintf(&b0, "[TUI Settings]\n  Theme          : %s\n  Colors         : toggle=%s button=%s accent=%s\n  Mouse          : %v\n\n",
		settings.ThemeMode, settings.ToggleColorHex, settings.ButtonColorHex, settings.AccentColorHex, settings.MouseEnabled)
	b0.WriteString("[Bundle Contents]\n  - 00-summary.txt\n")
	for _, it := range items {
		fmt.Fprintf(&b0, "  - %s\n", it.name)
	}
	b0.WriteString("\nNote: Serial numbers, IMEI/MEID, MAC addresses, and LUKS passphrases are excluded/redacted.\n")

	var zipBuf bytes.Buffer
	zw := zip.NewWriter(&zipBuf)
	all := append([]zipItem{{"00-summary.txt", b0.String()}}, items...)
	for _, it := range all {
		w, err := zw.Create(it.name)
		if err != nil {
			return "", err
		}
		if _, err := w.Write([]byte(it.body)); err != nil {
			return "", err
		}
	}
	if err := zw.Close(); err != nil {
		return "", err
	}
	if err := os.WriteFile(tmpPath, zipBuf.Bytes(), 0o600); err != nil {
		return "", err
	}
	copyRes := root.Exec("mkdir -p /sdcard/Download && cp -f " + root.ShQuote(tmpPath) + " " + root.ShQuote(outPath) + " && chmod 664 " + root.ShQuote(outPath) + " && test -s " + root.ShQuote(outPath))
	if !copyRes.Success {
		// Fallback to ~/.local/share if /sdcard isn't accessible
		fallback := filepath.Join(os.Getenv("HOME"), fileName)
		if err := os.WriteFile(fallback, zipBuf.Bytes(), 0o644); err != nil {
			return "", fmt.Errorf("failed to write %s: %s", outPath, copyRes.Text())
		}
		return fmt.Sprintf("%s\n(%d files, %s)", fallback, len(all), HumanSize(int64(zipBuf.Len()))), nil
	}
	return fmt.Sprintf("%s\n(%d files, %s)", outPath, len(all), HumanSize(int64(zipBuf.Len()))), nil
}
