package io.github.ayankarmakar913.hyperion.saf

import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import android.webkit.MimeTypeMap
import com.topjohnwu.superuser.Shell
import io.github.ayankarmakar913.hyperion.R
import io.github.ayankarmakar913.hyperion.data.HyperionStateStore
import io.github.ayankarmakar913.hyperion.root.RootShell.shQuote
import kotlinx.coroutines.runBlocking
import java.io.FileNotFoundException
import java.util.concurrent.Executors

/**
 * Built-in root-backed SAF DocumentsProvider so mounted drives/folders
 * appear directly in Android's system file picker (no RSAF needed).
 */
class HyperionDocumentsProvider : DocumentsProvider() {

    private val ioExecutor = Executors.newCachedThreadPool()

    override fun onCreate(): Boolean = true

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val result = MatrixCursor(projection ?: DEFAULT_ROOT_PROJECTION)
        val roots = runBlocking { HyperionStateStore.getSafRoots() }
        val mounts = readProcMountsSync()

        for (rootPath in roots) {
            val isRo = isPathReadOnly(rootPath, mounts)
            val title = rootPath.substringAfterLast('/').ifBlank { "root" }
            var flags = Root.FLAG_LOCAL_ONLY or Root.FLAG_SUPPORTS_IS_CHILD
            if (!isRo) {
                flags = flags or Root.FLAG_SUPPORTS_CREATE
            }
            val row = result.newRow()
            row.add(Root.COLUMN_ROOT_ID, rootPath)
            row.add(Root.COLUMN_DOCUMENT_ID, rootPath)
            row.add(Root.COLUMN_TITLE, title)
            row.add(Root.COLUMN_SUMMARY, if (isRo) "$rootPath (RO)" else rootPath)
            row.add(Root.COLUMN_FLAGS, flags)
            row.add(Root.COLUMN_ICON, R.mipmap.ic_launcher)
            row.add(Root.COLUMN_MIME_TYPES, "*/*")
        }
        return result
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val result = MatrixCursor(projection ?: DEFAULT_DOC_PROJECTION)
        val info = statPathSync(documentId) ?: throw FileNotFoundException("Not found: $documentId")
        val isRo = isPathReadOnly(documentId, readProcMountsSync())
        addDocRow(result, info, isRo)
        return result
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val result = MatrixCursor(projection ?: DEFAULT_DOC_PROJECTION)
        val mounts = readProcMountsSync()
        val isRo = isPathReadOnly(parentDocumentId, mounts)

