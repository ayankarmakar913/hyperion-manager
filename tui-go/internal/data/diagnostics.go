package data

import (
	"sort"
	"strings"

	"hyperion-tui/internal/root"
)

type ConfigGroup struct {
	Name string
	Keys []string
}

// ConfigGroups mirrors all 12 kernel config groups from DiagnosticsRepository.kt verbatim.
var ConfigGroups = []ConfigGroup{
	{
		Name: "Core, Root & Kernel Tweaks",
		Keys: []string{
			"CONFIG_KSU", "CONFIG_KSU_SUSFS", "CONFIG_NOMOUNT", "CONFIG_WIREGUARD",
			"CONFIG_IKCONFIG", "CONFIG_IKCONFIG_PROC", "CONFIG_ANDROID_BINDER_IPC", "CONFIG_ANDROID_BINDERFS",
			"CONFIG_ASHMEM", "CONFIG_SYNC_FILE", "CONFIG_ADRENO_IDLER", "CONFIG_KCAL_CTRL",
			"CONFIG_BOEFFLA_WL_BLOCKER", "CONFIG_SOUND_CONTROL", "CONFIG_BACKLIGHT_DIMMER", "CONFIG_USB_FAST_CHARGE",
			"CONFIG_SCHED_AUTOGROUP", "CONFIG_SCHED_TUNE", "CONFIG_CPU_BOOST", "CONFIG_UCLAMP_TASK",
			"CONFIG_BPF", "CONFIG_BPF_SYSCALL", "CONFIG_BPF_JIT", "CONFIG_KPROBES",
			"CONFIG_KRETPROBES", "CONFIG_FTRACE", "CONFIG_PERF_EVENTS", "CONFIG_MAGIC_SYSRQ",
			"CONFIG_DEBUG_FS", "CONFIG_PSI", "CONFIG_IO_URING", "CONFIG_MEMORY_STATE_TIME",
			"CONFIG_PSTORE", "CONFIG_PSTORE_RAM", "CONFIG_PSTORE_CONSOLE", "CONFIG_PSTORE_PMSG",
			"CONFIG_PREEMPT", "CONFIG_HIGH_RES_TIMERS", "CONFIG_NO_HZ_IDLE", "CONFIG_NO_HZ_FULL",
			"CONFIG_SWAP",
		},
	},
	{
		Name: "Security, SELinux & Hardening",
		Keys: []string{
			"CONFIG_SECURITY_SELINUX", "CONFIG_AUDIT", "CONFIG_KEYS", "CONFIG_ENCRYPTED_KEYS",
			"CONFIG_FS_VERITY", "CONFIG_HARDENED_USERCOPY", "CONFIG_CC_STACKPROTECTOR_STRONG",
			"CONFIG_MODULES", "CONFIG_MODULE_UNLOAD", "CONFIG_MODVERSIONS",
			"CONFIG_KASAN", "CONFIG_DEVKMEM", "CONFIG_PROC_KCORE",
		},
	},
	{
		Name: "Namespaces & Containers",
		Keys: []string{
			"CONFIG_NAMESPACES", "CONFIG_PID_NS", "CONFIG_NET_NS", "CONFIG_USER_NS",
			"CONFIG_UTS_NS", "CONFIG_IPC_NS", "CONFIG_SYSVIPC", "CONFIG_POSIX_MQUEUE",
			"CONFIG_CGROUPS", "CONFIG_CGROUP_DEVICE", "CONFIG_CGROUP_PIDS", "CONFIG_CGROUP_CPUACCT",
			"CONFIG_CGROUP_SCHED", "CONFIG_MEMCG", "CONFIG_MEMCG_SWAP", "CONFIG_CPUSETS",
			"CONFIG_CGROUP_FREEZER", "CONFIG_BLK_CGROUP", "CONFIG_OVERLAY_FS",
			"CONFIG_SECCOMP", "CONFIG_SECCOMP_FILTER", "CONFIG_TMPFS_XATTR", "CONFIG_TMPFS_POSIX_ACL",
			"CONFIG_DEVTMPFS", "CONFIG_BINFMT_MISC", "CONFIG_AUTOFS4_FS",
			"CONFIG_FANOTIFY", "CONFIG_INOTIFY_USER", "CONFIG_EPOLL", "CONFIG_SIGNALFD",
			"CONFIG_TIMERFD", "CONFIG_EVENTFD", "CONFIG_AIO", "CONFIG_MEMBARRIER",
			"CONFIG_FUTEX", "CONFIG_CROSS_MEMORY_ATTACH", "CONFIG_QUOTA",
		},
	},
	{
		Name: "Filesystems & Storage",
		Keys: []string{
			"CONFIG_EXFAT_FS", "CONFIG_NTFS_FS", "CONFIG_NTFS_RW", "CONFIG_NTFS3_FS",
			"CONFIG_VFAT_FS", "CONFIG_MSDOS_FS", "CONFIG_EXT4_FS", "CONFIG_EXT4_FS_POSIX_ACL",
			"CONFIG_EXT4_FS_SECURITY", "CONFIG_F2FS_FS", "CONFIG_F2FS_FS_POSIX_ACL", "CONFIG_F2FS_FS_SECURITY",
			"CONFIG_F2FS_FS_COMPRESSION", "CONFIG_BTRFS_FS", "CONFIG_BTRFS_FS_POSIX_ACL",
			"CONFIG_XFS_FS", "CONFIG_HFS_FS", "CONFIG_HFSPLUS_FS",
			"CONFIG_SQUASHFS", "CONFIG_SQUASHFS_XZ", "CONFIG_SQUASHFS_ZSTD",
			"CONFIG_ISO9660_FS", "CONFIG_JOLIET", "CONFIG_UDF_FS", "CONFIG_EROFS_FS",
			"CONFIG_CIFS", "CONFIG_NFS_FS", "CONFIG_NFS_V3", "CONFIG_NFS_V4", "CONFIG_FUSE_FS",
		},
	},
	{
		Name: "Encryption, Block & Memory",
		Keys: []string{
			"CONFIG_BLK_DEV_DM", "CONFIG_DM_CRYPT", "CONFIG_DM_VERITY", "CONFIG_DM_SNAPSHOT",
			"CONFIG_DM_THIN_PROVISIONING", "CONFIG_DM_DEFAULT_KEY",
			"CONFIG_FS_ENCRYPTION", "CONFIG_EXT4_ENCRYPTION", "CONFIG_F2FS_FS_ENCRYPTION",
			"CONFIG_BLK_DEV_LOOP", "CONFIG_BLK_DEV_RAM", "CONFIG_BLK_DEV_NBD",
			"CONFIG_BLK_DEV_CRYPTOLOOP", "CONFIG_BLK_DEV_NVME",
			"CONFIG_SCSI", "CONFIG_BLK_DEV_SD", "CONFIG_BLK_DEV_SR", "CONFIG_CHR_DEV_SG",
			"CONFIG_CRYPTO_AES", "CONFIG_CRYPTO_XTS", "CONFIG_CRYPTO_AES_ARM64_CE",
			"CONFIG_CRYPTO_AES_ARM64_CE_BLK", "CONFIG_CRYPTO_SHA2_ARM64_CE", "CONFIG_CRYPTO_CHACHA20POLY1305",
			"CONFIG_ZRAM", "CONFIG_ZRAM_WRITEBACK", "CONFIG_ZRAM_MEMORY_TRACKING", "CONFIG_ZSMALLOC",
			"CONFIG_ZSWAP", "CONFIG_CRYPTO_LZ4", "CONFIG_CRYPTO_ZSTD",
			"CONFIG_KSM", "CONFIG_TRANSPARENT_HUGEPAGE", "CONFIG_CLEANCACHE", "CONFIG_FRONTSWAP",
			"CONFIG_COMPACTION", "CONFIG_MIGRATION", "CONFIG_PROC_PAGE_MONITOR", "CONFIG_VM_EVENT_COUNTERS",
		},
	},
	{
		Name: "USB Gadget (configfs)",
		Keys: []string{
			"CONFIG_USB_CONFIGFS", "CONFIG_USB_CONFIGFS_F_HID", "CONFIG_USB_F_HID",
			"CONFIG_USB_CONFIGFS_F_FS", "CONFIG_USB_CONFIGFS_F_MTP", "CONFIG_USB_CONFIGFS_F_PTP",
			"CONFIG_USB_CONFIGFS_F_ACC", "CONFIG_USB_CONFIGFS_UEVENT", "CONFIG_USB_CONFIGFS_SERIAL",
			"CONFIG_USB_CONFIGFS_ACM", "CONFIG_USB_CONFIGFS_OBEX", "CONFIG_USB_CONFIGFS_MASS_STORAGE",
			"CONFIG_USB_CONFIGFS_RNDIS", "CONFIG_USB_CONFIGFS_NCM", "CONFIG_USB_CONFIGFS_ECM",
			"CONFIG_USB_CONFIGFS_EEM", "CONFIG_USB_CONFIGFS_F_UVC", "CONFIG_USB_CONFIGFS_F_UAC1",
			"CONFIG_USB_CONFIGFS_F_UAC2", "CONFIG_USB_CONFIGFS_F_MIDI", "CONFIG_USB_CONFIGFS_F_PRINTER",
		},
	},
	{
		Name: "USB Host, Serial & Ethernet",
		Keys: []string{
			"CONFIG_USB_DWC3", "CONFIG_USB_XHCI_HCD", "CONFIG_USB_EHCI_HCD", "CONFIG_USB_ANNOUNCE_NEW_DEVICES",
			"CONFIG_USB_OTG", "CONFIG_USB_STORAGE", "CONFIG_USB_UAS", "CONFIG_USB_ACM",
			"CONFIG_USB_SERIAL", "CONFIG_USB_SERIAL_CH341", "CONFIG_USB_SERIAL_CP210X",
			"CONFIG_USB_SERIAL_FTDI_SIO", "CONFIG_USB_SERIAL_PL2303", "CONFIG_USB_SERIAL_OPTION",
			"CONFIG_USB_SERIAL_QUALCOMM", "CONFIG_USB_NET_DRIVERS", "CONFIG_USB_USBNET",
			"CONFIG_USB_NET_AX88179_178A", "CONFIG_USB_NET_AX8817X", "CONFIG_USB_NET_CDCETHER",
			"CONFIG_USB_NET_CDC_SUBSET", "CONFIG_USB_NET_CDC_MBIM", "CONFIG_USB_NET_HUAWEI_CDC_NCM",
			"CONFIG_USB_NET_QMI_WWAN", "CONFIG_USB_NET_RNDIS_HOST", "CONFIG_USB_NET_DM9601",
			"CONFIG_USB_NET_SR9700", "CONFIG_USB_NET_SMSC95XX", "CONFIG_USB_NET_NET1080",
			"CONFIG_USB_NET_ZAURUS", "CONFIG_USB_IPHETH", "CONFIG_USB_RTL8152",
		},
	},
	{
		Name: "External Wi-Fi & Monitor Mode",
		Keys: []string{
			"CONFIG_CFG80211", "CONFIG_MAC80211", "CONFIG_MAC80211_MESH", "CONFIG_RFKILL",
			"CONFIG_ATH9K_HTC", "CONFIG_RT2800USB", "CONFIG_RTL8187", "CONFIG_RTL8XXXU",
			"CONFIG_RTL88XXAU", "CONFIG_MT7601U",
		},
	},
	{
		Name: "HID, Gamepads, Audio & Video",
		Keys: []string{
			"CONFIG_HIDRAW", "CONFIG_HID_GENERIC", "CONFIG_HID_BATTERY_STRENGTH", "CONFIG_HID_PRODIKEYS",
			"CONFIG_USB_HIDDEV", "CONFIG_UHID", "CONFIG_INPUT_UINPUT", "CONFIG_INPUT_EVDEV",
			"CONFIG_INPUT_JOYDEV", "CONFIG_JOYSTICK_XPAD", "CONFIG_HID_SONY", "CONFIG_HID_PLAYSTATION",
			"CONFIG_HID_NINTENDO", "CONFIG_HID_MICROSOFT", "CONFIG_HID_LOGITECH",
			"CONFIG_SND_SOC", "CONFIG_SND_USB_AUDIO", "CONFIG_SND_DYNAMIC_MINORS",
			"CONFIG_SND_SEQUENCER", "CONFIG_SND_RAWMIDI",
			"CONFIG_VIDEO_DEV", "CONFIG_MEDIA_USB_SUPPORT", "CONFIG_USB_VIDEO_CLASS",
			"CONFIG_DVB_CORE", "CONFIG_IR_CORE", "CONFIG_RC_CORE",
			"CONFIG_BACKLIGHT_CLASS_DEVICE", "CONFIG_DRM", "CONFIG_FB",
		},
	},
	{
		Name: "Hardware Buses & Sensors",
		Keys: []string{
			"CONFIG_I2C_CHARDEV", "CONFIG_SPI_SPIDEV", "CONFIG_GPIO_SYSFS", "CONFIG_PWM",
			"CONFIG_LEDS_TRIGGERS", "CONFIG_POWER_SUPPLY", "CONFIG_THERMAL", "CONFIG_EXTCON",
			"CONFIG_IIO", "CONFIG_RTC_HCTOSYS", "CONFIG_CAN", "CONFIG_NFC", "CONFIG_IEEE802154",
		},
	},
	{
		Name: "Networking, VPN & Bluetooth",
		Keys: []string{
			"CONFIG_TUN", "CONFIG_BRIDGE", "CONFIG_VETH", "CONFIG_MACVLAN", "CONFIG_VLAN_8021Q",
			"CONFIG_DUMMY", "CONFIG_PPP", "CONFIG_PPPOE", "CONFIG_PPP_MPPE", "CONFIG_L2TP",
			"CONFIG_IP_GRE", "CONFIG_IP_VTI", "CONFIG_IPV6_SIT", "CONFIG_IPV6_TUNNEL",
			"CONFIG_XFRM_USER", "CONFIG_INET_ESP", "CONFIG_INET_XFRM_MODE_TUNNEL",
			"CONFIG_BT", "CONFIG_BT_RFCOMM", "CONFIG_BT_BNEP", "CONFIG_BT_HIDP",
			"CONFIG_TCP_CONG_BBR", "CONFIG_TCP_CONG_BBR2", "CONFIG_TCP_CONG_BBR3",
			"CONFIG_TCP_CONG_HTCP", "CONFIG_TCP_CONG_WESTWOOD", "CONFIG_TCP_CONG_VEGAS", "CONFIG_TCP_CONG_CUBIC",
			"CONFIG_NET_SCH_FQ", "CONFIG_NET_SCH_FQ_CODEL", "CONFIG_NET_SCH_CAKE",
			"CONFIG_NF_CONNTRACK", "CONFIG_NF_CONNTRACK_IPV4", "CONFIG_NF_CONNTRACK_IPV6",
			"CONFIG_NF_NAT", "CONFIG_NF_NAT_MASQUERADE_IPV4",
			"CONFIG_NETFILTER_XT_TARGET_HL", "CONFIG_IP_NF_TARGET_TTL", "CONFIG_NETFILTER_XT_TARGET_CONNMARK",
			"CONFIG_NETFILTER_XT_TARGET_TCPMSS", "CONFIG_NETFILTER_XT_TARGET_REDIRECT",
			"CONFIG_NETFILTER_XT_MATCH_ADDRTYPE", "CONFIG_NETFILTER_XT_MATCH_STATE",
			"CONFIG_NETFILTER_XT_MATCH_STRING", "CONFIG_NETFILTER_XT_MATCH_OWNER", "CONFIG_NETFILTER_XT_MATCH_QUOTA2",
			"CONFIG_IP_SET", "CONFIG_NFTABLES", "CONFIG_IP_NF_IPTABLES", "CONFIG_IP6_NF_IPTABLES",
			"CONFIG_IP_ADVANCED_ROUTER", "CONFIG_IP_MULTIPLE_TABLES", "CONFIG_PACKET_MMAP",
			"CONFIG_INET_DIAG", "CONFIG_INET_TCP_DIAG", "CONFIG_UNIX_DIAG", "CONFIG_NETLINK_DIAG",
		},
	},
	{
		Name: "Governors, Power & I/O Schedulers",
		Keys: []string{
			"CONFIG_CPU_FREQ_DEFAULT_GOV_SCHEDUTIL", "CONFIG_CPU_FREQ_GOV_SCHEDUTIL",
			"CONFIG_CPU_FREQ_GOV_INTERACTIVE", "CONFIG_CPU_FREQ_GOV_ONDEMAND",
			"CONFIG_CPU_FREQ_GOV_CONSERVATIVE", "CONFIG_CPU_FREQ_GOV_PERFORMANCE",
			"CONFIG_CPU_FREQ_GOV_POWERSAVE", "CONFIG_CPU_IDLE", "CONFIG_ARM_CPUIDLE",
			"CONFIG_DEVFREQ_GOV_SIMPLE_ONDEMAND",
			"CONFIG_HZ_100", "CONFIG_HZ_250", "CONFIG_HZ_300", "CONFIG_HZ_1000",
			"CONFIG_IOSCHED_CFQ", "CONFIG_IOSCHED_DEADLINE", "CONFIG_IOSCHED_NOOP", "CONFIG_IOSCHED_BFQ",
		},
	},
}

