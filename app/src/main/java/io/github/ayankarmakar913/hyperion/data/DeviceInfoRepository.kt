package io.github.ayankarmakar913.hyperion.data

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.os.StatFs
import io.github.ayankarmakar913.hyperion.BuildConfig
import io.github.ayankarmakar913.hyperion.root.RootShell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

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

    suspend fun exportDiagnosticsReport(context: Context): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val now = Date()
            val ts = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(now)
            val utcIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(now)
            val fileName = "hyperion-diagnostics-$ts.zip"
            val outPath = "/sdcard/Download/$fileName"
            val tmpZip = File(context.cacheDir, fileName)

            val home = loadHomeInfo()
            val diag = DiagnosticsRepository.getKernelDiagnostics()
            val hw = DiagnosticsRepository.getHardwareDiagnostics()
            val hid = HidGadgetRepository.getStatus()
            val helpers = DrivesRepository.checkHelpers()
            val settings = AppPreferences.settings.value

            suspend fun capture(cmd: String): String {
                val res = RootShell.exec(cmd)
                val body = res.out.joinToString("\n")
                return if (body.isBlank()) "(no output; exit=${res.code})" else body
            }

            fun redactSensitive(input: String): String {
                var out = input
                out = out.replace(
                    Regex("""(?i)(androidboot\.serialno|androidboot\.ap_serial|serialno|ro\.serialno|ro\.boot\.serialno|imei|meid|imsi|iccid|bt_mac|wifi\.mac|macaddr|auth_token|password|passwd|secret)(\s*[:=]\s*)([^\s\n]+)"""),
                    "$1$2<REDACTED>",
                )
                return out
            }

            val files = linkedMapOf<String, String>()

            // 1. Kernel diagnostics (same grouped view as Diagnostics tab + runtime checks)
            files["01-kernel-features.txt"] = buildString {
                appendLine("=== Kernel Config Features (${diag.configEntries.size}) ===")
                if (diag.configError != null) {
                    appendLine(diag.configError)
                } else {
                    diag.configEntries.groupBy { it.group }.forEach { (g, items) ->
                        appendLine("\n[$g]")
                        items.forEach { e -> appendLine("  ${e.key}=${e.value}") }
                    }
                }
                appendLine("\n=== Runtime Checks (${diag.runtimeChecks.size}) ===")
                diag.runtimeChecks.forEach { rc ->
                    appendLine("  [${if (rc.ok) "OK" else "MISS"}] ${rc.label}: ${rc.detail}")
                }
            }

            // 2. Full decompressed /proc/config.gz
            files["02-kernel-config.txt"] = capture(
                "gzip -dc /proc/config.gz 2>/dev/null || zcat /proc/config.gz 2>/dev/null || echo '(unavailable)'"
            )

            // 3. Storage, mounts, block devices, and helper binaries
            files["03-storage-and-mounts.txt"] = buildString {
                appendLine("=== Helper Binaries ===")
                helpers.forEach { h ->
                    appendLine("  [${if (h.installed) "OK" else "MISS"}] ${h.binary} (termux pkg: ${h.termuxPkg})")
                }
                appendLine("\n=== External Mounts (App View) ===")
                val extMounts = runCatching { DrivesRepository.getExternalMounts() }.getOrDefault(emptyList())
                if (extMounts.isEmpty()) appendLine("  (none)")
                extMounts.forEach { m -> appendLine("  ${m.source} -> ${m.target} [${m.fsType}] opts=${m.options}") }
                appendLine("\n=== Block Devices (App View) ===")
                val devs = runCatching { DrivesRepository.detectRemovableBlocks() }.getOrDefault(emptyList())
                if (devs.isEmpty()) appendLine("  (none)")
                devs.forEach { d ->
                    appendLine("  ${d.path} size=${d.sizeHuman} fs=${d.fsType} label='${d.label}' ro=${d.readOnly} mounts=${d.mounts}")
                }
                appendLine("\n=== /proc/mounts ===")
                appendLine(capture("cat /proc/mounts 2>/dev/null"))
                appendLine("\n=== /proc/partitions ===")
                appendLine(capture("cat /proc/partitions 2>/dev/null"))
                appendLine("\n=== df -h ===")
                appendLine(capture("df -h 2>/dev/null"))
                appendLine("\n=== /dev/block & /dev/block/mapper ===")
                appendLine(capture("ls -la /dev/block /dev/block/mapper 2>/dev/null"))
                appendLine("\n=== blkid ===")
                appendLine(capture("blkid 2>/dev/null"))
                appendLine("\n=== /mnt/media_rw & /sdcard/External ===")
                appendLine(capture("ls -la /mnt/media_rw /sdcard/External 2>/dev/null"))
            }

            // 4. Shared state, LUKS metadata (never passphrases), and AutoMount module layout
            files["04-luks-and-state.txt"] = buildString {
                appendLine("=== /data/adb/hyperion-ctl/state.json ===")
                appendLine(capture("cat /data/adb/hyperion-ctl/state.json 2>/dev/null || echo '(missing)'"))
                appendLine("\n=== /data/adb/modules/hyperion-automount ===")
                appendLine(capture("ls -la /data/adb/modules/hyperion-automount /data/adb/modules/hyperion-automount/bin /data/adb/modules/hyperion-automount/lib 2>/dev/null || echo '(module not installed)'"))
                appendLine("\n=== module.prop ===")
                appendLine(capture("cat /data/adb/modules/hyperion-automount/module.prop 2>/dev/null || echo '(missing)'"))
                appendLine("\n=== AutoMount / LUKS runtime state dirs ===")
                appendLine(capture("ls -la /data/local/tmp/hyperion-automount-state /data/local/tmp/hyperion-luks-state /data/local/tmp/hyperion-luks-prompted 2>/dev/null || true"))
                appendLine("\n=== State file contents (metadata only) ===")
                appendLine(capture("head -n 50 /data/local/tmp/hyperion-automount-state/* /data/local/tmp/hyperion-luks-state/* /data/local/tmp/hyperion-luks-prompted/* 2>/dev/null || echo '(none)'"))
                appendLine("\n=== cryptsetup & dmsetup ===")
                appendLine(capture("which cryptsetup 2>/dev/null; cryptsetup --version 2>/dev/null || true; dmsetup ls 2>/dev/null || true; dmsetup status 2>/dev/null || true"))
                appendLine("\n=== /proc/crypto (aes/xts entries) ===")
                appendLine(capture("awk 'BEGIN{RS=\"\\n\\n\"} /aes|xts/{print \$0\"\\n\"}' /proc/crypto 2>/dev/null"))
            }

            // 5. AutoMount daemon log (already rotated to <= 256 KB by service.sh)
            files["05-automount.log"] = capture(
                "tail -c 262144 /data/local/tmp/hyperion-automount.log 2>/dev/null || echo '(no automount log)'"
            )

            // 6. USB HID Gadget configfs state
            files["06-usb-hid-gadget.txt"] = buildString {
                appendLine("=== HidGadgetRepository.getStatus() ===")
                appendLine("configfsMounted : ${hid.configfsMounted}")
                appendLine("availableUdc    : ${hid.availableUdc}")
                appendLine("activeGadget    : ${hid.activeGadget}")
                appendLine("isStandalone    : ${hid.isStandalone}")
                appendLine("boundUdc        : ${hid.boundUdc}")
                appendLine("functions       : ${hid.functions.joinToString(", ").ifBlank { "(none)" }}")
                appendLine("hidg0Present    : ${hid.hidg0Present} (kbdLinked=${hid.kbdLinked}, kbdNode=${hid.kbdNode})")
                appendLine("hidg1Present    : ${hid.hidg1Present} (mouseLinked=${hid.mouseLinked}, mouseNode=${hid.mouseNode})")
                appendLine("\n=== /dev/hidg* ===")
                appendLine(capture("ls -la /dev/hidg* 2>/dev/null || echo '(none)'"))
                appendLine("\n=== /sys/class/udc ===")
                appendLine(capture("ls -la /sys/class/udc 2>/dev/null || echo '(none)'"))
                appendLine("\n=== /config/usb_gadget tree (depth 4) ===")
                appendLine(capture("find /config/usb_gadget -maxdepth 4 -ls 2>/dev/null || echo '(unavailable)'"))
                appendLine("\n=== USB properties ===")
                appendLine(capture("for p in sys.usb.config sys.usb.state sys.usb.ffs.ready persist.sys.usb.config sys.usb.controller; do echo \"\$p=\$(getprop \$p)\"; done"))
            }

            // 7. Hardware, USB, network, ACM, gamepads, firmware warnings
            files["07-hardware-network.txt"] = buildString {
                appendLine("=== USB Devices (${hw.usbDevices.size}) ===")
                hw.usbDevices.forEach {
                    appendLine("  ${it.busId} ${it.vidPid} ${it.name} [${it.drivers.joinToString(",")}]")
                }
                appendLine("\n=== Network Interfaces (${hw.netInterfaces.size}) ===")
                hw.netInterfaces.forEach {
                    appendLine("  ${it.name} state=${it.state} driver=${it.driver} wifi=${it.isWifi}")
                }
                appendLine("\n=== ACM / Gamepads ===")
                appendLine("  ACM     : ${hw.acmDevices.joinToString(", ").ifBlank { "(none)" }}")
                appendLine("  Gamepad : ${hw.gamepads.joinToString(", ").ifBlank { "(none)" }}")
                appendLine("\n=== Unbound & Firmware Warnings ===")
                hw.unboundWarnings.forEach { appendLine("  UNBOUND: $it") }
                hw.firmwareMessages.forEach { appendLine("  ${it.line}") }
                appendLine("\n=== lsusb ===")
                appendLine(capture("lsusb 2>/dev/null || echo '(lsusb unavailable)'"))
                appendLine("\n=== ip addr / ip route ===")
                appendLine(capture("ip addr 2>/dev/null; echo '---'; ip route 2>/dev/null"))
                appendLine("\n=== /proc/net/dev ===")
                appendLine(capture("cat /proc/net/dev 2>/dev/null"))
                appendLine("\n=== Device nodes (ttyACM/ttyUSB/js) ===")
                appendLine(capture("ls -la /dev/ttyACM* /dev/ttyUSB* /dev/input/js* 2>/dev/null || echo '(none)'"))
            }

            // 8. System properties (sanitized), modules, filesystems, cmdline (redacted)
            files["08-system-props-and-modules.txt"] = buildString {
                appendLine("=== Installed Root Modules (/data/adb/modules) ===")
                appendLine(capture("ls -la /data/adb/modules 2>/dev/null; for m in /data/adb/modules/*/module.prop; do [ -f \"\$m\" ] && echo \"--- \$m ---\" && cat \"\$m\" && [ -f \"\${m%/*}/disable\" ] && echo '(DISABLED)'; done"))
                appendLine("\n=== /proc/filesystems ===")
                appendLine(capture("cat /proc/filesystems 2>/dev/null"))
                appendLine("\n=== /proc/cmdline (redacted) ===")
                appendLine(redactSensitive(capture("cat /proc/cmdline 2>/dev/null")))
                appendLine("\n=== Selected System Properties (sanitized) ===")
                val rawProps = capture(
                    "getprop 2>/dev/null | grep -iE '\\[(ro\\.product|ro\\.build|ro\\.board|ro\\.hardware|ro\\.boot\\.|sys\\.usb|persist\\.sys\\.usb|ro\\.crypto|ro\\.vendor\\.build|ro\\.treble|ro\\.kernel|dalvik\\.vm)' | sort"
                )
                appendLine(
                    rawProps.lineSequence()
                        .filterNot { line ->
                            Regex("""(?i)(serial|imei|meid|imsi|iccid|android_id|mac|btaddr|wifi\.addr|phone|sim)""")
                                .containsMatchIn(line)
                        }
                        .joinToString("\n")
                )
            }

            // 9. Kernel ring buffer (capped to latest 2500 lines / ~512 KB)
            files["09-dmesg.txt"] = redactSensitive(
                capture("(dmesg -T 2>/dev/null || dmesg 2>/dev/null) | tail -n 2500 | tail -c 524288")
            )

            // 10. Logcat (crash buffer + filtered Hyperion/storage/USB/SELinux + recent tail)
            files["10-logcat-hyperion.txt"] = buildString {
                appendLine("=== logcat crash buffer (last 500 lines) ===")
                appendLine(capture("logcat -d -b crash -t 500 2>/dev/null"))
                appendLine("\n=== Hyperion / AndroidRuntime / DocumentsProvider / USB / vold / AVC ===")
                appendLine(
                    capture(
                        "logcat -d -b main,system -t 2000 2>/dev/null | grep -iE 'hyperion|AndroidRuntime|DocumentsProvider|UnlockLuks|LuksAction|cryptsetup|vold|usb_gadget|hidg|avc: denied' | tail -n 800"
                    )
                )
            }.let(::redactSensitive)

            // 11. SELinux, identity, related packages & Hyperion dumpsys
            files["11-selinux-and-packages.txt"] = buildString {
                appendLine("=== Identity & Kernel ===")
                appendLine(capture("id 2>/dev/null; uname -a 2>/dev/null; getenforce 2>/dev/null"))
                appendLine("\n=== Related Packages ===")
                appendLine(capture("pm list packages 2>/dev/null | grep -iE 'hyperion|termux|magisk|ksu|bakasu|resuki|apatch|documentsui|files|mixplorer' | sort"))
                appendLine("\n=== dumpsys package io.github.ayankarmakar913.hyperion (summary) ===")
                appendLine(
                    capture(
                        "dumpsys package io.github.ayankarmakar913.hyperion 2>/dev/null | sed -n '/Packages:/,/Dexopt state:/p' | head -n 160"
                    )
                )
            }.let(::redactSensitive)

            // 00. Summary written first in ZIP order
            val orderedFiles = linkedMapOf<String, String>()
            orderedFiles["00-summary.txt"] = buildString {
                appendLine("Hyperion Manager Full Diagnostics Bundle")
                appendLine("=".repeat(56))
                appendLine("Generated (local): $ts")
                appendLine("Generated (UTC)  : $utcIso")
                appendLine("App Version      : v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}, ${BuildConfig.BUILD_TYPE})")
                appendLine("App ID           : ${BuildConfig.APPLICATION_ID}")
                appendLine()
                appendLine("[Device]")
                appendLine("  Model          : ${home.model} (${home.codename})")
                appendLine("  Board / ABI    : ${Build.BOARD} / ${Build.SUPPORTED_ABIS.joinToString(", ")}")
                appendLine("  Android        : ${home.androidVersion} (patch ${home.securityPatch})")
                appendLine("  ROM Build      : ${home.romBuild}")
                appendLine("  Fingerprint    : ${Build.FINGERPRINT}")
                appendLine("  RAM            : ${home.ramUsage}")
                appendLine("  /data Storage  : ${home.dataStorage}")
                appendLine("  Uptime         : ${home.uptime}")
                appendLine()
                appendLine("[Kernel & Root]")
                appendLine("  Release        : ${home.kernelRelease}")
                appendLine("  Compiler       : ${home.kernelCompiler}")
                appendLine("  Full Version   : ${home.kernelFullVersion}")
                appendLine("  SELinux        : ${home.selinux}")
                appendLine("  Root Provider  : ${home.rootProvider}")
                appendLine("  AutoMount Mod  : ${home.autoMountModule} (shared toggle=${if (home.autoMountEnabled) "ON" else "OFF"})")
                appendLine("  Key Flags      : KSU=${home.ksuEnabled} SuSFS=${home.susfsEnabled} NoMount=${home.noMountEnabled} WG=${home.wireguardEnabled} DM_CRYPT=${home.dmCryptEnabled}")
                appendLine("  DroidSpaces    : ${home.droidSpacesSummary}")
                appendLine("  External Mounts: ${home.externalMountsCount}")
                appendLine("  SAF Roots (ON) : ${home.enabledSafCount}")
                appendLine("  USB HID        : ${home.activeHidSummary}")
                appendLine()
                appendLine("[App Settings]")
                appendLine("  UI Engine      : ${if (settings.liquidGlassEnabled) "Liquid Glass" else "Miuix"}")
                appendLine("  Frosted Glass  : ${settings.frostedGlassEnabled}")
                appendLine("  Status Blur    : ${settings.progressiveStatusBlurEnabled}")
                appendLine("  Theme / AMOLED : ${settings.themeMode.key} / amoled=${settings.amoledEnabled}")
                appendLine("  Language       : ${settings.language.code}")
                appendLine("  Haptics/Sounds : haptics=${settings.hapticsEnabled} / touchSounds=${settings.touchSoundsEnabled}")
                appendLine("  Colors         : toggle=${settings.toggleColorHex} accent=${settings.accentColorHex} tab=${settings.activeTabColorHex}")
                appendLine()
                appendLine("[Bundle Contents]")
                appendLine("  - 00-summary.txt")
                files.keys.forEach { appendLine("  - $it") }
                appendLine()
                appendLine("Note: Serial numbers, IMEI/MEID, MAC addresses, and LUKS passphrases are excluded/redacted.")
            }
            orderedFiles.putAll(files)

            try {
                ZipOutputStream(BufferedOutputStream(FileOutputStream(tmpZip))).use { zos ->
                    zos.setLevel(Deflater.DEFAULT_COMPRESSION)
                    for ((entryName, content) in orderedFiles) {
                        val bytes = content.toByteArray(StandardCharsets.UTF_8)
                        zos.putNextEntry(ZipEntry(entryName))
                        zos.write(bytes)
                        zos.closeEntry()
                    }
                }
                val copyRes = RootShell.exec(
                    "mkdir -p /sdcard/Download && cp -f ${RootShell.shQuote(tmpZip.absolutePath)} ${RootShell.shQuote(outPath)} && chmod 664 ${RootShell.shQuote(outPath)} && test -s ${RootShell.shQuote(outPath)}"
                )
                if (!copyRes.isSuccess) {
                    throw IllegalStateException(copyRes.text.ifBlank { "Failed to write $outPath" })
                }
                val sizeKb = (tmpZip.length() + 1023L) / 1024L
                val sizeLabel = if (sizeKb >= 1024L) {
                    String.format(Locale.US, "%.2f MB", sizeKb / 1024.0)
                } else {
                    "$sizeKb KB"
                }
                runCatching {
                    MediaScannerConnection.scanFile(context, arrayOf(outPath), arrayOf("application/zip"), null)
                }
                "$outPath\n(${orderedFiles.size} files, $sizeLabel)"
            } finally {
                runCatching { tmpZip.delete() }
            }
        }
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
