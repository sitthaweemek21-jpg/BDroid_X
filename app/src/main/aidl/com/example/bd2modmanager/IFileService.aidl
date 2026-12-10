package com.example.bd2modmanager;

interface IFileService {
    boolean copyDirectory(String sourceDirPath, String destDirPath);
    void destroy();
    boolean movePath(String sourcePath, String destPath);
    boolean copyPath(String sourcePath, String destPath);
    boolean deletePath(String path);
}
