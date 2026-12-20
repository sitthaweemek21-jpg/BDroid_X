package com.example.bd2modmanager.data.repository

import android.content.Context
import com.chaquo.python.Python
import com.example.bd2modmanager.data.model.CharacterInfo
import com.example.bd2modmanager.data.model.CostumeEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

class CharacterRepository(private val context: Context) {

    companion object {
        private const val CHARACTERS_JSON_FILENAME = "characters.json"
        private val CHAR_FILE_ID_RE = Regex("char\\d{6}")
    }

    @Volatile
    private var characterLut: Map<String, List<CharacterInfo>> = emptyMap()

    private val _costumes = MutableStateFlow<List<CostumeEntry>>(emptyList())

    /** All playable-character costumes, sorted by character name. Updates when characters.json is (re)loaded. */
    val costumes: StateFlow<List<CostumeEntry>> = _costumes.asStateFlow()

    @Volatile
    private var fileIdByCostume: Map<String, String> = emptyMap()

    private fun costumeKey(character: String, costume: String) = character + "\u0000" + costume

    private fun applyLut(lut: Map<String, List<CharacterInfo>>) {
        characterLut = lut
        val entries = lut.entries
            .filter { CHAR_FILE_ID_RE.matches(it.key) }
            .sortedBy { it.key }
            .mapNotNull { (fileId, infos) ->
                val info = infos.firstOrNull() ?: return@mapNotNull null
                CostumeEntry(fileId, info.character, info.costume)
            }
            .distinctBy { it.character to it.costume }
            .sortedWith(compareBy({ it.character.lowercase() }, { it.fileId }))
        fileIdByCostume = entries.associate { costumeKey(it.character, it.costume) to it.fileId }
        _costumes.value = entries
    }

    /** File id (for example "char000101") of a costume, or null for non-character entries. */
    fun fileIdFor(character: String, costume: String): String? =
        fileIdByCostume[costumeKey(character, costume)]

    suspend fun loadLocalCharacterData() {
        if (characterLut.isEmpty()) {
            applyLut(parseCharacterJson())
        }
    }

    fun hasLocalCatalogIndex(quality: String): Boolean {
        val normalized = if (quality.equals("SD", ignoreCase = true)) "sd" else "hd"
        return File(context.filesDir, "catalog_index_${normalized}.json").exists()
    }

