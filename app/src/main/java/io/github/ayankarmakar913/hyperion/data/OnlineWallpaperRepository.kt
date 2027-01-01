package io.github.ayankarmakar913.hyperion.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.ayankarmakar913.hyperion.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max

/** Defines one independent remote GitHub directory feeding a wallpaper category. */
data class WallpaperSource(
    val id: String,
    val repo: String,
    val branch: String,
    val path: String,
    val categoryId: String,
    val categoryLabel: String,
    val thumbDir: String? = null,
    val isPrimary: Boolean = false,
)

data class OnlineWallpaperCategory(
    val id: String,
    val label: String,
    val path: String,
    val sources: List<WallpaperSource> = emptyList(),
)

data class OnlineWallpaperItem(
    val name: String,
    val category: String,
    val downloadUrl: String,
    val sha: String,
    val thumbUrl: String? = null,
    val sourceId: String = "",
)

data class WallpaperCacheStats(
    val fullCount: Int,
    val thumbCount: Int,
    val totalBytes: Long,
)

/**
 * Fault-isolated multi-source wallpaper repository:
 *  - Dynamically discovers folders in `ayankarmakar913/hyperion-manager/wallpapers/`.
 *  - Directly links curated mobile/portrait external GitHub wallpaper repos (0 MB added to our repo).
 *  - Each source is fetched independently under `supervisorScope` with disk index caching (6h TTL)
 *    and stale-cache fallback — if one repo is down, 404, or rate-limited, all other repos keep working.
 *  - Previews fetch ~30 KB 320px WebP thumbnails via wsrv.nl (preferring pre-built repo thumbnails when
 *    available) with automatic fallback to downsampled originals.
 */
