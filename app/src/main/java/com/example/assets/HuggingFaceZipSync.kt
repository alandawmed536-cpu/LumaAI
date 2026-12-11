package com.example.assets

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.zip.ZipInputStream

data class ZipSyncResult(
    val rootDir: File,
    val docRootDir: File,
    val entryFileName: String?,
    val extractedCount: Int,
    val statusMessage: String,
    val fromCache: Boolean
)

object HuggingFaceZipSync {
    private const val HF_REPO_ID = "aland1/Luma8"
    private val REPO_ENDPOINTS = listOf(
        RepoEndpoint(
            treeApi = "https://huggingface.co/api/datasets/$HF_REPO_ID/tree/main",
            resolveBase = "https://huggingface.co/datasets/$HF_REPO_ID/resolve/main/"
        ),
        RepoEndpoint(
            treeApi = "https://huggingface.co/api/models/$HF_REPO_ID/tree/main",
            resolveBase = "https://huggingface.co/models/$HF_REPO_ID/resolve/main/"
        ),
        RepoEndpoint(
            treeApi = "https://huggingface.co/api/spaces/$HF_REPO_ID/tree/main",
            resolveBase = "https://huggingface.co/spaces/$HF_REPO_ID/resolve/main/"
        )
    )

    private data class RepoEndpoint(val treeApi: String, val resolveBase: String)
    private data class RemoteFile(val path: String, val size: Long, val oid: String)

    fun getGameDir(context: Context): File {
        return File(context.filesDir, "hf_game").apply { mkdirs() }
    }