func readKernelConfigMap() (map[string]string, string) {
	exists := root.Exec("[ -r /proc/config.gz ] && echo OK || echo MISS").Text()
	if exists != "OK" {
		return nil, "/proc/config.gz not found (CONFIG_IKCONFIG_PROC disabled?)"
	}
	res := root.Exec("gzip -dc /proc/config.gz 2>/dev/null || zcat /proc/config.gz 2>/dev/null")
	if !res.Success || len(res.Out) == 0 {
		return nil, "Failed to read /proc/config.gz"
	}
	cfg := make(map[string]string, len(res.Out))
	for _, raw := range res.Out {
		line := strings.TrimSpace(raw)
		if strings.HasPrefix(line, "# CONFIG_") && strings.HasSuffix(line, " is not set") {
			rest := strings.TrimPrefix(line, "# ")
			if idx := strings.IndexByte(rest, ' '); idx > 0 {
				cfg[rest[:idx]] = "n"
			}
		} else if strings.HasPrefix(line, "CONFIG_") {
			if idx := strings.IndexByte(line, '='); idx > 0 {
				cfg[line[:idx]] = line[idx+1:]
			}
		}
	}
	return cfg, ""
}

func GetKernelDiagnostics() KernelDiagnostics {
	uname := root.Exec("uname -r").Text()
	if uname == "" {
		uname = "(unknown)"
	}
	rtRes := root.Exec(`
h0=0; [ -e /dev/hidg0 ] && h0=1
h1=0; [ -e /dev/hidg1 ] && h1=1
cfgfs=0; grep -q " /config configfs " /proc/mounts 2>/dev/null && cfgfs=1
tcp=$(cat /proc/sys/net/ipv4/tcp_available_congestion_control 2>/dev/null || echo unavailable)
sel=$(getenforce 2>/dev/null || echo unknown)
ksu=0; [ -d /data/adb/ksu ] && ksu=1
echo "H0=$h0"
echo "H1=$h1"
echo "CFGFS=$cfgfs"
echo "TCP=$tcp"
echo "SEL=$sel"
echo "KSU=$ksu"
`)
	rt := parseKV(rtRes.Out)
	h0Detail := "absent"
	if rt["H0"] == "1" {
		h0Detail = "present"
	}
	h1Detail := "absent"
	if rt["H1"] == "1" {
		h1Detail = "present"
	}
	ksuDetail := "absent"
	if rt["KSU"] == "1" {
		ksuDetail = "present"
	}
	sel := rt["SEL"]
	if sel == "" {
		sel = "unknown"
	}
	tcp := rt["TCP"]
	if tcp == "" {
		tcp = "unavailable"
	}
	checks := []RuntimeCheck{
		{Label: "configfs mounted", OK: rt["CFGFS"] == "1", Detail: "/config"},
		{Label: "HID Keyboard (/dev/hidg0)", OK: rt["H0"] == "1", Detail: h0Detail},
		{Label: "HID Mouse (/dev/hidg1)", OK: rt["H1"] == "1", Detail: h1Detail},
		{Label: "KSU/BakaSU dir (/data/adb/ksu)", OK: rt["KSU"] == "1", Detail: ksuDetail},
		{Label: "SELinux mode", OK: rt["SEL"] != "", Detail: sel},
		{Label: "TCP algos available", OK: tcp != "" && tcp != "unavailable", Detail: tcp},
	}

	cfg, errMsg := readKernelConfigMap()
	if errMsg != "" {
		return KernelDiagnostics{
			Uname:         uname,
			ConfigError:   errMsg,
			RuntimeChecks: checks,
		}
	}
	var entries []ConfigEntry
	for _, g := range ConfigGroups {
		for _, k := range g.Keys {
			v, ok := cfg[k]
			if !ok {
				v = "missing"
			}
			entries = append(entries, ConfigEntry{Group: g.Name, Key: k, Value: v})
		}
	}
	return KernelDiagnostics{
		Uname:         uname,
		RuntimeChecks: checks,
		ConfigEntries: entries,
	}
}

