package com.example.bd2modmanager.ui.viewmodel

import com.example.bd2modmanager.i18n.tr
import com.example.bd2modmanager.i18n.trf
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chaquo.python.Python
import com.example.bd2modmanager.SpinePreviewActivity
import com.example.bd2modmanager.data.model.*
import com.example.bd2modmanager.data.repository.CharacterRepository
import com.example.bd2modmanager.data.repository.ModRepository
import com.example.bd2modmanager.data.repository.PortraitCatalog
import com.example.bd2modmanager.service.ModdingService
import com.example.bd2modmanager.service.ShizukuManager
import com.example.bd2modmanager.utils.FileOps
import com.example.bd2modmanager.utils.GamePaths
import com.example.bd2modmanager.utils.InstalledBundles
import com.example.bd2modmanager.utils.ModEntryUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipInputStream

class MainViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {

    companion object {
        // Upper bound for install-time bundle fallback attempts.
        private const val MAX_BUNDLE_CANDIDATES = 3
    }

    private fun shouldIgnoreModEntry(entryName: String?): Boolean {
        return ModEntryUtils.shouldIgnoreModEntry(entryName)
    }

    private lateinit var characterRepository: CharacterRepository
    private lateinit var portraitCatalog: PortraitCatalog

    private val _catalogVersion = MutableStateFlow(0)
    /** Bumps whenever the live character catalog was refreshed from the web. */
    val catalogVersion: StateFlow<Int> = _catalogVersion.asStateFlow()
    private lateinit var modRepository: ModRepository

    val modSourceDirectoryUri: StateFlow<Uri?> = savedStateHandle.getStateFlow("mod_source_dir_uri", null)

    private val _modsList = MutableStateFlow<List<ModInfo>>(emptyList())
    val modsList: StateFlow<List<ModInfo>> = _modsList.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _scanProgress = MutableStateFlow(0f)
    /** 0f..1f progress of the current mod-folder scan (only meaningful while isLoading). */
    val scanProgress: StateFlow<Float> = _scanProgress.asStateFlow()

    private val _scanPhase = MutableStateFlow("")
    /** Last status message of the current scan (resolver steps); empty when there is none. */
    val scanPhase: StateFlow<String> = _scanPhase.asStateFlow()

    private val _isUpdatingCharacters = MutableStateFlow(false)
    val isUpdatingCharacters: StateFlow<Boolean> = _isUpdatingCharacters.asStateFlow()

