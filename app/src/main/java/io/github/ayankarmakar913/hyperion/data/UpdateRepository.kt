package io.github.ayankarmakar913.hyperion.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import io.github.ayankarmakar913.hyperion.BuildConfig
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.root.RootShell.shQuote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class ReleaseInfo(
    val tagName: String,
    val title: String,
    val changelog: String,
    val htmlUrl: String,
    val apkName: String?,
    val apkUrl: String?,
    val apkSizeBytes: Long,
    val sha256Url: String?,
    val isNewer: Boolean,
)

object UpdateRepository {
    const val REPO_URL = "https://github.com/ayankarmakar913/hyperion-manager"
    private const val LATEST_API = "https://api.github.com/repos/ayankarmakar913/hyperion-manager/releases/latest"
    private const val RELEASES_API = "https://api.github.com/repos/ayankarmakar913/hyperion-manager/releases?per_page=30"

    /** Strict update channel check: Beta builds only see pre-releases; Stable builds only see releases. */
    suspend fun checkLatestRelease(): Result<ReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val isBeta = BuildConfig.IS_PRERELEASE
            val apiUrl = if (isBeta) RELEASES_API else LATEST_API
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "HyperionManager/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code == 404) {
                conn.disconnect()
                return@runCatching null
            }
            if (code !in 200..299) {
                conn.disconnect()
                throw IllegalStateException("GitHub API returned HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            if (!isBeta) {
                val obj = JSONObject(body)
                if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) {
                    return@runCatching null
                }
                return@runCatching parseReleaseInfo(obj)
            }

            // Beta channel: filter strictly to published pre-releases and pick the highest semver tag
            val arr = JSONArray(body)
            var bestObj: JSONObject? = null
            var bestTag = ""
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("draft", false) || !obj.optBoolean("prerelease", false)) continue
                val tag = obj.optString("tag_name").trim()
                if (tag.isEmpty()) continue
                if (bestObj == null || compareVersions(tag, bestTag) > 0) {
                    bestObj = obj
                    bestTag = tag
                }
            }
            bestObj?.let { parseReleaseInfo(it) }
        }
    }

    private fun parseReleaseInfo(obj: JSONObject): ReleaseInfo {
        val tag = obj.optString("tag_name").trim()
        val title = obj.optString("name").ifBlank { tag }
        val notes = obj.optString("body").ifBlank { "(No release notes)" }
        val htmlUrl = obj.optString("html_url").ifBlank { "$REPO_URL/releases" }

        var apkName: String? = null
        var apkUrl: String? = null
        var apkSize = 0L
        var shaUrl: String? = null

        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val name = a.optString("name")
                val url = a.optString("browser_download_url")
                if (name.endsWith(".apk", ignoreCase = true) &&
                    (apkUrl == null || name.contains("HyperionManager", ignoreCase = true))
                ) {
                    apkName = name
                    apkUrl = url
                    apkSize = a.optLong("size", 0L)
                }
            }
            if (apkName != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name")
                    if (name.equals("$apkName.sha256", ignoreCase = true)) {
                        shaUrl = a.optString("browser_download_url")
                        break
                    }
                }
            }
        }

        return ReleaseInfo(
            tagName = tag,
            title = title,
            changelog = notes,
            htmlUrl = htmlUrl,
            apkName = apkName,
            apkUrl = apkUrl,
            apkSizeBytes = apkSize,
            sha256Url = shaUrl,
            isNewer = isVersionNewer(remote = tag, local = BuildConfig.VERSION_NAME),
        )
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (fraction: Float, statusText: String) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val urlStr = release.apkUrl ?: throw IllegalStateException("No APK asset in release.")
            val fileName = (release.apkName ?: "HyperionManager-update.apk").replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }
            val outFile = File(updatesDir, fileName)

            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "HyperionManager/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Download failed (HTTP $code)")
            }
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.apkSizeBytes
            var downloaded = 0L
            val buf = ByteArray(32 * 1024)
            conn.inputStream.use { input ->
                outFile.outputStream().use { output ->
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        downloaded += n
                        val frac = if (total > 0) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else -1f
                        val dlMb = downloaded / (1024.0 * 1024.0)
                        val totMb = if (total > 0) String.format("/%.1f MB", total / (1024.0 * 1024.0)) else ""
                        onProgress(frac, String.format("%.1f%s", dlMb, totMb))
                    }
                }
            }
            conn.disconnect()

            // Verify SHA-256 checksum if published alongside the APK
            val shaUrl = release.sha256Url
            if (!shaUrl.isNullOrBlank()) {
                onProgress(1f, "SHA-256…")
                val expected = runCatching {
                    URL(shaUrl).openStream().bufferedReader().use { it.readText() }
                        .trim().split(Regex("\\s+")).firstOrNull().orEmpty().lowercase()
                }.getOrDefault("")
                if (expected.length == 64) {
                    val actual = sha256(outFile)
                    if (actual != expected) {
                        outFile.delete()
                        throw IllegalStateException("SHA-256 mismatch!\nExpected: $expected\nActual: $actual")
                    }
                }
            }
            outFile
        }
    }

    /**
     * Silently installs the verified APK via root (`pm install -r`) from `/data/local/tmp`
     * and relaunches MainActivity after the process is replaced.
     * Falls back to caller-side [launchApkInstaller] if root is unavailable or staging fails.
     */
    suspend fun installApkWithRoot(apkFile: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!RootShell.hasRoot()) {
                throw IllegalStateException("Root unavailable")
            }
            val tmpApk = "/data/local/tmp/hyperion-update.apk"
            val qSrc = shQuote(apkFile.absolutePath)
            val qTmp = shQuote(tmpApk)
            val stageRes = RootShell.exec("cp -f $qSrc $qTmp && chmod 644 $qTmp")
            if (!stageRes.isSuccess) {
                throw IllegalStateException(
                    stageRes.text.ifBlank { "Failed to stage APK for root install" },
                )
            }
            val installScript =
                "nohup sh -c 'sleep 1; pm install -r $tmpApk && rm -f $tmpApk && am start -n io.github.ayankarmakar913.hyperion/.MainActivity' >/dev/null 2>&1 &"
            val launchRes = RootShell.exec(installScript)
            if (!launchRes.isSuccess) {
                RootShell.exec("rm -f $qTmp")
                throw IllegalStateException(
                    launchRes.text.ifBlank { "Failed to start root installer" },
                )
            }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(32 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private data class ParsedVersion(val core: List<Int>, val preRelease: List<String>)

    fun isVersionNewer(remote: String, local: String): Boolean = compareVersions(remote, local) > 0

    fun compareVersions(remote: String, local: String): Int {
        val r = parseVersion(remote)
        val l = parseVersion(local)
        val coreLen = maxOf(r.core.size, l.core.size)
        for (i in 0 until coreLen) {
            val rv = r.core.getOrElse(i) { 0 }
            val lv = l.core.getOrElse(i) { 0 }
            if (rv != lv) return rv.compareTo(lv)
        }
        // Per SemVer: a stable release (no pre-release suffix) outranks a pre-release of the same core version
        if (r.preRelease.isEmpty() && l.preRelease.isEmpty()) return 0
        if (r.preRelease.isEmpty()) return 1
        if (l.preRelease.isEmpty()) return -1
        val preLen = maxOf(r.preRelease.size, l.preRelease.size)
        for (i in 0 until preLen) {
            val rp = r.preRelease.getOrNull(i) ?: return -1
            val lp = l.preRelease.getOrNull(i) ?: return 1
            val rn = rp.toIntOrNull()
            val ln = lp.toIntOrNull()
            val cmp = when {
                rn != null && ln != null -> rn.compareTo(ln)
                rn != null -> -1
                ln != null -> 1
                else -> rp.compareTo(lp, ignoreCase = true)
            }
            if (cmp != 0) return cmp
        }
        return 0
    }

    private fun parseVersion(raw: String): ParsedVersion {
        val clean = raw.trim().removePrefix("v").removePrefix("V").substringBefore('+')
        val dashIdx = clean.indexOf('-')
        val coreStr = if (dashIdx >= 0) clean.substring(0, dashIdx) else clean
        val preStr = if (dashIdx >= 0) clean.substring(dashIdx + 1) else ""
        val core = coreStr.split('.').map { it.toIntOrNull() ?: 0 }
        val pre = if (preStr.isBlank()) emptyList() else preStr.split('.', '-').filter { it.isNotBlank() }
        return ParsedVersion(core, pre)
    }
}
