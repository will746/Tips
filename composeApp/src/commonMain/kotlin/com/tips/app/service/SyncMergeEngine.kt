package com.tips.app.service

import com.tips.app.model.SyncActionType
import com.tips.app.model.SyncDirection
import com.tips.app.model.SyncFileEntry
import com.tips.app.model.SyncPlanItem
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/** Platform-independent content-aware timestamp two-way merge planner. */
object SyncMergeEngine {
    val ignoredNames = setOf(
        ".git",
        ".obsidian",
        ".tips_backup",
        ".DS_Store",
        ".trash",
        ".idea",
        ".vscode",
        "node_modules",
    )

    private const val HASH_CACHE_MAX_ENTRIES = 5000
    private const val IO_BUFFER_SIZE = 32 * 1024
    private val sha256Cache = ConcurrentHashMap<String, Triple<Long, Long, String>>()

    fun normalizeScopeSubdir(scopeSubdir: String): String {
        val raw = scopeSubdir.trim().replace('\\', '/').trim('/')
        if (raw.isEmpty()) return ""
        val segments = raw.split('/')
        if (segments.any { it.isEmpty() || it == "." || it == ".." || it.startsWith('.') }) {
            return ""
        }
        return segments.joinToString("/")
    }

    fun matchesScope(relativePath: String, scopeSubdir: String): Boolean {
        val normScope = normalizeScopeSubdir(scopeSubdir)
        if (normScope.isEmpty()) return true
        val normPath = relativePath.replace('\\', '/').trim('/')
        return normPath == normScope || normPath.startsWith("$normScope/")
    }

    fun scanLocalVault(
        vaultPath: String,
        includeHash: Boolean = false,
        scopeSubdir: String = "",
    ): List<SyncFileEntry> {
        val root = File(vaultPath)
        if (!root.exists() || !root.isDirectory) return emptyList()

        val normScope = normalizeScopeSubdir(scopeSubdir)
        val startDir = if (normScope.isEmpty()) root else File(root, normScope)
        if (!startDir.exists() || !startDir.isDirectory) return emptyList()

        val entries = mutableListOf<SyncFileEntry>()
        fun walk(dir: File) {
            val children = dir.listFiles() ?: return
            for (entity in children) {
                val name = entity.name
                if (name.startsWith(".") || name in ignoredNames) continue
                if (entity.isDirectory) {
                    walk(entity)
                } else if (entity.isFile) {
                    val rel = entity.relativeTo(root).path.replace('\\', '/')
                    val mtime = entity.lastModified()
                    val size = entity.length()
                    val hash = if (includeHash) computeSha256(entity, mtime, size) else null
                    entries.add(
                        SyncFileEntry(
                            relativePath = rel,
                            modifiedAtMs = mtime,
                            size = size,
                            sha256 = hash,
                        ),
                    )
                }
            }
        }
        walk(startDir)
        entries.sortBy { it.relativePath }
        return entries
    }

    fun computeSha256(
        file: File,
        knownMtime: Long = file.lastModified(),
        knownSize: Long = file.length(),
    ): String {
        val key = file.absolutePath
        val cached = sha256Cache[key]
        if (cached != null && cached.first == knownMtime && cached.second == knownSize) {
            return cached.third
        }

        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(IO_BUFFER_SIZE)
        file.inputStream().buffered(IO_BUFFER_SIZE).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        val hex = digest.digest().joinToString("") { "%02x".format(it) }
        if (sha256Cache.size >= HASH_CACHE_MAX_ENTRIES) {
            sha256Cache.clear()
        }
        sha256Cache[key] = Triple(knownMtime, knownSize, hex)
        return hex
    }

