package com.tips.app

import com.tips.app.model.SyncActionType
import com.tips.app.model.SyncDirection
import com.tips.app.model.SyncFileEntry
import com.tips.app.service.SyncMergeEngine
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SyncMergeEngineTest {
    @Test
    fun mergePlanChoosesNewerFileInBothDirections() {
        val local = listOf(
            SyncFileEntry("only_local.md", 10_000L, 10),
            SyncFileEntry("local_newer.md", 20_000L, 20),
            SyncFileEntry("remote_newer.md", 10_000L, 15),
            SyncFileEntry("same.md", 50_000L, 12),
        )
        val remote = listOf(
            SyncFileEntry("only_remote.md", 12_000L, 11),
            SyncFileEntry("local_newer.md", 15_000L, 18),
            SyncFileEntry("remote_newer.md", 25_000L, 22),
            SyncFileEntry("same.md", 51_500L, 12),
        )
        val map = SyncMergeEngine.computeMergePlan(local, remote).associate { it.relativePath to it.action }
        assertEquals(SyncActionType.PUSH_TO_REMOTE, map["only_local.md"])
        assertEquals(SyncActionType.PULL_TO_LOCAL, map["only_remote.md"])
        assertEquals(SyncActionType.OVERWRITE_REMOTE_WITH_NEWER_LOCAL, map["local_newer.md"])
        assertEquals(SyncActionType.OVERWRITE_LOCAL_WITH_NEWER_REMOTE, map["remote_newer.md"])
        assertEquals(SyncActionType.IDENTICAL, map["same.md"])
    }

    @Test
    fun safePathAndBackup() {
        assertTrue(SyncMergeEngine.isSafeRelativePath("notes/a.md"))
        assertFalse(SyncMergeEngine.isSafeRelativePath("../secret.md"))
        assertFalse(SyncMergeEngine.isSafeRelativePath("/abs.md"))
        assertFalse(SyncMergeEngine.isSafeRelativePath(".git/config"))

        val dir = Files.createTempDirectory("tips_kmp_backup_").toFile()
        try {
            val f = File(dir, "sub/note.md").apply {
                parentFile?.mkdirs()
                writeText("orig")
            }
            SyncMergeEngine.backupLocalFile(dir.absolutePath, "sub/note.md", "stamp1")
            val backup = File(dir, ".tips_backup/stamp1/sub/note.md")
            assertTrue(backup.exists())
            assertEquals("orig", backup.readText())
            assertTrue(f.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun sha256DedupSkipsDriftedMtimeAndDetectsSameSizeContentChange() {
        val local = listOf(
            SyncFileEntry("same_content.jpg", 10_000L, 100, sha256 = "aaa111"),
            SyncFileEntry("same_size_changed.md", 21_000L, 50, sha256 = "bbb222"),
            SyncFileEntry("remote_newer_changed.md", 10_000L, 50, sha256 = "ccc333"),
        )
        val remote = listOf(
            SyncFileEntry("same_content.jpg", 99_000L, 100, sha256 = "aaa111"),
            SyncFileEntry("same_size_changed.md", 20_500L, 50, sha256 = "ddd444"),
            SyncFileEntry("remote_newer_changed.md", 11_000L, 50, sha256 = "eee555"),
        )
        val map = SyncMergeEngine.computeMergePlan(local, remote).associate { it.relativePath to it.action }
        assertEquals(SyncActionType.IDENTICAL, map["same_content.jpg"])
        assertEquals(SyncActionType.OVERWRITE_REMOTE_WITH_NEWER_LOCAL, map["same_size_changed.md"])
        assertEquals(SyncActionType.OVERWRITE_LOCAL_WITH_NEWER_REMOTE, map["remote_newer_changed.md"])
    }

    @Test
    fun scanLocalVaultIncludesNestedResourcesWithHashesAndSkipsHidden() {
        val dir = Files.createTempDirectory("tips_kmp_scan_").toFile()
        try {
            File(dir, "项目笔记/设计说明.md").apply {
                parentFile?.mkdirs()
                writeText("# 设计说明")
            }
            val img = File(dir, "项目笔记/资源/photo.jpg").apply {
                parentFile?.mkdirs()
                writeBytes(ByteArray(2048) { (it % 251).toByte() })
            }
            File(dir, ".tips_backup/old/note.md").apply {
                parentFile?.mkdirs()
                writeText("backup")
            }
            File(dir, ".hidden.md").writeText("hidden")

            val entries = SyncMergeEngine.scanLocalVault(dir.absolutePath, includeHash = true)
            assertEquals(listOf("项目笔记/设计说明.md", "项目笔记/资源/photo.jpg"), entries.map { it.relativePath })
            val imgEntry = entries.first { it.relativePath.endsWith("photo.jpg") }
            assertEquals(2048L, imgEntry.size)
            assertEquals(64, imgEntry.sha256?.length)
            assertEquals(SyncMergeEngine.computeSha256(img), imgEntry.sha256)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun pushOnlyAndPullOnlyDirectionsIgnoreTimestampsAndNeverTouchOtherSide() {
        val local = listOf(
            SyncFileEntry("only_local.md", 10_000L, 10),
            SyncFileEntry("shared_diff.md", 10_000L, 10), // older local
            SyncFileEntry("shared_same.md", 10_000L, 12, sha256 = "same"),
        )
        val remote = listOf(
            SyncFileEntry("only_remote.md", 50_000L, 10),
            SyncFileEntry("shared_diff.md", 90_000L, 20), // newer remote
            SyncFileEntry("shared_same.md", 90_000L, 12, sha256 = "same"),
        )

        val pushMap = SyncMergeEngine.computeMergePlan(local, remote, direction = SyncDirection.PUSH_ONLY)
            .associate { it.relativePath to it.action }
        assertEquals(SyncActionType.PUSH_TO_REMOTE, pushMap["only_local.md"])
        assertEquals(SyncActionType.IDENTICAL, pushMap["only_remote.md"])
        assertEquals(SyncActionType.OVERWRITE_REMOTE_WITH_NEWER_LOCAL, pushMap["shared_diff.md"])
        assertEquals(SyncActionType.IDENTICAL, pushMap["shared_same.md"])

        val pullMap = SyncMergeEngine.computeMergePlan(local, remote, direction = SyncDirection.PULL_ONLY)
            .associate { it.relativePath to it.action }
        assertEquals(SyncActionType.IDENTICAL, pullMap["only_local.md"])
        assertEquals(SyncActionType.PULL_TO_LOCAL, pullMap["only_remote.md"])
        assertEquals(SyncActionType.OVERWRITE_LOCAL_WITH_NEWER_REMOTE, pullMap["shared_diff.md"])
        assertEquals(SyncActionType.IDENTICAL, pullMap["shared_same.md"])
    }

    @Test
    fun scopeSubdirFiltersVaultScanWhilePreservingRootRelativePaths() {
        val dir = Files.createTempDirectory("tips_kmp_scope_").toFile()
        try {
            File(dir, "root.md").writeText("root")
            File(dir, "项目笔记/设计说明.md").apply {
                parentFile?.mkdirs()
                writeText("a")
            }
            File(dir, "项目笔记/资源/img.jpg").apply {
                parentFile?.mkdirs()
                writeBytes(byteArrayOf(1, 2, 3))
            }
            File(dir, "其他目录/other.md").apply {
                parentFile?.mkdirs()
                writeText("b")
            }

            val scoped = SyncMergeEngine.scanLocalVault(dir.absolutePath, scopeSubdir = "项目笔记")
            assertEquals(listOf("项目笔记/设计说明.md", "项目笔记/资源/img.jpg"), scoped.map { it.relativePath })
            assertTrue(SyncMergeEngine.matchesScope("项目笔记/设计说明.md", "项目笔记"))
            assertFalse(SyncMergeEngine.matchesScope("其他目录/other.md", "项目笔记"))
            assertTrue(SyncMergeEngine.matchesScope("root.md", ""))
        } finally {
            dir.deleteRecursively()
        }
    }
}
