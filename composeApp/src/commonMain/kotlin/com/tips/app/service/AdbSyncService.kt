package com.tips.app.service

import com.tips.app.model.AdbDevice
import com.tips.app.model.SyncActionType
import com.tips.app.model.SyncDirection
import com.tips.app.model.SyncExecutionReport
import com.tips.app.model.SyncFileEntry
import com.tips.app.model.SyncPlanItem
import com.tips.app.model.SyncProgress
import com.tips.app.platform.PlatformBridge
import java.io.File
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

/** macOS ↔ Android USB two-way incremental merge sync via local `adb` CLI. */
class AdbSyncService {
    companion object {
        private const val HASH_BATCH_SIZE = 30
        private const val MKDIR_BATCH_SIZE = 40
        private const val MAX_CONCURRENT_TRANSFERS = 3
        private const val MTIME_TOLERANCE_MS = 2000L
    }

    private var cachedAdb: String? = null

    fun resolveAdbExecutable(): String? {
        if (PlatformBridge.isAndroid) return null
        cachedAdb?.let { return it }

        val home = System.getenv("HOME").orEmpty()
        val androidHome = System.getenv("ANDROID_HOME").orEmpty()
        val candidates = buildList {
            add("adb")
            if (androidHome.isNotEmpty()) add("$androidHome/platform-tools/adb")
            if (home.isNotEmpty()) add("$home/Library/Android/sdk/platform-tools/adb")
            add("/opt/homebrew/bin/adb")
            add("/usr/local/bin/adb")
        }

        for (candidate in candidates) {
            if (candidate != "adb" && !File(candidate).exists()) continue
            try {
                val proc = ProcessBuilder(candidate, "version").start()
                if (proc.waitFor() == 0) {
                    cachedAdb = candidate
                    return candidate
                }
            } catch (_: Exception) {
                continue
            }
        }
        return null
    }