        val script = """
            (
            DIR=${shQuote(parentDocumentId)}
            [ -d "${'$'}DIR" ] || exit 1
            for entry in "${'$'}DIR"/* "${'$'}DIR"/.[!.]* "${'$'}DIR"/..?*; do
              [ -e "${'$'}entry" ] || continue
              name="${'$'}{entry##*/}"
              if [ -d "${'$'}entry" ]; then
                kind="d"
                size=0
              else
                kind="f"
                size=$(wc -c < "${'$'}entry" 2>/dev/null || echo 0)
              fi
              mtime=$(stat -c %Y "${'$'}entry" 2>/dev/null || echo 0)
              echo "${'$'}kind|${'$'}size|${'$'}mtime|${'$'}name"
            done
            )
        """.trimIndent()
        val res = Shell.cmd(script).exec()
        for (line in res.out) {
            val cols = line.split('|', limit = 4)
            if (cols.size != 4) continue
            val isDir = cols[0] == "d"
            val size = cols[1].trim().toLongOrNull() ?: 0L
            val mtimeMs = (cols[2].trim().toLongOrNull() ?: 0L) * 1000L
            val name = cols[3]
            val fullPath = if (parentDocumentId.endsWith("/")) "$parentDocumentId$name" else "$parentDocumentId/$name"
            addDocRow(result, DocInfo(fullPath, name, isDir, size, mtimeMs), isRo)
        }
        return result
    }

    override fun isChildDocument(parentDocumentId: String, documentId: String): Boolean {
        val p = parentDocumentId.trimEnd('/')
        val d = documentId.trimEnd('/')
        return d == p || d.startsWith("$p/")
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor {
        val isWrite = mode.contains("w") || mode.contains("t")
        if (isWrite && isPathReadOnly(documentId, readProcMountsSync())) {
            throw FileNotFoundException("Mount is read-only: $documentId")
        }
        val pipe = ParcelFileDescriptor.createPipe()
        val readEnd = pipe[0]
        val writeEnd = pipe[1]

        if (!isWrite) {
            ioExecutor.execute {
                ParcelFileDescriptor.AutoCloseOutputStream(writeEnd).use { out ->
                    runCatching {
                        Shell.cmd("cat ${shQuote(documentId)}").to(
                            object : java.util.AbstractList<String>() {
                                override val size: Int = 0
                                override fun get(index: Int): String = ""
                                override fun add(element: String): Boolean {
                                    out.write((element + "\n").toByteArray())
                                    return true
                                }
                            }
                        ).exec()
                    }
                }
            }
            return readEnd
        } else {
            ioExecutor.execute {
                ParcelFileDescriptor.AutoCloseInputStream(readEnd).use { input ->
                    runCatching {
                        val tmp = "$documentId.hyptmp"
                        Shell.cmd("cat > ${shQuote(tmp)} && mv -f ${shQuote(tmp)} ${shQuote(documentId)}")
                            .let { job ->
                                val bytes = input.readBytes()
                                val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                                Shell.cmd("printf '%s' ${shQuote(b64)} | base64 -d > ${shQuote(tmp)} && mv -f ${shQuote(tmp)} ${shQuote(documentId)}").exec()
                            }
                    }
                }
            }
            return writeEnd
        }
    }

    override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
        if (isPathReadOnly(parentDocumentId, readProcMountsSync())) {
            throw FileNotFoundException("Mount is read-only: $parentDocumentId")
        }
        val target = if (parentDocumentId.endsWith("/")) "$parentDocumentId$displayName" else "$parentDocumentId/$displayName"
        val cmd = if (mimeType == Document.MIME_TYPE_DIR) {
            "mkdir -p ${shQuote(target)}"
        } else {
            "touch ${shQuote(target)}"
        }
        val res = Shell.cmd(cmd).exec()
        if (!res.isSuccess) throw FileNotFoundException("Failed to create $target")
        return target
    }

    override fun deleteDocument(documentId: String) {
        if (isPathReadOnly(documentId, readProcMountsSync())) {
            throw FileNotFoundException("Mount is read-only: $documentId")
        }
        val res = Shell.cmd("rm -rf ${shQuote(documentId)}").exec()
        if (!res.isSuccess) throw FileNotFoundException("Failed to delete $documentId")
    }

    override fun renameDocument(documentId: String, displayName: String): String {
        if (isPathReadOnly(documentId, readProcMountsSync())) {
            throw FileNotFoundException("Mount is read-only: $documentId")
        }
        val parent = documentId.substringBeforeLast('/')
        val target = if (parent.isEmpty()) "/$displayName" else "$parent/$displayName"
        val res = Shell.cmd("mv ${shQuote(documentId)} ${shQuote(target)}").exec()
        if (!res.isSuccess) throw FileNotFoundException("Failed to rename $documentId")
        return target
    }

    private fun addDocRow(cursor: MatrixCursor, info: DocInfo, isRo: Boolean) {
        var flags = 0
        if (!isRo) {
            flags = flags or Document.FLAG_SUPPORTS_DELETE or Document.FLAG_SUPPORTS_RENAME
            flags = if (info.isDir) {
                flags or Document.FLAG_DIR_SUPPORTS_CREATE
            } else {
                flags or Document.FLAG_SUPPORTS_WRITE
            }
        }
        val mime = if (info.isDir) Document.MIME_TYPE_DIR else guessMimeType(info.name)
        val row = cursor.newRow()
        row.add(Document.COLUMN_DOCUMENT_ID, info.path)
        row.add(Document.COLUMN_DISPLAY_NAME, info.name)
        row.add(Document.COLUMN_SIZE, info.size)
        row.add(Document.COLUMN_MIME_TYPE, mime)
        row.add(Document.COLUMN_LAST_MODIFIED, info.mtimeMs)
        row.add(Document.COLUMN_FLAGS, flags)
    }

    private fun statPathSync(path: String): DocInfo? {
        val script = """
            (
            P=${shQuote(path)}
            [ -e "${'$'}P" ] || exit 1
            if [ -d "${'$'}P" ]; then kind="d"; size=0; else kind="f"; size=$(wc -c < "${'$'}P" 2>/dev/null || echo 0); fi
            mtime=$(stat -c %Y "${'$'}P" 2>/dev/null || echo 0)
            echo "${'$'}kind|${'$'}size|${'$'}mtime"
            )
        """.trimIndent()
        val res = Shell.cmd(script).exec()
        val line = res.out.firstOrNull() ?: return null
        val cols = line.split('|')
        if (cols.size != 3) return null
        val name = path.trimEnd('/').substringAfterLast('/').ifBlank { "/" }
        return DocInfo(
            path = path,
            name = name,
            isDir = cols[0] == "d",
            size = cols[1].trim().toLongOrNull() ?: 0L,
            mtimeMs = (cols[2].trim().toLongOrNull() ?: 0L) * 1000L,
        )
    }

    private fun readProcMountsSync(): List<Triple<String, String, String>> {
        val res = Shell.cmd("cat /proc/mounts 2>/dev/null").exec()
        return res.out.mapNotNull { line ->
            val p = line.trim().split(Regex("\\s+"))
            if (p.size >= 4) Triple(p[1], p[2], p[3]) else null
        }
    }

    private fun isPathReadOnly(path: String, mounts: List<Triple<String, String, String>>): Boolean {
        val match = mounts
            .filter { (target, _, _) -> path == target || path.startsWith(target.trimEnd('/') + "/") }
            .maxByOrNull { (target, _, _) -> target.length }
            ?: return false
        val (_, fsType, opts) = match
        if (fsType in READ_ONLY_FS) return true
        return opts.split(',').any { it == "ro" }
    }

    private fun guessMimeType(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        if (ext.isEmpty()) return "application/octet-stream"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    private data class DocInfo(
        val path: String,
        val name: String,
        val isDir: Boolean,
        val size: Long,
        val mtimeMs: Long,
    )

    companion object {
        const val AUTHORITY = "io.github.ayankarmakar913.hyperion.documents"

        private val READ_ONLY_FS = setOf("iso9660", "udf", "hfs", "squashfs")

        private val DEFAULT_ROOT_PROJECTION = arrayOf(
            Root.COLUMN_ROOT_ID,
            Root.COLUMN_DOCUMENT_ID,
            Root.COLUMN_TITLE,
            Root.COLUMN_SUMMARY,
            Root.COLUMN_FLAGS,
            Root.COLUMN_ICON,
            Root.COLUMN_MIME_TYPES,
        )

        private val DEFAULT_DOC_PROJECTION = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_SIZE,
            Document.COLUMN_MIME_TYPE,
            Document.COLUMN_LAST_MODIFIED,
            Document.COLUMN_FLAGS,
        )

        fun notifyRootsChanged(context: Context) {
            runCatching {
                context.contentResolver.notifyChange(
                    DocumentsContract.buildRootsUri(AUTHORITY),
                    null,
                )
            }
        }
    }
}
