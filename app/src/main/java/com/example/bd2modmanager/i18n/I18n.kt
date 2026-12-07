package com.example.bd2modmanager.i18n

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.util.Locale

data class AppLanguage(val code: String, val nativeName: String)

/** JSON-based UI translations (assets/i18n/<code>.json). Key = original English text. */
object I18n {
    const val SYSTEM = "system"

    val languages = listOf(
        AppLanguage("en", "English"),
        AppLanguage("th", "ไทย"),
        AppLanguage("zh-CN", "简体中文"),
        AppLanguage("zh-TW", "繁體中文"),
        AppLanguage("ja", "日本語"),
        AppLanguage("ko", "한국어"),
        AppLanguage("es", "Español"),
        AppLanguage("fr", "Français"),
        AppLanguage("de", "Deutsch"),
        AppLanguage("pt", "Português"),
        AppLanguage("ru", "Русский")
    )

    private const val PREFS = "bdroid_i18n"
    private const val KEY = "language"

    private var appContext: Context? = null
    private val cache = HashMap<String, Map<String, String>>()
    private var table by mutableStateOf<Map<String, String>>(emptyMap())

    /** Saved choice: a language code, SYSTEM, or null when the user never chose (first launch). */
    var setting by mutableStateOf<String?>(null)
        private set

    /** Language picker visibility (opened from the first-launch check or the catalog toolbar). */
    var pickerOpen by mutableStateOf(false)

    val needsChoice: Boolean get() = setting == null

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val saved = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        setting = saved
        table = load(resolve(saved ?: SYSTEM))
    }

    fun select(choice: String) {
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putString(KEY, choice)?.apply()
        setting = choice
        table = load(resolve(choice))
    }

    private fun resolve(choice: String): String {
        if (choice != SYSTEM) return choice
        val l = Locale.getDefault()
        if (l.language == "zh") {
            val traditional = l.country in setOf("TW", "HK", "MO") || l.script.equals("Hant", ignoreCase = true)
            return if (traditional) "zh-TW" else "zh-CN"
        }
        return languages.firstOrNull { it.code == l.language }?.code ?: "en"
    }

    private fun load(code: String): Map<String, String> = cache.getOrPut(code) {
        try {
            val text = appContext!!.assets.open("i18n/$code.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(text)
            val out = HashMap<String, String>(json.length() * 2)
            json.keys().forEach { k -> out[k] = json.getString(k) }
            out
        } catch (e: Exception) {
            emptyMap()
        }
    }

    /** Looks the English text up; unknown text (mod names, etc.) comes back unchanged. */
    fun tr(key: String): String = table[key] ?: key

    /** Template lookup first, then {name} placeholders are replaced with the values. */
    fun trf(key: String, vararg values: Pair<String, Any?>): String {
        var result = tr(key)
        for ((name, value) in values) result = result.replace("{$name}", value?.toString() ?: "")
        return result
    }
}

fun tr(key: String): String = I18n.tr(key)

fun trf(key: String, vararg values: Pair<String, Any?>): String = I18n.trf(key, *values)

