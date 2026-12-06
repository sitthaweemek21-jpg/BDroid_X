package com.example.bd2modmanager.data.repository

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Maps a character file id (for example "char000101") to the URL of its portrait.
 *
 * The table lives in assets/portraits.json and is built from
 * https://browndust2modding.pages.dev/characters. It must be updated by hand when new
 * characters are released. Images are loaded over the network (and cached) by Coil and are
 * never bundled with the app. A missing id simply returns null and the UI shows a placeholder.
 */
class PortraitCatalog(context: Context) {

    private val urls: Map<String, String> = try {
        load(context)
    } catch (e: Exception) {
        Log.w("PortraitCatalog", "Could not read portraits.json: ${e.message}")
        emptyMap()
    }

    fun urlFor(fileId: String?): String? = fileId?.lowercase()?.let { urls[it] }

    private fun load(context: Context): Map<String, String> {
        val text = context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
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
    }
}