    fun computeMergePlan(
        localEntries: List<SyncFileEntry>,
        remoteEntries: List<SyncFileEntry>,
        toleranceMs: Long = 2000L,
        direction: SyncDirection = SyncDirection.TWO_WAY,
    ): List<SyncPlanItem> {
        val localMap = localEntries.associateBy { it.relativePath }
        val remoteMap = remoteEntries.associateBy { it.relativePath }
        val allPaths = (localMap.keys + remoteMap.keys).sorted()

        return allPaths.map { rel ->
            val local = localMap[rel]
            val remote = remoteMap[rel]
            when {
                local != null && remote == null -> when (direction) {
                    SyncDirection.TWO_WAY, SyncDirection.PUSH_ONLY ->
                        SyncPlanItem(rel, SyncActionType.PUSH_TO_REMOTE, local = local)
                    SyncDirection.PULL_ONLY ->
                        SyncPlanItem(rel, SyncActionType.IDENTICAL, local = local)
                }

                local == null && remote != null -> when (direction) {
                    SyncDirection.TWO_WAY, SyncDirection.PULL_ONLY ->
                        SyncPlanItem(rel, SyncActionType.PULL_TO_LOCAL, remote = remote)
                    SyncDirection.PUSH_ONLY ->
                        SyncPlanItem(rel, SyncActionType.IDENTICAL, remote = remote)
                }

                local != null && remote != null -> {
                    val hasBothHashes = local.size == remote.size &&
                        !local.sha256.isNullOrEmpty() &&
                        !remote.sha256.isNullOrEmpty()
                    val isIdentical = if (hasBothHashes) {
                        local.sha256 == remote.sha256
                    } else {
                        abs(local.modifiedAtMs - remote.modifiedAtMs) <= toleranceMs && local.size == remote.size
                    }
                    when {
                        isIdentical ->
                            SyncPlanItem(rel, SyncActionType.IDENTICAL, local = local, remote = remote)

                        direction == SyncDirection.PUSH_ONLY ->
                            SyncPlanItem(
                                rel,
                                SyncActionType.OVERWRITE_REMOTE_WITH_NEWER_LOCAL,
                                local = local,
                                remote = remote,
                            )

                        direction == SyncDirection.PULL_ONLY ->
                            SyncPlanItem(
                                rel,
                                SyncActionType.OVERWRITE_LOCAL_WITH_NEWER_REMOTE,
                                local = local,
                                remote = remote,
                            )

                        local.modifiedAtMs >= remote.modifiedAtMs ->
                            SyncPlanItem(
                                rel,
                                SyncActionType.OVERWRITE_REMOTE_WITH_NEWER_LOCAL,
                                local = local,
                                remote = remote,
                            )

                        else ->
                            SyncPlanItem(
                                rel,
                                SyncActionType.OVERWRITE_LOCAL_WITH_NEWER_REMOTE,
                                local = local,
                                remote = remote,
                            )
                    }
                }

                else -> SyncPlanItem(rel, SyncActionType.IDENTICAL)
            }
        }
    }

    fun isSafeRelativePath(relativePath: String): Boolean {
        if (relativePath.isEmpty()) return false
        if (relativePath.startsWith('/') || relativePath.startsWith('\\')) return false
        val segments = relativePath.replace('\\', '/').split('/')
        return segments.all { seg ->
            seg.isNotEmpty() && seg != "." && seg != ".." && !seg.startsWith('.')
        }
    }

    fun backupLocalFile(
        vaultPath: String,
        relativePath: String,
        backupStamp: String = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()),
    ) {
        val source = File(vaultPath, relativePath)
        if (!source.exists() || !source.isFile) return
        val dest = File(File(vaultPath, ".tips_backup/$backupStamp"), relativePath)
        dest.parentFile?.mkdirs()
        source.copyTo(dest, overwrite = true)
    }

    fun replaceFileAtomically(tempFile: File, target: File): Boolean {
        target.parentFile?.mkdirs()
        if (tempFile.renameTo(target)) return true
        if (target.exists() && !target.delete()) {
            return false
        }
        return tempFile.renameTo(target)
    }

    fun isValidBackupStamp(stamp: String?): Boolean {
        if (stamp.isNullOrBlank() || stamp.length > 32) return false
        return stamp.all { it.isLetterOrDigit() || it == '-' || it == '_' }
    }

    fun formatBytes(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