object OnlineWallpaperRepository {
    private const val PRIMARY_REPO = "ayankarmakar913/hyperion-manager"
    private const val PRIMARY_BRANCH = "main"
    private const val PRIMARY_ROOT_PATH = "wallpapers"
    private const val API_BASE = "https://api.github.com/repos"
    private const val THUMB_DIR_NAME = "online_wp_thumbs"
    private const val FULL_CACHE_DIR_NAME = "online_wp_full"
    private const val INDEX_TTL_MS = 6L * 60L * 60L * 1000L

    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp")
    // Byte-bounded 24 MB memory cache so large catalogs (e.g. Mobile) never exhaust RAM on low-RAM devices
    private val thumbMemCache = object : LruCache<String, ImageBitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            ((value.width.toLong() * value.height.toLong() * 4L) / 1024L).toInt().coerceAtLeast(1)
    }
    private val thumbSemaphore = Semaphore(4)
    private val cacheLock = Any()
    private val thumbWriteCount = AtomicInteger(0)
    @Volatile
    private var lastCacheSweepMs = 0L
    private const val CACHE_SWEEP_INTERVAL_MS = 20_000L
    private const val CACHE_SWEEP_WRITE_BATCH = 16
    private const val TOUCH_INTERVAL_MS = 60_000L

    // In-memory index cache so switching tabs never burns extra GitHub API requests
    private val memSourceCache = ConcurrentHashMap<String, Pair<Long, List<OnlineWallpaperItem>>>()
    @Volatile
    private var memPrimaryCats: Pair<Long, List<WallpaperSource>>? = null

    /**
     * External mobile/portrait wallpaper sources merged cleanly alongside our own repo.
     * Adding/removing entries here automatically updates categories in the app.
     */
    private val EXTERNAL_SOURCES: List<WallpaperSource> = listOf(
        WallpaperSource(
            id = "harilvfs_mobile",
            repo = "harilvfs/androidwallpapers",
            branch = "main",
            path = "",
            categoryId = "mobile",
            categoryLabel = "Mobile",
            thumbDir = ".thumbnails",
        ),
        WallpaperSource(
            id = "ropapermaker_mobile",
            repo = "ropapermaker/Wallpapers",
            branch = "main",
            path = "mobile",
            categoryId = "mobile",
            categoryLabel = "Mobile",
        ),
        WallpaperSource(
            id = "joydeep_mobile",
            repo = "JoydeepMallick/Wallpapers",
            branch = "main",
            path = "Mobile",
            categoryId = "mobile",
            categoryLabel = "Mobile",
        ),
        WallpaperSource(
            id = "wallwidgy_android",
            repo = "not-ayan/wallwidgy",
            branch = "main",
            path = "public/android",
            categoryId = "mobile",
            categoryLabel = "Mobile",
        ),
        WallpaperSource(
            id = "joydeep_mobile_anime",
            repo = "JoydeepMallick/Wallpapers",
            branch = "main",
            path = "Mobile/WaifuSpecial",
            categoryId = "anime",
            categoryLabel = "Anime",
        ),
    )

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

    private fun encodePath(path: String): String =
        path.split('/').filter { it.isNotEmpty() }.joinToString("/") {
            URLEncoder.encode(it, "UTF-8").replace("+", "%20")
        }

    private fun buildRawUrl(repo: String, branch: String, filePath: String): String =
        "https://raw.githubusercontent.com/$repo/$branch/${encodePath(filePath)}"

    private fun fetchJsonArray(apiUrl: String): JSONArray {
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 10_000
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

    private fun discoverPrimarySources(): List<WallpaperSource> {
        val now = System.currentTimeMillis()
        memPrimaryCats?.let { (ts, list) ->
            if (now - ts < INDEX_TTL_MS && list.isNotEmpty()) return list
        }
        return try {
            val arr = fetchJsonArray("$API_BASE/$PRIMARY_REPO/contents/$PRIMARY_ROOT_PATH?ref=$PRIMARY_BRANCH")
            val discovered = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optString("type") != "dir") continue
                    val name = obj.optString("name").trim()
                    val path = obj.optString("path").trim()
                    if (name.isNotEmpty() && !name.startsWith(".")) {
                        val id = name.lowercase()
                        add(
                            WallpaperSource(
                                id = "primary_${sanitizeToken(id)}",
                                repo = PRIMARY_REPO,
                                branch = PRIMARY_BRANCH,
                                path = path,
                                categoryId = id,
                                categoryLabel = prettifyCategory(name),
                                isPrimary = true,
                            )
                        )
                    }
                }
            }
            if (discovered.isNotEmpty()) {
                memPrimaryCats = now to discovered
            }
            discovered
        } catch (_: Exception) {
            // Fall back to stale cached primary categories if GitHub API is temporarily unreachable
            memPrimaryCats?.second.orEmpty()
        }
    }

    private fun mergeCategories(allSources: List<WallpaperSource>): List<OnlineWallpaperCategory> {
        val grouped = linkedMapOf<String, MutableList<WallpaperSource>>()
        for (src in allSources) {
            val key = src.categoryId.lowercase()
            grouped.getOrPut(key) { mutableListOf() }.add(src)
        }
        return grouped.entries.map { (id, list) ->
            val primary = list.firstOrNull { it.isPrimary }
            val label = primary?.categoryLabel ?: list.first().categoryLabel
            val path = primary?.path ?: list.first().path
            OnlineWallpaperCategory(
                id = id,
                label = label,
                path = path,
                sources = list.toList(),
            )
        }.sortedBy { it.label.lowercase() }
    }

    suspend fun fetchCategories(): Result<List<OnlineWallpaperCategory>> = withContext(Dispatchers.IO) {
        // Primary discovery never breaks external sources if our repo is down or rate-limited
        val primarySources = runCatching { discoverPrimarySources() }.getOrDefault(emptyList())
        val merged = mergeCategories(primarySources + EXTERNAL_SOURCES)
        if (merged.isNotEmpty()) Result.success(merged)
        else Result.failure(IllegalStateException("No wallpaper sources available."))
    }

    private fun fetchSourceItems(source: WallpaperSource): List<OnlineWallpaperItem> {
        val now = System.currentTimeMillis()
        val cached = memSourceCache[source.id]
        if (cached != null && now - cached.first < INDEX_TTL_MS) {
            return cached.second
        }
        return try {
            val encodedPath = encodePath(source.path)
            val pathSuffix = if (encodedPath.isNotEmpty()) "/$encodedPath" else ""
            val url = "$API_BASE/${source.repo}/contents$pathSuffix?ref=${source.branch}"
            val arr = fetchJsonArray(url)
            val seenStems = HashSet<String>()
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optString("type") != "file") continue
                    val name = obj.optString("name").trim()
                    if (name.startsWith(".")) continue
                    val ext = name.substringAfterLast('.', "").lowercase()
                    if (ext !in IMAGE_EXTS) continue
                    val dlUrl = obj.optString("download_url").trim().takeIf { it.startsWith("https://") }
                        ?: buildRawUrl(source.repo, source.branch, obj.optString("path").ifBlank { name })
                    val sha = obj.optString("sha").trim()
                    // Deduplicate same-stem formats (e.g. foo.jpg + foo.webp in the same folder)
                    val stem = name.substringBeforeLast('.').lowercase()
                    if (!seenStems.add(stem)) continue
                    val thumbUrl = source.thumbDir?.takeIf { it.isNotBlank() }?.let { tDir ->
                        val tPath = if (source.path.isNotBlank()) "${source.path}/$tDir/$name" else "$tDir/$name"
                        buildRawUrl(source.repo, source.branch, tPath)
                    }
                    add(
                        OnlineWallpaperItem(
                            name = name,
                            category = source.categoryId,
                            downloadUrl = dlUrl,
                            sha = sha,
                            thumbUrl = thumbUrl,
                            sourceId = source.id,
                        )
                    )
                }
            }.sortedBy { it.name.lowercase() }
            memSourceCache[source.id] = now to items
            items
        } catch (exc: Exception) {
            // If this source fails (down/404/rate-limited), fall back to stale cache before surfacing failure
            cached?.second ?: throw exc
        }
    }

    suspend fun fetchWallpapers(category: OnlineWallpaperCategory): Result<List<OnlineWallpaperItem>> =
        withContext(Dispatchers.IO) {
            val sources = if (category.sources.isNotEmpty()) {
                category.sources
            } else {
                listOf(
                    WallpaperSource(
                        id = "primary_${sanitizeToken(category.id)}",
                        repo = PRIMARY_REPO,
                        branch = PRIMARY_BRANCH,
                        path = category.path,
                        categoryId = category.id,
                        categoryLabel = category.label,
                        isPrimary = true,
                    )
                )
            }

            supervisorScope {
                val results = sources.map { src ->
                    async { runCatching { fetchSourceItems(src) } }
                }.awaitAll()

                val combined = ArrayList<OnlineWallpaperItem>()
                val seenKeys = HashSet<String>()
                var anySuccess = false
                var lastErr: Throwable? = null

                for (res in results) {
                    res.onSuccess { list ->
                        anySuccess = true
                        for (item in list) {
                            // Deduplicate identical images by Git blob SHA across repos
                            val dedupKey = item.sha.takeIf { it.isNotBlank() } ?: item.downloadUrl
                            if (seenKeys.add(dedupKey)) {
                                combined.add(item)
                            }
                        }
                    }.onFailure { exc ->
                        lastErr = exc
                    }
                }

                if (anySuccess) {
                    Result.success(combined)
                } else {
                    Result.failure(lastErr ?: IllegalStateException("All sources for ${category.label} failed."))
                }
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

    private fun decodeAndCacheThumb(bytes: ByteArray, outFile: File, maxDim: Int = 280): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val largest = max(bounds.outWidth, bounds.outHeight)
        while (largest / sample > maxDim * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        synchronized(cacheLock) {
            FileOutputStream(outFile).use { fos -> decoded.compress(format, 72, fos) }
        }
        return decoded
    }

    private fun thumbCacheKey(item: OnlineWallpaperItem): String =
        "${item.category}/${item.name}:${item.sha.take(8)}"

    /** Returns an already-decoded thumbnail from RAM without suspending, preventing scroll-back shimmer flashes. */
    fun peekThumbnail(item: OnlineWallpaperItem): ImageBitmap? =
        thumbMemCache.get(thumbCacheKey(item))

    private inline fun <T> runCatchingNonCancel(block: () -> T): T? = try {
        block()
    } catch (c: CancellationException) {
        throw c
    } catch (_: Exception) {
        null
    }

    private fun enforceCacheLimitThrottled(context: Context) {
        val now = System.currentTimeMillis()
        val writes = thumbWriteCount.incrementAndGet()
        if (writes >= CACHE_SWEEP_WRITE_BATCH || now - lastCacheSweepMs >= CACHE_SWEEP_INTERVAL_MS) {
            thumbWriteCount.set(0)
            lastCacheSweepMs = now
            enforceCacheLimit(context)
        }
    }

    suspend fun loadRemoteThumbnail(context: Context, item: OnlineWallpaperItem): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val cacheKey = thumbCacheKey(item)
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

            // Serve disk-cache hits immediately without waiting behind slow network downloads
            if (existing != null) {
                currentCoroutineContext().ensureActive()
                val cachedBmp = runCatchingNonCancel {
                    val now = System.currentTimeMillis()
                    if (now - existing.lastModified() > TOUCH_INTERVAL_MS) {
                        synchronized(cacheLock) {
                            existing.setLastModified(now)
                        }
                    }
                    BitmapFactory.decodeFile(existing.absolutePath)
                }
                if (cachedBmp != null) {
                    val img = cachedBmp.asImageBitmap()
                    thumbMemCache.put(cacheKey, img)
                    return@withContext img
                }
            }

            var wroteToDisk = false
            val bmp = thumbSemaphore.withPermit {
                currentCoroutineContext().ensureActive()
                val previewSource = item.thumbUrl ?: item.downloadUrl

                // 1. Try lightweight ~30 KB WebP preview via wsrv.nl
                val smallBmp = runCatchingNonCancel {
                    val bytes = downloadBytes(proxyThumbUrl(previewSource), timeoutReadMs = 10_000)
                        ?: return@runCatchingNonCancel null
                    currentCoroutineContext().ensureActive()
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatchingNonCancel null
                    synchronized(cacheLock) {
                        FileOutputStream(webpFile).use { fos -> fos.write(bytes) }
                    }
                    wroteToDisk = true
                    decoded
                }

                // 2. Try repo's pre-built thumbnail directly if available
                val repoThumbBmp = smallBmp ?: item.thumbUrl?.let { tUrl ->
                    currentCoroutineContext().ensureActive()
                    runCatchingNonCancel {
                        val bytes = downloadBytes(tUrl, timeoutReadMs = 12_000) ?: return@runCatchingNonCancel null
                        currentCoroutineContext().ensureActive()
                        decodeAndCacheThumb(bytes, webpFile)?.also { wroteToDisk = true }
                    }
                }

                // 3. Fallback to raw GitHub file downsampled in RAM + cached locally as compact WebP
                repoThumbBmp ?: run {
                    currentCoroutineContext().ensureActive()
                    runCatchingNonCancel {
                        val bytes = downloadBytes(item.downloadUrl, timeoutReadMs = 15_000) ?: return@runCatchingNonCancel null
                        currentCoroutineContext().ensureActive()
                        decodeAndCacheThumb(bytes, webpFile)?.also { wroteToDisk = true }
                    }
                }
            } ?: return@withContext null

            if (wroteToDisk) {
                enforceCacheLimitThrottled(appCtx)
            }
            val img = bmp.asImageBitmap()
            thumbMemCache.put(cacheKey, img)
            img
        }

    /**
     * Downloads a remote wallpaper into a temporary file, imports a screen-resolution copy into
     * internal storage, and immediately deletes the temporary full-resolution download so only
     * lightweight preview thumbnails remain in cache.
     */
    suspend fun downloadWallpaper(
        context: Context,
        item: OnlineWallpaperItem,
        onProgress: (Float) -> Unit = {},
    ): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
                val tmpFile = File(fullCacheDir(appCtx), "${onlineLocalFileName(item)}.${System.nanoTime()}.tmp")
                try {
                    val conn = (URL(item.downloadUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 12_000
                        readTimeout = 25_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "HyperionManager/${BuildConfig.VERSION_NAME}")
                    }
                    try {
                        val code = conn.responseCode
                        if (code !in 200..299) {
                            throw IllegalStateException("Download failed (HTTP $code)")
                        }
                        val totalLen = conn.contentLengthLong
                        if (totalLen <= 0L) onProgress(-1f) else onProgress(0f)
                        conn.inputStream.use { input ->
                            FileOutputStream(tmpFile).use { output ->
                                val buf = ByteArray(8192)
                                var received = 0L
                                var lastReported = 0L
                                while (true) {
                                    val read = input.read(buf)
                                    if (read <= 0) break
                                    output.write(buf, 0, read)
                                    received += read
                                    if (totalLen > 0L && (received - lastReported >= 24_576L || received >= totalLen)) {
                                        lastReported = received
                                        onProgress((received.toFloat() / totalLen.toFloat()).coerceIn(0f, 1f))
                                    }
                                }
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                    onProgress(1f)
                    val savedName = WallpaperRepository.importCachedFileWithName(
                        context = appCtx,
                        sourceFile = tmpFile,
                        targetName = onlineLocalFileName(item),
                        group = prettifyCategory(item.category),
                    )
                    enforceCacheLimit(appCtx)
                    savedName
                } finally {
                    synchronized(cacheLock) {
                        runCatching { if (tmpFile.exists()) tmpFile.delete() }
                    }
                }
            }
        }

    private fun purgeLegacyFullCacheLocked(context: Context) {
        runCatching {
            val dir = fullCacheDir(context)
            dir.listFiles()?.forEach { f ->
                // Leave active in-flight .tmp files alone; purge leftover full-res cached images
                if (f.isFile && !f.name.endsWith(".tmp")) {
                    runCatching { f.delete() }
                }
            }
        }
    }

    fun getCacheStats(context: Context): WallpaperCacheStats = synchronized(cacheLock) {
        purgeLegacyFullCacheLocked(context)
        val thumbFiles = snapshotEntries(thumbDir(context), ignoreTmp = false)
        val totalBytes = thumbFiles.sumOf { it.length }
        WallpaperCacheStats(
            fullCount = 0,
            thumbCount = thumbFiles.size,
            totalBytes = totalBytes,
        )
    }

    /** Enforces the user's configured preview cache limit (MB/GB or count) using thread-safe LRU eviction. */
    fun enforceCacheLimit(context: Context) {
        synchronized(cacheLock) {
            runCatching {
                purgeLegacyFullCacheLocked(context)
                val settings = AppPreferences.settings.value
                val thumbFiles = snapshotEntries(thumbDir(context), ignoreTmp = false)

                when (settings.wallpaperCacheLimitMode) {
                    CacheLimitMode.SIZE -> {
                        val maxBytes = settings.wallpaperCacheLimitMb.coerceIn(25, 2048).toLong() * 1024L * 1024L
                        var totalBytes = thumbFiles.sumOf { it.length }
                        while (totalBytes > maxBytes && thumbFiles.isNotEmpty()) {
                            val oldest = thumbFiles.removeAt(0)
                            if (runCatching { oldest.file.delete() }.getOrDefault(false)) {
                                totalBytes -= oldest.length
                            }
                        }
                    }
                    CacheLimitMode.COUNT -> {
                        val maxThumbs = settings.wallpaperCacheLimitCount.coerceIn(10, 500)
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
        memSourceCache.clear()
        memPrimaryCats = null
        thumbMemCache.evictAll()
    }
}

/**
 * App-scoped download manager so tapping an online wallpaper and immediately navigating back
 * still finishes the download in the background and applies the wallpaper automatically.
 */
object OnlineWallpaperDownloadController {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _progress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val progress: StateFlow<Map<String, Float>> = _progress.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    @Volatile
    private var lastRequestedFile: String? = null

    fun clearError() {
        _lastError.value = null
    }

    fun startDownloadAndApply(context: Context, item: OnlineWallpaperItem) {
        val appCtx = context.applicationContext
        val localName = OnlineWallpaperRepository.onlineLocalFileName(item)
        if (_progress.value.containsKey(localName)) return
        _lastError.value = null
        lastRequestedFile = localName
        _progress.update { it + (localName to 0f) }

        appScope.launch {
            OnlineWallpaperRepository.downloadWallpaper(
                context = appCtx,
                item = item,
                onProgress = { p ->
                    _progress.update { cur ->
                        if (localName in cur) cur + (localName to p) else cur
                    }
                },
            )
                .onSuccess { savedName ->
                    AppPreferences.addWallpapers(listOf(savedName))
                    val activeCount = _progress.value.size
                    val isLatest = lastRequestedFile == localName
                    if (isLatest || activeCount <= 1 || AppPreferences.settings.value.activeWallpaperFile == null) {
                        val idx = AppPreferences.settings.value.wallpapers.indexOf(savedName)
                        if (idx >= 0) AppPreferences.selectWallpaper(idx)
                    }
                }
                .onFailure {
                    _lastError.value = friendlyNetworkError(it)
                }
            _progress.update { it - localName }
        }
    }
}

/** Converts raw DNS/socket failures into clear user-facing offline messages. */
fun friendlyNetworkError(err: Throwable?): String {
    val msg = err?.message.orEmpty().lowercase()
    return when {
        err is java.net.UnknownHostException ||
            err is java.net.ConnectException ||
            err is java.net.NoRouteToHostException ||
            msg.contains("unable to resolve host") ||
            msg.contains("no address associated") ||
            msg.contains("failed to connect") ||
            msg.contains("network is unreachable") ||
            msg.contains("eai_nodata") ->
            "No internet connection. Please check your Wi-Fi or mobile data and try again."
        err is java.net.SocketTimeoutException || msg.contains("timed out") ->
            "Connection timed out. Please check your internet connection and try again."
        else -> err?.message?.takeIf { it.isNotBlank() } ?: "Unable to load wallpapers. Please try again."
    }
}
