package io.github.ayankarmakar913.hyperion.data

import io.github.ayankarmakar913.hyperion.root.CmdResult
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.root.RootShell.shQuote
import java.util.Locale

object DrivesRepository {
    const val DEFAULT_MNT_ROOT = "/mnt/media_rw"
    const val LINK_BASE = "/sdcard/External"
    const val STATE_JSON = "/data/adb/hyperion-ctl/state.json"
    const val AUTOMOUNT_STATE_DIR = "/data/local/tmp/hyperion-automount-state"

    fun sanitizeName(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_')

    suspend fun getAutoMountEnabled(): Boolean = HyperionStateStore.getAutoMountEnabled()

    suspend fun setAutoMountEnabled(enabled: Boolean): CmdResult =
        HyperionStateStore.setAutoMountEnabled(enabled)

    private suspend fun ensureExternalSymlink(mountPoint: String) {
        val clean = mountPoint.trimEnd('/')
        if (clean.startsWith("$DEFAULT_MNT_ROOT/")) {
            val name = clean.substringAfterLast('/')
            if (name.isNotBlank()) {
                RootShell.exec(
                    "mkdir -p ${shQuote(LINK_BASE)} && ln -sfn ${shQuote(clean)} ${shQuote("$LINK_BASE/$name")}"
                )
            }
        }
    }

    private suspend fun cleanupMountArtifacts(target: String) {
        val clean = target.trimEnd('/')
        val script = """
            TGT=${shQuote(clean)}
            if [ -d ${shQuote(LINK_BASE)} ]; then
              for l in ${shQuote(LINK_BASE)}/*; do
                [ -L "${'$'}l" ] || continue
                dest=$(readlink "${'$'}l" 2>/dev/null || true)
                [ "${'$'}dest" = "${'$'}TGT" ] && rm -f "${'$'}l" 2>/dev/null || true
              done
            fi
            case "${'$'}TGT" in
              ${shQuote("$DEFAULT_MNT_ROOT/")}*) rmdir "${'$'}TGT" 2>/dev/null || true ;;
            esac
            if [ -d ${shQuote(AUTOMOUNT_STATE_DIR)} ]; then
              for sf in ${shQuote(AUTOMOUNT_STATE_DIR)}/*; do
                [ -f "${'$'}sf" ] || continue
                mdir=$(cut -d'|' -f2 "${'$'}sf" 2>/dev/null || true)
                [ "${'$'}mdir" = "${'$'}TGT" ] && rm -f "${'$'}sf" 2>/dev/null || true
              done
            fi
        """.trimIndent()
        RootShell.exec(script)
    }

    private val INTERNAL_BLOCK_REGEX = Regex("^(mmcblk0|dm-|zram|ram|loop|nbd|mtd)")
    private val REMOVABLE_BLOCK_REGEX = Regex("^(mmcblk[1-9]\\d*(p\\d+)?|sd[a-z]+\\d*)$")

    private val NETWORK_OR_EXT_FS = setOf(
        "cifs", "nfs", "nfs4", "btrfs", "exfat", "ntfs", "fuseblk",
        "hfs", "hfsplus", "iso9660", "udf", "f2fs",
    )

    val MOUNT_FS_OPTIONS = listOf(
        "auto" to "auto (let kernel probe)",
        "exfat" to "exFAT",
        "ntfs" to "NTFS (kernel driver)",
        "ntfs-3g" to "NTFS (ntfs-3g FUSE RW)",
        "ext4" to "ext4",
        "f2fs" to "F2FS",
        "btrfs" to "BTRFS",
        "hfsplus" to "HFS+ (macOS)",
        "hfs" to "HFS (legacy macOS)",
        "iso9660" to "ISO9660 (read-only)",
        "udf" to "UDF (read-only)",
        "vfat" to "FAT32 / vfat",
    )

    val FORMAT_FS_OPTIONS = listOf(
        "exfat" to Triple("mkfs.exfat", "exfatprogs", "exFAT — best for SD/OTG"),
        "ntfs" to Triple("mkfs.ntfs", "ntfs-3g", "NTFS (-f) — Windows"),
        "vfat" to Triple("mkfs.vfat", "dosfstools", "FAT32 (-F 32) — universal"),
        "ext4" to Triple("mkfs.ext4", "e2fsprogs", "ext4 (-F) — Linux"),
        "f2fs" to Triple("mkfs.f2fs", "f2fs-tools", "F2FS (-f) — flash-friendly"),
        "btrfs" to Triple("mkfs.btrfs", "btrfs-progs", "BTRFS (-f) — Linux SSD"),
        "hfsplus" to Triple("mkfs.hfsplus", "hfsprogs", "HFS+ — macOS"),
    )

    private val HELPER_SPECS = listOf(
        Triple("ntfs-3g", "ntfs-3g", "NTFS read/write FUSE mount"),
        Triple("mkfs.ntfs", "ntfs-3g", "NTFS format"),
        Triple("mkfs.exfat", "exfatprogs", "exFAT format"),
        Triple("fsck.exfat", "exfatprogs", "exFAT check"),
        Triple("mkfs.ext4", "e2fsprogs", "ext4 format"),
        Triple("mkfs.f2fs", "f2fs-tools", "F2FS format"),
        Triple("mkfs.btrfs", "btrfs-progs", "BTRFS format (optional)"),
        Triple("mkfs.hfsplus", "hfsprogs", "HFS+ format (optional)"),
        Triple("mkfs.vfat", "dosfstools", "FAT32 format"),
        Triple("mount.cifs", "cifs-utils", "CIFS / SMB mount helper"),
        Triple("mount.nfs", "nfs-utils", "NFS mount helper (optional)"),
        Triple("cryptsetup", "cryptsetup", "LUKS2 encrypted drive unlock"),
        Triple("blkid", "util-linux", "UUID / filesystem label detection"),
    )

    fun isInternalBlock(name: String): Boolean = INTERNAL_BLOCK_REGEX.containsMatchIn(name)

    fun humanSize(bytes: Long): String {
        var value = bytes.toDouble()
        val units = arrayOf("B", "KiB", "MiB", "GiB", "TiB")
        for (u in units) {
            if (value < 1024.0 || u == "TiB") {
                return if (u == "B") "$bytes B" else String.format(Locale.US, "%.1f %s", value, u)
            }
            value /= 1024.0
        }
        return "$bytes B"
    }

    suspend fun getAllMounts(): List<ExternalMount> {
        val res = RootShell.exec("cat /proc/mounts 2>/dev/null")
        if (!res.isSuccess) return emptyList()
        return res.out.mapNotNull { line ->
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size >= 4) {
                ExternalMount(parts[0], parts[1], parts[2], parts[3])
            } else {
                null
            }
        }
    }

