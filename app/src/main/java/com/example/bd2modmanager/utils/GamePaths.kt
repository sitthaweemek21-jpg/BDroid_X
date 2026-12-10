package com.example.bd2modmanager.utils

import java.io.File

/**
 * Paths shared by install / uninstall. A bundle's relative path
 * (e.g. "<bundleName>/<hash>/__data") is the same under bundle_cache,
 * staging, backups and the game's UnityCache/Shared root.
 */
object GamePaths {
    const val GAME_SHARED_ROOT =
        "/storage/emulated/0/Android/data/com.neowizgames.game.browndust2/files/UnityCache/Shared"

    /** Backups are capped so they never grow without limit. Oldest are pruned first. */
    const val BACKUP_MAX_BYTES: Long = 5L * 1024L * 1024L * 1024L

    fun stagingDir(externalFilesDir: File): File = File(externalFilesDir, "staging")

    fun backupDir(externalFilesDir: File): File = File(externalFilesDir, "backups")

    /** Returns the file for [relativePath] inside [root], or null if it would escape [root]. */
    fun resolveUnderRoot(root: File, relativePath: String): File? {
        if (relativePath.isBlank()) return null
        val rootPath = root.canonicalPath
        val target = File(root, relativePath).canonicalFile
        return if (target.path.startsWith(rootPath + File.separator)) target else null
    }

    /**
     * Newest "__data" backup for [bundleName] under [backupRoot], with its path
     * relative to [backupRoot] ("/" separated). Null when none exists or is usable.
     */
    fun findBackup(backupRoot: File, bundleName: String): Pair<File, String>? {
        val bundleDir = resolveUnderRoot(backupRoot, bundleName) ?: return null
        if (bundleDir.parentFile?.canonicalPath != backupRoot.canonicalPath) return null
        val newest = bundleDir.walkTopDown()
            .filter { it.isFile && it.name == "__data" && FileOps.backupIsUsable(it) }
            .maxByOrNull { it.lastModified() } ?: return null
        val rel = newest.relativeTo(backupRoot.canonicalFile).invariantSeparatorsPath
        return newest to rel
    }
}

object FileOps {

    private const val DEFAULT_BUFFER = 1 shl 20

    fun copyFile(src: File, dst: File, bufferSize: Int = DEFAULT_BUFFER) {
        dst.parentFile?.mkdirs()
        src.inputStream().use { input ->
            dst.outputStream().use { output -> input.copyTo(output, bufferSize) }
        }
    }

    /** Rename when possible (instant on the same volume); otherwise copy then delete. */
    fun moveWithFallback(
        src: File,
        dst: File,
        bufferSize: Int = DEFAULT_BUFFER,
        rename: (File, File) -> Boolean = { a, b -> a.renameTo(b) }
    ): Boolean {
        if (!src.isFile) return false
        dst.parentFile?.mkdirs()
        if (dst.exists() && !dst.delete()) return false
        if (rename(src, dst)) return true
        return try {
            copyFile(src, dst, bufferSize)
            src.delete()
            true
        } catch (e: Exception) {
            dst.delete()
            false
        }
    }

    fun backupIsUsable(f: File): Boolean = f.isFile && f.length() > 0

    /** Deletes the oldest files under [root] until the total is at most [maxBytes]. Never deletes [keep]. */
    fun pruneOldest(root: File, maxBytes: Long, keep: File?) {
        if (!root.isDirectory) return
        val keepPath = keep?.canonicalPath
        val files = root.walkTopDown().filter { it.isFile }.toList()
        var total = files.sumOf { it.length() }
        for (f in files.sortedBy { it.lastModified() }) {
            if (total <= maxBytes) break
            if (f.canonicalPath == keepPath) continue
            val size = f.length()
            if (f.delete()) {
                total -= size
                var dir = f.parentFile
                while (dir != null && dir.canonicalPath != root.canonicalPath &&
                    (dir.list()?.isEmpty() == true)) {
                    dir.delete()
                    dir = dir.parentFile
                }
            }
        }
    }
}
