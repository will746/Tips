package com.tips.app

import com.tips.app.model.SyncActionType
import com.tips.app.model.SyncProgress
import com.tips.app.service.LanSyncService
import java.io.File
import java.net.InetAddress
import java.nio.file.Files
import java.util.Collections
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LanSyncServiceTest {
    @Test
    fun lanTwoWayMergeSyncAndPinProtection() {
        val vaultA = Files.createTempDirectory("tips_kmp_lan_a_").toFile()
        val vaultB = Files.createTempDirectory("tips_kmp_lan_b_").toFile()
        val server = LanSyncService()
        val client = LanSyncService()

        try {
            File(vaultA, "shared.md").apply {
                writeText("from A newer")
                setLastModified(200_000L)
            }
            File(vaultA, "only_a.md").apply {
                writeText("only in A")
                setLastModified(150_000L)
            }
            File(vaultB, "shared.md").apply {
                writeText("from B older")
                setLastModified(100_000L)
            }
            File(vaultB, "only_b.md").apply {
                writeText("only in B")
                setLastModified(160_000L)
            }

            val info = server.startServer(
                vaultPath = vaultA.absolutePath,
                port = 0,
                bindAddress = InetAddress.getLoopbackAddress(),
                customPin = "4321",
            )

            assertFailsWith<IllegalStateException> {
                client.previewLanSync(vaultB.absolutePath, "127.0.0.1", info.port, "9999")
            }

            val plan = client.previewLanSync(vaultB.absolutePath, "127.0.0.1", info.port, "4321")
            assertEquals(3, plan.count { it.action != SyncActionType.IDENTICAL })

            val report = client.executeLanSync(vaultB.absolutePath, "127.0.0.1", info.port, "4321", plan)
            assertFalse(report.hasErrors)
            assertEquals(1, report.pushedCount)
            assertEquals(2, report.pulledCount)

            assertEquals("from A newer", File(vaultB, "shared.md").readText())
            assertEquals("only in A", File(vaultB, "only_a.md").readText())
            assertEquals("only in B", File(vaultA, "only_b.md").readText())

            val rescan = client.previewLanSync(vaultB.absolutePath, "127.0.0.1", info.port, "4321")
            assertTrue(rescan.all { it.action == SyncActionType.IDENTICAL })

            // Regression: invalid path traversal and oversized Content-Length must be rejected cleanly.
            val traversalConn = (java.net.URL("http://127.0.0.1:${info.port}/file?path=../evil.md")
                .openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("X-Tips-Pin", "4321")
            }
            assertEquals(400, traversalConn.responseCode)
            traversalConn.disconnect()

            val badLenSocket = java.net.Socket("127.0.0.1", info.port)
            badLenSocket.use { sock ->
                val rawReq = "PUT /file?path=big.md HTTP/1.1\r\n" +
                    "Host: 127.0.0.1\r\n" +
                    "X-Tips-Pin: 4321\r\n" +
                    "Content-Length: 999999999\r\n\r\n"
                sock.getOutputStream().write(rawReq.toByteArray(Charsets.ISO_8859_1))
                sock.getOutputStream().flush()
                val firstLine = sock.getInputStream().bufferedReader().readLine().orEmpty()
                assertTrue(firstLine.contains("413"), "Expected 413 but got: $firstLine")
            }
        } finally {
            server.stopServer()
            vaultA.deleteRecursively()
            vaultB.deleteRecursively()
        }
    }

    @Test
    fun lanMultiResourceParallelStreamingDedupAndSingleBackupBatch() {
        val vaultA = Files.createTempDirectory("tips_kmp_lan_multi_a_").toFile()
        val vaultB = Files.createTempDirectory("tips_kmp_lan_multi_b_").toFile()
        val server = LanSyncService()
        val client = LanSyncService()

        try {
            val photoBytes = ByteArray(180_000) { (it * 31 % 256).toByte() }
            val docBytes = ByteArray(96_000) { (it * 17 % 256).toByte() }

            // Unchanged binary resource with wildly drifted mtime -> must be IDENTICAL via SHA-256
            File(vaultA, "资源/unchanged.bin").apply {
                parentFile?.mkdirs()
                writeBytes(docBytes)
                setLastModified(500_000L)
            }
            File(vaultB, "资源/unchanged.bin").apply {
                parentFile?.mkdirs()
                writeBytes(docBytes)
                setLastModified(100_000L)
            }

            // New binary resource on A -> pulled to B
            File(vaultA, "资源/photo.jpg").apply {
                parentFile?.mkdirs()
                writeBytes(photoBytes)
                setLastModified(300_000L)
            }

            // Two overwritten files on A (B newer) -> single backup batch dir on A
            File(vaultA, "notes/a1.md").apply {
                parentFile?.mkdirs()
                writeText("a1 old")
                setLastModified(100_000L)
            }
            File(vaultB, "notes/a1.md").apply {
                parentFile?.mkdirs()
                writeText("a1 new from B")
                setLastModified(400_000L)
            }
            File(vaultA, "notes/a2.md").apply {
                parentFile?.mkdirs()
                writeText("a2 old")
                setLastModified(100_000L)
            }
            File(vaultB, "notes/a2.md").apply {
                parentFile?.mkdirs()
                writeText("a2 new from B")
                setLastModified(410_000L)
            }

            // Two overwritten files on B (A newer) -> single backup batch dir on B
            File(vaultA, "notes/b1.md").apply {
                parentFile?.mkdirs()
                writeText("b1 new from A")
                setLastModified(500_000L)
            }
            File(vaultB, "notes/b1.md").apply {
                parentFile?.mkdirs()
                writeText("b1 old")
                setLastModified(100_000L)
            }
            File(vaultA, "notes/b2.md").apply {
                parentFile?.mkdirs()
                writeText("b2 new from A")
                setLastModified(510_000L)
            }
            File(vaultB, "notes/b2.md").apply {
                parentFile?.mkdirs()
                writeText("b2 old")
                setLastModified(100_000L)
            }

            val info = server.startServer(
                vaultPath = vaultA.absolutePath,
                port = 0,
                bindAddress = InetAddress.getLoopbackAddress(),
                customPin = "2468",
            )

            val plan = client.previewLanSync(vaultB.absolutePath, "127.0.0.1", info.port, "2468")
            val byPath = plan.associateBy { it.relativePath }
            assertEquals(SyncActionType.IDENTICAL, byPath["资源/unchanged.bin"]?.action)
            assertEquals(SyncActionType.PULL_TO_LOCAL, byPath["资源/photo.jpg"]?.action)
            assertEquals(SyncActionType.OVERWRITE_REMOTE_WITH_NEWER_LOCAL, byPath["notes/a1.md"]?.action)
            assertEquals(SyncActionType.OVERWRITE_REMOTE_WITH_NEWER_LOCAL, byPath["notes/a2.md"]?.action)
            assertEquals(SyncActionType.OVERWRITE_LOCAL_WITH_NEWER_REMOTE, byPath["notes/b1.md"]?.action)
            assertEquals(SyncActionType.OVERWRITE_LOCAL_WITH_NEWER_REMOTE, byPath["notes/b2.md"]?.action)

            val progressEvents = Collections.synchronizedList(mutableListOf<SyncProgress>())
            val report = client.executeLanSync(
                vaultB.absolutePath,
                "127.0.0.1",
                info.port,
                "2468",
                plan,
                backupBeforeOverwrite = true,
            ) { progressEvents.add(it) }

            assertFalse(report.hasErrors, "Unexpected errors: ${report.errors}")
            assertEquals(2, report.pushedCount)
            assertEquals(3, report.pulledCount)
            assertEquals(1, report.skippedCount)

            assertTrue(File(vaultB, "资源/photo.jpg").readBytes().contentEquals(photoBytes))
            assertEquals("a1 new from B", File(vaultA, "notes/a1.md").readText())
            assertEquals("a2 new from B", File(vaultA, "notes/a2.md").readText())
            assertEquals("b1 new from A", File(vaultB, "notes/b1.md").readText())
            assertEquals("b2 new from A", File(vaultB, "notes/b2.md").readText())

            // Verify progress reached 100%
            val lastProgress = progressEvents.last()
            assertEquals(5, lastProgress.totalFiles)
            assertEquals(5, lastProgress.completedFiles)
            assertEquals(lastProgress.totalBytes, lastProgress.completedBytes)

            // Verify single backup batch directory on both server and client
            val serverBatches = File(vaultA, ".tips_backup").listFiles()?.filter { it.isDirectory }.orEmpty()
            val clientBatches = File(vaultB, ".tips_backup").listFiles()?.filter { it.isDirectory }.orEmpty()
            assertEquals(1, serverBatches.size, "Expected 1 backup batch on server, got: $serverBatches")
            assertEquals(1, clientBatches.size, "Expected 1 backup batch on client, got: $clientBatches")
            assertEquals("a1 old", File(serverBatches.first(), "notes/a1.md").readText())
            assertEquals("a2 old", File(serverBatches.first(), "notes/a2.md").readText())
            assertEquals("b1 old", File(clientBatches.first(), "notes/b1.md").readText())
            assertEquals("b2 old", File(clientBatches.first(), "notes/b2.md").readText())

            // Rescan confirms everything is identical (0 re-transfers)
            val rescan = client.previewLanSync(vaultB.absolutePath, "127.0.0.1", info.port, "2468")
            assertTrue(rescan.all { it.action == SyncActionType.IDENTICAL })
        } finally {
            server.stopServer()
            vaultA.deleteRecursively()
            vaultB.deleteRecursively()
        }
    }

    @Test
    fun pairCodeFormattingAndParsing() {
        val code = LanSyncService.formatPairCode("192.168.1.42", 8765, "4821")
        assertEquals("192.168.1.42:8765#4821", code)

        val parsed = LanSyncService.parsePairCode("  http://192.168.1.42:8765#4821/ ")
        assertEquals("192.168.1.42", parsed?.host)
        assertEquals(8765, parsed?.port)
        assertEquals("4821", parsed?.pin)

        val spaceParsed = LanSyncService.parsePairCode("192.168.0.5:9000 1234")
        assertEquals("192.168.0.5", spaceParsed?.host)
        assertEquals(9000, spaceParsed?.port)
        assertEquals("1234", spaceParsed?.pin)

        val defaultPort = LanSyncService.parsePairCode("10.0.0.2#5678")
        assertEquals("10.0.0.2", defaultPort?.host)
        assertEquals(8765, defaultPort?.port)
        assertEquals("5678", defaultPort?.pin)

        assertEquals(null, LanSyncService.parsePairCode(""))
        assertEquals(null, LanSyncService.parsePairCode("192.168.1.1:8765#12"))
        assertEquals(null, LanSyncService.parsePairCode("192.168.1.1:99999#1234"))
    }
}