    suspend fun getExternalMounts(): List<ExternalMount> = getAllMounts().filter {
        it.target.startsWith("/mnt/") ||
            it.target.startsWith("/storage/") ||
            it.fsType in NETWORK_OR_EXT_FS
    }

    suspend fun getNetworkMounts(): List<ExternalMount> = getAllMounts().filter {
        it.fsType in setOf("cifs", "smbfs", "nfs", "nfs4")
    }

    suspend fun detectRemovableBlocks(): List<BlockDevice> {
        val mounts = getAllMounts()
        val mntByDev = mutableMapOf<String, MutableList<String>>()
        for (m in mounts) {
            val base = m.source.substringAfterLast('/')
            val desc = "${m.target} (${m.fsType})"
            mntByDev.getOrPut(base) { mutableListOf() }.add(desc)
            mntByDev.getOrPut(m.source) { mutableListOf() }.add(desc)
        }

        // Map unlocked LUKS2 state entries (dev/uuid -> mapper mount) so encrypted
        // partitions show as MOUNTED even though /proc/mounts lists /dev/mapper/*.
        val luksRes = RootShell.exec("cat /data/local/tmp/hyperion-luks-state/* 2>/dev/null || true")
        val luksMntByDev = mutableMapOf<String, List<String>>()
        val luksMntByUuid = mutableMapOf<String, List<String>>()
        for (line in luksRes.out) {
            val parts = line.split('|')
            if (parts.size < 4) continue
            val lDev = parts[0].trim()
            val lUuid = parts[1].trim()
            val lMapper = parts[2].trim()
            val lMnt = parts[3].trim()
            val mapperMounts = mntByDev[lMapper]
                ?: mntByDev["/dev/mapper/$lMapper"]
                ?: mounts.filter { it.target == lMnt }.map { "${it.target} (${it.fsType})" }
            if (mapperMounts.isNotEmpty()) {
                if (lDev.isNotBlank()) {
                    luksMntByDev[lDev] = mapperMounts
                    luksMntByDev[lDev.substringAfterLast('/')] = mapperMounts
                }
                if (lUuid.isNotBlank()) {
                    luksMntByUuid[lUuid] = mapperMounts
                }
            }
        }

        val blkidMap = mutableMapOf<String, String>()
        val blkidRes = RootShell.exec("command -v blkid >/dev/null 2>&1 && blkid 2>/dev/null || true")
        for (line in blkidRes.out) {
            val idx = line.indexOf(':')
            if (idx > 0) {
                val devBase = line.substring(0, idx).trim().substringAfterLast('/')
                blkidMap[devBase] = line.substring(idx + 1).trim()
            }
        }

        val listScript = """
            for d in /sys/class/block/*; do
              [ -e "${'$'}d" ] || continue
              name="${'$'}{d##*/}"
              size=$(cat "${'$'}d/size" 2>/dev/null || echo 0)
              ro=$(cat "${'$'}d/ro" 2>/dev/null || echo 0)
              part=0; [ -e "${'$'}d/partition" ] && part=1
              path="/dev/block/${'$'}name"
              [ -e "${'$'}path" ] || path="/dev/${'$'}name"
              echo "${'$'}name|${'$'}path|${'$'}size|${'$'}part|${'$'}ro"
            done
        """.trimIndent()
        val res = RootShell.exec(listScript)
        if (!res.isSuccess) return emptyList()

        val typeRegex = Regex("""TYPE="([^"]+)"""")
        val labelRegex = Regex("""LABEL="([^"]+)"""")
        val uuidRegex = Regex("""(?<![A-Z])UUID="([^"]+)"""")

        return res.out.mapNotNull { line ->
            val cols = line.split('|')
            if (cols.size != 5) return@mapNotNull null
            val name = cols[0].trim()
            if (isInternalBlock(name) || !REMOVABLE_BLOCK_REGEX.matches(name)) {
                return@mapNotNull null
            }
            val path = cols[1].trim()
            val sectors = cols[2].trim().toLongOrNull() ?: 0L
            val bytes = sectors * 512L
            val isPart = cols[3].trim() == "1"
            val ro = cols[4].trim() == "1"
            val info = blkidMap[name].orEmpty()
            val fsType = typeRegex.find(info)?.groupValues?.getOrNull(1) ?: "unknown"
            val label = labelRegex.find(info)?.groupValues?.getOrNull(1).orEmpty()
            val uuid = uuidRegex.find(info)?.groupValues?.getOrNull(1).orEmpty()
            val devMounts = mntByDev[path]
                ?: mntByDev[name]
                ?: luksMntByDev[path]
                ?: luksMntByDev[name]
                ?: (if (uuid.isNotBlank()) luksMntByUuid[uuid] else null)
                ?: emptyList()
            BlockDevice(
                name = name,
                path = path,
                sizeBytes = bytes,
                sizeHuman = humanSize(bytes),
                isPartition = isPart,
                readOnly = ro,
                fsType = fsType,
                label = label,
                mounts = devMounts,
            )
        }.sortedBy { it.name }
    }

    suspend fun checkHelpers(): List<HelperStatus> {
        val checkScript = HELPER_SPECS.joinToString("\n") { (bin, _, _) ->
            "p=\$(command -v ${shQuote(bin)} 2>/dev/null || true); echo \"$bin|\$p\""
        }
        val res = RootShell.exec(checkScript)
        val pathByBin = res.out.mapNotNull { line ->
            val idx = line.indexOf('|')
            if (idx > 0) line.substring(0, idx) to line.substring(idx + 1).trim().ifEmpty { null } else null
        }.toMap()
        return HELPER_SPECS.map { (bin, pkg, desc) ->
            HelperStatus(bin, pkg, desc, pathByBin[bin])
        }
    }

    suspend fun mountDevice(
        device: BlockDevice,
        fsType: String,
        mountPoint: String,
        readOnly: Boolean,
    ): CmdResult {
        if (isInternalBlock(device.name)) {
            return CmdResult(1, listOf("Blocked: internal/protected device ${device.name}"), false)
        }
        val cleanMnt = mountPoint.trim()
        if (cleanMnt.isEmpty() || !cleanMnt.startsWith("/")) {
            return CmdResult(1, listOf("Mountpoint must be an absolute path starting with /."), false)
        }
        if (fsType == "ntfs-3g" && RootShell.which("ntfs-3g") == null) {
            return CmdResult(
                127,
                listOf("ntfs-3g not found. Install in non-root Termux: pkg install ntfs-3g"),
                false,
            )
        }
        val roFlag = if (readOnly || fsType == "iso9660" || fsType == "udf") "-o ro" else ""
        val mountCmd = if (fsType == "ntfs-3g") {
            "ntfs-3g $roFlag ${shQuote(device.path)} ${shQuote(cleanMnt)}"
        } else {
            val typeFlag = if (fsType != "auto") "-t ${shQuote(fsType)}" else ""
            "mount $typeFlag $roFlag ${shQuote(device.path)} ${shQuote(cleanMnt)}"
        }
        val res = RootShell.exec("mkdir -p ${shQuote(cleanMnt)} && $mountCmd")
        if (res.isSuccess) {
            ensureExternalSymlink(cleanMnt)
        }
        return res
    }

    suspend fun unmountPath(target: String, lazy: Boolean = false): CmdResult {
        val flag = if (lazy) "-l " else ""
        val res = RootShell.exec("umount $flag${shQuote(target)}")
        if (res.isSuccess) {
            cleanupMountArtifacts(target)
        }
        return res
    }

    suspend fun formatDevice(device: BlockDevice, fsType: String): CmdResult {
        if (isInternalBlock(device.name)) {
            return CmdResult(1, listOf("BLOCKED: refusing to format internal device ${device.name}."), false)
        }
        val freshMounts = getAllMounts()
        val devBase = device.name
        val active = freshMounts.filter {
            it.source == device.path || it.source.substringAfterLast('/') == devBase
        }
        if (active.isNotEmpty()) {
            val desc = active.joinToString(", ") { it.target }
            return CmdResult(1, listOf("BLOCKED: ${device.path} is mounted at $desc. Unmount first."), false)
        }
        val spec = FORMAT_FS_OPTIONS.firstOrNull { it.first == fsType }
            ?: return CmdResult(1, listOf("Unsupported format filesystem: $fsType"), false)
        val (binary, pkg, _) = spec.second.let { Triple(it.first, it.second, it.third) }
        if (RootShell.which(binary) == null) {
            return CmdResult(
                127,
                listOf("Formatter '$binary' not found. Install in non-root Termux: pkg install $pkg"),
                false,
            )
        }
        val p = shQuote(device.path)
        val cmd = when (fsType) {
            "exfat" -> "mkfs.exfat $p"
            "ntfs" -> "mkfs.ntfs -f $p"
            "vfat" -> "mkfs.vfat -F 32 $p"
            "ext4" -> "mkfs.ext4 -F $p"
            "f2fs" -> "mkfs.f2fs -f $p"
            "btrfs" -> "mkfs.btrfs -f $p"
            "hfsplus" -> "mkfs.hfsplus $p"
            else -> return CmdResult(1, listOf("Unsupported filesystem: $fsType"), false)
        }
        return RootShell.exec(cmd)
    }

    suspend fun mountCifs(
        share: String,
        mountPoint: String,
        username: String,
        password: String,
        version: String,
    ): CmdResult {
        val cleanShare = share.trim()
        val cleanMnt = mountPoint.trim()
        if (cleanShare.isEmpty() || !cleanShare.startsWith("//")) {
            return CmdResult(1, listOf("Share must look like //192.168.1.10/Share"), false)
        }
        if (cleanMnt.isEmpty() || !cleanMnt.startsWith("/")) {
            return CmdResult(1, listOf("Mountpoint must start with /"), false)
        }
        val opts = buildList {
            if (username.isBlank() || username.equals("guest", ignoreCase = true)) {
                add("guest")
            } else {
                add("username=$username")
                add("password=$password")
            }
            if (version.isNotBlank()) add("vers=$version")
        }.joinToString(",")
        val res = RootShell.exec(
            "mkdir -p ${shQuote(cleanMnt)} && mount -t cifs ${shQuote(cleanShare)} ${shQuote(cleanMnt)} -o ${shQuote(opts)}"
        )
        if (res.isSuccess) {
            ensureExternalSymlink(cleanMnt)
        } else if (RootShell.which("mount.cifs") == null) {
            return CmdResult(
                res.code,
                res.out + listOf("", "Tip: install cifs-utils in non-root Termux if mount.cifs is missing."),
                false,
            )
        }
        return res
    }

    suspend fun mountNfs(
        exportPath: String,
        mountPoint: String,
        options: String,
    ): CmdResult {
        val cleanExport = exportPath.trim()
        val cleanMnt = mountPoint.trim()
        if (cleanExport.isEmpty() || !cleanExport.contains(":")) {
            return CmdResult(1, listOf("Export must look like 192.168.1.10:/srv/nfs"), false)
        }
        if (cleanMnt.isEmpty() || !cleanMnt.startsWith("/")) {
            return CmdResult(1, listOf("Mountpoint must start with /"), false)
        }
        val opts = options.trim().ifEmpty { "nolock,vers=3" }
        val res = RootShell.exec(
            "mkdir -p ${shQuote(cleanMnt)} && mount -t nfs -o ${shQuote(opts)} ${shQuote(cleanExport)} ${shQuote(cleanMnt)}"
        )
        if (res.isSuccess) {
            ensureExternalSymlink(cleanMnt)
        } else {
            return CmdResult(
                res.code,
                res.out + listOf("", "Tip: Toybox/BusyBox mount may require nolock,vers=3 or nfs-utils."),
                false,
            )
        }
        return res
    }
}
