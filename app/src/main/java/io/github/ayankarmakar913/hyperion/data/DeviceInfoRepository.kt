package io.github.ayankarmakar913.hyperion.data

import android.os.Build
import android.os.Environment
import android.os.StatFs
import io.github.ayankarmakar913.hyperion.root.RootShell
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HomeDeviceInfo(
    val model: String,
    val codename: String,
    val androidVersion: String,
    val securityPatch: String,
    val romBuild: String,
    val arch: String,
    val selinux: String,
    val uptime: String,
    val kernelRelease: String,
    val kernelCompiler: String,
    val kernelFullVersion: String,
    val rootProvider: String,
    val autoMountModule: String,
    val ksuEnabled: String,
    val susfsEnabled: String,
    val noMountEnabled: String,
    val wireguardEnabled: String,
    val dmCryptEnabled: String,
    val droidSpacesSummary: String,
    val ramUsage: String,
    val dataStorage: String,
    val externalMountsCount: Int,
    val activeHidSummary: String,
    val enabledSafCount: Int,
    val autoMountEnabled: Boolean,
)

object DeviceInfoRepository {
    suspend fun loadHomeInfo(): HomeDeviceInfo {
        val model = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        val codename = Build.DEVICE.ifBlank { Build.BOARD }
        val androidVer = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        val patch = Build.VERSION.SECURITY_PATCH.ifBlank { "unknown" }
        val romBuild = Build.DISPLAY.ifBlank { Build.ID }
        val arch = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "unknown" }

