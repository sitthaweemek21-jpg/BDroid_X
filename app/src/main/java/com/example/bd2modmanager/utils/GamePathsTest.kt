package com.example.bd2modmanager.utils

import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class GamePathsTest {

    private lateinit var tmp: File

    @Before
    fun setUp() {
        tmp = Files.createTempDirectory("gamepaths").toFile()
    }

    @After
    fun tearDown() {
        tmp.deleteRecursively()
    }

    private fun file(rel: String, bytes: ByteArray): File =
        File(tmp, rel).apply { parentFile?.mkdirs(); writeBytes(bytes) }

    @Test
    fun resolveUnderRootReturnsChildPath() {
        val root = File(tmp, "root").apply { mkdirs() }
        assertEquals(
            File(root, "a/b/__data").canonicalFile,
            GamePaths.resolveUnderRoot(root, "a/b/__data")?.canonicalFile
        )
    }

    @Test
    fun resolveUnderRootRejectsTraversal() {
        val root = File(tmp, "root").apply { mkdirs() }
        assertNull(GamePaths.resolveUnderRoot(root, "../x"))
        assertNull(GamePaths.resolveUnderRoot(root, "a/../../x"))
        assertNull(GamePaths.resolveUnderRoot(root, ""))
    }

    @Test
    fun moveRenamesFile() {
        val src = file("src/__data", byteArrayOf(1, 2, 3))
        val dst = File(tmp, "game/a/h/__data")
        assertTrue(FileOps.moveWithFallback(src, dst))
        assertArrayEquals(byteArrayOf(1, 2, 3), dst.readBytes())
        assertFalse(src.exists())
    }

    @Test
    fun moveOverwritesExistingTarget() {
        val src = file("src/__data", byteArrayOf(9, 9))
        val dst = file("game/a/h/__data", byteArrayOf(1, 1, 1, 1))
        assertTrue(FileOps.moveWithFallback(src, dst))
        assertArrayEquals(byteArrayOf(9, 9), dst.readBytes())
    }

    @Test
    fun moveFallsBackToCopyWhenRenameFails() {
        val src = file("src/__data", byteArrayOf(4, 5, 6))
        val dst = File(tmp, "game/a/h/__data")
        assertTrue(FileOps.moveWithFallback(src, dst, 1 shl 20) { _, _ -> false })
        assertArrayEquals(byteArrayOf(4, 5, 6), dst.readBytes())
        assertFalse(src.exists())
    }

    @Test
    fun backupIsUsableRejectsEmptyFile() {
        assertFalse(FileOps.backupIsUsable(file("empty", ByteArray(0))))
        assertFalse(FileOps.backupIsUsable(File(tmp, "missing")))
        assertTrue(FileOps.backupIsUsable(file("ok", byteArrayOf(1, 2, 3))))
    }

    @Test
    fun pruneOldestKeepsTotalUnderCap() {
        val old = file("b/old/h1/__data", ByteArray(60)).apply { setLastModified(1_000_000L) }
        val mid = file("b/mid/h2/__data", ByteArray(60)).apply { setLastModified(2_000_000L) }
        val new = file("b/new/h3/__data", ByteArray(60)).apply { setLastModified(3_000_000L) }
        FileOps.pruneOldest(File(tmp, "b"), maxBytes = 130, keep = null)
        assertFalse(old.exists())
        assertTrue(mid.exists())
        assertTrue(new.exists())
    }

    @Test
    fun pruneOldestNeverDeletesKeptFile() {
        val kept = file("b/old/h1/__data", ByteArray(100)).apply { setLastModified(1_000_000L) }
        val other = file("b/new/h2/__data", ByteArray(100)).apply { setLastModified(3_000_000L) }
        FileOps.pruneOldest(File(tmp, "b"), maxBytes = 120, keep = kept)
        assertTrue(kept.exists())
        assertFalse(other.exists())
    }

    @Test
    fun findBackupReturnsNewestData() {
        val root = File(tmp, "backups")
        file("backups/bundleA/h1/__data", byteArrayOf(1)).setLastModified(1_000_000L)
        val newer = file("backups/bundleA/h2/__data", byteArrayOf(2)).apply { setLastModified(2_000_000L) }
        val found = GamePaths.findBackup(root, "bundleA")
        assertEquals(newer.canonicalFile, found?.first?.canonicalFile)
        assertEquals("bundleA/h2/__data", found?.second)
        assertNull(GamePaths.findBackup(root, "missing"))
        assertNull(GamePaths.findBackup(root, "../backups"))
    }
}
