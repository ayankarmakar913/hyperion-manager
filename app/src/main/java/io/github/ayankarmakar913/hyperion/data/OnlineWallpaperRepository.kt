package io.github.ayankarmakar913.hyperion.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.ayankarmakar913.hyperion.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.max

data class OnlineWallpaperCategory(
    val id: String,
    val label: String,
    val path: String,
)

data class OnlineWallpaperItem(
    val name: String,
    val category: String,
    val downloadUrl: String,
    val sha: String,
)

data class WallpaperCacheStats(
    val fullCount: Int,
    val thumbCount: Int,
    val totalBytes: Long,
)

/**
 * Dynamically browses `wallpapers/<category>/` in the repository via GitHub Contents API.
 * Previews fetch ~30 KB 320px WebP thumbnails via wsrv.nl (saving ~97% mobile data) with
 * automatic fallback to downsampled originals. Full downloads live in an LRU disk cache
 * governed by the user's MB/GB or wallpaper count limit.
 */
object OnlineWallpaperRepository {
    private const val REPO = "ayankarmakar913/hyperion-manager"
    private const val ROOT_PATH = "wallpapers"
    private const val CONTENTS_API = "https://api.github.com/repos/$REPO/contents"
    private const val THUMB_DIR_NAME = "online_wp_thumbs"
    private const val FULL_CACHE_DIR_NAME = "online_wp_full"
    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp")
    private val thumbMemCache = object : LruCache<String, ImageBitmap>(64) {}
    private val thumbSemaphore = Semaphore(4)
    private val cacheLock = Any()

    private data class CachedEntry(val file: File, val lastModified: Long, val length: Long)

    private fun snapshotEntries(dir: File, ignoreTmp: Boolean): MutableList<CachedEntry> {
        val raw = dir.listFiles() ?: return mutableListOf()
        val entries = ArrayList<CachedEntry>(raw.size)
        for (f in raw) {
            if (!f.isFile) continue
            if (ignoreTmp && f.name.endsWith(".tmp")) continue
            entries.add(CachedEntry(file = f, lastModified = f.lastModified(), length = f.length()))
        }
        // Sort against immutable snapshot timestamps so TimSort never violates transitivity under concurrency
        entries.sortBy { it.lastModified }
        return entries
    }

    private fun thumbDir(context: Context): File =
        File(context.applicationContext.cacheDir, THUMB_DIR_NAME).apply { mkdirs() }

    private fun fullCacheDir(context: Context): File =
        File(context.applicationContext.cacheDir, FULL_CACHE_DIR_NAME).apply { mkdirs() }

    private fun sanitizeToken(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9_-]"), "_")

    /** Deterministic filename stored in WallpaperRepository when an online wallpaper is applied. */
    fun onlineLocalFileName(item: OnlineWallpaperItem): String {
        val cat = sanitizeToken(item.category).take(24)
        val key = item.sha.take(12).ifBlank { item.name.hashCode().toUInt().toString(16) }
        return "online_${cat}_${key}.jpg"
    }

    private fun fullCacheFile(context: Context, item: OnlineWallpaperItem): File {
        val cat = sanitizeToken(item.category).take(24)
        val key = item.sha.take(12).ifBlank { item.name.hashCode().toUInt().toString(16) }
        val ext = item.name.substringAfterLast('.', "jpg").lowercase().takeIf { it in IMAGE_EXTS } ?: "jpg"
        return File(fullCacheDir(context), "full_${cat}_${key}.$ext")
    }

    private fun prettifyCategory(name: String): String =
        name.replace('-', ' ').replace('_', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                if (word.equals("amoled", ignoreCase = true)) "AMOLED"
                else word.replaceFirstChar { it.uppercase() }
            }

