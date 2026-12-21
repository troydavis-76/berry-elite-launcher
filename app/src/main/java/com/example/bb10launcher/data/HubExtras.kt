package com.example.bb10launcher.data

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import com.example.bb10launcher.HubItem
import org.json.JSONObject
import java.util.Calendar

/**
 * Ajouts du Hub : conversations épinglées / en sourdine, mode nuit,
 * dossiers d'applis et sauvegarde des réglages dans un fichier.
 */
object HubExtras {
    private const val KEY_PINNED = "hub_pinned_conversations"
    private const val KEY_MUTED = "hub_muted_conversations"
    private const val KEY_FOLDERS = "drawer_folders_v1"

    val pinned = mutableStateOf<Set<String>>(emptySet())
    val muted = mutableStateOf<Set<String>>(emptySet())
    /** Nom du dossier -> applis (dans l'ordre). */
    val folders = mutableStateOf<Map<String, List<String>>>(emptyMap())
    /** « Voir tout » pendant le mode nuit (jusqu'à la prochaine nuit). */
    val nightOverride = mutableStateOf(false)

    private var loaded = false

    fun load(context: Context) {
        com.example.bb10launcher.HubKinds.init(context)
        if (loaded) return
        loaded = true
        reload(context)
    }

    private fun reload(context: Context) {
        val p = prefs(context)
        pinned.value = p.getStringSet(KEY_PINNED, emptySet())?.toSet().orEmpty()
        muted.value = p.getStringSet(KEY_MUTED, emptySet())?.toSet().orEmpty()
        folders.value = parseFolders(p.getString(KEY_FOLDERS, null).orEmpty())
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)

    /** Identifiant stable d'une conversation : appli + titre (contact, groupe, compte mail). */
    fun conversationId(item: HubItem) = "${item.packageName}|${item.title}"

    fun togglePinned(context: Context, item: HubItem) {
        val id = conversationId(item)
        pinned.value = if (id in pinned.value) pinned.value - id else pinned.value + id
        prefs(context).edit().putStringSet(KEY_PINNED, pinned.value).apply()
    }

    fun mute(context: Context, item: HubItem) {
        muted.value = muted.value + conversationId(item)
        prefs(context).edit().putStringSet(KEY_MUTED, muted.value).apply()
    }

    fun unmuteAll(context: Context) {
        muted.value = emptySet()
        prefs(context).edit().putStringSet(KEY_MUTED, emptySet()).apply()
    }

    fun isPinned(item: HubItem) = conversationId(item) in pinned.value

    // ---------- Mode nuit ----------

    fun isNightNow(settings: UiSettings, now: Calendar = Calendar.getInstance()): Boolean =
        isNight(settings.nightMode, settings.nightStart, settings.nightEnd, now)

    fun isNight(enabled: Boolean, start: Int, end: Int, now: Calendar = Calendar.getInstance()): Boolean {
        if (!enabled || start == end) return false
        val h = now.get(Calendar.HOUR_OF_DAY)
        return if (start < end) h in start until end else (h >= start || h < end)
    }

    /**
     * Filtre commun Hub / ligne rouge / badges : retire les conversations en sourdine,
     * et la nuit ne garde que les conversations épinglées. Les épinglées passent en tête.
     */
    fun filterForHub(items: List<HubItem>, nightActive: Boolean): List<HubItem> {
        val m = muted.value
        val p = pinned.value
        return items
            .filterNot { conversationId(it) in m }
            .filter { !nightActive || conversationId(it) in p }
            .sortedByDescending { conversationId(it) in p }
    }

    // ---------- Dossiers ----------

    private fun cleanName(name: String) =
        name.replace("=", " ").replace(";", " ").replace(",", " ").trim().take(24)

    private fun parseFolders(raw: String): Map<String, List<String>> {
        if (raw.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, List<String>>()
        raw.split(";").forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx > 0) {
                val apps = entry.substring(idx + 1).split(",").filter { it.isNotBlank() }
                if (apps.isNotEmpty()) result[entry.substring(0, idx)] = apps
            }
        }
        return result
    }

    private fun saveFolders(context: Context, map: Map<String, List<String>>) {
        val cleaned = map.filterValues { it.isNotEmpty() }
        folders.value = cleaned
        prefs(context).edit()
            .putString(KEY_FOLDERS, cleaned.entries.joinToString(";") { "${it.key}=${it.value.joinToString(",")}" })
            .apply()
    }

    fun addToFolder(context: Context, packageName: String, folderName: String) {
        val name = cleanName(folderName)
        if (name.isEmpty()) return
        val map = LinkedHashMap<String, List<String>>()
        folders.value.forEach { (k, v) -> map[k] = v - packageName }
        map[name] = (map[name].orEmpty() - packageName) + packageName
        saveFolders(context, map)
    }

    fun removeFromFolder(context: Context, packageName: String) {
        saveFolders(context, folders.value.mapValues { it.value - packageName })
    }

    // ---------- Sauvegarde des réglages ----------

    /** Clés à ne pas exporter (propres à cette installation). */
    private val notExported = setOf("favorite_widgets", LauncherPrefs.KEY_WALLPAPER_APPLIED, "call_ringer_muted")

    fun exportTo(context: Context, uri: Uri): Boolean = try {
        val json = JSONObject()
        json.put("app", "Berry Elite Launcher")
        val values = JSONObject()
        prefs(context).all.forEach { (k, v) ->
            if (k in notExported || v == null) return@forEach
            val entry = JSONObject()
            when (v) {
                is Boolean -> entry.put("t", "b").put("v", v)
                is Int -> entry.put("t", "i").put("v", v)
                is Long -> entry.put("t", "l").put("v", v)
                is Float -> entry.put("t", "f").put("v", v.toDouble())
                is String -> entry.put("t", "s").put("v", v)
                is Set<*> -> entry.put("t", "ss").put("v", org.json.JSONArray(v.map { it.toString() }))
                else -> return@forEach
            }
            values.put(k, entry)
        }
        json.put("values", values)
        context.contentResolver.openOutputStream(uri, "wt")?.use {
            it.write(json.toString(2).toByteArray())
        } != null
    } catch (_: Exception) {
        false
    }

    fun importFrom(context: Context, uri: Uri): Boolean = try {
        val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: throw IllegalStateException("fichier vide")
        val values = JSONObject(text).getJSONObject("values")
        val editor = prefs(context).edit()
        values.keys().forEach { k ->
            if (k in notExported) return@forEach
            val e = values.getJSONObject(k)
            when (e.getString("t")) {
                "b" -> editor.putBoolean(k, e.getBoolean("v"))
                "i" -> editor.putInt(k, e.getInt("v"))
                "l" -> editor.putLong(k, e.getLong("v"))
                "f" -> editor.putFloat(k, e.getDouble("v").toFloat())
                "s" -> editor.putString(k, e.getString("v"))
                "ss" -> {
                    val arr = e.getJSONArray("v")
                    editor.putStringSet(k, (0 until arr.length()).map { arr.getString(it) }.toSet())
                }
            }
        }
        editor.commit()
        reload(context)
        (context as? Activity)?.recreate()
        true
    } catch (_: Exception) {
        false
    }
}
