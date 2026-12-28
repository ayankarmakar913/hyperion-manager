package io.github.ayankarmakar913.hyperion.luks

import android.content.Context
import io.github.ayankarmakar913.hyperion.data.DrivesRepository
import io.github.ayankarmakar913.hyperion.root.CmdResult
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.root.RootShell.shQuote
import io.github.ayankarmakar913.hyperion.saf.HyperionDocumentsProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Arrays
import java.util.Locale

data class LuksVolumeInfo(
    val device: String,
    val uuid: String,
    val mapper: String,
    val mountPoint: String,
    val linkPath: String,
    val label: String,
    val fsType: String,
)

data class CryptsetupStatus(
    val path: String?,
    val usable: Boolean,
    val detail: String,
)

object LuksRepository {
    const val LUKS_STATE_DIR = "/data/local/tmp/hyperion-luks-state"
    const val LUKS_PROMPTED_DIR = "/data/local/tmp/hyperion-luks-prompted"
    private const val MODULE_CRYPTSETUP = "/data/adb/modules/hyperion-automount/bin/cryptsetup"
    private const val TERMUX_CRYPTSETUP = "/data/data/com.termux/files/usr/bin/cryptsetup"
    private const val TERMUX_LIB = "/data/data/com.termux/files/usr/lib"

    private const val CRYPTSETUP_SHELL_FN = """
run_cryptsetup() {
  if [ -x "$MODULE_CRYPTSETUP" ]; then
    "$MODULE_CRYPTSETUP" "${'$'}@"
  elif [ -x "$TERMUX_CRYPTSETUP" ]; then
    LD_LIBRARY_PATH="$TERMUX_LIB${'$'}{LD_LIBRARY_PATH:+:${'$'}LD_LIBRARY_PATH}" "$TERMUX_CRYPTSETUP" "${'$'}@"
  else
    cryptsetup "${'$'}@"
  fi
}
"""

    fun stateKey(uuid: String, device: String): String =
        uuid.trim().ifBlank { device.substringAfterLast('/') }

    fun defaultMapperName(uuid: String): String {
        val clean = uuid.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
        return if (clean.length >= 8) "luks_${clean.take(8)}" else "luks_vol"
    }

    suspend fun findCryptsetup(): String? {
        val res = RootShell.exec(
            """
            if [ -x "$MODULE_CRYPTSETUP" ]; then echo "$MODULE_CRYPTSETUP"
            elif [ -x "$TERMUX_CRYPTSETUP" ]; then echo "$TERMUX_CRYPTSETUP"
            else command -v cryptsetup 2>/dev/null || true
            fi
            """.trimIndent()
        )
        return res.out.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    }

    suspend fun checkCryptsetupStatus(): CryptsetupStatus = withContext(Dispatchers.IO) {
        val found = findCryptsetup()
            ?: return@withContext CryptsetupStatus(
                path = null,
                usable = false,
                detail = "cryptsetup not found. Install it in Termux (pkg install cryptsetup) or place a static arm64 binary at $MODULE_CRYPTSETUP.",
            )
        val probe = RootShell.exec(
            """
            $CRYPTSETUP_SHELL_FN
            run_cryptsetup --version 2>&1
            """.trimIndent()
        )
        if (probe.isSuccess) {
            CryptsetupStatus(
                path = found,
                usable = true,
                detail = probe.out.firstOrNull()?.trim().orEmpty().ifBlank { found },
            )
        } else {
            CryptsetupStatus(
                path = found,
                usable = false,
                detail = "Found $found, but it failed to run: ${probe.text.ifBlank { "exit ${probe.code}" }}",
            )
        }
    }

