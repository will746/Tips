package com.tips.app.service

import com.tips.app.model.GitCommitInfo
import com.tips.app.model.GitHistoryResult
import com.tips.app.model.GitHistoryStatus
import com.tips.app.model.GitSyncStatus
import com.tips.app.model.WorkingTreeChange
import com.tips.app.model.WorkingTreeStatus
import com.tips.app.platform.PlatformBridge
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.diff.DiffFormatter
import org.eclipse.jgit.diff.HistogramDiff
import org.eclipse.jgit.diff.RawText
import org.eclipse.jgit.diff.RawTextComparator
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.revwalk.RevCommit
import org.eclipse.jgit.revwalk.RevTree
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.treewalk.TreeWalk
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Pure-JVM Git service powered by Eclipse JGit.
 * Works identically on BOTH macOS Desktop and Android for history, snapshots, and diffs.
 */
class JGitService {
    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())

    private data class LineDiffResult(
        val diff: String,
        val added: Int,
        val removed: Int,
    )

    fun findGitRoot(startPath: String): File? {
        var current: File? = File(startPath).absoluteFile.let {
            if (it.isDirectory) it else it.parentFile
        }
        while (current != null) {
            val dotGit = File(current, ".git")
            if (dotGit.exists()) return current
            current = current.parentFile
        }
        return null
    }

    /**
     * Ensures [vaultPath] is inside a Git repository.
     * Creates `.git` (and a minimal `.gitignore` if missing) only when no Git root exists
     * at or above [vaultPath], avoiding nested repositories.
     * If Markdown notes already exist in the vault, creates an initial baseline snapshot commit.
     * @return true if a new `.git` repository was initialized, false if one already existed.
     */
    fun ensureGitInitialized(vaultPath: String): Boolean {
        val dir = File(vaultPath).absoluteFile
        if (!dir.exists() || !dir.isDirectory) return false
        if (findGitRoot(dir.absolutePath) != null) return false

        Git.init().setDirectory(dir).call().use { git ->
            val gitignore = File(dir, ".gitignore")
            if (!gitignore.exists()) {
                gitignore.writeText(".tips_backup/\n.DS_Store\n", Charsets.UTF_8)
            }
            if (hasMarkdownFile(dir)) {
                git.add().addFilepattern(".").call()
                commitWithFallbackAuthor(git, "chore: initial snapshot")
            }
        }
        return true
    }

    private fun hasMarkdownFile(root: File): Boolean {
        val stack = ArrayDeque<File>()
        stack.addLast(root)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            val children = current.listFiles() ?: continue
            for (child in children) {
                if (child.name.startsWith(".")) continue
                if (child.isDirectory) {
                    stack.addLast(child)
                } else if (child.isFile && child.extension.equals("md", ignoreCase = true)) {
                    return true
                }
            }
        }
        return false
    }

    /**
     * Strictly removes the `.git` directory directly inside [vaultPath].
     * Never walks up to parent directories.
     * @return true if `.git` existed and was removed, false otherwise.
     */
    fun removeGitRepo(vaultPath: String): Boolean {
        val dotGit = File(File(vaultPath).absoluteFile, ".git")
        if (!dotGit.exists()) return false
        return if (dotGit.isDirectory) dotGit.deleteRecursively() else dotGit.delete()
    }

    fun getFileHistory(filePath: String, limit: Int = 50): GitHistoryResult {
        val gitRoot = findGitRoot(filePath)
            ?: return GitHistoryResult(
                status = GitHistoryStatus.NOT_GIT_REPO,
                message = "当前仓库未初始化 Git（未检测到 .git 目录）。",
            )

        return try {
            val relNfc = toPosixRelative(filePath, gitRoot)
            val relRaw = toPosixRelativeRaw(filePath, gitRoot)
            val relNfd = Normalizer.normalize(relRaw, Normalizer.Form.NFD)
            val candidates = listOf(relNfc, relRaw, relNfd).distinct()
            val diskContent = File(filePath).takeIf { it.isFile }?.readText(Charsets.UTF_8)

            Git.open(gitRoot).use { git ->
                val repo = git.repository
                val headId = repo.resolve("HEAD")
                    ?: run {
                        val wc = diskContent?.let { content ->
                            val diff = computeLineDiff("", content)
                            WorkingTreeChange(
                                status = WorkingTreeStatus.UNTRACKED,
                                addedLines = diff?.added ?: 0,
                                removedLines = 0,
                                diff = diff?.diff.orEmpty(),
                                headContent = null,
                            )
                        }
                        return GitHistoryResult(
                            status = GitHistoryStatus.AVAILABLE,
                            gitRoot = gitRoot.absolutePath,
                            commits = emptyList(),
                            workingChange = wc,
                            hasHeadCommit = false,
                            message = "当前仓库已启用 Git，尚无提交记录。",
                        )
                    }

                var commits: List<GitCommitInfo> = emptyList()
                var matchedRelPath: String? = null
                for (candidate in candidates) {
                    val found = git.log()
                        .add(headId)
                        .addPath(candidate)
                        .setMaxCount(limit)
                        .call()
                        .map { commit ->
                            GitCommitInfo(
                                hash = commit.name,
                                shortHash = commit.name.take(7),
                                author = commit.authorIdent.name,
                                date = dateFormatter.format(Instant.ofEpochSecond(commit.commitTime.toLong())),
                                message = commit.shortMessage,
                            )
                        }
                    if (found.isNotEmpty()) {
                        commits = found
                        matchedRelPath = candidate
                        break
                    }
                }

                val headContent = RevWalk(repo).use { revWalk ->
                    val headCommit = revWalk.parseCommit(headId)
                    val lookupOrder = if (matchedRelPath != null) {
                        listOf(matchedRelPath) + candidates.filter { it != matchedRelPath }
                    } else {
                        candidates
                    }
                    readFileFromTreeAny(repo, headCommit.tree, lookupOrder)
                }

                val workingChange = when {
                    diskContent != null && headContent == null -> {
                        val diff = computeLineDiff("", diskContent)
                        WorkingTreeChange(
                            status = WorkingTreeStatus.UNTRACKED,
                            addedLines = diff?.added ?: 0,
                            removedLines = 0,
                            diff = diff?.diff.orEmpty(),
                            headContent = null,
                        )
                    }
                    diskContent != null && headContent != null && diskContent != headContent -> {
                        computeLineDiff(headContent, diskContent)?.let { diff ->
                            WorkingTreeChange(
                                status = WorkingTreeStatus.MODIFIED,
                                addedLines = diff.added,
                                removedLines = diff.removed,
                                diff = diff.diff,
                                headContent = headContent,
                            )
                        }
                    }
                    else -> null
                }

                GitHistoryResult(
                    status = GitHistoryStatus.AVAILABLE,
                    gitRoot = gitRoot.absolutePath,
                    commits = commits,
                    workingChange = workingChange,
                    hasHeadCommit = true,
                    message = if (commits.isEmpty() && workingChange == null) "此文件尚无 Git 提交记录。" else null,
                )
            }
        } catch (e: Exception) {
            GitHistoryResult(
                status = GitHistoryStatus.ERROR,
                gitRoot = gitRoot.absolutePath,
                message = "读取 Git 历史失败：${e.message}",
            )
        }
    }

    fun getFileAtCommit(filePath: String, commitHash: String): String? {
        val gitRoot = findGitRoot(filePath) ?: return null
        val candidates = pathCandidates(filePath, gitRoot)
        return try {
            Git.open(gitRoot).use { git ->
                val repo = git.repository
                val objectId = ObjectId.fromString(commitHash)
                RevWalk(repo).use { revWalk ->
                    val commit = revWalk.parseCommit(objectId)
                    readFileFromTreeAny(repo, commit.tree, candidates)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun getCommitDiff(filePath: String, commitHash: String): String? {
        val gitRoot = findGitRoot(filePath) ?: return null
        val candidates = pathCandidates(filePath, gitRoot)
        return try {
            Git.open(gitRoot).use { git ->
                val repo = git.repository
                RevWalk(repo).use { revWalk ->
                    val commit: RevCommit = revWalk.parseCommit(ObjectId.fromString(commitHash))
                    val newContent = readFileFromTreeAny(repo, commit.tree, candidates)
                    val oldContent = if (commit.parentCount > 0) {
                        val parent = revWalk.parseCommit(commit.getParent(0).id)
                        readFileFromTreeAny(repo, parent.tree, candidates)
                    } else {
                        null
                    }
                    if (newContent == null && oldContent == null) return null
                    computeLineDiff(oldContent.orEmpty(), newContent.orEmpty())?.diff.orEmpty()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Commits a snapshot for [filePath].
     * When the repository has no HEAD commit yet, stages the vault and creates an initial snapshot.
     * Otherwise stages and commits only [filePath].
     */
    fun commitFileSnapshot(filePath: String, commitMessage: String = ""): String {
        val gitRoot = findGitRoot(filePath)
            ?: throw IllegalStateException("当前仓库未初始化 Git。")

        val relNfc = toPosixRelative(filePath, gitRoot)
        val relRaw = toPosixRelativeRaw(filePath, gitRoot)
        val candidates = listOf(relNfc, relRaw).distinct()

        Git.open(gitRoot).use { git ->
            val hasHead = git.repository.resolve("HEAD") != null
            if (!hasHead) {
                git.add().addFilepattern(".").call()
                val msg = commitMessage.trim().ifEmpty { "chore: initial snapshot" }
                commitWithFallbackAuthor(git, msg)
                return "已创建初始快照"
            }

            var targetRel = relNfc
            var status = git.status().addPath(relNfc).call()
            if (status.isClean && relRaw != relNfc) {
                val rawStatus = git.status().addPath(relRaw).call()
                if (!rawStatus.isClean) {
                    targetRel = relRaw
                    status = rawStatus
                }
            }

            if (status.isClean) {
                return "当前文件无未提交变更"
            }

            var stagedRel = targetRel
            git.add().addFilepattern(stagedRel).call()
            var stagedStatus = git.status().addPath(stagedRel).call()
            if (stagedStatus.added.isEmpty() &&
                stagedStatus.changed.isEmpty() &&
                stagedStatus.removed.isEmpty() &&
                candidates.size > 1
            ) {
                val alt = candidates.first { it != stagedRel }
                git.add().addFilepattern(alt).call()
                val altStatus = git.status().addPath(alt).call()
                if (altStatus.added.isNotEmpty() || altStatus.changed.isNotEmpty() || altStatus.removed.isNotEmpty()) {
                    stagedRel = alt
                    stagedStatus = altStatus
                }
            }

            if (stagedStatus.added.isEmpty() &&
                stagedStatus.changed.isEmpty() &&
                stagedStatus.removed.isEmpty()
            ) {
                return "当前文件无未提交变更"
            }

            val defaultMsg = "docs: update ${File(filePath).nameWithoutExtension}"
            val msg = commitMessage.trim().ifEmpty { defaultMsg }
            commitWithFallbackAuthor(git, msg, onlyPath = stagedRel)
            return "已保存版本快照"
        }
    }

    fun getSyncStatus(vaultPath: String): GitSyncStatus {
        val gitRoot = findGitRoot(vaultPath)
            ?: return GitSyncStatus(
                isRepo = false,
                message = "当前目录未初始化 Git（未检测到 .git）。",
            )
        // Fast desktop path using system git (~10ms vs JGit cold classloading).
        if (!PlatformBridge.isAndroid) {
            val fast = getSyncStatusWithCli(gitRoot)
            if (fast != null) return fast
        }
        return try {
            Git.open(gitRoot).use { git ->
                val repo = git.repository
                val branch = repo.branch ?: ""
                val hasRemote = repo.remoteNames.isNotEmpty()
                val status = git.status().call()
                val lines = buildList {
                    status.added.forEach { add("A  $it") }
                    status.modified.forEach { add("M  $it") }
                    status.changed.forEach { add("M  $it") }
                    status.removed.forEach { add("D  $it") }
                    status.missing.forEach { add("D  $it") }
                    status.untracked.forEach { add("?? $it") }
                }
                GitSyncStatus(
                    isRepo = true,
                    branch = branch,
                    hasRemote = hasRemote,
                    changedFilesCount = lines.size,
                    statusOutput = lines.joinToString("\n"),
                )
            }
        } catch (e: Exception) {
            GitSyncStatus(
                isRepo = true,
                message = "读取 Git 状态失败：${e.message}",
            )
        }
    }

    private fun getSyncStatusWithCli(gitRoot: File): GitSyncStatus? {
        val gitBin = resolveDesktopGit() ?: return null
        return try {
            val statusProc = ProcessBuilder(gitBin, "status", "--porcelain=v1", "-b")
                .directory(gitRoot)
                .redirectErrorStream(true)
                .start()
            val statusOut = statusProc.inputStream.bufferedReader(Charsets.UTF_8).readText()
            if (statusProc.waitFor() != 0) return null

            val remoteProc = ProcessBuilder(gitBin, "remote")
                .directory(gitRoot)
                .redirectErrorStream(true)
                .start()
            val remoteOut = remoteProc.inputStream.bufferedReader(Charsets.UTF_8).readText().trim()
            val hasRemote = remoteProc.waitFor() == 0 && remoteOut.isNotBlank()

            val lines = statusOut.lines().filter { it.isNotBlank() }
            val header = lines.firstOrNull { it.startsWith("## ") }
            val branch = header
                ?.removePrefix("## ")
                ?.removePrefix("No commits yet on ")
                ?.substringBefore("...")
                ?.trim()
                ?.ifEmpty { "main" }
                ?: ""
            val changedLines = lines.filterNot { it.startsWith("## ") }

            GitSyncStatus(
                isRepo = true,
                branch = branch,
                hasRemote = hasRemote,
                changedFilesCount = changedLines.size,
                statusOutput = changedLines.joinToString("\n"),
            )
        } catch (_: Exception) {
            null
        }
    }

    fun commitAndSync(vaultPath: String, commitMessage: String): String {
        val gitRoot = findGitRoot(vaultPath)
            ?: throw IllegalStateException("当前仓库未初始化 Git。")

        val logs = mutableListOf<String>()
        var hasRemote = false

        Git.open(gitRoot).use { git ->
            hasRemote = git.repository.remoteNames.isNotEmpty()
            val status = git.status().call()
            if (!status.isClean) {
                git.add().addFilepattern(".").call()
                git.add().setUpdate(true).addFilepattern(".").call()
                val msg = commitMessage.trim().ifEmpty { "docs: sync notes from Tips" }
                commitWithFallbackAuthor(git, msg)
                val count = status.added.size + status.modified.size +
                    status.changed.size + status.removed.size +
                    status.missing.size + status.untracked.size
                logs.add("JGit 已提交 $count 个变更")
            } else {
                logs.add("工作区干净，无需提交")
            }
        }

        if (hasRemote && !PlatformBridge.isAndroid) {
            val gitBin = resolveDesktopGit()
            if (gitBin != null) {
                val pullProc = ProcessBuilder(gitBin, "pull", "--rebase")
                    .directory(gitRoot)
                    .redirectErrorStream(true)
                    .start()
                val pullOut = pullProc.inputStream.bufferedReader().readText().trim()
                check(pullProc.waitFor() == 0) { "git pull --rebase 失败：$pullOut" }
                logs.add("已拉取远端")

                val pushProc = ProcessBuilder(gitBin, "push")
                    .directory(gitRoot)
                    .redirectErrorStream(true)
                    .start()
                val pushOut = pushProc.inputStream.bufferedReader().readText().trim()
                check(pushProc.waitFor() == 0) { "git push 失败：$pushOut" }
                logs.add("已推送到远端")
            } else {
                logs.add("未找到系统 git 命令，仅完成本地提交")
            }
        } else if (!hasRemote) {
            logs.add("未配置远端仓库，仅完成本地提交")
        } else {
            logs.add("Android 端已完成本地提交（远端同步请用 ADB / 局域网）")
        }

        return logs.joinToString(" · ")
    }

    private fun commitWithFallbackAuthor(git: Git, message: String, onlyPath: String? = null) {
        val commitCmd = git.commit().setMessage(message)
        if (onlyPath != null) {
            commitCmd.setOnly(onlyPath)
        }
        val cfgName = git.repository.config.getString("user", null, "name")
        val cfgEmail = git.repository.config.getString("user", null, "email")
        if (cfgName.isNullOrBlank() || cfgEmail.isNullOrBlank()) {
            commitCmd
                .setAuthor(cfgName?.ifBlank { null } ?: "Tips", cfgEmail?.ifBlank { null } ?: "tips@local")
                .setCommitter(cfgName?.ifBlank { null } ?: "Tips", cfgEmail?.ifBlank { null } ?: "tips@local")
        }
        commitCmd.call()
    }

    private fun computeLineDiff(oldText: String, newText: String): LineDiffResult? {
        val oldRaw = RawText(oldText.toByteArray(Charsets.UTF_8))
        val newRaw = RawText(newText.toByteArray(Charsets.UTF_8))
        val edits = HistogramDiff().diff(RawTextComparator.DEFAULT, oldRaw, newRaw)
        if (edits.isEmpty()) return null

        var added = 0
        var removed = 0
        for (edit in edits) {
            removed += edit.lengthA
            added += edit.lengthB
        }

        val out = ByteArrayOutputStream()
        DiffFormatter(out).use { df ->
            df.format(edits, oldRaw, newRaw)
        }
        return LineDiffResult(
            diff = out.toString(Charsets.UTF_8.name()),
            added = added,
            removed = removed,
        )
    }

    private fun readFileFromTreeAny(repo: Repository, tree: RevTree, candidates: List<String>): String? {
        for (relPath in candidates) {
            val treeWalk = TreeWalk.forPath(repo, relPath, tree) ?: continue
            treeWalk.use { tw ->
                val loader = repo.open(tw.getObjectId(0))
                return String(loader.bytes, Charsets.UTF_8)
            }
        }
        return null
    }

    private fun resolveDesktopGit(): String? {
        val candidates = listOf("git", "/usr/bin/git", "/opt/homebrew/bin/git", "/usr/local/bin/git")
        for (c in candidates) {
            if (c != "git" && !File(c).exists()) continue
            try {
                val p = ProcessBuilder(c, "--version").start()
                if (p.waitFor() == 0) return c
            } catch (_: Exception) {
                continue
            }
        }
        return null
    }

    private fun pathCandidates(filePath: String, gitRoot: File): List<String> {
        val relNfc = toPosixRelative(filePath, gitRoot)
        val relRaw = toPosixRelativeRaw(filePath, gitRoot)
        val relNfd = Normalizer.normalize(relRaw, Normalizer.Form.NFD)
        return listOf(relNfc, relRaw, relNfd).distinct()
    }

    private fun toPosixRelativeRaw(filePath: String, gitRoot: File): String {
        val target = File(filePath).absoluteFile
        val root = gitRoot.absoluteFile
        val raw = runCatching {
            target.relativeTo(root).path
        }.getOrElse {
            target.canonicalFile.relativeTo(root.canonicalFile).path
        }
        return raw.replace('\\', '/')
    }

    private fun toPosixRelative(filePath: String, gitRoot: File): String =
        Normalizer.normalize(toPosixRelativeRaw(filePath, gitRoot), Normalizer.Form.NFC)
}
