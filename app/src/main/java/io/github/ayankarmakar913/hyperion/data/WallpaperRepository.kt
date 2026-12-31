package io.github.ayankarmakar913.hyperion.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.util.LruCache
import android.view.Display
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class WallpaperImportResult(
    val added: List<String>,
    val existingMatches: List<String>,
)

data class WallpaperMeta(
    val origin: String, // "local" or "online"
    val group: String,  // folder name / "Local Files" OR online category label
)

data class LocalWallpaperEntry(
    val uri: Uri,
    val group: String,
)

data class WallpaperImportState(
    val active: Boolean = false,
    val folderName: String = "",
    val discovered: Int = 0,
    val processed: Int = 0,
    val added: Int = 0,
    val duplicates: Int = 0,
    val finishedMessage: String? = null,
)

/**
 * App-scoped live wallpaper folder importer so users can leave ThemeScreen immediately
 * and watch photos appear in Selected Wallpapers in real time.
 */
object WallpaperImportController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private val _state = MutableStateFlow(WallpaperImportState())
    val state: StateFlow<WallpaperImportState> = _state.asStateFlow()

    fun dismissNotice() {
        if (!_state.value.active) {
            _state.value = WallpaperImportState()
        }
    }

    fun startFolderImport(context: Context, treeUri: Uri) {
        val appCtx = context.applicationContext
        job?.cancel()
        _state.value = WallpaperImportState(active = true, folderName = "Scanning…")
        job = scope.launch {
            var folderName = "Folder"
            var discovered = 0
            var processed = 0
            var added = 0
            var duplicates = 0
            try {
                WallpaperRepository.streamFolderImport(
                    context = appCtx,
                    treeUri = treeUri,
                    onFolderResolved = { name ->
                        folderName = name
                        _state.value = _state.value.copy(folderName = name)
                    },
                    onDiscovered = { total ->
                        discovered = total
                        _state.value = _state.value.copy(discovered = total)
                    },
                    onItemImported = { addedName, isDup ->
                        processed++
                        if (addedName != null) {
                            added++
                            AppPreferences.addWallpapers(listOf(addedName))
                        } else if (isDup) {
                            duplicates++
                        }
                        _state.value = _state.value.copy(
                            processed = processed,
                            added = added,
                            duplicates = duplicates,
                        )
                    },
                )
                val msg = when {
                    discovered == 0 -> "No supported images found in \"$folderName\"."
                    added == 0 && duplicates > 0 -> "All $duplicates wallpaper(s) in \"$folderName\" were already saved."
                    added > 0 && duplicates > 0 -> "Added $added from \"$folderName\" ($duplicates duplicate(s) skipped)."
                    added > 0 -> "Added $added wallpaper(s) from \"$folderName\"."
                    else -> "No new images imported from \"$folderName\"."
                }
                _state.value = WallpaperImportState(
                    active = false,
                    folderName = folderName,
                    discovered = discovered,
                    processed = processed,
                    added = added,
                    duplicates = duplicates,
                    finishedMessage = msg,
                )
            } catch (_: Exception) {
                _state.value = WallpaperImportState(
                    active = false,
                    folderName = folderName,
                    finishedMessage = "Could not finish importing \"$folderName\".",
                )
            }
        }
    }
}

/**
 * Stores imported custom wallpapers inside internal app storage (filesDir/wallpapers)
 * so URI grants never expire, and caches fast multi-pass blurred bitmaps so blur works
 * consistently across Android 8–16 (API 26–36) including inside Liquid Glass backdrops.
 */
object WallpaperRepository {
    const val ORIGIN_LOCAL = "local"
    const val ORIGIN_ONLINE = "online"
    const val DEFAULT_LOCAL_GROUP = "Local Files"

