package com.example.bd2modmanager.data.repository

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.File

/** One costume / illustration in the built-in character catalog. */
data class CatalogEntry(
    val id: String,
    val character: String,
    val costume: String,
    val url: String,
    /** bit 1 = idle mod exists, bit 2 = cutscene mod exists */
    val flags: Int,
    /** release order helper used for "Newest" sorting (higher = newer) */
    val num: Int,
    /** true = mod file id has no slot in catalog.json (new / unlisted costume) */
    val unlisted: Boolean = false
) {
    /** NPC file ids ("npc000004") are never in catalog.json; they get their own category instead of "Unlisted". */
    val isNpc: Boolean get() = id.startsWith("npc", ignoreCase = true)

    val hasIdle: Boolean get() = flags and 1 != 0
    val hasCutscene: Boolean get() = flags and 2 != 0

    /** File id as used by the game, e.g. "char000101" (dating illustrations keep their own id). */
    val displayId: String get() = if (id.firstOrNull()?.isDigit() == true) "char$id" else id
}

/**
 * Reads the character catalog. The file refreshed from the community page (catalog_live.json in
 * the app's files dir) wins; assets/catalog.json is the built-in fallback. Images are loaded by Coil.
 */
object CharacterCatalog {

    const val LIVE_FILENAME = "catalog_live.json"

    fun load(context: Context): List<CatalogEntry> {
        val live = File(context.filesDir, LIVE_FILENAME)
        if (live.exists()) {
            try {
                val parsed = parse(live.readText(Charsets.UTF_8))
                if (parsed.isNotEmpty()) return parsed
            } catch (e: Exception) {
                Log.w("CharacterCatalog", "Could not read $LIVE_FILENAME, using built-in: ${e.message}")
            }
        }
        return try {
            parse(context.assets.open("catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        } catch (e: Exception) {
            Log.w("CharacterCatalog", "Could not read catalog.json: ${e.message}")
            emptyList()
        }
    }

    /** Built-in catalog.json text, handed to the scraper so it can keep release-order numbers. */
    fun bundledText(context: Context): String? = try {
        context.assets.open("catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (e: Exception) {
        null
    }

    private fun parse(text: String): List<CatalogEntry> {
        val characters = JSONObject(text).getJSONArray("characters")
        val out = ArrayList<CatalogEntry>()
        for (i in 0 until characters.length()) {
            val c = characters.getJSONObject(i)
            val name = c.getString("name")
            val entries = c.getJSONArray("entries")
            for (j in 0 until entries.length()) {
                val e = entries.getJSONObject(j)
                out.add(
                    CatalogEntry(
                        id = e.getString("id"),
                        character = name,
                        costume = e.getString("costume"),
                        url = e.getString("url"),
                        flags = e.optInt("flags", 0),
                        num = e.optInt("num", 0)
                    )
                )
            }
        }
        return out
    }
}
