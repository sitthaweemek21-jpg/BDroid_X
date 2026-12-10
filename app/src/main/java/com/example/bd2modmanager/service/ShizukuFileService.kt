package com.example.bd2modmanager.service

import android.content.Context
import android.util.Log
import com.example.bd2modmanager.IFileService
import com.example.bd2modmanager.utils.FileOps
import java.io.File

class ShizukuFileService(context: Context? = null) : IFileService.Stub() {

    override fun copyDirectory(sourceDirPath: String, destDirPath: String): Boolean {
        return try {
            val sourceDir = File(sourceDirPath)
            val destDir = File(destDirPath)
            copyDirRecursive(sourceDir, destDir)
            Log.d("ShizukuFileService", "Successfully copied directory $sourceDirPath to $destDirPath")
            true
        } catch (e: Exception) {
            Log.e("ShizukuFileService", "Error copying directory $sourceDirPath to $destDirPath", e)
            false
        }
    }

    private fun copyDirRecursive(source: File, dest: File) {
        if (!dest.exists()) dest.mkdirs()
        source.listFiles()?.forEach { file ->
            val target = File(dest, file.name)
            if (file.isDirectory) {
                copyDirRecursive(file, target)
            } else {
                try {
                    FileOps.copyFile(file, target)
                } catch (e: Exception) {
                    Log.e("ShizukuFileService", "Failed to copy individual file: ${file.absolutePath} to ${target.absolutePath}", e)
                    throw e
                }
            }
        }
    }

    override fun movePath(sourcePath: String, destPath: String): Boolean {
        return try {
            val ok = FileOps.moveWithFallback(File(sourcePath), File(destPath))
            if (!ok) Log.e("ShizukuFileService", "movePath failed: $sourcePath -> $destPath")
            ok
        } catch (e: Exception) {
            Log.e("ShizukuFileService", "movePath error: $sourcePath -> $destPath", e)
            false
        }
    }

    override fun copyPath(sourcePath: String, destPath: String): Boolean {
        return try {
            FileOps.copyFile(File(sourcePath), File(destPath))
            true
        } catch (e: Exception) {
            Log.e("ShizukuFileService", "copyPath error: $sourcePath -> $destPath", e)
            false
        }
    }

    override fun deletePath(path: String): Boolean {
        return try {
            val f = File(path)
            !f.exists() || f.deleteRecursively()
        } catch (e: Exception) {
            Log.e("ShizukuFileService", "deletePath error: $path", e)
            false
        }
    }

    override fun destroy() {
        System.exit(0)
    }
}
