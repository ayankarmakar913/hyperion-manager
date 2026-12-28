package io.github.ayankarmakar913.hyperion.data

import io.github.ayankarmakar913.hyperion.root.RootShell

object DiagnosticsRepository {
    private val CONFIG_GROUPS: List<Pair<String, List<String>>> = listOf(
        "Core, Root & Kernel Tweaks" to listOf(
            "CONFIG_KSU",
            "CONFIG_KSU_SUSFS",
            "CONFIG_NOMOUNT",
            "CONFIG_WIREGUARD",
            "CONFIG_IKCONFIG",
            "CONFIG_IKCONFIG_PROC",
            "CONFIG_ADRENO_IDLER",
            "CONFIG_KCAL_CTRL",
            "CONFIG_BOEFFLA_WL_BLOCKER",
            "CONFIG_SOUND_CONTROL",
            "CONFIG_BACKLIGHT_DIMMER",
            "CONFIG_BPF_SYSCALL",
            "CONFIG_BPF_JIT",
            "CONFIG_KPROBES",
            "CONFIG_KRETPROBES",
            "CONFIG_PSI",
            "CONFIG_PSTORE",
            "CONFIG_PSTORE_RAM",
            "CONFIG_PSTORE_CONSOLE",
            "CONFIG_PSTORE_PMSG",
            "CONFIG_SWAP",
        ),
        "DroidSpaces / Containers" to listOf(
            "CONFIG_NAMESPACES",
            "CONFIG_PID_NS",
            "CONFIG_NET_NS",
            "CONFIG_USER_NS",
            "CONFIG_UTS_NS",
            "CONFIG_IPC_NS",
            "CONFIG_SYSVIPC",
            "CONFIG_POSIX_MQUEUE",
            "CONFIG_CGROUPS",
            "CONFIG_CGROUP_DEVICE",
            "CONFIG_CGROUP_PIDS",
            "CONFIG_CGROUP_CPUACCT",
            "CONFIG_CGROUP_SCHED",
            "CONFIG_MEMCG",
            "CONFIG_MEMCG_SWAP",
            "CONFIG_CPUSETS",
            "CONFIG_CGROUP_FREEZER",
            "CONFIG_BLK_CGROUP",
            "CONFIG_OVERLAY_FS",
            "CONFIG_SECCOMP",
            "CONFIG_SECCOMP_FILTER",
            "CONFIG_TMPFS_XATTR",
            "CONFIG_DEVTMPFS",
            "CONFIG_BINFMT_MISC",
        ),
        "Filesystems & Storage" to listOf(
            "CONFIG_EXFAT_FS",
            "CONFIG_NTFS_FS",
            "CONFIG_NTFS_RW",
            "CONFIG_NTFS3_FS",
            "CONFIG_VFAT_FS",
            "CONFIG_EXT4_FS",
            "CONFIG_F2FS_FS",
            "CONFIG_BTRFS_FS",
            "CONFIG_XFS_FS",
            "CONFIG_HFS_FS",
            "CONFIG_HFSPLUS_FS",
            "CONFIG_SQUASHFS",
            "CONFIG_SQUASHFS_XZ",
            "CONFIG_SQUASHFS_ZSTD",
            "CONFIG_ISO9660_FS",
            "CONFIG_JOLIET",
            "CONFIG_UDF_FS",
            "CONFIG_EROFS_FS",
            "CONFIG_CIFS",
            "CONFIG_NFS_FS",
            "CONFIG_NFS_V3",
            "CONFIG_NFS_V4",
            "CONFIG_FUSE_FS",
        ),
        "Encryption, Block & zRAM" to listOf(
            "CONFIG_BLK_DEV_DM",
            "CONFIG_DM_CRYPT",
            "CONFIG_DM_VERITY",
            "CONFIG_BLK_DEV_LOOP",
            "CONFIG_BLK_DEV_NBD",
            "CONFIG_CRYPTO_AES",
            "CONFIG_CRYPTO_XTS",
            "CONFIG_CRYPTO_AES_ARM64_CE",
            "CONFIG_CRYPTO_AES_ARM64_CE_BLK",
            "CONFIG_CRYPTO_SHA2_ARM64_CE",
            "CONFIG_CRYPTO_CHACHA20POLY1305",
            "CONFIG_ZRAM",
            "CONFIG_ZSMALLOC",
            "CONFIG_ZSWAP",
            "CONFIG_CRYPTO_LZ4",
            "CONFIG_CRYPTO_ZSTD",
        ),
        "USB Gadget (configfs)" to listOf(
            "CONFIG_USB_CONFIGFS",
            "CONFIG_USB_CONFIGFS_F_HID",
            "CONFIG_USB_F_HID",
            "CONFIG_USB_CONFIGFS_ACM",
            "CONFIG_USB_CONFIGFS_MASS_STORAGE",
            "CONFIG_USB_CONFIGFS_RNDIS",
            "CONFIG_USB_CONFIGFS_NCM",
            "CONFIG_USB_CONFIGFS_ECM",
            "CONFIG_USB_CONFIGFS_F_UVC",
            "CONFIG_USB_CONFIGFS_F_UAC1",
            "CONFIG_USB_CONFIGFS_F_UAC2",
            "CONFIG_USB_CONFIGFS_F_MIDI",
        ),
        "USB Host, Serial & Ethernet" to listOf(
            "CONFIG_USB_OTG",
            "CONFIG_USB_STORAGE",
            "CONFIG_USB_UAS",
            "CONFIG_USB_ACM",
            "CONFIG_USB_SERIAL",
            "CONFIG_USB_SERIAL_CH341",
            "CONFIG_USB_SERIAL_CP210X",
            "CONFIG_USB_SERIAL_FTDI_SIO",
            "CONFIG_USB_SERIAL_PL2303",
            "CONFIG_USB_NET_DRIVERS",
            "CONFIG_USB_USBNET",
            "CONFIG_USB_NET_AX88179_178A",
            "CONFIG_USB_NET_AX8817X",
            "CONFIG_USB_NET_CDCETHER",
            "CONFIG_USB_NET_CDC_MBIM",
            "CONFIG_USB_NET_QMI_WWAN",
            "CONFIG_USB_NET_RNDIS_HOST",
            "CONFIG_USB_NET_DM9601",
            "CONFIG_USB_NET_SR9700",
            "CONFIG_USB_NET_SMSC95XX",
            "CONFIG_USB_RTL8152",
        ),
        "External Wi-Fi & Monitor Mode" to listOf(
            "CONFIG_CFG80211",
            "CONFIG_MAC80211",
            "CONFIG_MAC80211_MESH",
            "CONFIG_RFKILL",
            "CONFIG_ATH9K_HTC",
            "CONFIG_RT2800USB",
            "CONFIG_RTL8187",
            "CONFIG_RTL8XXXU",
            "CONFIG_RTL88XXAU",
            "CONFIG_MT7601U",
        ),
        "HID, Gamepads, Audio & Video" to listOf(
            "CONFIG_HIDRAW",
            "CONFIG_UHID",
            "CONFIG_INPUT_UINPUT",
            "CONFIG_INPUT_EVDEV",
            "CONFIG_INPUT_JOYDEV",
            "CONFIG_JOYSTICK_XPAD",
            "CONFIG_HID_SONY",
            "CONFIG_HID_PLAYSTATION",
            "CONFIG_HID_NINTENDO",
            "CONFIG_HID_MICROSOFT",
            "CONFIG_HID_LOGITECH",
            "CONFIG_SND_USB_AUDIO",
            "CONFIG_VIDEO_DEV",
            "CONFIG_MEDIA_USB_SUPPORT",
            "CONFIG_USB_VIDEO_CLASS",
        ),
        "Networking, VPN & Bluetooth" to listOf(
            "CONFIG_TUN",
            "CONFIG_BRIDGE",
            "CONFIG_VETH",
            "CONFIG_MACVLAN",
            "CONFIG_VLAN_8021Q",
            "CONFIG_DUMMY",
            "CONFIG_BT",
            "CONFIG_BT_RFCOMM",
            "CONFIG_BT_BNEP",
            "CONFIG_BT_HIDP",
            "CONFIG_TCP_CONG_BBR",
            "CONFIG_TCP_CONG_HTCP",
            "CONFIG_TCP_CONG_WESTWOOD",
            "CONFIG_TCP_CONG_CUBIC",
            "CONFIG_NET_SCH_FQ",
            "CONFIG_NET_SCH_FQ_CODEL",
            "CONFIG_NET_SCH_CAKE",
            "CONFIG_NF_NAT",
            "CONFIG_NF_NAT_MASQUERADE_IPV4",
            "CONFIG_NETFILTER_XT_TARGET_HL",
            "CONFIG_IP_NF_TARGET_TTL",
            "CONFIG_NETFILTER_XT_MATCH_ADDRTYPE",
            "CONFIG_NETFILTER_XT_MATCH_STATE",
            "CONFIG_IP_NF_IPTABLES",
            "CONFIG_IP6_NF_IPTABLES",
            "CONFIG_IP_ADVANCED_ROUTER",
            "CONFIG_IP_MULTIPLE_TABLES",
            "CONFIG_PACKET_MMAP",
            "CONFIG_INET_DIAG",
            "CONFIG_INET_TCP_DIAG",
            "CONFIG_UNIX_DIAG",
            "CONFIG_NETLINK_DIAG",
        ),
        "Governors & I/O Schedulers" to listOf(
            "CONFIG_CPU_FREQ_GOV_SCHEDUTIL",
            "CONFIG_CPU_FREQ_GOV_INTERACTIVE",
            "CONFIG_CPU_FREQ_GOV_ONDEMAND",
            "CONFIG_CPU_FREQ_GOV_CONSERVATIVE",
            "CONFIG_CPU_FREQ_GOV_PERFORMANCE",
            "CONFIG_CPU_FREQ_GOV_POWERSAVE",
            "CONFIG_IOSCHED_CFQ",
            "CONFIG_IOSCHED_DEADLINE",
            "CONFIG_IOSCHED_NOOP",
            "CONFIG_IOSCHED_BFQ",
        ),
    )