    fun listDevices(): List<AdbDevice> {
        val adb = resolveAdbExecutable() ?: return emptyList()
        val proc = ProcessBuilder(adb, "devices", "-l").start()
        val out = proc.inputStream.bufferedReader().readText()
        if (proc.waitFor() != 0) return emptyList()

        return out.lines()
            .drop(1)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split(Regex("\\s+"))
                if (parts.size < 2 || parts[1] != "device") return@mapNotNull null
                val model = parts.drop(2)
                    .firstOrNull { it.startsWith("model:") }
                    ?.removePrefix("model:")
                    ?.replace('_', ' ')
                    .orEmpty()
                AdbDevice(serial = parts[0], model = model, state = parts[1])
            }
    }

    fun scanRemoteFiles(serial: String, remoteDir: String): List<SyncFileEntry> {
        val adb = resolveAdbExecutable()
            ?: throw IllegalStateException("未找到 adb 命令，请确认已安装 Android platform-tools。")

        val root = normalizeRemoteDir(remoteDir)
        val quoted = shellQuote(root)
        ProcessBuilder(adb, "-s", serial, "shell", "mkdir -p $quoted").start().waitFor()

        val cmd = "find -L $quoted -type f ! -path '*/.*' -exec stat -c '%Y|%s|%n' {} +"
        val proc = ProcessBuilder(adb, "-s", serial, "shell", cmd)
            .redirectErrorStream(true)
            .start()
        val output = proc.inputStream.bufferedReader().readText().trim()
        if (proc.waitFor() != 0 && output.isNotEmpty() && !output.contains('|')) {
            throw IllegalStateException("扫描手机目录失败：$output")
        }
        if (output.isEmpty()) return emptyList()

        val prefix = if (root.endsWith('/')) root else "$root/"
        return output.lines().mapNotNull { raw ->
            val line = raw.trim()
            val first = line.indexOf('|')
            if (first <= 0) return@mapNotNull null
            val second = line.indexOf('|', first + 1)
            if (second <= first + 1) return@mapNotNull null

            val mtimeSec = line.substring(0, first).toLongOrNull() ?: return@mapNotNull null
            val size = line.substring(first + 1, second).toLongOrNull() ?: return@mapNotNull null
            val fullPath = line.substring(second + 1).trim().replace(Regex("/+"), "/")
            if (!fullPath.startsWith(prefix)) return@mapNotNull null
            val rel = fullPath.removePrefix(prefix)
            if (!SyncMergeEngine.isSafeRelativePath(rel)) return@mapNotNull null

            SyncFileEntry(relativePath = rel, modifiedAtMs = mtimeSec * 1000L, size = size)
        }.sortedBy { it.relativePath }
    }

    fun previewSync(
        localVault: String,
        serial: String,
        remoteDir: String,
        scopeSubdir: String = "",
        direction: SyncDirection = SyncDirection.TWO_WAY,
    ): List<SyncPlanItem> {
        val localRaw = SyncMergeEngine.scanLocalVault(localVault, scopeSubdir = scopeSubdir)
        val remoteRaw = scanRemoteFiles(serial, remoteDir)
            .filter { SyncMergeEngine.matchesScope(it.relativePath, scopeSubdir) }

        val localMap = localRaw.associateBy { it.relativePath }
        val remoteMap = remoteRaw.associateBy { it.relativePath }
        val driftedSameSize = localRaw.mapNotNull { localEntry ->
            val remoteEntry = remoteMap[localEntry.relativePath] ?: return@mapNotNull null
            if (localEntry.size == remoteEntry.size &&
                abs(localEntry.modifiedAtMs - remoteEntry.modifiedAtMs) > MTIME_TOLERANCE_MS
            ) {
                localEntry.relativePath
            } else {
                null
            }
        }

        if (driftedSameSize.isEmpty()) {
            return SyncMergeEngine.computeMergePlan(localRaw, remoteRaw, MTIME_TOLERANCE_MS, direction)
        }

        val remoteHashes = fetchRemoteSha256(serial, remoteDir, driftedSameSize)
        if (remoteHashes.isEmpty()) {
            return SyncMergeEngine.computeMergePlan(localRaw, remoteRaw, MTIME_TOLERANCE_MS, direction)
        }

        val localHashes = mutableMapOf<String, String>()
        for (rel in driftedSameSize) {
            if (rel !in remoteHashes) continue
            val entry = localMap[rel] ?: continue
            val file = File(localVault, rel)
            if (file.exists() && file.isFile) {
                runCatching {
                    localHashes[rel] = SyncMergeEngine.computeSha256(file, entry.modifiedAtMs, entry.size)
                }
            }
        }

        val enrichedLocal = localRaw.map { entry ->
            val h = localHashes[entry.relativePath]
            if (h != null) entry.copy(sha256 = h) else entry
        }
        val enrichedRemote = remoteRaw.map { entry ->
            val h = remoteHashes[entry.relativePath]
            if (h != null) entry.copy(sha256 = h) else entry
        }
        return SyncMergeEngine.computeMergePlan(enrichedLocal, enrichedRemote, MTIME_TOLERANCE_MS, direction)
    }

    private fun fetchRemoteSha256(
        serial: String,
        remoteDir: String,
        relativePaths: List<String>,
    ): Map<String, String> {
        val adb = resolveAdbExecutable() ?: return emptyMap()
        val root = normalizeRemoteDir(remoteDir)
        val prefix = if (root.endsWith('/')) root else "$root/"
        val result = mutableMapOf<String, String>()

        for (chunk in relativePaths.chunked(HASH_BATCH_SIZE)) {
            val quotedPaths = chunk.joinToString(" ") { shellQuote("$prefix$it") }
            val proc = try {
                ProcessBuilder(adb, "-s", serial, "shell", "sha256sum $quotedPaths")
                    .redirectErrorStream(true)
                    .start()
            } catch (_: Exception) {
                return emptyMap()
            }
            val output = proc.inputStream.bufferedReader().readText()
            val exitCode = proc.waitFor()
            if (exitCode != 0 && output.isBlank()) continue

            for (rawLine in output.lines()) {
                val line = rawLine.trim()
                if (line.length < 66) continue
                val hash = line.substring(0, 64).lowercase()
                if (!hash.all { it in '0'..'9' || it in 'a'..'f' }) continue
                val fullPath = line.substring(64).trim().removePrefix("*").replace(Regex("/+"), "/")
                if (fullPath.startsWith(prefix)) {
                    result[fullPath.removePrefix(prefix)] = hash
                }
            }
        }
        return result
    }

    fun executeSync(
        localVault: String,
        serial: String,
        remoteDir: String,
        plan: List<SyncPlanItem>,
        backupBeforeOverwrite: Boolean = true,
        onProgress: ((SyncProgress) -> Unit)? = null,
    ): SyncExecutionReport {
        val adb = resolveAdbExecutable()
            ?: throw IllegalStateException("未找到 adb 命令，请确认已安装 Android platform-tools。")

        val root = normalizeRemoteDir(remoteDir)
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val skipped = plan.count { it.action == SyncActionType.IDENTICAL }
        val actionable = plan.filter { it.action != SyncActionType.IDENTICAL }
        val totalFiles = actionable.size
        val totalBytes = actionable.sumOf { it.transferBytes }

        if (actionable.isEmpty()) {
            onProgress?.invoke(SyncProgress(0, 0, 0L, 0L, ""))
            return SyncExecutionReport(0, 0, skipped, emptyList())
        }

        // Batch-create all required remote parent directories upfront.
        val pushParents = actionable
            .filter { it.isPush }
            .map { "$root/${it.relativePath}".substringBeforeLast('/', root) }
            .distinct()
        for (chunk in pushParents.chunked(MKDIR_BATCH_SIZE)) {
            val quotedDirs = chunk.joinToString(" ") { shellQuote(it) }
            runCatching {
                ProcessBuilder(adb, "-s", serial, "shell", "mkdir -p $quotedDirs")
                    .redirectErrorStream(true)
                    .start()
                    .waitFor()
            }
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
                    val localFile = File(localVault, item.relativePath)
                    val remoteFile = "$root/${item.relativePath}"

                    try {
                        if (item.isPush) {
                            if (backupBeforeOverwrite &&
                                item.action == SyncActionType.OVERWRITE_REMOTE_WITH_NEWER_LOCAL
                            ) {
                                val remoteBackup = "$root/.tips_backup/$stamp/${item.relativePath}"
                                val remoteBackupParent = remoteBackup.substringBeforeLast('/', "$root/.tips_backup/$stamp")
                                runCatching {
                                    ProcessBuilder(
                                        adb,
                                        "-s",
                                        serial,
                                        "shell",
                                        "mkdir -p ${shellQuote(remoteBackupParent)} && cp -p ${shellQuote(remoteFile)} ${shellQuote(remoteBackup)}",
                                    ).redirectErrorStream(true).start().waitFor()
                                }
                            }
                            val pushProc = ProcessBuilder(adb, "-s", serial, "push", localFile.absolutePath, remoteFile)
                                .redirectErrorStream(true)
                                .start()
                            val out = pushProc.inputStream.bufferedReader().readText().trim()
                            if (pushProc.waitFor() != 0) {
                                errors.add("推送失败 ${item.relativePath}: $out")
                            } else {
                                val mtimeMs = item.local?.modifiedAtMs ?: System.currentTimeMillis()
                                val touchStamp = SimpleDateFormat("yyyyMMddHHmm.ss", Locale.US).format(Date(mtimeMs))
                                ProcessBuilder(
                                    adb, "-s", serial, "shell", "touch -t $touchStamp ${shellQuote(remoteFile)}",
                                ).redirectErrorStream(true).start().waitFor()
                                pushed.incrementAndGet()
                            }
                        } else if (item.isPull) {
                            localFile.parentFile?.mkdirs()
                            val tempFile = File(
                                localFile.parentFile,
                                ".tips_tmp_${Thread.currentThread().id}_${System.nanoTime()}",
                            )
                            try {
                                val pullProc = ProcessBuilder(adb, "-s", serial, "pull", remoteFile, tempFile.absolutePath)
                                    .redirectErrorStream(true)
                                    .start()
                                val out = pullProc.inputStream.bufferedReader().readText().trim()
                                if (pullProc.waitFor() != 0) {
                                    errors.add("拉取失败 ${item.relativePath}: $out")
                                } else {
                                    if (backupBeforeOverwrite &&
                                        item.action == SyncActionType.OVERWRITE_LOCAL_WITH_NEWER_REMOTE
                                    ) {
                                        SyncMergeEngine.backupLocalFile(localVault, item.relativePath, stamp)
                                    }
                                    item.remote?.let { tempFile.setLastModified(it.modifiedAtMs) }
                                    if (!SyncMergeEngine.replaceFileAtomically(tempFile, localFile)) {
                                        errors.add("拉取失败 ${item.relativePath}: 写入目标文件失败")
                                    } else {
                                        pulled.incrementAndGet()
                                    }
                                }
                            } finally {
                                if (tempFile.exists()) tempFile.delete()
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

    private fun normalizeRemoteDir(dir: String): String {
        var trimmed = dir.trim().replace('\\', '/')
        while (trimmed.length > 1 && trimmed.endsWith('/')) {
            trimmed = trimmed.dropLast(1)
        }
        return trimmed
    }

    private fun shellQuote(value: String): String =
        "'${value.replace("'", "'\\''")}'"
}