    fun syncAndUnpack(
        context: Context,
        forceRedownload: Boolean = false,
        onProgress: (fraction: Float, stage: String, detail: String) -> Unit
    ): ZipSyncResult {
        val gameDir = getGameDir(context)
        val markerFile = File(gameDir, ".sync_manifest.json")

        onProgress(0.04f, "Connecting to Hugging Face...", "Checking $HF_REPO_ID")

        var activeEndpoint: RepoEndpoint? = null
        var remoteEntries: List<RemoteFile> = emptyList()
        for (ep in REPO_ENDPOINTS) {
            val entries = fetchRepoTree(ep.treeApi, ep.treeApi)
            if (entries.isNotEmpty()) {
                activeEndpoint = ep
                remoteEntries = entries
                break
            }
        }

        // If offline or unreachable, use previously unpacked game on disk if available
        if (activeEndpoint == null || remoteEntries.isEmpty()) {
            val cachedEntry = findEntryHtml(gameDir)
            if (cachedEntry != null) {
                val count = countFiles(gameDir)
                val docRoot = cachedEntry.parentFile ?: gameDir
                onProgress(1f, "Launching offline cache...", "${cachedEntry.name} ($count files)")
                return ZipSyncResult(
                    rootDir = gameDir,
                    docRootDir = docRoot,
                    entryFileName = cachedEntry.name,
                    extractedCount = count,
                    statusMessage = "Loaded cached ZIP ($count files)",
                    fromCache = true
                )
            }
            error("Unable to reach Hugging Face dataset $HF_REPO_ID or repository has no files yet.")
        }

        val zipEntries = remoteEntries.filter { it.path.lowercase(Locale.US).endsWith(".zip") }
        val signature = "zip_v3|" + remoteEntries.joinToString("|") { "${it.path}:${it.size}:${it.oid}" }

        if (!forceRedownload && markerFile.exists()) {
            val prevSig = runCatching { JSONObject(markerFile.readText()).optString("signature") }.getOrNull()
            val cachedEntry = findEntryHtml(gameDir)
            if (prevSig == signature && cachedEntry != null) {
                val count = countFiles(gameDir)
                val docRoot = cachedEntry.parentFile ?: gameDir
                onProgress(1f, "Game unpacked & verified!", "$count files ready")
                return ZipSyncResult(
                    rootDir = gameDir,
                    docRootDir = docRoot,
                    entryFileName = cachedEntry.name,
                    extractedCount = count,
                    statusMessage = "Verified unpacked ZIP ($count files)",
                    fromCache = true
                )
            }
        }

        // Wipe old extracted folder cleanly before unpacking the fresh ZIP
        gameDir.listFiles()?.forEach { child ->
            if (child.name != markerFile.name) {
                child.deleteRecursively()
            }
        }

        var totalExtracted = 0

        if (zipEntries.isNotEmpty()) {
            zipEntries.forEachIndexed { zIdx, entry ->
                val url = activeEndpoint.resolveBase + encodeUrlPath(entry.path)
                val tempZip = File(context.cacheDir, "luma8_pkg_$zIdx.zip")
                try {
                    downloadFileWithRedirects(url, tempZip, entry.size) { dlFrac, mbRead, mbTotal ->
                        val overall = 0.08f + dlFrac * 0.57f
                        val detail = if (mbTotal > 0f) {
                            "${entry.path} · ${String.format(Locale.US, "%.1f", mbRead)} / ${String.format(Locale.US, "%.1f", mbTotal)} MB (${(dlFrac * 100).toInt()}%)"
                        } else {
                            "${entry.path} · ${String.format(Locale.US, "%.1f", mbRead)} MB"
                        }
                        onProgress(overall, "Downloading ZIP package...", detail)
                    }

                    onProgress(0.66f, "Unpacking ZIP archive...", entry.path)
                    totalExtracted += extractZipSafely(tempZip, gameDir) { count, fileName ->
                        val extFrac = 0.66f + ((count.coerceAtMost(300) / 300f) * 0.28f)
                        onProgress(extFrac.coerceAtMost(0.95f), "Unpacking files ($count)...", fileName)
                    }
                } finally {
                    if (tempZip.exists()) tempZip.delete()
                }
            }

            // Unpack any nested .zip inside the extracted archive
            val nestedZips = gameDir.walkTopDown()
                .filter { it.isFile && it.extension.equals("zip", ignoreCase = true) }
                .toList()
            nestedZips.forEach { nested ->
                val targetDir = nested.parentFile ?: gameDir
                onProgress(0.95f, "Unpacking nested archive...", nested.name)
                runCatching {
                    totalExtracted += extractZipSafely(nested, targetDir) { _, _ -> }
                }
                nested.delete()
            }
        } else {
            // Repository contains loose files instead of a .zip
            val filesOnly = remoteEntries.filter {
                val low = it.path.lowercase(Locale.US)
                !low.endsWith(".md") && !low.startsWith(".")
            }
            filesOnly.forEachIndexed { idx, entry ->
                val url = activeEndpoint.resolveBase + encodeUrlPath(entry.path)
                val outFile = safeChildFile(gameDir, entry.path)
                outFile.parentFile?.mkdirs()
                val frac = 0.08f + ((idx + 1).toFloat() / filesOnly.size.coerceAtLeast(1)) * 0.86f
                onProgress(frac, "Downloading game files (${idx + 1}/${filesOnly.size})...", entry.path)
                downloadFileWithRedirects(url, outFile, entry.size) { _, _, _ -> }
                totalExtracted++
            }
        }

        val entryHtml = findEntryHtml(gameDir)
        val docRoot = entryHtml?.parentFile ?: gameDir
        val finalCount = countFiles(gameDir)

        runCatching {
            markerFile.writeText(
                JSONObject().apply {
                    put("signature", signature)
                    put("entryFile", entryHtml?.absolutePath ?: "")
                    put("fileCount", finalCount)
                }.toString()
            )
        }

        onProgress(1f, "Starting game...", entryHtml?.name ?: "$finalCount files unpacked")
        return ZipSyncResult(
            rootDir = gameDir,
            docRootDir = docRoot,
            entryFileName = entryHtml?.name,
            extractedCount = finalCount,
            statusMessage = "Unpacked $finalCount files",
            fromCache = false
        )
    }

    private fun findEntryHtml(rootDir: File): File? {
        if (!rootDir.exists()) return null

        val commonCandidates = listOf(
            File(rootDir, "index.html"),
            File(rootDir, "dist/index.html"),
            File(rootDir, "build/index.html"),
            File(rootDir, "public/index.html"),
            File(rootDir, "www/index.html")
        )
        commonCandidates.firstOrNull { it.exists() && it.isFile }?.let { return it }

        val allHtml = rootDir.walkTopDown()
            .filter { it.isFile && (it.extension.equals("html", ignoreCase = true) || it.extension.equals("htm", ignoreCase = true)) }
            .sortedWith(
                compareBy<File>(
                    { !it.name.equals("index.html", ignoreCase = true) },
                    { it.relativeTo(rootDir).path.count { ch -> ch == '/' || ch == '\\' } },
                    { it.name.length }
                )
            )
            .toList()
        return allHtml.firstOrNull()
    }

