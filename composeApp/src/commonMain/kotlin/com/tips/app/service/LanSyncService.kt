package com.tips.app.service

import com.tips.app.model.LanServerInfo
import com.tips.app.model.SyncActionType
import com.tips.app.model.SyncDirection
import com.tips.app.model.SyncExecutionReport
import com.tips.app.model.SyncFileEntry
import com.tips.app.model.SyncPlanItem
import com.tips.app.model.SyncProgress
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.concurrent.thread

/**
 * Zero-dependency peer-to-peer Wi-Fi LAN HTTP two-way incremental merge sync.
 * Streams files with constant memory, verifies unchanged content via SHA-256,
 * uses atomic temp-file replacement, and transfers multiple files in parallel.
 */
data class LanPairEndpoint(
    val host: String,
    val port: Int,
    val pin: String,
)

class LanSyncService {
    companion object {
        const val MAX_FILE_BYTES: Long = 200L * 1024 * 1024
        private const val IO_BUFFER_SIZE = 32 * 1024
        private const val MAX_CONCURRENT_TRANSFERS = 4

        fun formatPairCode(host: String, port: Int, pin: String): String =
            "${host.trim()}:$port#${pin.trim()}"

        fun parsePairCode(raw: String): LanPairEndpoint? {
            var cleaned = raw.trim()
            if (cleaned.isEmpty()) return null
            cleaned = cleaned.removePrefix("http://").removePrefix("https://").trim()
            cleaned = cleaned.trimEnd('/')

            // Accept "host:port#pin", "host#pin", or "host:port pin"
            val hashIdx = cleaned.indexOf('#')
            val hostPortPart: String
            val pinPart: String
            if (hashIdx >= 0) {
                hostPortPart = cleaned.substring(0, hashIdx).trim()
                pinPart = cleaned.substring(hashIdx + 1).trim()
            } else {
                val spaceParts = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (spaceParts.size != 2) return null
                hostPortPart = spaceParts[0]
                pinPart = spaceParts[1]
            }
            if (pinPart.length < 4) return null

            val colonIdx = hostPortPart.lastIndexOf(':')
            val host: String
            val port: Int
            if (colonIdx > 0) {
                host = hostPortPart.substring(0, colonIdx).trim()
                port = hostPortPart.substring(colonIdx + 1).trim().toIntOrNull() ?: return null
            } else {
                host = hostPortPart
                port = 8765
            }
            if (host.isEmpty() || port !in 1..65535) return null
            return LanPairEndpoint(host = host, port = port, pin = pinPart)
        }
    }

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    var serverInfo: LanServerInfo? = null
        private set

    @Volatile
    private var servedVaultPath: String? = null

    val isServerRunning: Boolean get() = serverSocket != null && !(serverSocket?.isClosed ?: true)

    fun startServer(
        vaultPath: String,
        port: Int = 8765,
        bindAddress: InetAddress? = null,
        customPin: String? = null,
    ): LanServerInfo {
        stopServer()

        val pin = customPin ?: (1000 + SecureRandom().nextInt(9000)).toString()
        val socket = ServerSocket(port, 32, bindAddress)
        serverSocket = socket
        servedVaultPath = vaultPath

        val ips = discoverLocalIpv4Addresses().ifEmpty { listOf("127.0.0.1") }
        val info = LanServerInfo(ips = ips, port = socket.localPort, pin = pin)
        serverInfo = info

        thread(isDaemon = true, name = "TipsLanSyncServer") {
            while (!socket.isClosed) {
                try {
                    val client = socket.accept()
                    thread(isDaemon = true) { handleClient(client) }
                } catch (_: Exception) {
                    if (socket.isClosed) break
                }
            }
        }

        return info
    }

    fun stopServer() {
        val sock = serverSocket
        serverSocket = null
        serverInfo = null
        servedVaultPath = null
        try {
            sock?.close()
        } catch (_: Exception) {
            // Ignore close error.
        }
    }