        val dataStorage = runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val freeGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
            val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
            String.format(Locale.US, "%.1f GB / %.1f GB", freeGb, totalGb)
        }.getOrDefault("unavailable")

        val script = """
            echo "UNAME_R=$(uname -r 2>/dev/null || echo unknown)"
            echo "PROC_VER=$(cat /proc/version 2>/dev/null | head -n 1)"
            echo "SELINUX=$(getenforce 2>/dev/null || echo unknown)"
            echo "UPTIME=$(cut -d' ' -f1 /proc/uptime 2>/dev/null || echo 0)"
            mem_t=$(awk '/^MemTotal:/{print $2}' /proc/meminfo 2>/dev/null || echo 0)
            mem_a=$(awk '/^MemAvailable:/{print $2}' /proc/meminfo 2>/dev/null || echo 0)
            echo "MEM=${'$'}mem_t|${'$'}mem_a"
            mod_ver="not installed"
            if [ -f /data/adb/modules/hyperion-automount/module.prop ]; then
              mod_ver=$(grep '^version=' /data/adb/modules/hyperion-automount/module.prop | head -n 1 | cut -d= -f2)
              [ -f /data/adb/modules/hyperion-automount/disable ] && mod_ver="${'$'}mod_ver (disabled)"
            fi
            echo "MOD_VER=${'$'}mod_ver"
            root="unknown"
            if [ -d /data/adb/ksu ]; then
              if ls /data/adb/ksu/bin/ksud >/dev/null 2>&1; then
                kv=$(/data/adb/ksu/bin/ksud --version 2>/dev/null | head -n 1 || echo "")
                root="KernelSU / BakaSU${'$'}{kv:+ (${'$'}kv)}"
              else
                root="KernelSU / BakaSU"
              fi
            elif [ -d /data/adb/magisk ]; then
              mv=$(magisk -v 2>/dev/null || echo "")
              root="Magisk${'$'}{mv:+ (${'$'}mv)}"
            elif [ -d /data/adb/ap ]; then
              root="APatch"
            fi
            echo "ROOT_PROV=${'$'}root"
            h_links=""
            [ -L /config/usb_gadget/g1/configs/b.1/hid.usb0 ] && h_links="kbd"
            [ -L /config/usb_gadget/g1/configs/b.1/hid.usb1 ] && h_links="${'$'}h_links${'$'}{h_links:+, }mouse"
            [ -z "${'$'}h_links" ] && h_links="off"
            echo "HID_SUM=${'$'}h_links"
        """.trimIndent()

        val res = RootShell.exec(script)
        val map = res.out.mapNotNull { line ->
            val i = line.indexOf('=')
            if (i > 0) line.substring(0, i) to line.substring(i + 1).trim() else null
        }.toMap()

        // Parse /proc/config.gz directly in Kotlin to avoid Android toybox sh/printf ARG_MAX limits (~138 KB config)
        val cfgMap = mutableMapOf<String, String>()
        val cfgRes = RootShell.exec("gzip -dc /proc/config.gz 2>/dev/null || zcat /proc/config.gz 2>/dev/null")
        if (cfgRes.isSuccess) {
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
        }

        val procVer = map["PROC_VER"].orEmpty()
        val compiler = Regex("""\(([^)]*clang[^)]*|[^)]*gcc[^)]*)\)""", RegexOption.IGNORE_CASE)
            .findAll(procVer)
            .firstOrNull { !it.groupValues[1].contains('@') }
            ?.groupValues?.get(1)
            ?: "unknown"

        val uptimeSec = map["UPTIME"]?.toDoubleOrNull()?.toLong() ?: 0L
        val uptimeStr = formatUptime(uptimeSec)

        val memParts = map["MEM"]?.split('|').orEmpty()
        val memTotalKb = memParts.getOrNull(0)?.toLongOrNull() ?: 0L
        val memAvailKb = memParts.getOrNull(1)?.toLongOrNull() ?: 0L
        val ramUsage = if (memTotalKb > 0) {
            val usedMb = ((memTotalKb - memAvailKb).coerceAtLeast(0)) / 1024.0
            val totalMb = memTotalKb / 1024.0
            String.format(Locale.US, "%.0f MB / %.0f MB", usedMb, totalMb)
        } else {
            "unavailable"
        }

        val nsKeys = listOf(
            "CONFIG_NAMESPACES", "CONFIG_PID_NS", "CONFIG_NET_NS", "CONFIG_USER_NS",
            "CONFIG_UTS_NS", "CONFIG_IPC_NS", "CONFIG_SYSVIPC", "CONFIG_OVERLAY_FS",
            "CONFIG_CGROUP_DEVICE", "CONFIG_MEMCG", "CONFIG_SECCOMP_FILTER",
        )
        val nsOn = nsKeys.count { cfgMap[it] == "y" || cfgMap[it] == "m" }

        val mountsCount = DrivesRepository.getExternalMounts().size
        val safCount = HyperionStateStore.getSafRoots().size
        val amEnabled = HyperionStateStore.getAutoMountEnabled()

        fun badgeVal(key: String): String = when (cfgMap[key]) {
            "y" -> "ON"
            "m" -> "MOD"
            "n" -> "OFF"
            else -> "MISS"
        }

        return HomeDeviceInfo(
            model = model,
            codename = codename,
            androidVersion = androidVer,
            securityPatch = patch,
            romBuild = romBuild,
            arch = arch,
            selinux = map["SELINUX"].orEmpty().ifBlank { "unknown" },
            uptime = uptimeStr,
            kernelRelease = map["UNAME_R"].orEmpty().ifBlank { "unknown" },
            kernelCompiler = compiler,
            kernelFullVersion = procVer.ifBlank { "unknown" },
            rootProvider = map["ROOT_PROV"].orEmpty().ifBlank { "unknown" },
            autoMountModule = map["MOD_VER"].orEmpty().ifBlank { "not installed" },
            ksuEnabled = badgeVal("CONFIG_KSU"),
            susfsEnabled = badgeVal("CONFIG_KSU_SUSFS"),
            noMountEnabled = badgeVal("CONFIG_NOMOUNT"),
            wireguardEnabled = badgeVal("CONFIG_WIREGUARD"),
            dmCryptEnabled = badgeVal("CONFIG_DM_CRYPT"),
            droidSpacesSummary = "$nsOn / ${nsKeys.size} ON",
            ramUsage = ramUsage,
            dataStorage = dataStorage,
            externalMountsCount = mountsCount,
            activeHidSummary = map["HID_SUM"].orEmpty().ifBlank { "off" },
            enabledSafCount = safCount,
            autoMountEnabled = amEnabled,
        )
    }

    suspend fun exportDiagnosticsReport(): Result<String> = runCatching {
        val ts = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val outPath = "/sdcard/Download/hyperion-report-$ts.txt"
        val home = loadHomeInfo()
        val diag = DiagnosticsRepository.getKernelDiagnostics()
        val hw = DiagnosticsRepository.getHardwareDiagnostics()

        val sb = StringBuilder()
        sb.appendLine("Hyperion Manager Diagnostics Report — $ts")
        sb.appendLine("=".repeat(52))
        sb.appendLine("Device       : ${home.model} (${home.codename})")
        sb.appendLine("Android      : ${home.androidVersion} (patch ${home.securityPatch})")
        sb.appendLine("Build        : ${home.romBuild}")
        sb.appendLine("Kernel       : ${home.kernelRelease}")
        sb.appendLine("Compiler     : ${home.kernelCompiler}")
        sb.appendLine("Full version : ${home.kernelFullVersion}")
        sb.appendLine("SELinux      : ${home.selinux}")
        sb.appendLine("Root         : ${home.rootProvider}")
        sb.appendLine("AutoMount    : ${home.autoMountModule} (toggle=${if (home.autoMountEnabled) "ON" else "OFF"})")
        sb.appendLine("RAM          : ${home.ramUsage}")
        sb.appendLine("/data        : ${home.dataStorage}")
        sb.appendLine("Uptime       : ${home.uptime}")
        sb.appendLine()
        sb.appendLine("── Kernel Config Features (${diag.configEntries.size}) ──")
        if (diag.configError != null) {
            sb.appendLine(diag.configError)
        } else {
            diag.configEntries.groupBy { it.group }.forEach { (g, items) ->
                sb.appendLine("[$g]")
                items.forEach { e -> sb.appendLine("  ${e.key}=${e.value}") }
            }
        }
        sb.appendLine()
        sb.appendLine("── USB Devices (${hw.usbDevices.size}) ──")
        hw.usbDevices.forEach { sb.appendLine("  ${it.busId} ${it.vidPid} ${it.name} [${it.drivers.joinToString(",")}]") }
        sb.appendLine("── Network Interfaces (${hw.netInterfaces.size}) ──")
        hw.netInterfaces.forEach { sb.appendLine("  ${it.name} state=${it.state} driver=${it.driver} wifi=${it.isWifi}") }
        sb.appendLine("── ACM / Gamepads ──")
        sb.appendLine("  ACM     : ${hw.acmDevices.joinToString(", ").ifBlank { "(none)" }}")
        sb.appendLine("  Gamepad : ${hw.gamepads.joinToString(", ").ifBlank { "(none)" }}")
        sb.appendLine("── Firmware Warnings ──")
        hw.unboundWarnings.forEach { sb.appendLine("  UNBOUND: $it") }
        hw.firmwareMessages.forEach { sb.appendLine("  ${it.line}") }

        val res = RootShell.exec(
            "mkdir -p /sdcard/Download && printf '%s' ${RootShell.shQuote(sb.toString())} > ${RootShell.shQuote(outPath)}"
        )
        if (!res.isSuccess) throw IllegalStateException(res.text.ifBlank { "Failed to write $outPath" })
        outPath
    }

    private fun formatUptime(totalSeconds: Long): String {
        val days = totalSeconds / 86400
        val hours = (totalSeconds % 86400) / 3600
        val mins = (totalSeconds % 3600) / 60
        return buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0 || days > 0) append("${hours}h ")
            append("${mins}m")
        }
    }
}
