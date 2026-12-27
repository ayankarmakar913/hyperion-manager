package io.github.ayankarmakar913.hyperion.data

import io.github.ayankarmakar913.hyperion.root.CmdResult
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.root.RootShell.shQuote
import org.json.JSONArray
import org.json.JSONObject

/**
 * Shared root-readable state file at /data/adb/hyperion-ctl/state.json.
 * Keeps Hyperion Manager, hyperion_ctl.py, and hyperion-automount in sync.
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

    suspend fun getAutoMountEnabled(): Boolean {
        val obj = readRawJson()
        return if (obj.has("automount")) obj.optBoolean("automount", true) else true
    }

    suspend fun setAutoMountEnabled(enabled: Boolean): CmdResult {
        val obj = readRawJson()
        obj.put("automount", enabled)
        return writeRawJson(obj)
    }

    suspend fun getSafRoots(): List<String> {
        val obj = readRawJson()
        val arr = obj.optJSONArray("saf_roots") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim().trimEnd('/')
                if (item.startsWith("/")) add(item)
            }
        }.distinct()
    }

    suspend fun addSafRoot(path: String): CmdResult {
        val clean = path.trim().trimEnd('/')
        if (clean.isBlank() || !clean.startsWith("/")) {
            return CmdResult(1, listOf("SAF directory must be an absolute path starting with /."), false)
        }
        val obj = readRawJson()
        val current = getSafRoots().toMutableList()
        if (clean !in current) {
            current.add(clean)
        }
        val arr = JSONArray()
        current.forEach { arr.put(it) }
        obj.put("saf_roots", arr)
        return writeRawJson(obj)
    }

    suspend fun removeSafRoot(path: String): CmdResult {
        val clean = path.trim().trimEnd('/')
        val obj = readRawJson()
        val current = getSafRoots().filter { it != clean }
        val arr = JSONArray()
        current.forEach { arr.put(it) }
        obj.put("saf_roots", arr)
        return writeRawJson(obj)
    }
}