    private const val DIR_NAME = "wallpapers"
    private const val HASH_FILE = ".hashes.json"
    private const val META_FILE = ".meta.json"
    private const val THUMB_MAX_DIM = 320
    private const val BLUR_WORK_DIM = 320
    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "bmp", "heic", "heif")

    private data class ScreenBounds(val shortPx: Int, val longPx: Int)

    private fun getDeviceScreenBounds(context: Context): ScreenBounds {
        val appCtx = context.applicationContext
        var w = 0
        var h = 0
        runCatching {
            val dm = appCtx.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val mode = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.mode
            if (mode != null && mode.physicalWidth > 0 && mode.physicalHeight > 0) {
                w = mode.physicalWidth
                h = mode.physicalHeight
            }
        }
        if (w <= 0 || h <= 0) {
            val metrics = appCtx.resources.displayMetrics
            w = metrics.widthPixels
            h = metrics.heightPixels
        }
        return ScreenBounds(
            shortPx = min(w, h).coerceAtLeast(480),
            longPx = max(w, h).coerceAtLeast(800),
        )
    }

    /**
     * Scales oversized wallpapers down to match the device's physical screen resolution
     * using cover scaling (keeps ContentScale.Crop sharp; never upscales smaller images;
     * caps extreme panoramas at 1.5x screen length).
     */
    private fun computeTargetSize(srcW: Int, srcH: Int, screen: ScreenBounds): Pair<Int, Int> {
        if (srcW <= 0 || srcH <= 0) return srcW to srcH
        val coverScale = max(
            screen.shortPx.toFloat() / srcW.toFloat(),
            screen.longPx.toFloat() / srcH.toFloat(),
        )
        var scale = coverScale.coerceAtMost(1f)
        val maxEdge = (screen.longPx * 1.5f).roundToInt()
        val projectedMax = max(srcW * scale, srcH * scale)
        if (projectedMax > maxEdge) {
            scale *= maxEdge.toFloat() / projectedMax
        }
        return (srcW * scale).roundToInt().coerceAtLeast(1) to
            (srcH * scale).roundToInt().coerceAtLeast(1)
    }

    private val indexLock = Any()
    private val fullCache = object : LruCache<String, ImageBitmap>(6) {}
    private val thumbCache = object : LruCache<String, ImageBitmap>(48) {}

    private fun wallpaperDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    fun fileFor(context: Context, fileName: String): File {
        val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
        return File(wallpaperDir(context), safeName)
    }

    private fun hashIndexFile(context: Context): File =
        File(wallpaperDir(context), HASH_FILE)

    private fun metaIndexFile(context: Context): File =
        File(wallpaperDir(context), META_FILE)

    private fun readHashIndexLocked(context: Context): JSONObject =
        runCatching {
            val f = hashIndexFile(context)
            if (f.exists()) JSONObject(f.readText()) else JSONObject()
        }.getOrElse { JSONObject() }

    private fun writeHashIndexLocked(context: Context, obj: JSONObject) {
        runCatching { hashIndexFile(context).writeText(obj.toString()) }
    }

    private fun readMetaIndexLocked(context: Context): JSONObject =
        runCatching {
            val f = metaIndexFile(context)
            if (f.exists()) JSONObject(f.readText()) else JSONObject()
        }.getOrElse { JSONObject() }

    private fun writeMetaIndexLocked(context: Context, obj: JSONObject) {
        runCatching { metaIndexFile(context).writeText(obj.toString()) }
    }

    private fun prettifyToken(raw: String): String =
        raw.replace('-', ' ').replace('_', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                if (word.equals("amoled", ignoreCase = true)) "AMOLED"
                else word.replaceFirstChar { it.uppercase() }
            }

    /** Fallback metadata for wallpapers imported before .meta.json existed. */
    fun inferMeta(fileName: String): WallpaperMeta {
        val safe = fileName.substringAfterLast('/').substringAfterLast('\\')
        return if (safe.startsWith("online_")) {
            val stem = safe.removePrefix("online_").substringBeforeLast('.')
            val catToken = stem.substringBeforeLast('_', "").ifBlank { stem }
            val label = prettifyToken(catToken).ifBlank { "Online" }
            WallpaperMeta(origin = ORIGIN_ONLINE, group = label)
        } else {
            WallpaperMeta(origin = ORIGIN_LOCAL, group = DEFAULT_LOCAL_GROUP)
        }
    }

    fun getWallpaperMetadata(context: Context, fileNames: List<String>): Map<String, WallpaperMeta> {
        val appCtx = context.applicationContext
        return synchronized(indexLock) {
            val metaJson = readMetaIndexLocked(appCtx)
            buildMap(fileNames.size) {
                for (name in fileNames) {
                    val obj = metaJson.optJSONObject(name)
                    if (obj != null) {
                        val origin = obj.optString("origin").takeIf { it == ORIGIN_LOCAL || it == ORIGIN_ONLINE }
                            ?: inferMeta(name).origin
                        val group = obj.optString("group").trim().ifBlank { inferMeta(name).group }
                        put(name, WallpaperMeta(origin = origin, group = group))
                    } else {
                        put(name, inferMeta(name))
                    }
                }
            }
        }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return buildString(digest.size * 2) {
            for (b in digest) {
                append("%02x".format(b.toInt() and 0xFF))
            }
        }
    }

    /**
     * Scans a SAF directory tree (up to [maxDepth] nested folders) for image documents,
     * returning the root folder display name and `(documentUri, groupLabel)` entries.
     */
    suspend fun collectImagesFromTree(
        context: Context,
        treeUri: Uri,
        maxDepth: Int = 3,
    ): Pair<String, List<LocalWallpaperEntry>> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val resolver = appCtx.contentResolver
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return@withContext "Folder" to emptyList()

        val rootName = runCatching {
            val rootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
            resolver.query(
                rootUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.trim() else null
            }
        }.getOrNull().orEmpty().ifBlank {
            rootDocId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Folder" }
        }

        val collected = mutableListOf<LocalWallpaperEntry>()
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )

        fun walk(parentDocId: String, groupLabel: String, depth: Int) {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val subDirs = mutableListOf<Pair<String, String>>()
            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    while (cursor.moveToNext()) {
                        val docId = if (idCol >= 0) cursor.getString(idCol).orEmpty() else continue
                        val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty().trim() else ""
                        if (displayName.startsWith(".")) continue
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < maxDepth) {
                                val childLabel = if (displayName.isNotEmpty()) "$groupLabel / $displayName" else groupLabel
                                subDirs.add(docId to childLabel)
                            }
                        } else {
                            val ext = displayName.substringAfterLast('.', "").lowercase()
                            if (mime.startsWith("image/", ignoreCase = true) || ext in IMAGE_EXTS) {
                                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                                collected.add(LocalWallpaperEntry(uri = docUri, group = groupLabel))
                            }
                        }
                    }
                }
            }
            subDirs.sortedBy { it.second.lowercase() }.forEach { (subId, subLabel) ->
                walk(subId, subLabel, depth + 1)
            }
        }

        walk(rootDocId, rootName, 0)
        rootName to collected
    }

    /**
     * Streams images from a SAF folder tree and imports each photo live one-by-one so callers
     * can update UI immediately without waiting for the entire directory scan to complete.
     */
    suspend fun streamFolderImport(
        context: Context,
        treeUri: Uri,
        maxDepth: Int = 3,
        onFolderResolved: (String) -> Unit,
        onDiscovered: (Int) -> Unit,
        onItemImported: (addedName: String?, isDuplicate: Boolean) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val dir = wallpaperDir(appCtx)
        val resolver = appCtx.contentResolver
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return@withContext

        val rootName = runCatching {
            val rootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
            resolver.query(
                rootUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.trim() else null
            }
        }.getOrNull().orEmpty().ifBlank {
            rootDocId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Folder" }
        }
        onFolderResolved(rootName)

        val screen = getDeviceScreenBounds(appCtx)
        val hashToName = mutableMapOf<String, String>()
        synchronized(indexLock) {
            val hashIndex = readHashIndexLocked(appCtx)
            for (name in AppPreferences.settings.value.wallpapers) {
                val existingHash = hashIndex.optString(name).orEmpty()
                val f = fileFor(appCtx, name)
                if (f.exists() && existingHash.isNotEmpty()) {
                    hashToName[existingHash] = name
                }
            }
        }

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        var discoveredCount = 0
        var seq = 0

        fun importOne(uri: Uri, groupLabel: String) {
            var addedName: String? = null
            var isDup = false
            runCatching {
                val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
                val rawHash = sha256Hex(rawBytes)
                if (hashToName.containsKey(rawHash)) {
                    isDup = true
                    return@runCatching
                }
                val bmp = decodeScaledBitmap(appCtx, uri, screen) ?: return@runCatching
                val name = "wp_${System.currentTimeMillis()}_${seq++}.jpg"
                val outFile = File(dir, name)
                FileOutputStream(outFile).use { fos ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                }
                bmp.recycle()
                if (outFile.exists() && outFile.length() > 0L) {
                    hashToName[rawHash] = name
                    synchronized(indexLock) {
                        val hashIndex = readHashIndexLocked(appCtx)
                        hashIndex.put(name, rawHash)
                        writeHashIndexLocked(appCtx, hashIndex)
                        val metaIndex = readMetaIndexLocked(appCtx)
                        metaIndex.put(
                            name,
                            JSONObject()
                                .put("origin", ORIGIN_LOCAL)
                                .put("group", groupLabel.trim().ifBlank { DEFAULT_LOCAL_GROUP }),
                        )
                        writeMetaIndexLocked(appCtx, metaIndex)
                    }
                    addedName = name
                }
            }
            onItemImported(addedName, isDup)
        }

        fun walkAndImport(parentDocId: String, groupLabel: String, depth: Int) {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val subDirs = mutableListOf<Pair<String, String>>()
            val filesHere = mutableListOf<Uri>()
            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    while (cursor.moveToNext()) {
                        val docId = if (idCol >= 0) cursor.getString(idCol).orEmpty() else continue
                        val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty().trim() else ""
                        if (displayName.startsWith(".")) continue
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < maxDepth) {
                                val childLabel = if (displayName.isNotEmpty()) "$groupLabel / $displayName" else groupLabel
                                subDirs.add(docId to childLabel)
                            }
                        } else {
                            val ext = displayName.substringAfterLast('.', "").lowercase()
                            if (mime.startsWith("image/", ignoreCase = true) || ext in IMAGE_EXTS) {
                                filesHere.add(DocumentsContract.buildDocumentUriUsingTree(treeUri, docId))
                            }
                        }
                    }
                }
            }
            if (filesHere.isNotEmpty()) {
                discoveredCount += filesHere.size
                onDiscovered(discoveredCount)
                for (uri in filesHere) {
                    importOne(uri, groupLabel)
                }
            }
            subDirs.sortedBy { it.second.lowercase() }.forEach { (subId, subLabel) ->
                walkAndImport(subId, subLabel, depth + 1)
            }
        }

        walkAndImport(rootDocId, rootName, 0)
    }

    suspend fun importWallpapers(context: Context, uris: List<Uri>): List<String> =
        importWallpapersWithDedup(context, uris).added

    suspend fun importWallpapersWithDedup(
        context: Context,
        uris: List<Uri>,
        origin: String = ORIGIN_LOCAL,
        group: String = DEFAULT_LOCAL_GROUP,
    ): WallpaperImportResult = importWallpaperEntriesWithDedup(
        context = context,
        entries = uris.map { LocalWallpaperEntry(uri = it, group = group) },
        origin = origin,
    )

    suspend fun importWallpaperEntriesWithDedup(
        context: Context,
        entries: List<LocalWallpaperEntry>,
        origin: String = ORIGIN_LOCAL,
    ): WallpaperImportResult =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            val dir = wallpaperDir(appCtx)
            val hashIndex: JSONObject
            val metaIndex: JSONObject
            synchronized(indexLock) {
                hashIndex = readHashIndexLocked(appCtx)
                metaIndex = readMetaIndexLocked(appCtx)
            }
            val activeList = AppPreferences.settings.value.wallpapers
            // Map existing SHA-256 -> fileName only for files still present in the user's list & disk
            val hashToName = mutableMapOf<String, String>()
            for (name in activeList) {
                val existingHash = hashIndex.optString(name).orEmpty()
                val f = fileFor(appCtx, name)
                if (f.exists()) {
                    if (existingHash.isNotEmpty()) {
                        hashToName[existingHash] = name
                    } else {
                        val computed = runCatching { sha256Hex(f.readBytes()) }.getOrNull()
                        if (!computed.isNullOrEmpty()) {
                            hashIndex.put(name, computed)
                            hashToName[computed] = name
                        }
                    }
                }
            }

            val added = mutableListOf<String>()
            val existingMatches = mutableListOf<String>()
            val screen = getDeviceScreenBounds(appCtx)
            val ts = System.currentTimeMillis()
            entries.forEachIndexed { idx, entry ->
                runCatching {
                    val rawBytes = appCtx.contentResolver.openInputStream(entry.uri)?.use { it.readBytes() }
                        ?: return@runCatching
                    val rawHash = sha256Hex(rawBytes)
                    val dup = hashToName[rawHash]
                    if (dup != null) {
                        existingMatches.add(dup)
                        return@runCatching
                    }
                    val bmp = decodeScaledBitmap(appCtx, entry.uri, screen) ?: return@runCatching
                    val name = "wp_${ts}_${idx}.jpg"
                    val outFile = File(dir, name)
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                    }
                    bmp.recycle()
                    if (outFile.exists() && outFile.length() > 0L) {
                        hashIndex.put(name, rawHash)
                        hashToName[rawHash] = name
                        metaIndex.put(
                            name,
                            JSONObject()
                                .put("origin", origin)
                                .put("group", entry.group.trim().ifBlank { DEFAULT_LOCAL_GROUP }),
                        )
                        added.add(name)
                    }
                }
            }
            synchronized(indexLock) {
                writeHashIndexLocked(appCtx, hashIndex)
                writeMetaIndexLocked(appCtx, metaIndex)
            }
            WallpaperImportResult(added = added, existingMatches = existingMatches)
        }

    /** Imports an already-downloaded file under a stable name so online tiles stay synced across restarts. */
    suspend fun importCachedFileWithName(
        context: Context,
        sourceFile: File,
        targetName: String,
        group: String = "",
    ): String = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val safeTarget = targetName.substringAfterLast('/').substringAfterLast('\\')
        val outFile = fileFor(appCtx, safeTarget)
        val groupLabel = group.trim().ifBlank { inferMeta(safeTarget).group }
        if (!outFile.exists() || outFile.length() == 0L) {
            val bmp = decodeFileScaledForScreen(sourceFile, getDeviceScreenBounds(appCtx))
                ?: throw IllegalStateException("Could not decode downloaded image.")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            bmp.recycle()
            if (outFile.exists() && outFile.length() > 0L) {
                val hash = runCatching { sha256Hex(sourceFile.readBytes()) }.getOrNull()
                synchronized(indexLock) {
                    if (!hash.isNullOrEmpty()) {
                        val hashIndex = readHashIndexLocked(appCtx)
                        hashIndex.put(safeTarget, hash)
                        writeHashIndexLocked(appCtx, hashIndex)
                    }
                    val metaIndex = readMetaIndexLocked(appCtx)
                    metaIndex.put(
                        safeTarget,
                        JSONObject().put("origin", ORIGIN_ONLINE).put("group", groupLabel),
                    )
                    writeMetaIndexLocked(appCtx, metaIndex)
                }
            }
        } else {
            synchronized(indexLock) {
                val metaIndex = readMetaIndexLocked(appCtx)
                if (!metaIndex.has(safeTarget)) {
                    metaIndex.put(
                        safeTarget,
                        JSONObject().put("origin", ORIGIN_ONLINE).put("group", groupLabel),
                    )
                    writeMetaIndexLocked(appCtx, metaIndex)
                }
            }
        }
        if (!outFile.exists() || outFile.length() == 0L) {
            throw IllegalStateException("Could not save downloaded image.")
        }
        safeTarget
    }

    fun deleteWallpaper(context: Context, fileName: String) {
        deleteWallpapers(context, listOf(fileName))
    }

    fun deleteWallpapers(context: Context, fileNames: Collection<String>) {
        if (fileNames.isEmpty()) return
        val appCtx = context.applicationContext
        synchronized(indexLock) {
            val hashIndex = readHashIndexLocked(appCtx)
            val metaIndex = readMetaIndexLocked(appCtx)
            var hashDirty = false
            var metaDirty = false
            for (fileName in fileNames) {
                runCatching {
                    val f = fileFor(appCtx, fileName)
                    if (f.exists()) f.delete()
                }
                if (hashIndex.has(fileName)) {
                    hashIndex.remove(fileName)
                    hashDirty = true
                }
                if (metaIndex.has(fileName)) {
                    metaIndex.remove(fileName)
                    metaDirty = true
                }
            }
            if (hashDirty) writeHashIndexLocked(appCtx, hashIndex)
            if (metaDirty) writeMetaIndexLocked(appCtx, metaIndex)
        }
        for (fileName in fileNames) {
            thumbCache.remove(fileName)
            evictFullFor(fileName)
        }
    }

    fun clearAllWallpapers(context: Context) {
        synchronized(indexLock) {
            runCatching {
                wallpaperDir(context).listFiles()?.forEach { runCatching { it.delete() } }
            }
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

    private val lumCache = java.util.concurrent.ConcurrentHashMap<String, Float>()

    /** Synchronous cache lookup so background composables never flash blank on resume/re-entry. */
    fun peekCachedWallpaperBitmap(fileName: String, blurDp: Float): ImageBitmap? {
        val blurKey = blurDp.coerceIn(0f, 30f).roundToInt()
        return fullCache.get("$fileName:$blurKey")
    }

    fun peekWallpaperLuminance(fileName: String): Float? = lumCache[fileName]

    suspend fun getWallpaperLuminance(context: Context, fileName: String): Float = withContext(Dispatchers.IO) {
        lumCache[fileName]?.let { return@withContext it }
        val file = fileFor(context, fileName)
        if (!file.exists()) return@withContext 0.25f
        val lum = runCatching {
            val tiny = decodeFileScaled(file, 16) ?: return@runCatching 0.25f
            var sum = 0.0
            val w = tiny.width
            val h = tiny.height
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val p = tiny.getPixel(x, y)
                    val r = ((p ushr 16) and 0xFF) / 255.0
                    val g = ((p ushr 8) and 0xFF) / 255.0
                    val b = (p and 0xFF) / 255.0
                    sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
                }
            }
            tiny.recycle()
            (sum / (w * h).coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
        }.getOrDefault(0.25f)
        lumCache[fileName] = lum
        lum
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
                decodeFileScaledForScreen(file, getDeviceScreenBounds(context))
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

    private fun decodeScaledBitmap(context: Context, uri: Uri, screen: ScreenBounds): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val (targetW, targetH) = computeTargetSize(info.size.width, info.size.height, screen)
                if (targetW < info.size.width || targetH < info.size.height) {
                    decoder.setTargetSize(targetW, targetH)
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val (targetW, targetH) = computeTargetSize(bounds.outWidth, bounds.outHeight, screen)
            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, max(targetW, targetH))
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null
            val (finalW, finalH) = computeTargetSize(decoded.width, decoded.height, screen)
            if (finalW >= decoded.width && finalH >= decoded.height) return decoded
            val scaled = Bitmap.createScaledBitmap(decoded, finalW, finalH, true)
            if (scaled !== decoded) decoded.recycle()
            scaled
        }
    }

    private fun decodeFileScaledForScreen(file: File, screen: ScreenBounds): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val (estW, estH) = computeTargetSize(bounds.outWidth, bounds.outHeight, screen)
        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, max(estW, estH))
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val (targetW, targetH) = computeTargetSize(decoded.width, decoded.height, screen)
        if (targetW >= decoded.width && targetH >= decoded.height) return decoded
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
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
