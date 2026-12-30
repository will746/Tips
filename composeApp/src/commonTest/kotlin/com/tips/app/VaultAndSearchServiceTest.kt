package com.tips.app

import com.tips.app.service.SearchService
import com.tips.app.service.VaultService
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VaultAndSearchServiceTest {
    @Test
    fun scanCrudSearchAndBacklinks() {
        val dir = Files.createTempDirectory("tips_kmp_vault_").toFile()
        try {
            val vault = VaultService()
            val search = SearchService()

            File(dir, ".git").mkdirs()
            File(dir, "ignore.png").writeBytes(byteArrayOf(1, 2, 3))
            val folder = vault.createFolder(dir.absolutePath, "notes")
            val alpha = vault.createNote(dir.absolutePath, "Alpha", "# Alpha\nSee [[Beta Guide]]\n#kotlin #tips")
            val beta = vault.createNote(folder, "Beta Guide", "# Beta\nKeyword rocket here\n#tips")

            val tree = vault.scanVault(dir.absolutePath)
            assertEquals(2, tree.size)
            assertTrue(tree[0].isDirectory)
            assertEquals("notes", tree[0].name)

            val flat = vault.flattenFiles(tree)
            search.buildIndex(dir.absolutePath, flat)
            assertEquals(2, search.indexedCount)

            val byTitle = search.search("beta")
            assertEquals(beta, byTitle.first().notePath)
            assertTrue(byTitle.first().filenameMatched)

            val byBody = search.search("rocket")
            assertEquals(1, byBody.size)
            assertEquals(2, byBody.first().matches.first().lineNumber)

            // Multi-token search across title + body
            val multiToken = search.search("beta rocket")
            assertEquals(1, multiToken.size)
            assertEquals(beta, multiToken.first().notePath)

            // Fuzzy subsequence title match ranks behind substring matches
            val fuzzy = search.search("bguide")
            assertEquals(1, fuzzy.size)
            assertEquals(beta, fuzzy.first().notePath)
            assertTrue(fuzzy.first().filenameMatched)

            // Cached content lookup returns indexed body without extra disk read
            assertTrue(search.getCachedContent(beta)?.contains("rocket") == true)

            val byTag = search.search("", tagFilter = "kotlin")
            assertEquals(1, byTag.size)
            assertEquals(alpha, byTag.first().notePath)

            val betaNode = flat.first { it.path == beta }
            val backlinks = search.findBacklinks(betaNode)
            assertEquals(1, backlinks.size)
            assertEquals(alpha, backlinks.first().path)

            val renamed = vault.renameEntry(alpha, "Alpha New")
            assertEquals("Alpha New.md", File(renamed).name)
            // Case-only rename must succeed even on case-insensitive macOS filesystems
            val lowerRenamed = vault.renameEntry(renamed, "alpha new")
            assertEquals("alpha new.md", File(lowerRenamed).name)
            vault.deleteEntry(lowerRenamed)
            assertFalse(File(lowerRenamed).exists())

            assertFailsWith<IllegalArgumentException> { vault.createNote(dir.absolutePath, "../escape") }
            assertFailsWith<IllegalArgumentException> { vault.createFolder(dir.absolutePath, "../bad") }
            assertFailsWith<IllegalArgumentException> { vault.renameEntry(beta, "../bad") }
        } finally {
            dir.deleteRecursively()
        }
    }
}
