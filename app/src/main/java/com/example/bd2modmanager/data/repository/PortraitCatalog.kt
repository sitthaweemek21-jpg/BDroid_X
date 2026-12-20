package com.example.bd2modmanager.data.repository

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.File

/**
 * Maps a character file id (for example "char000101") to the URL of its portrait.
 *
 * The built-in table is assets/portraits.json. portraits_live.json (refreshed from
 * https://browndust2modding.pages.dev/characters) is layered on top, so new characters get
 * portraits without an app update. Images are loaded over the network (and cached) by Coil and are
 * never bundled with the app. A missing id simply returns null and the UI shows a placeholder.
 */
class PortraitCatalog(context: Context) {

    private val appContext = context.applicationContext

    @Volatile
    private var urls: Map<String, String> = loadAll()

    fun urlFor(fileId: String?): String? = fileId?.lowercase()?.let { urls[it] }

    /** Re-read the built-in and live tables (call after the live file was refreshed). */
    fun reload() {
        urls = loadAll()
    }

    private fun loadAll(): Map<String, String> {
        val merged = HashMap<String, String>()
        try {
            merged.putAll(parse(appContext.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }))
        } catch (e: Exception) {
            Log.w("PortraitCatalog", "Could not read portraits.json: ${e.message}")
        }
        val live = File(appContext.filesDir, LIVE_FILENAME)
        if (live.exists()) {
            try {
                merged.putAll(parse(live.readText(Charsets.UTF_8)))
            } catch (e: Exception) {
                Log.w("PortraitCatalog", "Could not read $LIVE_FILENAME: ${e.message}")
            }
        }
        return merged
    }

    private fun parse(text: String): Map<String, String> {
        val portraits = JSONObject(text).getJSONObject("portraits")
        val result = HashMap<String, String>(portraits.length())
        val keys = portraits.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val url = portraits.optString(key, "")
            if (url.startsWith("https://")) result[key.lowercase()] = url
        }
        return result
    }

    private companion object {
        const val ASSET_NAME = "portraits.json"
        const val LIVE_FILENAME = "portraits_live.json"
    }
}