    /**
     * Returns the update status: "SUCCESS", "SKIPPED", or "FAILED".
     * - "SUCCESS" means characters.json was regenerated with a new version.
     * - "SKIPPED" means the local version was already up to date.
     * - "FAILED" means the update attempt failed.
     */
    suspend fun updateCharacterData(quality: String, force: Boolean = false): String {
        return withContext(Dispatchers.IO) {
            refreshLiveCatalog(force)
            var status = "FAILED"
            try {
                if (!Python.isStarted()) {
                    Python.start(com.chaquo.python.android.AndroidPlatform(context))
                }
                val py = Python.getInstance()
                val mainScript = py.getModule("main_script")
                val result = mainScript.callAttr("update_character_data", context.filesDir.absolutePath, quality, force).asList()
                val resultStatus = result[0].toString() // SUCCESS, SKIPPED, FAILED
                val message = result[1].toString()

                when (resultStatus) {
                    "SUCCESS" -> {
                        println("Successfully ran scraper and saved characters.json: $message")
                        // When a new characters.json is generated, the mod cache becomes invalid.
                        val cacheFile = File(context.filesDir, ModRepository.MOD_CACHE_FILENAME)
                        if (cacheFile.exists()) {
                            cacheFile.delete()
                            println("Deleted mod cache to force re-scan.")
                        }
                        status = "SUCCESS"
                    }
                    "SKIPPED" -> {
                        println("Scraper skipped: $message")
                        status = "SKIPPED"
                    }
                    "FAILED" -> {
                        println("Scraper script failed: $message. Will use local version if available.")
                        status = "FAILED"
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                println("Failed to execute scraper python script, will use local version. Error: ${e.message}")
                status = "FAILED"
            }
            applyLut(parseCharacterJson())
            status
        }
    }

    /**
     * Called (on an IO thread) after catalog_live.json / portraits_live.json were rewritten from the
     * community page, so UI caches can reload.
     */
    @Volatile
    var onLiveCatalogUpdated: (() -> Unit)? = null

    /**
     * Rebuilds the character catalog and portraits from the community page so newly released
     * characters show up without an app update. Never throws: the built-in assets remain the fallback.
     */
    private fun refreshLiveCatalog(force: Boolean) {
        try {
            if (!Python.isStarted()) {
                Python.start(com.chaquo.python.android.AndroidPlatform(context))
            }
            val scraper = Python.getInstance().getModule("character_scraper")
            val seed = CharacterCatalog.bundledText(context)
            val result = scraper.callAttr("update_catalog_data", context.filesDir.absolutePath, seed, force).asList()
            val status = result[0].toString()
            println("Live catalog refresh: $status - ${result[1]}")
            if (status == "SUCCESS") onLiveCatalogUpdated?.invoke()
        } catch (e: Exception) {
            println("Live catalog refresh failed, using built-in catalog. Error: ${e.message}")
        }
    }

    fun hasLocalCharactersJson(): Boolean {
        return File(context.filesDir, CHARACTERS_JSON_FILENAME).exists()
    }

    private suspend fun parseCharacterJson(): Map<String, List<CharacterInfo>> {
        return withContext(Dispatchers.IO) {
            val lut = mutableMapOf<String, MutableList<CharacterInfo>>()
            val internalFile = File(context.filesDir, CHARACTERS_JSON_FILENAME)
            if (!internalFile.exists()) return@withContext emptyMap()
            val jsonString = try { internalFile.readText() } catch (e: Exception) { e.printStackTrace(); "" }
            if (jsonString.isNotEmpty()) {
                try {
                    // Try parsing new format first
                    val rootObject = org.json.JSONObject(jsonString)
                    val jsonArray = rootObject.getJSONArray("characters")
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val fileId = obj.getString("file_id").lowercase()
                        val charInfo = CharacterInfo(obj.getString("character"), obj.getString("costume"), obj.getString("type"), obj.getString("hashed_name"))
                        lut.getOrPut(fileId) { mutableListOf() }.add(charInfo)
                    }
                } catch (e: org.json.JSONException) {
                    // Fallback to old format
                    try {
                        val jsonArray = JSONArray(jsonString)
                        for (i in 0 until jsonArray.length()) {
                            val obj = jsonArray.getJSONObject(i)
                            val fileId = obj.getString("file_id").lowercase()
                            val charInfo = CharacterInfo(obj.getString("character"), obj.getString("costume"), obj.getString("type"), obj.getString("hashed_name"))
                            lut.getOrPut(fileId) { mutableListOf() }.add(charInfo)
                        }
                    } catch (e2: Exception) {
                        e2.printStackTrace()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            lut
        }
    }

    fun findBestMatch(fileId: String?, fileNames: List<String>): CharacterInfo? {
        if (fileId == null) return null

        val candidates = characterLut[fileId] ?: return null
        if (candidates.size == 1) return candidates.first()
        if (candidates.isEmpty()) return null

        val hasCutsceneKeyword = fileNames.any { it.contains("cutscene", ignoreCase = true) }
        if (hasCutsceneKeyword) {
            candidates.find { it.type == "cutscene" }?.let { return it }
        }

        val validHashCandidates = candidates.filter { !it.hashedName.isNullOrBlank() }
        if (validHashCandidates.size == 1) {
            return validHashCandidates.first()
        }

        candidates.find { it.type == "idle" }?.let { return it }

        return candidates.first()
    }

    fun extractFileId(entryName: String): String? {
        return "(char\\d{6}|illust_dating\\d+|illust_special\\d+|illust_talk\\d+|npc\\d+|specialillust\\w+|storypack\\w+|\\bRhythmHitAnim\\b)".toRegex(RegexOption.IGNORE_CASE).find(entryName)?.value?.lowercase()
    }
}
