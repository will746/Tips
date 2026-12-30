package com.tips.app

import androidx.compose.ui.text.input.TextFieldValue
import com.tips.app.service.VaultService
import com.tips.app.state.NoteViewMode
import com.tips.app.state.TipsStateHolder
import com.tips.app.theme.AppThemeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TipsStateHolderTest {
    private fun withPreservedPrefs(block: () -> Unit) {
        val prefsFile = File(System.getProperty("user.home"), ".tips/prefs.properties")
        val hadPrefs = prefsFile.exists()
        val backup = if (hadPrefs) prefsFile.readBytes() else null
        try {
            if (prefsFile.exists()) prefsFile.delete()
            block()
        } finally {
            if (hadPrefs && backup != null) {
                prefsFile.parentFile?.mkdirs()
                prefsFile.writeBytes(backup)
            } else if (!hadPrefs && prefsFile.exists()) {
                prefsFile.delete()
            }
        }
    }

    @Test
    fun autoSaveCompletesWithoutSelfCancellationAndCreatesUntitledFolders() = withPreservedPrefs {
        val dir = Files.createTempDirectory("tips_state_test_").toFile()
        val noteFile = File(dir, "测试.md")
        noteFile.writeText("# 初始内容\n", Charsets.UTF_8)

        val holder = TipsStateHolder(mainDispatcher = Dispatchers.Default)
        try {
            runBlocking {
                holder.openVault(dir.absolutePath, preferredNotePath = noteFile.absolutePath)
                var waited = 0
                while (holder.activeNote == null && waited < 50) {
                    delay(40)
                    waited++
                }
                assertEquals(noteFile.absolutePath, holder.activeNote?.path)

                // Trigger debounced auto-save
                val updated = "# 修改后的内容\n自动保存测试"
                holder.onEditorValueChange(TextFieldValue(updated))
                assertTrue(holder.isDirty)
                assertTrue(holder.activeWordCount > 0)

                // Verify theme style persistence
                holder.updateThemeStyle(AppThemeStyle.FOREST)
                assertEquals(AppThemeStyle.FOREST, holder.themeStyle)
                assertEquals(AppThemeStyle.FOREST.name, com.tips.app.platform.PlatformBridge.loadPref("theme_style", ""))

                // Wait for 800ms debounce + IO write
                var saveWait = 0
                while (holder.isDirty && saveWait < 40) {
                    delay(80)
                    saveWait++
                }
                assertFalse(holder.isDirty, "Auto-save should clear dirty flag")
                assertNull(holder.statusMessage, "Auto-save must not report cancellation error: ${holder.statusMessage}")
                assertEquals(updated, noteFile.readText(Charsets.UTF_8))

                // Verify createUntitledFolder increments names cleanly
                val created = mutableListOf<String>()
                val latch1 = CountDownLatch(1)
                holder.createUntitledFolder { path ->
                    created.add(path)
                    latch1.countDown()
                }
                assertTrue(latch1.await(3, TimeUnit.SECONDS))

                val latch2 = CountDownLatch(1)
                holder.createUntitledFolder { path ->
                    created.add(path)
                    latch2.countDown()
                }
                assertTrue(latch2.await(3, TimeUnit.SECONDS))

                assertEquals("未命名文件夹", File(created[0]).name)
                assertEquals("未命名文件夹 2", File(created[1]).name)
                assertTrue(File(created[0]).isDirectory)
                assertTrue(File(created[1]).isDirectory)

                // createUntitledNote must skip names taken by existing folders and write empty content (no # title)
                val noteLatch = CountDownLatch(1)
                var createdNotePath = ""
                holder.createUntitledNote { path ->
                    createdNotePath = path
                    noteLatch.countDown()
                }
                assertTrue(noteLatch.await(3, TimeUnit.SECONDS))
                assertEquals("未命名.md", File(createdNotePath).name)
                assertEquals("", File(createdNotePath).readText(Charsets.UTF_8))

                // If folder "未命名 2" exists, next untitled note must skip "未命名 2.md" and pick "未命名 3.md"
                val folderCollide = File(dir, "未命名 2")
                folderCollide.mkdirs()
                val noteLatch2 = CountDownLatch(1)
                var createdNotePath2 = ""
                holder.createUntitledNote { path ->
                    createdNotePath2 = path
                    noteLatch2.countDown()
                }
                assertTrue(noteLatch2.await(3, TimeUnit.SECONDS))
                assertEquals("未命名 3.md", File(createdNotePath2).name)
                assertEquals("", File(createdNotePath2).readText(Charsets.UTF_8))

                // togglePin moves file to the top of tree and remaps on rename
                val createdNode = holder.allFiles.first { it.path == createdNotePath2 }
                holder.togglePin(createdNode)
                assertEquals(createdNotePath2, holder.tree.first().path)
                val renameLatch = CountDownLatch(1)
                var renamedPinPath = ""
                holder.renameNode(createdNode, "置顶笔记") { _, newP ->
                    renamedPinPath = newP
                    renameLatch.countDown()
                }
                assertTrue(renameLatch.await(3, TimeUnit.SECONDS))
                assertTrue(holder.pinnedPaths.contains(renamedPinPath))
                assertEquals(renamedPinPath, holder.tree.first().path)

                // Deleting an active dirty note with pending auto-save must NOT resurrect it after debounce
                holder.onEditorValueChange(TextFieldValue("dirty before delete"))
                assertTrue(holder.isDirty)
                val toDelete = holder.activeNote!!
                holder.deleteNode(toDelete)
                delay(1100) // Wait longer than 800ms auto-save debounce
                assertFalse(File(toDelete.path).exists(), "Deleted dirty note must not be resurrected by auto-save")
                assertFalse(holder.pinnedPaths.contains(toDelete.path))

                // Verify createNewVault creates an empty vault and updates recentVaults
                val vaultParent = Files.createTempDirectory("tips_vault_parent_").toFile()
                try {
                    holder.createNewVault(vaultParent.absolutePath, "新仓库")
                    val expectedVault = File(vaultParent, "新仓库")
                    var vaultWait = 0
                    while (holder.vaultPath != expectedVault.absolutePath && vaultWait < 50) {
                        delay(40)
                        vaultWait++
                    }
                    assertTrue(expectedVault.isDirectory)
                    assertEquals(expectedVault.absolutePath, holder.vaultPath)
                    assertTrue(holder.recentVaults.first() == expectedVault.absolutePath)
                    assertTrue(holder.recentVaults.contains(dir.absolutePath))
                    assertTrue(holder.allFiles.isEmpty(), "New vault should start empty without sample notes")

                    val savedRecent = com.tips.app.platform.PlatformBridge.loadPref("recent_vaults", "")
                    assertTrue(savedRecent.contains(expectedVault.absolutePath))

                    // Auto git init runs asynchronously in Phase 2 — wait briefly for both vaults
                    var gitWait = 0
                    while ((!File(dir, ".git").isDirectory || !File(expectedVault, ".git").isDirectory) && gitWait < 50) {
                        delay(40)
                        gitWait++
                    }
                    assertTrue(File(dir, ".git").isDirectory, "openVault should auto-init .git")
                    assertTrue(File(expectedVault, ".git").isDirectory, "createNewVault should auto-init .git")

                    // Removing active vault with removeGit = true deletes its .git and switches to previous vault
                    holder.removeVault(expectedVault.absolutePath, removeGit = true)
                    var rmWait = 0
                    while (holder.vaultPath == expectedVault.absolutePath && rmWait < 50) {
                        delay(40)
                        rmWait++
                    }
                    assertFalse(File(expectedVault, ".git").exists(), "removeVault should remove .git")
                    assertFalse(holder.recentVaults.contains(expectedVault.absolutePath))
                    assertEquals(dir.absolutePath, holder.vaultPath)

                    // Removing last vault clears vaultPath and deletes its .git
                    holder.removeVault(dir.absolutePath, removeGit = true)
                    var rmLastWait = 0
                    while (holder.vaultPath != null && rmLastWait < 50) {
                        delay(40)
                        rmLastWait++
                    }
                    assertFalse(File(dir, ".git").exists())
                    assertNull(holder.vaultPath)
                    assertTrue(holder.recentVaults.isEmpty())
                } finally {
                    vaultParent.deleteRecursively()
                }
            }
        } finally {
            holder.dispose()
            dir.deleteRecursively()
        }
    }

    @Test
    fun restoresBoundVaultAndLastFileOnColdStart() = withPreservedPrefs {
        val dir = Files.createTempDirectory("tips_restore_test_").toFile()
        val sub = File(dir, "子目录").apply { mkdirs() }
        val nestedFile = File(sub, "会议纪要.md")
        nestedFile.writeText("# 会议纪要\n讨论下周发布计划\n", Charsets.UTF_8)

        val holder1 = TipsStateHolder(mainDispatcher = Dispatchers.Default)
        val holder2: TipsStateHolder?
        var created2: TipsStateHolder? = null
        try {
            runBlocking {
                holder1.openVault(dir.absolutePath, preferredNotePath = nestedFile.absolutePath)
                var waited = 0
                while (holder1.activeNote == null && waited < 50) {
                    delay(40)
                    waited++
                }
                assertEquals(nestedFile.absolutePath, holder1.activeNote?.path)
                holder1.dispose()

                val next = TipsStateHolder(mainDispatcher = Dispatchers.Default)
                created2 = next
                assertEquals(dir.absolutePath, next.vaultPath)
                next.initialize()

                var wait2 = 0
                while (next.activeNote == null && wait2 < 50) {
                    delay(40)
                    wait2++
                }
                assertEquals(dir.absolutePath, next.vaultPath)
                assertEquals(nestedFile.absolutePath, next.activeNote?.path)
                assertTrue(next.editorValue.text.contains("讨论下周发布计划"))
            }
        } finally {
            holder2 = created2
            holder2?.dispose()
            dir.deleteRecursively()
        }
    }

    @Test
    fun createsInActiveDirectoryMovesNodesAndResetsViewModeOnSwitch() = withPreservedPrefs {
        val dir = Files.createTempDirectory("tips_dir_move_test_").toFile()
        val folderA = File(dir, "A").apply { mkdirs() }
        val folderAB = File(folderA, "B").apply { mkdirs() }
        val noteC = File(folderAB, "C.md").apply { writeText("# C\n有内容的文档\n", Charsets.UTF_8) }
        val emptyNote = File(dir, "empty.md").apply { writeText("", Charsets.UTF_8) }

        val holder = TipsStateHolder(mainDispatcher = Dispatchers.Default)
        try {
            runBlocking {
                holder.openVault(dir.absolutePath, preferredNotePath = noteC.absolutePath)
                var w = 0
                while (holder.activeNote?.path != noteC.absolutePath && w < 50) {
                    delay(40)
                    w++
                }
                assertEquals(noteC.absolutePath, holder.activeNote?.path)

                // New note inherits active note's directory A/B/ and switches to EDIT because it's empty
                val noteLatch = CountDownLatch(1)
                var createdNotePath = ""
                holder.createUntitledNote { p ->
                    createdNotePath = p
                    noteLatch.countDown()
                }
                assertTrue(noteLatch.await(3, TimeUnit.SECONDS))
                assertEquals(folderAB.absolutePath, File(createdNotePath).parentFile.absolutePath)
                assertEquals(NoteViewMode.EDIT, holder.viewMode)

                // New folder also inherits active note's directory A/B/
                val folderLatch = CountDownLatch(1)
                var createdFolderPath = ""
                holder.createUntitledFolder { p ->
                    createdFolderPath = p
                    folderLatch.countDown()
                }
                assertTrue(folderLatch.await(3, TimeUnit.SECONDS))
                assertEquals(folderAB.absolutePath, File(createdFolderPath).parentFile.absolutePath)

                // Switching from EDIT to non-empty noteC defaults back to PREVIEW
                val nodeC = holder.allFiles.first { it.path == noteC.absolutePath }
                holder.openNote(nodeC)
                var w2 = 0
                while (holder.activeNote?.path != noteC.absolutePath && w2 < 50) {
                    delay(40)
                    w2++
                }
                assertEquals(NoteViewMode.PREVIEW, holder.viewMode)

                // Switching to empty note defaults to EDIT
                val emptyNode = holder.allFiles.first { it.path == emptyNote.absolutePath }
                holder.openNote(emptyNode)
                var w3 = 0
                while (holder.activeNote?.path != emptyNote.absolutePath && w3 < 50) {
                    delay(40)
                    w3++
                }
                assertEquals(NoteViewMode.EDIT, holder.viewMode)

                // Moving a pinned active note updates path, openTabs, and pinnedPaths
                holder.togglePin(emptyNode)
                val moveLatch = CountDownLatch(1)
                var movedPath = ""
                holder.moveNode(emptyNode, folderAB.absolutePath) { _, newP ->
                    movedPath = newP
                    moveLatch.countDown()
                }
                assertTrue(moveLatch.await(3, TimeUnit.SECONDS))
                assertEquals(File(folderAB, "empty.md").absolutePath, movedPath)
                assertEquals(movedPath, holder.activeNote?.path)
                assertTrue(holder.pinnedPaths.contains(movedPath))
                assertTrue(holder.openTabs.any { it.path == movedPath })

                // Moving folder A into its own child A/B must fail
                val thrown = runCatching {
                    VaultService().moveEntry(folderA.absolutePath, folderAB.absolutePath)
                }.exceptionOrNull()
                assertTrue(thrown is IllegalArgumentException)
            }
        } finally {
            holder.dispose()
            dir.deleteRecursively()
        }
    }

    @Test
    fun reorderSiblingsVerticallyAndPersistOrder() = withPreservedPrefs {
        val dir = Files.createTempDirectory("tips_reorder_test_").toFile()
        val folder = File(dir, "文件夹").apply { mkdirs() }
        val noteA = File(folder, "A.md").apply { writeText("A", Charsets.UTF_8) }
        val noteB = File(folder, "B.md").apply { writeText("B", Charsets.UTF_8) }
        val noteC = File(folder, "C.md").apply { writeText("C", Charsets.UTF_8) }

        val holder1 = TipsStateHolder(mainDispatcher = Dispatchers.Default)
        try {
            runBlocking {
                holder1.openVault(dir.absolutePath, preferredNotePath = noteA.absolutePath)
                var w = 0
                while (holder1.tree.isEmpty() && w < 50) {
                    delay(40)
                    w++
                }
                val initialNames = holder1.tree.first().children.map { it.name }
                assertEquals(listOf("A.md", "B.md", "C.md"), initialNames)

                // Move C to top (insertIndex = 0)
                val nodeC = holder1.tree.first().children.first { it.path == noteC.absolutePath }
                holder1.reorderOrMoveNode(nodeC, folder.absolutePath, insertIndex = 0)
                var w2 = 0
                while (holder1.tree.first().children.first().name != "C.md" && w2 < 50) {
                    delay(30)
                    w2++
                }
                assertEquals(listOf("C.md", "A.md", "B.md"), holder1.tree.first().children.map { it.name })
                assertEquals(noteB.absolutePath, holder1.tree.first().children[2].path)
            }
        } finally {
            holder1.dispose()
        }

        // Reopen vault in a fresh TipsStateHolder to confirm persistence
        val holder2 = TipsStateHolder(mainDispatcher = Dispatchers.Default)
        try {
            runBlocking {
                holder2.openVault(dir.absolutePath, preferredNotePath = noteA.absolutePath)
                var w = 0
                while (holder2.tree.isEmpty() && w < 50) {
                    delay(40)
                    w++
                }
                assertEquals(listOf("C.md", "A.md", "B.md"), holder2.tree.first().children.map { it.name })

                // Rename C.md -> D.md and verify it stays at index 0
                val nodeC = holder2.tree.first().children.first()
                val renameLatch = CountDownLatch(1)
                holder2.renameNode(nodeC, "D") { _, _ -> renameLatch.countDown() }
                assertTrue(renameLatch.await(3, TimeUnit.SECONDS))
                assertEquals(listOf("D.md", "A.md", "B.md"), holder2.tree.first().children.map { it.name })
            }
        } finally {
            holder2.dispose()
            dir.deleteRecursively()
        }
    }
}