    val showShimmer: StateFlow<Boolean> =
        combine(_modsList, _isLoading, _isUpdatingCharacters) { mods, isScanning, isUpdating ->
            (isScanning || isUpdating) && mods.isEmpty()
        }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), false)

    private val _selectedMods = MutableStateFlow<Set<Uri>>(emptySet())
    val selectedMods: StateFlow<Set<Uri>> = _selectedMods.asStateFlow()

    private val _useAstc = MutableStateFlow(false)
    val useAstc: StateFlow<Boolean> = _useAstc.asStateFlow()

    private val _selectedQuality = MutableStateFlow("HD")
    val selectedQuality: StateFlow<String> = _selectedQuality.asStateFlow()

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val filteredModsList: StateFlow<List<ModInfo>> =
        combine(_modsList, _searchQuery) { mods, query ->
            if (query.isBlank()) {
                mods
            } else {
                val keywords = query.split(" ").filter { it.isNotBlank() }
                mods.filter { modInfo ->
                    keywords.all { keyword ->
                        modInfo.name.contains(keyword, ignoreCase = true) ||
                        modInfo.character.contains(keyword, ignoreCase = true) ||
                        modInfo.costume.contains(keyword, ignoreCase = true) ||
                        modInfo.type.contains(keyword, ignoreCase = true)
                    }
                }
            }
        }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    private val _installJobs = MutableStateFlow<List<InstallJob>>(emptyList())
    val installJobs: StateFlow<List<InstallJob>> = _installJobs.asStateFlow()

    private val _showInstallDialog = MutableStateFlow(false)
    val showInstallDialog: StateFlow<Boolean> = _showInstallDialog.asStateFlow()

    private val _finalInstallResult = MutableStateFlow<FinalInstallResult?>(null)
    val finalInstallResult: StateFlow<FinalInstallResult?> = _finalInstallResult.asStateFlow()
    
    // 批次處理開始時間（用於計算總耗時）
    private var batchStartTimeMs: Long = 0L

    private val _uninstallState = MutableStateFlow<UninstallState>(UninstallState.Idle)
    val uninstallState: StateFlow<UninstallState> = _uninstallState.asStateFlow()

    private val _unpackState = MutableStateFlow<UnpackState>(UnpackState.Idle)
    val unpackState: StateFlow<UnpackState> = _unpackState.asStateFlow()

    private val _unpackInputFile = MutableStateFlow<Uri?>(null)
    val unpackInputFile: StateFlow<Uri?> = _unpackInputFile.asStateFlow()

    private val _mergeState = MutableStateFlow<MergeState>(MergeState.Idle)
    val mergeState: StateFlow<MergeState> = _mergeState.asStateFlow()

    private val _showMergeDialog = MutableStateFlow(false)
    val showMergeDialog: StateFlow<Boolean> = _showMergeDialog.asStateFlow()

    private val _moveState = MutableStateFlow<MoveState>(MoveState.Idle)
    val moveState: StateFlow<MoveState> = _moveState.asStateFlow()

    private var appContext: Context? = null

    private val _costumes = MutableStateFlow<List<CostumeEntry>>(emptyList())
    val costumes: StateFlow<List<CostumeEntry>> = _costumes.asStateFlow()

    private var initialized = false
    private var scanJob: Job? = null
    private var pendingScanUri: Uri? = null

    fun initialize(context: Context) {
        if (initialized) return
        initialized = true

        appContext = context.applicationContext
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        _useAstc.value = prefs.getBoolean("use_astc", false)
        _selectedQuality.value = prefs.getString("selected_quality", "HD") ?: "HD"

        characterRepository = CharacterRepository(context)
        modRepository = ModRepository(context, characterRepository)
        portraitCatalog = PortraitCatalog(context)
        characterRepository.onLiveCatalogUpdated = {
            portraitCatalog.reload()
            _catalogVersion.value += 1
        }
        viewModelScope.launch {
            characterRepository.costumes.collect { _costumes.value = it }
        }

        viewModelScope.launch {
            val hasLocalData = characterRepository.hasLocalCharactersJson() &&
                characterRepository.hasLocalCatalogIndex(_selectedQuality.value)

            if (hasLocalData) {
                characterRepository.loadLocalCharacterData()
                modSourceDirectoryUri.value?.let { scanModSourceDirectory(it) }
                try {
                    val status = characterRepository.updateCharacterData(_selectedQuality.value)
                    if (status == "SUCCESS") {
                        modSourceDirectoryUri.value?.let { scanModSourceDirectory(it) }
                    }
                } catch (e: Exception) {
                    Log.e("MainViewModel", "Background character/catalog update failed", e)
                }
            } else {
                try {
                    _isUpdatingCharacters.value = true
                    // Refreshes characters.json and the catalog index (the single source
                    // of truth for mod resolution) for the current game version.
                    characterRepository.updateCharacterData(_selectedQuality.value)
                } catch (e: Exception) {
                    Log.e("MainViewModel", "Error during initialization", e)
                }
                finishInitialization()
            }
        }

        viewModelScope.launch {
            installJobs.collect { jobs ->
                if (jobs.isNotEmpty() && jobs.all { it.status is JobStatus.Finished || it.status is JobStatus.Failed }) {
                    summarizeResults()
                }
            }
        }
    }

    fun setModSourceDirectoryUri(context: Context, uri: Uri?) {
        savedStateHandle["mod_source_dir_uri"] = uri
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (e: SecurityException) {
                Log.w("MainViewModel", "Persistable URI permission skipped: ${e.message}")
            }
            scanModSourceDirectory(uri)
        }
    }

    fun setUseAstc(useAstc: Boolean) {
        _useAstc.value = useAstc
        appContext?.getSharedPreferences("app_settings", Context.MODE_PRIVATE)?.edit()?.putBoolean("use_astc", useAstc)?.apply()
    }

    fun setSelectedQuality(quality: String) {
        val previous = _selectedQuality.value
        _selectedQuality.value = quality
        appContext?.getSharedPreferences("app_settings", Context.MODE_PRIVATE)?.edit()?.putString("selected_quality", quality)?.apply()

        val prevNormalized = if (previous.equals("SD", ignoreCase = true)) "SD" else "HD"
        val nextNormalized = if (quality.equals("SD", ignoreCase = true)) "SD" else "HD"
        if (prevNormalized != nextNormalized && ::characterRepository.isInitialized) {
            viewModelScope.launch {
                try {
                    _isUpdatingCharacters.value = true
                    appContext?.let { ctx ->
                        val cacheFile = File(ctx.filesDir, ModRepository.MOD_CACHE_FILENAME)
                        if (cacheFile.exists()) cacheFile.delete()
                    }
                    characterRepository.updateCharacterData(quality)
                } catch (e: Exception) {
                    Log.e("MainViewModel", "Error refreshing catalog for quality $quality", e)
                } finally {
                    _isUpdatingCharacters.value = false
                    modSourceDirectoryUri.value?.let { scanModSourceDirectory(it) }
                }
            }
        }
    }

    private fun finishInitialization() {
        _isUpdatingCharacters.value = false
        modSourceDirectoryUri.value?.let { scanModSourceDirectory(it) }
    }


    fun setSearchActive(isActive: Boolean) {
        _isSearchActive.value = isActive
        if (!isActive) {
            _searchQuery.value = ""
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun portraitUrlForFileId(fileId: String?): String? =
        if (::portraitCatalog.isInitialized) portraitCatalog.urlFor(fileId) else null

    fun portraitUrlForMod(mod: ModInfo): String? {
        if (!::characterRepository.isInitialized) return null
        return portraitUrlForFileId(characterRepository.fileIdFor(mod.character, mod.costume))
    }

    /** Mod uri string -> game file id, read from the scan cache (used to match mods to catalog entries). */
    suspend fun modFileIds(): Map<String, String> =
        if (::modRepository.isInitialized) modRepository.fileIdsByUri() else emptyMap()

    /** Mod uri string -> "idle" / "cutscene", worked out from the mod's file names. */
    suspend fun modFileKinds(): Map<String, String> =
        if (::modRepository.isInitialized) modRepository.fileKindsByUri() else emptyMap()

    /** Selects all given mods, or deselects them if they are all already selected. */
    fun toggleModsSelection(mods: List<ModInfo>) {
        val uris = mods.filter { it.resolutionState == ResolutionState.KNOWN }.map { it.uri }.toSet()
        if (uris.isEmpty()) return
        val current = _selectedMods.value
        _selectedMods.value = if (current.containsAll(uris)) current - uris else current + uris
    }

    fun toggleModSelection(modUri: Uri) {
        _selectedMods.value = if (modUri in _selectedMods.value) _selectedMods.value - modUri else _selectedMods.value + modUri
    }

    fun toggleSelectAll() {
        val filteredModUris = filteredModsList.value
            .filter { it.resolutionState == ResolutionState.KNOWN }
            .map { it.uri }
            .toSet()
        val currentSelections = _selectedMods.value
        val selectedFilteredUris = currentSelections.intersect(filteredModUris)

        _selectedMods.value = if (selectedFilteredUris.size == filteredModUris.size && filteredModUris.isNotEmpty()) {
            currentSelections - filteredModUris
        } else {
            currentSelections + filteredModUris
        }
    }

    fun toggleSelectAllForGroup(groupHash: String) {
        val modsInGroup = filteredModsList.value
            .filter {
                it.targetHash == groupHash &&
                    it.resolutionState == ResolutionState.KNOWN
            }
            .map { it.uri }
            .toSet()
        val currentSelections = _selectedMods.value
        val groupSelections = currentSelections.intersect(modsInGroup)

        _selectedMods.value = if (groupSelections.size == modsInGroup.size && modsInGroup.isNotEmpty()) {
            currentSelections - modsInGroup
        } else {
            currentSelections + modsInGroup
        }
    }

    fun initiateBatchRepack(context: Context) {
        val allMods = _modsList.value
        val jobs = _selectedMods.value
            .mapNotNull { uri -> allMods.find { it.uri == uri } }
            .filter {
                !it.targetHash.isNullOrBlank() &&
                    it.resolutionState == ResolutionState.KNOWN
            }
            .groupBy { it.targetHash!! }
            .map { (hash, mods) -> RepackJob(hash, mods) }

        if (jobs.isNotEmpty()) {
            _moveState.value = MoveState.Idle
            batchStartTimeMs = System.currentTimeMillis()  // 記錄開始時間
            _installJobs.value = jobs.map { InstallJob(it) }
            _finalInstallResult.value = null
            _showInstallDialog.value = true
            processInstallJobs(context)
        }
    }

    private val repackSemaphore = Semaphore(1)

    private fun processInstallJobs(context: Context) {
        viewModelScope.launch {
            if (!Python.isStarted()) {
                withContext(Dispatchers.IO) {
                    Python.start(com.chaquo.python.android.AndroidPlatform(context))
                }
            }

            val downloadSemaphore = Semaphore(4)

            _installJobs.value.forEach { installJob ->
                launch(Dispatchers.IO) {
                    downloadSemaphore.withPermit {
                        processSingleJob(context, installJob)
                    }
                }
            }
        }
    }

    private suspend fun processSingleJob(context: Context, installJob: InstallJob) {
        val job = installJob.job
        val hashedName = job.hashedName
        val repackedFiles = mutableListOf<File>()
        val modAssetsDir = File(context.cacheDir, "temp_mod_assets_${hashedName}")
        var lastProgressUpdateMs = 0L

        fun updateProgressThrottled(statusFactory: (String) -> JobStatus, message: String, force: Boolean = false) {
            val now = System.currentTimeMillis()
            if (force || now - lastProgressUpdateMs >= 150L) {
                lastProgressUpdateMs = now
                updateJobStatus(hashedName, statusFactory(message))
            }
        }

        try {
            updateJobStatus(hashedName, JobStatus.Installing(tr("Extracting mod files...")))

            if (modAssetsDir.exists()) modAssetsDir.deleteRecursively()
            modAssetsDir.mkdirs()

            job.modsToInstall.forEach { modInfo ->
                if (modInfo.isDirectory) {
                    DocumentFile.fromTreeUri(context, modInfo.uri)?.let { copyDirectoryToCache(context, it, modAssetsDir) }
                } else {
                    context.contentResolver.openInputStream(modInfo.uri)?.use { fis ->
                        ZipInputStream(fis).use { zis ->
                            var entry = zis.nextEntry
                            while (entry != null) {
                                if (!entry.isDirectory && !shouldIgnoreModEntry(entry.name)) {
                                    val newFile = ModEntryUtils.resolveZipEntrySafely(modAssetsDir, entry.name)
                                    if (newFile != null) {
                                        newFile.parentFile?.mkdirs()
                                        newFile.outputStream().use { fos -> zis.copyTo(fos) }
                                    } else {
                                        Log.w("MainViewModel", "Skipped unsafe zip entry: ${entry.name}")
                                    }
                                }
                                entry = zis.nextEntry
                            }
                        }
                    }
                }
            }

            // The catalog is authoritative, but a family can be bundled in several
            // places. Try the best candidate first and fall back to alternatives when
            // some mod files do not exist in the downloaded bundle.
            val candidates = (listOf(hashedName) + job.modsToInstall.flatMap { it.alternativeHashes })
                .distinct()
                .take(MAX_BUNDLE_CANDIDATES)

            var chosenRepoPath: String? = null
            var chosenRepackedFile: File? = null
            var chosenOriginal: File? = null

            // With Shizuku, stage the repack on the same volume as the game so it can be
            // renamed into UnityCache/Shared instead of copied twice through Download/Shared.
            val externalFiles = context.getExternalFilesDir(null)
            val directInstall = externalFiles != null && ShizukuManager.isAvailable()
            val repackRoot = if (directInstall) GamePaths.stagingDir(externalFiles!!) else File(context.cacheDir, "repacked")
            var bestUnmatchedCount = Int.MAX_VALUE
            var lastMessage: String? = null
            val candidateErrors = mutableListOf<String>()

            val bundleCacheDir = File(context.cacheDir, "bundle_cache").apply { mkdirs() }

            for ((index, candidate) in candidates.withIndex()) {
                updateJobStatus(hashedName, JobStatus.Downloading(
                    if (index == 0) tr("Downloading bundle...")
                    else trf("Trying alternative bundle ({current}/{total})...", "current" to index + 1, "total" to candidates.size)
                ))
                val (downloadSuccess, messageOrPath) = ModdingService.downloadBundle(
                    candidate, selectedQuality.value, bundleCacheDir.absolutePath,
                    context.filesDir.absolutePath
                ) { progress -> updateProgressThrottled({ JobStatus.Downloading(it) }, progress) }

                if (!downloadSuccess) {
                    candidateErrors.add("$candidate: $messageOrPath")
                    continue
                }
                val originalDataCache = File(messageOrPath)
                val relativePath = originalDataCache.relativeTo(bundleCacheDir)

                updateJobStatus(hashedName, JobStatus.Installing(tr("Waiting to repack...")))
                val repackedFile = File(repackRoot, relativePath.path)
                if (repackedFile.exists()) repackedFile.delete()
                repackedFile.parentFile?.mkdirs()
                repackedFiles.add(repackedFile)

                val (repackSuccess, repackMessage, unmatched) = repackSemaphore.withPermit {
                    updateJobStatus(hashedName, JobStatus.Installing(tr("Repacking bundle...")))
                    ModdingService.repackBundle(
                        originalDataCache.absolutePath,
                        modAssetsDir.absolutePath,
                        repackedFile.absolutePath,
                        useAstc.value
                    ) { progress -> updateProgressThrottled({ JobStatus.Installing(it) }, progress) }
                }

                lastMessage = repackMessage
                if (repackSuccess) {
                    if (unmatched.isEmpty()) {
                        chosenRepoPath = relativePath.path
                        chosenRepackedFile = repackedFile
                        chosenOriginal = originalDataCache
                        break
                    }
                    if (unmatched.size < bestUnmatchedCount) {
                        bestUnmatchedCount = unmatched.size
                        chosenRepoPath = relativePath.path
                        chosenRepackedFile = repackedFile
                        chosenOriginal = originalDataCache
                    }
                } else {
                    candidateErrors.add("$candidate: $repackMessage")
                    // Evict possibly corrupt cached original bundle so retry fetches fresh
                    try {
                        originalDataCache.takeIf { it.exists() }?.delete()
                    } catch (_: Exception) {}
                }
            }

            val repoPath = chosenRepoPath
            val repackedOutput = chosenRepackedFile
            if (repoPath == null || repackedOutput == null || !repackedOutput.exists()) {
                val detail = candidateErrors.ifEmpty { listOfNotNull(lastMessage) }.joinToString("\n")
                throw Exception(trf("Repack failed: {detail}", "detail" to detail))
            }

            val warningMessage = if (bestUnmatchedCount != Int.MAX_VALUE && bestUnmatchedCount > 0) {
                trf("Finished with warning: {count} file(s) did not match this bundle.", "count" to bestUnmatchedCount)
            } else null

            if (directInstall) {
                // Keep the untouched original so uninstall can restore it without the network.
                chosenOriginal?.let { original -> backupOriginal(externalFiles!!, original, repoPath) }

                updateJobStatus(hashedName, JobStatus.Installing(tr("Moving into game...")))
                val (moved, moveError) = ShizukuManager.moveIntoGame(repackedOutput, repoPath)
                if (moved) {
                    InstalledBundles.add(externalFiles!!, repoPath)
                    updateJobStatus(hashedName, JobStatus.Finished(repoPath, warning = warningMessage, movedDirectly = true))
                    return
                }
                Log.w("MainViewModel", "Direct move failed, falling back to Downloads: $moveError")
            }

            val publicUri = saveFileToDownloads(context, repackedOutput, repoPath, "Shared")

            if (publicUri != null) {
                externalFiles?.let { InstalledBundles.add(it, repoPath) }
                updateJobStatus(hashedName, JobStatus.Finished(repoPath, warning = warningMessage))
            } else {
                throw Exception(tr("Failed to save file to Downloads folder."))
            }

        } catch (e: Exception) {
            e.printStackTrace()
            val fullError = e.message ?: tr("An unknown error occurred.")
            updateJobStatus(hashedName, JobStatus.Failed(displayMessage = fullError, detailedLog = fullError))
        } finally {
            repackedFiles.forEach { file ->
                try {
                    if (file.exists()) file.delete()
                } catch (_: Exception) {}
            }
            try {
                if (modAssetsDir.exists()) modAssetsDir.deleteRecursively()
            } catch (_: Exception) {}
        }
    }

    /** Copies the original bundle to backups/<repoPath> once; never overwrites an existing backup. */
    private fun backupOriginal(externalFiles: File, original: File, repoPath: String) {
        try {
            val backupRoot = GamePaths.backupDir(externalFiles)
            val backup = GamePaths.resolveUnderRoot(backupRoot, repoPath) ?: return
            if (!FileOps.backupIsUsable(backup) && FileOps.backupIsUsable(original)) {
                FileOps.copyFile(original, backup)
            }
            if (backup.exists()) backup.setLastModified(System.currentTimeMillis())
            FileOps.pruneOldest(backupRoot, GamePaths.BACKUP_MAX_BYTES, keep = backup)
        } catch (e: Exception) {
            Log.w("MainViewModel", "Backup of original bundle failed: ${e.message}")
        }
    }

    private fun summarizeResults() {
        val finishedJobs = _installJobs.value
        val successfulJobs = finishedJobs.filter { it.status is JobStatus.Finished }
        val failedJobs = finishedJobs.filter { it.status is JobStatus.Failed }
        
        // 計算總耗時
        val elapsedTimeMs = System.currentTimeMillis() - batchStartTimeMs
        
        // 收集失敗任務的詳細資訊
        val failedJobDetails = failedJobs.map { job ->
            val failedStatus = job.status as JobStatus.Failed
            FailedJobInfo(hashedName = job.job.hashedName, error = failedStatus.detailedLog)
        }

        val shizukuAvailable = ShizukuManager.isRunning()

        val needsManualMove = successfulJobs.any { (it.status as JobStatus.Finished).movedDirectly.not() }
        val command = if (needsManualMove) {
            "mv -f /storage/emulated/0/Download/Shared /storage/emulated/0/Android/data/com.neowizgames.game.browndust2/files/UnityCache/"
        } else null

        _finalInstallResult.value = FinalInstallResult(
            successfulJobs = successfulJobs.size,
            failedJobs = failedJobs.size,
            command = command,
            elapsedTimeMs = elapsedTimeMs,
            failedJobDetails = failedJobDetails,
            shizukuAvailable = shizukuAvailable
        )
    }

    private fun updateJobStatus(hashedName: String, newStatus: JobStatus) {
        _installJobs.update { jobs ->
            jobs.map { job ->
                if (job.job.hashedName == hashedName) job.copy(status = newStatus) else job
            }
        }
    }

    fun closeInstallDialog() {
        _showInstallDialog.value = false
        _installJobs.value = emptyList()
        _finalInstallResult.value = null
        _selectedMods.value = emptySet()
        _moveState.value = MoveState.Idle
    }

    fun moveFilesToGame() {
        viewModelScope.launch {
            _moveState.value = MoveState.Moving
            val (success, message) = ShizukuManager.moveDownloadToGame()
            _moveState.value = if (success) {
                MoveState.Success(message)
            } else {
                MoveState.Failed(message)
            }
        }
    }

    fun resetMoveState() {
        _moveState.value = MoveState.Idle
    }

    fun initiateUninstall(context: Context, hashedName: String) {
        _moveState.value = MoveState.Idle
        if (_uninstallState.value !is UninstallState.Idle) return

        viewModelScope.launch {
            // Fast paths (Shizuku): restore the local backup, or delete and let the game re-fetch.
            if (ShizukuManager.isAvailable()) {
                _uninstallState.value = UninstallState.Downloading(hashedName, tr("Restoring original file..."))
                val fast = withContext(Dispatchers.IO) { fastUninstall(context, hashedName) }
                if (fast != null) {
                    _uninstallState.value = UninstallState.Restored(fast)
                    return@launch
                }
            }

            _uninstallState.value = UninstallState.Downloading(hashedName, tr("Starting download..."))
            val bundleCacheDir = File(context.cacheDir, "bundle_cache").apply { mkdirs() }
            val (success, messageOrPath) = withContext(Dispatchers.IO) {
                if (!Python.isStarted()) {
                    Python.start(com.chaquo.python.android.AndroidPlatform(context))
                }
                ModdingService.downloadBundle(hashedName, selectedQuality.value, bundleCacheDir.absolutePath, context.filesDir.absolutePath) { progress ->
                    viewModelScope.launch(Dispatchers.Main) {
                        _uninstallState.value = UninstallState.Downloading(hashedName, progress)
                    }
                }
            }

            if (success) {
                val downloadedFile = File(messageOrPath)
                val relativePath = downloadedFile.relativeTo(bundleCacheDir)
                val publicUri = saveFileToDownloads(context, downloadedFile, relativePath.path, "Shared")

                if (publicUri != null) {
                    val shizukuAvailable = ShizukuManager.isRunning()
                    val command = "mv -f /storage/emulated/0/Download/Shared /storage/emulated/0/Android/data/com.neowizgames.game.browndust2/files/UnityCache/"
                    _uninstallState.value = UninstallState.Finished(command, shizukuAvailable)
                } else {
                    _uninstallState.value = UninstallState.Failed(tr("Failed to save original file to Downloads folder."))
                }
            } else {
                _uninstallState.value = UninstallState.Failed(messageOrPath)
            }
        }
    }

    /**
     * Restores every bundle this app has modded: delete the game's copy, then copy the local
     * backup back when there is one (otherwise the game re-downloads the original itself).
     * Needs Shizuku; there is no network step.
     */
    fun initiateUninstallAll(context: Context) {
        _moveState.value = MoveState.Idle
        if (_uninstallState.value !is UninstallState.Idle) return

        viewModelScope.launch {
            val externalFiles = context.getExternalFilesDir(null)
            if (externalFiles == null || !ShizukuManager.isAvailable()) {
                _uninstallState.value = UninstallState.Failed(tr("Uninstall all needs Shizuku to be running and allowed."))
                return@launch
            }
            _uninstallState.value = UninstallState.Downloading("", tr("Restoring original file..."))

            val result = withContext(Dispatchers.IO) {
                val bundles = InstalledBundles.all(externalFiles).sorted()
                if (bundles.isEmpty()) return@withContext UninstallState.Failed(tr("No installed mods were found to remove."))

                val backupRoot = GamePaths.backupDir(externalFiles)
                var restored = 0
                var removed = 0
                val failed = mutableListOf<String>()
                for ((index, bundle) in bundles.withIndex()) {
                    _uninstallState.value = UninstallState.Downloading(
                        "", trf("Restoring {current}/{total}...", "current" to index + 1, "total" to bundles.size)
                    )
                    val (deleted, deleteError) = ShizukuManager.deleteFromGame(bundle)
                    if (!deleted) {
                        Log.w("MainViewModel", "Uninstall all: delete failed for $bundle: $deleteError")
                        failed.add(bundle)
                        continue
                    }
                    val backup = GamePaths.findBackup(backupRoot, bundle)
                    if (backup != null && ShizukuManager.copyIntoGame(backup.first, backup.second).first) restored++ else removed++
                    InstalledBundles.remove(externalFiles, bundle)
                }

                if (failed.isEmpty()) {
                    UninstallState.Restored(
                        trf("Done: {restored} restored from backup, {removed} removed (the game will download them again).",
                            "restored" to restored, "removed" to removed)
                    )
                } else {
                    UninstallState.Failed(
                        trf("Done: {restored} restored, {removed} removed, {failed} failed. Try again or use the single restore button.",
                            "restored" to restored, "removed" to removed, "failed" to failed.size)
                    )
                }
            }
            _uninstallState.value = result
        }
    }

    /** Returns a user message on success, or null so the caller falls back to the download flow. */
    private suspend fun fastUninstall(context: Context, hashedName: String): String? {
        // Remove every cached version of this bundle first so no modded copy is left behind.
        val (deleted, deleteError) = ShizukuManager.deleteFromGame(hashedName)
        if (!deleted) {
            Log.w("MainViewModel", "Fast uninstall delete failed: $deleteError")
            return null
        }
        val externalFiles = context.getExternalFilesDir(null)
        externalFiles?.let { InstalledBundles.remove(it, hashedName) }
        val backup = externalFiles?.let { GamePaths.findBackup(GamePaths.backupDir(it), hashedName) }
        if (backup != null) {
            val (restored, restoreError) = ShizukuManager.copyIntoGame(backup.first, backup.second)
            if (restored) return tr("Original restored from local backup.")
            Log.w("MainViewModel", "Backup restore failed: $restoreError")
        }
        return tr("Mod removed. The game will download the original file when needed.")
    }

    fun resetUninstallState() {
        _uninstallState.value = UninstallState.Idle
    }

    fun setUnpackInputFile(uri: Uri?) {
        _unpackInputFile.value = uri
    }

    fun initiateUnpack(context: Context) {
        val inputFile = _unpackInputFile.value ?: return

        viewModelScope.launch {
            _unpackState.value = UnpackState.Unpacking(tr("Starting unpack..."))
            val (success, message) = withContext(Dispatchers.IO) {
                val stamp = System.currentTimeMillis()
                val tempInputFile = File(context.cacheDir, "temp_unpack_input_$stamp.bundle")
                val tempOutputDir = File(context.cacheDir, "temp_unpack_output_$stamp")
                try {
                    if (!Python.isStarted()) {
                        Python.start(com.chaquo.python.android.AndroidPlatform(context))
                    }

                    val inputStream = context.contentResolver.openInputStream(inputFile)
                        ?: return@withContext Pair(false, tr("Could not open the selected file."))
                    var copiedBytes = 0L
                    inputStream.use { input ->
                        tempInputFile.outputStream().use { output ->
                            copiedBytes = input.copyTo(output)
                        }
                    }
                    if (copiedBytes <= 0L || !tempInputFile.exists()) {
                        return@withContext Pair(false, tr("Selected file is empty or unreadable."))
                    }

                    if (tempOutputDir.exists()) tempOutputDir.deleteRecursively()
                    tempOutputDir.mkdirs()

                    var lastUpdateMs = 0L
                    val unpackResult = ModdingService.unpackBundle(tempInputFile.absolutePath, tempOutputDir.absolutePath) { progress ->
                        val now = System.currentTimeMillis()
                        if (now - lastUpdateMs >= 150L) {
                            lastUpdateMs = now
                            _unpackState.value = UnpackState.Unpacking(progress)
                        }
                    }

                    if (!unpackResult.first) {
                        return@withContext unpackResult
                    }

                    var savedCount = 0
                    var failedSaves = 0
                    tempOutputDir.listFiles()?.forEach { file ->
                        if (file.isFile) {
                            if (saveFileToDownloads(context, file, file.name, "outputs") != null) {
                                savedCount++
                            } else {
                                failedSaves++
                            }
                        }
                    }

                    if (failedSaves > 0) {
                        Pair(false, trf("Saved {savedCount} file(s), but failed to save {failedCount} file(s) to Download/outputs.", "savedCount" to savedCount, "failedCount" to failedSaves))
                    } else {
                        Pair(true, trf("Unpacked {count} file(s) to Download/outputs folder.", "count" to savedCount))
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    Pair(false, e.message ?: tr("Unpack failed."))
                } finally {
                    try { tempInputFile.delete() } catch (_: Exception) {}
                    try { tempOutputDir.deleteRecursively() } catch (_: Exception) {}
                }
            }

            _unpackState.value = if (success) {
                UnpackState.Finished(message)
            } else {
                UnpackState.Failed(message)
            }
        }
    }

    fun resetUnpackState() {
        _unpackState.value = UnpackState.Idle
        _unpackInputFile.value = null
    }

    fun initiateMerge(context: Context) {
        if (selectedMods.value.size != 1) return

        val modUri = selectedMods.value.first()
        val modInfo = _modsList.value.find { it.uri == modUri } ?: return
        if (!modInfo.isDirectory) {
            _showMergeDialog.value = true
            _mergeState.value = MergeState.Failed(tr("Spine merge only supports unzipped mod folders."))
            return
        }

        _showMergeDialog.value = true
        _mergeState.value = MergeState.Merging(tr("Preparing files..."))

        viewModelScope.launch {
            val tempDir = File(context.cacheDir, "temp_merge_${System.currentTimeMillis()}")
            try {
                val (success, message) = withContext(Dispatchers.IO) {
                    if (!Python.isStarted()) {
                        Python.start(com.chaquo.python.android.AndroidPlatform(context))
                    }

                    if (tempDir.exists()) tempDir.deleteRecursively()
                    tempDir.mkdirs()

                    val sourceDoc = DocumentFile.fromTreeUri(context, modInfo.uri)
                        ?: return@withContext Pair(false, tr("Failed to access original mod directory."))

                    copyDirectoryToCache(context, sourceDoc, tempDir, maxDepth = 0)

                    var lastUpdateMs = 0L
                    val mergeResult = ModdingService.mergeSpineAssets(tempDir.absolutePath) { progress ->
                        val now = System.currentTimeMillis()
                        if (now - lastUpdateMs >= 150L) {
                            lastUpdateMs = now
                            _mergeState.value = MergeState.Merging(progress)
                        }
                    }

                    if (!mergeResult.first) {
                        return@withContext mergeResult
                    }

                    val filesToDelete = sourceDoc.listFiles().filter {
                        val n = it.name?.lowercase() ?: ""
                        it.isFile && (n.endsWith(".png") || n.endsWith(".atlas") || n.endsWith(".atlas.txt"))
                    }
                    filesToDelete.forEach { it.delete() }

                    tempDir.listFiles()?.forEach { file ->
                        val lower = file.name.lowercase()
                        if (file.isFile && (lower.endsWith(".png") || lower.endsWith(".atlas") || lower.endsWith(".atlas.txt"))) {
                            val newFile = sourceDoc.createFile("application/octet-stream", file.name)
                            newFile?.let {
                                context.contentResolver.openOutputStream(it.uri)?.use { output ->
                                    file.inputStream().use { input -> input.copyTo(output) }
                                }
                            }
                        } else if (file.isDirectory && file.name == ".old") {
                            val oldDirDoc = sourceDoc.findFile(".old")?.takeIf { it.isDirectory }
                                ?: sourceDoc.createDirectory(".old")
                            oldDirDoc?.let { copyDirectoryToSaf(context, file, it) }
                        }
                    }
                    Pair(true, tr("Successfully merged mod in-place!"))
                }

                _mergeState.value = if (success) {
                    MergeState.Finished(message)
                } else {
                    MergeState.Failed(message)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _mergeState.value = MergeState.Failed(e.message ?: tr("An unknown error occurred."))
            } finally {
                withContext(Dispatchers.IO) {
                    if (tempDir.exists()) tempDir.deleteRecursively()
                }
            }
        }
    }

    fun resetMergeState() {
        _mergeState.value = MergeState.Idle
        _showMergeDialog.value = false
    }

    private fun copyDirectoryToSaf(context: Context, sourceDir: File, destinationDoc: DocumentFile) {
        sourceDir.listFiles()?.forEach { file ->
            if (file.isFile) {
                if (shouldIgnoreModEntry(file.name)) return@forEach
                val newFile = destinationDoc.createFile("application/octet-stream", file.name)
                newFile?.let {
                    context.contentResolver.openOutputStream(it.uri)?.use { output ->
                        file.inputStream().use { input ->
                            input.copyTo(output)
                        }
                    }
                }
            } else if (file.isDirectory) {
                val newDir = destinationDoc.createDirectory(file.name)
                newDir?.let {
                    copyDirectoryToSaf(context, file, it)
                }
            }
        }
    }



    fun refreshModsAndMetadata(dirUri: Uri) {
        if (_isUpdatingCharacters.value) {
            scanModSourceDirectory(dirUri)
            return
        }
        _isUpdatingCharacters.value = true
        viewModelScope.launch {
            try {
                characterRepository.updateCharacterData(_selectedQuality.value, force = true)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error refreshing metadata", e)
            } finally {
                _isUpdatingCharacters.value = false
                scanModSourceDirectory(dirUri)
            }
        }
    }

    fun scanModSourceDirectory(dirUri: Uri) {
        pendingScanUri = dirUri
        if (scanJob?.isActive == true) return

        scanJob = viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                val currentUri = pendingScanUri ?: break
                pendingScanUri = null

                withContext(Dispatchers.Main) {
                    _scanProgress.value = 0f
                    _scanPhase.value = ""
                    _isLoading.value = true
                }

                isUpdatingCharacters.first { !it } // Wait for character data to be ready
                try {
                    val mods = modRepository.scanMods(
                        currentUri,
                        onProgress = { p -> _scanProgress.value = p },
                        onPhase = { m -> _scanPhase.value = m }
                    )
                    withContext(Dispatchers.Main) {
                        _modsList.value = mods
                        _selectedMods.value = emptySet()
                    }
                } finally {
                    withContext(Dispatchers.Main) {
                        _isLoading.value = false
                    }
                }

                if (pendingScanUri == null) break
            }
        }
    }

    private fun saveFileToDownloads(context: Context, file: File, relativeDestPath: String, rootDir: String): Uri? {
        val resolver = context.contentResolver
        val finalRelativePath = File(rootDir, relativeDestPath)

        val relativePathWithSlash = File(Environment.DIRECTORY_DOWNLOADS, finalRelativePath.parent).path + File.separator

        val queryUri = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
        val selectionArgs = arrayOf(relativePathWithSlash, finalRelativePath.name)

        // Helper: find existing MediaStore entry for this path
        fun findExistingUri(): Uri? {
            resolver.query(queryUri, projection, selection, selectionArgs, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idColumn = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                    if (idColumn != -1) {
                        return ContentUris.withAppendedId(queryUri, cursor.getLong(idColumn))
                    }
                }
            }
            return null
        }

        // Helper: write file content to a MediaStore URI
        fun writeToUri(targetUri: Uri): Boolean {
            return try {
                resolver.openOutputStream(targetUri, "wt")?.use { outputStream ->
                    file.inputStream().use { inputStream -> inputStream.copyTo(outputStream) }
                }
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }

        // Strategy 1: Try to overwrite an existing entry directly
        findExistingUri()?.let { existingUri ->
            if (writeToUri(existingUri)) return existingUri
            // If write failed, try deleting and re-inserting
            try { resolver.delete(existingUri, null, null) } catch (_: Exception) {}
        }

        // Strategy 2: Insert a new entry
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, finalRelativePath.name)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePathWithSlash)
        }

        try {
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                if (writeToUri(uri)) return uri
                // Clean up if write fails
                try { resolver.delete(uri, null, null) } catch (_: Exception) {}
            }
        } catch (e: Exception) {
            // UNIQUE constraint failure from a concurrent insert — fall back to overwrite
            Log.w("MainViewModel", "MediaStore insert conflict, falling back to overwrite: ${e.message}")
            findExistingUri()?.let { existingUri ->
                if (writeToUri(existingUri)) return existingUri
            }
        }

        return null
    }

    private fun copyDirectoryToCache(
        context: Context,
        sourceDir: DocumentFile,
        destinationDir: File,
        depth: Int = 0,
        maxDepth: Int = 5
    ) {
        if (depth > maxDepth) return
        if (!destinationDir.exists()) destinationDir.mkdirs()
        sourceDir.listFiles().forEach { file ->
            val fileName = file.name ?: return@forEach
            if (file.isDirectory) {
                if (depth < maxDepth && !shouldIgnoreModEntry("$fileName/placeholder")) {
                    val subDest = File(destinationDir, fileName)
                    copyDirectoryToCache(context, file, subDest, depth + 1, maxDepth)
                }
            } else if (file.isFile && !shouldIgnoreModEntry(fileName)) {
                val destFile = File(destinationDir, fileName)
                try {
                    context.contentResolver.openInputStream(file.uri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun normalizePreviewAssetName(fileName: String): String {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".skel.bytes") -> fileName.dropLast(6)
            lower.endsWith(".skel.txt") -> fileName.dropLast(4)
            lower.endsWith(".atlas.txt") -> fileName.dropLast(4)
            else -> fileName
        }
    }

    private fun isPreviewAssetFile(fileName: String): Boolean {
        val lower = fileName.lowercase()
        return lower.endsWith(".skel") ||
            lower.endsWith(".skel.bytes") ||
            lower.endsWith(".skel.txt") ||
            lower.endsWith(".json") ||
            lower.endsWith(".atlas") ||
            lower.endsWith(".atlas.txt") ||
            lower.endsWith(".png")
    }

    fun prepareAndShowPreview(context: Context, modInfo: ModInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            val tempDir = File(context.cacheDir, "spine_preview_${System.currentTimeMillis()}")
            if (!tempDir.mkdirs()) {
                return@launch
            }

            var skelPath: String? = null
            var atlasPath: String? = null

            fun copyPreviewDocDir(dir: DocumentFile, depth: Int) {
                if (depth > 5) return
                dir.listFiles().forEach { file ->
                    val rawName = file.name ?: return@forEach
                    if (file.isDirectory) {
                        if (!shouldIgnoreModEntry("$rawName/placeholder")) {
                            copyPreviewDocDir(file, depth + 1)
                        }
                    } else if (!shouldIgnoreModEntry(rawName) && isPreviewAssetFile(rawName)) {
                        val normalizedName = normalizePreviewAssetName(rawName)
                        val destFile = ModEntryUtils.resolveZipEntrySafely(tempDir, normalizedName) ?: return@forEach
                        context.contentResolver.openInputStream(file.uri)?.use { input ->
                            destFile.outputStream().use { output -> input.copyTo(output) }
                        }
                        val lowerNorm = normalizedName.lowercase()
                        if (lowerNorm.endsWith(".skel") || lowerNorm.endsWith(".json")) {
                            skelPath = destFile.absolutePath
                        } else if (lowerNorm.endsWith(".atlas")) {
                            atlasPath = destFile.absolutePath
                        }
                    }
                }
            }

            try {
                if (modInfo.isDirectory) {
                    DocumentFile.fromTreeUri(context, modInfo.uri)?.let { copyPreviewDocDir(it, 0) }
                } else {
                    context.contentResolver.openInputStream(modInfo.uri)?.use { fis ->
                        ZipInputStream(fis).use { zis ->
                            var entry = zis.nextEntry
                            while (entry != null) {
                                val fileName = entry.name.substringAfterLast('/')
                                if (!entry.isDirectory && !shouldIgnoreModEntry(entry.name) && isPreviewAssetFile(fileName)) {
                                    val normalizedName = normalizePreviewAssetName(fileName)
                                    val destFile = ModEntryUtils.resolveZipEntrySafely(tempDir, normalizedName)
                                    if (destFile != null) {
                                        destFile.outputStream().use { fos -> zis.copyTo(fos) }
                                        val lowerNorm = normalizedName.lowercase()
                                        if (lowerNorm.endsWith(".skel") || lowerNorm.endsWith(".json")) {
                                            skelPath = destFile.absolutePath
                                        } else if (lowerNorm.endsWith(".atlas")) {
                                            atlasPath = destFile.absolutePath
                                        }
                                    }
                                }
                                entry = zis.nextEntry
                            }
                        }
                    }
                }

                val sourceSkelPath = skelPath
                if (sourceSkelPath != null && atlasPath != null) {
                    val sourceSkelFile = File(sourceSkelPath)
                    val inspection = com.example.bd2modmanager.utils.SpineVersionUtils.inspectSkeleton(sourceSkelFile)
                    val previewSkelFile = if (inspection.isJson && !sourceSkelFile.name.endsWith(".json", ignoreCase = true)) {
                        val jsonAlias = File(tempDir, "${sourceSkelFile.nameWithoutExtension}.json")
                        if (!sourceSkelFile.renameTo(jsonAlias)) {
                            sourceSkelFile.copyTo(jsonAlias, overwrite = true)
                        }
                        jsonAlias
                    } else {
                        sourceSkelFile
                    }
                    withContext(Dispatchers.Main) {
                        val intent = Intent(context, SpinePreviewActivity::class.java).apply {
                            putExtra("skelPath", previewSkelFile.absolutePath)
                            putExtra("atlasPath", atlasPath)
                            putExtra("tempDirPath", tempDir.absolutePath)
                            putExtra("useSpine42", inspection.isSpine42)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(intent)
                    }
                } else {
                    tempDir.deleteRecursively()
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, tr("No valid Spine (.skel/.json + .atlas) files found for preview."), Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                tempDir.deleteRecursively()
            }
        }
    }
}
