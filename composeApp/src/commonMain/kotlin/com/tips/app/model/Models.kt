package com.tips.app.model

/** Represents a folder or note file inside a local Markdown vault repository. */
data class VaultNode(
    val name: String,
    val path: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val modifiedAtMs: Long,
    val children: List<VaultNode> = emptyList(),
) {
    val nameWithoutExtension: String
        get() {
            if (isDirectory) return name
            val dot = name.lastIndexOf('.')
            return if (dot > 0) name.substring(0, dot) else name
        }

    val relativePathWithoutExtension: String
        get() {
            if (isDirectory) return relativePath
            val dot = relativePath.lastIndexOf('.')
            val slash = relativePath.lastIndexOf('/')
            return if (dot > slash && dot > 0) relativePath.substring(0, dot) else relativePath
        }
}

data class SearchMatch(
    val lineNumber: Int,
    val lineText: String,
)

data class NoteSearchResult(
    val notePath: String,
    val relativePath: String,
    val title: String,
    val filenameMatched: Boolean,
    val matches: List<SearchMatch>,
    val tags: List<String>,
)

data class IndexedNote(
    val path: String,
    val relativePath: String,
    val title: String,
    val content: String,
    val tags: List<String>,
    val wikilinks: List<String>,
)

data class OutlineItem(
    val level: Int,
    val title: String,
    val lineNumber: Int,
)

data class GitCommitInfo(
    val hash: String,
    val shortHash: String,
    val author: String,
    val date: String,
    val message: String,
)

enum class GitHistoryStatus {
    AVAILABLE,
    NOT_GIT_REPO,
    ERROR,
}

enum class WorkingTreeStatus {
    MODIFIED,
    UNTRACKED,
}

data class WorkingTreeChange(
    val status: WorkingTreeStatus,
    val addedLines: Int,
    val removedLines: Int,
    val diff: String,
    val headContent: String?,
)

data class GitHistoryResult(
    val status: GitHistoryStatus,
    val commits: List<GitCommitInfo> = emptyList(),
    val workingChange: WorkingTreeChange? = null,
    val hasHeadCommit: Boolean = false,
    val gitRoot: String? = null,
    val message: String? = null,
)

data class GitSyncStatus(
    val isRepo: Boolean,
    val branch: String = "",
    val hasRemote: Boolean = false,
    val changedFilesCount: Int = 0,
    val statusOutput: String = "",
    val message: String? = null,
)

data class SyncFileEntry(
    val relativePath: String,
    val modifiedAtMs: Long,
    val size: Long,
    val sha256: String? = null,
)

enum class SyncActionType {
    PUSH_TO_REMOTE,
    PULL_TO_LOCAL,
    OVERWRITE_REMOTE_WITH_NEWER_LOCAL,
    OVERWRITE_LOCAL_WITH_NEWER_REMOTE,
    IDENTICAL,
}

enum class SyncDirection {
    TWO_WAY,
    PUSH_ONLY,
    PULL_ONLY,
}

data class SyncPlanItem(
    val relativePath: String,
    val action: SyncActionType,
    val local: SyncFileEntry? = null,
    val remote: SyncFileEntry? = null,
) {
    val isPush: Boolean
        get() = action == SyncActionType.PUSH_TO_REMOTE ||
            action == SyncActionType.OVERWRITE_REMOTE_WITH_NEWER_LOCAL

    val isPull: Boolean
        get() = action == SyncActionType.PULL_TO_LOCAL ||
            action == SyncActionType.OVERWRITE_LOCAL_WITH_NEWER_REMOTE

    val transferBytes: Long
        get() = when {
            isPush -> local?.size ?: 0L
            isPull -> remote?.size ?: 0L
            else -> 0L
        }
}

data class SyncProgress(
    val completedFiles: Int,
    val totalFiles: Int,
    val completedBytes: Long,
    val totalBytes: Long,
    val currentFile: String = "",
) {
    val fraction: Float
        get() = when {
            totalBytes > 0L -> (completedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            totalFiles > 0 -> (completedFiles.toFloat() / totalFiles.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
}

data class SyncExecutionReport(
    val pushedCount: Int,
    val pulledCount: Int,
    val skippedCount: Int,
    val errors: List<String> = emptyList(),
) {
    val hasErrors: Boolean get() = errors.isNotEmpty()

    fun toSummaryString(): String {
        val err = if (errors.isEmpty()) "" else "，失败 ${errors.size} 个"
        return "推送 $pushedCount，拉取 $pulledCount，跳过 $skippedCount$err"
    }
}

data class AdbDevice(
    val serial: String,
    val model: String,
    val state: String,
) {
    val displayName: String get() = if (model.isNotBlank()) "$model ($serial)" else serial
}

data class LanServerInfo(
    val ips: List<String>,
    val port: Int,
    val pin: String,
)
