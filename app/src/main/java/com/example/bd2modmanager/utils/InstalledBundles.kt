package com.example.bd2modmanager.utils

import java.io.File

/**
 * Remembers which game bundles this app has installed a mod into, so "uninstall all"
 * knows what to restore. One bundle name per line in files/installed_bundles.txt.
 *
 * Bundles installed before this file existed are still found through the backups
 * folder (every Shizuku install writes backups/<bundleName>/...), see [all].
 */
object InstalledBundles {

    private const val FILE_NAME = "installed_bundles.txt"

    private fun file(externalFilesDir: File) = File(externalFilesDir, FILE_NAME)

    /** First path segment of "<bundleName>/<hash>/__data", or null when blank. */
    fun bundleNameOf(relativePath: String): String? =
        relativePath.replace('\\', '/').split('/').firstOrNull { it.isNotBlank() }

    @Synchronized
    private fun load(externalFilesDir: File): Set<String> {
        val f = file(externalFilesDir)
        if (!f.isFile) return emptySet()
        return f.readLines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    @Synchronized
    private fun save(externalFilesDir: File, names: Set<String>) {
        val f = file(externalFilesDir)
        if (names.isEmpty()) {
            f.delete()
            return
        }
        f.parentFile?.mkdirs()
        val tmp = File(f.parentFile, "$FILE_NAME.tmp")
        tmp.writeText(names.sorted().joinToString("\n") + "\n")
        if (!tmp.renameTo(f)) {
            f.delete()
            tmp.renameTo(f)
        }
    }

    @Synchronized
    fun add(externalFilesDir: File, relativePath: String) {
        val name = bundleNameOf(relativePath) ?: return
        save(externalFilesDir, load(externalFilesDir) + name)
    }

    @Synchronized
    fun remove(externalFilesDir: File, bundleName: String) {
        save(externalFilesDir, load(externalFilesDir) - bundleName)
    }

    /** Recorded bundles plus any bundle that has a backup folder (covers older installs). */
    @Synchronized
    fun all(externalFilesDir: File): Set<String> {
        val fromBackups = GamePaths.backupDir(externalFilesDir)
            .listFiles { f -> f.isDirectory }
            ?.map { it.name }
            ?: emptyList()
        return load(externalFilesDir) + fromBackups
    }
}