func GetHardwareDiagnostics() HardwareDiagnostics {
	usbScript := `
for dev in /sys/bus/usb/devices/*; do
  [ -d "$dev" ] || continue
  vid=$(cat "$dev/idVendor" 2>/dev/null || true)
  pid=$(cat "$dev/idProduct" 2>/dev/null || true)
  [ -n "$vid" ] && [ -n "$pid" ] || continue
  bus="${dev##*/}"
  mfg=$(cat "$dev/manufacturer" 2>/dev/null || true)
  prod=$(cat "$dev/product" 2>/dev/null || echo "(unknown)")
  ifaces=""
  for ch in "$dev/$bus":*; do
    [ -d "$ch" ] || continue
    inum="${ch##*:}"
    if [ -L "$ch/driver" ]; then
      drv=$(basename "$(readlink -f "$ch/driver")")
    else
      drv="NONE"
    fi
    ifaces="${ifaces}${ifaces:+,}${inum}=${drv}"
  done
  echo "USB|$bus|$vid:$pid|$mfg $prod|$ifaces"
done
`
	usbRes := root.Exec(usbScript)
	var usbDevs []UsbDeviceInfo
	unboundSet := map[string]bool{}
	for _, line := range usbRes.Out {
		if !strings.HasPrefix(line, "USB|") {
			continue
		}
		cols := strings.SplitN(line, "|", 5)
		if len(cols) < 5 {
			continue
		}
		bus := cols[1]
		vidPid := cols[2]
		name := strings.TrimSpace(cols[3])
		if name == "" {
			name = "(unknown)"
		}
		var drivers []string
		hasUnbound := false
		for _, d := range strings.Split(cols[4], ",") {
			if d == "" {
				continue
			}
			drivers = append(drivers, d)
			if strings.HasSuffix(d, "=NONE") {
				hasUnbound = true
			}
		}
		if hasUnbound {
			unboundSet[vidPid+" "+name] = true
		}
		usbDevs = append(usbDevs, UsbDeviceInfo{BusID: bus, VidPid: vidPid, Name: name, Drivers: drivers, HasUnbound: hasUnbound})
	}
	var unbound []string
	for k := range unboundSet {
		unbound = append(unbound, k)
	}
	sort.Strings(unbound)

	netScript := `
for iface in /sys/class/net/*; do
  [ -e "$iface" ] || continue
  n="${iface##*/}"
  case "$n" in lo|dummy0|sit0|ip6tnl0|ip_vti0|ip6_vti0) continue ;; esac
  state=$(cat "$iface/operstate" 2>/dev/null || echo "?")
  drv="-"
  if [ -L "$iface/device/driver" ]; then
    drv=$(basename "$(readlink -f "$iface/device/driver")")
  fi
  wifi=0; [ -e "$iface/wireless" ] && wifi=1
  echo "NET|$n|$state|$drv|$wifi"
done
`
	netRes := root.Exec(netScript)
	var netIfaces []NetInterfaceInfo
	for _, line := range netRes.Out {
		if !strings.HasPrefix(line, "NET|") {
			continue
		}
		cols := strings.SplitN(line, "|", 5)
		if len(cols) < 5 {
			continue
		}
		netIfaces = append(netIfaces, NetInterfaceInfo{
			Name:   cols[1],
			State:  cols[2],
			Driver: cols[3],
			IsWifi: cols[4] == "1",
		})
	}
	sort.Slice(netIfaces, func(i, j int) bool { return netIfaces[i].Name < netIfaces[j].Name })

	acmRes := root.Exec("ls /dev/ttyACM* 2>/dev/null | sort || true")
	var acm []string
	for _, l := range acmRes.Out {
		if strings.HasPrefix(l, "/dev/") {
			acm = append(acm, l)
		}
	}
	jsRes := root.Exec("ls /dev/input/js* 2>/dev/null | sort || true")
	var gamepads []string
	for _, l := range jsRes.Out {
		if strings.HasPrefix(l, "/dev/") {
			gamepads = append(gamepads, l)
		}
	}

	dmRes := root.Exec("dmesg 2>/dev/null | grep -iE 'direct-loading|failed to load firmware|firmware:' | tail -n 12 || true")
	var fwMsgs []FirmwareMessage
	for _, l := range dmRes.Out {
		if strings.TrimSpace(l) == "" {
			continue
		}
		low := strings.ToLower(l)
		isWarn := strings.Contains(low, "failed") || strings.Contains(low, "error") ||
			strings.Contains(low, "missing") || strings.Contains(low, "not found") ||
			strings.Contains(low, "cannot")
		fwMsgs = append(fwMsgs, FirmwareMessage{Line: l, IsWarning: isWarn})
	}

	return HardwareDiagnostics{
		USBDevices:       usbDevs,
		NetInterfaces:    netIfaces,
		ACMDevices:       acm,
		Gamepads:         gamepads,
		UnboundWarnings:  unbound,
		FirmwareMessages: fwMsgs,
	}
}