    private fun handleClient(socket: Socket) {
        socket.use { sock ->
            try {
                sock.soTimeout = 60_000
                val input = BufferedInputStream(sock.getInputStream(), IO_BUFFER_SIZE)
                val output = BufferedOutputStream(sock.getOutputStream(), IO_BUFFER_SIZE)

                val requestLine = readAsciiLine(input) ?: return
                val parts = requestLine.split(' ')
                if (parts.size < 2) {
                    writeResponse(output, 400, "Bad Request", "text/plain", "Bad Request".toByteArray())
                    return
                }
                val method = parts[0].uppercase()
                val rawTarget = parts[1]

                val headers = linkedMapOf<String, String>()
                while (true) {
                    val line = readAsciiLine(input) ?: break
                    if (line.isEmpty()) break
                    val colon = line.indexOf(':')
                    if (colon > 0) {
                        headers[line.substring(0, colon).trim().lowercase()] =
                            line.substring(colon + 1).trim()
                    }
                }

                val info = serverInfo
                val vaultPath = servedVaultPath
                if (info == null || vaultPath == null) {
                    writeResponse(output, 503, "Service Unavailable", "text/plain", ByteArray(0))
                    return
                }

                if (headers["x-tips-pin"] != info.pin) {
                    writeResponse(output, 401, "Unauthorized", "text/plain", "Invalid PIN".toByteArray())
                    return
                }

                val path = rawTarget.substringBefore('?')
                val query = if ('?' in rawTarget) rawTarget.substringAfter('?') else ""

                if (method == "GET" && path == "/manifest") {
                    val entries = SyncMergeEngine.scanLocalVault(vaultPath, includeHash = true)
                    val json = serializeManifest(entries)
                    writeResponse(output, 200, "OK", "application/json; charset=utf-8", json.toByteArray(Charsets.UTF_8))
                    return
                }

                if (path == "/file") {
                    val relPath = parseQueryParam(query, "path").orEmpty()
                    if (!SyncMergeEngine.isSafeRelativePath(relPath)) {
                        writeResponse(output, 400, "Bad Request", "text/plain", "Invalid path".toByteArray())
                        return
                    }
                    val target = File(vaultPath, relPath)

                    if (method == "GET") {
                        if (!target.exists() || !target.isFile) {
                            writeResponse(output, 404, "Not Found", "text/plain", ByteArray(0))
                            return
                        }
                        val length = target.length()
                        val mtime = target.lastModified()
                        writeStreamingResponseHeaders(
                            output,
                            200,
                            "OK",
                            "application/octet-stream",
                            length,
                            extraHeaders = mapOf("X-Tips-Mtime" to mtime.toString()),
                        )
                        target.inputStream().buffered(IO_BUFFER_SIZE).use { fileIn ->
                            copyStream(fileIn, output)
                        }
                        output.flush()
                        return
                    }

                    if (method == "PUT") {
                        val contentLength = headers["content-length"]?.toLongOrNull()
                        if (contentLength == null || contentLength < 0L) {
                            writeResponse(output, 400, "Bad Request", "text/plain", "Invalid Content-Length".toByteArray())
                            return
                        }
                        if (contentLength > MAX_FILE_BYTES) {
                            writeResponse(output, 413, "Payload Too Large", "text/plain", "File too large".toByteArray())
                            return
                        }
                        val rawBatch = headers["x-tips-batch"]
                        val batchStamp = if (SyncMergeEngine.isValidBackupStamp(rawBatch)) {
                            rawBatch!!
                        } else {
                            SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                        }
                        target.parentFile?.mkdirs()
                        val tempFile = File(
                            target.parentFile,
                            ".tips_tmp_${Thread.currentThread().id}_${System.nanoTime()}",
                        )
                        try {
                            val written = tempFile.outputStream().buffered(IO_BUFFER_SIZE).use { fileOut ->
                                copyExactBytes(input, fileOut, contentLength)
                            }
                            if (written != contentLength) {
                                writeResponse(output, 400, "Bad Request", "text/plain", "Incomplete body".toByteArray())
                                return
                            }
                            if (target.exists()) {
                                SyncMergeEngine.backupLocalFile(vaultPath, relPath, batchStamp)
                            }
                            headers["x-tips-mtime"]?.toLongOrNull()?.let { tempFile.setLastModified(it) }
                            if (!SyncMergeEngine.replaceFileAtomically(tempFile, target)) {
                                writeResponse(output, 500, "Internal Server Error", "text/plain", "Replace failed".toByteArray())
                                return
                            }
                            writeResponse(output, 200, "OK", "text/plain", "OK".toByteArray())
                        } finally {
                            if (tempFile.exists()) tempFile.delete()
                        }
                        return
                    }
                }

                writeResponse(output, 404, "Not Found", "text/plain", ByteArray(0))
            } catch (e: Exception) {
                try {
                    val out = BufferedOutputStream(sock.getOutputStream())
                    writeResponse(out, 500, "Internal Server Error", "text/plain", (e.message ?: "error").toByteArray())
                } catch (_: Exception) {
                    // Ignore write error on broken socket.
                }
            }
        }
    }

