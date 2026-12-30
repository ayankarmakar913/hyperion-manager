package io.github.ayankarmakar913.hyperion.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.ayankarmakar913.hyperion.BuildConfig
import kotlinx.coroutines.Dispatchers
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

/**
 * Dynamically browses `wallpapers/<category>/` in the repository via GitHub Contents API.
 * Any new subfolder or image uploaded to GitHub appears automatically without an app update.
 */
object OnlineWallpaperRepository {
    private const val REPO = "ayankarmakar913/hyperion-manager"
    private const val ROOT_PATH = "wallpapers"
    private const val CONTENTS_API = "https://api.github.com/repos/$REPO/contents"
    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp")
    private val thumbCache = object : LruCache<String, ImageBitmap>(32) {}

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

    suspend fun loadRemoteThumbnail(context: Context, item: OnlineWallpaperItem): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val cacheKey = "${item.category}/${item.name}:${item.sha.take(8)}"
            thumbCache.get(cacheKey)?.let { return@withContext it }

            val thumbDir = File(context.applicationContext.cacheDir, "online_wp_thumbs").apply { mkdirs() }
            val safeFile = File(thumbDir, "${item.category}_${item.sha.take(10).ifBlank { item.name.hashCode().toString() }}.jpg")

            val bmp = if (safeFile.exists() && safeFile.length() > 0L) {
                runCatching { BitmapFactory.decodeFile(safeFile.absolutePath) }.getOrNull()
            } else {
                runCatching {
                    val conn = (URL(item.downloadUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10_000
                        readTimeout = 15_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "HyperionManager/${BuildConfig.VERSION_NAME}")
                    }
                    if (conn.responseCode !in 200..299) {
                        conn.disconnect()
                        return@runCatching null
                    }
                    val bytes = conn.inputStream.use { it.readBytes() }
                    conn.disconnect()

                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    var sample = 1
                    val maxDim = 280
                    val largest = max(bounds.outWidth, bounds.outHeight)
                    while (largest / sample > maxDim * 2) sample *= 2
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return@runCatching null
                    FileOutputStream(safeFile).use { fos -> decoded.compress(Bitmap.CompressFormat.JPEG, 82, fos) }
                    decoded
                }.getOrNull()
            } ?: return@withContext null

            val img = bmp.asImageBitmap()
            thumbCache.put(cacheKey, img)
            img
        }

    /** Downloads a remote wallpaper and saves it into internal storage via WallpaperRepository. */
    suspend fun downloadWallpaper(context: Context, item: OnlineWallpaperItem): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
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
                val tmpDir = File(appCtx.cacheDir, "online_wp_dl").apply { mkdirs() }
                val ext = item.name.substringAfterLast('.', "jpg").lowercase()
                val tmpFile = File(tmpDir, "dl_${System.currentTimeMillis()}.$ext")
                try {
                    conn.inputStream.use { input ->
                        FileOutputStream(tmpFile).use { output -> input.copyTo(output) }
                    }
                    conn.disconnect()
                    val saved = WallpaperRepository.importWallpapers(
                        appCtx,
                        listOf(android.net.Uri.fromFile(tmpFile)),
                    )
                    saved.firstOrNull() ?: throw IllegalStateException("Could not decode downloaded image.")
                } finally {
                    runCatching { tmpFile.delete() }
                }
            }
        }
}