    /**
     * Unlocks a LUKS2 device by streaming passphraseBytes strictly via stdin
     * to `su -mm` -> `cryptsetup open --key-file -`. Never uses CLI args or temp files.
     * Zeros passphraseBytes in memory before returning.
     */
    suspend fun unlockAndMount(
        context: Context,
        device: String,
        uuid: String,
        passphraseBytes: ByteArray,
    ): Result<LuksVolumeInfo> = withContext(Dispatchers.IO) {
        val cleanDev = device.trim()
        val devBase = cleanDev.substringAfterLast('/')
        try {
            if (!cleanDev.startsWith("/dev/") || DrivesRepository.isInternalBlock(devBase)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Blocked invalid or internal device: $cleanDev")
                )
            }
            if (findCryptsetup() == null) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "cryptsetup not found. Install in Termux (pkg install cryptsetup) or bundle at $MODULE_CRYPTSETUP."
                    )
                )
            }

            val key = stateKey(uuid, cleanDev)
            val tempMapper = defaultMapperName(uuid)

            // 1. Open LUKS2 container securely via stdin (no passphrase in argv or files).
            val openScript = buildString {
                append("export PATH=\"/data/data/com.termux/files/usr/bin:/system/xbin:/system/bin:/sbin:/vendor/bin:\$PATH\"; ")
                append(CRYPTSETUP_SHELL_FN)
                append("if [ -e /dev/mapper/${shQuote(tempMapper)} ]; then echo 'MAPPER_EXISTS'; exit 0; fi; ")
                append("run_cryptsetup --disable-locks open --key-file - ${shQuote(cleanDev)} ${shQuote(tempMapper)}")
            }

            val proc = ProcessBuilder("su", "-mm", "-c", openScript)
                .redirectErrorStream(true)
                .start()
            proc.outputStream.use { out ->
                out.write(passphraseBytes)
                out.flush()
            }
            val openOut = proc.inputStream.bufferedReader().readText().trim()
            val openRc = proc.waitFor()
            if (openRc != 0) {
                val msg = openOut.ifBlank { "cryptsetup open failed (exit $openRc). Wrong passphrase?" }
                return@withContext Result.failure(IllegalStateException(msg))
            }

            // 2. Inspect inner filesystem & label (e.g. LABEL="AYAN", TYPE="ext4").
            val mappedPath = "/dev/mapper/$tempMapper"
            val probeScript = """
                export PATH="/data/data/com.termux/files/usr/bin:/system/xbin:/system/bin:/sbin:/vendor/bin:${'$'}PATH"
                t=$(blkid -s TYPE -o value ${shQuote(mappedPath)} 2>/dev/null | head -n 1)
                [ -z "${'$'}t" ] && t=$(blkid ${shQuote(mappedPath)} 2>/dev/null | sed -n 's/.*TYPE="\([^"]*\)".*/\1/p' | head -n 1)
                l=$(blkid -s LABEL -o value ${shQuote(mappedPath)} 2>/dev/null | head -n 1)
                [ -z "${'$'}l" ] && l=$(blkid ${shQuote(mappedPath)} 2>/dev/null | sed -n 's/.*LABEL="\([^"]*\)".*/\1/p' | head -n 1)
                echo "${'$'}t|${'$'}l"
            """.trimIndent()
            val probeRes = RootShell.exec(probeScript)
            val probeLine = probeRes.out.firstOrNull().orEmpty()
            val fsType = probeLine.substringBefore('|').trim().ifBlank { "ext4" }
            val rawLabel = probeLine.substringAfter('|', "").trim()
            val cleanName = DrivesRepository.sanitizeName(rawLabel).ifBlank { tempMapper }
            val mntDir = "${DrivesRepository.DEFAULT_MNT_ROOT}/$cleanName"
            val linkPath = "${DrivesRepository.LINK_BASE}/$cleanName"

            // Check if the opened mapper is already mounted to avoid EBUSY on re-unlock.
            val existingMnt = RootShell.exec(
                "awk -v m=${shQuote(mappedPath)} '\$1 == m { print \$2; exit }' /proc/mounts 2>/dev/null || true"
            ).out.firstOrNull()?.trim().orEmpty()
            if (existingMnt.isNotBlank()) {
                val existingLink = "${DrivesRepository.LINK_BASE}/$cleanName"
                RootShell.exec(
                    "mkdir -p ${shQuote(LUKS_STATE_DIR)} && " +
                        "printf '%s|%s|%s|%s|%s\\n' ${shQuote(cleanDev)} ${shQuote(uuid)} ${shQuote(tempMapper)} ${shQuote(existingMnt)} ${shQuote(existingLink)} " +
                        "> ${shQuote("$LUKS_STATE_DIR/$key")}"
                )
                HyperionDocumentsProvider.notifyRootsChanged(context)
                return@withContext Result.success(
                    LuksVolumeInfo(
                        device = cleanDev,
                        uuid = uuid,
                        mapper = tempMapper,
                        mountPoint = existingMnt,
                        linkPath = existingLink,
                        label = cleanName,
                        fsType = fsType,
                    )
                )
            }

            // If we have a nicer label (e.g. "AYAN"), mount straight from the opened mapper.
            val mntOpts = when (fsType) {
                "ext4", "f2fs" -> "rw,noatime,nodev,nosuid"
                "btrfs" -> "rw,noatime,compress=zstd"
                "ntfs" -> "rw,noatime,umask=0000,utf8"
                "exfat" -> "rw,noatime,umask=0000"
                "iso9660", "udf", "hfs", "hfsplus", "squashfs" -> "ro,noatime"
                else -> "noatime"
            }
            val mountScript = """
                mkdir -p ${shQuote(mntDir)} ${shQuote(DrivesRepository.LINK_BASE)} ${shQuote(LUKS_STATE_DIR)}
                mount -t ${shQuote(fsType)} -o ${shQuote(mntOpts)} ${shQuote(mappedPath)} ${shQuote(mntDir)} || \
                  mount -o noatime ${shQuote(mappedPath)} ${shQuote(mntDir)}
                rc=${'$'}?
                if [ ${'$'}rc -eq 0 ]; then
                  ln -sfn ${shQuote(mntDir)} ${shQuote(linkPath)} 2>/dev/null || true
                  printf '%s|%s|%s|%s|%s\n' \
                    ${shQuote(cleanDev)} ${shQuote(uuid)} ${shQuote(tempMapper)} ${shQuote(mntDir)} ${shQuote(linkPath)} \
                    > ${shQuote("$LUKS_STATE_DIR/$key")}
                fi
                [ ${'$'}rc -eq 0 ]
            """.trimIndent()
            val mountRes = RootShell.exec(mountScript)
            if (!mountRes.isSuccess) {
                // Roll back opened mapper so nothing is left dangling.
                RootShell.exec(
                    """
                    $CRYPTSETUP_SHELL_FN
                    rmdir ${shQuote(mntDir)} 2>/dev/null || true
                    run_cryptsetup --disable-locks close ${shQuote(tempMapper)} 2>/dev/null || true
                    """.trimIndent()
                )
                return@withContext Result.failure(
                    IllegalStateException("Unlocked, but mount failed: ${mountRes.text.ifBlank { "exit ${mountRes.code}" }}")
                )
            }

            HyperionDocumentsProvider.notifyRootsChanged(context)
            Result.success(
                LuksVolumeInfo(
                    device = cleanDev,
                    uuid = uuid,
                    mapper = tempMapper,
                    mountPoint = mntDir,
                    linkPath = linkPath,
                    label = cleanName,
                    fsType = fsType,
                )
            )
        } finally {
            Arrays.fill(passphraseBytes, 0.toByte())
        }
    }

    /**
     * Cleanly flushes, unmounts, removes symlink/state, and closes the LUKS2 mapper.
     */
    suspend fun lockAndEject(
        context: Context,
        uuid: String,
        mapper: String,
        mountPoint: String,
    ): CmdResult = withContext(Dispatchers.IO) {
        val key = stateKey(uuid, mapper)
        val cleanMnt = mountPoint.trim().trimEnd('/')
        val linkName = cleanMnt.substringAfterLast('/')
        val linkPath = if (cleanMnt.startsWith("${DrivesRepository.DEFAULT_MNT_ROOT}/") && linkName.isNotBlank()) {
            "${DrivesRepository.LINK_BASE}/$linkName"
        } else {
            ""
        }
        val script = """
            $CRYPTSETUP_SHELL_FN
            sync
            if [ -n ${shQuote(cleanMnt)} ] && grep -Fq ${shQuote(" $cleanMnt ")} /proc/mounts 2>/dev/null; then
              umount ${shQuote(cleanMnt)} || exit ${'$'}?
            fi
            run_cryptsetup --disable-locks close ${shQuote(mapper)} || exit ${'$'}?
            if [ -n ${shQuote(linkPath)} ] && [ -L ${shQuote(linkPath)} ]; then
              rm -f ${shQuote(linkPath)} 2>/dev/null || true
            fi
            if [ -n ${shQuote(cleanMnt)} ]; then
              rmdir ${shQuote(cleanMnt)} 2>/dev/null || true
            fi
            rm -f ${shQuote("$LUKS_STATE_DIR/$key")} ${shQuote("$LUKS_PROMPTED_DIR/$key")}
            echo "Locked and ejected $mapper."
        """.trimIndent()

        val proc = ProcessBuilder("su", "-mm", "-c", script)
            .redirectErrorStream(true)
            .start()
        val out = proc.inputStream.bufferedReader().readLines()
        val rc = proc.waitFor()
        if (rc == 0) {
            HyperionDocumentsProvider.notifyRootsChanged(context)
        }
        CmdResult(code = rc, out = out, isSuccess = rc == 0)
    }
}
