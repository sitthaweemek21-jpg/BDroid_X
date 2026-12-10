package com.example.bd2modmanager.data.repository

import android.content.Context
import android.util.Log
import org.json.JSONObject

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

/** Reads assets/catalog.json (generated from bd2_characters.html). Images are loaded by Coil. */
object CharacterCatalog {

    fun load(context: Context): List<CatalogEntry> = try {
        val text = context.assets.open("catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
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
        out
    } catch (e: Exception) {
        Log.w("CharacterCatalog", "Could not read catalog.json: ${e.message}")
        emptyList()
    }
}