    private fun countFiles(dir: File): Int {
        return dir.walkTopDown().count { it.isFile && !it.name.startsWith(".") }
    }

    private fun fetchRepoTree(baseTreeApi: String, apiUrl: String, depth: Int = 0): List<RemoteFile> {
        if (depth > 5) return emptyList()
        val out = mutableListOf<RemoteFile>()
        runCatching {
            val conn = openRedirectedConnection(apiUrl) ?: return out
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return out
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val type = obj.optString("type")
                val path = obj.optString("path")
                when (type) {
                    "file" -> out.add(RemoteFile(path, obj.optLong("size", 0L), obj.optString("oid", "")))
                    "directory" -> if (depth < 5) {
                        out.addAll(fetchRepoTree(baseTreeApi, "$baseTreeApi/${encodeUrlPath(path)}", depth + 1))
                    }
                }
            }
        }
        return out
    }

    private fun downloadFileWithRedirects(
        urlStr: String,
        destFile: File,
        expectedSize: Long,
        onProgress: (fraction: Float, mbRead: Float, mbTotal: Float) -> Unit
    ) {
        val conn = openRedirectedConnection(urlStr) ?: error("Unable to open connection to $urlStr")
        try {
            if (conn.responseCode !in 200..299) {
                error("HTTP ${conn.responseCode} while downloading ZIP")
            }
            val totalBytes = if (conn.contentLengthLong > 0L) conn.contentLengthLong else expectedSize
            val mbTotal = if (totalBytes > 0L) totalBytes / (1024f * 1024f) else 0f
            val buf = ByteArray(64 * 1024)
            var downloaded = 0L
            var lastUiMs = 0L
            BufferedInputStream(conn.inputStream).use { input ->
                FileOutputStream(destFile).use { output ->
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastUiMs >= 100L) {
                            lastUiMs = now
                            val frac = if (totalBytes > 0L) (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f) else 0.4f
                            onProgress(frac, downloaded / (1024f * 1024f), mbTotal)
                        }
                    }
                }
            }
            onProgress(1f, downloaded / (1024f * 1024f), mbTotal)
        } finally {
            conn.disconnect()
        }
    }

    private fun openRedirectedConnection(startUrl: String): HttpURLConnection? {
        var currentUrl = startUrl
        repeat(8) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 90_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Luma8Android/2.0")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == 307 || code == 308 || code == 303
            ) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) return null
                currentUrl = URL(URL(currentUrl), loc).toString()
            } else {
                return conn
            }
        }
        return null
    }

    private fun extractZipSafely(
        zipFile: File,
        destDir: File,
        onEntry: (count: Int, fileName: String) -> Unit
    ): Int {
        val buf = ByteArray(64 * 1024)
        var count = 0
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val cleanName = entry.name.replace('\\', '/').trimStart('/')
                if (cleanName.isBlank() || cleanName == "." || cleanName.contains("__MACOSX") ||
                    cleanName.split('/').any { it.startsWith(".") }
                ) {
                    zis.closeEntry()
                    continue
                }
                val outFile = safeChildFile(destDir, cleanName)
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        while (true) {
                            val r = zis.read(buf)
                            if (r <= 0) break
                            fos.write(buf, 0, r)
                        }
                    }
                    count++
                    if (count <= 20 || count % 5 == 0) {
                        onEntry(count, outFile.name)
                    }
                }
                zis.closeEntry()
            }
        }
        return count
    }

    private fun safeChildFile(rootDir: File, relativePath: String): File {
        val candidate = File(rootDir, relativePath)
        val rootCanonical = rootDir.canonicalPath + File.separator
        if (!candidate.canonicalPath.startsWith(rootCanonical)) {
            throw SecurityException("Blocked unsafe ZIP path: $relativePath")
        }
        return candidate
    }

    private fun encodeUrlPath(path: String): String {
        return path.split("/").joinToString("/") { seg ->
            URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
        }
    }
}
