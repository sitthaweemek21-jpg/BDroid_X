package com.example.bd2modmanager.utils

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class InstalledBundlesTest {

    private lateinit var tmp: File

    @Before
    fun setUp() {
        tmp = Files.createTempDirectory("installedbundles").toFile()
    }

    @After
    fun tearDown() {
        tmp.deleteRecursively()
    }

    @Test
    fun bundleNameIsFirstSegment() {
        assertEquals("abc", InstalledBundles.bundleNameOf("abc/hash123/__data"))
        assertEquals("abc", InstalledBundles.bundleNameOf("/abc\\hash/__data"))
        assertNull(InstalledBundles.bundleNameOf("  "))
    }

    @Test
    fun addIsIdempotentAndRemoveForgets() {
        InstalledBundles.add(tmp, "a/h1/__data")
        InstalledBundles.add(tmp, "a/h2/__data")
        InstalledBundles.add(tmp, "b/h1/__data")
        assertEquals(setOf("a", "b"), InstalledBundles.all(tmp))

        InstalledBundles.remove(tmp, "a")
        assertEquals(setOf("b"), InstalledBundles.all(tmp))

        InstalledBundles.remove(tmp, "b")
        assertEquals(emptySet<String>(), InstalledBundles.all(tmp))
        assertFalse(File(tmp, "installed_bundles.txt").exists())
    }

    @Test
    fun allIncludesBundlesThatOnlyHaveBackups() {
        File(GamePaths.backupDir(tmp), "old/h/__data").apply { parentFile?.mkdirs(); writeBytes(byteArrayOf(1)) }
        InstalledBundles.add(tmp, "new/h/__data")
        assertEquals(setOf("old", "new"), InstalledBundles.all(tmp))
    }
}
