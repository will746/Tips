package com.tips.app

import com.tips.app.model.GitHistoryStatus
import com.tips.app.model.WorkingTreeStatus
import com.tips.app.service.JGitService
import org.eclipse.jgit.api.Git
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JGitServiceTest {
    @Test
    fun readsHistorySnapshotDiffAndStatus() {
        val repoDir = Files.createTempDirectory("tips_kmp_jgit_").toFile()
        try {
            val note = File(repoDir, "hello.md")
            Git.init().setDirectory(repoDir).call().use { git ->
                note.writeText("# V1\nFirst version\n")
                git.add().addFilepattern("hello.md").call()
                git.commit().setAuthor("Tips", "tips@example.com").setMessage("docs: v1").call()

                note.writeText("# V2\nSecond version\n")
                git.add().addFilepattern("hello.md").call()
                git.commit().setAuthor("Tips", "tips@example.com").setMessage("docs: v2").call()
            }

            val service = JGitService()
            val history = service.getFileHistory(note.absolutePath)
            assertEquals(GitHistoryStatus.AVAILABLE, history.status)
            assertEquals(2, history.commits.size)
            assertEquals("docs: v2", history.commits[0].message)
            assertEquals("docs: v1", history.commits[1].message)

            val v1Content = service.getFileAtCommit(note.absolutePath, history.commits[1].hash)
            assertTrue(v1Content != null && v1Content.contains("First version"))

            val diff = service.getCommitDiff(note.absolutePath, history.commits[0].hash)
            assertTrue(diff != null && diff.contains("-First version") && diff.contains("+Second version"))

            note.writeText("# V3\nDirty\n")
            val status = service.getSyncStatus(repoDir.absolutePath)
            assertTrue(status.isRepo)
            assertEquals(1, status.changedFilesCount)

            // Regression: commitAndSync must succeed with fallback author when repo has no user.name/email.
            val summary = service.commitAndSync(repoDir.absolutePath, "docs: v3 fallback")
            assertTrue(summary.contains("已提交"))
            assertEquals(3, service.getFileHistory(note.absolutePath).commits.size)
        } finally {
            repoDir.deleteRecursively()
        }
    }

    @Test
    fun ensureGitInitializedAndRemoveGitRepo() {
        val parentRepo = Files.createTempDirectory("tips_kmp_git_lifecycle_").toFile()
        try {
            val service = JGitService()
            val dotGit = File(parentRepo, ".git")
            val gitignore = File(parentRepo, ".gitignore")
            assertFalse(dotGit.exists())

            assertTrue(service.ensureGitInitialized(parentRepo.absolutePath))
            assertTrue(dotGit.isDirectory)
            assertTrue(gitignore.exists())
            assertTrue(gitignore.readText(Charsets.UTF_8).contains(".tips_backup/"))

            // Idempotent on second call
            assertFalse(service.ensureGitInitialized(parentRepo.absolutePath))

            // Must not nest inside parent repo
            val nested = File(parentRepo, "sub_vault")
            nested.mkdirs()
            assertFalse(service.ensureGitInitialized(nested.absolutePath))
            assertFalse(File(nested, ".git").exists())

            // removeGitRepo must never walk up to parent .git
            assertFalse(service.removeGitRepo(nested.absolutePath))
            assertTrue(dotGit.isDirectory)

            // Removes vault's own .git cleanly
            assertTrue(service.removeGitRepo(parentRepo.absolutePath))
            assertFalse(dotGit.exists())
            assertFalse(service.removeGitRepo(parentRepo.absolutePath))
        } finally {
            parentRepo.deleteRecursively()
        }
    }

    @Test
    fun chinesePathBaselineCommitWorkingDiffAndSingleFileSnapshot() {
        val repoDir = Files.createTempDirectory("tips_kmp_cn_git_").toFile()
        try {
            val subDir = File(repoDir, "项目笔记").apply { mkdirs() }
            val note = File(subDir, "迭代周期记录.md")
            note.writeText("# 迭代记录\n第一天完成初版\n", Charsets.UTF_8)

            val service = JGitService()
            assertTrue(service.ensureGitInitialized(repoDir.absolutePath))

            // Baseline initial commit is created automatically when .md notes exist.
            val initial = service.getFileHistory(note.absolutePath)
            assertEquals(GitHistoryStatus.AVAILABLE, initial.status)
            assertTrue(initial.hasHeadCommit)
            assertEquals(1, initial.commits.size)
            assertNull(initial.workingChange)

            // Uncommitted edit shows clean UTF-8 working-tree diff immediately.
            note.writeText("# 迭代记录\n第二天优化完成\n新增备注\n", Charsets.UTF_8)
            val dirty = service.getFileHistory(note.absolutePath)
            val wc = dirty.workingChange
            assertNotNull(wc)
            assertEquals(WorkingTreeStatus.MODIFIED, wc.status)
            assertEquals(2, wc.addedLines)
            assertEquals(1, wc.removedLines)
            assertTrue(wc.diff.contains("-第一天完成初版"))
            assertTrue(wc.diff.contains("+第二天优化完成"))
            assertTrue(wc.diff.contains("+新增备注"))
            assertNotNull(wc.headContent)
            assertTrue(wc.headContent!!.contains("第一天完成初版"))

            // Single-file snapshot commits the change and clears workingChange.
            val msg = service.commitFileSnapshot(note.absolutePath, "docs: update record")
            assertEquals("已保存版本快照", msg)
            val after = service.getFileHistory(note.absolutePath)
            assertEquals(2, after.commits.size)
            assertNull(after.workingChange)
            val commitDiff = service.getCommitDiff(note.absolutePath, after.commits[0].hash)
            assertNotNull(commitDiff)
            assertTrue(commitDiff.contains("-第一天完成初版"))
            assertTrue(commitDiff.contains("+第二天优化完成"))
            assertFalse(commitDiff.contains("\\347"))
        } finally {
            repoDir.deleteRecursively()
        }
    }

    @Test
    fun untrackedFileSnapshotCommitsOnlyTargetFile() {
        val repoDir = Files.createTempDirectory("tips_kmp_untracked_git_").toFile()
        try {
            val tracked = File(repoDir, "tracked.md")
            tracked.writeText("base\n", Charsets.UTF_8)
            val service = JGitService()
            assertTrue(service.ensureGitInitialized(repoDir.absolutePath))

            // Modify tracked file AND add a brand-new untracked note.
            tracked.writeText("modified base\n", Charsets.UTF_8)
            val newNote = File(repoDir, "new_note.md")
            newNote.writeText("# 新笔记\n内容A\n", Charsets.UTF_8)

            val before = service.getFileHistory(newNote.absolutePath)
            assertEquals(GitHistoryStatus.AVAILABLE, before.status)
            assertTrue(before.commits.isEmpty())
            val wc = before.workingChange
            assertNotNull(wc)
            assertEquals(WorkingTreeStatus.UNTRACKED, wc.status)
            assertEquals(2, wc.addedLines)
            assertEquals(0, wc.removedLines)

            // Snapshot ONLY new_note.md.
            assertEquals("已保存版本快照", service.commitFileSnapshot(newNote.absolutePath))

            val afterNew = service.getFileHistory(newNote.absolutePath)
            assertEquals(1, afterNew.commits.size)
            assertNull(afterNew.workingChange)

            // Tracked file must still remain uncommitted in working tree.
            val afterTracked = service.getFileHistory(tracked.absolutePath)
            assertEquals(1, afterTracked.commits.size)
            assertNotNull(afterTracked.workingChange)
            assertEquals(WorkingTreeStatus.MODIFIED, afterTracked.workingChange!!.status)
        } finally {
            repoDir.deleteRecursively()
        }
    }

    @Test
    fun handlesUnicodeNfdAndNfcPaths() {
        val repoDir = Files.createTempDirectory("tips_kmp_unicode_git_").toFile()
        try {
            val nfcName = "caf\u00e9.md"
            val nfdName = "cafe\u0301.md"
            val note = File(repoDir, nfcName)
            Git.init().setDirectory(repoDir).call().use { git ->
                note.writeText("v1\n", Charsets.UTF_8)
                git.add().addFilepattern(nfcName).call()
                git.commit().setAuthor("Tips", "tips@example.com").setMessage("unicode v1").call()
            }

            val service = JGitService()
            val nfdPath = File(repoDir, nfdName).absolutePath
            val history = service.getFileHistory(nfdPath)
            assertEquals(GitHistoryStatus.AVAILABLE, history.status)
            assertEquals(1, history.commits.size)
            assertEquals("unicode v1", history.commits[0].message)

            val diff = service.getCommitDiff(nfdPath, history.commits[0].hash)
            assertNotNull(diff)
            assertTrue(diff.contains("+v1"))
        } finally {
            repoDir.deleteRecursively()
        }
    }
}