    fun previewLanSync(
        localVault: String,
        host: String,
        port: Int,
        pin: String,
        scopeSubdir: String = "",
        direction: SyncDirection = SyncDirection.TWO_WAY,
    ): List<SyncPlanItem> {
        val local = SyncMergeEngine.scanLocalVault(localVault, includeHash = true, scopeSubdir = scopeSubdir)
        val remote = fetchManifest(host, port, pin)
            .filter { SyncMergeEngine.matchesScope(it.relativePath, scopeSubdir) }
        return SyncMergeEngine.computeMergePlan(local, remote, direction = direction)
    }

    fun executeLanSync(
        localVault: String,
        host: String,
        port: Int,
        pin: String,
        plan: List<SyncPlanItem>,
        backupBeforeOverwrite: Boolean = true,
        onProgress: ((SyncProgress) -> Unit)? = null,
    ): SyncExecutionReport {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val skipped = plan.count { it.action == SyncActionType.IDENTICAL }
        val actionable = plan.filter { it.action != SyncActionType.IDENTICAL }
        val totalFiles = actionable.size
        val totalBytes = actionable.sumOf { it.transferBytes }

        if (actionable.isEmpty()) {
            onProgress?.invoke(SyncProgress(0, 0, 0L, 0L, ""))
            return SyncExecutionReport(0, 0, skipped, emptyList())
        }

        val pushed = AtomicInteger(0)
        val pulled = AtomicInteger(0)
        val completedFiles = AtomicInteger(0)
        val completedBytes = AtomicLong(0L)
        val errors = Collections.synchronizedList(mutableListOf<String>())

        onProgress?.invoke(SyncProgress(0, totalFiles, 0L, totalBytes, actionable.first().relativePath))

        val poolSize = minOf(MAX_CONCURRENT_TRANSFERS, maxOf(1, actionable.size))
        val executor = Executors.newFixedThreadPool(poolSize)
        try {
            val futures = actionable.map { item ->
                executor.submit {
                    val encodedPath = URLEncoder.encode(item.relativePath, "UTF-8")
                    val url = URL("http://${host.trim()}:$port/file?path=$encodedPath")
                    val localFile = File(localVault, item.relativePath)

                    try {
                        if (item.isPush) {
                            val fileLen = localFile.length()
                            val conn = (url.openConnection() as HttpURLConnection).apply {
                                requestMethod = "PUT"
                                connectTimeout = 10_000
                                readTimeout = 60_000
                                doOutput = true
                                setRequestProperty("X-Tips-Pin", pin.trim())
                                setRequestProperty("X-Tips-Batch", stamp)
                                setRequestProperty("X-Tips-Mtime", (item.local?.modifiedAtMs ?: localFile.lastModified()).toString())
                                setFixedLengthStreamingMode(fileLen)
                            }
                            try {
                                localFile.inputStream().buffered(IO_BUFFER_SIZE).use { fileIn ->
                                    conn.outputStream.buffered(IO_BUFFER_SIZE).use { out ->
                                        copyStream(fileIn, out)
                                        out.flush()
                                    }
                                }
                                val code = conn.responseCode
                                if (code != 200) {
                                    errors.add("推送失败 ${item.relativePath}: HTTP $code")
                                } else {
                                    pushed.incrementAndGet()
                                }
                            } finally {
                                conn.disconnect()
                            }
                        } else if (item.isPull) {
                            val conn = (url.openConnection() as HttpURLConnection).apply {
                                requestMethod = "GET"
                                connectTimeout = 10_000
                                readTimeout = 60_000
                                setRequestProperty("X-Tips-Pin", pin.trim())
                            }
                            try {
                                val code = conn.responseCode
                                if (code != 200) {
                                    errors.add("拉取失败 ${item.relativePath}: HTTP $code")
                                } else {
                                    val mtime = conn.getHeaderField("X-Tips-Mtime")?.toLongOrNull()
                                        ?: item.remote?.modifiedAtMs
                                    localFile.parentFile?.mkdirs()
                                    val tempFile = File(
                                        localFile.parentFile,
                                        ".tips_tmp_${Thread.currentThread().id}_${System.nanoTime()}",
                                    )
                                    try {
                                        conn.inputStream.buffered(IO_BUFFER_SIZE).use { netIn ->
                                            tempFile.outputStream().buffered(IO_BUFFER_SIZE).use { fileOut ->
                                                copyStream(netIn, fileOut)
                                            }
                                        }
                                        if (backupBeforeOverwrite &&
                                            item.action == SyncActionType.OVERWRITE_LOCAL_WITH_NEWER_REMOTE
                                        ) {
                                            SyncMergeEngine.backupLocalFile(localVault, item.relativePath, stamp)
                                        }
                                        mtime?.let { tempFile.setLastModified(it) }
                                        if (!SyncMergeEngine.replaceFileAtomically(tempFile, localFile)) {
                                            errors.add("拉取失败 ${item.relativePath}: 写入目标文件失败")
                                        } else {
                                            pulled.incrementAndGet()
                                        }
                                    } finally {
                                        if (tempFile.exists()) tempFile.delete()
                                    }
                                }
                            } finally {
                                conn.disconnect()
                            }
                        }
                    } catch (e: Exception) {
                        errors.add("${item.relativePath}: ${e.message}")
                    } finally {
                        val done = completedFiles.incrementAndGet()
                        val bytesDone = completedBytes.addAndGet(item.transferBytes)
                        onProgress?.invoke(SyncProgress(done, totalFiles, bytesDone, totalBytes, item.relativePath))
                    }
                }
            }
            futures.forEach { it.get() }
        } finally {
            executor.shutdown()
            executor.awaitTermination(5, TimeUnit.SECONDS)
        }

        return SyncExecutionReport(pushed.get(), pulled.get(), skipped, errors.toList())
    }

