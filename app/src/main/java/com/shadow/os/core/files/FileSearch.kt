package com.shadow.os.core.files

import android.content.Context
import android.provider.MediaStore
import com.shadow.os.domain.model.FileEntry
import java.io.File
import java.security.MessageDigest

class FileSearch(private val context: Context) {

    fun search(query: String, limit: Int = 25): List<FileEntry> {
        val q = query.lowercase().trim()
        if (q.isBlank()) return emptyList()
        val results = mutableListOf<FileEntry>()
        results += queryMedia(MediaStore.Files.getContentUri("external"), q, limit)
        if (results.isEmpty()) {
            // Fallback: scan common accessible dirs (best-effort, scoped-storage safe)
            val roots = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)
            for (root in roots) {
                root.walkTopDown().maxDepth(4).forEach { f ->
                    if (results.size >= limit) return@forEach
                    if (f.isFile && f.name.lowercase().contains(q)) {
                        results += FileEntry(f.name, f.absolutePath, f.toURI().toString(), f.length(), f.lastModified(), mimeFromName(f.name), false)
                    }
                }
            }
        }
        return results.distinctBy { it.path + it.name }.take(limit)
    }

    private fun queryMedia(uri: android.net.Uri, q: String, limit: Int): List<FileEntry> {
        val out = mutableListOf<FileEntry>()
        val projection = arrayOf(
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.MIME_TYPE
        )
        val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?"
        val args = arrayOf("%$q%")
        try {
            context.contentResolver.query(uri, projection, selection, args, "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC")?.use { c ->
                val nameI = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val pathI = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
                val sizeI = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                val modI = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                val mimeI = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                while (c.moveToNext() && out.size < limit) {
                    val name = c.getString(nameI) ?: continue
                    val path = c.getString(pathI) ?: ""
                    val size = c.getLong(sizeI)
                    val mod = c.getLong(modI) * 1000
                    val mime = c.getString(mimeI)
                    out += FileEntry(name, path, null, size, mod, mime, false)
                }
            }
        } catch (_: Exception) {
            // Permission not granted or provider unavailable; return empty.
        }
        return out
    }

    fun listLargeFiles(minBytes: Long = 50L * 1024 * 1024, limit: Int = 30): List<FileEntry> {
        val out = mutableListOf<FileEntry>()
        val uri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.MIME_TYPE
        )
        val selection = "${MediaStore.Files.FileColumns.SIZE} >= ?"
        val args = arrayOf(minBytes.toString())
        try {
            context.contentResolver.query(uri, projection, selection, args, "${MediaStore.Files.FileColumns.SIZE} DESC")?.use { c ->
                val nameI = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val pathI = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
                val sizeI = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                val modI = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                val mimeI = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                while (c.moveToNext() && out.size < limit) {
                    out += FileEntry(c.getString(nameI) ?: continue, c.getString(pathI) ?: "", null, c.getLong(sizeI), c.getLong(modI) * 1000, c.getString(mimeI), false)
                }
            }
        } catch (_: Exception) {}
        return out
    }

    fun findDuplicates(limit: Int = 50): List<List<FileEntry>> {
        val candidates = listLargeFiles(minBytes = 1024 * 1024, limit = 200)
        val bySize = candidates.groupBy { it.sizeBytes }.filter { it.value.size > 1 }
        val dupes = mutableListOf<List<FileEntry>>()
        for ((_, group) in bySize) {
            val byHash = group.mapNotNull { entry ->
                val f = File(entry.path)
                if (!f.exists() || !f.canRead()) null else hashFile(f)?.let { it to entry }
            }.groupBy({ it.first }, { it.second }).filter { it.value.size > 1 }
            dupes.addAll(byHash.values)
            if (dupes.size >= limit) break
        }
        return dupes
    }

    fun readTextFile(path: String, maxChars: Int = 20000): String {
        val f = File(path)
        if (!f.exists()) return "File not found."
        if (!f.canRead()) return "Cannot read file (permission/storage restriction)."
        if (f.length() > 2_000_000) return "File too large to read as text in-app."
        return try { f.readText().take(maxChars) } catch (e: Exception) { "Failed to read file: ${e.message}" }
    }

    private fun hashFile(file: File): String? = try {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    } catch (_: Exception) { null }

    private fun mimeFromName(name: String): String = when {
        name.endsWith(".pdf", true) -> "application/pdf"
        name.endsWith(".txt", true) -> "text/plain"
        name.endsWith(".jpg", true) || name.endsWith(".jpeg", true) -> "image/jpeg"
        name.endsWith(".png", true) -> "image/png"
        name.endsWith(".mp4", true) -> "video/mp4"
        else -> "application/octet-stream"
    }
}
