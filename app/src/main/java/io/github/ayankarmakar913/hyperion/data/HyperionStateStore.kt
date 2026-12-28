package io.github.ayankarmakar913.hyperion.data

import io.github.ayankarmakar913.hyperion.root.CmdResult
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.root.RootShell.shQuote
import org.json.JSONArray
import org.json.JSONObject

data class SafRootEntry(
    val path: String,
    val enabled: Boolean,
)

/**
 * Shared root-readable state file at /data/adb/hyperion-ctl/state.json.
 * Keeps Hyperion Manager, hyperion_ctl.py, and hyperion-automount in sync.
 *
 * `saf_roots` holds currently ENABLED roots (backward compatible with older scripts
 * and HyperionDocumentsProvider). `saf_disabled_roots` holds disabled roots so they
 * remain visible in the UI with their toggle OFF until re-enabled or deleted.
 */
object HyperionStateStore {
    const val STATE_JSON = "/data/adb/hyperion-ctl/state.json"

    private suspend fun readRawJson(): JSONObject {
        val res = RootShell.exec("cat ${shQuote(STATE_JSON)} 2>/dev/null || true")
        val raw = res.text
        if (raw.isBlank()) return JSONObject()
        return runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
    }

    private suspend fun writeRawJson(obj: JSONObject): CmdResult {
        val dir = STATE_JSON.substringBeforeLast('/')
        val json = obj.toString(2) + "\n"
        val tmp = "$STATE_JSON.tmp"
        val script = "mkdir -p ${shQuote(dir)} && printf '%s' ${shQuote(json)} > ${shQuote(tmp)} && mv -f ${shQuote(tmp)} ${shQuote(STATE_JSON)}"
        return RootShell.exec(script)
    }

    private fun readPathArray(obj: JSONObject, key: String): List<String> {
        val arr = obj.optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim().trimEnd('/')
                if (item.startsWith("/")) add(item)
            }
        }.distinct()
    }

    private fun putPathArray(obj: JSONObject, key: String, items: List<String>) {
        val arr = JSONArray()
        items.distinct().forEach { arr.put(it) }
        obj.put(key, arr)
    }

    suspend fun getAutoMountEnabled(): Boolean {
        val obj = readRawJson()
        return if (obj.has("automount")) obj.optBoolean("automount", true) else true
    }

    suspend fun setAutoMountEnabled(enabled: Boolean): CmdResult {
        val obj = readRawJson()
        obj.put("automount", enabled)
        return writeRawJson(obj)
    }

    /** Returns only currently ENABLED SAF roots (used by HyperionDocumentsProvider). */
    suspend fun getSafRoots(): List<String> = readPathArray(readRawJson(), "saf_roots")

    /** Returns both enabled and disabled SAF roots sorted stably by path. */
    suspend fun getSafEntries(): List<SafRootEntry> {
        val obj = readRawJson()
        val enabled = readPathArray(obj, "saf_roots")
        val enabledSet = enabled.toSet()
        val disabled = readPathArray(obj, "saf_disabled_roots").filterNot { it in enabledSet }
        return buildList {
            enabled.forEach { add(SafRootEntry(it, enabled = true)) }
            disabled.forEach { add(SafRootEntry(it, enabled = false)) }
        }.sortedBy { it.path.lowercase() }
    }

    suspend fun addSafRoot(path: String): CmdResult {
        val clean = path.trim().trimEnd('/')
        if (clean.isBlank() || !clean.startsWith("/")) {
            return CmdResult(1, listOf("SAF directory must be an absolute path starting with /."), false)
        }
        val obj = readRawJson()
        val enabled = readPathArray(obj, "saf_roots").toMutableList()
        val disabled = readPathArray(obj, "saf_disabled_roots").toMutableList()
        if (clean !in enabled) enabled.add(clean)
        disabled.removeAll { it == clean }
        putPathArray(obj, "saf_roots", enabled)
        putPathArray(obj, "saf_disabled_roots", disabled)
        return writeRawJson(obj)
    }

    suspend fun setSafRootEnabled(path: String, enabledFlag: Boolean): CmdResult {
        val clean = path.trim().trimEnd('/')
        if (clean.isBlank() || !clean.startsWith("/")) {
            return CmdResult(1, listOf("SAF directory must be an absolute path starting with /."), false)
        }
        val obj = readRawJson()
        val enabled = readPathArray(obj, "saf_roots").toMutableList()
        val disabled = readPathArray(obj, "saf_disabled_roots").toMutableList()
        if (enabledFlag) {
            if (clean !in enabled) enabled.add(clean)
            disabled.removeAll { it == clean }
        } else {
            enabled.removeAll { it == clean }
            if (clean !in disabled) disabled.add(clean)
        }
        putPathArray(obj, "saf_roots", enabled)
        putPathArray(obj, "saf_disabled_roots", disabled)
        return writeRawJson(obj)
    }

    suspend fun removeSafRoot(path: String): CmdResult {
        val clean = path.trim().trimEnd('/')
        val obj = readRawJson()
        val enabled = readPathArray(obj, "saf_roots").filter { it != clean }
        val disabled = readPathArray(obj, "saf_disabled_roots").filter { it != clean }
        putPathArray(obj, "saf_roots", enabled)
        putPathArray(obj, "saf_disabled_roots", disabled)
        return writeRawJson(obj)
    }
}
