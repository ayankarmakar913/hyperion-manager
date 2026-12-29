package io.github.ayankarmakar913.hyperion.root

import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CmdResult(
    val code: Int,
    val out: List<String>,
    val isSuccess: Boolean,
) {
    val text: String get() = out.joinToString("\n").trim()
}

object RootShell {
    private const val EXTRA_PATH =
        "/data/data/com.termux/files/usr/bin:/system/xbin:/system/bin:/sbin:/vendor/bin"

    fun shQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    suspend fun hasRoot(forceRefresh: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            if (forceRefresh) {
                Shell.getCachedShell()?.let { cached ->
                    if (!cached.isRoot) {
                        runCatching { cached.close() }
                    }
                }
            }
            var shell = Shell.getShell()
            if (!shell.isRoot && forceRefresh) {
                runCatching { shell.close() }
                shell = Shell.getShell()
            }
            shell.isRoot
        }.getOrDefault(false)
    }

    suspend fun exec(command: String): CmdResult = withContext(Dispatchers.IO) {
        val wrapped = "export PATH=\"$EXTRA_PATH:\$PATH\"; $command"
        val res = Shell.cmd(wrapped).exec()
        val combined = buildList {
            addAll(res.out)
            if (res.err.isNotEmpty() && res.out != res.err) {
                addAll(res.err)
            }
        }
        CmdResult(
            code = res.code,
            out = combined,
            isSuccess = res.isSuccess,
        )
    }

    suspend fun which(binary: String): String? {
        val res = exec("command -v ${shQuote(binary)} 2>/dev/null")
        return res.out.firstOrNull()?.trim()?.takeIf { res.isSuccess && it.isNotEmpty() }
    }
}