    private fun fetchManifest(host: String, port: Int, pin: String): List<SyncFileEntry> {
        val url = URL("http://${host.trim()}:$port/manifest")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 30_000
            setRequestProperty("X-Tips-Pin", pin.trim())
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
        conn.disconnect()

        if (code == 401) throw IllegalStateException("PIN 校验失败，请检查输入的 4 位连接码。")
        if (code != 200) throw IllegalStateException("连接对方失败：HTTP $code $body")
        return parseManifest(body)
    }

    private fun serializeManifest(entries: List<SyncFileEntry>): String {
        val sb = StringBuilder("[")
        entries.forEachIndexed { idx, e ->
            if (idx > 0) sb.append(',')
            sb.append("{\"relativePath\":\"")
                .append(escapeJson(e.relativePath))
                .append("\",\"modifiedAtMs\":")
                .append(e.modifiedAtMs)
                .append(",\"size\":")
                .append(e.size)
            if (!e.sha256.isNullOrEmpty()) {
                sb.append(",\"sha256\":\"")
                    .append(escapeJson(e.sha256))
                    .append('"')
            }
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    private fun parseManifest(json: String): List<SyncFileEntry> {
        val objRegex = Regex("\\{([^{}]*)}")
        val pathRegex = Regex("\"relativePath\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"")
        val mtimeRegex = Regex("\"modifiedAtMs\"\\s*:\\s*(-?\\d+)")
        val sizeRegex = Regex("\"size\"\\s*:\\s*(\\d+)")
        val shaRegex = Regex("\"sha256\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"")

        return objRegex.findAll(json).mapNotNull { objMatch ->
            val obj = objMatch.groupValues[1]
            val rel = pathRegex.find(obj)?.groupValues?.get(1)?.let { unescapeJson(it) } ?: return@mapNotNull null
            val mtime = mtimeRegex.find(obj)?.groupValues?.get(1)?.toLongOrNull() ?: return@mapNotNull null
            val size = sizeRegex.find(obj)?.groupValues?.get(1)?.toLongOrNull() ?: return@mapNotNull null
            val sha = shaRegex.find(obj)?.groupValues?.get(1)?.let { unescapeJson(it) }?.ifEmpty { null }
            SyncFileEntry(
                relativePath = rel,
                modifiedAtMs = mtime,
                size = size,
                sha256 = sha,
            )
        }.toList()
    }

    private fun escapeJson(s: String): String = buildString {
        for (ch in s) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private fun unescapeJson(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> append('\\')
                    '"' -> append('"')
                    'n' -> append('\n')
                    'r' -> append('\r')
                    't' -> append('\t')
                    else -> append(s[i + 1])
                }
                i += 2
            } else {
                append(ch)
                i++
            }
        }
    }

    private fun readAsciiLine(input: BufferedInputStream): String? {
        val out = ByteArrayOutputStream()
        var b = input.read()
        if (b == -1) return null
        while (b != -1) {
            if (b == '\n'.code) break
            if (b != '\r'.code) out.write(b)
            b = input.read()
        }
        return out.toString("ISO-8859-1")
    }

    private fun copyStream(input: java.io.InputStream, output: OutputStream) {
        val buffer = ByteArray(IO_BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            output.write(buffer, 0, read)
        }
    }

    private fun copyExactBytes(input: BufferedInputStream, output: OutputStream, length: Long): Long {
        val buffer = ByteArray(IO_BUFFER_SIZE)
        var remaining = length
        var total = 0L
        while (remaining > 0L) {
            val toRead = minOf(buffer.size.toLong(), remaining).toInt()
            val read = input.read(buffer, 0, toRead)
            if (read <= 0) break
            output.write(buffer, 0, read)
            remaining -= read
            total += read
        }
        return total
    }

    private fun writeStreamingResponseHeaders(
        out: BufferedOutputStream,
        status: Int,
        reason: String,
        contentType: String,
        contentLength: Long,
        extraHeaders: Map<String, String> = emptyMap(),
    ) {
        val header = buildString {
            append("HTTP/1.1 $status $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: $contentLength\r\n")
            append("Connection: close\r\n")
            extraHeaders.forEach { (k, v) -> append("$k: $v\r\n") }
            append("\r\n")
        }
        out.write(header.toByteArray(Charsets.ISO_8859_1))
    }

    private fun writeResponse(
        out: BufferedOutputStream,
        status: Int,
        reason: String,
        contentType: String,
        body: ByteArray,
        extraHeaders: Map<String, String> = emptyMap(),
    ) {
        writeStreamingResponseHeaders(out, status, reason, contentType, body.size.toLong(), extraHeaders)
        if (body.isNotEmpty()) out.write(body)
        out.flush()
    }

    private fun parseQueryParam(query: String, key: String): String? {
        if (query.isEmpty()) return null
        for (pair in query.split('&')) {
            val idx = pair.indexOf('=')
            if (idx > 0 && pair.substring(0, idx) == key) {
                return URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
            }
        }
        return null
    }

    private fun discoverLocalIpv4Addresses(): List<String> {
        return try {
            val result = mutableListOf<String>()
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            while (ifaces.hasMoreElements()) {
                val iface = ifaces.nextElement()
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                        addr.hostAddress?.let { result.add(it) }
                    }
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }
}