    suspend fun getKernelDiagnostics(): KernelDiagnostics {
        val uname = RootShell.exec("uname -r").text.ifBlank { "(unknown)" }

        val runtimeScript = """
            h0=0; [ -e /dev/hidg0 ] && h0=1
            h1=0; [ -e /dev/hidg1 ] && h1=1
            cfgfs=0; grep -q " /config configfs " /proc/mounts 2>/dev/null && cfgfs=1
            tcp=$(cat /proc/sys/net/ipv4/tcp_available_congestion_control 2>/dev/null || echo unavailable)
            sel=$(getenforce 2>/dev/null || echo unknown)
            ksu=0; [ -d /data/adb/ksu ] && ksu=1
            echo "H0=${'$'}h0"
            echo "H1=${'$'}h1"
            echo "CFGFS=${'$'}cfgfs"
            echo "TCP=${'$'}tcp"
            echo "SEL=${'$'}sel"
            echo "KSU=${'$'}ksu"
        """.trimIndent()
        val rtRes = RootShell.exec(runtimeScript)
        val rtMap = rtRes.out.mapNotNull { line ->
            val i = line.indexOf('=')
            if (i > 0) line.substring(0, i) to line.substring(i + 1).trim() else null
        }.toMap()

        val runtimeChecks = listOf(
            RuntimeCheck("configfs mounted", rtMap["CFGFS"] == "1", "/config"),
            RuntimeCheck("HID Keyboard (/dev/hidg0)", rtMap["H0"] == "1", if (rtMap["H0"] == "1") "present" else "absent"),
            RuntimeCheck("HID Mouse (/dev/hidg1)", rtMap["H1"] == "1", if (rtMap["H1"] == "1") "present" else "absent"),
            RuntimeCheck("KSU/BakaSU dir (/data/adb/ksu)", rtMap["KSU"] == "1", if (rtMap["KSU"] == "1") "present" else "absent"),
            RuntimeCheck("SELinux mode", rtMap["SEL"].orEmpty().isNotBlank(), rtMap["SEL"] ?: "unknown"),
            RuntimeCheck("TCP algos available", !rtMap["TCP"].isNullOrBlank() && rtMap["TCP"] != "unavailable", rtMap["TCP"] ?: "unavailable"),
        )

        val existsRes = RootShell.exec("[ -r /proc/config.gz ] && echo OK || echo MISS")
        if (existsRes.text != "OK") {
            return KernelDiagnostics(
                uname = uname,
                configError = "/proc/config.gz not found (CONFIG_IKCONFIG_PROC disabled?)",
                runtimeChecks = runtimeChecks,
                configEntries = emptyList(),
            )
        }

        val cfgRes = RootShell.exec("gzip -dc /proc/config.gz 2>/dev/null || zcat /proc/config.gz 2>/dev/null")
        if (!cfgRes.isSuccess || cfgRes.out.isEmpty()) {
            return KernelDiagnostics(
                uname = uname,
                configError = "Failed to read /proc/config.gz",
                runtimeChecks = runtimeChecks,
                configEntries = emptyList(),
            )
        }

        val cfgMap = mutableMapOf<String, String>()
        for (raw in cfgRes.out) {
            val line = raw.trim()
            when {
                line.startsWith("# CONFIG_") && line.endsWith(" is not set") -> {
                    val key = line.removePrefix("# ").substringBefore(' ')
                    cfgMap[key] = "n"
                }
                line.startsWith("CONFIG_") && '=' in line -> {
                    val key = line.substringBefore('=')
                    val value = line.substringAfter('=')
                    cfgMap[key] = value
                }
            }
        }

        val entries = CONFIG_GROUPS.flatMap { (group, keys) ->
            keys.map { key ->
                ConfigEntry(group, key, cfgMap[key] ?: "missing")
            }
        }

        return KernelDiagnostics(
            uname = uname,
            configError = null,
            runtimeChecks = runtimeChecks,
            configEntries = entries,
        )
    }