    private fun fetchJsonArray(apiUrl: String): JSONArray {
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "HyperionManager/${BuildConfig.VERSION_NAME}")
        }
        val code = conn.responseCode
        if (code == 404) {
            conn.disconnect()
            return JSONArray()
        }
        if (code !in 200..299) {
            val msg = runCatching { conn.errorStream?.bufferedReader()?.readText().orEmpty() }.getOrDefault("")
            conn.disconnect()
            throw IllegalStateException("GitHub API HTTP $code${if (msg.contains("rate limit", true)) " (rate limited)" else ""}")
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        return JSONArray(body)
    }

    suspend fun fetchCategories(): Result<List<OnlineWallpaperCategory>> = withContext(Dispatchers.IO) {
        runCatching {
            val arr = fetchJsonArray("$CONTENTS_API/$ROOT_PATH")
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optString("type") != "dir") continue
                    val name = obj.optString("name").trim()
                    val path = obj.optString("path").trim()
                    if (name.isNotEmpty() && !name.startsWith(".")) {
                        add(OnlineWallpaperCategory(id = name, label = prettifyCategory(name), path = path))
                    }
                }
            }.sortedBy { it.label.lowercase() }
        }
    }

    suspend fun fetchWallpapers(category: OnlineWallpaperCategory): Result<List<OnlineWallpaperItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encodedPath = category.path.split('/').joinToString("/") {
                    URLEncoder.encode(it, "UTF-8").replace("+", "%20")
                }
                val arr = fetchJsonArray("$CONTENTS_API/$encodedPath")
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        if (obj.optString("type") != "file") continue
                        val name = obj.optString("name").trim()
                        val ext = name.substringAfterLast('.', "").lowercase()
                        val dlUrl = obj.optString("download_url").trim()
                        val sha = obj.optString("sha").trim()
                        if (ext in IMAGE_EXTS && dlUrl.startsWith("https://")) {
                            add(
                                OnlineWallpaperItem(
                                    name = name,
                                    category = category.id,
                                    downloadUrl = dlUrl,
                                    sha = sha,
                                )
                            )
                        }
                    }
                }.sortedBy { it.name.lowercase() }
            }
        }

    private fun downloadBytes(url: String, timeoutReadMs: Int = 12_000): ByteArray? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = timeoutReadMs
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "HyperionManager/${BuildConfig.VERSION_NAME}")
        }
        return try {
            if (conn.responseCode !in 200..299) null
            else conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    private fun proxyThumbUrl(rawUrl: String): String {
        val encoded = URLEncoder.encode(rawUrl, "UTF-8")
        return "https://wsrv.nl/?url=$encoded&w=320&output=webp&q=70"
    }

    suspend fun loadRemoteThumbnail(context: Context, item: OnlineWallpaperItem): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val cacheKey = "${item.category}/${item.name}:${item.sha.take(8)}"
            thumbMemCache.get(cacheKey)?.let { return@withContext it }

            val appCtx = context.applicationContext
            val tDir = thumbDir(appCtx)
            val base = "${sanitizeToken(item.category)}_${item.sha.take(10).ifBlank { item.name.hashCode().toUInt().toString(16) }}"
            val webpFile = File(tDir, "$base.webp")
            val legacyJpg = File(tDir, "$base.jpg")
            val existing = when {
                webpFile.exists() && webpFile.length() > 0L -> webpFile
                legacyJpg.exists() && legacyJpg.length() > 0L -> legacyJpg
                else -> null
            }

            val bmp = thumbSemaphore.withPermit {
                if (existing != null) {
                    runCatching {
                        synchronized(cacheLock) {
                            existing.setLastModified(System.currentTimeMillis())
                        }
                        BitmapFactory.decodeFile(existing.absolutePath)
                    }.getOrNull()
                } else {
                    // 1. Try lightweight ~30 KB WebP preview first to save bandwidth
                    val smallBmp = runCatching {
                        val bytes = downloadBytes(proxyThumbUrl(item.downloadUrl), timeoutReadMs = 10_000)
                            ?: return@runCatching null
                        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                        synchronized(cacheLock) {
                            FileOutputStream(webpFile).use { fos -> fos.write(bytes) }
                        }
                        decoded
                    }.getOrNull()

                    // 2. Fallback to raw GitHub file downsampled in RAM + cached locally as compact WebP
                    smallBmp ?: runCatching {
                        val bytes = downloadBytes(item.downloadUrl, timeoutReadMs = 15_000) ?: return@runCatching null
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        var sample = 1
                        val maxDim = 280
                        val largest = max(bounds.outWidth, bounds.outHeight)
                        while (largest / sample > maxDim * 2) sample *= 2
                        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return@runCatching null
                        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            Bitmap.CompressFormat.WEBP_LOSSY
                        } else {
                            @Suppress("DEPRECATION")
                            Bitmap.CompressFormat.WEBP
                        }
                        synchronized(cacheLock) {
                            FileOutputStream(webpFile).use { fos -> decoded.compress(format, 72, fos) }
                        }
                        decoded
                    }.getOrNull()
                }
            } ?: return@withContext null

            enforceCacheLimit(appCtx)
            val img = bmp.asImageBitmap()
            thumbMemCache.put(cacheKey, img)
            img
        }

    /** Downloads (or hits LRU disk cache for) a remote wallpaper and imports it under a stable name. */
    suspend fun downloadWallpaper(context: Context, item: OnlineWallpaperItem): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
                val cachedFile = fullCacheFile(appCtx, item)
                if (!cachedFile.exists() || cachedFile.length() == 0L) {
                    val conn = (URL(item.downloadUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 12_000
                        readTimeout = 25_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "HyperionManager/${BuildConfig.VERSION_NAME}")
                    }
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        conn.disconnect()
                        throw IllegalStateException("Download failed (HTTP $code)")
                    }
                    val tmpFile = File(fullCacheDir(appCtx), "${cachedFile.name}.tmp")
                    try {
                        conn.inputStream.use { input ->
                            FileOutputStream(tmpFile).use { output -> input.copyTo(output) }
                        }
                        conn.disconnect()
                        synchronized(cacheLock) {
                            if (!tmpFile.renameTo(cachedFile)) {
                                tmpFile.copyTo(cachedFile, overwrite = true)
                                tmpFile.delete()
                            }
                        }
                    } finally {
                        runCatching { if (tmpFile.exists()) tmpFile.delete() }
                    }
                }
                synchronized(cacheLock) {
                    runCatching { cachedFile.setLastModified(System.currentTimeMillis()) }
                }
                val savedName = WallpaperRepository.importCachedFileWithName(
                    context = appCtx,
                    sourceFile = cachedFile,
                    targetName = onlineLocalFileName(item),
                )
                enforceCacheLimit(appCtx)
                savedName
            }
        }

    fun getCacheStats(context: Context): WallpaperCacheStats = synchronized(cacheLock) {
        val fullFiles = snapshotEntries(fullCacheDir(context), ignoreTmp = true)
        val thumbFiles = snapshotEntries(thumbDir(context), ignoreTmp = false)
        val totalBytes = fullFiles.sumOf { it.length } + thumbFiles.sumOf { it.length }
        WallpaperCacheStats(
            fullCount = fullFiles.size,
            thumbCount = thumbFiles.size,
            totalBytes = totalBytes,
        )
    }

    /** Enforces the user's configured cache limit (MB/GB or wallpaper count) using thread-safe LRU eviction. */
    fun enforceCacheLimit(context: Context) {
        synchronized(cacheLock) {
            runCatching {
                val settings = AppPreferences.settings.value
                val fullFiles = snapshotEntries(fullCacheDir(context), ignoreTmp = true)
                val thumbFiles = snapshotEntries(thumbDir(context), ignoreTmp = false)

                when (settings.wallpaperCacheLimitMode) {
                    CacheLimitMode.SIZE -> {
                        val maxBytes = settings.wallpaperCacheLimitMb.coerceIn(25, 2048).toLong() * 1024L * 1024L
                        var totalBytes = fullFiles.sumOf { it.length } + thumbFiles.sumOf { it.length }
                        // Evict oldest full downloads first so lightweight preview grid stays fast
                        while (totalBytes > maxBytes && fullFiles.isNotEmpty()) {
                            val oldest = fullFiles.removeAt(0)
                            if (runCatching { oldest.file.delete() }.getOrDefault(false)) {
                                totalBytes -= oldest.length
                            }
                        }
                        while (totalBytes > maxBytes && thumbFiles.isNotEmpty()) {
                            val oldest = thumbFiles.removeAt(0)
                            if (runCatching { oldest.file.delete() }.getOrDefault(false)) {
                                totalBytes -= oldest.length
                            }
                        }
                    }
                    CacheLimitMode.COUNT -> {
                        val maxFull = settings.wallpaperCacheLimitCount.coerceIn(10, 500)
                        while (fullFiles.size > maxFull) {
                            val oldest = fullFiles.removeAt(0)
                            runCatching { oldest.file.delete() }
                        }
                        val maxThumbs = max(maxFull * 4, 80)
                        while (thumbFiles.size > maxThumbs) {
                            val oldest = thumbFiles.removeAt(0)
                            runCatching { oldest.file.delete() }
                        }
                    }
                }
            }
        }
    }

    fun clearCache(context: Context) {
        synchronized(cacheLock) {
            runCatching {
                fullCacheDir(context).listFiles()?.forEach { runCatching { it.delete() } }
                thumbDir(context).listFiles()?.forEach { runCatching { it.delete() } }
            }
        }
        thumbMemCache.evictAll()
    }
}
