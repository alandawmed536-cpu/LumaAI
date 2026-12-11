package com.example.server

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class LocalZipWebServer(
    private val docRoot: File,
    private val fallbackRoot: File,
    private val defaultEntryName: String
) {
    private var serverSocket: ServerSocket? = null
    private var executor: ExecutorService? = null
    private val running = AtomicBoolean(false)

    var port: Int = 0
        private set

    fun start(): Int {
        if (running.get() && port > 0) return port
        val socket = ServerSocket(0, 128, InetAddress.getByName("127.0.0.1"))
        serverSocket = socket
        port = socket.localPort
        running.set(true)

        val pool = Executors.newCachedThreadPool()
        executor = pool
        pool.execute {
            while (running.get()) {
                try {
                    val client = socket.accept()
                    pool.execute { handleClient(client) }
                } catch (_: Throwable) {
                    if (!running.get()) break
                }
            }
        }
        return port
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        runCatching { executor?.shutdownNow() }
        serverSocket = null
        executor = null
        port = 0
    }

    private fun handleClient(socket: Socket) {
        socket.use { sock ->
            sock.soTimeout = 15_000
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
            val out = BufferedOutputStream(sock.getOutputStream())

            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(' ')
            if (parts.size < 2) return
            val method = parts[0].uppercase(Locale.US)
            val rawTarget = parts[1]

            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    headers[line.substring(0, colon).trim().lowercase(Locale.US)] =
                        line.substring(colon + 1).trim()
                }
            }

            if (method == "OPTIONS") {
                writeHeaders(out, 204, "No Content", "text/plain", 0L, null)
                out.flush()
                return
            }
            if (method != "GET" && method != "HEAD") {
                writeSimpleError(out, 405, "Method Not Allowed")
                return
            }

            val pathOnly = rawTarget.substringBefore('?').substringBefore('#')
            val decoded = runCatching { URLDecoder.decode(pathOnly, "UTF-8") }.getOrDefault(pathOnly)
            val relPath = decoded.trimStart('/')

            val targetFile = resolveTargetFile(relPath)
            if (targetFile == null || !targetFile.exists() || !targetFile.isFile) {
                writeSimpleError(out, 404, "Not Found: $relPath")
                return
            }

            val mimeType = guessMimeType(targetFile.name)
            val fileLength = targetFile.length()
            val rangeHeader = headers["range"]

            if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                val spec = rangeHeader.removePrefix("bytes=").trim()
                val dash = spec.indexOf('-')
                if (dash >= 0) {
                    val startStr = spec.substring(0, dash).trim()
                    val endStr = spec.substring(dash + 1).trim()
                    val start = startStr.toLongOrNull() ?: 0L
                    val end = (endStr.toLongOrNull() ?: (fileLength - 1)).coerceAtMost(fileLength - 1)
                    if (start in 0..end) {
                        val contentLen = end - start + 1
                        writeHeaders(
                            out = out,
                            code = 206,
                            reason = "Partial Content",
                            mimeType = mimeType,
                            contentLength = contentLen,
                            contentRange = "bytes $start-$end/$fileLength"
                        )
                        if (method != "HEAD") {
                            streamFileRange(targetFile, start, contentLen, out)
                        }
                        out.flush()
                        return
                    }
                }
            }

            writeHeaders(out, 200, "OK", mimeType, fileLength, null)
            if (method != "HEAD") {
                BufferedInputStream(targetFile.inputStream(), 64 * 1024).use { fis ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val r = fis.read(buf)
                        if (r <= 0) break
                        out.write(buf, 0, r)
                    }
                }
            }
            out.flush()
        }
    }

    private fun resolveTargetFile(relPath: String): File? {
        val effective = if (relPath.isBlank()) defaultEntryName else relPath
        val candidates = listOf(
            safeResolve(docRoot, effective),
            safeResolve(fallbackRoot, effective),
            safeResolve(File(docRoot, "public"), effective),
            safeResolve(File(fallbackRoot, "public"), effective)
        )
        for (cand in candidates) {
            if (cand != null && cand.exists()) {
                if (cand.isDirectory) {
                    val idx = File(cand, "index.html")
                    if (idx.exists() && idx.isFile) return idx
                } else {
                    return cand
                }
            }
        }
        return null
    }

    private fun safeResolve(baseDir: File, relPath: String): File? {
        val clean = relPath.replace('\\', '/').trimStart('/')
        val candidate = File(baseDir, clean)
        val baseCan = runCatching { baseDir.canonicalPath }.getOrNull() ?: return null
        val candCan = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        return if (candCan == baseCan || candCan.startsWith(baseCan + File.separator)) candidate else null
    }

    private fun streamFileRange(file: File, offset: Long, length: Long, out: BufferedOutputStream) {
        RandomAccessFile(file, "r").use { raf ->
            raf.seek(offset)
            val buf = ByteArray(64 * 1024)
            var remaining = length
            while (remaining > 0) {
                val toRead = minOf(buf.size.toLong(), remaining).toInt()
                val read = raf.read(buf, 0, toRead)
                if (read <= 0) break
                out.write(buf, 0, read)
                remaining -= read
            }
        }
    }

    private fun writeHeaders(
        out: BufferedOutputStream,
        code: Int,
        reason: String,
        mimeType: String,
        contentLength: Long,
        contentRange: String?
    ) {
        val sb = StringBuilder()
        sb.append("HTTP/1.1 ").append(code).append(' ').append(reason).append("\r\n")
        sb.append("Content-Type: ").append(mimeType).append("\r\n")
        sb.append("Content-Length: ").append(contentLength).append("\r\n")
        sb.append("Accept-Ranges: bytes\r\n")
        sb.append("Access-Control-Allow-Origin: *\r\n")
        sb.append("Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n")
        sb.append("Cache-Control: no-cache\r\n")
        if (contentRange != null) {
            sb.append("Content-Range: ").append(contentRange).append("\r\n")
        }
        sb.append("Connection: close\r\n\r\n")
        out.write(sb.toString().toByteArray(Charsets.UTF_8))
    }

    private fun writeSimpleError(out: BufferedOutputStream, code: Int, message: String) {
        val body = message.toByteArray(Charsets.UTF_8)
        writeHeaders(out, code, message, "text/plain; charset=utf-8", body.size.toLong(), null)
        out.write(body)
        out.flush()
    }

    private fun guessMimeType(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        return when (ext) {
            "html", "htm" -> "text/html; charset=utf-8"
            "js", "mjs" -> "application/javascript; charset=utf-8"
            "css" -> "text/css; charset=utf-8"
            "json", "map" -> "application/json; charset=utf-8"
            "gltf" -> "model/gltf+json; charset=utf-8"
            "glb" -> "model/gltf-binary"
            "wasm" -> "application/wasm"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "svg" -> "image/svg+xml"
            "ico" -> "image/x-icon"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "ogg" -> "audio/ogg"
            "m4a" -> "audio/mp4"
            "aac" -> "audio/aac"
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            "woff" -> "font/woff"
            "woff2" -> "font/woff2"
            "ttf" -> "font/ttf"
            "otf" -> "font/otf"
            "txt", "obj", "mtl", "glsl", "vert", "frag", "wgsl", "xml" -> "text/plain; charset=utf-8"
            else -> "application/octet-stream"
        }
    }
}