    suspend fun getHardwareDiagnostics(): HardwareDiagnostics {
        val usbScript = """
            for dev in /sys/bus/usb/devices/*; do
              [ -d "${'$'}dev" ] || continue
              vid=$(cat "${'$'}dev/idVendor" 2>/dev/null || true)
              pid=$(cat "${'$'}dev/idProduct" 2>/dev/null || true)
              [ -n "${'$'}vid" ] && [ -n "${'$'}pid" ] || continue
              bus="${'$'}{dev##*/}"
              mfg=$(cat "${'$'}dev/manufacturer" 2>/dev/null || true)
              prod=$(cat "${'$'}dev/product" 2>/dev/null || echo "(unknown)")
              ifaces=""
              for ch in "${'$'}dev/${'$'}bus":*; do
                [ -d "${'$'}ch" ] || continue
                inum="${'$'}{ch##*:}"
                if [ -L "${'$'}ch/driver" ]; then
                  drv=$(basename "$(readlink -f "${'$'}ch/driver")")
                else
                  drv="NONE"
                fi
                ifaces="${'$'}{ifaces}${'$'}{ifaces:+,}${'$'}{inum}=${'$'}{drv}"
              done
              echo "USB|${'$'}bus|${'$'}vid:${'$'}pid|${'$'}mfg ${'$'}prod|${'$'}ifaces"
            done
        """.trimIndent()
        val usbRes = RootShell.exec(usbScript)
        val usbDevices = mutableListOf<UsbDeviceInfo>()
        val unboundWarnings = mutableSetOf<String>()
        for (line in usbRes.out) {
            if (!line.startsWith("USB|")) continue
            val cols = line.split('|', limit = 5)
            if (cols.size < 5) continue
            val bus = cols[1]
            val vidPid = cols[2]
            val name = cols[3].trim().ifEmpty { "(unknown)" }
            val drivers = cols[4].split(',').filter { it.isNotBlank() }
            val hasUnbound = drivers.any { it.endsWith("=NONE") }
            if (hasUnbound) {
                unboundWarnings.add("$vidPid $name")
            }
            usbDevices.add(UsbDeviceInfo(bus, vidPid, name, drivers, hasUnbound))
        }

        val netScript = """
            for iface in /sys/class/net/*; do
              [ -e "${'$'}iface" ] || continue
              n="${'$'}{iface##*/}"
              case "${'$'}n" in lo|dummy0|sit0|ip6tnl0|ip_vti0|ip6_vti0) continue ;; esac
              state=$(cat "${'$'}iface/operstate" 2>/dev/null || echo "?")
              drv="-"
              if [ -L "${'$'}iface/device/driver" ]; then
                drv=$(basename "$(readlink -f "${'$'}iface/device/driver")")
              fi
              wifi=0; [ -e "${'$'}iface/wireless" ] && wifi=1
              echo "NET|${'$'}n|${'$'}state|${'$'}drv|${'$'}wifi"
            done
        """.trimIndent()
        val netRes = RootShell.exec(netScript)
        val netInterfaces = netRes.out.mapNotNull { line ->
            if (!line.startsWith("NET|")) return@mapNotNull null
            val cols = line.split('|', limit = 5)
            if (cols.size < 5) return@mapNotNull null
            NetInterfaceInfo(cols[1], cols[2], cols[3], cols[4] == "1")
        }.sortedBy { it.name }

        val acmDevices = RootShell.exec("ls /dev/ttyACM* 2>/dev/null | sort || true").out.filter { it.startsWith("/dev/") }
        val gamepads = RootShell.exec("ls /dev/input/js* 2>/dev/null | sort || true").out.filter { it.startsWith("/dev/") }

        val dmesgRes = RootShell.exec(
            "dmesg 2>/dev/null | grep -iE 'direct-loading|failed to load firmware|firmware:' | tail -n 12 || true"
        )
        val firmwareMessages = dmesgRes.out.filter { it.isNotBlank() }.map { line ->
            val low = line.lowercase()
            val isWarn = listOf("failed", "error", "missing", "not found", "cannot").any { it in low }
            FirmwareMessage(line, isWarn)
        }

        return HardwareDiagnostics(
            usbDevices = usbDevices,
            netInterfaces = netInterfaces,
            acmDevices = acmDevices,
            gamepads = gamepads,
            unboundWarnings = unboundWarnings.sorted(),
            firmwareMessages = firmwareMessages,
        )
    }
}
