package io.github.ayankarmakar913.hyperion.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Stores imported custom wallpapers inside internal app storage (filesDir/wallpapers)
 * so URI grants never expire, and caches fast multi-pass blurred bitmaps so blur works
 * consistently across Android 8–16 (API 26–36) including inside Liquid Glass backdrops.
 */
object WallpaperRepository {
    private const val DIR_NAME = "wallpapers"
    private const val MAX_WALLPAPER_DIM = 1440
    private const val THUMB_MAX_DIM = 320
    private const val BLUR_WORK_DIM = 320

    private val fullCache = object : LruCache<String, ImageBitmap>(6) {}
    private val thumbCache = object : LruCache<String, ImageBitmap>(24) {}

    private fun wallpaperDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    fun fileFor(context: Context, fileName: String): File {
        val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
        return File(wallpaperDir(context), safeName)
    }

    suspend fun importWallpapers(context: Context, uris: List<Uri>): List<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val dir = wallpaperDir(appCtx)
        val saved = mutableListOf<String>()
        val ts = System.currentTimeMillis()
        uris.forEachIndexed { idx, uri ->
            runCatching {
                val bmp = decodeScaledBitmap(appCtx, uri, MAX_WALLPAPER_DIM) ?: return@runCatching
                val name = "wp_${ts}_${idx}.jpg"
                val outFile = File(dir, name)
                FileOutputStream(outFile).use { fos ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                }
                bmp.recycle()
                if (outFile.exists() && outFile.length() > 0L) {
                    saved.add(name)
                }
            }
        }
        saved
    }

    fun deleteWallpaper(context: Context, fileName: String) {
        runCatching {
            val f = fileFor(context, fileName)
            if (f.exists()) f.delete()
        }
        thumbCache.remove(fileName)
        evictFullFor(fileName)
    }

    fun clearAllWallpapers(context: Context) {
        runCatching {
            wallpaperDir(context).listFiles()?.forEach { runCatching { it.delete() } }
        }
        thumbCache.evictAll()
        fullCache.evictAll()
    }

    private fun evictFullFor(fileName: String) {
        val snapshot = fullCache.snapshot()
        snapshot.keys.filter { it.startsWith("$fileName:") }.forEach { fullCache.remove(it) }
    }

    suspend fun loadThumbnail(context: Context, fileName: String): ImageBitmap? = withContext(Dispatchers.IO) {
        thumbCache.get(fileName)?.let { return@withContext it }
        val file = fileFor(context, fileName)
        if (!file.exists()) return@withContext null
        val bmp = runCatching { decodeFileScaled(file, THUMB_MAX_DIM) }.getOrNull() ?: return@withContext null
        val img = bmp.asImageBitmap()
        thumbCache.put(fileName, img)
        img
    }

    suspend fun loadWallpaperBitmap(
        context: Context,
        fileName: String,
        blurDp: Float,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val blurKey = blurDp.coerceIn(0f, 30f).roundToInt()
        val cacheKey = "$fileName:$blurKey"
        fullCache.get(cacheKey)?.let { return@withContext it }

        val file = fileFor(context, fileName)
        if (!file.exists()) return@withContext null

        val resultBmp = runCatching {
            if (blurKey <= 0) {
                decodeFileScaled(file, MAX_WALLPAPER_DIM)
            } else {
                val small = decodeFileScaled(file, BLUR_WORK_DIM) ?: return@runCatching null
                val radius = (blurKey * 0.65f).roundToInt().coerceIn(1, 20)
                val blurred = fastBoxBlur3Pass(small, radius)
                if (blurred !== small) small.recycle()
                blurred
            }
        }.getOrNull() ?: return@withContext null

        val img = resultBmp.asImageBitmap()
        fullCache.put(cacheKey, img)
        img
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val largest = max(w, h)
                if (largest > maxDim) {
                    val scale = maxDim.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).roundToInt().coerceAtLeast(1),
                        (h * scale).roundToInt().coerceAtLeast(1),
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }
    }

    private fun decodeFileScaled(file: File, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val largest = max(decoded.width, decoded.height)
        if (largest <= maxDim) return decoded
        val scale = maxDim.toFloat() / largest.toFloat()
        val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(width, height)
        while (largest / sample > maxDim * 2) {
            sample *= 2
        }
        return sample
    }

    /** 3-pass separable box blur approximating a smooth Gaussian blur across all Android versions. */
    private fun fastBoxBlur3Pass(src: Bitmap, radius: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 2 || h <= 2 || radius <= 0) return src
        val r = radius.coerceAtMost(max(1, minOf(w, h) / 4))
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        repeat(3) {
            blurHorizontal(pixels, temp, w, h, r)
            blurVertical(temp, pixels, w, h, r)
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun blurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val window = r * 2 + 1
        for (y in 0 until h) {
            val row = y * w
            var sr = 0
            var sg = 0
            var sb = 0
            for (i in -r..r) {
                val x = i.coerceIn(0, w - 1)
                val c = src[row + x]
                sr += (c ushr 16) and 0xFF
                sg += (c ushr 8) and 0xFF
                sb += c and 0xFF
            }
            for (x in 0 until w) {
                dst[row + x] = (0xFF shl 24) or ((sr / window) shl 16) or ((sg / window) shl 8) or (sb / window)
                val outX = (x - r).coerceIn(0, w - 1)
                val inX = (x + r + 1).coerceIn(0, w - 1)
                val cOut = src[row + outX]
                val cIn = src[row + inX]
                sr += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
                sg += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
                sb += (cIn and 0xFF) - (cOut and 0xFF)
            }
        }
    }

    private fun blurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val window = r * 2 + 1
        for (x in 0 until w) {
            var sr = 0
            var sg = 0
            var sb = 0
            for (i in -r..r) {
                val y = i.coerceIn(0, h - 1)
                val c = src[y * w + x]
                sr += (c ushr 16) and 0xFF
                sg += (c ushr 8) and 0xFF
                sb += c and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] = (0xFF shl 24) or ((sr / window) shl 16) or ((sg / window) shl 8) or (sb / window)
                val outY = (y - r).coerceIn(0, h - 1)
                val inY = (y + r + 1).coerceIn(0, h - 1)
                val cOut = src[outY * w + x]
                val cIn = src[inY * w + x]
                sr += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
                sg += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
                sb += (cIn and 0xFF) - (cOut and 0xFF)
            }
        }
    }
}
