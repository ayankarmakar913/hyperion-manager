package io.github.ayankarmakar913.hyperion.data

import io.github.ayankarmakar913.hyperion.root.RootShell

object DiagnosticsRepository {
    private val CONFIG_GROUPS: List<Pair<String, List<String>>> = listOf(
        "Core & Root" to listOf(
            "CONFIG_KSU",
            "CONFIG_KSU_SUSFS",
            "CONFIG_NOMOUNT",
            "CONFIG_WIREGUARD",
            "CONFIG_IKCONFIG_PROC",
        ),
        "DroidSpaces / Containers" to listOf(
            "CONFIG_NAMESPACES",
            "CONFIG_PID_NS",
            "CONFIG_NET_NS",
            "CONFIG_USER_NS",
            "CONFIG_UTS_NS",
            "CONFIG_IPC_NS",
            "CONFIG_SYSVIPC",
            "CONFIG_OVERLAY_FS",
            "CONFIG_CGROUP_DEVICE",
            "CONFIG_MEMCG",
            "CONFIG_SECCOMP_FILTER",
        ),
        "Filesystems" to listOf(
            "CONFIG_EXFAT_FS",
            "CONFIG_NTFS_FS",
            "CONFIG_NTFS_RW",
            "CONFIG_F2FS_FS",
            "CONFIG_BTRFS_FS",
            "CONFIG_HFS_FS",
            "CONFIG_HFSPLUS_FS",
            "CONFIG_SQUASHFS",
            "CONFIG_ISO9660_FS",
            "CONFIG_UDF_FS",
            "CONFIG_CIFS",
            "CONFIG_NFS_FS",
        ),
        "USB, Wi-Fi & Input" to listOf(
            "CONFIG_USB_CONFIGFS_F_HID",
            "CONFIG_MAC80211",
            "CONFIG_CFG80211",
            "CONFIG_USB_ACM",
            "CONFIG_USB_NET_AX88179_178A",
            "CONFIG_USB_NET_CDC_MBIM",
            "CONFIG_USB_NET_QMI_WWAN",
            "CONFIG_USB_NET_RNDIS_HOST",
            "CONFIG_USB_NET_DM9601",
            "CONFIG_USB_NET_SR9700",
            "CONFIG_USB_NET_SMSC95XX",
            "CONFIG_JOYSTICK_XPAD",
            "CONFIG_INPUT_JOYDEV",
            "CONFIG_SND_USB_AUDIO",
        ),
        "TCP Algos (read-only check)" to listOf(
            "CONFIG_TCP_CONG_BBR",
            "CONFIG_TCP_CONG_HTCP",
            "CONFIG_TCP_CONG_WESTWOOD",
            "CONFIG_TCP_CONG_CUBIC",
            "CONFIG_NETFILTER_XT_TARGET_HL",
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
